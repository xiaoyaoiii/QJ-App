package com.suzhang.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AttachmentEntity
import com.suzhang.app.data.local.entity.BudgetEntity
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.ImportRuleEntity
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.QuickTemplateEntity
import com.suzhang.app.data.local.entity.RecurringRuleEntity
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionEntity
import com.suzhang.app.data.local.entity.TransactionTagCrossRef
import com.suzhang.app.data.local.entity.TransactionWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledgers ORDER BY sortOrder ASC, isDefault DESC, id ASC")
    fun observeLedgers(): Flow<List<LedgerEntity>>

    @Query("SELECT * FROM ledgers ORDER BY sortOrder ASC, isDefault DESC, id ASC")
    suspend fun getAllLedgers(): List<LedgerEntity>

    @Query("SELECT * FROM ledgers WHERE id = :id LIMIT 1")
    suspend fun getLedgerById(id: Long): LedgerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedger(ledger: LedgerEntity): Long

    @Update
    suspend fun updateLedger(ledger: LedgerEntity)

    @Update
    suspend fun updateLedgers(ledgers: List<LedgerEntity>)

    @Delete
    suspend fun deleteLedger(ledger: LedgerEntity)

    @Query("DELETE FROM ledgers WHERE id = :ledgerId")
    suspend fun deleteLedgerById(ledgerId: Long)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE isArchived = 0 ORDER BY accountType ASC, sortOrder ASC, id ASC")
    fun observeActiveAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY accountType ASC, sortOrder ASC, id ASC")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Update
    suspend fun updateAccounts(accounts: List<AccountEntity>)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteAccountById(accountId: Long)

    @Query("UPDATE accounts SET balanceCents = :newBalanceCents WHERE id = :accountId")
    suspend fun updateBalance(accountId: Long, newBalanceCents: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeAllActiveCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE ledgerId = :ledgerId AND isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeCategoriesByLedger(ledgerId: Long): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE ledgerId = :ledgerId AND isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getCategoriesByLedger(ledgerId: Long): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>): List<Long>

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Update
    suspend fun updateCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET isArchived = 1 WHERE id = :categoryId OR parentId = :categoryId")
    suspend fun archiveCategoryTree(categoryId: Long)

    @Query("DELETE FROM categories WHERE ledgerId = :ledgerId")
    suspend fun deleteCategoriesByLedger(ledgerId: Long)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, id ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTags(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTags(tags: List<TagEntity>)

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Update
    suspend fun updateTags(tags: List<TagEntity>)

    @Delete
    suspend fun deleteTag(tag: TagEntity)
}

