package com.suzhang.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.InsertChartOutlined
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.TransactionWithDetails
import com.suzhang.app.ui.MainViewModel
import com.suzhang.app.ui.components.QuickRecordSheet
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.screens.AssetsScreen
import com.suzhang.app.ui.screens.LedgerFeedScreen
import com.suzhang.app.ui.screens.MineScreen
import com.suzhang.app.ui.screens.StatsScreen
import com.suzhang.app.ui.theme.SuZhangTheme
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadTextTertiary
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_QUICK_ADD = "com.suzhang.app.ACTION_QUICK_ADD"
    }

    private val viewModel: MainViewModel by viewModels()
    private var shortcutQuickAddPending = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.action == ACTION_QUICK_ADD) {
            shortcutQuickAddPending.value = true
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SuZhangTheme(
                fontStyle = uiState.prefs.fontStyle,
                fontScale = uiState.prefs.fontScale,
                currencySymbol = uiState.prefs.currencySymbol,
                hapticEnabled = uiState.prefs.hapticEnabled
            ) {
                var currentTab by rememberSaveable { mutableIntStateOf(0) }
                var showQuickRecordSheet by rememberSaveable { mutableStateOf(false) }
                var autoLaunchEvaluated by rememberSaveable { mutableStateOf(false) }

                var editingTransaction by remember { mutableStateOf<TransactionWithDetails?>(null) }
                var presetRepayAccount by remember { mutableStateOf<AccountEntity?>(null) }
                var presetCalendarDate by remember { mutableStateOf<LocalDate?>(null) }

                LaunchedEffect(uiState.isReady, shortcutQuickAddPending.value) {
                    if (!uiState.isReady) return@LaunchedEffect
                    if (shortcutQuickAddPending.value) {
                        shortcutQuickAddPending.value = false
                        editingTransaction = null
                        presetRepayAccount = null
                        presetCalendarDate = null
                        showQuickRecordSheet = true
                        autoLaunchEvaluated = true
                    } else if (!autoLaunchEvaluated) {
                        autoLaunchEvaluated = true
                        if (uiState.autoOpenQuickAddOnLaunch) {
                            showQuickRecordSheet = true
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(WeReadBackground),
                    containerColor = WeReadBackground,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                editingTransaction = null
                                presetRepayAccount = null
                                presetCalendarDate = null
                                showQuickRecordSheet = true
                            },
                            shape = CircleShape,
                            containerColor = WeReadBlue,
                            contentColor = Color.White,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 3.dp,
                                pressedElevation = 6.dp
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "记一笔",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    bottomBar = {
                        WeReadBottomBar(
                            currentTab = currentTab,
                            hasMineBadge = uiState.hasUpdateBadge,
                            onSelectTab = { currentTab = it }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        when (currentTab) {
                            0 -> LedgerFeedScreen(
                                uiState = uiState,
                                onSelectLedger = viewModel::selectLedger,
                                onCreateLedger = { name, tpl -> viewModel.createLedger(name, tpl) },
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onUpdateFilterSpec = viewModel::updateFilterSpec,
                                onResetFilters = viewModel::resetFilters,
                                onSaveBudget = viewModel::saveBudget,
                                onToggleHideAmounts = viewModel::toggleHideAmounts,
                                onOpenQuickAdd = {
                                    editingTransaction = null
                                    presetRepayAccount = null
                                    presetCalendarDate = null
                                    showQuickRecordSheet = true
                                },
                                onEditTransaction = { txDetail ->
                                    editingTransaction = txDetail
                                    presetRepayAccount = null
                                    presetCalendarDate = null
                                    showQuickRecordSheet = true
                                },
                                onDeleteTransaction = { txId -> viewModel.deleteTransaction(txId) },
                                onRecordRefund = { orig, refundCents, accId, note ->
                                    viewModel.recordRefund(orig, refundCents, accId, note)
                                }
                            )

                            1 -> StatsScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onQuickAddForDate = { targetDate ->
                                    editingTransaction = null
                                    presetRepayAccount = null
                                    presetCalendarDate = targetDate
                                    showQuickRecordSheet = true
                                },
                                onEditTransaction = { txDetail ->
                                    editingTransaction = txDetail
                                    presetRepayAccount = null
                                    presetCalendarDate = null
                                    showQuickRecordSheet = true
                                }
                            )

                            2 -> AssetsScreen(
                                uiState = uiState,
                                onToggleHideAmounts = viewModel::toggleHideAmounts,
                                onCalibrateAccount = { accId, realCents ->
                                    viewModel.calibrateAccountBalance(accId, realCents)
                                },
                                onRepayCreditAccount = { creditAcc ->
                                    editingTransaction = null
                                    presetRepayAccount = creditAcc
                                    presetCalendarDate = null
                                    showQuickRecordSheet = true
                                },
                                onCreateAccount = { name, type, initCents, iconKey, colorIdx ->
                                    viewModel.createAccount(name, type, initCents, iconKey, colorIdx)
                                }
                            )

                            3 -> MineScreen(
                                uiState = uiState,
                                onSetAutoOpenQuickAdd = viewModel::setAutoOpenQuickAdd,
                                onToggleHideAmounts = viewModel::toggleHideAmounts,
                                onUpdateProfile = viewModel::updateUserProfile,
                                onSetAvatarSpec = viewModel::setAvatarSpec,
                                onSetFontStyle = viewModel::setFontStyle,
                                onSetFontScale = viewModel::setFontScale,
                                onSetHapticEnabled = viewModel::setHapticEnabled,
                                onSetCurrencySymbol = viewModel::setCurrencySymbol,
                                onSetBudgetAlertPercent = viewModel::setBudgetAlertPercent,
                                onSaveBudget = viewModel::saveBudget,
                                onPopulateDemoData = { viewModel.populateDemoSampleData() },
                                onClearAllTransactions = { viewModel.clearAllTransactionsAndResetBalances() },
                                onCreateLedger = { name, tpl -> viewModel.createLedger(name, tpl) },
                                onSelectLedger = viewModel::selectLedger,
                                onCreateCategory = { ledgerId, parentId, type, name, iconKey, colorIdx ->
                                    viewModel.createCategory(ledgerId, parentId, type, name, iconKey, colorIdx)
                                },
                                onArchiveCategory = viewModel::archiveCategory,
                                onCreateTag = { name -> viewModel.createTag(name) },
                                onDeleteTag = viewModel::deleteTag,
                                onExportCsv = viewModel::exportBillsToCsvUri,
                                onImportCsv = viewModel::importBillsFromCsvUri,
                                onCheckGitHubUpdate = viewModel::checkGitHubUpdate,
                                onSetDailySilentCheck = viewModel::setDailySilentUpdateCheck,
                                onSetEnableMirrorFallback = viewModel::setEnableUpdateMirrorFallback,
                                onStartInAppApkDownload = viewModel::startInAppApkDownload,
                                onCancelInAppApkDownload = viewModel::cancelInAppApkDownload,
                                onCreateManualSnapshot = viewModel::createManualSnapshot,
                                onRestoreLocalSnapshot = viewModel::restoreFromLocalSnapshot
                            )
                        }
                    }
                }

                if (showQuickRecordSheet) {
                    QuickRecordSheet(
                        uiState = uiState,
                        editingTransaction = editingTransaction,
                        presetTransferTargetAccount = presetRepayAccount,
                        presetInitialDate = presetCalendarDate,
                        onDismiss = {
                            showQuickRecordSheet = false
                            editingTransaction = null
                            presetRepayAccount = null
                            presetCalendarDate = null
                        },
                        onSaveDraft = { draft, keepOpenForAnother ->
                            viewModel.saveTransaction(draft) {
                                if (!keepOpenForAnother) {
                                    showQuickRecordSheet = false
                                    editingTransaction = null
                                    presetRepayAccount = null
                                    presetCalendarDate = null
                                }
                            }
                        },
                        onQuickCreateSubCategory = { parentId, type, name, iconKey, colorIdx, onCreated ->
                            val ledgerId = uiState.activeWriteLedger?.id ?: 1L
                            viewModel.createCategory(ledgerId, parentId, type, name, iconKey, colorIdx, onCreated)
                        },
                        onQuickCreateTag = { name, onCreated ->
                            viewModel.createTag(name, onCreated = onCreated)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_QUICK_ADD) {
            shortcutQuickAddPending.value = true
        }
    }
}

private data class BottomNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun WeReadBottomBar(
    currentTab: Int,
    hasMineBadge: Boolean = false,
    onSelectTab: (Int) -> Unit
) {
    val navItems = remember {
        listOf(
            BottomNavItem("明细", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            BottomNavItem("统计", Icons.Filled.InsertChart, Icons.Outlined.InsertChartOutlined),
            BottomNavItem("资产", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            BottomNavItem("我的", Icons.Filled.Person, Icons.Outlined.PersonOutline)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(WeReadCard)
            .navigationBarsPadding()
    ) {
        WeReadThinDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEachIndexed { index, item ->
                val selected = currentTab == index
                val interactionSource = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(index) }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (selected) WeReadBlue else Color(0xFF686B73),
                            modifier = Modifier.size(23.dp)
                        )
                        if (index == 3 && hasMineBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-1).dp)
                                    .size(8.dp)
                                    .border(1.2.dp, WeReadCard, CircleShape)
                                    .background(WeReadBlue, CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) WeReadBlue else WeReadTextTertiary
                    )
                }
            }
        }
    }
}
