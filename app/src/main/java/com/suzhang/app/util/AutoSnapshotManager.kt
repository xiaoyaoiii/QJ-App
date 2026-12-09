package com.suzhang.app.util

import android.content.Context
import com.suzhang.app.BuildConfig
import com.suzhang.app.data.local.AppDatabase
import com.suzhang.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class LocalSnapshotInfo(
    val fileName: String,
    val absolutePath: String,
    val createdTimeFormatted: String,
    val sizeBytes: Long
)

/**
 * 本地自动 CSV 快照保护器：
 * 在每次应用内触发下载覆盖更新前（或用户主动备份时），自动在私有目录保存一份完整账单 CSV 快照，并只保留最近 3 份。
 */
object AutoSnapshotManager {

    private const val SNAPSHOT_DIR_NAME = "snapshots"
    private const val MAX_SNAPSHOTS = 3
    private val fileTimeFmt = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.CHINA)
    private val displayTimeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)

    private fun snapshotDir(context: Context): File =
        File(context.filesDir, SNAPSHOT_DIR_NAME).apply { mkdirs() }

    suspend fun createSnapshotIfNonEmpty(
        context: Context,
        db: AppDatabase,
        reasonTag: String = "更新前备份"
    ): LocalSnapshotInfo? = withContext(Dispatchers.IO) {
        val allTxs = db.transactionDao().getTransactionsWithDetailsForExport(UserPreferencesRepository.ALL_LEDGERS_ID)
        if (allTxs.isEmpty()) return@withContext null

        val ledgersMap = db.ledgerDao().getAllLedgers().associateBy { it.id }
        val allCatsMap = buildMap {
            for (ledgerId in ledgersMap.keys) {
                db.categoryDao().getCategoriesByLedger(ledgerId).forEach { put(it.id, it) }
            }
        }

        val ts = LocalDateTime.now().format(fileTimeFmt)
        val safeReason = reasonTag.replace(Regex("[^\\u4e00-\\u9fa5A-Za-z0-9_.-]"), "")
        val outFile = File(snapshotDir(context), "轻记快照_${BuildConfig.VERSION_NAME}_${safeReason}_$ts.csv")

        FileOutputStream(outFile).use { fos ->
            CsvBillManager.exportToStream(
                outputStream = fos,
                transactions = allTxs,
                ledgersMap = ledgersMap,
                categoriesMap = allCatsMap
            )
        }

        pruneOldSnapshots(context)
        toSnapshotInfo(outFile)
    }

    suspend fun listSnapshots(context: Context): List<LocalSnapshotInfo> = withContext(Dispatchers.IO) {
        snapshotDir(context)
            .listFiles { f -> f.isFile && f.name.endsWith(".csv", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { toSnapshotInfo(it) }
            .orEmpty()
    }

    suspend fun restoreSnapshot(
        snapshotPath: String,
        db: AppDatabase,
        fallbackLedgerId: Long,
        syncAccountBalance: Boolean
    ): Result<CsvImportSummary> = withContext(Dispatchers.IO) {
        val f = File(snapshotPath)
        if (!f.exists()) {
            return@withContext Result.failure(Exception("快照文件不存在"))
        }
        FileInputStream(f).use { fis ->
            CsvBillManager.importFromStream(
                inputStream = fis,
                db = db,
                fallbackLedgerId = fallbackLedgerId,
                syncAccountBalance = syncAccountBalance
            )
        }
    }

    private fun pruneOldSnapshots(context: Context) {
        val files = snapshotDir(context)
            .listFiles { f -> f.isFile && f.name.endsWith(".csv", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        if (files.size > MAX_SNAPSHOTS) {
            files.drop(MAX_SNAPSHOTS).forEach { runCatching { it.delete() } }
        }
    }

    private fun toSnapshotInfo(file: File): LocalSnapshotInfo {
        val formattedTime = Instant.ofEpochMilli(file.lastModified())
            .atZone(ZoneId.systemDefault())
            .format(displayTimeFmt)
        return LocalSnapshotInfo(
            fileName = file.name,
            absolutePath = file.absolutePath,
            createdTimeFormatted = formattedTime,
            sizeBytes = file.length()
        )
    }
}