@Dao
interface TransactionDao {
    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE (:ledgerId <= 0 OR ledgerId = :ledgerId)
          AND occurredAt >= :startMillis
          AND occurredAt < :endMillis
        ORDER BY occurredAt DESC, id DESC
        """
    )
    fun observeTransactionsInPeriod(
        ledgerId: Long,
        startMillis: Long,
        endMillis: Long
    ): Flow<List<TransactionWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE (:ledgerId <= 0 OR ledgerId = :ledgerId)
        ORDER BY occurredAt DESC, id DESC
        """
    )
    fun observeAllTransactions(ledgerId: Long): Flow<List<TransactionWithDetails>>

    @Query("SELECT occurredAt FROM transactions WHERE type != 'ADJUSTMENT'")
    fun observeAllOccurredTimestamps(): Flow<List<Long>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE accountId = :accountId OR targetAccountId = :accountId
        ORDER BY occurredAt DESC, id DESC
        LIMIT 200
        """
    )
    fun observeTransactionsByAccount(accountId: Long): Flow<List<TransactionWithDetails>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionWithDetailsById(id: Long): TransactionWithDetails?

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions")
    suspend fun getAllRawTransactions(): List<TransactionEntity>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE (:ledgerId <= 0 OR ledgerId = :ledgerId)
        ORDER BY occurredAt DESC, id DESC
        """
    )
    suspend fun getTransactionsWithDetailsForExport(ledgerId: Long): List<TransactionWithDetails>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE (:ledgerId <= 0 OR ledgerId = :ledgerId)
          AND occurredAt >= :startMillis
          AND occurredAt < :endMillis
        ORDER BY occurredAt DESC, id DESC
        """
    )
    suspend fun getTransactionsWithDetailsInPeriodSnapshot(
        ledgerId: Long,
        startMillis: Long,
        endMillis: Long
    ): List<TransactionWithDetails>

    @Query("SELECT COALESCE(SUM(amountCents), 0) FROM transactions WHERE relatedTransactionId = :originalTxId AND type = 'REFUND'")
    suspend fun getTotalRefundedCentsFor(originalTxId: Long): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM transaction_tag_cross_ref")
    suspend fun deleteAllTransactionTags()

    @Query("DELETE FROM transactions WHERE ledgerId = :ledgerId")
    suspend fun deleteTransactionsByLedger(ledgerId: Long)

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId OR targetAccountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: Long): Int

    @Query("SELECT * FROM transactions WHERE accountId = :accountId OR targetAccountId = :accountId")
    suspend fun getRawTransactionsByAccount(accountId: Long): List<TransactionEntity>

    @Query("UPDATE transactions SET accountId = :newAccountId WHERE accountId = :oldAccountId")
    suspend fun migrateSourceAccount(oldAccountId: Long, newAccountId: Long)

    @Query("UPDATE transactions SET targetAccountId = :newAccountId WHERE targetAccountId = :oldAccountId")
    suspend fun migrateTargetAccount(oldAccountId: Long, newAccountId: Long)

    @Query("SELECT tagId FROM transaction_tag_cross_ref WHERE transactionId = :transactionId")
    suspend fun getTagIdsForTransaction(transactionId: Long): List<Long>

    @Query(
        """
        SELECT note FROM transactions
        WHERE categoryId IN (:categoryIds)
          AND TRIM(note) != ''
          AND type NOT IN ('ADJUSTMENT', 'REFUND')
        ORDER BY occurredAt DESC
        LIMIT 150
        """
    )
    suspend fun getRecentNotesForCategories(categoryIds: List<Long>): List<String>

    @Query("DELETE FROM transaction_tag_cross_ref WHERE transactionId = :transactionId")
    suspend fun clearTagsForTransaction(transactionId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionTagRefs(refs: List<TransactionTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttachments(attachments: List<AttachmentEntity>)
}

@Dao
interface BudgetAndAutomationDao {
    @Query("SELECT * FROM budgets ORDER BY yearMonth DESC, id DESC")
    fun observeAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE ledgerId = :ledgerId AND yearMonth = :yearMonth")
    fun observeBudgets(ledgerId: Long, yearMonth: Int): Flow<List<BudgetEntity>>

    @Query(
        """
        DELETE FROM budgets
        WHERE ledgerId = :ledgerId
          AND yearMonth = :yearMonth
          AND ((:categoryId IS NULL AND categoryId IS NULL) OR categoryId = :categoryId)
        """
    )
    suspend fun deleteMatchingBudget(ledgerId: Long, categoryId: Long?, yearMonth: Int)

    @Query("DELETE FROM budgets WHERE ledgerId = :ledgerId")
    suspend fun deleteBudgetsByLedger(ledgerId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Query("SELECT * FROM quick_templates WHERE (:ledgerId <= 0 OR ledgerId = :ledgerId) ORDER BY sortOrder ASC, id ASC")
    fun observeQuickTemplates(ledgerId: Long): Flow<List<QuickTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuickTemplate(template: QuickTemplateEntity): Long

    @Delete
    suspend fun deleteQuickTemplate(template: QuickTemplateEntity)

    @Query("SELECT * FROM recurring_rules ORDER BY id DESC")
    fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecurringRule(rule: RecurringRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportRule(rule: ImportRuleEntity): Long
}
