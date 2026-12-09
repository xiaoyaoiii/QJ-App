package com.suzhang.app.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.domain.capture.TransactionDraft
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.TabularNumberStyles
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadIncomeGreen
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.util.DateUtils
import com.suzhang.app.util.MoneyUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickRecordSheet(
    uiState: MainUiState,
    editingTransaction: TransactionWithDetails? = null,
    presetTransferTargetAccount: AccountEntity? = null,
    presetInitialDate: LocalDate? = null,
    onDismiss: () -> Unit,
    onSaveDraft: (TransactionDraft, Boolean) -> Unit, // Boolean = keepOpenForAnother
    onQuickCreateSubCategory: (Long, CategoryType, String, String, Int, (Long) -> Unit) -> Unit,
    onQuickCreateTag: (String, (Long) -> Unit) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeLedgerId = editingTransaction?.transaction?.ledgerId
        ?: uiState.activeWriteLedger?.id
        ?: uiState.ledgers.firstOrNull()?.id
        ?: 1L

    val initialType = when {
        presetTransferTargetAccount != null -> TransactionType.TRANSFER
        editingTransaction != null && (
            editingTransaction.transaction.type == TransactionType.EXPENSE ||
                editingTransaction.transaction.type == TransactionType.INCOME ||
                editingTransaction.transaction.type == TransactionType.TRANSFER
            ) -> editingTransaction.transaction.type
        else -> TransactionType.EXPENSE
    }

    var txType by remember(editingTransaction, presetTransferTargetAccount) {
        mutableStateOf(initialType)
    }

    var expression by remember(editingTransaction, presetTransferTargetAccount) {
        val initStr = when {
            editingTransaction != null ->
                MoneyUtils.formatCents(editingTransaction.transaction.amountCents, withGrouping = false)
                    .removeSuffix(".00")
            presetTransferTargetAccount != null && presetTransferTargetAccount.balanceCents > 0L ->
                MoneyUtils.formatCents(presetTransferTargetAccount.balanceCents, withGrouping = false)
                    .removeSuffix(".00")
            else -> ""
        }
        mutableStateOf(initStr)
    }

    var note by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.transaction?.note.orEmpty())
    }

    var occurredAt by remember(editingTransaction, presetInitialDate) {
        val baseMillis = editingTransaction?.transaction?.occurredAt
            ?: presetInitialDate?.let { DateUtils.withReplacedDateKeepingTime(System.currentTimeMillis(), it) }
            ?: System.currentTimeMillis()
        mutableLongStateOf(baseMillis)
    }

    var excludeFromStats by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.transaction?.excludeFromStats ?: false)
    }

    // 资金账户默认值（优先编辑项 -> 上次使用 -> 首个普通账户）
    val defaultSourceAccId = remember(uiState.accounts, uiState.lastUsedAccountId, editingTransaction, presetTransferTargetAccount) {
        editingTransaction?.transaction?.accountId
            ?: if (presetTransferTargetAccount != null) {
                uiState.debitAccounts.firstOrNull()?.id ?: uiState.accounts.firstOrNull()?.id ?: 0L
            } else {
                uiState.accounts.firstOrNull { it.id == uiState.lastUsedAccountId }?.id
                    ?: uiState.accounts.firstOrNull()?.id
                    ?: 0L
            }
    }
    var selectedAccountId by remember(defaultSourceAccId) { mutableLongStateOf(defaultSourceAccId) }

    val defaultTargetAccId = remember(uiState.accounts, editingTransaction, presetTransferTargetAccount, selectedAccountId) {
        presetTransferTargetAccount?.id
            ?: editingTransaction?.transaction?.targetAccountId
            ?: uiState.accounts.firstOrNull { it.id != selectedAccountId }?.id
            ?: 0L
    }
    var selectedTargetAccountId by remember(defaultTargetAccId) { mutableLongStateOf(defaultTargetAccId) }

    // 当前账本分类树
    val ledgerCategories = remember(uiState.allCategoriesMap, activeLedgerId, txType) {
        val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        uiState.allCategoriesMap.values
            .filter { it.ledgerId == activeLedgerId && it.type == catType && !it.isArchived }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }

    val parentCategories = remember(ledgerCategories) {
        ledgerCategories.filter { it.parentId == null }
    }

    var selectedParentId by remember(editingTransaction, txType, parentCategories) {
        val editCat = editingTransaction?.category
        val initParent = when {
            editCat != null && editCat.parentId != null -> editCat.parentId
            editCat != null -> editCat.id
            else -> parentCategories.firstOrNull()?.id ?: 0L
        }
        mutableLongStateOf(initParent)
    }

    var selectedSubCategoryId by remember(editingTransaction, txType) {
        val editCat = editingTransaction?.category
        val initSub = if (editCat != null && editCat.parentId != null) editCat.id else 0L
        mutableLongStateOf(initSub)
    }

    LaunchedEffect(parentCategories, txType) {
        if (parentCategories.none { it.id == selectedParentId }) {
            selectedParentId = parentCategories.firstOrNull()?.id ?: 0L
            selectedSubCategoryId = 0L
        }
    }

    val currentSubCategories = remember(ledgerCategories, selectedParentId) {
        ledgerCategories.filter { it.parentId == selectedParentId }
    }

    val selectedTagIds = remember(editingTransaction) {
        mutableStateListOf<Long>().apply {
            editingTransaction?.tags?.map { it.id }?.let { addAll(it) }
        }
    }

    var showAccountPickerForSource by remember { mutableStateOf<Boolean?>(null) } // true=source, false=target
    var showDatePicker by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showNewSubCatDialog by remember { mutableStateOf(false) }
    var validationTip by remember { mutableStateOf<String?>(null) }

    fun submit(keepOpenForAnother: Boolean) {
        val cents = MoneyUtils.evaluateExpressionToCents(expression, allowZero = false)
        if (cents == null || cents <= 0L) {
            validationTip = "请输入大于 0 的金额"
            return
        }
        if (selectedAccountId <= 0L) {
            validationTip = "请先选择资金账户"
            return
        }
        if (txType == TransactionType.TRANSFER) {
            if (selectedTargetAccountId <= 0L || selectedTargetAccountId == selectedAccountId) {
                validationTip = "转出与转入账户不能相同"
                return
            }
        }
        val finalCatId = when {
            txType == TransactionType.TRANSFER -> null
            selectedSubCategoryId > 0L -> selectedSubCategoryId
            selectedParentId > 0L -> selectedParentId
            else -> null
        }

        val draft = TransactionDraft(
            editingTransactionId = editingTransaction?.transaction?.id,
            ledgerId = activeLedgerId,
            type = txType,
            amountCents = cents,
            categoryId = finalCatId,
            accountId = selectedAccountId,
            targetAccountId = if (txType == TransactionType.TRANSFER) selectedTargetAccountId else null,
            tagIds = selectedTagIds.toList(),
            occurredAt = occurredAt,
            note = note,
            excludeFromStats = excludeFromStats
        )
        onSaveDraft(draft, keepOpenForAnother)
        if (keepOpenForAnother) {
            expression = ""
            note = ""
            selectedTagIds.clear()
            validationTip = "已记一笔，可继续输入下一笔"
        }
    }

    val activeCatForBadge = remember(selectedParentId, selectedSubCategoryId, ledgerCategories) {
        ledgerCategories.firstOrNull { it.id == selectedSubCategoryId }
            ?: ledgerCategories.firstOrNull { it.id == selectedParentId }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WeReadCard,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // 1. 顶部微信读书风简洁切换栏（支出 · 收入 · 转账）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(36.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TypeSwitchTab("支出", txType == TransactionType.EXPENSE) {
                        txType = TransactionType.EXPENSE
                        validationTip = null
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    TypeSwitchTab("收入", txType == TransactionType.INCOME) {
                        txType = TransactionType.INCOME
                        validationTip = null
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    TypeSwitchTab("转账/还款", txType == TransactionType.TRANSFER) {
                        txType = TransactionType.TRANSFER
                        validationTip = null
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "关闭",
                        tint = WeReadTextSecondary
                    )
                }
            }

            WeReadThinDivider()

            // 2. 金额与备注展示行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (txType == TransactionType.TRANSFER) {
                    MinimalIconBadge(iconKey = "transfer", colorIndex = 1, size = 38.dp)
                } else {
                    MinimalIconBadge(
                        iconKey = activeCatForBadge?.iconKey ?: "dining",
                        colorIndex = activeCatForBadge?.colorIndex ?: 0,
                        size = 38.dp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (note.isEmpty()) {
                        Text(
                            text = if (txType == TransactionType.TRANSFER) "添加转账/还款备注..." else "点此填写备注...",
                            color = WeReadTextTertiary,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        singleLine = true,
                        textStyle = TextStyle(color = WeReadTextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(WeReadBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val amountColor = when (txType) {
                    TransactionType.INCOME -> WeReadIncomeGreen
                    TransactionType.TRANSFER -> WeReadBlue
                    else -> WeReadTextPrimary
                }
                Text(
                    text = "$currency ${expression.ifEmpty { "0.00" }}".trim(),
                    style = TabularNumberStyles.HeroAmount.copy(fontSize = 26.sp),
                    color = amountColor,
                    maxLines = 1
                )
            }

            if (validationTip != null) {
                Text(
                    text = validationTip!!,
                    color = WeReadBlue,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            WeReadThinDivider()

            // 3. 中部核心选择区（分类网格 + 二级子类胶囊条 / 或 转账双账户卡片）
            if (txType == TransactionType.TRANSFER) {
                val sourceAcc = uiState.accounts.firstOrNull { it.id == selectedAccountId }
                val targetAcc = uiState.accounts.firstOrNull { it.id == selectedTargetAccountId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TransferAccountBox(
                        label = "转出账户",
                        account = sourceAcc,
                        modifier = Modifier.weight(1f),
                        onClick = { showAccountPickerForSource = true }
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = WeReadBlue
                    )
                    TransferAccountBox(
                        label = if (targetAcc?.accountType == AccountType.CREDIT) "还款至信用账户" else "转入账户",
                        account = targetAcc,
                        modifier = Modifier.weight(1f),
                        onClick = { showAccountPickerForSource = false }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 148.dp, max = 210.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(parentCategories, key = { it.id }) { parentCat ->
                        val isSelected = parentCat.id == selectedParentId
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedParentId = parentCat.id
                                    selectedSubCategoryId = 0L
                                }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MinimalIconBadge(
                                iconKey = parentCat.iconKey,
                                colorIndex = parentCat.colorIndex,
                                size = 40.dp,
                                selected = isSelected
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = parentCat.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) WeReadBlue else WeReadTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 二级子类胶囊快捷条（不强制点选，直接点完成即记在一级大类；点胶囊可精细到二级子类）
                AnimatedVisibility(visible = selectedParentId > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WeReadBackground)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val parentName = parentCategories.firstOrNull { it.id == selectedParentId }?.name ?: "大类"
                        WeReadCapsuleChip(
                            text = "$parentName（直记）",
                            selected = selectedSubCategoryId == 0L,
                            onClick = { selectedSubCategoryId = 0L },
                            backgroundColor = if (selectedSubCategoryId == 0L) WeReadBlueSoft else WeReadCard
                        )
                        currentSubCategories.forEach { sub ->
                            WeReadCapsuleChip(
                                text = sub.name,
                                selected = selectedSubCategoryId == sub.id,
                                onClick = { selectedSubCategoryId = sub.id },
                                backgroundColor = if (selectedSubCategoryId == sub.id) WeReadBlueSoft else WeReadCard
                            )
                        }
                        WeReadCapsuleChip(
                            text = "+ 子类",
                            selected = false,
                            onClick = { showNewSubCatDialog = true },
                            backgroundColor = WeReadCard,
                            textColor = WeReadBlue
                        )
                    }
                }
            }

            // 4. 键盘上方快捷属性胶囊栏（账户 · 日期 · 标签 · 不计入统计）
            val currentAccount = uiState.accounts.firstOrNull { it.id == selectedAccountId }
            val dateLabel = DateUtils.formatShortDateLabel(occurredAt)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WeReadCard)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (txType != TransactionType.TRANSFER) {
                    WeReadCapsuleChip(
                        text = currentAccount?.name ?: "选择账户",
                        selected = true,
                        onClick = { showAccountPickerForSource = true }
                    )
                }

                WeReadCapsuleChip(
                    text = dateLabel,
                    selected = false,
                    onClick = { showDatePicker = true }
                )

                val quickYesterday = DateUtils.toLocalDate(occurredAt) == LocalDate.now().minusDays(1)
                WeReadCapsuleChip(
                    text = "昨天",
                    selected = quickYesterday,
                    onClick = {
                        val target = if (quickYesterday) LocalDate.now() else LocalDate.now().minusDays(1)
                        occurredAt = DateUtils.withReplacedDateKeepingTime(occurredAt, target)
                    }
                )

                val selectedTagNames = uiState.tags.filter { it.id in selectedTagIds }.map { "#${it.name}" }
                val tagChipLabel = if (selectedTagNames.isEmpty()) "# 标签" else selectedTagNames.joinToString(" ")
                WeReadCapsuleChip(
                    text = tagChipLabel,
                    selected = selectedTagNames.isNotEmpty(),
                    onClick = { showTagDialog = true }
                )

                if (txType != TransactionType.TRANSFER) {
                    WeReadCapsuleChip(
                        text = if (excludeFromStats) "已排除统计" else "不计入统计",
                        selected = excludeFromStats,
                        onClick = { excludeFromStats = !excludeFromStats }
                    )
                }
            }

            // 5. 专用计算器键盘
            CalculatorKeypad(
                expression = expression,
                onExpressionChange = {
                    expression = it
                    validationTip = null
                },
                onSaveAndClose = { submit(keepOpenForAnother = false) },
                onSaveAndAnother = { submit(keepOpenForAnother = true) },
                showSaveAnother = editingTransaction == null
            )
        }
    }

    // --- 账户选择弹窗 ---
    if (showAccountPickerForSource != null) {
        val isPickingSource = showAccountPickerForSource == true
        AlertDialog(
            onDismissRequest = { showAccountPickerForSource = null },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (isPickingSource) "选择资金账户" else "选择转入/还款账户",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.accounts.forEach { acc ->
                        val isCur = if (isPickingSource) acc.id == selectedAccountId else acc.id == selectedTargetAccountId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCur) WeReadBlueSoft else WeReadBackground)
                                .clickable {
                                    if (isPickingSource) selectedAccountId = acc.id else selectedTargetAccountId = acc.id
                                    showAccountPickerForSource = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                val sub = if (acc.accountType == AccountType.CREDIT) {
                                    "当前待还 ¥${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}"
                                } else {
                                    "余额 ¥${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}"
                                }
                                Text(sub, fontSize = 12.sp, color = WeReadTextTertiary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountPickerForSource = null }) {
                    Text("关闭", color = WeReadTextSecondary)
                }
            }
        )
    }

    // --- 日期选择弹窗 ---
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            occurredAt = DateUtils.withReplacedDateKeepingTime(occurredAt, pickedDate)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // --- 标签多选与快速新建弹窗 ---
    if (showTagDialog) {
        var newTagInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            containerColor = WeReadCard,
            title = { Text("选择或新建标签", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.tags.forEach { tag ->
                            val chosen = tag.id in selectedTagIds
                            WeReadCapsuleChip(
                                text = "#${tag.name}",
                                selected = chosen,
                                onClick = {
                                    if (chosen) selectedTagIds.remove(tag.id) else selectedTagIds.add(tag.id)
                                }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            placeholder = { Text("新标签名称（如 旅行）", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                val clean = newTagInput.trim().removePrefix("#")
                                if (clean.isNotEmpty()) {
                                    onQuickCreateTag(clean) { createdId ->
                                        if (createdId !in selectedTagIds) selectedTagIds.add(createdId)
                                    }
                                    newTagInput = ""
                                }
                            }
                        ) {
                            Text("添加", color = WeReadBlue)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTagDialog = false }) {
                    Text("完成", color = WeReadBlue)
                }
            }
        )
    }

    // --- 当场快速新建二级子类弹窗 ---
    if (showNewSubCatDialog) {
        val parentCat = parentCategories.firstOrNull { it.id == selectedParentId }
        var subName by remember { mutableStateOf("") }
        if (parentCat != null) {
            AlertDialog(
                onDismissRequest = { showNewSubCatDialog = false },
                containerColor = WeReadCard,
                title = { Text("在「${parentCat.name}」下新建子类", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                text = {
                    OutlinedTextField(
                        value = subName,
                        onValueChange = { subName = it },
                        placeholder = { Text("输入二级分类名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val trimmed = subName.trim()
                            if (trimmed.isNotEmpty()) {
                                onQuickCreateSubCategory(
                                    parentCat.id,
                                    parentCat.type,
                                    trimmed,
                                    parentCat.iconKey,
                                    parentCat.colorIndex
                                ) { createdId ->
                                    selectedSubCategoryId = createdId
                                }
                                showNewSubCatDialog = false
                            }
                        }
                    ) {
                        Text("保存", color = WeReadBlue)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNewSubCatDialog = false }) {
                        Text("取消", color = WeReadTextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun TypeSwitchTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) WeReadBlue else WeReadTextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) WeReadBlue else Color.Transparent)
        )
    }
}

@Composable
private fun TransferAccountBox(
    label: String,
    account: AccountEntity?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WeReadBackground)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 12.sp, color = WeReadTextTertiary)
        Spacer(modifier = Modifier.height(8.dp))
        MinimalIconBadge(
            iconKey = account?.iconKey ?: "wallet",
            colorIndex = account?.colorIndex ?: 1,
            size = 38.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = account?.name ?: "点击选择",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = WeReadTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
