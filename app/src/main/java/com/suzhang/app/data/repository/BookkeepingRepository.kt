package com.suzhang.app.data.repository

import androidx.room.withTransaction
import com.suzhang.app.data.local.AppDatabase
import com.suzhang.app.data.local.PresetTemplates
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.BudgetEntity
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionEntity
import com.suzhang.app.data.local.entity.TransactionTagCrossRef
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.domain.capture.TransactionDraft
import com.suzhang.app.util.MoneyUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class BookkeepingRepository(private val db: AppDatabase) {

    private val ledgerDao = db.ledgerDao()
    private val accountDao = db.accountDao()
    private val categoryDao = db.categoryDao()
    private val tagDao = db.tagDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetAndAutomationDao()

    fun observeLedgers(): Flow<List<LedgerEntity>> = ledgerDao.observeLedgers()
    fun observeActiveAccounts(): Flow<List<AccountEntity>> = accountDao.observeActiveAccounts()
    fun observeAllActiveCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAllActiveCategories()
    fun observeCategoriesByLedger(ledgerId: Long): Flow<List<CategoryEntity>> = categoryDao.observeCategoriesByLedger(ledgerId)
    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeTags()
    fun observeAllBudgets(): Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()
    fun observeAllOccurredTimestamps(): Flow<List<Long>> = transactionDao.observeAllOccurredTimestamps()

    fun observeTransactionsInPeriod(
        ledgerId: Long,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionWithDetails>> =
        transactionDao.observeTransactionsInPeriod(ledgerId, startMillis, endMillis)

    fun observeAllTransactions(ledgerId: Long): Flow<List<TransactionWithDetails>> =
        transactionDao.observeAllTransactions(ledgerId)

    fun observeTransactionsByAccount(accountId: Long): Flow<List<TransactionWithDetails>> =
        transactionDao.observeTransactionsByAccount(accountId)

    suspend fun ensureSeeded() {
        db.withTransaction {
            PresetTemplates.seedInitialDatabaseIfNeeded(
                ledgerDao = ledgerDao,
                accountDao = accountDao,
                categoryDao = categoryDao,
                tagDao = tagDao
            )
        }
    }

    /**
     * 设置或清除预算（categoryId == null 代表账本自然月总预算；limitCents <= 0 时清除该项预算）。
     */
    suspend fun saveOrClearBudget(
        ledgerId: Long,
        categoryId: Long?,
        yearMonth: Int,
        limitCents: Long
    ) {
        db.withTransaction {
            budgetDao.deleteMatchingBudget(ledgerId, categoryId, yearMonth)
            if (limitCents > 0L) {
                budgetDao.insertBudget(
                    BudgetEntity(
                        ledgerId = ledgerId,
                        categoryId = categoryId,
                        yearMonth = yearMonth,
                        limitCents = limitCents
                    )
                )
            }
        }
    }

    suspend fun saveOrUpdateTransaction(draft: TransactionDraft): Long {
        return db.withTransaction {
            val editingId = draft.editingTransactionId
            if (editingId != null && editingId > 0L) {
                val oldTx = transactionDao.getTransactionById(editingId)
                if (oldTx != null) {
                    applyAccountBalanceDelta(oldTx, reverse = true)
                }
            }

            val entity = TransactionEntity(
                id = editingId ?: 0L,
                ledgerId = draft.ledgerId,
                type = draft.type,
                amountCents = draft.amountCents,
                categoryId = if (draft.type == TransactionType.TRANSFER || draft.type == TransactionType.ADJUSTMENT) null else draft.categoryId,
                accountId = draft.accountId,
                targetAccountId = if (draft.type == TransactionType.TRANSFER) draft.targetAccountId else null,
                relatedTransactionId = draft.relatedTransactionId,
                occurredAt = draft.occurredAt,
                note = draft.note.trim(),
                excludeFromStats = draft.excludeFromStats || draft.type == TransactionType.ADJUSTMENT,
                externalSource = draft.externalSource,
                externalTradeNo = draft.externalTradeNo
            )

            val savedId = if (editingId != null && editingId > 0L) {
                transactionDao.updateTransaction(entity)
                editingId
            } else {
                transactionDao.insertTransaction(entity)
            }

            applyAccountBalanceDelta(entity.copy(id = savedId), reverse = false)

            transactionDao.clearTagsForTransaction(savedId)
            if (draft.tagIds.isNotEmpty()) {
                val refs = draft.tagIds.distinct().map { tagId ->
                    TransactionTagCrossRef(transactionId = savedId, tagId = tagId)
                }
                transactionDao.insertTransactionTagRefs(refs)
            }

            savedId
        }
    }

    suspend fun deleteTransactionById(transactionId: Long) {
        db.withTransaction {
            val existing = transactionDao.getTransactionById(transactionId) ?: return@withTransaction
            if (existing.type != TransactionType.ADJUSTMENT) {
                applyAccountBalanceDelta(existing, reverse = true)
            }
            transactionDao.clearTagsForTransaction(transactionId)
            transactionDao.deleteTransaction(existing)
        }
    }

    suspend fun calibrateAccountBalance(
        accountId: Long,
        targetRealCents: Long,
        currentLedgerId: Long
    ) {
        db.withTransaction {
            val account = accountDao.getAccountById(accountId) ?: return@withTransaction
            val oldCents = account.balanceCents
            if (oldCents == targetRealCents) return@withTransaction

            val ledgerIdToUse = if (currentLedgerId > 0L) {
                currentLedgerId
            } else {
                ledgerDao.getAllLedgers().firstOrNull()?.id ?: 1L
            }

            accountDao.updateBalance(accountId, targetRealCents)

            val label = if (account.accountType == AccountType.CREDIT) "待还校准" else "余额校准"
            val noteText = "$label：${MoneyUtils.formatCents(oldCents)} → ${MoneyUtils.formatCents(targetRealCents)}"

            transactionDao.insertTransaction(
                TransactionEntity(
                    ledgerId = ledgerIdToUse,
                    type = TransactionType.ADJUSTMENT,
                    amountCents = abs(targetRealCents - oldCents),
                    categoryId = null,
                    accountId = accountId,
                    occurredAt = System.currentTimeMillis(),
                    note = noteText,
                    excludeFromStats = true
                )
            )
        }
    }

    /**
     * 设置页实用辅助：一键生成贴近真实生活的当月示例流水与预算，方便立即预览环形下钻图、趋势图和账单日历效果。
     */
    suspend fun populateDemoSampleData(targetLedgerId: Long) {
        db.withTransaction {
            val ledgerId = if (targetLedgerId > 0L) targetLedgerId else (ledgerDao.getAllLedgers().firstOrNull()?.id ?: return@withTransaction)
            val cats = categoryDao.getCategoriesByLedger(ledgerId)
            val accounts = accountDao.getAllAccounts()
            val tags = tagDao.getAllTags()
            if (cats.isEmpty() || accounts.isEmpty()) return@withTransaction

            val wechat = accounts.firstOrNull { it.name.contains("微信") } ?: accounts.first()
            val alipay = accounts.firstOrNull { it.name.contains("支付宝") } ?: accounts.first()
            val bank = accounts.firstOrNull { it.name.contains("储蓄") } ?: accounts.first()
            val huabei = accounts.firstOrNull { it.accountType == AccountType.CREDIT } ?: alipay

            fun findCat(namePart: String, type: CategoryType = CategoryType.EXPENSE): Long? {
                return cats.firstOrNull { it.type == type && it.name.contains(namePart) }?.id
                    ?: cats.firstOrNull { it.type == type }?.id
            }

            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            fun daysAgo(d: Long, hour: Int = 12): Long =
                today.minusDays(d).atTime(hour, 20).atZone(zone).toInstant().toEpochMilli()

            val samples = listOf(
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.INCOME, amountCents = 1250000L, categoryId = findCat("基本工资", CategoryType.INCOME), accountId = bank.id, occurredAt = daysAgo(today.dayOfMonth.toLong() - 1L, 10), note = "本月薪资到账"),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 220000L, categoryId = findCat("房租"), accountId = bank.id, occurredAt = daysAgo((today.dayOfMonth - 1).coerceAtLeast(0).toLong(), 11), note = "本月房租"),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 2850L, categoryId = findCat("外卖"), accountId = wechat.id, occurredAt = daysAgo(0, 12), note = "工作日午餐轻食"),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 1600L, categoryId = findCat("奶茶咖啡"), accountId = wechat.id, occurredAt = daysAgo(0, 15), note = "冰美式"),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 600L, categoryId = findCat("公交地铁"), accountId = alipay.id, occurredAt = daysAgo(1, 8), note = "地铁通勤", tagIds = tags.filter { it.name == "通勤" }.map { it.id }),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 16800L, categoryId = findCat("请客聚餐"), accountId = huabei.id, occurredAt = daysAgo(2, 19), note = "周末火锅小聚", tagIds = tags.filter { it.name == "聚餐" }.map { it.id }),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 25900L, categoryId = findCat("服饰鞋帽"), accountId = huabei.id, occurredAt = daysAgo(3, 21), note = "冬季针织衫", tagIds = tags.filter { it.name == "网购" }.map { it.id }),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 6900L, categoryId = findCat("书籍"), accountId = wechat.id, occurredAt = daysAgo(4, 20), note = "买书两本"),
                TransactionDraft(ledgerId = ledgerId, type = TransactionType.EXPENSE, amountCents = 8850L, categoryId = findCat("日用百货"), accountId = alipay.id, occurredAt = daysAgo(5, 17), note = "超市生活用品补货")
            )

            samples.forEach { saveOrUpdateTransaction(it) }

            val ym = today.year * 100 + today.monthValue
            saveOrClearBudget(ledgerId, null, ym, 450000L) // 月总预算 4500 元
            val diningParent = cats.firstOrNull { it.parentId == null && it.name.contains("餐饮") }
            if (diningParent != null) {
                saveOrClearBudget(ledgerId, diningParent.id, ym, 120000L)
            }
        }
    }

    /**
     * 清空所有流水并将各账户余额归零（保留用户的账本、自定义分类与标签）。
     */
    suspend fun clearAllTransactionsAndResetBalances() {
        db.withTransaction {
            transactionDao.deleteAllTransactionTags()
            transactionDao.deleteAllTransactions()
            accountDao.getAllAccounts().forEach { acc ->
                accountDao.updateBalance(acc.id, 0L)
            }
        }
    }

    private suspend fun applyAccountBalanceDelta(tx: TransactionEntity, reverse: Boolean) {
        if (tx.type == TransactionType.ADJUSTMENT) return
        val sign = if (reverse) -1L else 1L
        val amt = tx.amountCents * sign

        suspend fun adjustSingleAccount(accId: Long, cashInflowDelta: Long) {
            val acc = accountDao.getAccountById(accId) ?: return
            val newBal = when (acc.accountType) {
                AccountType.DEBIT -> acc.balanceCents + cashInflowDelta
                AccountType.CREDIT -> acc.balanceCents - cashInflowDelta
            }
            accountDao.updateBalance(acc.id, newBal)
        }

        when (tx.type) {
            TransactionType.EXPENSE -> adjustSingleAccount(tx.accountId, -amt)
            TransactionType.INCOME, TransactionType.REFUND -> adjustSingleAccount(tx.accountId, +amt)
            TransactionType.TRANSFER -> {
                adjustSingleAccount(tx.accountId, -amt)
                val targetId = tx.targetAccountId
                if (targetId != null && targetId != tx.accountId) {
                    adjustSingleAccount(targetId, +amt)
                }
            }
            TransactionType.ADJUSTMENT -> Unit
        }
    }

    suspend fun createLedgerWithTemplate(
        name: String,
        template: LedgerTemplateType,
        colorIndex: Int = template.colorIndex
    ): Long {
        return db.withTransaction {
            val existingCount = ledgerDao.getAllLedgers().size
            val newLedgerId = ledgerDao.insertLedger(
                LedgerEntity(
                    name = name.trim(),
                    iconKey = template.iconKey,
                    colorIndex = colorIndex,
                    isDefault = false,
                    sortOrder = existingCount
                )
            )
            PresetTemplates.populateCategoriesForLedger(categoryDao, newLedgerId, template)
            newLedgerId
        }
    }

    suspend fun renameLedger(ledger: LedgerEntity, newName: String) {
        ledgerDao.updateLedger(ledger.copy(name = newName.trim()))
    }

    suspend fun createAccount(
        name: String,
        accountType: AccountType,
        initialBalanceCents: Long,
        iconKey: String,
        colorIndex: Int,
        includeInNetWorth: Boolean = true
    ): Long {
        val count = accountDao.getAllAccounts().size
        return accountDao.insertAccount(
            AccountEntity(
                name = name.trim(),
                accountType = accountType,
                balanceCents = initialBalanceCents,
                iconKey = iconKey,
                colorIndex = colorIndex,
                includeInNetWorth = includeInNetWorth,
                sortOrder = count
            )
        )
    }

    suspend fun createCategory(
        ledgerId: Long,
        parentId: Long?,
        type: CategoryType,
        name: String,
        iconKey: String,
        colorIndex: Int
    ): Long {
        val current = categoryDao.getCategoriesByLedger(ledgerId)
        val order = current.count { it.parentId == parentId && it.type == type }
        return categoryDao.insertCategory(
            CategoryEntity(
                ledgerId = ledgerId,
                parentId = parentId,
                type = type,
                name = name.trim(),
                iconKey = iconKey,
                colorIndex = colorIndex,
                sortOrder = order
            )
        )
    }

    suspend fun archiveCategory(categoryId: Long) {
        categoryDao.archiveCategoryTree(categoryId)
    }

    suspend fun createTag(name: String, colorIndex: Int = 1): Long {
        val trimmed = name.trim().removePrefix("#")
        if (trimmed.isEmpty()) return 0L
        val existing = tagDao.getAllTags().firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing.id
        return tagDao.insertTag(
            TagEntity(
                name = trimmed,
                colorIndex = colorIndex,
                sortOrder = tagDao.getAllTags().size
            )
        )
    }

    suspend fun deleteTag(tag: TagEntity) {
        tagDao.deleteTag(tag)
    }
}
