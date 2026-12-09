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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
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
import com.suzhang.app.ui.theme.WeReadDangerRed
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
    onSaveDraft: (TransactionDraft, Boolean) -> Unit,
    onQuickCreateSubCategory: (Long, CategoryType, String, String, Int, (Long) -> Unit) -> Unit,
    onQuickCreateTag: (String, (Long) -> Unit) -> Unit,
    onReorderCategories: (Long, List<Long>) -> Unit = { _, _ -> },
    onArchiveCategory: (Long) -> Unit = {},
    onLoadNoteSuggestions: (Long, Long, (List<String>) -> Unit) -> Unit = { _, _, _ -> }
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

    val ledgerCategories = remember(uiState.allCategoriesMap, activeLedgerId, txType) {
        val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        uiState.allCategoriesMap.values
            .filter { it.ledgerId == activeLedgerId && it.type == catType && !it.isArchived }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }

    val parentCategories = remember(ledgerCategories) {
        ledgerCategories.filter { it.parentId == null }
    }

    var selectedParentId by remember(editingTransaction, txType) {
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
        if (parentCategories.isNotEmpty() && parentCategories.none { it.id == selectedParentId }) {
            selectedParentId = parentCategories.first().id
            selectedSubCategoryId = 0L
        }
    }

    val currentSubCategories = remember(ledgerCategories, selectedParentId) {
        ledgerCategories.filter { it.parentId == selectedParentId }
    }

    // 类桌面长按微晃动编辑状态（同时覆盖大类与二级小类小框）
    var isCategoryEditMode by remember { mutableStateOf(false) }
    var confirmDeletingParent by remember { mutableStateOf<CategoryEntity?>(null) }

    var noteSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(selectedParentId, selectedSubCategoryId, txType) {
        if (txType == TransactionType.TRANSFER || selectedParentId <= 0L) {
            noteSuggestions = emptyList()
        } else {
            onLoadNoteSuggestions(selectedParentId, selectedSubCategoryId) { loaded ->
                noteSuggestions = loaded
            }
        }
    }

    val selectedTagIds = remember(editingTransaction) {
        mutableStateListOf<Long>().apply {
            editingTransaction?.tags?.map { it.id }?.let { addAll(it) }
        }
    }

    var showAccountPickerForSource by remember { mutableStateOf<Boolean?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showNewSubCatDialog by remember { mutableStateOf(false) }
    var validationTip by remember { mutableStateOf<String?>(null) }

    fun submit(keepOpenForAnother: Boolean) {
        if (isCategoryEditMode) {
            isCategoryEditMode = false
            return
        }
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
            // 1. 顶部切换栏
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
                        isCategoryEditMode = false
                        validationTip = null
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    TypeSwitchTab("收入", txType == TransactionType.INCOME) {
                        txType = TransactionType.INCOME
                        isCategoryEditMode = false
                        validationTip = null
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    TypeSwitchTab("转账/还款", txType == TransactionType.TRANSFER) {
                        txType = TransactionType.TRANSFER
                        isCategoryEditMode = false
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
                    .padding(horizontal = 16.dp, vertical = 11.dp),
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
                            text = if (txType == TransactionType.TRANSFER) "添加转账/还款备注..." else "点此填备注（长按分类可编辑排序）",
                            color = WeReadTextTertiary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

            AnimatedVisibility(visible = noteSuggestions.isNotEmpty() && txType != TransactionType.TRANSFER && !isCategoryEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("常用：", fontSize = 11.sp, color = WeReadTextTertiary)
                    noteSuggestions.forEach { suggestion ->
                        val isChosen = note.trim() == suggestion
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isChosen) WeReadBlueSoft else WeReadSurfaceGray)
                                .clickable { note = if (isChosen) "" else suggestion }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = suggestion,
                                fontSize = 11.sp,
                                color = if (isChosen) WeReadBlue else WeReadTextSecondary,
                                fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // 编辑态顶部提示横幅 + 完成按钮
            AnimatedVisibility(visible = isCategoryEditMode && txType != TransactionType.TRANSFER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WeReadBlueSoft)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "按住小框丝滑拖动排序，点 × 删除",
                        fontSize = 12.sp,
                        color = WeReadBlue,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(WeReadBlue)
                            .clickable { isCategoryEditMode = false }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("完成", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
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

            // 3. 中部核心选择区（桌面式长按微晃动 4 列大类网格 + 4 列二级小类小框网格）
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
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 264.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    LauncherEditableGrid(
                        items = parentCategories,
                        keySelector = { it.id },
                        columns = 4,
                        cellHeight = 72.dp,
                        isEditMode = isCategoryEditMode,
                        onEditModeChange = { isCategoryEditMode = it },
                        onNormalClick = { parentCat ->
                            selectedParentId = parentCat.id
                            selectedSubCategoryId = 0L
                        },
                        onDeleteClick = { parentCat ->
                            confirmDeletingParent = parentCat
                        },
                        onOrderCommitted = { orderedParentIds ->
                            onReorderCategories(activeLedgerId, orderedParentIds)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalGap = 8.dp,
                        verticalGap = 8.dp,
                        cornerRadius = 12.dp
                    ) { cat, _, isDragging ->
                        val isSelected = cat.id == selectedParentId
                        Column(
                            modifier = Modifier.fillMaxSize(),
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

                    // 二级子类小框区域（同样支持长按变微晃动编辑态 + 右上角小 × 秒删 + 二维丝滑拖动！）
                    if (selectedParentId > 0L) {
                        val parentName = parentCategories.firstOrNull { it.id == selectedParentId }?.name ?: "大类"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(WeReadBackground)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WeReadCapsuleChip(
                                    text = "$parentName（直记）",
                                    selected = selectedSubCategoryId == 0L,
                                    onClick = { selectedSubCategoryId = 0L },
                                    backgroundColor = if (selectedSubCategoryId == 0L) WeReadBlueSoft else WeReadCard
                                )
                                WeReadCapsuleChip(
                                    text = "+ 子类",
                                    selected = false,
                                    onClick = { showNewSubCatDialog = true },
                                    backgroundColor = WeReadCard,
                                    textColor = WeReadBlue
                                )
                            }

                            if (currentSubCategories.isNotEmpty()) {
                                LauncherEditableGrid(
                                    items = currentSubCategories,
                                    keySelector = { it.id },
                                    columns = 4,
                                    cellHeight = 36.dp,
                                    isEditMode = isCategoryEditMode,
                                    onEditModeChange = { isCategoryEditMode = it },
                                    onNormalClick = { sub ->
                                        selectedSubCategoryId = sub.id
                                    },
                                    onDeleteClick = { sub ->
                                        if (selectedSubCategoryId == sub.id) selectedSubCategoryId = 0L
                                        onArchiveCategory(sub.id)
                                    },
                                    onOrderCommitted = { orderedSubIds ->
                                        onReorderCategories(activeLedgerId, orderedSubIds)
                                    },
                                    horizontalGap = 8.dp,
                                    verticalGap = 8.dp,
                                    cornerRadius = 10.dp
                                ) { sub, _, isDragging ->
                                    val isSelected = sub.id == selectedSubCategoryId
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(if (isSelected || isDragging) WeReadBlueSoft else WeReadCard)
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sub.name,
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

            // 4. 键盘上方快捷属性胶囊栏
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

    // 一级大类分级防误触删除二次确认弹窗
    if (confirmDeletingParent != null) {
        val target = confirmDeletingParent!!
        AlertDialog(
            onDismissRequest = { confirmDeletingParent = null },
            containerColor = WeReadCard,
            title = { Text("确认删除「${target.name}」？", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("删除该一级分类将一并隐藏其下属的二级子类（已记历史账单不受影响）。", fontSize = 13.sp, color = WeReadTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onArchiveCategory(target.id)
                        confirmDeletingParent = null
                    }
                ) { Text("确认删除", color = WeReadDangerRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletingParent = null }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }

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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                    "当前待还 $currency${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}"
                                } else {
                                    "余额 $currency${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}"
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
