package com.suzhang.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.ui.BudgetAlertLevel
import com.suzhang.app.ui.BudgetOverviewUi
import com.suzhang.app.ui.CategoryBudgetItemUi
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.TabularNumberStyles
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadDangerRed
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.ui.theme.WeReadWarningAmber
import com.suzhang.app.util.MoneyUtils
import java.util.Locale

fun budgetBarColor(level: BudgetAlertLevel): Color = when (level) {
    BudgetAlertLevel.OVER_BUDGET -> WeReadDangerRed
    BudgetAlertLevel.WARNING -> WeReadWarningAmber
    else -> WeReadBlue
}

/**
 * 首页概览卡片底部的轻量预算进度条与日均可用额度提示。
 */
@Composable
fun HomeBudgetSummaryStrip(
    budget: BudgetOverviewUi,
    hideAmounts: Boolean,
    onClick: () -> Unit
) {
    val currency = LocalCurrencySymbol.current

    if (budget.totalLimitCents <= 0L) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(WeReadBackground)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "暂未设置本月预算",
                fontSize = 12.sp,
                color = WeReadTextTertiary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "+ 设置预算",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = WeReadBlue
            )
        }
        return
    }

    val barColor = budgetBarColor(budget.alertLevel)
    val pctText = String.format(Locale.US, "%.0f%%", (budget.usedRatio * 100f).coerceAtMost(999f))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WeReadBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusLabel = when {
                budget.remainingCents < 0L ->
                    "本月预算已超支 $currency${MoneyUtils.formatCents(-budget.remainingCents, hideAmounts)}"
                budget.alertLevel == BudgetAlertLevel.WARNING ->
                    "预算剩余 $currency${MoneyUtils.formatCents(budget.remainingCents, hideAmounts)}（已用 $pctText）"
                else ->
                    "预算剩余 $currency${MoneyUtils.formatCents(budget.remainingCents, hideAmounts)}"
            }
            Text(
                text = statusLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (budget.alertLevel == BudgetAlertLevel.OVER_BUDGET) WeReadDangerRed else WeReadTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (budget.remainingDaysInMonth > 0 && budget.remainingCents > 0L) {
                Text(
                    text = "日均可用 $currency${MoneyUtils.formatCents(budget.dailyAvailableCents, hideAmounts)}",
                    style = TabularNumberStyles.SubAmount,
                    color = WeReadTextSecondary
                )
            } else {
                Text(
                    text = pctText,
                    style = TabularNumberStyles.SubAmount,
                    color = barColor
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(WeReadCard)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(budget.usedRatio.coerceIn(0.02f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

/**
 * 预算设置底部抽屉：支持设定当前账本的自然月总预算及各一级支出分类预算。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetConfigBottomSheet(
    uiState: MainUiState,
    onDismiss: () -> Unit,
    onSaveBudget: (Long?, Long) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    val ledgerName = uiState.activeWriteLedger?.name ?: "日常账本"
    val bo = uiState.budgetOverview

    // Pair<CategoryId?, Title, CurrentCents>
    var editingTarget by remember { mutableStateOf<Triple<Long?, String, Long>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WeReadCard,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "「$ledgerName」月度预算设置",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "设定后后续月份会自动沿用，无需每月重复填写；输入 0 可清除该项预算。",
                fontSize = 12.sp,
                color = WeReadTextTertiary
            )

            // 月总预算行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WeReadBackground)
                    .clickable {
                        editingTarget = Triple(null, "账本月总预算", bo.totalLimitCents)
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinimalIconBadge("book", 1, size = 36.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("账本月总预算", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (bo.totalLimitCents > 0L) "当前已花 $currency${MoneyUtils.formatCents(bo.spentCents, uiState.hideAmounts)}" else "未设置",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                }
                WeReadCapsuleChip(
                    text = if (bo.totalLimitCents > 0L) "$currency${MoneyUtils.formatCents(bo.totalLimitCents, false)}" else "设置",
                    selected = bo.totalLimitCents > 0L,
                    onClick = {
                        editingTarget = Triple(null, "账本月总预算", bo.totalLimitCents)
                    }
                )
            }

            WeReadThinDivider()
            Text("一级分类分项预算", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(bo.categoryBudgets, key = { it.parentCategory.id }) { item ->
                    CategoryBudgetConfigRow(
                        item = item,
                        currency = currency,
                        hideAmounts = uiState.hideAmounts,
                        onEdit = {
                            editingTarget = Triple(
                                item.parentCategory.id,
                                "「${item.parentCategory.name}」月预算",
                                item.limitCents
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (editingTarget != null) {
        val (catId, title, currentCents) = editingTarget!!
        var amountStr by remember(editingTarget) {
            val init = if (currentCents > 0L) {
                MoneyUtils.formatCents(currentCents, withGrouping = false).removeSuffix(".00")
            } else {
                ""
            }
            mutableStateOf(init)
        }

        AlertDialog(
            onDismissRequest = { editingTarget = null },
            containerColor = WeReadCard,
            title = { Text("设置$title", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("月预算限额（元，填 0 清除）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cents = if (amountStr.trim().isEmpty() || amountStr.trim() == "0") {
                            0L
                        } else {
                            MoneyUtils.evaluateExpressionToCents(amountStr, allowZero = true) ?: 0L
                        }
                        onSaveBudget(catId, cents)
                        editingTarget = null
                    }
                ) { Text("保存", color = WeReadBlue) }
            },
            dismissButton = {
                TextButton(onClick = { editingTarget = null }) { Text("取消", color = WeReadTextSecondary) }
            }
        )
    }
}

@Composable
private fun CategoryBudgetConfigRow(
    item: CategoryBudgetItemUi,
    currency: String,
    hideAmounts: Boolean,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WeReadSurfaceGray.copy(alpha = 0.55f))
            .clickable(onClick = onEdit)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinimalIconBadge(item.parentCategory.iconKey, item.parentCategory.colorIndex, size = 32.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.parentCategory.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "本月已花 $currency${MoneyUtils.formatCents(item.spentCents, hideAmounts)}",
                fontSize = 11.sp,
                color = WeReadTextTertiary
            )
        }
        WeReadCapsuleChip(
            text = if (item.limitCents > 0L) "$currency${MoneyUtils.formatCents(item.limitCents, false).removeSuffix(".00")}" else "+ 设预算",
            selected = item.limitCents > 0L,
            onClick = onEdit
        )
    }
}
