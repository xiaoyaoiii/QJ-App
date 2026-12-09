package com.suzhang.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.data.preferences.UserPreferencesRepository
import com.suzhang.app.ui.BudgetAlertLevel
import com.suzhang.app.ui.DailyBarPoint
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.ParentCategoryStat
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.components.WeReadWhiteCard
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.TabularNumberStyles
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadDangerRed
import com.suzhang.app.ui.theme.WeReadIncomeGreen
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.ui.theme.badgeColorAt
import com.suzhang.app.util.DateUtils
import com.suzhang.app.util.MoneyUtils
import java.time.LocalDate
import java.util.Locale

private enum class StatsTab(val title: String) {
    DONUT("分类构成"),
    TREND("收支趋势"),
    CALENDAR("账单日历"),
    BUDGET_RANK("预算与排行")
}

@Composable
fun StatsScreen(
    uiState: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudget: (Long?, Long) -> Unit,
    onQuickAddForDate: (LocalDate) -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit
) {
    var activeTab by remember { mutableStateOf(StatsTab.DONUT) }
    var showBudgetSheet by remember { mutableStateOf(false) }

    val ledgerScopeName = if (uiState.selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID) {
        "全部账本"
    } else {
        uiState.ledgers.firstOrNull { it.id == uiState.selectedLedgerId }?.name ?: "当前账本"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeReadBackground)
    ) {
        // 顶部通用月份切换 + 账本标识行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(WeReadCard)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "上个月",
                    tint = WeReadTextSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onPreviousMonth)
                )
                Text(
                    text = "${uiState.currentYearMonth.year}年${uiState.currentYearMonth.monthValue}月",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeReadTextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "下个月",
                    tint = WeReadTextSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onNextMonth)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = ledgerScopeName,
                fontSize = 13.sp,
                color = WeReadTextTertiary
            )
        }

        // 参考图二顶部分栏切换条（分类构成 · 收支趋势 · 账单日历 · 预算与排行）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatsTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = tab }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tab.title,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) WeReadBlue else WeReadTextSecondary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (selected) WeReadBlue else Color.Transparent)
                    )
                }
            }
        }

        when (activeTab) {
            StatsTab.DONUT -> DonutBreakdownView(uiState = uiState)
            StatsTab.TREND -> TrendBarChartView(uiState = uiState)
            StatsTab.CALENDAR -> BillCalendarView(
                uiState = uiState,
                onQuickAddForDate = onQuickAddForDate,
                onEditTransaction = onEditTransaction
            )
            StatsTab.BUDGET_RANK -> BudgetAndRankingView(
                uiState = uiState,
                onOpenBudgetConfig = { showBudgetSheet = true },
                onEditTransaction = onEditTransaction
            )
        }
    }

    if (showBudgetSheet) {
        BudgetConfigBottomSheet(
            uiState = uiState,
            onDismiss = { showBudgetSheet = false },
            onSaveBudget = onSaveBudget
        )
    }
}

