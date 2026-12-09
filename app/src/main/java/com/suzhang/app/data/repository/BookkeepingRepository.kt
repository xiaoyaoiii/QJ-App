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

/**
 * 删除账单后的内存快照，用于支持 4 秒底部「撤销（Undo）」100% 无损恢复。
 */
data class DeletedTransactionBackup(
    val entity: TransactionEntity,
    val tagIds: List<Long>
)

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

    /**
     * 删除账单并返回备份对象，支持一键撤销（Undo）恢复原账单与账户余额。
     */
    suspend fun deleteTransactionWithUndoBackup(transactionId: Long): DeletedTransactionBackup? {
        return db.withTransaction {
            val existing = transactionDao.getTransactionById(transactionId) ?: return@withTransaction null
            val tagIds = transactionDao.getTagIdsForTransaction(transactionId)
            if (existing.type != TransactionType.ADJUSTMENT) {
                applyAccountBalanceDelta(existing, reverse = true)
            }
            transactionDao.clearTagsForTransaction(transactionId)
            transactionDao.deleteTransaction(existing)
            DeletedTransactionBackup(entity = existing, tagIds = tagIds)
        }
    }

    suspend fun restoreDeletedTransaction(backup: DeletedTransactionBackup): Long {
        return db.withTransaction {
            val insertedId = transactionDao.insertTransaction(backup.entity.copy(id = 0L))
            if (backup.entity.type != TransactionType.ADJUSTMENT) {
                applyAccountBalanceDelta(backup.entity.copy(id = insertedId), reverse = false)
            }
            if (backup.tagIds.isNotEmpty()) {
                transactionDao.insertTransactionTagRefs(
                    backup.tagIds.distinct().map { TransactionTagCrossRef(insertedId, it) }
                )
            }
            insertedId
        }
    }

    /**
     * 「复制再记一笔」：将任意历史账单以当前时间一键复刻入账，并自动同步账户余额。
     */
    suspend fun duplicateTransactionAsNow(original: TransactionWithDetails): Long {
        val tx = original.transaction
        val draft = TransactionDraft(
            ledgerId = tx.ledgerId,
            type = tx.type,
            amountCents = tx.amountCents,
            categoryId = tx.categoryId,
            accountId = tx.accountId,
            targetAccountId = tx.targetAccountId,
            tagIds = original.tags.map { it.id },
            occurredAt = System.currentTimeMillis(),
            note = tx.note,
            excludeFromStats = tx.excludeFromStats
        )
        return saveOrUpdateTransaction(draft)
    }

    /**
     * 查询当前选中分类（含其下属二级子类）最常使用的前 5 个历史备注词，供记账面板免打字一键点选。
     */
    suspend fun getTopHistoricalNotesForCategory(
        categoryIds: List<Long>
    ): List<String> {
        if (categoryIds.isEmpty()) return emptyList()
        val rawNotes = transactionDao.getRecentNotesForCategories(categoryIds)
        if (rawNotes.isEmpty()) return emptyList()

        val freqMap = LinkedHashMap<String, Int>()
        for (n in rawNotes) {
            val clean = n.trim()
            if (clean.isEmpty() || clean.length > 18 || clean == "余额调整支出") continue
            freqMap[clean] = (freqMap[clean] ?: 0) + 1
        }
        return freqMap.entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }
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

    suspend fun populateDemoSampleData(targetLedgerId: Long) {
        db.withTransaction {
            val ledgerId = if (targetLedgerId > 0L) targetLedgerId else (ledgerDao.getAllLedgers().firstOrNull()?.id ?: return@withTransaction)
            val cats = categoryDao.getCategoriesByLedger(ledgerId)
            val accounts = accountDao.getAllAccounts().filter { !it.isArchived }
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
            saveOrClearBudget(ledgerId, null, ym, 450000L)
            val diningParent = cats.firstOrNull { it.parentId == null && it.name.contains("餐饮") }
            if (diningParent != null) {
                saveOrClearBudget(ledgerId, diningParent.id, ym, 120000L)
            }
        }
    }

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

    // --- 账本增删改与拖拽排序 ---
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

    suspend fun updateLedgerDetails(
        ledgerId: Long,
        newName: String,
        newIconKey: String,
        newColorIndex: Int
    ) {
        val existing = ledgerDao.getLedgerById(ledgerId) ?: return
        ledgerDao.updateLedger(
            existing.copy(
                name = newName.trim().ifEmpty { existing.name },
                iconKey = newIconKey,
                colorIndex = newColorIndex
            )
        )
    }

    suspend fun reorderLedgers(orderedIds: List<Long>) {
        db.withTransaction {
            val all = ledgerDao.getAllLedgers().associateBy { it.id }
            val updated = orderedIds.mapIndexedNotNull { idx, id ->
                all[id]?.copy(sortOrder = idx)
            }
            if (updated.isNotEmpty()) {
                ledgerDao.updateLedgers(updated)
            }
        }
    }

    /**
     * 重设默认主账本：
     * 将指定账本设为唯一默认主账本（isDefault = true）并平滑置顶，
     * 原默认主账本自动转为普通账本（可自由调整顺序或删除）。
     */
    suspend fun setDefaultLedger(ledgerId: Long): Boolean {
        return db.withTransaction {
            val all = ledgerDao.getAllLedgers()
            val target = all.firstOrNull { it.id == ledgerId } ?: return@withTransaction false
            if (target.isDefault && all.count { it.isDefault } == 1) return@withTransaction true

            val updated = buildList {
                add(target.copy(isDefault = true, sortOrder = 0))
                var nextOrder = 1
                for (item in all) {
                    if (item.id != ledgerId) {
                        add(item.copy(isDefault = false, sortOrder = nextOrder))
                        nextOrder += 1
                    }
                }
            }
            ledgerDao.updateLedgers(updated)
            true
        }
    }

    suspend fun deleteCustomLedger(ledgerId: Long): Boolean {
        return db.withTransaction {
            val all = ledgerDao.getAllLedgers()
            if (all.size <= 1) return@withTransaction false
            val target = all.firstOrNull { it.id == ledgerId } ?: return@withTransaction false
            if (target.isDefault) return@withTransaction false

            // 回滚该账本内流水的账户余额变动后删除流水、预算、分类及账本本体
            val txs = transactionDao.getTransactionsWithDetailsForExport(ledgerId)
            txs.forEach { item ->
                if (item.transaction.type != TransactionType.ADJUSTMENT) {
                    applyAccountBalanceDelta(item.transaction, reverse = true)
                }
                transactionDao.clearTagsForTransaction(item.transaction.id)
            }
            transactionDao.deleteTransactionsByLedger(ledgerId)
            budgetDao.deleteBudgetsByLedger(ledgerId)
            categoryDao.deleteCategoriesByLedger(ledgerId)
            ledgerDao.deleteLedgerById(ledgerId)
            true
        }
    }

    // --- 资金账户与信用账户完整增删改与拖拽排序 ---
    suspend fun createAccount(
        name: String,
        accountType: AccountType,
        initialBalanceCents: Long,
        iconKey: String,
        colorIndex: Int,
        note: String = "",
        includeInNetWorth: Boolean = true
    ): Long {
        val count = accountDao.getAllAccounts().size
        return accountDao.insertAccount(
            AccountEntity(
                name = name.trim(),
                accountType = accountType,
                balanceCents = initialBalanceCents,
                note = note.trim(),
                iconKey = iconKey,
                colorIndex = colorIndex,
                includeInNetWorth = includeInNetWorth,
                sortOrder = count
            )
        )
    }

    suspend fun updateAccountDetails(
        accountId: Long,
        name: String,
        accountType: AccountType,
        iconKey: String,
        colorIndex: Int,
        note: String,
        includeInNetWorth: Boolean
    ) {
        val existing = accountDao.getAccountById(accountId) ?: return
        accountDao.updateAccount(
            existing.copy(
                name = name.trim().ifEmpty { existing.name },
                accountType = accountType,
                iconKey = iconKey,
                colorIndex = colorIndex,
                note = note.trim(),
                includeInNetWorth = includeInNetWorth
            )
        )
    }

    suspend fun reorderAccounts(orderedIds: List<Long>) {
        db.withTransaction {
            val all = accountDao.getAllAccounts().associateBy { it.id }
            val updated = orderedIds.mapIndexedNotNull { idx, id ->
                all[id]?.copy(sortOrder = idx)
            }
            if (updated.isNotEmpty()) {
                accountDao.updateAccounts(updated)
            }
        }
    }

    suspend fun countTransactionsForAccount(accountId: Long): Int {
        return transactionDao.countTransactionsForAccount(accountId)
    }

    suspend fun archiveAccount(accountId: Long) {
        val existing = accountDao.getAccountById(accountId) ?: return
        accountDao.updateAccount(existing.copy(isArchived = true))
    }

    /**
     * 彻底删除账户：
     * - 若指定了 migrateToAccountId：将该账户名下所有历史账单平滑迁移至目标账户，随后删除原账户（零账单丢失）；
     * - 若 migrateToAccountId == null：连同该账户关联的账单一并清理后删除账户。
     */
    suspend fun deleteAccountPermanently(
        accountId: Long,
        migrateToAccountId: Long?
    ) {
        db.withTransaction {
            val relatedTxs = transactionDao.getRawTransactionsByAccount(accountId)
            if (migrateToAccountId != null && migrateToAccountId != accountId) {
                // 先回滚旧账户影响，迁移账户归属后再对新目标账户施加对应余额变动（跳过自我同账户转账）
                for (tx in relatedTxs) {
                    val newSrc = if (tx.accountId == accountId) migrateToAccountId else tx.accountId
                    val newDst = if (tx.targetAccountId == accountId) migrateToAccountId else tx.targetAccountId
                    if (tx.type == TransactionType.TRANSFER && newSrc == newDst) {
                        transactionDao.clearTagsForTransaction(tx.id)
                        transactionDao.deleteTransaction(tx)
                    } else {
                        val migratedTx = tx.copy(accountId = newSrc, targetAccountId = newDst)
                        transactionDao.updateTransaction(migratedTx)
                        if (tx.accountId == accountId && tx.type != TransactionType.ADJUSTMENT) {
                            // 对目标账户同步账面增量
                            val delta = when (tx.type) {
                                TransactionType.EXPENSE, TransactionType.TRANSFER -> -tx.amountCents
                                TransactionType.INCOME, TransactionType.REFUND -> +tx.amountCents
                                TransactionType.ADJUSTMENT -> 0L
                            }
                            val targetAcc = accountDao.getAccountById(migrateToAccountId)
                            if (targetAcc != null && delta != 0L) {
                                val nextBal = if (targetAcc.accountType == AccountType.DEBIT) {
                                    targetAcc.balanceCents + delta
                                } else {
                                    targetAcc.balanceCents - delta
                                }
                                accountDao.updateBalance(migrateToAccountId, nextBal)
                            }
                        }
                    }
                }
            } else {
                for (tx in relatedTxs) {
                    if (tx.type != TransactionType.ADJUSTMENT) {
                        applyAccountBalanceDelta(tx, reverse = true)
                    }
                    transactionDao.clearTagsForTransaction(tx.id)
                    transactionDao.deleteTransaction(tx)
                }
            }
            accountDao.deleteAccountById(accountId)
        }
    }

    // --- 一级与二级分类管理、编辑与拖拽排序 ---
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

    suspend fun updateCategoryDetails(
        categoryId: Long,
        newName: String,
        newIconKey: String,
        newColorIndex: Int
    ) {
        db.withTransaction {
            val existing = categoryDao.getCategoryById(categoryId) ?: return@withTransaction
            val updated = existing.copy(
                name = newName.trim().ifEmpty { existing.name },
                iconKey = newIconKey,
                colorIndex = newColorIndex
            )
            categoryDao.updateCategory(updated)
            // 若修改的是一级大类配色/图标，同步更新其下属二级子类的默认配色，保持视觉统一
            if (existing.parentId == null) {
                val children = categoryDao.getCategoriesByLedger(existing.ledgerId)
                    .filter { it.parentId == existing.id }
                    .map { it.copy(colorIndex = newColorIndex, iconKey = newIconKey) }
                if (children.isNotEmpty()) {
                    categoryDao.updateCategories(children)
                }
            }
        }
    }

    suspend fun reorderCategories(ledgerId: Long, orderedIds: List<Long>) {
        db.withTransaction {
            val map = categoryDao.getCategoriesByLedger(ledgerId).associateBy { it.id }
            val updated = orderedIds.mapIndexedNotNull { index, id ->
                map[id]?.copy(sortOrder = index)
            }
            if (updated.isNotEmpty()) {
                categoryDao.updateCategories(updated)
            }
        }
    }

    suspend fun archiveCategory(categoryId: Long) {
        categoryDao.archiveCategoryTree(categoryId)
    }

    // --- 标签管理 ---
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

    suspend fun reorderTags(orderedIds: List<Long>) {
        db.withTransaction {
            val map = tagDao.getAllTags().associateBy { it.id }
            val updated = orderedIds.mapIndexedNotNull { idx, id ->
                map[id]?.copy(sortOrder = idx)
            }
            if (updated.isNotEmpty()) {
                tagDao.updateTags(updated)
            }
        }
    }
}
