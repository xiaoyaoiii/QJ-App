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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.BuildConfig
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity
import com.suzhang.app.data.preferences.AppFontScale
import com.suzhang.app.data.preferences.AppFontStyle
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.components.AvatarHelper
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
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.util.CsvExportScope
import com.suzhang.app.util.CsvImportSummary
import com.suzhang.app.util.GitHubUpdateChecker
import com.suzhang.app.util.GitHubVersionInfo
import com.suzhang.app.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    onCreateCategory: (Long, Long?, CategoryType, String, String, Int) -> Unit,
    onArchiveCategory: (Long) -> Unit,
    onCreateTag: (String) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onExportCsv: (Uri, CsvExportScope, (Result<Int>) -> Unit) -> Unit,
    onImportCsv: (Uri, Boolean, (Result<CsvImportSummary>) -> Unit) -> Unit,
    onCheckGitHubUpdate: ((Result<GitHubVersionInfo>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency = LocalCurrencySymbol.current

    var showSettingsPage by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showCsvSheet by remember { mutableStateOf(false) }
    var showCreateLedgerDialog by remember { mutableStateOf(false) }
    var showCategoryManagerSheet by remember { mutableStateOf(false) }
    var showTagManagerSheet by remember { mutableStateOf(false) }

    // CSV 导入导出状态
    var pendingExportScope by remember { mutableStateOf(CsvExportScope.ALL_LEDGERS) }
    var syncBalanceOnImport by remember { mutableStateOf(true) }
    var csvFeedbackDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    // GitHub 版本更新检查状态
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateInfoDialog by remember { mutableStateOf<GitHubVersionInfo?>(null) }
    var updateErrorDialog by remember { mutableStateOf<String?>(null) }

    fun triggerVersionCheck() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        onCheckGitHubUpdate { res ->
            isCheckingUpdate = false
            res.onSuccess { info ->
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
            // 1. 顶部工具行：右上角图四同款双滑块设置按钮
            item(key = "top_action_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSettingsPage = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "设置",
                            tint = WeReadTextPrimary,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // 2. 参考图四：个人头像 + 昵称 + 蓝色星标徽章 + 右箭头编辑资料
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

            // 4. 参考图四双列圆底图标小白卡（2x2）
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
                        onClick = { showCreateLedgerDialog = true }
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

            // 6. 设置与版本更新快捷入口卡片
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
                    MineListRow(
                        iconKey = "adjust",
                        colorIndex = 6,
                        title = "检查 GitHub 最新版本",
                        trailing = if (isCheckingUpdate) "检查中..." else "当前 ${BuildConfig.VERSION_NAME}"
                    ) {
                        triggerVersionCheck()
                    }
                }
            }
        }
    }

    // --- CSV 导出与导入底部操作抽屉 ---
    if (showCsvSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCsvSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("CSV 表格账单导出与导入", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                // 1. 导出区块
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
                        text = "自动采用 UTF-8 BOM 编码，用电脑 Excel 或手机 WPS 打开中文不乱码。",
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

                // 2. 导入区块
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
                        text = "自动兼容：① 轻记导出的标准 CSV ② 微信支付官方 CSV 账单 ③ 支付宝官方 CSV 账单 ④ 自定义 Excel CSV（自动识别 UTF-8 / GBK 编码并防重复入账）。",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("导入时同步增减账户余额", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("仅补录旧账且当前余额已校准时可关闭", fontSize = 11.sp, color = WeReadTextTertiary)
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

                Spacer(modifier = Modifier.height(10.dp))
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

    // --- GitHub 最新版本检查结果弹窗 ---
    if (updateInfoDialog != null) {
        val info = updateInfoDialog!!
        AlertDialog(
            onDismissRequest = { updateInfoDialog = null },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (info.hasNewerVersion) "发现新版本 ${info.latestVersion}" else "当前已是最新版本 (${info.currentVersion})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "本地版本：${info.currentVersion}  ·  GitHub 最新：${info.latestVersion}",
                        fontSize = 12.sp,
                        color = WeReadBlue,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = info.releaseNotes,
                        fontSize = 13.sp,
                        color = WeReadTextSecondary
                    )
                }
            },
            confirmButton = {
                if (info.hasNewerVersion) {
                    TextButton(
                        onClick = {
                            val url = info.apkDownloadUrl ?: info.htmlPageUrl
                            updateInfoDialog = null
                            openExternalBrowser(url)
                        }
                    ) {
                        Text("下载最新 APK", color = WeReadBlue, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = { updateInfoDialog = null }) {
                        Text("好的", color = WeReadBlue)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val url = info.htmlPageUrl
                        updateInfoDialog = null
                        openExternalBrowser(url)
                    }
                ) {
                    Text("查看 GitHub 页面", color = WeReadTextSecondary)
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
                    Text("浏览器打开 Releases 页", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { updateErrorDialog = null }) {
                    Text("关闭", color = WeReadTextSecondary)
                }
            }
        )
    }

    // --- 编辑个人资料与换头像抽屉 ---
    if (showEditProfileSheet) {
        var nicknameInput by remember(uiState.prefs.userNickname) { mutableStateOf(uiState.prefs.userNickname) }
        var bioInput by remember(uiState.prefs.userBio) { mutableStateOf(uiState.prefs.userBio) }

        ModalBottomSheet(
            onDismissRequest = { showEditProfileSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("个人资料与头像", fontSize = 18.sp, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatarView(
                        avatarSpec = uiState.prefs.avatarSpec,
                        size = 66.dp,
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

                Spacer(modifier = Modifier.height(14.dp))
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

    if (showCreateLedgerDialog) {
        CreateLedgerTemplateDialog(
            onDismiss = { showCreateLedgerDialog = false },
            onConfirm = { name, tpl ->
                onCreateLedger(name, tpl)
                showCreateLedgerDialog = false
            }
        )
    }

    if (showCategoryManagerSheet) {
        val targetLedger = uiState.activeWriteLedger
        var catType by remember { mutableStateOf(CategoryType.EXPENSE) }
        var addingForParent by remember { mutableStateOf<CategoryEntity?>(null) }
        var showAddTopCat by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showCategoryManagerSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "「${targetLedger?.name ?: "日常账本"}」分类管理",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    WeReadCapsuleChip(
                        text = "+ 新建大类",
                        selected = true,
                        onClick = { showAddTopCat = true }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeReadCapsuleChip(
                        text = "支出分类",
                        selected = catType == CategoryType.EXPENSE,
                        onClick = { catType = CategoryType.EXPENSE }
                    )
                    WeReadCapsuleChip(
                        text = "收入分类",
                        selected = catType == CategoryType.INCOME,
                        onClick = { catType = CategoryType.INCOME }
                    )
                }

                val parents = uiState.activeLedgerCategories.filter { it.parentId == null && it.type == catType }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(parents.size) { idx ->
                        val p = parents[idx]
                        val children = uiState.activeLedgerCategories.filter { it.parentId == p.id }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WeReadBackground)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MinimalIconBadge(p.iconKey, p.colorIndex, size = 32.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                WeReadCapsuleChip(
                                    text = "+ 子类",
                                    selected = false,
                                    onClick = { addingForParent = p },
                                    backgroundColor = WeReadCard
                                )
                                IconButton(
                                    onClick = { onArchiveCategory(p.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "删除分类",
                                        tint = WeReadTextTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (children.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    children.forEach { sub ->
                                        WeReadCapsuleChip(
                                            text = "${sub.name} ×",
                                            selected = false,
                                            onClick = { onArchiveCategory(sub.id) },
                                            backgroundColor = WeReadCard
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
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

    if (showTagManagerSheet) {
        var newTag by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showTagManagerSheet = false },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("标签管理", fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
                    ) { Text("添加", color = WeReadBlue) }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.tags.forEach { tag ->
                        WeReadCapsuleChip(
                            text = "#${tag.name}  ×",
                            selected = false,
                            onClick = { onDeleteTag(tag) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

/**
 * 独立《设置》二级页面：新增「CSV 账单导出与导入」与「GitHub 最新版本检查与更新」。
 */
@Composable
private fun SettingsSubPage(
    uiState: MainUiState,
    isCheckingUpdate: Boolean,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenCsvSheet: () -> Unit,
    onCheckGitHubUpdate: () -> Unit,
    onOpenGitHubRepo: () -> Unit,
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

            // 2. CSV 表格账单导出与导入卡片（V1.1 新增）
            item(key = "settings_csv") {
                WeReadWhiteCard(
                    contentPadding = PaddingValues(16.dp),
                    onClick = onOpenCsvSheet
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge("alipay", 4, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("账单导出与导入（CSV 表格）", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("导出 Excel 无乱码表格，支持导入本应用及微信/支付宝 CSV", fontSize = 12.sp, color = WeReadTextTertiary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = WeReadTextTertiary)
                    }
                }
            }

            // 3. GitHub 最新版本检查卡片（V1.1 新增）
            item(key = "settings_github_update") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalIconBadge("flight", 1, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("版本更新（GitHub）", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "当前版本：${BuildConfig.VERSION_NAME}  ·  仓库：xiaoyaoiii/QJ-App",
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
                                .weight(1.3f)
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
                                Text("正在检查...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("获取 GitHub 最新版本", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(0.9f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WeReadSurfaceGray)
                                .clickable(onClick = onOpenGitHubRepo),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = WeReadTextSecondary, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("打开仓库", color = WeReadTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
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

            // 7. 实用测试工具与关于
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
                        text = "轻记 ${BuildConfig.VERSION_NAME} · 纯本地离线 Android 原生架构",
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
        Text(trailing, fontSize = 12.sp, color = WeReadTextTertiary)
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = WeReadTextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}
