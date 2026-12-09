package com.suzhang.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "ledgers")
data class LedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "book",
    val colorIndex: Int = 0,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val accountType: AccountType = AccountType.DEBIT,
    val balanceCents: Long = 0L, // DEBIT: 当前余额(分)；CREDIT: 当前待还欠款(分)
    val note: String = "",
    val iconKey: String = "wallet",
    val colorIndex: Int = 0,
    val includeInNetWorth: Boolean = true,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "categories",
    indices = [Index("ledgerId"), Index("parentId"), Index("type")]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ledgerId: Long,
    val parentId: Long? = null, // null = 一级分类；非 null = 二级子类
    val type: CategoryType = CategoryType.EXPENSE,
    val name: String,
    val iconKey: String = "dining",
    val colorIndex: Int = 0,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 0,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "transactions",
    indices = [
        Index("ledgerId"),
        Index("categoryId"),
        Index("accountId"),
        Index("targetAccountId"),
        Index("relatedTransactionId"),
        Index("occurredAt"),
        Index("externalTradeNo")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ledgerId: Long,
    val type: TransactionType,
    val amountCents: Long, // 正整数，单位：分
    val categoryId: Long? = null,
    val accountId: Long,
    val targetAccountId: Long? = null, // TRANSFER 时的转入账户
    val relatedTransactionId: Long? = null, // REFUND 时关联的原支出 ID
    val occurredAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val excludeFromStats: Boolean = false,
    val externalSource: String? = null, // WECHAT / ALIPAY / A11Y
    val externalTradeNo: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transaction_tag_cross_ref",
    primaryKeys = ["transactionId", "tagId"],
    indices = [Index("transactionId"), Index("tagId")]
)
data class TransactionTagCrossRef(
    val transactionId: Long,
    val tagId: Long
)

@Entity(
    tableName = "attachments",
    indices = [Index("transactionId")]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val localPath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["ledgerId", "categoryId", "yearMonth"], unique = true)]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ledgerId: Long,
    val categoryId: Long? = null, // null 代表该账本自然月总预算
    val yearMonth: Int, // 例如 202612
    val limitCents: Long
)

@Entity(
    tableName = "quick_templates",
    indices = [Index("ledgerId")]
)
data class QuickTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ledgerId: Long,
    val name: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long,
    val categoryId: Long?,
    val accountId: Long,
    val note: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "recurring_rules",
    indices = [Index("ledgerId")]
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ledgerId: Long,
    val name: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long,
    val categoryId: Long?,
    val accountId: Long,
    val frequency: String = "MONTHLY", // DAILY / WEEKLY / MONTHLY / YEARLY
    val dayOfPeriod: Int = 1,
    val nextRunAt: Long,
    val note: String = "",
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "import_rules",
    indices = [Index(value = ["keyword"], unique = true)]
)
data class ImportRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val targetCategoryId: Long?,
    val targetAccountId: Long?
)

data class TransactionWithDetails(
    @Embedded val transaction: TransactionEntity,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: CategoryEntity?,
    @Relation(parentColumn = "accountId", entityColumn = "id")
    val account: AccountEntity?,
    @Relation(parentColumn = "targetAccountId", entityColumn = "id")
    val targetAccount: AccountEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TransactionTagCrossRef::class,
            parentColumn = "transactionId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>,
    @Relation(parentColumn = "id", entityColumn = "transactionId")
    val attachments: List<AttachmentEntity>
)
