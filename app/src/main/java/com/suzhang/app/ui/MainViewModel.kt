package com.suzhang.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.suzhang.app.BuildConfig
import com.suzhang.app.data.local.AppDatabase
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.BudgetEntity
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.local.entity.TransactionType
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.data.preferences.AppFontScale
import com.suzhang.app.data.preferences.AppFontStyle
import com.suzhang.app.data.preferences.UserPreferencesRepository
import com.suzhang.app.data.preferences.UserPrefs
import com.suzhang.app.data.repository.BookkeepingRepository
import com.suzhang.app.data.repository.DeletedTransactionBackup
import com.suzhang.app.domain.capture.TransactionDraft
import com.suzhang.app.util.ApkAutoUpdater
import com.suzhang.app.util.ApkDownloadProgress
import com.suzhang.app.util.AutoSnapshotManager
import com.suzhang.app.util.CsvBillManager
import com.suzhang.app.util.CsvExportScope
import com.suzhang.app.util.CsvImportSummary
import com.suzhang.app.util.DateUtils
import com.suzhang.app.util.GitHubUpdateChecker
import com.suzhang.app.util.GitHubVersionInfo
import com.suzhang.app.util.LocalSnapshotInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class BudgetAlertLevel {
    NONE,
    NORMAL,
    WARNING,
    OVER_BUDGET
}

data class CategoryBudgetItemUi(
    val parentCategory: CategoryEntity,
    val limitCents: Long,
    val spentCents: Long,
    val remainingCents: Long,
    val usedRatio: Float,
    val alertLevel: BudgetAlertLevel
)

data class BudgetOverviewUi(
    val totalLimitCents: Long = 0L,
    val spentCents: Long = 0L,
    val remainingCents: Long = 0L,
    val dailyAvailableCents: Long = 0L,
    val remainingDaysInMonth: Int = 1,
    val usedRatio: Float = 0f,
    val alertLevel: BudgetAlertLevel = BudgetAlertLevel.NONE,
    val categoryBudgets: List<CategoryBudgetItemUi> = emptyList()
)

data class DailyBarPoint(
    val date: LocalDate,
    val dayOfMonth: Int,
    val expenseCents: Long,
    val incomeCents: Long,
    val items: List<TransactionWithDetails>
)

data class MonthlyBarPoint(
    val month: Int,
    val expenseCents: Long,
    val incomeCents: Long
)

data class TransactionFilterSpec(
    val type: TransactionType? = null,
    val parentCategoryId: Long? = null,
    val accountId: Long? = null,
    val tagId: Long? = null,
    val minAmountCents: Long? = null,
    val maxAmountCents: Long? = null
) {
    val activeCount: Int
        get() = listOfNotNull(
            type,
            parentCategoryId,
            accountId,
            tagId,
            minAmountCents ?: maxAmountCents
        ).size

    val isActive: Boolean get() = activeCount > 0
}

data class DayTransactionGroup(
    val date: LocalDate,
    val headerLabel: String,
    val dayExpenseCents: Long,
    val dayIncomeCents: Long,
    val items: List<TransactionWithDetails>
)

data class ChildCategoryStat(
    val categoryId: Long,
    val name: String,
    val netAmountCents: Long,
    val ratioInParent: Float
)

data class ParentCategoryStat(
    val parentCategory: CategoryEntity,
    val netAmountCents: Long,
    val ratioInTotal: Float,
    val count: Int,
    val children: List<ChildCategoryStat>
)

