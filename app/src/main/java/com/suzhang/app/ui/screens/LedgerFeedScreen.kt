package com.suzhang.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.data.preferences.UserPreferencesRepository
import com.suzhang.app.ui.DayTransactionGroup
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.TransactionFilterSpec
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadSearchCapsule
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.components.WeReadWhiteCard
import com.suzhang.app.ui.components.WeReadYearMonthBar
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
import com.suzhang.app.util.DateUtils
import com.suzhang.app.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LedgerFeedScreen(
    uiState: MainUiState,
    onSelectLedger: (Long) -> Unit,
    onSetDefaultLedger: (Long) -> Unit,
    onCreateLedger: (String, LedgerTemplateType) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectYearMonth: (java.time.YearMonth) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onUpdateFilterSpec: (TransactionFilterSpec) -> Unit,
    onResetFilters: () -> Unit,
    onSaveBudget: (Long?, Long) -> Unit,
    onToggleHideAmounts: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit,
    onDuplicateTransaction: (TransactionWithDetails) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onRecordRefund: (TransactionWithDetails, Long, Long, String) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    var showLedgerSheet by remember { mutableStateOf(false) }
    var showCreateLedgerDialog by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var inspectingTx by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var refundingTx by remember { mutableStateOf<TransactionWithDetails?>(null) }

    val currentLedgerLabel = if (uiState.selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID) {
        "全部账本"
    } else {
        uiState.ledgers.firstOrNull { it.id == uiState.selectedLedgerId }?.name
            ?: uiState.activeWriteLedger?.name
            ?: "日常账本"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeReadBackground)
    ) {
        // 顶部简洁栏：微信读书风胶囊搜索框 + 多维筛选按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeReadSearchCapsule(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "搜索分类、备注、账户或 #标签",
                trailingActionText = "$currentLedgerLabel ▾",
                onTrailingActionClick = { showLedgerSheet = true },
                modifier = Modifier.weight(1f)
            )
            val filterCount = uiState.filterSpec.activeCount
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (filterCount > 0) WeReadBlueSoft else WeReadSurfaceGray)
                    .clickable { showFilterSheet = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.FilterList,
                    contentDescription = "多维筛选",
                    tint = if (filterCount > 0) WeReadBlue else WeReadTextSecondary,
                    modifier = Modifier.size(17.dp)
                )
                if (filterCount > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = filterCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeReadBlue
                    )
                }
            }
        }

        // 多条件筛选生效提示条
        if (uiState.filterSpec.isActive || uiState.searchQuery.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "筛选结果：共 ${uiState.filteredCount} 笔",
                    fontSize = 12.sp,
                    color = WeReadTextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "清除筛选",
                    fontSize = 12.sp,
                    color = WeReadBlue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable(onClick = onResetFilters)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 本月收支核心总览纯白卡片 + 月度预算进度条
            item(key = "hero_month_card") {
                WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WeReadYearMonthBar(
                            currentYearMonth = uiState.currentYearMonth,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onSelectYearMonth = onSelectYearMonth,
                            pillBackground = WeReadSurfaceGray
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showLedgerSheet = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentLedgerLabel,
                                fontSize = 13.sp,
                                color = WeReadBlue,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = WeReadBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleHideAmounts,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "隐藏或显示金额",
                                tint = WeReadTextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (currency.isNotEmpty()) "本月支出（$currency）" else "本月支出",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MoneyUtils.formatCents(uiState.monthExpenseCents, uiState.hideAmounts),
                        style = TabularNumberStyles.HeroAmount,
                        color = WeReadTextPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    WeReadThinDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("本月收入", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyUtils.formatCents(uiState.monthIncomeCents, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = WeReadIncomeGreen
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("本月结余", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            val net = uiState.monthIncomeCents - uiState.monthExpenseCents
                            Text(
                                text = MoneyUtils.formatCents(net, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = WeReadTextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HomeBudgetSummaryStrip(
                        budget = uiState.budgetOverview,
                        hideAmounts = uiState.hideAmounts,
                        onClick = { showBudgetSheet = true }
                    )
                }
            }

            // 2. 空状态引导或按日分组纯白流水卡片
            if (uiState.dayGroups.isEmpty()) {
                item(key = "empty_feed") {
                    WeReadWhiteCard(contentPadding = PaddingValues(vertical = 42.dp, horizontal = 20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val hasFilter = uiState.searchQuery.isNotEmpty() || uiState.filterSpec.isActive
                            Text(
                                text = if (hasFilter) "没有符合筛选条件的账单" else "本月还没有记账记录",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = WeReadTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (hasFilter) "可调整筛选条件或清除过滤重试" else "点击右下角「+」3 秒极速记一笔",
                                fontSize = 13.sp,
                                color = WeReadTextTertiary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            if (hasFilter) {
                                WeReadCapsuleChip(
                                    text = "重置筛选条件",
                                    selected = true,
                                    onClick = onResetFilters
                                )
                            } else {
                                WeReadCapsuleChip(
                                    text = "+ 立即记一笔",
                                    selected = true,
                                    onClick = onOpenQuickAdd
                                )
                            }
                        }
                    }
                }
            } else {
                items(uiState.dayGroups, key = { it.date.toEpochDay() }) { group ->
                    DayGroupWhiteCard(
                        group = group,
                        uiState = uiState,
                        onTransactionClick = { inspectingTx = it }
                    )
                }
            }
        }
    }

    // --- 预算设置抽屉 ---
    if (showBudgetSheet) {
        BudgetConfigBottomSheet(
            uiState = uiState,
            onDismiss = { showBudgetSheet = false },
            onSaveBudget = onSaveBudget
        )
    }

    // --- 多维高级筛选抽屉 ---
    if (showFilterSheet) {
        val current = uiState.filterSpec
        var typeOpt by remember(current) { mutableStateOf(current.type) }
        var catOpt by remember(current) { mutableStateOf(current.parentCategoryId) }
        var accOpt by remember(current) { mutableStateOf(current.accountId) }
        var tagOpt by remember(current) { mutableStateOf(current.tagId) }
        var minStr by remember(current) {
            mutableStateOf(current.minAmountCents?.let { MoneyUtils.formatCents(it, withGrouping = false).removeSuffix(".00") } ?: "")
        }
        var maxStr by remember(current) {
            mutableStateOf(current.maxAmountCents?.let { MoneyUtils.formatCents(it, withGrouping = false).removeSuffix(".00") } ?: "")
        }

        val filterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("多条件组合筛选", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        text = "重置",
                        fontSize = 13.sp,
                        color = WeReadBlue,
                        modifier = Modifier.clickable {
                            typeOpt = null
                            catOpt = null
                            accOpt = null
                            tagOpt = null
                            minStr = ""
                            maxStr = ""
                        }
                    )
                }

                Text("交易类型", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val types = listOf(
                        null to "全部",
                        TransactionType.EXPENSE to "支出",
                        TransactionType.INCOME to "收入",
                        TransactionType.TRANSFER to "转账/还款",
                        TransactionType.REFUND to "退款"
                    )
                    types.forEach { (t, label) ->
                        WeReadCapsuleChip(text = label, selected = typeOpt == t, onClick = { typeOpt = t })
                    }
                }

                val parentCats = uiState.activeLedgerCategories.filter { it.parentId == null }
                if (parentCats.isNotEmpty()) {
                    Text("一级分类", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeReadCapsuleChip(text = "全部", selected = catOpt == null, onClick = { catOpt = null })
                        parentCats.forEach { pc ->
                            WeReadCapsuleChip(text = pc.name, selected = catOpt == pc.id, onClick = { catOpt = pc.id })
                        }
                    }
                }

                Text("资金账户", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeReadCapsuleChip(text = "全部", selected = accOpt == null, onClick = { accOpt = null })
                    uiState.accounts.forEach { acc ->
                        WeReadCapsuleChip(text = acc.name, selected = accOpt == acc.id, onClick = { accOpt = acc.id })
                    }
                }

                if (uiState.tags.isNotEmpty()) {
                    Text("标签", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeReadCapsuleChip(text = "全部", selected = tagOpt == null, onClick = { tagOpt = null })
                        uiState.tags.forEach { tg ->
                            WeReadCapsuleChip(text = "#${tg.name}", selected = tagOpt == tg.id, onClick = { tagOpt = tg.id })
                        }
                    }
                }

                Text("金额范围（元）", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = minStr,
                        onValueChange = { minStr = it },
                        placeholder = { Text("最低金额", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text("~", color = WeReadTextTertiary)
                    OutlinedTextField(
                        value = maxStr,
                        onValueChange = { maxStr = it },
                        placeholder = { Text("最高金额", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WeReadBlue)
                        .clickable {
                            val minC = if (minStr.isBlank()) null else MoneyUtils.evaluateExpressionToCents(minStr, allowZero = true)
                            val maxC = if (maxStr.isBlank()) null else MoneyUtils.evaluateExpressionToCents(maxStr, allowZero = true)
                            onUpdateFilterSpec(
                                TransactionFilterSpec(
                                    type = typeOpt,
                                    parentCategoryId = catOpt,
                                    accountId = accOpt,
                                    tagId = tagOpt,
                                    minAmountCents = minC,
                                    maxAmountCents = maxC
                                )
                            )
                            showFilterSheet = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("应用筛选", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // --- 多账本切换与模板新建抽屉 ---
    if (showLedgerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLedgerSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "切换账本",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    WeReadCapsuleChip(
                        text = "+ 新建账本",
                        selected = true,
                        onClick = {
                            showLedgerSheet = false
                            showCreateLedgerDialog = true
                        }
                    )
                }

                Text(
                    text = "资金账户跨账本全局共享余额，分类与收支按账本独立隔离",
                    fontSize = 12.sp,
                    color = WeReadTextTertiary
                )

                val isAllSelected = uiState.selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isAllSelected) WeReadBlueSoft else WeReadBackground)
                        .clickable {
                            onSelectLedger(UserPreferencesRepository.ALL_LEDGERS_ID)
                            showLedgerSheet = false
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinimalIconBadge("book", 6, size = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("全部账本汇总", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("聚合查看所有账本的总收支明细与统计", fontSize = 12.sp, color = WeReadTextTertiary)
                    }
                    if (isAllSelected) {
                        Text("当前", fontSize = 12.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                    }
                }

                uiState.ledgers.forEach { ledger ->
                    val chosen = uiState.selectedLedgerId == ledger.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (chosen) WeReadBlueSoft else WeReadBackground)
                            .clickable {
                                onSelectLedger(ledger.id)
                                showLedgerSheet = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalIconBadge(ledger.iconKey, ledger.colorIndex, size = 36.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ledger.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (ledger.isDefault) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "主账本",
                                        fontSize = 10.sp,
                                        color = WeReadBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (chosen) WeReadCard else WeReadBlueSoft)
                                            .padding(horizontal = 7.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (ledger.isDefault) "默认主账本 · 汇总页记账默认归入" else "独立分类场景账本",
                                fontSize = 12.sp,
                                color = WeReadTextTertiary
                            )
                        }
                        if (!ledger.isDefault) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(WeReadCard)
                                    .clickable {
                                        onSetDefaultLedger(ledger.id)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("设为主账本", fontSize = 11.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                            }
                            if (chosen) {
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                        if (chosen) {
                            Text("当前", fontSize = 12.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showCreateLedgerDialog) {
        CreateLedgerTemplateDialog(
            onDismiss = { showCreateLedgerDialog = false },
            onConfirm = { name, template ->
                onCreateLedger(name, template)
                showCreateLedgerDialog = false
            }
        )
    }

    // --- 账单详情（编辑 / 关联退款冲销 / 删除）底部抽屉 ---
    if (inspectingTx != null) {
        val item = inspectingTx!!
        val tx = item.transaction
        val cat = item.category
        val parentCat = cat?.parentId?.let { uiState.allCategoriesMap[it] }
        val titleText = when (tx.type) {
            TransactionType.TRANSFER -> "${item.account?.name ?: "账户"} → ${item.targetAccount?.name ?: "目标账户"}"
            TransactionType.ADJUSTMENT -> "${item.account?.name ?: "账户"} · 平账校准"
            TransactionType.REFUND -> "退款 · ${cat?.name ?: "冲销支出"}"
            else -> if (parentCat != null) "${parentCat.name} · ${cat.name}" else (cat?.name ?: "未分类")
        }

        ModalBottomSheet(
            onDismissRequest = { inspectingTx = null },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val badgeKey = when (tx.type) {
                        TransactionType.TRANSFER -> "transfer"
                        TransactionType.REFUND -> "refund"
                        TransactionType.ADJUSTMENT -> "adjust"
                        else -> cat?.iconKey ?: "dining"
                    }
                    MinimalIconBadge(badgeKey, cat?.colorIndex ?: 1, size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(titleText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(DateUtils.formatFullDateTime(tx.occurredAt), fontSize = 12.sp, color = WeReadTextTertiary)
                    }
                    val prefix = when (tx.type) {
                        TransactionType.EXPENSE -> "-"
                        TransactionType.INCOME, TransactionType.REFUND -> "+"
                        else -> ""
                    }
                    Text(
                        text = "$prefix$currency${MoneyUtils.formatCents(tx.amountCents, uiState.hideAmounts)}",
                        style = TabularNumberStyles.CardAmount,
                        color = if (tx.type == TransactionType.INCOME || tx.type == TransactionType.REFUND) WeReadIncomeGreen else WeReadTextPrimary
                    )
                }

                WeReadThinDivider()

                DetailLine("资金账户", item.account?.name ?: "-")
                if (tx.type == TransactionType.TRANSFER) {
                    DetailLine("转入账户", item.targetAccount?.name ?: "-")
                }
                if (item.tags.isNotEmpty()) {
                    DetailLine("标签", item.tags.joinToString(" ") { "#${it.name}" })
                }
                if (tx.note.isNotBlank()) {
                    DetailLine("备注", tx.note)
                }
                if (tx.excludeFromStats) {
                    DetailLine("统计规则", "已设置不计入月度收支统计")
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tx.type == TransactionType.EXPENSE || tx.type == TransactionType.INCOME || tx.type == TransactionType.TRANSFER) {
                        ActionPillButton(
                            icon = Icons.Outlined.ContentCopy,
                            text = "复制再记",
                            modifier = Modifier.weight(1f),
                            tint = WeReadBlue,
                            onClick = {
                                val target = item
                                inspectingTx = null
                                onDuplicateTransaction(target)
                            }
                        )
                        ActionPillButton(
                            icon = Icons.Outlined.Edit,
                            text = "编辑",
                            modifier = Modifier.weight(0.9f),
                            onClick = {
                                val target = item
                                inspectingTx = null
                                onEditTransaction(target)
                            }
                        )
                    }
                    if (tx.type == TransactionType.EXPENSE) {
                        ActionPillButton(
                            icon = Icons.Outlined.Replay,
                            text = "退款",
                            modifier = Modifier.weight(0.9f),
                            tint = WeReadBlue,
                            onClick = {
                                val target = item
                                inspectingTx = null
                                refundingTx = target
                            }
                        )
                    }
                    ActionPillButton(
                        icon = Icons.Outlined.DeleteOutline,
                        text = "删除",
                        modifier = Modifier.weight(0.9f),
                        tint = WeReadDangerRed,
                        onClick = {
                            val id = tx.id
                            inspectingTx = null
                            onDeleteTransaction(id)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (refundingTx != null) {
        val original = refundingTx!!
        var refundAmountStr by remember(original) {
            mutableStateOf(MoneyUtils.formatCents(original.transaction.amountCents, withGrouping = false).removeSuffix(".00"))
        }
        var refundAccId by remember(original) { mutableLongStateOf(original.transaction.accountId) }
        var refundNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { refundingTx = null },
            containerColor = WeReadCard,
            title = { Text("记录退款冲销", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "退款将退回所选资金账户，并直接冲减原消费分类支出，不会虚增收入。",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    OutlinedTextField(
                        value = refundAmountStr,
                        onValueChange = { refundAmountStr = it },
                        label = { Text("退款金额") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("退回账户", fontSize = 12.sp, color = WeReadTextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.accounts.take(4).forEach { acc ->
                            WeReadCapsuleChip(
                                text = acc.name,
                                selected = refundAccId == acc.id,
                                onClick = { refundAccId = acc.id }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = refundNote,
                        onValueChange = { refundNote = it },
                        label = { Text("退款备注（可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cents = MoneyUtils.evaluateExpressionToCents(refundAmountStr, allowZero = false)
                        if (cents != null && cents > 0L) {
                            onRecordRefund(original, cents, refundAccId, refundNote)
                            refundingTx = null
                        }
                    }
                ) {
                    Text("确认退款", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { refundingTx = null }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DayGroupWhiteCard(
    group: DayTransactionGroup,
    uiState: MainUiState,
    onTransactionClick: (TransactionWithDetails) -> Unit
) {
    WeReadWhiteCard(contentPadding = PaddingValues(vertical = 10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.headerLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = WeReadTextTertiary,
                modifier = Modifier.weight(1f)
            )
            if (group.dayExpenseCents > 0L) {
                Text(
                    text = "支 ${MoneyUtils.formatCents(group.dayExpenseCents, uiState.hideAmounts)}",
                    style = TabularNumberStyles.SubAmount,
                    color = WeReadTextTertiary
                )
            }
            if (group.dayIncomeCents > 0L) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "收 ${MoneyUtils.formatCents(group.dayIncomeCents, uiState.hideAmounts)}",
                    style = TabularNumberStyles.SubAmount,
                    color = WeReadTextTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        group.items.forEachIndexed { idx, item ->
            if (idx > 0) {
                WeReadThinDivider(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
            }
            TransactionRowItem(
                item = item,
                uiState = uiState,
                onClick = { onTransactionClick(item) }
            )
        }
    }
}

@Composable
private fun TransactionRowItem(
    item: TransactionWithDetails,
    uiState: MainUiState,
    onClick: () -> Unit
) {
    val tx = item.transaction
    val cat = item.category
    val parentCat = cat?.parentId?.let { uiState.allCategoriesMap[it] }

    val (badgeKey, badgeColorIdx, primaryTitle) = when (tx.type) {
        TransactionType.TRANSFER -> Triple(
            "transfer",
            1,
            "${item.account?.name ?: "转出"} → ${item.targetAccount?.name ?: "转入"}"
        )
        TransactionType.ADJUSTMENT -> Triple(
            "adjust",
            6,
            "${item.account?.name ?: "账户"} · 余额校准"
        )
        TransactionType.REFUND -> Triple(
            "refund",
            3,
            "退款 · ${cat?.name ?: "冲销原支出"}"
        )
        else -> {
            val label = if (parentCat != null) "${parentCat.name} · ${cat.name}" else (cat?.name ?: "未分类")
            Triple(cat?.iconKey ?: "dining", cat?.colorIndex ?: 0, label)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinimalIconBadge(
            iconKey = badgeKey,
            colorIndex = badgeColorIdx,
            size = 38.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = primaryTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = WeReadTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.excludeFromStats && tx.type != TransactionType.ADJUSTMENT) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "不计入",
                        fontSize = 10.sp,
                        color = WeReadTextTertiary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(WeReadSurfaceGray)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            val tagStr = item.tags.joinToString(" ") { "#${it.name}" }
            val subPieces = buildList {
                if (tx.note.isNotBlank()) add(tx.note)
                if (tagStr.isNotEmpty()) add(tagStr)
            }.joinToString("  ")

            if (subPieces.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subPieces,
                    fontSize = 12.sp,
                    color = WeReadTextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            val (signPrefix, amountColor) = when (tx.type) {
                TransactionType.EXPENSE -> "-" to WeReadTextPrimary
                TransactionType.INCOME -> "+" to WeReadIncomeGreen
                TransactionType.REFUND -> "+" to WeReadIncomeGreen
                TransactionType.TRANSFER -> "" to WeReadTextSecondary
                TransactionType.ADJUSTMENT -> "" to WeReadTextTertiary
            }
            Text(
                text = "$signPrefix${MoneyUtils.formatCents(tx.amountCents, uiState.hideAmounts)}",
                style = TabularNumberStyles.ListAmount,
                color = amountColor
            )
            Text(
                text = item.account?.name ?: "",
                fontSize = 11.sp,
                color = WeReadTextTertiary
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = WeReadTextTertiary)
        Text(value, fontSize = 13.sp, color = WeReadTextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = WeReadTextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(WeReadSurfaceGray)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = text, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
fun CreateLedgerTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, LedgerTemplateType) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(LedgerTemplateType.TRAVEL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WeReadCard,
        title = { Text("新建场景账本", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("例如：川西旅行 / 新家装修") },
                    label = { Text("账本名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("选择专属二级分类模板", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                LedgerTemplateType.entries.forEach { tpl ->
                    val chosen = selectedTemplate == tpl
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) WeReadBlueSoft else WeReadBackground)
                            .clickable {
                                selectedTemplate = tpl
                                if (name.isBlank()) name = tpl.title
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalIconBadge(tpl.iconKey, tpl.colorIndex, size = 32.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(tpl.subtitle, fontSize = 11.sp, color = WeReadTextTertiary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalName = name.trim().ifEmpty { selectedTemplate.title }
                    onConfirm(finalName, selectedTemplate)
                }
            ) {
                Text("创建并切换", color = WeReadBlue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = WeReadTextSecondary)
            }
        }
    )
}
