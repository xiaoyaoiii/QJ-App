package com.suzhang.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.components.DraggableHandleColumn
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.MinimalIconCatalog
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.components.WeReadWhiteCard
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.PastelBadgeColors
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
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssetsScreen(
    uiState: MainUiState,
    observeAccountTransactions: (Long) -> Flow<List<TransactionWithDetails>>,
    onToggleHideAmounts: () -> Unit,
    onCalibrateAccount: (Long, Long) -> Unit,
    onRepayCreditAccount: (AccountEntity) -> Unit,
    onCreateAccount: (String, AccountType, Long, String, Int, String, Boolean) -> Unit,
    onUpdateAccount: (Long, String, AccountType, String, Int, String, Boolean) -> Unit,
    onReorderAccounts: (List<Long>) -> Unit,
    onQueryAccountTxCount: (Long, (Int) -> Unit) -> Unit,
    onArchiveAccount: (Long) -> Unit,
    onDeleteAccountPermanently: (Long, Long?) -> Unit,
    onEditTransaction: (TransactionWithDetails) -> Unit
) {
    val currency = LocalCurrencySymbol.current

    var activeAccountDetail by remember { mutableStateOf<AccountEntity?>(null) }
    var calibratingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    // 统一新增 / 编辑弹窗状态（first = null 代表新增，second = 预设 AccountType）
    var accountEditorTarget by remember { mutableStateOf<Pair<AccountEntity?, AccountType>?>(null) }
    var deletingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    var isSortingDebit by remember { mutableStateOf(false) }
    var isSortingCredit by remember { mutableStateOf(false) }

    // 确保 activeAccountDetail 跟随数据库最新值刷新（改名/平账后实时更新）
    val refreshedActiveAccount = remember(activeAccountDetail, uiState.accounts) {
        activeAccountDetail?.let { cur -> uiState.accounts.firstOrNull { it.id == cur.id } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeReadBackground)
    ) {
        // 顶部简洁标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "资产",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = WeReadTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(WeReadSurfaceGray)
                    .clickable { accountEditorTarget = null to AccountType.DEBIT }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "添加账户",
                    tint = WeReadTextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("添加账户", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 净资产总览纯白大卡片
            item(key = "net_worth_hero") {
                WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currency.isNotEmpty()) "净资产（$currency）" else "净资产",
                            fontSize = 13.sp,
                            color = WeReadTextTertiary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onToggleHideAmounts,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "显隐金额",
                                tint = WeReadTextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = MoneyUtils.formatCents(uiState.netWorthCents, uiState.hideAmounts),
                        style = TabularNumberStyles.HeroAmount,
                        color = WeReadTextPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    WeReadThinDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("总资产", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyUtils.formatCents(uiState.totalAssetsCents, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = WeReadTextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("信用待还", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyUtils.formatCents(uiState.totalDebtCents, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = if (uiState.totalDebtCents > 0L) WeReadDangerRed else WeReadTextPrimary
                            )
                        }
                    }
                }
            }

            // 2. 普通资金账户分组卡片（支持组内新增、拖拽排序、点击查看专属明细与编辑删除）
            item(key = "debit_group") {
                AccountSectionCard(
                    title = "资金账户",
                    subtitle = "点击查看流水、校准余额、编辑或删除；点右侧可新增或拖动排序",
                    accounts = uiState.debitAccounts,
                    hideAmounts = uiState.hideAmounts,
                    isCreditGroup = false,
                    isSorting = isSortingDebit,
                    onToggleSort = { isSortingDebit = !isSortingDebit },
                    onAddClick = { accountEditorTarget = null to AccountType.DEBIT },
                    onReorderCommitted = onReorderAccounts,
                    onAccountClick = { activeAccountDetail = it }
                )
            }

            // 3. 信用账户分组卡片（支持组内新增、拖拽排序、点击查看明细、还款及编辑删除）
            item(key = "credit_group") {
                AccountSectionCard(
                    title = "信用账户",
                    subtitle = "显示当前待还欠款，支持新增信用卡/白条、编辑删除及一键还款",
                    accounts = uiState.creditAccounts,
                    hideAmounts = uiState.hideAmounts,
                    isCreditGroup = true,
                    isSorting = isSortingCredit,
                    onToggleSort = { isSortingCredit = !isSortingCredit },
                    onAddClick = { accountEditorTarget = null to AccountType.CREDIT },
                    onReorderCommitted = onReorderAccounts,
                    onAccountClick = { activeAccountDetail = it }
                )
            }
        }
    }

    // --- 单账户专属流水明细 + 校准 / 还款 / 编辑 / 删除 综合底部抽屉 ---
    if (refreshedActiveAccount != null) {
        val acc = refreshedActiveAccount
        val accountTxsFlow = remember(acc.id) { observeAccountTransactions(acc.id) }
        val accountTxs by accountTxsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        ModalBottomSheet(
            onDismissRequest = { activeAccountDetail = null },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(acc.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            if (!acc.includeInNetWorth) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "不计入净资产",
                                    fontSize = 10.sp,
                                    color = WeReadTextTertiary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(WeReadSurfaceGray)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        val subDesc = buildList {
                            add(if (acc.accountType == AccountType.CREDIT) "信用账户（待还）" else "资金账户（余额）")
                            if (acc.note.isNotBlank()) add(acc.note)
                        }.joinToString(" · ")
                        Text(subDesc, fontSize = 12.sp, color = WeReadTextTertiary)
                    }
                    Text(
                        text = "$currency${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}",
                        style = TabularNumberStyles.CardAmount,
                        color = if (acc.accountType == AccountType.CREDIT && acc.balanceCents > 0L) WeReadDangerRed else WeReadTextPrimary
                    )
                }

                // 快捷操作栏：校准余额 · (去还款) · 编辑 · 删除
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountActionChip(
                        icon = Icons.Outlined.Tune,
                        label = if (acc.accountType == AccountType.CREDIT) "校准待还" else "校准余额",
                        modifier = Modifier.weight(1f),
                        onClick = { calibratingAccount = acc }
                    )
                    if (acc.accountType == AccountType.CREDIT) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadBlue)
                                .clickable {
                                    activeAccountDetail = null
                                    onRepayCreditAccount(acc)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("去还款", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                    AccountActionChip(
                        icon = Icons.Outlined.Edit,
                        label = "编辑",
                        modifier = Modifier.weight(0.9f),
                        onClick = { accountEditorTarget = acc to acc.accountType }
                    )
                    AccountActionChip(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "删除",
                        tint = WeReadDangerRed,
                        modifier = Modifier.weight(0.9f),
                        onClick = { deletingAccount = acc }
                    )
                }

                WeReadThinDivider()

                Text(
                    text = "该账户流水明细（共 ${accountTxs.size} 笔）",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WeReadTextSecondary
                )

                if (accountTxs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("该账户暂无记账流水", fontSize = 13.sp, color = WeReadTextTertiary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(accountTxs, key = { it.transaction.id }) { item ->
                            val tx = item.transaction
                            val cat = item.category
                            val parentCat = cat?.parentId?.let { uiState.allCategoriesMap[it] }
                            val title = when (tx.type) {
                                TransactionType.TRANSFER -> "${item.account?.name ?: "账户"} → ${item.targetAccount?.name ?: "账户"}"
                                TransactionType.ADJUSTMENT -> "余额校准平账"
                                TransactionType.REFUND -> "退款 · ${cat?.name ?: "冲销"}"
                                else -> if (parentCat != null) "${parentCat.name} · ${cat.name}" else (cat?.name ?: "未分类")
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (tx.type != TransactionType.ADJUSTMENT) {
                                            activeAccountDetail = null
                                            onEditTransaction(item)
                                        }
                                    }
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MinimalIconBadge(
                                    iconKey = when (tx.type) {
                                        TransactionType.TRANSFER -> "transfer"
                                        TransactionType.ADJUSTMENT -> "adjust"
                                        TransactionType.REFUND -> "refund"
                                        else -> cat?.iconKey ?: "wallet"
                                    },
                                    colorIndex = cat?.colorIndex ?: acc.colorIndex,
                                    size = 32.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sub = buildList {
                                        add(DateUtils.formatFullDateTime(tx.occurredAt))
                                        if (tx.note.isNotBlank()) add(tx.note)
                                    }.joinToString(" · ")
                                    Text(sub, fontSize = 11.sp, color = WeReadTextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                val sign = when (tx.type) {
                                    TransactionType.EXPENSE -> "-"
                                    TransactionType.INCOME, TransactionType.REFUND -> "+"
                                    TransactionType.TRANSFER -> if (tx.accountId == acc.id) "-" else "+"
                                    TransactionType.ADJUSTMENT -> ""
                                }
                                Text(
                                    text = "$sign$currency${MoneyUtils.formatCents(tx.amountCents, uiState.hideAmounts)}",
                                    style = TabularNumberStyles.ListAmount.copy(fontSize = 14.sp),
                                    color = if (sign == "+") WeReadIncomeGreen else WeReadTextPrimary
                                )
                            }
                            WeReadThinDivider()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // --- 一键无污染余额校准弹窗 ---
    if (calibratingAccount != null) {
        val acc = calibratingAccount!!
        var realInput by remember(acc) {
            mutableStateOf(MoneyUtils.formatCents(acc.balanceCents, withGrouping = false).removeSuffix(".00"))
        }
        AlertDialog(
            onDismissRequest = { calibratingAccount = null },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (acc.accountType == AccountType.CREDIT) "校准「${acc.name}」当前待还" else "校准「${acc.name}」当前余额",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "直接输入真实数字即可。系统会自动生成一条平账记录修正差额，且绝不计入月度消费与收入统计。",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    OutlinedTextField(
                        value = realInput,
                        onValueChange = { realInput = it },
                        label = {
                            Text(if (acc.accountType == AccountType.CREDIT) "真实待还金额" else "真实可用余额")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cents = MoneyUtils.evaluateExpressionToCents(realInput, allowZero = true)
                        if (cents != null) {
                            onCalibrateAccount(acc.id, cents)
                            calibratingAccount = null
                        }
                    }
                ) { Text("确认校准", color = WeReadBlue) }
            },
            dismissButton = {
                TextButton(onClick = { calibratingAccount = null }) { Text("取消", color = WeReadTextSecondary) }
            }
        )
    }

    // --- 统一新增 / 编辑账户弹窗（同时支持资金账户与信用账户） ---
    if (accountEditorTarget != null) {
        val (editingAcc, defaultType) = accountEditorTarget!!
        var name by remember(editingAcc) { mutableStateOf(editingAcc?.name.orEmpty()) }
        var accType by remember(editingAcc, defaultType) { mutableStateOf(editingAcc?.accountType ?: defaultType) }
        var initBalanceStr by remember(editingAcc) {
            mutableStateOf(
                if (editingAcc != null) {
                    MoneyUtils.formatCents(editingAcc.balanceCents, withGrouping = false).removeSuffix(".00")
                } else {
                    "0"
                }
            )
        }
        var note by remember(editingAcc) { mutableStateOf(editingAcc?.note.orEmpty()) }
        var includeInNetWorth by remember(editingAcc) { mutableStateOf(editingAcc?.includeInNetWorth ?: true) }
        var colorIdx by remember(editingAcc) { mutableIntStateOf(editingAcc?.colorIndex ?: 1) }
        var iconKey by remember(editingAcc, defaultType) {
            mutableStateOf(editingAcc?.iconKey ?: if (defaultType == AccountType.CREDIT) "card" else "bank")
        }

        val accountIcons = remember {
            MinimalIconCatalog.allItems.filter {
                it.key in setOf("wechat", "alipay", "bank", "cash", "credit", "card", "wallet", "invest", "salary", "shopping", "flight", "home")
            }
        }

        AlertDialog(
            onDismissRequest = { accountEditorTarget = null },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (editingAcc == null) "添加账户" else "编辑「${editingAcc.name}」",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeReadCapsuleChip(
                            text = "资金账户",
                            selected = accType == AccountType.DEBIT,
                            onClick = {
                                accType = AccountType.DEBIT
                                if (editingAcc == null && iconKey == "card") iconKey = "bank"
                            }
                        )
                        WeReadCapsuleChip(
                            text = "信用账户（待还）",
                            selected = accType == AccountType.CREDIT,
                            onClick = {
                                accType = AccountType.CREDIT
                                if (editingAcc == null && iconKey == "bank") iconKey = "card"
                            }
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text(if (accType == AccountType.CREDIT) "例如：招商信用卡 / 京东白条" else "例如：工商储蓄卡 / 零钱通") },
                        label = { Text("账户名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (editingAcc == null) {
                        OutlinedTextField(
                            value = initBalanceStr,
                            onValueChange = { initBalanceStr = it },
                            label = {
                                Text(if (accType == AccountType.CREDIT) "当前待还欠款（元）" else "初始可用余额（元）")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        placeholder = { Text("例如：尾号 8888 / 工资卡") },
                        label = { Text("账户备注（可选）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("计入总净资产统计", fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = includeInNetWorth,
                            onCheckedChange = { includeInNetWorth = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = WeReadBlue)
                        )
                    }

                    Text("图标与配色", fontSize = 12.sp, color = WeReadTextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PastelBadgeColors.indices.forEach { idx ->
                            MinimalIconBadge(
                                iconKey = iconKey,
                                colorIndex = idx,
                                size = 32.dp,
                                selected = colorIdx == idx,
                                modifier = Modifier.clickable { colorIdx = idx }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accountIcons.forEach { item ->
                            WeReadCapsuleChip(
                                text = item.label,
                                selected = iconKey == item.key,
                                onClick = { iconKey = item.key }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isNotEmpty()) {
                            if (editingAcc == null) {
                                val cents = MoneyUtils.evaluateExpressionToCents(initBalanceStr, allowZero = true) ?: 0L
                                onCreateAccount(trimmed, accType, cents, iconKey, colorIdx, note, includeInNetWorth)
                            } else {
                                onUpdateAccount(editingAcc.id, trimmed, accType, iconKey, colorIdx, note, includeInNetWorth)
                            }
                            accountEditorTarget = null
                        }
                    }
                ) { Text("保存", color = WeReadBlue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { accountEditorTarget = null }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }

    // --- 安全删除账户弹窗（支持归档隐藏、或将历史账单无损迁移到其他账户后彻底删除） ---
    if (deletingAccount != null) {
        val target = deletingAccount!!
        var relatedCount by remember(target) { mutableIntStateOf(-1) }
        val otherAccounts = remember(uiState.accounts, target) {
            uiState.accounts.filter { it.id != target.id }
        }
        var migrateToId by remember(otherAccounts) {
            mutableLongStateOf(otherAccounts.firstOrNull()?.id ?: 0L)
        }

        LaunchedEffect(target.id) {
            onQueryAccountTxCount(target.id) { cnt -> relatedCount = cnt }
        }

        AlertDialog(
            onDismissRequest = { deletingAccount = null },
            containerColor = WeReadCard,
            title = { Text("删除账户「${target.name}」", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        relatedCount < 0 -> Text("正在检查关联账单...", fontSize = 13.sp, color = WeReadTextTertiary)
                        relatedCount == 0 -> Text("该账户名下没有关联账单，可直接彻底删除。", fontSize = 13.sp, color = WeReadTextSecondary)
                        else -> {
                            Text(
                                text = "该账户名下共有 $relatedCount 笔历史账单。请选择处理方式：",
                                fontSize = 13.sp,
                                color = WeReadTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            if (otherAccounts.isNotEmpty()) {
                                Text("若需迁移账单后彻底删除，请选择承接账户：", fontSize = 12.sp, color = WeReadTextTertiary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    otherAccounts.forEach { cand ->
                                        WeReadCapsuleChip(
                                            text = cand.name,
                                            selected = migrateToId == cand.id,
                                            onClick = { migrateToId = cand.id }
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WeReadBlueSoft)
                                    .clickable {
                                        onArchiveAccount(target.id)
                                        deletingAccount = null
                                        activeAccountDetail = null
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("仅归档隐藏该账户（保留原账单记录）", fontSize = 13.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                            }

                            if (otherAccounts.isNotEmpty() && migrateToId > 0L) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WeReadSurfaceGray)
                                        .clickable {
                                            onDeleteAccountPermanently(target.id, migrateToId)
                                            deletingAccount = null
                                            activeAccountDetail = null
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val destName = otherAccounts.firstOrNull { it.id == migrateToId }?.name ?: "目标账户"
                                    Text("迁移账单至「$destName」并彻底删除", fontSize = 13.sp, color = WeReadTextPrimary, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (relatedCount >= 0) {
                    TextButton(
                        onClick = {
                            onDeleteAccountPermanently(target.id, null)
                            deletingAccount = null
                            activeAccountDetail = null
                        }
                    ) {
                        Text(
                            text = if (relatedCount == 0) "确认删除" else "连同 $relatedCount 笔账单一并删除",
                            color = WeReadDangerRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAccount = null }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccountActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = WeReadTextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(WeReadSurfaceGray)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
private fun AccountSectionCard(
    title: String,
    subtitle: String,
    accounts: List<AccountEntity>,
    hideAmounts: Boolean,
    isCreditGroup: Boolean,
    isSorting: Boolean,
    onToggleSort: () -> Unit,
    onAddClick: () -> Unit,
    onReorderCommitted: (List<Long>) -> Unit,
    onAccountClick: (AccountEntity) -> Unit
) {
    WeReadWhiteCard(contentPadding = PaddingValues(vertical = 14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = WeReadTextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.sp, color = WeReadTextTertiary)
            }
            if (accounts.size >= 2) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSorting) WeReadBlueSoft else WeReadSurfaceGray)
                        .clickable(onClick = onToggleSort)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapVert,
                        contentDescription = "排序",
                        tint = if (isSorting) WeReadBlue else WeReadTextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = if (isSorting) "完成" else "排序",
                        fontSize = 11.sp,
                        color = if (isSorting) WeReadBlue else WeReadTextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(WeReadSurfaceGray)
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "新增", tint = WeReadBlue, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("新增", fontSize = 11.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (accounts.isEmpty()) {
            Text(
                text = "暂无${title}，点击右上方「+ 新增」创建",
                fontSize = 13.sp,
                color = WeReadTextTertiary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else if (isSorting) {
            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                DraggableHandleColumn(
                    items = accounts,
                    keySelector = { it.id },
                    onOrderCommitted = onReorderCommitted
                ) { acc ->
                    MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = acc.name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = MoneyUtils.formatCents(acc.balanceCents, hideAmounts),
                        style = TabularNumberStyles.SubAmount,
                        color = WeReadTextTertiary
                    )
                }
            }
        } else {
            accounts.forEachIndexed { index, acc ->
                if (index > 0) {
                    WeReadThinDivider(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountClick(acc) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = WeReadTextPrimary)
                        val sub = buildList {
                            add(if (isCreditGroup) "当前待还" else "可用余额")
                            if (acc.note.isNotBlank()) add(acc.note)
                            if (!acc.includeInNetWorth) add("不计入净资产")
                        }.joinToString(" · ")
                        Text(sub, fontSize = 11.sp, color = WeReadTextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = MoneyUtils.formatCents(acc.balanceCents, hideAmounts),
                        style = TabularNumberStyles.ListAmount,
                        color = if (isCreditGroup && acc.balanceCents > 0L) WeReadDangerRed else WeReadTextPrimary
                    )
                }
            }
        }
    }
}
