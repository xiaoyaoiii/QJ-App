package com.suzhang.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.ui.theme.LocalHapticEnabled
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import kotlin.math.roundToInt

/**
 * 通用纵向手柄拖拽排序列表：
 * 按住右侧「≡」手柄即可顺滑上下拖动排序（带触感微震反馈，且不与外部滚动手势冲突），松手自动持久化顺序。
 */
@Composable
fun <T> DraggableHandleColumn(
    items: List<T>,
    keySelector: (T) -> Long,
    onOrderCommitted: (List<Long>) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 54.dp,
    itemSpacing: Dp = 8.dp,
    rowContent: @Composable RowScope.(T) -> Unit
) {
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current
    val density = LocalDensity.current
    val stridePx = with(density) { (itemHeight + itemSpacing).toPx() }

    val workingList = remember { mutableStateListOf<T>() }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items) {
        if (draggingIndex == -1) {
            workingList.clear()
            workingList.addAll(items)
        }
    }

    fun hapticTick(longPress: Boolean = false) {
        if (hapticEnabled) {
            view.performHapticFeedback(
                if (longPress) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {
        workingList.forEachIndexed { index, item ->
            val itemKey = keySelector(item)
            val isDragging = index == draggingIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragging) dragOffsetY else 0f
                        scaleX = if (isDragging) 1.02f else 1f
                        scaleY = if (isDragging) 1.02f else 1f
                    }
                    .then(
                        if (isDragging) {
                            Modifier
                                .shadow(6.dp, RoundedCornerShape(12.dp))
                                .border(1.2.dp, WeReadBlue, RoundedCornerShape(12.dp))
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDragging) WeReadBlueSoft else WeReadCard)
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowContent(item)

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .pointerInput(itemKey, workingList.size) {
                            detectDragGestures(
                                onDragStart = {
                                    val curIdx = workingList.indexOfFirst { keySelector(it) == itemKey }
                                    if (curIdx >= 0) {
                                        draggingIndex = curIdx
                                        dragOffsetY = 0f
                                        hapticTick(longPress = true)
                                    }
                                },
                                onDragCancel = {
                                    if (draggingIndex >= 0) {
                                        onOrderCommitted(workingList.map(keySelector))
                                    }
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    if (draggingIndex >= 0) {
                                        onOrderCommitted(workingList.map(keySelector))
                                    }
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val curIdx = draggingIndex
                                    if (curIdx < 0) return@detectDragGestures
                                    dragOffsetY += dragAmount.y
                                    val threshold = stridePx * 0.55f
                                    if (dragOffsetY > threshold && curIdx < workingList.lastIndex) {
                                        val moved = workingList.removeAt(curIdx)
                                        workingList.add(curIdx + 1, moved)
                                        draggingIndex = curIdx + 1
                                        dragOffsetY -= stridePx
                                        hapticTick()
                                    } else if (dragOffsetY < -threshold && curIdx > 0) {
                                        val moved = workingList.removeAt(curIdx)
                                        workingList.add(curIdx - 1, moved)
                                        draggingIndex = curIdx - 1
                                        dragOffsetY += stridePx
                                        hapticTick()
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "按住拖动排序",
                        tint = if (isDragging) WeReadBlue else WeReadTextTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * 记账面板 4 列分类网格（单击零延迟秒选，长按直接就地二维拖拽换位置！）。
 */
@Composable
fun DraggableCategoryFourGrid(
    categories: List<CategoryEntity>,
    selectedCategoryId: Long,
    onSelectCategory: (CategoryEntity) -> Unit,
    onOrderCommitted: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current
    val density = LocalDensity.current

    val workingList = remember { mutableStateListOf<CategoryEntity>() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var gridWidthPx by remember { mutableFloatStateOf(1f) }

    val rowHeightDp = 70.dp
    val rowSpacingDp = 8.dp
    val rowStridePx = with(density) { (rowHeightDp + rowSpacingDp).toPx() }

    LaunchedEffect(categories) {
        if (draggingId == null) {
            workingList.clear()
            workingList.addAll(categories)
        }
    }

    fun hapticTick(longPress: Boolean = false) {
        if (hapticEnabled) {
            view.performHapticFeedback(
                if (longPress) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    val columns = 4
    val rowCount = (workingList.size + columns - 1) / columns

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                if (size.width > 0) gridWidthPx = size.width.toFloat()
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(rowSpacingDp)
    ) {
        for (rowIdx in 0 until rowCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (colIdx in 0 until columns) {
                    val flatIdx = rowIdx * columns + colIdx
                    val cat = workingList.getOrNull(flatIdx)
                    if (cat == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isSelected = cat.id == selectedCategoryId
                        val isDragging = cat.id == draggingId
                        val colStridePx = (gridWidthPx / columns.toFloat()).coerceAtLeast(1f)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(rowHeightDp)
                                .zIndex(if (isDragging) 20f else 0f)
                                .graphicsLayer {
                                    translationX = if (isDragging) dragOffset.x else 0f
                                    translationY = if (isDragging) dragOffset.y else 0f
                                    scaleX = if (isDragging) 1.12f else 1f
                                    scaleY = if (isDragging) 1.12f else 1f
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDragging) WeReadBlueSoft else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { onSelectCategory(cat) }
                                .pointerInput(cat.id, workingList.size, colStridePx) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingId = cat.id
                                            dragOffset = Offset.Zero
                                            hapticTick(longPress = true)
                                        },
                                        onDragCancel = {
                                            if (draggingId != null) {
                                                onOrderCommitted(workingList.map { it.id })
                                            }
                                            draggingId = null
                                            dragOffset = Offset.Zero
                                        },
                                        onDragEnd = {
                                            if (draggingId != null) {
                                                onOrderCommitted(workingList.map { it.id })
                                            }
                                            draggingId = null
                                            dragOffset = Offset.Zero
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val curIdx = workingList.indexOfFirst { it.id == cat.id }
                                            if (curIdx < 0) return@detectDragGesturesAfterLongPress

                                            dragOffset += dragAmount
                                            val curCol = curIdx % columns
                                            val curRow = curIdx / columns
                                            val deltaCols = (dragOffset.x / colStridePx).roundToInt()
                                            val deltaRows = (dragOffset.y / rowStridePx).roundToInt()

                                            if (deltaCols != 0 || deltaRows != 0) {
                                                val targetCol = (curCol + deltaCols).coerceIn(0, columns - 1)
                                                val maxRow = ((workingList.size - 1) / columns).coerceAtLeast(0)
                                                val targetRow = (curRow + deltaRows).coerceIn(0, maxRow)
                                                val targetIdx = (targetRow * columns + targetCol).coerceIn(0, workingList.lastIndex)

                                                if (targetIdx != curIdx) {
                                                    val actualNewCol = targetIdx % columns
                                                    val actualNewRow = targetIdx / columns
                                                    val movedItem = workingList.removeAt(curIdx)
                                                    workingList.add(targetIdx, movedItem)
                                                    dragOffset -= Offset(
                                                        x = (actualNewCol - curCol) * colStridePx,
                                                        y = (actualNewRow - curRow) * rowStridePx
                                                    )
                                                    hapticTick()
                                                }
                                            }
                                        }
                                    )
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            MinimalIconBadge(
                                iconKey = cat.iconKey,
                                colorIndex = cat.colorIndex,
                                size = 38.dp,
                                selected = isSelected || isDragging
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cat.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected || isDragging) WeReadBlue else WeReadTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 记账面板横向二级子类胶囊条（单击秒选，长按可左右拖动调换二级子类顺序！）。
 */
@Composable
fun DraggableSubCategoryRow(
    subCategories: List<CategoryEntity>,
    selectedSubId: Long,
    onSelectSub: (CategoryEntity) -> Unit,
    onOrderCommitted: (List<Long>) -> Unit
) {
    val view = LocalView.current
    val hapticEnabled = LocalHapticEnabled.current
    val density = LocalDensity.current
    val approxChipStridePx = with(density) { 74.dp.toPx() }

    val workingList = remember { mutableStateListOf<CategoryEntity>() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(subCategories) {
        if (draggingId == null) {
            workingList.clear()
            workingList.addAll(subCategories)
        }
    }

    fun hapticTick(longPress: Boolean = false) {
        if (hapticEnabled) {
            view.performHapticFeedback(
                if (longPress) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP
            )
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        workingList.forEach { sub ->
            val isDragging = sub.id == draggingId
            val isSelected = sub.id == selectedSubId

            Box(
                modifier = Modifier
                    .zIndex(if (isDragging) 15f else 0f)
                    .graphicsLayer {
                        translationX = if (isDragging) dragOffsetX else 0f
                        scaleX = if (isDragging) 1.08f else 1f
                        scaleY = if (isDragging) 1.08f else 1f
                    }
                    .pointerInput(sub.id, workingList.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingId = sub.id
                                dragOffsetX = 0f
                                hapticTick(longPress = true)
                            },
                            onDragCancel = {
                                if (draggingId != null) onOrderCommitted(workingList.map { it.id })
                                draggingId = null
                                dragOffsetX = 0f
                            },
                            onDragEnd = {
                                if (draggingId != null) onOrderCommitted(workingList.map { it.id })
                                draggingId = null
                                dragOffsetX = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val curIdx = workingList.indexOfFirst { it.id == sub.id }
                                if (curIdx < 0) return@detectDragGesturesAfterLongPress
                                dragOffsetX += dragAmount.x
                                val threshold = approxChipStridePx * 0.6f
                                if (dragOffsetX > threshold && curIdx < workingList.lastIndex) {
                                    val moved = workingList.removeAt(curIdx)
                                    workingList.add(curIdx + 1, moved)
                                    dragOffsetX -= approxChipStridePx
                                    hapticTick()
                                } else if (dragOffsetX < -threshold && curIdx > 0) {
                                    val moved = workingList.removeAt(curIdx)
                                    workingList.add(curIdx - 1, moved)
                                    dragOffsetX += approxChipStridePx
                                    hapticTick()
                                }
                            }
                        )
                    }
            ) {
                WeReadCapsuleChip(
                    text = sub.name,
                    selected = isSelected || isDragging,
                    onClick = { onSelectSub(sub) },
                    backgroundColor = if (isSelected || isDragging) WeReadBlueSoft else WeReadCard
                )
            }
        }
    }
}
