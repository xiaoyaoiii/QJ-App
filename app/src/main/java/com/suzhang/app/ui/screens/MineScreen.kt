package com.suzhang.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.BuildConfig
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.preferences.AppFontScale
import com.suzhang.app.data.preferences.AppFontStyle
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.components.AvatarHelper
import com.suzhang.app.ui.components.LauncherEditableGrid
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.MinimalIconCatalog
import com.suzhang.app.ui.components.UserAvatarView
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.components.WeReadWhiteCard
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.PastelBadgeColors
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadDangerRed
import com.suzhang.app.ui.theme.WeReadIncomeGreen
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.util.ApkAutoUpdater
import com.suzhang.app.util.ApkDownloadProgress
import com.suzhang.app.util.CsvExportScope
import com.suzhang.app.util.CsvImportSummary
import com.suzhang.app.util.GitHubUpdateChecker
import com.suzhang.app.util.GitHubVersionInfo
import com.suzhang.app.util.LocalSnapshotInfo
import com.suzhang.app.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MineScreen(
    uiState: MainUiState,
    onSetAutoOpenQuickAdd: (Boolean) -> Unit,
    onToggleHideAmounts: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSetAvatarSpec: (String) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetHapticEnabled: (Boolean) -> Unit,
    onSetCurrencySymbol: (String) -> Unit,
    onSetBudgetAlertPercent: (Int) -> Unit,
    onSaveBudget: (Long?, Long) -> Unit,
    onPopulateDemoData: () -> Unit,
    onClearAllTransactions: () -> Unit,
    onCreateLedger: (String, LedgerTemplateType) -> Unit,
    onSelectLedger: (Long) -> Unit,
    onSetDefaultLedger: (Long) -> Unit,
    onUpdateLedger: (Long, String, String, Int) -> Unit,
    onReorderLedgers: (List<Long>) -> Unit,
    onDeleteLedger: (Long) -> Unit,
    onCreateCategory: (Long, Long?, CategoryType, String, String, Int) -> Unit,
    onUpdateCategory: (Long, String, String, Int) -> Unit,
    onReorderCategories: (Long, List<Long>) -> Unit,
    onArchiveCategory: (Long) -> Unit,
    onCreateTag: (String) -> Unit,
    onReorderTags: (List<Long>) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onExportCsv: (Uri, CsvExportScope, (Result<Int>) -> Unit) -> Unit,
    onImportCsv: (Uri, Boolean, (Result<CsvImportSummary>) -> Unit) -> Unit,
    onCheckGitHubUpdate: ((Result<GitHubVersionInfo>) -> Unit) -> Unit,
    onSetDailySilentCheck: (Boolean) -> Unit,
    onSetEnableMirrorFallback: (Boolean) -> Unit,
    onStartInAppApkDownload: (
        GitHubVersionInfo,
        Boolean,
        (ApkDownloadProgress) -> Unit,
        (File, LocalSnapshotInfo?) -> Unit,
        (String) -> Unit
    ) -> Unit,
    onCancelInAppApkDownload: () -> Unit,
    onCreateManualSnapshot: ((LocalSnapshotInfo?) -> Unit) -> Unit,
    onRestoreLocalSnapshot: (String, Boolean, (Result<CsvImportSummary>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency = LocalCurrencySymbol.current

    var showSettingsPage by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showCsvSheet by remember { mutableStateOf(false) }
    var showLedgerManagerSheet by remember { mutableStateOf(false) }
    var showCreateLedgerDialog by remember { mutableStateOf(false) }
    var showCategoryManagerSheet by remember { mutableStateOf(false) }
    var showTagManagerSheet by remember { mutableStateOf(false) }

    // CSV 导入导出状态
    var pendingExportScope by remember { mutableStateOf(CsvExportScope.ALL_LEDGERS) }
    var syncBalanceOnImport by remember { mutableStateOf(true) }
    var csvFeedbackDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    // GitHub 检查与应用内直接下载覆盖升级状态
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfoDialog by remember { mutableStateOf<GitHubVersionInfo?>(null) }
    var updateErrorDialog by remember { mutableStateOf<String?>(null) }

    var isDownloadingApk by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<ApkDownloadProgress?>(null) }
    var downloadErrorText by remember { mutableStateOf<String?>(null) }
    var pendingInstallApkFile by remember { mutableStateOf<File?>(null) }

    // 首次开启「允许安装未知应用」系统设置页返回后，自动继续拉起覆盖安装界面
    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val targetApk = pendingInstallApkFile
        if (targetApk != null && targetApk.exists() && ApkAutoUpdater.canRequestPackageInstalls(context)) {
            pendingInstallApkFile = null
            ApkAutoUpdater.launchSystemOverlayInstaller(context, targetApk).onFailure { err ->
                Toast.makeText(context, "拉起安装器失败：${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun triggerOverlayInstall(apkFile: File) {
        if (ApkAutoUpdater.canRequestPackageInstalls(context)) {
            ApkAutoUpdater.launchSystemOverlayInstaller(context, apkFile).onFailure { err ->
                Toast.makeText(context, "无法拉起系统安装界面：${err.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        } else {
            pendingInstallApkFile = apkFile
            Toast.makeText(context, "首次应用内更新请开启「允许来自此来源的应用」，开启返回后将自动继续覆盖安装", Toast.LENGTH_LONG).show()
            unknownSourcesLauncher.launch(ApkAutoUpdater.buildManageUnknownAppSourcesIntent(context))
        }
    }

    fun startDownloadFlow(info: GitHubVersionInfo, preferMirrorFirst: Boolean = false) {
        isDownloadingApk = true
        downloadErrorText = null
        downloadProgress = ApkDownloadProgress("准备本地快照备份...", 0L, -1L, 0)
        onStartInAppApkDownload(
            info,
            preferMirrorFirst,
            { prog -> downloadProgress = prog },
            { apkFile, _ ->
                isDownloadingApk = false
                updateInfoDialog = null
                downloadProgress = null
                triggerOverlayInstall(apkFile)
            },
            { errMsg ->
                isDownloadingApk = false
                downloadErrorText = errMsg
            }
        )
    }

    fun triggerVersionCheck() {
        if (isCheckingUpdate) return
        // 如果后台静默检查已经拿到新版本详情，也可立即刷新拉取最新附件链接
        isCheckingUpdate = true
        onCheckGitHubUpdate { res ->
            isCheckingUpdate = false
            res.onSuccess { info ->
                downloadErrorText = null
                updateInfoDialog = info
            }.onFailure { err ->
                updateErrorDialog = err.message ?: "无法连接到 GitHub"
            }
        }
    }

    fun openExternalBrowser(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "未找到可用浏览器：$url", Toast.LENGTH_SHORT).show()
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedSpec = withContext(Dispatchers.IO) {
                    AvatarHelper.copyAndCropGalleryAvatar(context, uri)
                }
                if (savedSpec != null) {
                    onSetAvatarSpec(savedSpec)
                    Toast.makeText(context, "头像已更新", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "读取图片失败，请重试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val createCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv(uri, pendingExportScope) { res ->
                res.onSuccess { count ->
                    csvFeedbackDialog = "CSV 账单导出成功" to "已成功导出 $count 笔账单记录（UTF-8 BOM 编码，可直接用 Excel 或 WPS 双击打开不乱码）。"
                }.onFailure { err ->
                    csvFeedbackDialog = "导出失败" to (err.message ?: "写入文件失败")
                }
            }
        }
    }

    val openCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCsv(uri, syncBalanceOnImport) { res ->
                res.onSuccess { summary ->
                    csvFeedbackDialog = "CSV 账单导入完成" to buildString {
                        appendLine("识别格式：${summary.detectedFormat}")
                        appendLine("成功导入：${summary.importedCount} 笔")
                        if (summary.skippedDuplicateCount > 0) {
                            appendLine("自动跳过重复：${summary.skippedDuplicateCount} 笔")
                        }
                        if (summary.skippedInvalidCount > 0) {
                            appendLine("跳过非收支/无效行：${summary.skippedInvalidCount} 行")
                        }
                    }.trim()
                }.onFailure { err ->
                    csvFeedbackDialog = "导入失败" to (err.message ?: "CSV 文件格式无法识别")
                }
            }
        }
    }

    if (showSettingsPage) {
        SettingsSubPage(
            uiState = uiState,
            isCheckingUpdate = isCheckingUpdate,
            onBack = { showSettingsPage = false },
            onEditProfile = { showEditProfileSheet = true },
            onOpenCsvSheet = { showCsvSheet = true },
            onCheckGitHubUpdate = { triggerVersionCheck() },
            onOpenGitHubRepo = { openExternalBrowser(GitHubUpdateChecker.REPO_WEB_URL) },
            onSetDailySilentCheck = onSetDailySilentCheck,
            onSetEnableMirrorFallback = onSetEnableMirrorFallback,
            onSetFontStyle = onSetFontStyle,
            onSetFontScale = onSetFontScale,
            onSetAutoOpenQuickAdd = onSetAutoOpenQuickAdd,
            onToggleHideAmounts = onToggleHideAmounts,
            onSetHapticEnabled = onSetHapticEnabled,
            onSetCurrencySymbol = onSetCurrencySymbol,
            onSetBudgetAlertPercent = onSetBudgetAlertPercent,
            onPopulateDemoData = {
                onPopulateDemoData()
                Toast.makeText(context, "已生成本月示例账单与预算", Toast.LENGTH_SHORT).show()
            },
            onClearAllTransactions = {
                onClearAllTransactions()
                Toast.makeText(context, "已清空全部流水并将账户余额归零", Toast.LENGTH_SHORT).show()
            }
        )
    } else {
        val activeLedgerName = uiState.activeWriteLedger?.name ?: "日常账本"
        val parentCatCount = uiState.activeLedgerCategories.count { it.parentId == null }
        val subCatCount = uiState.activeLedgerCategories.count { it.parentId != null }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(WeReadBackground),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 顶部工具行：右上角双滑块设置按钮（有新版本时带克制小蓝点）
            item(key = "top_action_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSettingsPage = true }) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "设置",
                                tint = WeReadTextPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                            if (uiState.hasUpdateBadge) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .size(7.dp)
                                        .background(WeReadBlue, CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            // 2. 个人头像 + 昵称 + 星标徽章
            item(key = "profile_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showEditProfileSheet = true }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(
                        avatarSpec = uiState.prefs.avatarSpec,
                        size = 64.dp,
                        onClick = { showEditProfileSheet = true }
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = uiState.prefs.userNickname,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = WeReadTextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .border(1.dp, WeReadBlue.copy(alpha = 0.65f), CircleShape)
                                    .clip(CircleShape)
                                    .background(WeReadCard)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(WeReadBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(9.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${uiState.recordedDaysCount}天",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WeReadBlue
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.prefs.userBio.ifBlank { "累计记录 ${uiState.totalRecordsCount} 笔账单" },
                            fontSize = 12.sp,
                            color = WeReadTextTertiary,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(WeReadSurfaceGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "编辑资料",
                            tint = WeReadTextTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3. 本月预算状态快捷卡片
            item(key = "budget_banner_card") {
                val bo = uiState.budgetOverview
                WeReadWhiteCard(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp),
                    onClick = { showBudgetSheet = true }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge("invest", 2, size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "本月预算管理",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WeReadTextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        val rightDesc = if (bo.totalLimitCents > 0L) {
                            "剩余 $currency${MoneyUtils.formatCents(bo.remainingCents, uiState.hideAmounts)}"
                        } else {
                            "点击设置月预算"
                        }
                        Text(
                            text = rightDesc,
                            fontSize = 13.sp,
                            color = if (bo.totalLimitCents > 0L && bo.remainingCents < 0L) WeReadDangerRed else WeReadTextTertiary
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = WeReadTextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 4. 双列圆底图标小白卡（2x2）
            item(key = "grid_row_1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MineGridMiniCard(
                        iconKey = "book",
                        colorIndex = 1,
                        title = "多账本",
                        subtitle = "${uiState.ledgers.size} 个 · $activeLedgerName",
                        modifier = Modifier.weight(1f),
                        onClick = { showLedgerManagerSheet = true }
                    )
                    MineGridMiniCard(
                        iconKey = "dining",
                        colorIndex = 0,
                        title = "二级分类",
                        subtitle = "${parentCatCount} 大类 · ${subCatCount} 子类",
                        modifier = Modifier.weight(1f),
                        onClick = { showCategoryManagerSheet = true }
                    )
                }
            }

            item(key = "grid_row_2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MineGridMiniCard(
                        iconKey = "ticket",
                        colorIndex = 3,
                        title = "标签管理",
                        subtitle = "已创建 ${uiState.tags.size} 个标签",
                        modifier = Modifier.weight(1f),
                        onClick = { showTagManagerSheet = true }
                    )
                    MineGridMiniCard(
                        iconKey = "alipay",
                        colorIndex = 4,
                        title = "CSV 账单",
                        subtitle = "表格导出与导入",
                        modifier = Modifier.weight(1f),
                        onClick = { showCsvSheet = true }
                    )
                }
            }

            // 5. 记账数据概览双行白卡
            item(key = "milestone_stats_card") {
                WeReadWhiteCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalIconBadge("salary", 0, size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("累计记账笔数", fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text("${uiState.totalRecordsCount} 笔", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextPrimary)
                    }
                    WeReadThinDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MinimalIconBadge("flight", 5, size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("本年累计净支出", fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(
                            text = "$currency${MoneyUtils.formatCents(uiState.yearExpenseCents, uiState.hideAmounts)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WeReadTextPrimary
                        )
                    }
                }
            }

            // 6. 设置与应用内一键覆盖更新入口卡片
            item(key = "quick_tools_card") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    MineListRow(
                        iconKey = "study",
                        colorIndex = 1,
                        title = "字体外观与偏好设置",
                        trailing = uiState.prefs.fontStyle.title.substringBefore("（")
                    ) {
                        showSettingsPage = true
                    }
                    WeReadThinDivider()
                    val remoteVer = uiState.cachedUpdateInfo?.latestVersion ?: uiState.prefs.discoveredRemoteVersion
                    val updateTrailing = when {
                        isCheckingUpdate -> "检查中..."
                        uiState.hasUpdateBadge -> "发现新版 $remoteVer"
                        else -> "当前 ${BuildConfig.VERSION_NAME}"
                    }
                    MineListRow(
                        iconKey = "adjust",
                        colorIndex = 6,
                        title = "检查应用更新",
                        trailing = updateTrailing,
                        highlightTrailingBlue = uiState.hasUpdateBadge
                    ) {
                        triggerVersionCheck()
                    }
                }
            }
        }
    }

    // --- CSV 导出、导入与本地自动快照恢复抽屉 ---
    if (showCsvSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCsvSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "csv_title") {
                    Text("CSV 账单导出导入与本地快照", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                // 1. 导出区块
                item(key = "csv_export_box") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WeReadBackground)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = WeReadBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("导出账单为 CSV 表格", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "自动采用 UTF-8 BOM 编码，用电脑 Excel 或手机 WPS 双击打开中文零乱码。",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CsvExportScope.entries.forEach { sp ->
                                WeReadCapsuleChip(
                                    text = sp.title,
                                    selected = pendingExportScope == sp,
                                    onClick = { pendingExportScope = sp },
                                    backgroundColor = if (pendingExportScope == sp) WeReadBlueSoft else WeReadCard
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadBlue)
                                .clickable {
                                    val dateTag = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                    showCsvSheet = false
                                    createCsvDocumentLauncher.launch("轻记账单_$dateTag.csv")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("选择保存位置并导出 CSV", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 2. 导入区块
                item(key = "csv_import_box") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WeReadBackground)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, tint = WeReadBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("从 CSV 表格导入账单", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "兼容轻记标准 CSV、微信支付官方 CSV、支付宝官方 CSV 与自定义 Excel CSV（自动识别 UTF-8 / GBK 编码并防重）。",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("导入时同步增减账户余额", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("仅补录历史旧账且当前余额已准时可关闭", fontSize = 11.sp, color = WeReadTextTertiary)
                            }
                            Switch(
                                checked = syncBalanceOnImport,
                                onCheckedChange = { syncBalanceOnImport = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = WeReadBlue
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadBlueSoft)
                                .clickable {
                                    showCsvSheet = false
                                    openCsvDocumentLauncher.launch(arrayOf("*/*"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("选择手机中的 CSV 文件导入", color = WeReadBlue, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 3. 本地自动备份快照（更新前自动保留最近 3 份）
                item(key = "local_snapshots_box") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WeReadBackground)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = WeReadBlue, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("本地安全快照（最近 3 份）", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            WeReadCapsuleChip(
                                text = "+ 立即快照",
                                selected = false,
                                backgroundColor = WeReadCard,
                                textColor = WeReadBlue,
                                onClick = {
                                    onCreateManualSnapshot { snap ->
                                        if (snap != null) {
                                            Toast.makeText(context, "已生成本地快照备份", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "当前还没有可备份的账单记录", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                        Text(
                            text = "每次应用内点击升级前会自动在此留存一份全量账单快照，随时可一键防重恢复。",
                            fontSize = 11.sp,
                            color = WeReadTextTertiary
                        )
                        if (uiState.localSnapshots.isEmpty()) {
                            Text("暂无本地快照记录", fontSize = 12.sp, color = WeReadTextTertiary)
                        } else {
                            uiState.localSnapshots.forEach { snap ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WeReadCard)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(snap.fileName, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                        Text("${snap.createdTimeFormatted} · ${snap.sizeBytes / 1024} KB", fontSize = 10.sp, color = WeReadTextTertiary)
                                    }
                                    WeReadCapsuleChip(
                                        text = "恢复",
                                        selected = true,
                                        onClick = {
                                            showCsvSheet = false
                                            onRestoreLocalSnapshot(snap.absolutePath, false) { res ->
                                                res.onSuccess { summary ->
                                                    csvFeedbackDialog = "本地快照恢复完成" to "恢复导入 ${summary.importedCount} 笔，自动跳过已存在记录 ${summary.skippedDuplicateCount} 笔。"
                                                }.onFailure { err ->
                                                    csvFeedbackDialog = "快照恢复失败" to (err.message ?: "读取失败")
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "csv_bottom_space") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    // --- CSV 结果反馈弹窗 ---
    if (csvFeedbackDialog != null) {
        val (title, msg) = csvFeedbackDialog!!
        AlertDialog(
            onDismissRequest = { csvFeedbackDialog = null },
            containerColor = WeReadCard,
            title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text(msg, fontSize = 14.sp, color = WeReadTextSecondary) },
            confirmButton = {
                TextButton(onClick = { csvFeedbackDialog = null }) {
                    Text("好的", color = WeReadBlue)
                }
            }
        )
    }

    // --- GitHub 最新版本检查与应用内直接下载覆盖升级弹窗 ---
    if (updateInfoDialog != null) {
        val info = updateInfoDialog!!
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingApk) {
                    updateInfoDialog = null
                    downloadErrorText = null
                }
            },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (info.hasNewerVersion) "发现新版本 ${info.latestVersion}" else "当前已是最新版本 (${info.currentVersion})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "本地版本：${info.currentVersion}  ·  GitHub 最新：${info.latestVersion}",
                        fontSize = 12.sp,
                        color = WeReadBlue,
                        fontWeight = FontWeight.Medium
                    )

                    if (isDownloadingApk) {
                        val prog = downloadProgress
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WeReadBackground)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "✓ 已自动保存更新前本地账单快照",
                                fontSize = 11.sp,
                                color = WeReadIncomeGreen,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "正在下载（${prog?.channelName ?: "连接中"}）...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WeReadTextPrimary
                            )
                            if (prog != null && prog.percent in 0..100 && prog.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { prog.percent / 100f },
                                    color = WeReadBlue,
                                    trackColor = WeReadCard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(CircleShape)
                                )
                                val dlMb = String.format(Locale.US, "%.2f", prog.downloadedBytes / 1048576.0)
                                val totMb = String.format(Locale.US, "%.2f", prog.totalBytes / 1048576.0)
                                Text(
                                    text = "$dlMb MB / $totMb MB (${prog.percent}%) · 下载完成后自动弹出覆盖安装",
                                    fontSize = 11.sp,
                                    color = WeReadTextTertiary
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = WeReadBlue,
                                    trackColor = WeReadCard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = info.releaseNotes,
                            fontSize = 13.sp,
                            color = WeReadTextSecondary
                        )
                        if (downloadErrorText != null) {
                            Text(
                                text = downloadErrorText!!,
                                fontSize = 12.sp,
                                color = WeReadDangerRed
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (isDownloadingApk) {
                    TextButton(
                        onClick = {
                            onCancelInAppApkDownload()
                            isDownloadingApk = false
                            downloadProgress = null
                        }
                    ) {
                        Text("取消下载", color = WeReadDangerRed)
                    }
                } else if (info.hasNewerVersion) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (downloadErrorText != null) {
                            TextButton(
                                onClick = { startDownloadFlow(info, preferMirrorFirst = true) }
                            ) {
                                Text("用镜像加速重试", color = WeReadBlue, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(
                                onClick = { startDownloadFlow(info, preferMirrorFirst = false) }
                            ) {
                                Text("直接下载并覆盖更新", color = WeReadBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    TextButton(onClick = { updateInfoDialog = null }) {
                        Text("好的", color = WeReadBlue)
                    }
                }
            },
            dismissButton = {
                if (!isDownloadingApk) {
                    TextButton(
                        onClick = {
                            val url = if (downloadErrorText != null) {
                                info.apkDownloadUrl ?: info.htmlPageUrl
                            } else {
                                info.htmlPageUrl
                            }
                            updateInfoDialog = null
                            openExternalBrowser(url)
                        }
                    ) {
                        Text(
                            text = if (downloadErrorText != null) "改用浏览器下载" else "查看 GitHub",
                            color = WeReadTextSecondary
                        )
                    }
                }
            }
        )
    }

    if (updateErrorDialog != null) {
        val errMsg = updateErrorDialog!!
        AlertDialog(
            onDismissRequest = { updateErrorDialog = null },
            containerColor = WeReadCard,
            title = { Text("获取 GitHub 版本提示", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text(errMsg, fontSize = 13.sp, color = WeReadTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        updateErrorDialog = null
                        openExternalBrowser(GitHubUpdateChecker.RELEASES_WEB_URL)
                    }
                ) {
                    Text("打开 GitHub Releases", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { updateErrorDialog = null }) {
                    Text("关闭", color = WeReadTextSecondary)
                }
            }
        )
    }

    // --- 编辑个人资料与换头像抽屉（开启全展开 skipPartiallyExpanded + imePadding + 内部滚动，彻底解决软键盘遮挡！） ---
    if (showEditProfileSheet) {
        var nicknameInput by remember(uiState.prefs.userNickname) { mutableStateOf(uiState.prefs.userNickname) }
        var bioInput by remember(uiState.prefs.userBio) { mutableStateOf(uiState.prefs.userBio) }
        val profileSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showEditProfileSheet = false },
            sheetState = profileSheetState,
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "个人资料与头像",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    WeReadCapsuleChip(
                        text = "保存",
                        selected = true,
                        backgroundColor = WeReadBlue,
                        textColor = Color.White,
                        onClick = {
                            onUpdateProfile(nicknameInput, bioInput)
                            showEditProfileSheet = false
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(
                        avatarSpec = uiState.prefs.avatarSpec,
                        size = 64.dp,
                        selectedRing = true,
                        onClick = { galleryPicker.launch("image/*") }
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(WeReadBlueSoft)
                                .clickable { galleryPicker.launch("image/*") }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = WeReadBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("从手机相册选择照片", fontSize = 13.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                        }
                        Text("也可直接点选下方简约预设头像", fontSize = 11.sp, color = WeReadTextTertiary)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AvatarHelper.presetAvatars.indices.forEach { idx ->
                        val spec = "PRESET:$idx"
                        UserAvatarView(
                            avatarSpec = spec,
                            size = 42.dp,
                            selectedRing = uiState.prefs.avatarSpec == spec,
                            onClick = { onSetAvatarSpec(spec) }
                        )
                    }
                }

                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { nicknameInput = it },
                    label = { Text("我的昵称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bioInput,
                    onValueChange = { bioInput = it },
                    label = { Text("个性签名 / 记账寄语") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WeReadBlue)
                        .clickable {
                            onUpdateProfile(nicknameInput, bioInput)
                            showEditProfileSheet = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("保存资料", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showBudgetSheet) {
        BudgetConfigBottomSheet(
            uiState = uiState,
            onDismiss = { showBudgetSheet = false },
            onSaveBudget = onSaveBudget
        )
    }

    // --- 多账本管理抽屉（单击切换、点铅笔编辑改名、长按微晃动带 × 丝滑拖动排序与删除） ---
    if (showLedgerManagerSheet) {
        var isLedgerEditMode by remember { mutableStateOf(false) }
        var editingLedger by remember { mutableStateOf<LedgerEntity?>(null) }
        var confirmingDeleteLedger by remember { mutableStateOf<LedgerEntity?>(null) }
        val ledgerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showLedgerManagerSheet = false },
            sheetState = ledgerSheetState,
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "多账本管理",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isLedgerEditMode) "按住丝滑拖动顺序，点右上角 × 删除" else "单击切换账本，长按进入拖动排序与删除",
                            fontSize = 11.sp,
                            color = if (isLedgerEditMode) WeReadBlue else WeReadTextTertiary
                        )
                    }
                    if (isLedgerEditMode) {
                        WeReadCapsuleChip(
                            text = "完成",
                            selected = true,
                            backgroundColor = WeReadBlue,
                            textColor = Color.White,
                            onClick = { isLedgerEditMode = false }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    WeReadCapsuleChip(
                        text = "+ 新建账本",
                        selected = true,
                        onClick = { showCreateLedgerDialog = true }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    LauncherEditableGrid(
                        items = uiState.ledgers,
                        keySelector = { it.id },
                        columns = 1,
                        cellHeight = 62.dp,
                        isEditMode = isLedgerEditMode,
                        onEditModeChange = { isLedgerEditMode = it },
                        onNormalClick = { ledger ->
                            onSelectLedger(ledger.id)
                            showLedgerManagerSheet = false
                        },
                        onDeleteClick = { ledger ->
                            if (ledger.isDefault) {
                                Toast.makeText(context, "默认主账本不可删除，可先将其他账本设为主账本", Toast.LENGTH_SHORT).show()
                            } else {
                                confirmingDeleteLedger = ledger
                            }
                        },
                        onOrderCommitted = onReorderLedgers,
                        verticalGap = 8.dp,
                        cornerRadius = 14.dp
                    ) { ledger, editing, isDragging ->
                        val isCur = uiState.selectedLedgerId == ledger.id
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (isCur || isDragging) WeReadBlueSoft else WeReadBackground)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinimalIconBadge(ledger.iconKey, ledger.colorIndex, size = 36.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ledger.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ledger.isDefault) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "主账本",
                                            fontSize = 10.sp,
                                            color = WeReadBlue,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isCur) WeReadCard else WeReadBlueSoft)
                                                .padding(horizontal = 7.dp, vertical = 1.5.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (ledger.isDefault) "默认主账本 · 汇总页记账默认归入" else "自定义场景账本",
                                    fontSize = 11.sp,
                                    color = WeReadTextTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!editing) {
                                if (!ledger.isDefault) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(WeReadCard)
                                            .clickable {
                                                onSetDefaultLedger(ledger.id)
                                                Toast.makeText(context, "已将「${ledger.name}」设为默认主账本", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "设为主账本",
                                            fontSize = 11.sp,
                                            color = WeReadBlue,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                IconButton(
                                    onClick = { editingLedger = ledger },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "编辑账本", tint = WeReadTextSecondary, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        if (editingLedger != null) {
            val target = editingLedger!!
            var lName by remember(target) { mutableStateOf(target.name) }
            var lIcon by remember(target) { mutableStateOf(target.iconKey) }
            var lColor by remember(target) { mutableIntStateOf(target.colorIndex) }
            var promoteAsDefault by remember(target) { mutableStateOf(target.isDefault) }

            AlertDialog(
                onDismissRequest = { editingLedger = null },
                containerColor = WeReadCard,
                title = { Text("编辑账本", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = lName,
                            onValueChange = { lName = it },
                            label = { Text("账本名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PastelBadgeColors.indices.forEach { idx ->
                                MinimalIconBadge(
                                    iconKey = lIcon,
                                    colorIndex = idx,
                                    size = 32.dp,
                                    selected = lColor == idx,
                                    modifier = Modifier.clickable { lColor = idx }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("book", "flight", "home", "dining", "shopping", "study", "wallet", "gift").forEach { k ->
                                val item = MinimalIconCatalog.allItems.firstOrNull { it.key == k }
                                if (item != null) {
                                    WeReadCapsuleChip(
                                        text = item.label,
                                        selected = lIcon == item.key,
                                        onClick = { lIcon = item.key }
                                    )
                                }
                            }
                        }

                        if (target.isDefault) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WeReadBlueSoft)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "✓ 当前已是默认主账本（汇总页记账默认归入）",
                                    fontSize = 12.sp,
                                    color = WeReadBlue,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WeReadBackground)
                                    .clickable { promoteAsDefault = !promoteAsDefault }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("设为默认主账本", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextPrimary)
                                    Text("开启后自动成为主账本，原主账本可自由删除", fontSize = 11.sp, color = WeReadTextTertiary)
                                }
                                Switch(
                                    checked = promoteAsDefault,
                                    onCheckedChange = { promoteAsDefault = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = WeReadBlue
                                    )
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (lName.isNotBlank()) {
                                val finalName = lName.trim()
                                onUpdateLedger(target.id, finalName, lIcon, lColor)
                                if (!target.isDefault && promoteAsDefault) {
                                    onSetDefaultLedger(target.id)
                                    Toast.makeText(context, "已将「$finalName」设为默认主账本", Toast.LENGTH_SHORT).show()
                                }
                                editingLedger = null
                            }
                        }
                    ) { Text("保存", color = WeReadBlue, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { editingLedger = null }) { Text("取消", color = WeReadTextSecondary) }
                }
            )
        }

        if (confirmingDeleteLedger != null) {
            val target = confirmingDeleteLedger!!
            AlertDialog(
                onDismissRequest = { confirmingDeleteLedger = null },
                containerColor = WeReadCard,
                title = { Text("确认删除账本「${target.name}」？", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = { Text("删除该账本会一并清理该账本内的账单流水（并回滚关联资金账户余额）。此操作不可撤销。", fontSize = 13.sp, color = WeReadTextSecondary) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteLedger(target.id)
                            confirmingDeleteLedger = null
                        }
                    ) { Text("确认删除", color = WeReadDangerRed, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmingDeleteLedger = null }) { Text("取消", color = WeReadTextSecondary) }
                }
            )
        }
    }

    if (showCreateLedgerDialog) {
        CreateLedgerTemplateDialog(
            onDismiss = { showCreateLedgerDialog = false },
            onConfirm = { name, tpl ->
                onCreateLedger(name, tpl)
                showCreateLedgerDialog = false
            }
        )
    }

    // --- 一级与二级分类管理抽屉（彻底移除三道杠弹窗：单击改名/改图标，长按任意小框进入微晃动带 × 丝滑拖动排序！） ---
    if (showCategoryManagerSheet) {
        val targetLedger = uiState.activeWriteLedger
        var catType by remember { mutableStateOf(CategoryType.EXPENSE) }
        var isCategoryEditMode by remember { mutableStateOf(false) }
        var addingForParent by remember { mutableStateOf<CategoryEntity?>(null) }
        var showAddTopCat by remember { mutableStateOf(false) }
        var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
        var confirmDeletingParentCat by remember { mutableStateOf<CategoryEntity?>(null) }
        val categorySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showCategoryManagerSheet = false },
            sheetState = categorySheetState,
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "「${targetLedger?.name ?: "日常账本"}」分类管理",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isCategoryEditMode) {
                        WeReadCapsuleChip(
                            text = "完成",
                            selected = true,
                            backgroundColor = WeReadBlue,
                            textColor = Color.White,
                            onClick = { isCategoryEditMode = false }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    WeReadCapsuleChip(
                        text = "+ 新建大类",
                        selected = true,
                        onClick = { showAddTopCat = true }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeReadCapsuleChip(
                        text = "支出分类",
                        selected = catType == CategoryType.EXPENSE,
                        onClick = {
                            catType = CategoryType.EXPENSE
                            isCategoryEditMode = false
                        }
                    )
                    WeReadCapsuleChip(
                        text = "收入分类",
                        selected = catType == CategoryType.INCOME,
                        onClick = {
                            catType = CategoryType.INCOME
                            isCategoryEditMode = false
                        }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (isCategoryEditMode) "按住小框拖动，点 × 删除" else "单击编辑，长按小框拖动排序",
                        fontSize = 11.sp,
                        color = if (isCategoryEditMode) WeReadBlue else WeReadTextTertiary
                    )
                }

                val parents = uiState.activeLedgerCategories
                    .filter { it.parentId == null && it.type == catType }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. 顶部一级大类 4 列桌面式图标小框网格（单击改大类名称/图标，长按微晃动带 × 自由二维丝滑拖动大类顺序）
                    if (targetLedger != null && parents.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WeReadBackground)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("一级大类（长按图标自由拖动顺序）", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextSecondary)
                            LauncherEditableGrid(
                                items = parents,
                                keySelector = { it.id },
                                columns = 4,
                                cellHeight = 70.dp,
                                isEditMode = isCategoryEditMode,
                                onEditModeChange = { isCategoryEditMode = it },
                                onNormalClick = { p -> editingCategory = p },
                                onDeleteClick = { p -> confirmDeletingParentCat = p },
                                onOrderCommitted = { orderedParentIds ->
                                    onReorderCategories(targetLedger.id, orderedParentIds)
                                },
                                horizontalGap = 8.dp,
                                verticalGap = 8.dp,
                                cornerRadius = 12.dp
                            ) { p, _, _ ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(WeReadCard),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    MinimalIconBadge(p.iconKey, p.colorIndex, size = 34.dp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = p.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = WeReadTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // 2. 各一级大类下的二级子类 3 列小框卡片（保留 + 子类 按钮与单击改名；长按任意小框微晃动带 × 二维丝滑拖动与秒删！）
                    if (targetLedger != null) {
                        parents.forEach { p ->
                            val children = uiState.activeLedgerCategories
                                .filter { it.parentId == p.id }
                                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(WeReadBackground)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { editingCategory = p },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MinimalIconBadge(p.iconKey, p.colorIndex, size = 30.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "编辑大类",
                                            tint = WeReadTextTertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    WeReadCapsuleChip(
                                        text = "+ 子类",
                                        selected = false,
                                        onClick = { addingForParent = p },
                                        backgroundColor = WeReadCard,
                                        textColor = WeReadBlue
                                    )
                                }

                                if (children.isNotEmpty()) {
                                    LauncherEditableGrid(
                                        items = children,
                                        keySelector = { it.id },
                                        columns = 3,
                                        cellHeight = 38.dp,
                                        isEditMode = isCategoryEditMode,
                                        onEditModeChange = { isCategoryEditMode = it },
                                        onNormalClick = { sub -> editingCategory = sub },
                                        onDeleteClick = { sub ->
                                            onArchiveCategory(sub.id)
                                            Toast.makeText(context, "已删除子类「${sub.name}」", Toast.LENGTH_SHORT).show()
                                        },
                                        onOrderCommitted = { orderedSubIds ->
                                            onReorderCategories(targetLedger.id, orderedSubIds)
                                        },
                                        horizontalGap = 8.dp,
                                        verticalGap = 8.dp,
                                        cornerRadius = 10.dp
                                    ) { sub, _, isDragging ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(if (isDragging) WeReadBlueSoft else WeReadCard)
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = sub.name,
                                                fontSize = 13.sp,
                                                color = WeReadTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    Text("暂无二级子类，点击右上方「+ 子类」添加", fontSize = 12.sp, color = WeReadTextTertiary)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // 一级大类分级防误触删除二次确认框
        if (confirmDeletingParentCat != null) {
            val target = confirmDeletingParentCat!!
            AlertDialog(
                onDismissRequest = { confirmDeletingParentCat = null },
                containerColor = WeReadCard,
                title = { Text("确认删除一级分类「${target.name}」？", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = { Text("删除该大类会一并隐藏其下属的所有二级子类（已记历史账单不受影响）。", fontSize = 13.sp, color = WeReadTextSecondary) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onArchiveCategory(target.id)
                            confirmDeletingParentCat = null
                        }
                    ) { Text("确认删除", color = WeReadDangerRed, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeletingParentCat = null }) { Text("取消", color = WeReadTextSecondary) }
                }
            )
        }

        // 单击编辑一级大类或二级子类（改名 / 改图标配色）
        if (editingCategory != null) {
            val cat = editingCategory!!
            val isParent = cat.parentId == null
            var editName by remember(cat) { mutableStateOf(cat.name) }
            var editIcon by remember(cat) { mutableStateOf(cat.iconKey) }
            var editColor by remember(cat) { mutableIntStateOf(cat.colorIndex) }

            AlertDialog(
                onDismissRequest = { editingCategory = null },
                containerColor = WeReadCard,
                title = {
                    Text(
                        text = if (isParent) "编辑一级分类" else "编辑二级子类",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("分类名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isParent) {
                            Text("配色与图标", fontSize = 12.sp, color = WeReadTextSecondary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PastelBadgeColors.indices.forEach { idx ->
                                    MinimalIconBadge(
                                        iconKey = editIcon,
                                        colorIndex = idx,
                                        size = 34.dp,
                                        selected = editColor == idx,
                                        modifier = Modifier.clickable { editColor = idx }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MinimalIconCatalog.allItems.take(18).forEach { item ->
                                    WeReadCapsuleChip(
                                        text = item.label,
                                        selected = editIcon == item.key,
                                        onClick = { editIcon = item.key }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                if (isParent) {
                                    editingCategory = null
                                    confirmDeletingParentCat = cat
                                } else {
                                    onArchiveCategory(cat.id)
                                    editingCategory = null
                                }
                            }
                        ) {
                            Text("删除", color = WeReadDangerRed)
                        }
                        TextButton(
                            onClick = {
                                if (editName.isNotBlank()) {
                                    onUpdateCategory(cat.id, editName.trim(), editIcon, editColor)
                                    editingCategory = null
                                }
                            }
                        ) {
                            Text("保存", color = WeReadBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingCategory = null }) {
                        Text("取消", color = WeReadTextSecondary)
                    }
                }
            )
        }

        if (addingForParent != null && targetLedger != null) {
            val parent = addingForParent!!
            var subName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { addingForParent = null },
                containerColor = WeReadCard,
                title = { Text("在「${parent.name}」下添加子类", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                text = {
                    OutlinedTextField(
                        value = subName,
                        onValueChange = { subName = it },
                        placeholder = { Text("输入二级分类名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (subName.isNotBlank()) {
                                onCreateCategory(targetLedger.id, parent.id, parent.type, subName.trim(), parent.iconKey, parent.colorIndex)
                                addingForParent = null
                            }
                        }
                    ) { Text("添加", color = WeReadBlue) }
                },
                dismissButton = {
                    TextButton(onClick = { addingForParent = null }) { Text("取消", color = WeReadTextSecondary) }
                }
            )
        }

        if (showAddTopCat && targetLedger != null) {
            var catName by remember { mutableStateOf("") }
            var colorIdx by remember { mutableIntStateOf(0) }
            var iconKey by remember { mutableStateOf("dining") }
            AlertDialog(
                onDismissRequest = { showAddTopCat = false },
                containerColor = WeReadCard,
                title = { Text("新建一级分类", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = catName,
                            onValueChange = { catName = it },
                            placeholder = { Text("例如：宠物 / 数码") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("配色与图标", fontSize = 12.sp, color = WeReadTextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PastelBadgeColors.indices.forEach { idx ->
                                MinimalIconBadge(
                                    iconKey = iconKey,
                                    colorIndex = idx,
                                    size = 34.dp,
                                    selected = colorIdx == idx,
                                    modifier = Modifier.clickable { colorIdx = idx }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MinimalIconCatalog.allItems.take(14).forEach { item ->
                                WeReadCapsuleChip(
                                    text = item.label,
                                    selected = iconKey == item.key,
                                    onClick = { iconKey = item.key }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (catName.isNotBlank()) {
                                onCreateCategory(targetLedger.id, null, catType, catName.trim(), iconKey, colorIdx)
                                showAddTopCat = false
                            }
                        }
                    ) { Text("保存", color = WeReadBlue) }
                },
                dismissButton = {
                    TextButton(onClick = { showAddTopCat = false }) { Text("取消", color = WeReadTextSecondary) }
                }
            )
        }
    }

    // --- 标签管理抽屉（支持键盘自动顶起 imePadding + 长按小框微晃动带 × 自由拖动排序与秒删） ---
    if (showTagManagerSheet) {
        var newTag by remember { mutableStateOf("") }
        var isTagEditMode by remember { mutableStateOf(false) }
        val tagSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showTagManagerSheet = false },
            sheetState = tagSheetState,
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("标签管理", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isTagEditMode) "按住小框丝滑拖动排序，点 × 秒删" else "长按标签小框进入排序与删除编辑态",
                            fontSize = 11.sp,
                            color = if (isTagEditMode) WeReadBlue else WeReadTextTertiary
                        )
                    }
                    if (isTagEditMode) {
                        WeReadCapsuleChip(
                            text = "完成",
                            selected = true,
                            backgroundColor = WeReadBlue,
                            textColor = Color.White,
                            onClick = { isTagEditMode = false }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTag,
                        onValueChange = { newTag = it },
                        placeholder = { Text("输入新标签名称") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (newTag.isNotBlank()) {
                                onCreateTag(newTag.trim())
                                newTag = ""
                            }
                        }
                    ) { Text("添加", color = WeReadBlue, fontWeight = FontWeight.Bold) }
                }

                if (uiState.tags.isNotEmpty()) {
                    LauncherEditableGrid(
                        items = uiState.tags,
                        keySelector = { it.id },
                        columns = 3,
                        cellHeight = 38.dp,
                        isEditMode = isTagEditMode,
                        onEditModeChange = { isTagEditMode = it },
                        onNormalClick = {},
                        onDeleteClick = { tag ->
                            onDeleteTag(tag)
                        },
                        onOrderCommitted = onReorderTags,
                        horizontalGap = 8.dp,
                        verticalGap = 8.dp,
                        cornerRadius = 10.dp
                    ) { tag, _, isDragging ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (isDragging) WeReadBlueSoft else WeReadSurfaceGray)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${tag.name}",
                                fontSize = 13.sp,
                                color = WeReadTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SettingsSubPage(
    uiState: MainUiState,
    isCheckingUpdate: Boolean,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenCsvSheet: () -> Unit,
    onCheckGitHubUpdate: () -> Unit,
    onOpenGitHubRepo: () -> Unit,
    onSetDailySilentCheck: (Boolean) -> Unit,
    onSetEnableMirrorFallback: (Boolean) -> Unit,
    onSetFontStyle: (AppFontStyle) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetAutoOpenQuickAdd: (Boolean) -> Unit,
    onToggleHideAmounts: () -> Unit,
    onSetHapticEnabled: (Boolean) -> Unit,
    onSetCurrencySymbol: (String) -> Unit,
    onSetBudgetAlertPercent: (Int) -> Unit,
    onPopulateDemoData: () -> Unit,
    onClearAllTransactions: () -> Unit
) {
    var confirmClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeReadBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "返回",
                    tint = WeReadTextPrimary
                )
            }
            Text(
                text = "设置",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = WeReadTextPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 个人资料卡
            item(key = "settings_profile") {
                WeReadWhiteCard(
                    contentPadding = PaddingValues(16.dp),
                    onClick = onEditProfile
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatarView(avatarSpec = uiState.prefs.avatarSpec, size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(uiState.prefs.userNickname, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("点击更换相册头像、昵称与个性签名", fontSize = 12.sp, color = WeReadTextTertiary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = WeReadTextTertiary)
                    }
                }
            }

            // 2. CSV 表格账单导出导入与本地快照卡片
            item(key = "settings_csv") {
                WeReadWhiteCard(
                    contentPadding = PaddingValues(16.dp),
                    onClick = onOpenCsvSheet
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge("alipay", 4, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("账单导出导入与快照（CSV）", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Excel 无乱码导出、多格式防重导入及最近 3 份自动快照恢复", fontSize = 12.sp, color = WeReadTextTertiary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = WeReadTextTertiary)
                    }
                }
            }

            // 3. GitHub 应用内免浏览器直接覆盖更新卡片（V1.1.2 核心升级）
            item(key = "settings_github_update") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge("flight", 1, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("应用内覆盖更新", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                if (uiState.hasUpdateBadge) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val rVer = uiState.cachedUpdateInfo?.latestVersion ?: uiState.prefs.discoveredRemoteVersion
                                    Text(
                                        text = "有新版 $rVer",
                                        fontSize = 10.sp,
                                        color = WeReadBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(WeReadBlueSoft)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "当前版本：${BuildConfig.VERSION_NAME} · 免跳浏览器后台下载直装",
                                fontSize = 12.sp,
                                color = WeReadTextTertiary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.35f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadBlue)
                                .clickable(enabled = !isCheckingUpdate, onClick = onCheckGitHubUpdate),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在检测...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("检查并下载最新更新", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(0.85f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadSurfaceGray)
                                .clickable(onClick = onOpenGitHubRepo),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = WeReadTextSecondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("仓库主页", color = WeReadTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    WeReadThinDivider()
                    SettingsSwitchRow(
                        title = "每日静默检测新版（小蓝点提示）",
                        subtitle = "每天最多后台检测 1 次，绝不弹窗打断 3 秒记账",
                        checked = uiState.prefs.dailySilentUpdateCheck,
                        onCheckedChange = onSetDailySilentCheck
                    )
                    WeReadThinDivider()
                    SettingsSwitchRow(
                        title = "国内网络智能双通道下载加速",
                        subtitle = "GitHub 官方直连超时时自动切换公益加速通道",
                        checked = uiState.prefs.enableUpdateMirrorFallback,
                        onCheckedChange = onSetEnableMirrorFallback
                    )
                }
            }

            // 4. 字体风格与字号缩放
            item(key = "settings_font") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Text("字体与阅读外观", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = WeReadTextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))

                    AppFontStyle.entries.forEach { style ->
                        val chosen = uiState.prefs.fontStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (chosen) WeReadBlueSoft else WeReadBackground)
                                .clickable { onSetFontStyle(style) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.title,
                                    fontSize = 14.sp,
                                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (chosen) WeReadBlue else WeReadTextPrimary
                                )
                                Text(style.desc, fontSize = 11.sp, color = WeReadTextTertiary)
                            }
                            if (chosen) {
                                Text("使用中", fontSize = 12.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("全局字号大小", fontSize = 13.sp, color = WeReadTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFontScale.entries.forEach { scale ->
                            WeReadCapsuleChip(
                                text = scale.title,
                                selected = uiState.prefs.fontScale == scale,
                                onClick = { onSetFontScale(scale) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. 记账习惯与显示偏好
            item(key = "settings_behavior") {
                WeReadWhiteCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsSwitchRow(
                        title = "启动 App 自动拉起记账键盘",
                        subtitle = "打开即聚焦金额输入，最快 3 秒记完",
                        checked = uiState.autoOpenQuickAddOnLaunch,
                        onCheckedChange = onSetAutoOpenQuickAdd
                    )
                    WeReadThinDivider()
                    SettingsSwitchRow(
                        title = "键盘清脆震动反馈",
                        subtitle = "点按计算器键盘时提供轻微触感回馈",
                        checked = uiState.prefs.hapticEnabled,
                        onCheckedChange = onSetHapticEnabled
                    )
                    WeReadThinDivider()
                    SettingsSwitchRow(
                        title = "默认隐藏金额（防窥打码）",
                        subtitle = "将金额显示为 ****，可随时点小眼睛切换",
                        checked = uiState.hideAmounts,
                        onCheckedChange = { onToggleHideAmounts() }
                    )
                }
            }

            // 6. 货币符号与预算预警阈值
            item(key = "settings_currency_budget") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Text("货币符号", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    val symbols = listOf("¥" to "¥ 人民币", "$" to "$ 美元", "HK$" to "HK$ 港币", "€" to "€ 欧元", "" to "无符号")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        symbols.forEach { (sym, label) ->
                            WeReadCapsuleChip(
                                text = label,
                                selected = uiState.prefs.currencySymbol == sym,
                                onClick = { onSetCurrencySymbol(sym) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    WeReadThinDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("预算温和预警阈值", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("月度或分类支出达到该比例时切换为琥珀色提醒", fontSize = 11.sp, color = WeReadTextTertiary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(70, 80, 90).forEach { pct ->
                            WeReadCapsuleChip(
                                text = "$pct%",
                                selected = uiState.prefs.budgetAlertPercent == pct,
                                onClick = { onSetBudgetAlertPercent(pct) }
                            )
                        }
                    }
                }
            }

            // 7. 演示与清理工具
            item(key = "settings_data_tools") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Text("演示与清理工具", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadBlueSoft)
                                .clickable(onClick = onPopulateDemoData),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("生成示例账单体验图表", fontSize = 12.sp, color = WeReadBlue, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadSurfaceGray)
                                .clickable { confirmClearDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("清空流水与余额归零", fontSize = 12.sp, color = WeReadDangerRed, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "轻记 ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · 纯本地离线 Android 原生架构",
                        fontSize = 11.sp,
                        color = WeReadTextTertiary
                    )
                }
            }
        }
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            containerColor = WeReadCard,
            title = { Text("确认清空全部流水？", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("该操作会删除所有已记账单并将账户余额重置为 0（保留你的账本、分类和标签）。", fontSize = 13.sp, color = WeReadTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearDialog = false
                        onClearAllTransactions()
                    }
                ) { Text("确认清空", color = WeReadDangerRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) { Text("取消", color = WeReadTextSecondary) }
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WeReadTextPrimary)
            Text(subtitle, fontSize = 11.sp, color = WeReadTextTertiary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = WeReadBlue
            )
        )
    }
}

@Composable
private fun MineGridMiniCard(
    iconKey: String,
    colorIndex: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    WeReadWhiteCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MinimalIconBadge(iconKey = iconKey, colorIndex = colorIndex, size = 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WeReadTextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.sp, color = WeReadTextTertiary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MineListRow(
    iconKey: String,
    colorIndex: Int,
    title: String,
    trailing: String,
    highlightTrailingBlue: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MinimalIconBadge(iconKey, colorIndex, size = 32.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, fontSize = 15.sp, color = WeReadTextPrimary, modifier = Modifier.weight(1f))
        if (highlightTrailingBlue) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(WeReadBlue, CircleShape)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = trailing,
            fontSize = 12.sp,
            color = if (highlightTrailingBlue) WeReadBlue else WeReadTextTertiary,
            fontWeight = if (highlightTrailingBlue) FontWeight.SemiBold else FontWeight.Normal
        )
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = WeReadTextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}
