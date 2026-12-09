package com.suzhang.app.util

import com.suzhang.app.data.local.AppDatabase
import com.suzhang.app.data.local.PresetTemplates
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionEntity
import com.suzhang.app.data.local.entity.TransactionTagCrossRef
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

enum class CsvExportScope(val title: String, val subtitle: String) {
    ALL_LEDGERS("导出全部账本账单", "完整备份所有账本的全部历史记录"),
    CURRENT_LEDGER("仅导出当前账本", "导出当前所选账本内的全部历史记录"),
    CURRENT_MONTH("仅导出当前月份", "导出当前视图所选自然月的账单明细")
}

data class CsvImportSummary(
    val detectedFormat: String,
    val importedCount: Int,
    val skippedDuplicateCount: Int,
    val skippedInvalidCount: Int
)

object CsvBillManager {

    private val exportTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
    private val parseFormatters = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
        DateTimeFormatter.ofPattern("yyyy/M/d H:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy/M/d H:mm"),
        DateTimeFormatter.ofPattern("yyyy-M-d H:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-M-d H:mm")
    )
    private val parseDateOnlyFormatters = listOf(
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("yyyy/M/d"),
        DateTimeFormatter.ofPattern("yyyy-M-d"),
        DateTimeFormatter.ofPattern("yyyy.M.d")
    )

    /**
     * 将账单列表写为带 UTF-8 BOM 的标准 CSV 文件，Windows Excel / WPS 双击直接打开中文零乱码。
     */
    suspend fun exportToStream(
        outputStream: OutputStream,
        transactions: List<TransactionWithDetails>,
        ledgersMap: Map<Long, LedgerEntity>,
        categoriesMap: Map<Long, CategoryEntity>
    ): Int = withContext(Dispatchers.IO) {
        val writer = outputStream.bufferedWriter(Charsets.UTF_8)
        writer.use { out ->
            // 写入 UTF-8 BOM (\uFEFF)，保证 Excel 打开中文不乱码
            out.write("\uFEFF")
            out.write("日期时间,账本,交易类型,一级分类,二级分类,金额(元),资金账户,转入账户,标签,备注,不计入统计,外部单号\r\n")

            val zone = ZoneId.systemDefault()
            val sorted = transactions.sortedByDescending { it.transaction.occurredAt }
            for (item in sorted) {
                val tx = item.transaction
                val timeStr = Instant.ofEpochMilli(tx.occurredAt).atZone(zone).format(exportTimeFormatter)
                val ledgerName = ledgersMap[tx.ledgerId]?.name ?: "日常账本"
                val typeStr = when (tx.type) {
                    TransactionType.EXPENSE -> "支出"
                    TransactionType.INCOME -> "收入"
                    TransactionType.TRANSFER -> "转账"
                    TransactionType.REFUND -> "退款"
                    TransactionType.ADJUSTMENT -> "余额校准"
                }

                val cat = item.category
                val parentCat = cat?.parentId?.let { categoriesMap[it] }
                val level1Name = when {
                    tx.type == TransactionType.TRANSFER || tx.type == TransactionType.ADJUSTMENT -> ""
                    parentCat != null -> parentCat.name
                    cat != null -> cat.name
                    else -> ""
                }
                val level2Name = when {
                    tx.type == TransactionType.TRANSFER || tx.type == TransactionType.ADJUSTMENT -> ""
                    parentCat != null -> cat.name
                    else -> ""
                }

                val amountStr = MoneyUtils.formatCents(tx.amountCents, hide = false, withGrouping = false)
                val accountName = item.account?.name.orEmpty()
                val targetAccountName = if (tx.type == TransactionType.TRANSFER) item.targetAccount?.name.orEmpty() else ""
                val tagsStr = item.tags.joinToString(" ") { "#${it.name}" }
                val excludeStr = if (tx.excludeFromStats) "是" else "否"
                val extNo = tx.externalTradeNo.orEmpty()

                val row = listOf(
                    timeStr,
                    ledgerName,
                    typeStr,
                    level1Name,
                    level2Name,
                    amountStr,
                    accountName,
                    targetAccountName,
                    tagsStr,
                    tx.note,
                    excludeStr,
                    extNo
                ).joinToString(",") { escapeCsvCell(it) }

                out.write(row)
                out.write("\r\n")
            }
            out.flush()
            sorted.size
        }
    }

    /**
     * 从 CSV 输入流智能识别编码（UTF-8 / GB18030）与表格格式（轻记标准 CSV / 微信官方账单 / 支付宝官方账单 / 通用自定义表格）并原子导入。
     */
    suspend fun importFromStream(
        inputStream: InputStream,
        db: AppDatabase,
        fallbackLedgerId: Long,
        syncAccountBalance: Boolean
    ): Result<CsvImportSummary> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = inputStream.use { it.readBytes() }
            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(Exception("所选 CSV 文件内容为空"))
            }

            val csvText = decodeSmartCharset(rawBytes)
            val allRows = parseCsvRows(csvText).filter { row -> row.any { it.isNotBlank() } }
            if (allRows.size < 2) {
                return@withContext Result.failure(Exception("未检测到有效的表头或账单数据行"))
            }

            // 自动寻找真实表头行（跳过微信/支付宝账单前 15~25 行的汇总说明信息）
            var headerRowIndex = -1
            var detectedFormat = "通用 CSV 表格"

            for (idx in 0 until minOf(allRows.size, 40)) {
                val cols = allRows[idx].map { it.trim().removePrefix("\uFEFF") }
                val joined = cols.joinToString("|")
                when {
                    cols.any { it == "一级分类" } && cols.any { it.startsWith("金额") } -> {
                        headerRowIndex = idx
                        detectedFormat = "轻记标准 CSV"
                        break
                    }
                    cols.contains("交易时间") && cols.contains("收/支") && cols.any { it.contains("支付方式") } && cols.any { it.contains("交易单号") } -> {
                        headerRowIndex = idx
                        detectedFormat = "微信支付官方账单"
                        break
                    }
                    cols.contains("交易时间") && cols.contains("收/支") && (joined.contains("收/付款方式") || joined.contains("交易订单号") || joined.contains("商品说明")) -> {
                        headerRowIndex = idx
                        detectedFormat = "支付宝官方账单"
                        break
                    }
                    cols.any { it.contains("时间") || it.contains("日期") || it.equals("date", true) } &&
                        cols.any { it.contains("金额") || it.equals("amount", true) } -> {
                        headerRowIndex = idx
                        detectedFormat = "自定义 CSV 表格"
                        break
                    }
                }
            }

            if (headerRowIndex < 0 || headerRowIndex >= allRows.lastIndex) {
                return@withContext Result.failure(Exception("无法识别 CSV 表头，请确保包含「日期/时间」与「金额」列"))
            }

            val headers = allRows[headerRowIndex].map { it.trim().removePrefix("\uFEFF") }
            val dataRows = allRows.subList(headerRowIndex + 1, allRows.size)

            fun colIdx(vararg candidates: String): Int {
                for (cand in candidates) {
                    val exact = headers.indexOfFirst { it.equals(cand, ignoreCase = true) }
                    if (exact >= 0) return exact
                }
                for (cand in candidates) {
                    val fuzzy = headers.indexOfFirst { it.contains(cand, ignoreCase = true) }
                    if (fuzzy >= 0) return fuzzy
                }
                return -1
            }

            val idxTime = colIdx("日期时间", "交易时间", "日期", "时间", "date")
            val idxLedger = colIdx("账本", "ledger")
            val idxType = colIdx("交易类型", "收/支", "收支", "类型", "type")
            val idxCat1 = colIdx("一级分类", "交易分类", "分类", "类别", "category")
            val idxCat2 = colIdx("二级分类", "子分类", "子类")
            val idxAmount = colIdx("金额(元)", "金额", "amount")
            val idxAccount = colIdx("资金账户", "支付方式", "收/付款方式", "账户", "account")
            val idxTargetAcc = colIdx("转入账户", "目标账户")
            val idxTags = colIdx("标签", "tags")
            val idxNote = colIdx("备注", "商品说明", "商品", "说明", "描述", "note")
            val idxCounterparty = colIdx("交易对方", "商户")
            val idxStatus = colIdx("当前状态", "交易状态")
            val idxExclude = colIdx("不计入统计")
            val idxTradeNo = colIdx("外部单号", "交易单号", "交易订单号")

            if (idxTime < 0 || idxAmount < 0) {
                return@withContext Result.failure(Exception("CSV 缺少必要的「时间」或「金额」列"))
            }

            var imported = 0
            var skippedDup = 0
            var skippedInvalid = 0

            db.withTransaction {
                val ledgerDao = db.ledgerDao()
                val accountDao = db.accountDao()
                val categoryDao = db.categoryDao()
                val tagDao = db.tagDao()
                val txDao = db.transactionDao()

                val ledgers = ledgerDao.getAllLedgers().toMutableList()
                val accounts = accountDao.getAllAccounts().toMutableList()
                val tags = tagDao.getAllTags().toMutableList()
                val categoriesByLedger = mutableMapOf<Long, MutableList<CategoryEntity>>()

                suspend fun catsOf(lId: Long): MutableList<CategoryEntity> {
                    return categoriesByLedger.getOrPut(lId) {
                        categoryDao.getCategoriesByLedger(lId).toMutableList()
                    }
                }

                // 已有流水去重指纹集
                val existingTxs = txDao.getAllRawTransactions()
                val existingTradeNos = existingTxs.mapNotNull { it.externalTradeNo?.trim()?.takeIf { s -> s.isNotEmpty() } }.toMutableSet()
                val existingFingerprints = existingTxs.mapTo(mutableSetOf()) { tx ->
                    "${tx.ledgerId}|${tx.type.name}|${tx.amountCents}|${tx.occurredAt / 60000L}|${tx.note.trim()}"
                }

                val defaultLedger = ledgers.firstOrNull { it.id == fallbackLedgerId }
                    ?: ledgers.firstOrNull { it.isDefault }
                    ?: ledgers.first()

                suspend fun resolveOrCreateLedger(name: String): LedgerEntity {
                    val clean = name.trim()
                    if (clean.isEmpty()) return defaultLedger
                    ledgers.firstOrNull { it.name.equals(clean, ignoreCase = true) }?.let { return it }
                    val newId = ledgerDao.insertLedger(
                        LedgerEntity(name = clean, iconKey = "book", colorIndex = ledgers.size % 8, sortOrder = ledgers.size)
                    )
                    PresetTemplates.populateCategoriesForLedger(categoryDao, newId, LedgerTemplateType.DAILY)
                    val created = LedgerEntity(id = newId, name = clean, iconKey = "book", colorIndex = ledgers.size % 8, sortOrder = ledgers.size)
                    ledgers.add(created)
                    return created
                }

                suspend fun resolveOrCreateAccount(rawName: String, channelHint: String): AccountEntity {
                    val clean = rawName.trim().removeSuffix("/")
                    if (clean.isEmpty() || clean == "零钱" || clean == "微信零钱") {
                        if (channelHint == "微信支付官方账单" || clean.contains("零钱")) {
                            accounts.firstOrNull { it.name.contains("微信") }?.let { return it }
                        }
                        if (channelHint == "支付宝官方账单") {
                            accounts.firstOrNull { it.name.contains("支付宝") }?.let { return it }
                        }
                        return accounts.first()
                    }
                    // 优先精确或常见别名匹配
                    accounts.firstOrNull { it.name.equals(clean, ignoreCase = true) }?.let { return it }
                    when {
                        clean.contains("花呗") || clean.contains("白条") ->
                            accounts.firstOrNull { it.name.contains("花呗") || it.accountType == AccountType.CREDIT }?.let { return it }
                        clean.contains("信用卡") ->
                            accounts.firstOrNull { it.name.contains("信用卡") }?.let { return it }
                        clean.contains("余额") && channelHint == "支付宝官方账单" ->
                            accounts.firstOrNull { it.name.contains("支付宝") }?.let { return it }
                        clean.contains("储蓄卡") || clean.contains("银行") ->
                            accounts.firstOrNull { it.name.contains("储蓄卡") }?.let { return it }
                        clean.contains("微信") ->
                            accounts.firstOrNull { it.name.contains("微信") }?.let { return it }
                        clean.contains("支付宝") ->
                            accounts.firstOrNull { it.name.contains("支付宝") }?.let { return it }
                    }
                    // 若是轻记 CSV 中用户自己新建过的独立账户名，则自动补建该账户
                    val isCredit = clean.contains("花呗") || clean.contains("白条") || clean.contains("信用")
                    val newAcc = AccountEntity(
                        name = clean.take(20),
                        accountType = if (isCredit) AccountType.CREDIT else AccountType.DEBIT,
                        balanceCents = 0L,
                        iconKey = if (isCredit) "card" else "wallet",
                        colorIndex = accounts.size % 8,
                        sortOrder = accounts.size
                    )
                    val newId = accountDao.insertAccount(newAcc)
                    val saved = newAcc.copy(id = newId)
                    accounts.add(saved)
                    return saved
                }

                suspend fun resolveCategoryForRow(
                    ledgerId: Long,
                    txType: TransactionType,
                    cat1Raw: String,
                    cat2Raw: String,
                    merchantAndNote: String
                ): Long? {
                    if (txType == TransactionType.TRANSFER || txType == TransactionType.ADJUSTMENT) return null
                    val catType = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                    val ledgerCats = catsOf(ledgerId)

                    val c1 = cat1Raw.trim()
                    val c2 = cat2Raw.trim()

                    // 1. 显式指定了一级/二级分类（如轻记标准 CSV 或自定义 CSV）
                    if (c1.isNotEmpty() && detectedFormat != "支付宝官方账单") {
                        var parent = ledgerCats.firstOrNull { it.parentId == null && it.type == catType && it.name.equals(c1, true) }
                        if (parent == null) {
                            // 看是否直接填了某个现有的二级子类名
                            val directSub = ledgerCats.firstOrNull { it.type == catType && it.name.equals(c1, true) }
                            if (directSub != null && c2.isEmpty()) return directSub.id
                            val pEntity = CategoryEntity(
                                ledgerId = ledgerId,
                                parentId = null,
                                type = catType,
                                name = c1,
                                iconKey = if (catType == CategoryType.INCOME) "salary" else "dining",
                                colorIndex = ledgerCats.count { it.parentId == null } % 8,
                                sortOrder = ledgerCats.count { it.parentId == null }
                            )
                            val pId = categoryDao.insertCategory(pEntity)
                            parent = pEntity.copy(id = pId)
                            ledgerCats.add(parent)
                        }
                        if (c2.isEmpty()) return parent.id
                        var child = ledgerCats.firstOrNull { it.parentId == parent.id && it.name.equals(c2, true) }
                        if (child == null) {
                            val cEntity = CategoryEntity(
                                ledgerId = ledgerId,
                                parentId = parent.id,
                                type = catType,
                                name = c2,
                                iconKey = parent.iconKey,
                                colorIndex = parent.colorIndex,
                                sortOrder = ledgerCats.count { it.parentId == parent.id }
                            )
                            val cId = categoryDao.insertCategory(cEntity)
                            child = cEntity.copy(id = cId)
                            ledgerCats.add(child)
                        }
                        return child.id
                    }

                    // 2. 针对微信/支付宝账单按商户与商品说明关键词智能匹配分类
                    val text = "$c1 $merchantAndNote".lowercase()
                    val keywordCandidates: List<String> = if (catType == CategoryType.INCOME) {
                        when {
                            text.containsAny("工资", "薪资", "绩效", "奖金") -> listOf("基本工资", "薪资")
                            text.containsAny("利息", "理财", "收益", "分红") -> listOf("利息收益", "理财")
                            text.containsAny("报销") -> listOf("报销到账", "其他收入")
                            text.containsAny("红包", "转账") -> listOf("红包礼金", "其他收入")
                            else -> listOf("其他收入", "薪资")
                        }
                    } else {
                        when {
                            text.containsAny("瑞幸", "星巴克", "喜茶", "霸王茶姬", "奈雪", "蜜雪", "咖啡", "奶茶", "茶百道", "古茗") -> listOf("奶茶咖啡", "餐饮")
                            text.containsAny("美团", "饿了么", "外卖") -> listOf("外卖", "餐饮")
                            text.containsAny("肯德基", "麦当劳", "必胜客", "早餐", "午餐", "晚餐", "面", "饭", "餐饮", "美食", "小吃", "食堂") -> listOf("三餐", "餐饮")
                            text.containsAny("火锅", "烧烤", "烤肉", "酒楼", "餐厅") -> listOf("请客聚餐", "餐饮")
                            text.containsAny("水果", "零食", "烘焙", "面包", "蛋糕") -> listOf("水果零食", "餐饮")
                            text.containsAny("地铁", "公交", "一卡通", "乘车", "单车", "哈啰") -> listOf("公交地铁", "交通")
                            text.containsAny("滴滴", "打车", "高德打车", "出租车", "曹操", "T3") -> listOf("打车出行", "交通")
                            text.containsAny("12306", "铁路", "航空", "机票", "携程", "去哪儿") -> listOf("火车机票", "交通")
                            text.containsAny("加油", "石化", "石油", "充电") -> listOf("加油充电", "交通")
                            text.containsAny("停车") -> listOf("停车过路", "交通")
                            text.containsAny("房租", "租金", "房贷") -> listOf("房租房贷", "居住")
                            text.containsAny("电费", "水费", "燃气", "供电", "水务") -> listOf("水电燃气", "居住")
                            text.containsAny("宽带", "话费", "移动", "联通", "电信", "物业") -> listOf("物业宽带", "居住")
                            text.containsAny("医院", "药房", "药店", "诊所", "体检", "医保") -> listOf("买药看病", "医疗")
                            text.containsAny("会员", "视频", "音乐", "电影", "影城", "网吧", "steam", "游戏") -> listOf("影音会员", "娱乐")
                            text.containsAny("书", "课程", "文具", "知网") -> listOf("书籍资料", "学习")
                            text.containsAny("服饰", "优衣库", "衣服", "鞋") -> listOf("服饰鞋帽", "购物")
                            text.containsAny("超市", "便利", "罗森", "全家", "7-11", "沃尔玛", "山姆", "盒马", "百货", "淘宝", "京东", "拼多多") -> listOf("日用百货", "购物")
                            else -> listOf("日用百货", "购物", "餐饮")
                        }
                    }

                    for (kw in keywordCandidates) {
                        ledgerCats.firstOrNull { it.type == catType && it.name.contains(kw) }?.let { return it.id }
                    }
                    return ledgerCats.firstOrNull { it.type == catType && it.parentId == null }?.id
                }

                for (row in dataRows) {
                    fun cell(i: Int): String = if (i in row.indices) row[i].trim() else ""

                    val statusText = cell(idxStatus)
                    if (statusText.contains("交易关闭") || statusText.contains("未支付") || statusText.contains("失败")) {
                        skippedInvalid++
                        continue
                    }

                    val occurredMillis = parseFlexibleDateTime(cell(idxTime))
                    val rawAmountStr = cell(idxAmount)
                    val parsedAmountCents = parseCsvAmountCents(rawAmountStr)
                    if (occurredMillis == null || parsedAmountCents == null || parsedAmountCents == 0L) {
                        skippedInvalid++
                        continue
                    }

                    val rawTypeStr = if ( detectedFormat == "微信支付官方账单" || detectedFormat == "支付宝官方账单" ) {
                        cell(idxType)
                    } else {
                        cell(idxType)
                    }

                    val txType = when {
                        rawTypeStr.contains("支出") || rawTypeStr.equals("EXPENSE", true) -> TransactionType.EXPENSE
                        rawTypeStr.contains("收入") || rawTypeStr.equals("INCOME", true) -> TransactionType.INCOME
                        rawTypeStr.contains("转账") || rawTypeStr.contains("还款") || rawTypeStr.equals("TRANSFER", true) -> TransactionType.TRANSFER
                        rawTypeStr.contains("退款") || rawTypeStr.equals("REFUND", true) -> TransactionType.REFUND
                        rawTypeStr.contains("校准") || rawTypeStr.equals("ADJUSTMENT", true) -> TransactionType.ADJUSTMENT
                        rawTypeStr == "/" || rawTypeStr.contains("不计收支") || rawTypeStr.contains("中性") -> {
                            // 微信/支付宝中的信用卡或花呗还款、提现等中性流水跳过以免误算为支出
                            skippedInvalid++
                            continue
                        }
                        parsedAmountCents < 0L -> TransactionType.EXPENSE
                        else -> TransactionType.EXPENSE
                    }

                    val absCents = abs(parsedAmountCents)
                    val targetLedger = if (idxLedger >= 0 && detectedFormat == "轻记标准 CSV") {
                        resolveOrCreateLedger(cell(idxLedger))
                    } else {
                        defaultLedger
                    }

                    val counterparty = cell(idxCounterparty)
                    val rawNote = cell(idxNote)
                    val combinedNote = when {
                        counterparty.isNotBlank() && rawNote.isNotBlank() && !rawNote.contains(counterparty) ->
                            "$counterparty · $rawNote"
                        rawNote.isNotBlank() -> rawNote
                        else -> counterparty
                    }.trim().removeSuffix("/")

                    val tradeNo = cell(idxTradeNo).trim().removePrefix("\t").takeIf { it.isNotEmpty() && it != "/" }
                    if (tradeNo != null && tradeNo in existingTradeNos) {
                        skippedDup++
                        continue
                    }

                    val fingerprint = "${targetLedger.id}|${txType.name}|$absCents|${occurredMillis / 60000L}|$combinedNote"
                    if (tradeNo == null && fingerprint in existingFingerprints) {
                        skippedDup++
                        continue
                    }

                    val sourceAcc = resolveOrCreateAccount(cell(idxAccount), detectedFormat)
                    val targetAcc = if (txType == TransactionType.TRANSFER && idxTargetAcc >= 0 && cell(idxTargetAcc).isNotBlank()) {
                        resolveOrCreateAccount(cell(idxTargetAcc), detectedFormat)
                    } else {
                        null
                    }

                    val categoryId = resolveCategoryForRow(
                        ledgerId = targetLedger.id,
                        txType = txType,
                        cat1Raw = cell(idxCat1),
                        cat2Raw = cell(idxCat2),
                        merchantAndNote = combinedNote
                    )

                    val excludeStats = cell(idxExclude).let {
                        it == "是" || it.equals("true", true) || it == "1" || txType == TransactionType.ADJUSTMENT
                    }

                    val extSource = when (detectedFormat) {
                        "微信支付官方账单" -> "WECHAT_CSV"
                        "支付宝官方账单" -> "ALIPAY_CSV"
                        else -> "CSV"
                    }

                    val newTxId = txDao.insertTransaction(
                        TransactionEntity(
                            ledgerId = targetLedger.id,
                            type = txType,
                            amountCents = absCents,
                            categoryId = categoryId,
                            accountId = sourceAcc.id,
                            targetAccountId = targetAcc?.id,
                            occurredAt = occurredMillis,
                            note = combinedNote,
                            excludeFromStats = excludeStats,
                            externalSource = extSource,
                            externalTradeNo = tradeNo
                        )
                    )

                    // 处理标签列（如 "#通勤 #聚餐"）
                    if (idxTags >= 0) {
                        val rawTagTokens = cell(idxTags)
                            .split(' ', ',', '，', ';', '；')
                            .map { it.trim().removePrefix("#") }
                            .filter { it.isNotEmpty() }
                        if (rawTagTokens.isNotEmpty()) {
                            val tagRefs = mutableListOf<TransactionTagCrossRef>()
                            for (tName in rawTagTokens) {
                                var tagObj = tags.firstOrNull { it.name.equals(tName, true) }
                                if (tagObj == null) {
                                    val tId = tagDao.insertTag(TagEntity(name = tName, colorIndex = tags.size % 8, sortOrder = tags.size))
                                    tagObj = TagEntity(id = tId, name = tName, colorIndex = tags.size % 8, sortOrder = tags.size)
                                    tags.add(tagObj)
                                }
                                tagRefs.add(TransactionTagCrossRef(transactionId = newTxId, tagId = tagObj.id))
                            }
                            txDao.insertTransactionTagRefs(tagRefs)
                        }
                    }

                    // 按开关决定是否同步增减资金账户余额
                    if (syncAccountBalance && txType != TransactionType.ADJUSTMENT) {
                        suspend fun updateMemAndDbBalance(accId: Long, cashDelta: Long) {
                            val idx = accounts.indexOfFirst { it.id == accId }
                            if (idx < 0) return
                            val cur = accounts[idx]
                            val nextBal = if (cur.accountType == AccountType.DEBIT) {
                                cur.balanceCents + cashDelta
                            } else {
                                cur.balanceCents - cashDelta
                            }
                            accountDao.updateBalance(accId, nextBal)
                            accounts[idx] = cur.copy(balanceCents = nextBal)
                        }

                        when (txType) {
                            TransactionType.EXPENSE -> updateMemAndDbBalance(sourceAcc.id, -absCents)
                            TransactionType.INCOME, TransactionType.REFUND -> updateMemAndDbBalance(sourceAcc.id, +absCents)
                            TransactionType.TRANSFER -> {
                                updateMemAndDbBalance(sourceAcc.id, -absCents)
                                if (targetAcc != null && targetAcc.id != sourceAcc.id) {
                                    updateMemAndDbBalance(targetAcc.id, +absCents)
                                }
                            }
                            TransactionType.ADJUSTMENT -> Unit
                        }
                    }

                    if (tradeNo != null) existingTradeNos.add(tradeNo)
                    existingFingerprints.add(fingerprint)
                    imported++
                }
            }

            Result.success(
                CsvImportSummary(
                    detectedFormat = detectedFormat,
                    importedCount = imported,
                    skippedDuplicateCount = skippedDup,
                    skippedInvalidCount = skippedInvalid
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("解析 CSV 失败：${e.localizedMessage ?: "文件格式异常"}"))
        }
    }

    private fun String.containsAny(vararg keywords: String): Boolean =
        keywords.any { this.contains(it, ignoreCase = true) }

    private fun decodeSmartCharset(bytes: ByteArray): String {
        // UTF-8 BOM
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        return try {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            // Windows Excel 默认保存的中文 CSV 及支付宝官方 CSV 为 GBK / GB18030
            Charset.forName("GB18030").decode(ByteBuffer.wrap(bytes)).toString()
        }
    }

    private fun escapeCsvCell(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace("\n", " ")
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    private fun parseCsvRows(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < content.length && content[i + 1] == '"') {
                            currentCell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentCell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentCell.toString())
                    currentCell.clear()
                }
                ch == '\r' -> {
                    if (i + 1 < content.length && content[i + 1] == '\n') i++
                    currentRow.add(currentCell.toString())
                    currentCell.clear()
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                ch == '\n' -> {
                    currentRow.add(currentCell.toString())
                    currentCell.clear()
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                }
                else -> currentCell.append(ch)
            }
            i++
        }
        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString())
            rows.add(currentRow)
        }
        return rows
    }

    private fun parseFlexibleDateTime(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("\t")
        if (cleaned.isEmpty()) return null
        val zone = ZoneId.systemDefault()
        for (fmt in parseFormatters) {
            try {
                return LocalDateTime.parse(cleaned, fmt).atZone(zone).toInstant().toEpochMilli()
            } catch (_: Exception) {
            }
        }
        for (fmt in parseDateOnlyFormatters) {
            try {
                return LocalDate.parse(cleaned, fmt).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun parseCsvAmountCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("¥", "")
            .replace("￥", "")
            .replace("$", "")
            .replace(",", "")
            .replace("元", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
        } catch (_: Exception) {
            null
        }
    }
}