data class MainUiState(
    val isReady: Boolean = false,
    val ledgers: List<LedgerEntity> = emptyList(),
    val selectedLedgerId: Long = 0L,
    val activeWriteLedger: LedgerEntity? = null,
    val accounts: List<AccountEntity> = emptyList(),
    val debitAccounts: List<AccountEntity> = emptyList(),
    val creditAccounts: List<AccountEntity> = emptyList(),
    val totalAssetsCents: Long = 0L,
    val totalDebtCents: Long = 0L,
    val netWorthCents: Long = 0L,
    val allCategoriesMap: Map<Long, CategoryEntity> = emptyMap(),
    val activeLedgerCategories: List<CategoryEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val currentYearMonth: YearMonth = YearMonth.now(),
    val searchQuery: String = "",
    val filterSpec: TransactionFilterSpec = TransactionFilterSpec(),
    val filteredCount: Int = 0,
    val monthExpenseCents: Long = 0L,
    val monthIncomeCents: Long = 0L,
    val dayGroups: List<DayTransactionGroup> = emptyList(),
    val dailyPoints: List<DailyBarPoint> = emptyList(),
    val yearlyPoints: List<MonthlyBarPoint> = emptyList(),
    val yearExpenseCents: Long = 0L,
    val yearIncomeCents: Long = 0L,
    val topMonthExpenses: List<TransactionWithDetails> = emptyList(),
    val topYearExpenses: List<TransactionWithDetails> = emptyList(),
    val expenseCategoryStats: List<ParentCategoryStat> = emptyList(),
    val incomeCategoryStats: List<ParentCategoryStat> = emptyList(),
    val budgetOverview: BudgetOverviewUi = BudgetOverviewUi(),
    val recordedDaysCount: Int = 0,
    val totalRecordsCount: Int = 0,
    val prefs: UserPrefs = UserPrefs(),
    val hideAmounts: Boolean = false,
    val autoOpenQuickAddOnLaunch: Boolean = false,
    val lastUsedAccountId: Long = 0L,
    val hasUpdateBadge: Boolean = false,
    val cachedUpdateInfo: GitHubVersionInfo? = null,
    val localSnapshots: List<LocalSnapshotInfo> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = BookkeepingRepository(db)
    private val prefsRepo = UserPreferencesRepository(application)

    private val currentYearMonthFlow = MutableStateFlow(YearMonth.now())
    private val searchQueryFlow = MutableStateFlow("")
    private val filterSpecFlow = MutableStateFlow(TransactionFilterSpec())
    private val cachedUpdateInfoFlow = MutableStateFlow<GitHubVersionInfo?>(null)
    private val localSnapshotsFlow = MutableStateFlow<List<LocalSnapshotInfo>>(emptyList())
    private var activeDownloadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            ApkAutoUpdater.cleanOldApkCache(getApplication())
            refreshLocalSnapshots()

            // 延迟 2.5 秒后按需执行每日最多 1 次的后台静默更新检查（零弹窗，不干扰 3 秒快速记账）
            delay(2500L)
            val prefs = prefsRepo.userPrefsFlow.first()
            val todayEpoch = LocalDate.now().toEpochDay()
            if (prefs.dailySilentUpdateCheck && todayEpoch > prefs.lastSilentCheckEpochDay) {
                GitHubUpdateChecker.checkLatestVersion().onSuccess { info ->
                    cachedUpdateInfoFlow.value = info
                    prefsRepo.recordUpdateCheckResult(todayEpoch, info.latestVersion)
                }
            }
        }
    }

    private val effectiveLedgerAndYearFlow = combine(
        repository.observeLedgers(),
        prefsRepo.userPrefsFlow,
        currentYearMonthFlow
    ) { ledgers, prefs, ym ->
        val resolvedLedgerId = when {
            prefs.selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID -> UserPreferencesRepository.ALL_LEDGERS_ID
            ledgers.any { it.id == prefs.selectedLedgerId } -> prefs.selectedLedgerId
            else -> ledgers.firstOrNull { it.isDefault }?.id ?: ledgers.firstOrNull()?.id ?: 0L
        }
        resolvedLedgerId to ym.year
    }

    // 订阅当前所选自然年的全量流水（同时支撑当月明细/日历/环形图 与 年度 12 个月趋势/年度排行，零二次查询开销）
    private val yearTransactionsFlow = effectiveLedgerAndYearFlow.flatMapLatest { (ledgerId, year) ->
        val zone = ZoneId.systemDefault()
        val startMillis = LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        repository.observeTransactionsInPeriod(ledgerId, startMillis, endMillis)
    }

    private data class CoreMetaBundle(
        val ledgers: List<LedgerEntity>,
        val accounts: List<AccountEntity>,
        val allCategories: List<CategoryEntity>,
        val tags: List<TagEntity>,
        val budgets: List<BudgetEntity>,
        val allTimestamps: List<Long>,
        val prefs: UserPrefs
    )

    private val coreMetaFlow = combine(
        combine(
            repository.observeLedgers(),
            repository.observeActiveAccounts(),
            repository.observeAllActiveCategories(),
            repository.observeTags()
        ) { l, a, c, t -> Quad(l, a, c, t) },
        repository.observeAllBudgets(),
        repository.observeAllOccurredTimestamps(),
        prefsRepo.userPrefsFlow
    ) { quad, budgets, timestamps, prefs ->
        CoreMetaBundle(
            ledgers = quad.first,
            accounts = quad.second,
            allCategories = quad.third,
            tags = quad.fourth,
            budgets = budgets,
            allTimestamps = timestamps,
            prefs = prefs
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private data class ExtraRuntimeBundle(
        val ym: YearMonth,
        val query: String,
        val filterSpec: TransactionFilterSpec,
        val cachedUpdate: GitHubVersionInfo?,
        val snapshots: List<LocalSnapshotInfo>
    )

    private val extraRuntimeFlow = combine(
        currentYearMonthFlow,
        searchQueryFlow,
        filterSpecFlow,
        cachedUpdateInfoFlow,
        localSnapshotsFlow
    ) { ym, query, filterSpec, cachedUpdate, snapshots ->
        ExtraRuntimeBundle(ym, query, filterSpec, cachedUpdate, snapshots)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreMetaFlow,
        yearTransactionsFlow,
        extraRuntimeFlow
    ) { meta, yearTransactions, extra ->
        val ym = extra.ym
        val query = extra.query
        val filterSpec = extra.filterSpec
        val ledgers = meta.ledgers
        val defaultLedger = ledgers.firstOrNull { it.isDefault } ?: ledgers.firstOrNull()
        val selectedLedgerId = when {
            meta.prefs.selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID ->
                UserPreferencesRepository.ALL_LEDGERS_ID
            ledgers.any { it.id == meta.prefs.selectedLedgerId } ->
                meta.prefs.selectedLedgerId
            else -> defaultLedger?.id ?: 0L
        }

        val activeWriteLedger = ledgers.firstOrNull { it.id == selectedLedgerId } ?: defaultLedger
        val categoryMap = meta.allCategories.associateBy { it.id }
        val activeLedgerCategories = if (activeWriteLedger != null) {
            meta.allCategories.filter { it.ledgerId == activeWriteLedger.id }
        } else {
            emptyList()
        }

        // 净资产
        val debitAccounts = meta.accounts.filter { it.accountType == AccountType.DEBIT }
        val creditAccounts = meta.accounts.filter { it.accountType == AccountType.CREDIT }
        val totalAssets = debitAccounts.filter { it.includeInNetWorth }.sumOf { it.balanceCents }
        val totalDebt = creditAccounts.filter { it.includeInNetWorth }.sumOf { it.balanceCents }
        val netWorth = totalAssets - totalDebt

        // 切出当月原始流水
        val (monthStart, monthEnd) = DateUtils.yearMonthRangeMillis(ym)
        val rawMonthTransactions = yearTransactions.filter {
            it.transaction.occurredAt in monthStart until monthEnd
        }

        // 多条件组合过滤 + 搜索关键词过滤
        val trimmedQuery = query.trim().lowercase()
        val filteredMonthTransactions = rawMonthTransactions.filter { item ->
            val tx = item.transaction
            val cat = item.category
            val parentCat = cat?.parentId?.let { categoryMap[it] }
            val resolvedParentId = parentCat?.id ?: cat?.id

            val matchQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                val tagMatch = item.tags.any { it.name.lowercase().contains(trimmedQuery.removePrefix("#")) }
                tx.note.lowercase().contains(trimmedQuery) ||
                    (cat?.name?.lowercase()?.contains(trimmedQuery) == true) ||
                    (parentCat?.name?.lowercase()?.contains(trimmedQuery) == true) ||
                    (item.account?.name?.lowercase()?.contains(trimmedQuery) == true) ||
                    (item.targetAccount?.name?.lowercase()?.contains(trimmedQuery) == true) ||
                    tagMatch
            }

            val matchType = filterSpec.type == null || tx.type == filterSpec.type
            val matchCat = filterSpec.parentCategoryId == null || resolvedParentId == filterSpec.parentCategoryId
            val matchAcc = filterSpec.accountId == null || tx.accountId == filterSpec.accountId || tx.targetAccountId == filterSpec.accountId
            val matchTag = filterSpec.tagId == null || item.tags.any { it.id == filterSpec.tagId }
            val matchMin = filterSpec.minAmountCents == null || tx.amountCents >= filterSpec.minAmountCents
            val matchMax = filterSpec.maxAmountCents == null || tx.amountCents <= filterSpec.maxAmountCents

            matchQuery && matchType && matchCat && matchAcc && matchTag && matchMin && matchMax
        }

        // 本月收支计算
        var monthExpenseRaw = 0L
        var monthIncomeRaw = 0L
        for (item in filteredMonthTransactions) {
            val tx = item.transaction
            if (tx.excludeFromStats) continue
            when (tx.type) {
                TransactionType.EXPENSE -> monthExpenseRaw += tx.amountCents
                TransactionType.REFUND -> monthExpenseRaw -= tx.amountCents
                TransactionType.INCOME -> monthIncomeRaw += tx.amountCents
                TransactionType.TRANSFER, TransactionType.ADJUSTMENT -> Unit
            }
        }
        val monthNetExpense = monthExpenseRaw.coerceAtLeast(0L)

        // 当月未带搜索过滤的真实净支出（用于预算准确核对，不因临时搜索词而误判预算剩余）
        var unfilteredMonthExpenseRaw = 0L
        for (item in rawMonthTransactions) {
            val tx = item.transaction
            if (tx.excludeFromStats) continue
            if (tx.type == TransactionType.EXPENSE) unfilteredMonthExpenseRaw += tx.amountCents
            if (tx.type == TransactionType.REFUND) unfilteredMonthExpenseRaw -= tx.amountCents
        }
        val unfilteredMonthNetExpense = unfilteredMonthExpenseRaw.coerceAtLeast(0L)

        // 按自然日分组（供首页明细卡片）
        val groupedByDate = filteredMonthTransactions
            .groupBy { DateUtils.toLocalDate(it.transaction.occurredAt) }
            .toSortedMap(compareByDescending { it })
            .map { (date, list) ->
                var dExp = 0L
                var dInc = 0L
                list.forEach { entry ->
                    val tx = entry.transaction
                    if (!tx.excludeFromStats) {
                        when (tx.type) {
                            TransactionType.EXPENSE -> dExp += tx.amountCents
                            TransactionType.REFUND -> dExp -= tx.amountCents
                            TransactionType.INCOME -> dInc += tx.amountCents
                            else -> Unit
                        }
                    }
                }
                DayTransactionGroup(
                    date = date,
                    headerLabel = DateUtils.formatDayGroupHeader(date),
                    dayExpenseCents = dExp.coerceAtLeast(0L),
                    dayIncomeCents = dInc,
                    items = list
                )
            }

        // 每日点序列（1..月底，供月度趋势图 & 账单日历）
        val rawByDayMap = rawMonthTransactions.groupBy { DateUtils.toLocalDate(it.transaction.occurredAt) }
        val dailyPoints = (1..ym.lengthOfMonth()).map { day ->
            val d = ym.atDay(day)
            val list = rawByDayMap[d].orEmpty()
            var dExp = 0L
            var dInc = 0L
            list.forEach { entry ->
                val tx = entry.transaction
                if (!tx.excludeFromStats) {
                    when (tx.type) {
                        TransactionType.EXPENSE -> dExp += tx.amountCents
                        TransactionType.REFUND -> dExp -= tx.amountCents
                        TransactionType.INCOME -> dInc += tx.amountCents
                        else -> Unit
                    }
                }
            }
            DailyBarPoint(
                date = d,
                dayOfMonth = day,
                expenseCents = dExp.coerceAtLeast(0L),
                incomeCents = dInc,
                items = list
            )
        }

        // 年度 1~12 月趋势序列
        val byMonthMap = yearTransactions.groupBy { DateUtils.toLocalDate(it.transaction.occurredAt).monthValue }
        var yearExpTotal = 0L
        var yearIncTotal = 0L
        val yearlyPoints = (1..12).map { m ->
            val list = byMonthMap[m].orEmpty()
            var mExp = 0L
            var mInc = 0L
            list.forEach { entry ->
                val tx = entry.transaction
                if (!tx.excludeFromStats) {
                    when (tx.type) {
                        TransactionType.EXPENSE -> mExp += tx.amountCents
                        TransactionType.REFUND -> mExp -= tx.amountCents
                        TransactionType.INCOME -> mInc += tx.amountCents
                        else -> Unit
                    }
                }
            }
            val cleanExp = mExp.coerceAtLeast(0L)
            yearExpTotal += cleanExp
            yearIncTotal += mInc
            MonthlyBarPoint(month = m, expenseCents = cleanExp, incomeCents = mInc)
        }

        // 大额消费排行榜（本月 Top 20 & 本年 Top 20）
        val topMonthExpenses = rawMonthTransactions
            .filter { !it.transaction.excludeFromStats && it.transaction.type == TransactionType.EXPENSE }
            .sortedByDescending { it.transaction.amountCents }
            .take(20)

        val topYearExpenses = yearTransactions
            .filter { !it.transaction.excludeFromStats && it.transaction.type == TransactionType.EXPENSE }
            .sortedByDescending { it.transaction.amountCents }
            .take(20)

        // 一级与二级分类占比聚合
        val expenseStats = buildCategoryHierarchyStats(
            transactions = filteredMonthTransactions,
            categoryMap = categoryMap,
            targetCategoryType = CategoryType.EXPENSE
        )
        val incomeStats = buildCategoryHierarchyStats(
            transactions = filteredMonthTransactions,
            categoryMap = categoryMap,
            targetCategoryType = CategoryType.INCOME
        )

        // 预算计算（支持自然月设定，且若当月未单独设定则自动继承该账本最近历史月份的设定值）
        val unfilteredExpenseStats = buildCategoryHierarchyStats(
            transactions = rawMonthTransactions,
            categoryMap = categoryMap,
            targetCategoryType = CategoryType.EXPENSE
        )
        val budgetOverview = computeBudgetOverview(
            ym = ym,
            selectedLedgerId = selectedLedgerId,
            activeWriteLedger = activeWriteLedger,
            ledgers = ledgers,
            activeLedgerCategories = activeLedgerCategories,
            allBudgets = meta.budgets,
            monthSpentCents = unfilteredMonthNetExpense,
            expenseStats = unfilteredExpenseStats,
            alertThresholdPercent = meta.prefs.budgetAlertPercent
        )

        // 累计记账天数与总笔数
        val recordedDays = meta.allTimestamps
            .map { DateUtils.toLocalDate(it).toEpochDay() }
            .distinct()
            .size

        MainUiState(
            isReady = ledgers.isNotEmpty(),
            ledgers = ledgers,
            selectedLedgerId = selectedLedgerId,
            activeWriteLedger = activeWriteLedger,
            accounts = meta.accounts,
            debitAccounts = debitAccounts,
            creditAccounts = creditAccounts,
            totalAssetsCents = totalAssets,
            totalDebtCents = totalDebt,
            netWorthCents = netWorth,
            allCategoriesMap = categoryMap,
            activeLedgerCategories = activeLedgerCategories,
            tags = meta.tags,
            currentYearMonth = ym,
            searchQuery = query,
            filterSpec = filterSpec,
            filteredCount = filteredMonthTransactions.size,
            monthExpenseCents = monthNetExpense,
            monthIncomeCents = monthIncomeRaw,
            dayGroups = groupedByDate,
            dailyPoints = dailyPoints,
            yearlyPoints = yearlyPoints,
            yearExpenseCents = yearExpTotal,
            yearIncomeCents = yearIncTotal,
            topMonthExpenses = topMonthExpenses,
            topYearExpenses = topYearExpenses,
            expenseCategoryStats = expenseStats,
            incomeCategoryStats = incomeStats,
            budgetOverview = budgetOverview,
            recordedDaysCount = recordedDays,
            totalRecordsCount = meta.allTimestamps.size,
            prefs = meta.prefs,
            hideAmounts = meta.prefs.hideAmounts,
            autoOpenQuickAddOnLaunch = meta.prefs.autoOpenQuickAddOnLaunch,
            lastUsedAccountId = meta.prefs.lastUsedAccountId,
            hasUpdateBadge = GitHubUpdateChecker.isRemoteNewer(
                remote = extra.cachedUpdate?.latestVersion ?: meta.prefs.discoveredRemoteVersion,
                current = BuildConfig.VERSION_NAME
            ),
            cachedUpdateInfo = extra.cachedUpdate,
            localSnapshots = extra.snapshots
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    private fun computeBudgetOverview(
        ym: YearMonth,
        selectedLedgerId: Long,
        activeWriteLedger: LedgerEntity?,
        ledgers: List<LedgerEntity>,
        activeLedgerCategories: List<CategoryEntity>,
        allBudgets: List<BudgetEntity>,
        monthSpentCents: Long,
        expenseStats: List<ParentCategoryStat>,
        alertThresholdPercent: Int
    ): BudgetOverviewUi {
        val ymInt = ym.year * 100 + ym.monthValue
        val warnRatio = alertThresholdPercent / 100f

        fun resolveLatestBudget(ledgerId: Long, categoryId: Long?): Long {
            return allBudgets
                .filter { it.ledgerId == ledgerId && it.categoryId == categoryId && it.yearMonth <= ymInt }
                .maxByOrNull { it.yearMonth }
                ?.limitCents ?: 0L
        }

        val totalLimit = if (selectedLedgerId == UserPreferencesRepository.ALL_LEDGERS_ID) {
            ledgers.sumOf { resolveLatestBudget(it.id, null) }
        } else if (activeWriteLedger != null) {
            resolveLatestBudget(activeWriteLedger.id, null)
        } else {
            0L
        }

        val nowYm = YearMonth.now()
        val remainingDays = when {
            ym == nowYm -> (ym.lengthOfMonth() - LocalDate.now().dayOfMonth + 1).coerceAtLeast(1)
            ym.isAfter(nowYm) -> ym.lengthOfMonth()
            else -> 0
        }

        val remaining = totalLimit - monthSpentCents
        val dailyAvailable = if (totalLimit > 0L && remainingDays > 0 && remaining > 0L) {
            remaining / remainingDays
        } else {
            0L
        }

        val ratio = if (totalLimit > 0L) monthSpentCents.toFloat() / totalLimit.toFloat() else 0f
        val level = when {
            totalLimit <= 0L -> BudgetAlertLevel.NONE
            monthSpentCents > totalLimit -> BudgetAlertLevel.OVER_BUDGET
            ratio >= warnRatio -> BudgetAlertLevel.WARNING
            else -> BudgetAlertLevel.NORMAL
        }

        val spentByParentMap = expenseStats.associate { it.parentCategory.id to it.netAmountCents }
        val targetLedgerId = activeWriteLedger?.id ?: 0L
        val expenseParents = activeLedgerCategories.filter { it.parentId == null && it.type == CategoryType.EXPENSE }

        val catBudgetItems = expenseParents.map { parent ->
            val catLimit = if (targetLedgerId > 0L) resolveLatestBudget(targetLedgerId, parent.id) else 0L
            val catSpent = spentByParentMap[parent.id] ?: 0L
            val catRatio = if (catLimit > 0L) catSpent.toFloat() / catLimit.toFloat() else 0f
            val catAlert = when {
                catLimit <= 0L -> BudgetAlertLevel.NONE
                catSpent > catLimit -> BudgetAlertLevel.OVER_BUDGET
                catRatio >= warnRatio -> BudgetAlertLevel.WARNING
                else -> BudgetAlertLevel.NORMAL
            }
            CategoryBudgetItemUi(
                parentCategory = parent,
                limitCents = catLimit,
                spentCents = catSpent,
                remainingCents = catLimit - catSpent,
                usedRatio = catRatio,
                alertLevel = catAlert
            )
        }.sortedWith(compareByDescending<CategoryBudgetItemUi> { it.limitCents > 0L }.thenByDescending { it.spentCents })

        return BudgetOverviewUi(
            totalLimitCents = totalLimit,
            spentCents = monthSpentCents,
            remainingCents = remaining,
            dailyAvailableCents = dailyAvailable,
            remainingDaysInMonth = remainingDays,
            usedRatio = ratio,
            alertLevel = level,
            categoryBudgets = catBudgetItems
        )
    }

    private fun buildCategoryHierarchyStats(
        transactions: List<TransactionWithDetails>,
        categoryMap: Map<Long, CategoryEntity>,
        targetCategoryType: CategoryType
    ): List<ParentCategoryStat> {
        data class MutableParentAcc(
            val parent: CategoryEntity,
            var netCents: Long = 0L,
            var txCount: Int = 0,
            val childMap: MutableMap<Long, Pair<String, Long>> = mutableMapOf()
        )

        val parentMap = mutableMapOf<Long, MutableParentAcc>()

        for (item in transactions) {
            val tx = item.transaction
            if (tx.excludeFromStats) continue
            val delta = when {
                targetCategoryType == CategoryType.EXPENSE && tx.type == TransactionType.EXPENSE -> +tx.amountCents
                targetCategoryType == CategoryType.EXPENSE && tx.type == TransactionType.REFUND -> -tx.amountCents
                targetCategoryType == CategoryType.INCOME && tx.type == TransactionType.INCOME -> +tx.amountCents
                else -> 0L
            }
            if (delta == 0L) continue

            val cat = item.category ?: continue
            val parentCat = if (cat.parentId != null) categoryMap[cat.parentId] ?: cat else cat
            val acc = parentMap.getOrPut(parentCat.id) { MutableParentAcc(parentCat) }
            acc.netCents += delta
            if (delta > 0) acc.txCount += 1

            val childKey = if (cat.parentId != null) cat.id else -parentCat.id
            val childLabel = if (cat.parentId != null) cat.name else "${parentCat.name}（直记）"
            val prev = acc.childMap[childKey]?.second ?: 0L
            acc.childMap[childKey] = childLabel to (prev + delta)
        }

        val positiveParents = parentMap.values.filter { it.netCents > 0L }.sortedByDescending { it.netCents }
        val grandTotal = positiveParents.sumOf { it.netCents }.coerceAtLeast(1L)

        return positiveParents.map { pAcc ->
            val children = pAcc.childMap.entries
                .filter { it.value.second > 0L }
                .sortedByDescending { it.value.second }
                .map { (cId, pair) ->
                    ChildCategoryStat(
                        categoryId = cId,
                        name = pair.first,
                        netAmountCents = pair.second,
                        ratioInParent = (pair.second.toFloat() / pAcc.netCents.toFloat()).coerceIn(0f, 1f)
                    )
                }
            ParentCategoryStat(
                parentCategory = pAcc.parent,
                netAmountCents = pAcc.netCents,
                ratioInTotal = (pAcc.netCents.toFloat() / grandTotal.toFloat()).coerceIn(0f, 1f),
                count = pAcc.txCount,
                children = children
            )
        }
    }

    // --- 交互操作 ---
    fun selectLedger(ledgerId: Long) {
        viewModelScope.launch { prefsRepo.setSelectedLedgerId(ledgerId) }
    }

    fun previousMonth() {
        currentYearMonthFlow.value = currentYearMonthFlow.value.minusMonths(1)
    }

    fun nextMonth() {
        currentYearMonthFlow.value = currentYearMonthFlow.value.plusMonths(1)
    }

    fun setYearMonth(ym: YearMonth) {
        currentYearMonthFlow.value = ym
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun updateFilterSpec(spec: TransactionFilterSpec) {
        filterSpecFlow.value = spec
    }

    fun resetFilters() {
        filterSpecFlow.value = TransactionFilterSpec()
        searchQueryFlow.value = ""
    }

    fun toggleHideAmounts() {
        viewModelScope.launch { prefsRepo.setHideAmounts(!uiState.value.hideAmounts) }
    }

    fun setAutoOpenQuickAdd(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoOpenQuickAddOnLaunch(enabled) }
    }

    fun updateUserProfile(nickname: String, bio: String) {
        viewModelScope.launch { prefsRepo.updateProfile(nickname, bio) }
    }

    fun setAvatarSpec(spec: String) {
        viewModelScope.launch { prefsRepo.setAvatarSpec(spec) }
    }

    fun setFontStyle(style: AppFontStyle) {
        viewModelScope.launch { prefsRepo.setFontStyle(style) }
    }

    fun setFontScale(scale: AppFontScale) {
        viewModelScope.launch { prefsRepo.setFontScale(scale) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticEnabled(enabled) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { prefsRepo.setCurrencySymbol(symbol) }
    }

    fun setBudgetAlertPercent(percent: Int) {
        viewModelScope.launch { prefsRepo.setBudgetAlertPercent(percent) }
    }

    fun saveBudget(categoryId: Long?, limitCents: Long) {
        viewModelScope.launch {
            val ledgerId = uiState.value.activeWriteLedger?.id ?: return@launch
            val ym = uiState.value.currentYearMonth
            val ymInt = ym.year * 100 + ym.monthValue
            repository.saveOrClearBudget(ledgerId, categoryId, ymInt, limitCents)
        }
    }

    fun populateDemoSampleData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val ledgerId = uiState.value.activeWriteLedger?.id ?: 0L
            repository.populateDemoSampleData(ledgerId)
            onDone()
        }
    }

    fun clearAllTransactionsAndResetBalances(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAllTransactionsAndResetBalances()
            onDone()
        }
    }

    fun saveTransaction(draft: TransactionDraft, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveOrUpdateTransaction(draft)
            prefsRepo.setLastUsedAccountId(draft.accountId)
            onSaved()
        }
    }

    private var lastDeletedBackup: DeletedTransactionBackup? = null

    fun observeAccountTransactions(accountId: Long) =
        repository.observeTransactionsByAccount(accountId)

    fun deleteTransactionWithUndo(txId: Long, onDeleted: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val backup = repository.deleteTransactionWithUndoBackup(txId)
            lastDeletedBackup = backup
            onDeleted(backup != null)
        }
    }

    fun undoLastDelete(onRestored: () -> Unit = {}) {
        val backup = lastDeletedBackup ?: return
        lastDeletedBackup = null
        viewModelScope.launch {
            repository.restoreDeletedTransaction(backup)
            onRestored()
        }
    }

    fun duplicateTransactionAsToday(original: TransactionWithDetails, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.duplicateTransactionAsNow(original)
            onDone()
        }
    }

    fun loadHistoricalNoteSuggestions(
        parentCategoryId: Long,
        subCategoryId: Long,
        onLoaded: (List<String>) -> Unit
    ) {
        viewModelScope.launch {
            val ids = if (subCategoryId > 0L) {
                listOf(subCategoryId, parentCategoryId).distinct()
            } else {
                val childIds = uiState.value.activeLedgerCategories
                    .filter { it.parentId == parentCategoryId }
                    .map { it.id }
                (listOf(parentCategoryId) + childIds).distinct()
            }
            val notes = repository.getTopHistoricalNotesForCategory(ids)
            onLoaded(notes)
        }
    }

    fun recordRefund(
        original: TransactionWithDetails,
        refundCents: Long,
        refundAccountId: Long,
        note: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val draft = TransactionDraft(
                ledgerId = original.transaction.ledgerId,
                type = TransactionType.REFUND,
                amountCents = refundCents,
                categoryId = original.transaction.categoryId,
                accountId = refundAccountId,
                relatedTransactionId = original.transaction.id,
                occurredAt = System.currentTimeMillis(),
                note = note.ifBlank { "退款：${original.category?.name ?: "原支出"}" },
                excludeFromStats = original.transaction.excludeFromStats
            )
            repository.saveOrUpdateTransaction(draft)
            onDone()
        }
    }

    fun calibrateAccountBalance(accountId: Long, targetRealCents: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val ledgerId = uiState.value.activeWriteLedger?.id ?: 1L
            repository.calibrateAccountBalance(accountId, targetRealCents, ledgerId)
            onDone()
        }
    }

    fun createLedger(
        name: String,
        template: LedgerTemplateType,
        colorIndex: Int = template.colorIndex,
        switchImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            val newId = repository.createLedgerWithTemplate(name, template, colorIndex)
            if (switchImmediately && newId > 0L) {
                prefsRepo.setSelectedLedgerId(newId)
            }
        }
    }

    fun updateLedgerDetails(ledgerId: Long, name: String, iconKey: String, colorIndex: Int) {
        viewModelScope.launch {
            repository.updateLedgerDetails(ledgerId, name, iconKey, colorIndex)
        }
    }

    fun reorderLedgers(orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderLedgers(orderedIds)
        }
    }

    fun setDefaultLedger(
        ledgerId: Long,
        switchImmediately: Boolean = true,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val ok = repository.setDefaultLedger(ledgerId)
            if (ok && switchImmediately && uiState.value.selectedLedgerId != UserPreferencesRepository.ALL_LEDGERS_ID) {
                prefsRepo.setSelectedLedgerId(ledgerId)
            }
            onResult(ok)
        }
    }

    fun deleteCustomLedger(ledgerId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = repository.deleteCustomLedger(ledgerId)
            if (ok && uiState.value.selectedLedgerId == ledgerId) {
                val defId = uiState.value.ledgers.firstOrNull { it.isDefault }?.id ?: 0L
                prefsRepo.setSelectedLedgerId(defId)
            }
            onResult(ok)
        }
    }

    fun createAccount(
        name: String,
        accountType: AccountType,
        initialBalanceCents: Long,
        iconKey: String,
        colorIndex: Int,
        note: String = "",
        includeInNetWorth: Boolean = true
    ) {
        viewModelScope.launch {
            repository.createAccount(
                name = name,
                accountType = accountType,
                initialBalanceCents = initialBalanceCents,
                iconKey = iconKey,
                colorIndex = colorIndex,
                note = note,
                includeInNetWorth = includeInNetWorth
            )
        }
    }

    fun updateAccountDetails(
        accountId: Long,
        name: String,
        accountType: AccountType,
        iconKey: String,
        colorIndex: Int,
        note: String,
        includeInNetWorth: Boolean
    ) {
        viewModelScope.launch {
            repository.updateAccountDetails(
                accountId = accountId,
                name = name,
                accountType = accountType,
                iconKey = iconKey,
                colorIndex = colorIndex,
                note = note,
                includeInNetWorth = includeInNetWorth
            )
        }
    }

    fun reorderAccounts(orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderAccounts(orderedIds)
        }
    }

    fun queryAccountTransactionCount(accountId: Long, onCount: (Int) -> Unit) {
        viewModelScope.launch {
            onCount(repository.countTransactionsForAccount(accountId))
        }
    }

    fun archiveAccount(accountId: Long) {
        viewModelScope.launch {
            repository.archiveAccount(accountId)
        }
    }

    fun deleteAccountPermanently(accountId: Long, migrateToAccountId: Long?) {
        viewModelScope.launch {
            repository.deleteAccountPermanently(accountId, migrateToAccountId)
        }
    }

    fun createCategory(
        ledgerId: Long,
        parentId: Long?,
        type: CategoryType,
        name: String,
        iconKey: String,
        colorIndex: Int,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.createCategory(ledgerId, parentId, type, name, iconKey, colorIndex)
            onCreated(id)
        }
    }

    fun updateCategoryDetails(
        categoryId: Long,
        name: String,
        iconKey: String,
        colorIndex: Int
    ) {
        viewModelScope.launch {
            repository.updateCategoryDetails(categoryId, name, iconKey, colorIndex)
        }
    }

    fun reorderCategories(ledgerId: Long, orderedIds: List<Long>) {
        viewModelScope.launch {
            repository.reorderCategories(ledgerId, orderedIds)
        }
    }

    fun archiveCategory(categoryId: Long) {
        viewModelScope.launch { repository.archiveCategory(categoryId) }
    }

    fun createTag(name: String, colorIndex: Int = 1, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createTag(name, colorIndex)
            if (id > 0L) onCreated(id)
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch { repository.deleteTag(tag) }
    }

    fun reorderTags(orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderTags(orderedIds) }
    }

    // --- V1.1: CSV 账单导出与导入 ---
    fun exportBillsToCsvUri(
        uri: Uri,
        scopeType: CsvExportScope,
        onResult: (Result<Int>) -> Unit
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val state = uiState.value
                val targetLedgerId = when (scopeType) {
                    CsvExportScope.ALL_LEDGERS -> UserPreferencesRepository.ALL_LEDGERS_ID
                    CsvExportScope.CURRENT_LEDGER -> state.selectedLedgerId
                    CsvExportScope.CURRENT_MONTH -> state.selectedLedgerId
                }
                val list = if (scopeType == CsvExportScope.CURRENT_MONTH) {
                    val (startM, endM) = DateUtils.yearMonthRangeMillis(state.currentYearMonth)
                    db.transactionDao().getTransactionsWithDetailsInPeriodSnapshot(targetLedgerId, startM, endM)
                } else {
                    db.transactionDao().getTransactionsWithDetailsForExport(targetLedgerId)
                }
                val ledgersMap = state.ledgers.associateBy { it.id }
                val app = getApplication<Application>()
                val outStream = app.contentResolver.openOutputStream(uri, "wt")
                    ?: app.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("无法打开目标文件写入流")
                CsvBillManager.exportToStream(
                    outputStream = outStream,
                    transactions = list,
                    ledgersMap = ledgersMap,
                    categoriesMap = state.allCategoriesMap
                )
            }
            onResult(res)
        }
    }

    fun importBillsFromCsvUri(
        uri: Uri,
        syncAccountBalance: Boolean,
        onResult: (Result<CsvImportSummary>) -> Unit
    ) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val inStream = app.contentResolver.openInputStream(uri)
            if (inStream == null) {
                onResult(Result.failure(Exception("无法读取所选文件")))
                return@launch
            }
            val fallbackLedgerId = uiState.value.activeWriteLedger?.id ?: 1L
            val res = CsvBillManager.importFromStream(
                inputStream = inStream,
                db = db,
                fallbackLedgerId = fallbackLedgerId,
                syncAccountBalance = syncAccountBalance
            )
            onResult(res)
        }
    }

    // --- V1.1 & V1.1.2: GitHub 最新版本检查、应用内直接下载覆盖升级与本地自动快照 ---
    fun setDailySilentUpdateCheck(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDailySilentUpdateCheck(enabled) }
    }

    fun setEnableUpdateMirrorFallback(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setEnableUpdateMirrorFallback(enabled) }
    }

    fun refreshLocalSnapshots() {
        viewModelScope.launch {
            localSnapshotsFlow.value = AutoSnapshotManager.listSnapshots(getApplication())
        }
    }

    fun createManualSnapshot(onDone: (LocalSnapshotInfo?) -> Unit = {}) {
        viewModelScope.launch {
            val info = AutoSnapshotManager.createSnapshotIfNonEmpty(getApplication(), db, "手动快照")
            localSnapshotsFlow.value = AutoSnapshotManager.listSnapshots(getApplication())
            onDone(info)
        }
    }

    fun restoreFromLocalSnapshot(
        snapshotPath: String,
        syncAccountBalance: Boolean,
        onResult: (Result<CsvImportSummary>) -> Unit
    ) {
        viewModelScope.launch {
            val fallbackLedgerId = uiState.value.activeWriteLedger?.id ?: 1L
            val res = AutoSnapshotManager.restoreSnapshot(
                snapshotPath = snapshotPath,
                db = db,
                fallbackLedgerId = fallbackLedgerId,
                syncAccountBalance = syncAccountBalance
            )
            onResult(res)
        }
    }

    fun checkGitHubUpdate(onResult: (Result<GitHubVersionInfo>) -> Unit) {
        viewModelScope.launch {
            val res = GitHubUpdateChecker.checkLatestVersion()
            res.onSuccess { info ->
                cachedUpdateInfoFlow.value = info
                prefsRepo.recordUpdateCheckResult(LocalDate.now().toEpochDay(), info.latestVersion)
            }
            onResult(res)
        }
    }

    fun startInAppApkDownload(
        info: GitHubVersionInfo,
        preferMirrorFirst: Boolean = false,
        onProgress: (ApkDownloadProgress) -> Unit,
        onReadyToInstall: (File, LocalSnapshotInfo?) -> Unit,
        onError: (String) -> Unit
    ) {
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            val app = getApplication<Application>()
            val apkUrl = info.apkDownloadUrl
            if (apkUrl.isNullOrBlank()) {
                onError("远端 Release 暂未完成 APK 附件构建（GitHub Actions 可能还在打包中），请稍等 1 分钟再试")
                return@launch
            }

            // 1. 更新前自动生成一份本地全量 CSV 快照备份（保留最近 3 份）
            val snapshot = runCatching {
                AutoSnapshotManager.createSnapshotIfNonEmpty(app, db, "升级${info.latestVersion}前")
            }.getOrNull()
            localSnapshotsFlow.value = AutoSnapshotManager.listSnapshots(app)

            // 2. 启动智能双通道下载与 APK 包完整性校验
            val res = ApkAutoUpdater.downloadAndVerifyApk(
                context = app,
                officialApkUrl = apkUrl,
                versionTag = info.latestVersion,
                enableMirrorFallback = uiState.value.prefs.enableUpdateMirrorFallback,
                preferMirrorFirst = preferMirrorFirst,
                onProgress = { progress ->
                    viewModelScope.launch { onProgress(progress) }
                }
            )

            res.onSuccess { apkFile ->
                onReadyToInstall(apkFile, snapshot)
            }.onFailure { err ->
                onError(err.message ?: "安装包下载失败")
            }
        }
    }

    fun cancelInAppApkDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
    }
}