// ============================================================================
// 1. 环形分类占比图（支持点击大类一键下钻二级分类环形分布）
// ============================================================================
@Composable
private fun DonutBreakdownView(uiState: MainUiState) {
    val currency = LocalCurrencySymbol.current
    var statType by remember { mutableStateOf(CategoryType.EXPENSE) }
    var drilledParentId by remember { mutableLongStateOf(0L) }

    val parentStats = if (statType == CategoryType.EXPENSE) uiState.expenseCategoryStats else uiState.incomeCategoryStats
    val totalCents = if (statType == CategoryType.EXPENSE) uiState.monthExpenseCents else uiState.monthIncomeCents

    val drilledParent: ParentCategoryStat? = remember(parentStats, drilledParentId) {
        parentStats.firstOrNull { it.parentCategory.id == drilledParentId }
    }

    LaunchedEffect(parentStats, statType) {
        if (drilledParentId != 0L && parentStats.none { it.parentCategory.id == drilledParentId }) {
            drilledParentId = 0L
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "donut_card") {
            WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeReadCapsuleChip(
                        text = "支出",
                        selected = statType == CategoryType.EXPENSE,
                        onClick = {
                            statType = CategoryType.EXPENSE
                            drilledParentId = 0L
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    WeReadCapsuleChip(
                        text = "收入",
                        selected = statType == CategoryType.INCOME,
                        onClick = {
                            statType = CategoryType.INCOME
                            drilledParentId = 0L
                        }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (drilledParent != null) {
                        WeReadCapsuleChip(
                            text = "← 返回全部分类",
                            selected = true,
                            onClick = { drilledParentId = 0L }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (parentStats.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("当月暂无分类数据", fontSize = 14.sp, color = WeReadTextTertiary)
                    }
                } else {
                    val slices: List<Pair<Float, Color>> = if (drilledParent == null) {
                        parentStats.map { it.ratioInTotal to badgeColorAt(it.parentCategory.colorIndex) }
                    } else {
                        drilledParent.children.mapIndexed { idx, child ->
                            child.ratioInParent to badgeColorAt(drilledParent.parentCategory.colorIndex + idx)
                        }
                    }

                    val centerTitle = drilledParent?.parentCategory?.name
                        ?: if (statType == CategoryType.EXPENSE) "当月净支出" else "当月总收入"
                    val centerAmountCents = drilledParent?.netAmountCents ?: totalCents

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(206.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DonutRingCanvas(
                            slices = slices,
                            modifier = Modifier.size(186.dp)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 36.dp)
                        ) {
                            Text(centerTitle, fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$currency${MoneyUtils.formatCents(centerAmountCents, uiState.hideAmounts)}",
                                style = TabularNumberStyles.CardAmount,
                                color = WeReadTextPrimary,
                                maxLines = 1
                            )
                            if (drilledParent == null) {
                                Text(
                                    text = "点下方大类下钻二级",
                                    fontSize = 10.sp,
                                    color = WeReadTextTertiary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (drilledParent == null) {
            items(parentStats, key = { it.parentCategory.id }) { stat ->
                val pct = String.format(Locale.US, "%.1f%%", stat.ratioInTotal * 100f)
                WeReadWhiteCard(
                    contentPadding = PaddingValues(15.dp),
                    onClick = { drilledParentId = stat.parentCategory.id }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge(stat.parentCategory.iconKey, stat.parentCategory.colorIndex, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stat.parentCategory.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("$pct · ${stat.count}笔", fontSize = 12.sp, color = WeReadTextTertiary)
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "$currency${MoneyUtils.formatCents(stat.netAmountCents, uiState.hideAmounts)}",
                                    style = TabularNumberStyles.ListAmount
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(WeReadSurfaceGray)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(stat.ratioInTotal.coerceIn(0.03f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(badgeColorAt(stat.parentCategory.colorIndex))
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "drill_header") {
                Text(
                    text = "「${drilledParent.parentCategory.name}」二级分类明细",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeReadTextSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            itemsIndexed(drilledParent.children) { idx, child ->
                val pct = String.format(Locale.US, "%.1f%%", child.ratioInParent * 100f)
                val sliceColor = badgeColorAt(drilledParent.parentCategory.colorIndex + idx)
                WeReadWhiteCard(contentPadding = PaddingValues(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge(
                            iconKey = drilledParent.parentCategory.iconKey,
                            colorIndex = drilledParent.parentCategory.colorIndex + idx,
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(child.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(pct, fontSize = 12.sp, color = WeReadTextTertiary)
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "$currency${MoneyUtils.formatCents(child.netAmountCents, uiState.hideAmounts)}",
                                    style = TabularNumberStyles.ListAmount
                                )
                            }
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(WeReadSurfaceGray)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(child.ratioInParent.coerceIn(0.03f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(sliceColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutRingCanvas(
    slices: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 28.dp.toPx()
        val diameter = size.minDimension - strokePx
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)

        var startAngle = -90f
        val gapDegrees = if (slices.size > 1) 2.2f else 0f
        val totalRatio = slices.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(0.001f)

        slices.forEach { (ratio, color) ->
            val rawSweep = (ratio / totalRatio) * 360f
            val sweep = (rawSweep - gapDegrees).coerceAtLeast(1.2f)
            drawArc(
                color = color,
                startAngle = startAngle + gapDegrees / 2f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )
            startAngle += rawSweep
        }
    }
}

// ============================================================================
// 2. 收支趋势图（月度每日柱状趋势 / 年度 1~12 月柱状趋势）
// ============================================================================
@Composable
private fun TrendBarChartView(uiState: MainUiState) {
    val currency = LocalCurrencySymbol.current
    var isYearly by remember { mutableStateOf(false) }
    var showIncomeBars by remember { mutableStateOf(false) }

    var selectedDayIndex by remember(uiState.currentYearMonth) {
        val defIdx = if (uiState.currentYearMonth == java.time.YearMonth.now()) {
            (LocalDate.now().dayOfMonth - 1).coerceAtLeast(0)
        } else {
            0
        }
        mutableIntStateOf(defIdx)
    }
    var selectedMonthIndex by remember(uiState.currentYearMonth.year) {
        mutableIntStateOf((uiState.currentYearMonth.monthValue - 1).coerceIn(0, 11))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "trend_main_card") {
            WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeReadCapsuleChip(
                        text = "月趋势（按日）",
                        selected = !isYearly,
                        onClick = { isYearly = false }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    WeReadCapsuleChip(
                        text = "年趋势（12个月）",
                        selected = isYearly,
                        onClick = { isYearly = true }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    WeReadCapsuleChip(
                        text = if (showIncomeBars) "看收入" else "看支出",
                        selected = showIncomeBars,
                        onClick = { showIncomeBars = !showIncomeBars }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!isYearly) {
                    val points = uiState.dailyPoints
                    val safeIdx = selectedDayIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
                    val activePoint = points.getOrNull(safeIdx)
                    val values = points.map { if (showIncomeBars) it.incomeCents else it.expenseCents }
                    val maxVal = (values.maxOrNull() ?: 0L).coerceAtLeast(100L)

                    if (activePoint != null) {
                        Text(
                            text = "${uiState.currentYearMonth.monthValue}月${activePoint.dayOfMonth}日",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                        Text(
                            text = "${if (showIncomeBars) "当日收入" else "当日支出"} $currency${
                                MoneyUtils.formatCents(
                                    if (showIncomeBars) activePoint.incomeCents else activePoint.expenseCents,
                                    uiState.hideAmounts
                                )
                            }",
                            style = TabularNumberStyles.CardAmount,
                            color = if (showIncomeBars) WeReadIncomeGreen else WeReadTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 每日柱状图
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        values.forEachIndexed { idx, v ->
                            val frac = if (v <= 0L) 0.03f else (v.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                            val isSelected = idx == safeIdx
                            val barColor = when {
                                v <= 0L -> WeReadSurfaceGray
                                isSelected -> if (showIncomeBars) WeReadIncomeGreen else WeReadBlue
                                else -> if (showIncomeBars) WeReadIncomeGreen.copy(alpha = 0.38f) else WeReadBlue.copy(alpha = 0.35f)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { selectedDayIndex = idx },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(frac)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1日", fontSize = 10.sp, color = WeReadTextTertiary)
                        Text("10日", fontSize = 10.sp, color = WeReadTextTertiary)
                        Text("20日", fontSize = 10.sp, color = WeReadTextTertiary)
                        Text("${points.size}日", fontSize = 10.sp, color = WeReadTextTertiary)
                    }
                } else {
                    val mPoints = uiState.yearlyPoints
                    val safeIdx = selectedMonthIndex.coerceIn(0, 11)
                    val activeM = mPoints.getOrNull(safeIdx)
                    val values = mPoints.map { if (showIncomeBars) it.incomeCents else it.expenseCents }
                    val maxVal = (values.maxOrNull() ?: 0L).coerceAtLeast(100L)

                    if (activeM != null) {
                        Text(
                            text = "${uiState.currentYearMonth.year}年${activeM.month}月",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                        Text(
                            text = "${if (showIncomeBars) "当月收入" else "当月支出"} $currency${
                                MoneyUtils.formatCents(
                                    if (showIncomeBars) activeM.incomeCents else activeM.expenseCents,
                                    uiState.hideAmounts
                                )
                            }",
                            style = TabularNumberStyles.CardAmount,
                            color = if (showIncomeBars) WeReadIncomeGreen else WeReadTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        values.forEachIndexed { idx, v ->
                            val frac = if (v <= 0L) 0.03f else (v.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                            val isSelected = idx == safeIdx
                            val barColor = when {
                                v <= 0L -> WeReadSurfaceGray
                                isSelected -> if (showIncomeBars) WeReadIncomeGreen else WeReadBlue
                                else -> if (showIncomeBars) WeReadIncomeGreen.copy(alpha = 0.4f) else WeReadBlue.copy(alpha = 0.35f)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { selectedMonthIndex = idx },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(barColor)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${idx + 1}月",
                                    fontSize = 10.sp,
                                    color = if (isSelected) WeReadBlue else WeReadTextTertiary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // 趋势关键指标双列小卡
        item(key = "trend_metrics") {
            if (!isYearly) {
                val daysElapsed = if (uiState.currentYearMonth == java.time.YearMonth.now()) {
                    LocalDate.now().dayOfMonth.coerceAtLeast(1)
                } else {
                    uiState.currentYearMonth.lengthOfMonth()
                }
                val dailyAvg = uiState.monthExpenseCents / daysElapsed
                val peakDay = uiState.dailyPoints.maxByOrNull { it.expenseCents }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WeReadWhiteCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                        Text("当月日均支出", fontSize = 12.sp, color = WeReadTextTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$currency${MoneyUtils.formatCents(dailyAvg, uiState.hideAmounts)}",
                            style = TabularNumberStyles.ListAmount
                        )
                    }
                    WeReadWhiteCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = if (peakDay != null && peakDay.expenseCents > 0L) "单日最高（${peakDay.dayOfMonth}日）" else "单日最高",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$currency${MoneyUtils.formatCents(peakDay?.expenseCents ?: 0L, uiState.hideAmounts)}",
                            style = TabularNumberStyles.ListAmount
                        )
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WeReadWhiteCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                        Text("全年累计支出", fontSize = 12.sp, color = WeReadTextTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$currency${MoneyUtils.formatCents(uiState.yearExpenseCents, uiState.hideAmounts)}",
                            style = TabularNumberStyles.ListAmount
                        )
                    }
                    WeReadWhiteCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                        Text("全年累计结余", fontSize = 12.sp, color = WeReadTextTertiary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$currency${MoneyUtils.formatCents(uiState.yearIncomeCents - uiState.yearExpenseCents, uiState.hideAmounts)}",
                            style = TabularNumberStyles.ListAmount
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. 账单日历视图（每日热力格子 + 点击联动当日明细 + 一键补记该天）
// ============================================================================
@Composable
private fun BillCalendarView(
    uiState: MainUiState,
    onQuickAddForDate: (LocalDate) -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    val ym = uiState.currentYearMonth

    var selectedDate by remember(ym) {
        val initDate = if (ym == java.time.YearMonth.now()) LocalDate.now() else ym.atDay(1)
        mutableStateOf(initDate)
    }

    val firstDayOffset = (ym.atDay(1).dayOfWeek.value - 1).coerceIn(0, 6) // 周一=0 .. 周日=6
    val maxDayExpense = (uiState.dailyPoints.maxOfOrNull { it.expenseCents } ?: 0L).coerceAtLeast(1L)
    val selectedDayPoint: DailyBarPoint? = uiState.dailyPoints.firstOrNull { it.date == selectedDate }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "calendar_grid_card") {
            WeReadWhiteCard(contentPadding = PaddingValues(14.dp)) {
                // 星期表头
                val weekHeaders = listOf("一", "二", "三", "四", "五", "六", "日")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekHeaders.forEach { w ->
                        Text(
                            text = w,
                            fontSize = 12.sp,
                            color = WeReadTextTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val totalCells = firstDayOffset + uiState.dailyPoints.size
                val rows = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayIdx = cellIndex - firstDayOffset
                                val point = uiState.dailyPoints.getOrNull(dayIdx)
                                if (point == null) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val isSelected = point.date == selectedDate
                                    val isToday = point.date == LocalDate.now()
                                    val heatAlpha = if (point.expenseCents > 0L) {
                                        (0.08f + 0.20f * (point.expenseCents.toFloat() / maxDayExpense.toFloat()))
                                            .coerceIn(0.08f, 0.28f)
                                    } else {
                                        0f
                                    }

                                    val cellBg = when {
                                        isSelected -> WeReadBlueSoft
                                        heatAlpha > 0f -> WeReadBlue.copy(alpha = heatAlpha)
                                        else -> WeReadBackground.copy(alpha = 0.65f)
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.86f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cellBg)
                                            .then(
                                                if (isSelected) Modifier.border(1.5.dp, WeReadBlue, RoundedCornerShape(10.dp))
                                                else Modifier
                                            )
                                            .clickable { selectedDate = point.date }
                                            .padding(horizontal = 2.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isToday) "今" else point.dayOfMonth.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected || isToday) WeReadBlue else WeReadTextPrimary
                                        )
                                        if (point.expenseCents > 0L) {
                                            Text(
                                                text = formatCompactCalendarAmount(point.expenseCents, uiState.hideAmounts, "-"),
                                                fontSize = 9.sp,
                                                color = WeReadTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                        } else if (point.incomeCents > 0L) {
                                            Text(
                                                text = formatCompactCalendarAmount(point.incomeCents, uiState.hideAmounts, "+"),
                                                fontSize = 9.sp,
                                                color = WeReadIncomeGreen,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(10.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 选中日期的收支汇总与「补记这天」入口
        item(key = "selected_day_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateUtils.formatDayGroupHeader(selectedDate),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeReadTextPrimary
                    )
                    val exp = selectedDayPoint?.expenseCents ?: 0L
                    val inc = selectedDayPoint?.incomeCents ?: 0L
                    Text(
                        text = "支出 $currency${MoneyUtils.formatCents(exp, uiState.hideAmounts)}  ·  收入 $currency${MoneyUtils.formatCents(inc, uiState.hideAmounts)}",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                }
                WeReadCapsuleChip(
                    text = "+ 补记这天",
                    selected = true,
                    onClick = { onQuickAddForDate(selectedDate) }
                )
            }
        }

        val dayItems = selectedDayPoint?.items.orEmpty()
        if (dayItems.isEmpty()) {
            item(key = "selected_day_empty") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 28.dp, horizontal = 16.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("当日没有记账流水", fontSize = 13.sp, color = WeReadTextTertiary)
                    }
                }
            }
        } else {
            item(key = "selected_day_list") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 6.dp)) {
                    dayItems.forEachIndexed { idx, item ->
                        if (idx > 0) {
                            WeReadThinDivider(modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                        }
                        SimpleSummaryTxRow(
                            item = item,
                            uiState = uiState,
                            rankNumber = null,
                            onClick = { onEditTransaction(item) }
                        )
                    }
                }
            }
        }
    }
}

private fun formatCompactCalendarAmount(cents: Long, hide: Boolean, sign: String): String {
    if (hide) return "**"
    val yuan = cents / 100
    return when {
        yuan >= 10000 -> "${sign}${yuan / 1000}k"
        yuan > 0 -> "$sign$yuan"
        else -> "${sign}0.${cents / 10}"
    }
}

// ============================================================================
// 4. 预算执行看板 + 大额消费排行榜（参考图 3 热听榜大数字序号风格）
// ============================================================================
@Composable
private fun BudgetAndRankingView(
    uiState: MainUiState,
    onOpenBudgetConfig: () -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    val bo = uiState.budgetOverview
    var rankYearly by remember { mutableStateOf(false) }

    val rankItems = if (rankYearly) uiState.topYearExpenses else uiState.topMonthExpenses

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 总预算执行卡片
        item(key = "budget_hero") {
            WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "月度预算看板",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    WeReadCapsuleChip(
                        text = if (bo.totalLimitCents > 0L) "调整预算" else "+ 设置预算",
                        selected = true,
                        onClick = onOpenBudgetConfig
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (bo.totalLimitCents <= 0L) {
                    Text(
                        text = "设置月度总预算与分类预算后，系统会自动为你换算每天还可支配的金额并在接近限额时温和提醒。",
                        fontSize = 13.sp,
                        color = WeReadTextTertiary
                    )
                } else {
                    val barColor = budgetBarColor(bo.alertLevel)
                    Text(
                        text = if (bo.remainingCents >= 0L) "剩余可用预算" else "已超出月总预算",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$currency${MoneyUtils.formatCents(kotlin.math.abs(bo.remainingCents), uiState.hideAmounts)}",
                        style = TabularNumberStyles.HeroAmount,
                        color = if (bo.remainingCents < 0L) WeReadDangerRed else WeReadTextPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(WeReadSurfaceGray)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bo.usedRatio.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("总预算", fontSize = 11.sp, color = WeReadTextTertiary)
                            Text(
                                text = "$currency${MoneyUtils.formatCents(bo.totalLimitCents, uiState.hideAmounts)}",
                                style = TabularNumberStyles.ListAmount.copy(fontSize = 14.sp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("当月已用", fontSize = 11.sp, color = WeReadTextTertiary)
                            Text(
                                text = "$currency${MoneyUtils.formatCents(bo.spentCents, uiState.hideAmounts)}",
                                style = TabularNumberStyles.ListAmount.copy(fontSize = 14.sp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("剩余日均可用", fontSize = 11.sp, color = WeReadTextTertiary)
                            Text(
                                text = "$currency${MoneyUtils.formatCents(bo.dailyAvailableCents, uiState.hideAmounts)}",
                                style = TabularNumberStyles.ListAmount.copy(fontSize = 14.sp),
                                color = WeReadBlue
                            )
                        }
                    }

                    val activeCatBudgets = bo.categoryBudgets.filter { it.limitCents > 0L }
                    if (activeCatBudgets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WeReadThinDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("分项分类预算进度", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))

                        activeCatBudgets.forEach { cb ->
                            val cbColor = budgetBarColor(cb.alertLevel)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MinimalIconBadge(cb.parentCategory.iconKey, cb.parentCategory.colorIndex, size = 26.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(cb.parentCategory.name, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                    val subLabel = if (cb.remainingCents >= 0L) {
                                        "剩 $currency${MoneyUtils.formatCents(cb.remainingCents, uiState.hideAmounts)} / $currency${MoneyUtils.formatCents(cb.limitCents, uiState.hideAmounts).removeSuffix(".00")}"
                                    } else {
                                        "超支 $currency${MoneyUtils.formatCents(-cb.remainingCents, uiState.hideAmounts)}"
                                    }
                                    Text(
                                        text = subLabel,
                                        fontSize = 12.sp,
                                        color = if (cb.alertLevel == BudgetAlertLevel.OVER_BUDGET) WeReadDangerRed else WeReadTextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(WeReadSurfaceGray)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(cb.usedRatio.coerceIn(0.02f, 1f))
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(cbColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. 大额消费排行榜（参考图 3 底部「热听榜 1 / 2」排版气质）
        item(key = "ranking_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "大额消费排行",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = WeReadTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                WeReadCapsuleChip(
                    text = "当月",
                    selected = !rankYearly,
                    onClick = { rankYearly = false }
                )
                Spacer(modifier = Modifier.width(6.dp))
                WeReadCapsuleChip(
                    text = "本年",
                    selected = rankYearly,
                    onClick = { rankYearly = true }
                )
            }
        }

        if (rankItems.isEmpty()) {
            item(key = "rank_empty") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 32.dp, horizontal = 16.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("暂无支出排行数据", fontSize = 13.sp, color = WeReadTextTertiary)
                    }
                }
            }
        } else {
            item(key = "rank_list_card") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 8.dp)) {
                    rankItems.forEachIndexed { index, item ->
                        if (index > 0) {
                            WeReadThinDivider(modifier = Modifier.padding(start = 74.dp, end = 16.dp))
                        }
                        SimpleSummaryTxRow(
                            item = item,
                            uiState = uiState,
                            rankNumber = index + 1,
                            onClick = { onEditTransaction(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleSummaryTxRow(
    item: TransactionWithDetails,
    uiState: MainUiState,
    rankNumber: Int?,
    onClick: () -> Unit
) {
    val currency = LocalCurrencySymbol.current
    val tx = item.transaction
    val cat = item.category
    val parentCat = cat?.parentId?.let { uiState.allCategoriesMap[it] }
    val title = when (tx.type) {
        TransactionType.TRANSFER -> "${item.account?.name ?: "账户"} → ${item.targetAccount?.name ?: "账户"}"
        TransactionType.REFUND -> "退款 · ${cat?.name ?: "冲销"}"
        TransactionType.ADJUSTMENT -> "${item.account?.name ?: "账户"} · 校准"
        else -> if (parentCat != null) "${parentCat.name} · ${cat.name}" else (cat?.name ?: "未分类")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rankNumber != null) {
            Text(
                text = rankNumber.toString(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (rankNumber <= 3) WeReadBlue else WeReadTextTertiary,
                modifier = Modifier.width(24.dp)
            )
        }
        MinimalIconBadge(
            iconKey = when (tx.type) {
                TransactionType.TRANSFER -> "transfer"
                TransactionType.REFUND -> "refund"
                TransactionType.ADJUSTMENT -> "adjust"
                else -> cat?.iconKey ?: "dining"
            },
            colorIndex = cat?.colorIndex ?: 1,
            size = 36.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val metaText = buildList {
                add(DateUtils.formatShortDateLabel(tx.occurredAt))
                if (tx.note.isNotBlank()) add(tx.note)
            }.joinToString(" · ")
            Text(metaText, fontSize = 11.sp, color = WeReadTextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.width(8.dp))
        val prefix = when (tx.type) {
            TransactionType.EXPENSE -> "-"
            TransactionType.INCOME, TransactionType.REFUND -> "+"
            else -> ""
        }
        Text(
            text = "$prefix$currency${MoneyUtils.formatCents(tx.amountCents, uiState.hideAmounts)}",
            style = TabularNumberStyles.ListAmount,
            color = if (tx.type == TransactionType.INCOME || tx.type == TransactionType.REFUND) WeReadIncomeGreen else WeReadTextPrimary
        )
    }
}
