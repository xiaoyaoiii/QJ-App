package com.suzhang.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.suzhang.app.data.local.dao.AccountDao
import com.suzhang.app.data.local.dao.BudgetAndAutomationDao
import com.suzhang.app.data.local.dao.CategoryDao
import com.suzhang.app.data.local.dao.LedgerDao
import com.suzhang.app.data.local.dao.TagDao
import com.suzhang.app.data.local.dao.TransactionDao
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AttachmentEntity
import com.suzhang.app.data.local.entity.BudgetEntity
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.ImportRuleEntity
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.QuickTemplateEntity
import com.suzhang.app.data.local.entity.RecurringRuleEntity
import com.suzhang.app.data.local.entity.RoomConverters
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionEntity
import com.suzhang.app.data.local.entity.TransactionTagCrossRef

@Database(
    entities = [
        LedgerEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        TransactionEntity::class,
        TransactionTagCrossRef::class,
        AttachmentEntity::class,
        BudgetEntity::class,
        QuickTemplateEntity::class,
        RecurringRuleEntity::class,
        ImportRuleEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetAndAutomationDao(): BudgetAndAutomationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "suzhang_bookkeeping.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
