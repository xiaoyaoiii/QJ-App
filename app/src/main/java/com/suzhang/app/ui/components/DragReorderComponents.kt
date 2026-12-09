package com.suzhang.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.suzhang.app.ui.theme.LocalHapticEnabled
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 类手机桌面图标 / 频道网格编辑拖拽容器（支持 columns = 1 单列卡片列表，或 columns = 3 / 4 多列小框网格）：
 *
 * 核心特性：
 * 1. 手势统一绑定在【静止不动的父容器 Box】上，彻底消除子项换位导致的局部坐标回弹震荡，120Hz 丝滑跟手；
 * 2. 平时（isEditMode = false）：单击触发 onNormalClick，正常滚动不误触；长按立即震动进入编辑态，且当前手指不松开即可直接连贯拖走；
 * 3. 编辑态（isEditMode = true）：所有小框呈极克制的桌面微晃动 + 柔和浅蓝细框 + 右上角精致小圆「×」角标；
 *    - 按住任意小框直接丝滑拖动，周围其他小框通过弹簧动画平滑自动让位；
 *    - 点击右上角小「×」触发 onDeleteClick；
 *    - 编辑态下轻点小框中间不弹改名框，零误触干扰；支持系统返回键退出编辑态。
 */
@Composable
fun <T> LauncherEditableGrid(
    items: List<T>,
    keySelector: (T) -> Long,
    columns: Int,
    cellHeight: Dp,
    isEditMode: Boolean,
    onEditModeChange: (Boolean) -> Unit,
    onNormalClick: (T) -> Unit,
    onDeleteClick: (T) -> Unit,
    onOrderCommitted: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    horizontalGap: Dp = 8.dp,
    verticalGap: Dp = 8.dp,
    cornerRadius: Dp = 12.dp,
    jiggleDegrees: Float = if (columns == 1) 0.55f else 1.35f,
    cellContent: @Composable BoxScope.(item: T, isEditing: Boolean, isDragging: Boolean) -> Unit
) {
    val safeColumns = columns.coerceAtLeast(1)
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current
    val density = LocalDensity.current

    val cellHeightPx = with(density) { cellHeight.toPx() }
    val hGapPx = with(density) { horizontalGap.toPx() }
    val vGapPx = with(density) { verticalGap.toPx() }
    val deleteHitRadiusPx = with(density) { 18.dp.toPx() }
    val dragSlopPx = with(density) { 5.dp.toPx() }

    val workingList = remember { mutableStateListOf<T>().apply { addAll(items) } }
    var draggingKey by remember { mutableStateOf<Long?>(null) }
    var draggedTopLeft by remember { mutableStateOf(Offset.Zero) }
    var containerWidthPx by remember { mutableFloatStateOf(0f) }

    // 同步外部数据列表（仅在未处于手指拖拽途中时同步，防止拖拽中被旧快照打断）
    LaunchedEffect(items) {
        if (draggingKey == null) {
            workingList.clear()
            workingList.addAll(items)
        }
    }

    BackHandler(enabled = isEditMode) {
        onEditModeChange(false)
    }

    val currentEditMode by rememberUpdatedState(isEditMode)
    val currentOnEditModeChange by rememberUpdatedState(onEditModeChange)
    val currentOnNormalClick by rememberUpdatedState(onNormalClick)
    val currentOnDeleteClick by rememberUpdatedState(onDeleteClick)
    val currentOnOrderCommitted by rememberUpdatedState(onOrderCommitted)
    val currentKeySelector by rememberUpdatedState(keySelector)

    fun hapticTick(longPress: Boolean = false) {
        if (hapticEnabled) {
            view.performHapticFeedback(
                if (longPress) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    val cellWidthPx = if (containerWidthPx > 0f) {
        ((containerWidthPx - hGapPx * (safeColumns - 1)) / safeColumns.toFloat()).coerceAtLeast(1f)
    } else {
        1f
    }
    val cellWidthDp = with(density) { cellWidthPx.toDp() }

    val rowCount = if (workingList.isEmpty()) 0 else (workingList.size + safeColumns - 1) / safeColumns
    val totalHeightDp = if (rowCount == 0) {
        0.dp
    } else {
        cellHeight * rowCount + verticalGap * (rowCount - 1)
    }

    fun slotTopLeftPx(slotIndex: Int): Offset {
        val c = slotIndex % safeColumns
        val r = slotIndex / safeColumns
        return Offset(
            x = c * (cellWidthPx + hGapPx),
            y = r * (cellHeightPx + vGapPx)
        )
    }

    fun badgeCenterPx(slotIndex: Int): Offset {
        val topLeft = slotTopLeftPx(slotIndex)
        return Offset(
            x = topLeft.x + cellWidthPx - with(density) { 11.5.dp.toPx() },
            y = topLeft.y + with(density) { 11.5.dp.toPx() }
        )
    }

    fun hitTestDeleteBadgeIndex(pos: Offset): Int {
        if (workingList.isEmpty() || containerWidthPx <= 0f) return -1
        var bestIdx = -1
        var bestDist = deleteHitRadiusPx
        for (idx in workingList.indices) {
            val center = badgeCenterPx(idx)
            val d = hypot(pos.x - center.x, pos.y - center.y)
            if (d <= bestDist) {
                bestDist = d
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun hitTestSlotIndex(pos: Offset): Int {
        if (workingList.isEmpty() || containerWidthPx <= 0f) return -1
        for (idx in workingList.indices) {
            val topLeft = slotTopLeftPx(idx)
            if (pos.x >= topLeft.x &&
                pos.x <= topLeft.x + cellWidthPx &&
                pos.y >= topLeft.y &&
                pos.y <= topLeft.y + cellHeightPx
            ) {
                return idx
            }
        }
        return -1
    }

    fun updateSlotSwapByCenter(activeKey: Long, currentTopLeft: Offset) {
        val curIdx = workingList.indexOfFirst { currentKeySelector(it) == activeKey }
        if (curIdx < 0) return
        val center = Offset(
            x = currentTopLeft.x + cellWidthPx * 0.5f,
            y = currentTopLeft.y + cellHeightPx * 0.5f
        )
        val strideX = cellWidthPx + hGapPx
        val strideY = cellHeightPx + vGapPx
        val targetCol = (center.x / strideX).toInt().coerceIn(0, safeColumns - 1)
        val maxRow = ((workingList.size - 1) / safeColumns).coerceAtLeast(0)
        val targetRow = (center.y / strideY).toInt().coerceIn(0, maxRow)
        val targetIdx = (targetRow * safeColumns + targetCol).coerceIn(0, workingList.lastIndex)

        if (targetIdx != curIdx) {
            // 中心进入目标格子核心区（80% 区域）才触发换位，彻底杜绝边缘往返抖动
            val targetOrigin = slotTopLeftPx(targetIdx)
            val targetCenter = Offset(
                x = targetOrigin.x + cellWidthPx * 0.5f,
                y = targetOrigin.y + cellHeightPx * 0.5f
            )
            val withinCoreX = abs(center.x - targetCenter.x) <= cellWidthPx * 0.42f
            val withinCoreY = abs(center.y - targetCenter.y) <= cellHeightPx * 0.42f
            if (withinCoreX && withinCoreY) {
                val moved = workingList.removeAt(curIdx)
                workingList.add(targetIdx, moved)
                hapticTick(longPress = false)
            }
        }
    }

    // 单个共享的桌面微晃动动画器（仅在编辑态激活微角度，平时 0 开销）
    val infiniteTransition = rememberInfiniteTransition(label = "launcher_jiggle")
    val jigglePhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 145, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggle_phase"
    )

    if (workingList.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .onSizeChanged { sz ->
                if (sz.width > 0) containerWidthPx = sz.width.toFloat()
            }
            .pointerInput(safeColumns, cellHeightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position

                    if (currentEditMode) {
                        // 1. 编辑态下优先精确命中右上角「×」删除角标
                        val badgeIdx = hitTestDeleteBadgeIndex(startPos)
                        if (badgeIdx >= 0) {
                            val badgeItem = workingList[badgeIdx]
                            down.consume()
                            var releasedCleanly = true
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                if ((change.position - startPos).getDistance() > dragSlopPx * 2.8f) {
                                    releasedCleanly = false
                                }
                                change.consume()
                            }
                            if (releasedCleanly) {
                                hapticTick(longPress = false)
                                currentOnDeleteClick(badgeItem)
                            }
                            return@awaitEachGesture
                        }

                        // 2. 编辑态下按住小框本体立即接管手势（防止底部抽屉下滑关闭抢手势），移动即丝滑拖动
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitKey = currentKeySelector(hitItem)
                        down.consume()

                        var startedDragging = false
                        var accumDelta = Offset.Zero
                        val initialSlotOrigin = slotTopLeftPx(hitIdx)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val step = change.positionChange()
                            change.consume()
                            accumDelta += step
                            if (!startedDragging && accumDelta.getDistance() > dragSlopPx) {
                                startedDragging = true
                                draggingKey = hitKey
                                draggedTopLeft = initialSlotOrigin + accumDelta
                                hapticTick(longPress = false)
                            } else if (startedDragging) {
                                draggedTopLeft += step
                                updateSlotSwapByCenter(hitKey, draggedTopLeft)
                            }
                        }

                        if (startedDragging) {
                            draggingKey = null
                            currentOnOrderCommitted(workingList.map(currentKeySelector))
                        }
                    } else {
                        // 3. 普通态：命中格子后等待长按；若未达长按且未发生外部滚动消费，则视为普通单击
                        val hitIdx = hitTestSlotIndex(startPos)
                        if (hitIdx < 0) return@awaitEachGesture
                        val hitItem = workingList[hitIdx]
                        val hitKey = currentKeySelector(hitItem)
                        val longPress = awaitLongPressOrCancellation(down.id)
                        if (longPress != null) {
                            // 触发长按 -> 立即切入微晃动编辑态，且手指不抬起直接连贯开始拖拽！
                            longPress.consume()
                            hapticTick(longPress = true)
                            currentOnEditModeChange(true)

                            val curSlot = workingList.indexOfFirst { currentKeySelector(it) == hitKey }
                            if (curSlot >= 0) {
                                draggingKey = hitKey
                                draggedTopLeft = slotTopLeftPx(curSlot) + (longPress.position - startPos)

                                drag(longPress.id) { change ->
                                    val step = change.positionChange()
                                    change.consume()
                                    draggedTopLeft += step
                                    updateSlotSwapByCenter(hitKey, draggedTopLeft)
                                }

                                draggingKey = null
                                currentOnOrderCommitted(workingList.map(currentKeySelector))
                            }
                        } else {
                            // 未触发长按：确认手指没有滑动滚动，才触发常规单击
                            val lastChange = currentEvent.changes.firstOrNull { it.id == down.id }
                            val movedDist = lastChange?.let { (it.position - startPos).getDistance() } ?: 0f
                            val consumedByScroll = lastChange?.isConsumed == true
                            if (!consumedByScroll && movedDist <= dragSlopPx * 2.2f && lastChange?.pressed == false) {
                                currentOnNormalClick(hitItem)
                            }
                        }
                    }
                }
            }
    ) {
        if (containerWidthPx > 0f) {
            workingList.forEachIndexed { slotIndex, item ->
                val itemKey = keySelector(item)
                key(itemKey) {
                    val isThisDragging = draggingKey == itemKey
                    val targetSlotPx = slotTopLeftPx(slotIndex)
                    val animatedSlotPx by animateOffsetAsState(
                        targetValue = targetSlotPx,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "slot_spring_shift"
                    )

                    val displayOffsetPx = if (isThisDragging) draggedTopLeft else animatedSlotPx
                    val paritySign = if ((itemKey and 1L) == 0L) 1f else -1f
                    val rotationAngle = if (isEditMode && !isThisDragging) {
                        jigglePhase * jiggleDegrees * paritySign
                    } else {
                        0f
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = displayOffsetPx.x.roundToInt(),
                                    y = displayOffsetPx.y.roundToInt()
                                )
                            }
                            .width(cellWidthDp)
                            .height(cellHeight)
                            .zIndex(if (isThisDragging) 30f else 0f)
                            .graphicsLayer {
                                rotationZ = rotationAngle
                                scaleX = if (isThisDragging) 1.07f else 1f
                                scaleY = if (isThisDragging) 1.07f else 1f
                            }
                            .then(
                                if (isThisDragging) {
                                    Modifier
                                        .shadow(8.dp, RoundedCornerShape(cornerRadius))
                                        .border(1.4.dp, WeReadBlue, RoundedCornerShape(cornerRadius))
                                        .clip(RoundedCornerShape(cornerRadius))
                                        .background(WeReadBlueSoft)
                                } else if (isEditMode) {
                                    Modifier
                                        .border(
                                            width = 1.dp,
                                            color = WeReadBlue.copy(alpha = 0.42f),
                                            shape = RoundedCornerShape(cornerRadius)
                                        )
                                        .clip(RoundedCornerShape(cornerRadius))
                                } else {
                                    Modifier.clip(RoundedCornerShape(cornerRadius))
                                }
                            )
                    ) {
                        cellContent(item, isEditMode, isThisDragging)

                        // 编辑态右上角精致小圆「×」删除角标
                        if (isEditMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 3.dp, end = 3.dp)
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF8C919E).copy(alpha = 0.88f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "删除",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
