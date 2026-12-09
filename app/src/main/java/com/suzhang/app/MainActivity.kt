package com.suzhang.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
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
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import kotlinx.coroutines.delay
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
            val context = LocalContext.current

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

                // 4 秒删除撤销轻提示条状态
                var undoBannerToken by remember { mutableIntStateOf(0) }
                var showUndoBanner by remember { mutableStateOf(false) }

                LaunchedEffect(undoBannerToken) {
                    if (undoBannerToken > 0) {
                        showUndoBanner = true
                        delay(4500L)
                        showUndoBanner = false
                    }
                }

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
                                onSetDefaultLedger = { id ->
                                    viewModel.setDefaultLedger(id) { ok ->
                                        if (ok) {
                                            Toast.makeText(context, "已切换为默认主账本", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onCreateLedger = { name, tpl -> viewModel.createLedger(name, tpl) },
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSelectYearMonth = viewModel::setYearMonth,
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
                                onDuplicateTransaction = { orig ->
                                    viewModel.duplicateTransactionAsToday(orig) {
                                        Toast.makeText(context, "已按当前时间复制记入一笔", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onDeleteTransaction = { txId ->
                                    viewModel.deleteTransactionWithUndo(txId) { deleted ->
                                        if (deleted) {
                                            undoBannerToken += 1
                                        }
                                    }
                                },
                                onRecordRefund = { orig, refundCents, accId, note ->
                                    viewModel.recordRefund(orig, refundCents, accId, note)
                                }
                            )

                            1 -> StatsScreen(
                                uiState = uiState,
                                onPreviousMonth = viewModel::previousMonth,
                                onNextMonth = viewModel::nextMonth,
                                onSelectYearMonth = viewModel::setYearMonth,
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
                                observeAccountTransactions = viewModel::observeAccountTransactions,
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
                                onCreateAccount = { name, type, initCents, iconKey, colorIdx, note, inNet ->
                                    viewModel.createAccount(name, type, initCents, iconKey, colorIdx, note, inNet)
                                },
                                onUpdateAccount = { id, name, type, iconKey, colorIdx, note, inNet ->
                                    viewModel.updateAccountDetails(id, name, type, iconKey, colorIdx, note, inNet)
                                },
                                onReorderAccounts = viewModel::reorderAccounts,
                                onQueryAccountTxCount = viewModel::queryAccountTransactionCount,
                                onArchiveAccount = viewModel::archiveAccount,
                                onDeleteAccountPermanently = viewModel::deleteAccountPermanently,
                                onEditTransaction = { txDetail ->
                                    editingTransaction = txDetail
                                    presetRepayAccount = null
                                    presetCalendarDate = null
                                    showQuickRecordSheet = true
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
                                onSetDefaultLedger = { id -> viewModel.setDefaultLedger(id) },
                                onUpdateLedger = viewModel::updateLedgerDetails,
                                onReorderLedgers = viewModel::reorderLedgers,
                                onDeleteLedger = { id ->
                                    viewModel.deleteCustomLedger(id) { ok ->
                                        val msg = if (ok) "账本已删除" else "默认主账本不可删除"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCreateCategory = { ledgerId, parentId, type, name, iconKey, colorIdx ->
                                    viewModel.createCategory(ledgerId, parentId, type, name, iconKey, colorIdx)
                                },
                                onUpdateCategory = viewModel::updateCategoryDetails,
                                onReorderCategories = viewModel::reorderCategories,
                                onArchiveCategory = viewModel::archiveCategory,
                                onCreateTag = { name -> viewModel.createTag(name) },
                                onReorderTags = viewModel::reorderTags,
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

                        // 底部 4 秒温和撤销提示胶囊（手滑误删一键无损恢复）
                        AnimatedVisibility(
                            visible = showUndoBanner,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 16.dp, end = 88.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WeReadTextPrimary,
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "已删除 1 笔账单",
                                        color = Color.White,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = "撤销",
                                        color = Color(0xFF66B5FF),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            showUndoBanner = false
                                            viewModel.undoLastDelete {
                                                Toast.makeText(context, "账单已恢复", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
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
                        },
                        onReorderCategories = viewModel::reorderCategories,
                        onArchiveCategory = viewModel::archiveCategory,
                        onLoadNoteSuggestions = viewModel::loadHistoricalNoteSuggestions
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
