package com.suzhang.app.ui.screens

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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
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
import com.suzhang.app.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「我的」页面（完全还原参考图四微信读书「我」页面的布局结构）：
 * - 右上角纤细双滑块「设置」按钮 -> 进入独立二级《设置》全屏页（字体切换、字号调节、按键震动、货币符号、预警线、演示数据等）
 * - 顶部左侧圆形头像（支持从手机相册选图裁剪 + 8 款极简预设头像）+ 昵称 + 蓝色星标累计天数徽章 + 右侧箭头修改个人资料
 * - 中部预算总览白卡 + 双列圆底纯白图标小白卡矩阵
 */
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
    onDeleteTag: (TagEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency = LocalCurrencySymbol.current

    var showSettingsPage by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showCreateLedgerDialog by remember { mutableStateOf(false) }
    var showCategoryManagerSheet by remember { mutableStateOf(false) }
    var showTagManagerSheet by remember { mutableStateOf(false) }
    var stageRoadmapTip by remember { mutableStateOf<String?>(null) }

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

    if (showSettingsPage) {
        SettingsSubPage(
            uiState = uiState,
            onBack = { showSettingsPage = false },
            onEditProfile = { showEditProfileSheet = true },
            onSetFontStyle = onSetFontStyle,
            onSetFontScale = onSetFontScale,
            onSetAutoOpenQuickAdd = onSetAutoOpenQuickAdd,
            onToggleHideAmounts = onToggleHideAmounts,
            onSetHapticEnabled = onSetHapticEnabled,
            onSetCurrencySymbol = onSetCurrencySymbol,
            onSetBudgetAlertPercent = onSetBudgetAlertPercent,
            onPopulateDemoData = {
                onPopulateDemoData()
                Toast.makeText(context, "已生成本月示例账单与预算，可前往统计页体验图表与日历", Toast.LENGTH_SHORT).show()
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
                            // 图四同款蓝色描边星标胶囊徽章（如 [★ 12天]）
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

            // 3. 参考图四首张横条白卡：本月预算状态快捷卡片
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
                        iconKey = "study",
                        colorIndex = 4,
                        title = "字体与外观",
                        subtitle = uiState.prefs.fontStyle.title.substringBefore("（"),
                        modifier = Modifier.weight(1f),
                        onClick = { showSettingsPage = true }
                    )
                }
            }

            // 5. 记账数据概览双行白卡（参考图四「读书排行榜 / 阅读时长」卡片）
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

            // 6. 阶段 3 预告与设置入口卡片
            item(key = "stage3_preview_card") {
                WeReadWhiteCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
                    MineListRow(
                        iconKey = "alipay",
                        colorIndex = 1,
                        title = "微信 / 支付宝账单导入",
                        trailing = "阶段 3"
                    ) {
                        stageRoadmapTip = "微信与支付宝官方 CSV/XLSX 账单自动归类导入、周期自动记账、照片小票附件与本地 ZIP 备份恢复将在下一阶段（阶段 3）交付。"
                    }
                    WeReadThinDivider()
                    MineListRow(
                        iconKey = "adjust",
                        colorIndex = 6,
                        title = "更多偏好设置",
                        trailing = "字体 · 震动 · 货币"
                    ) {
                        showSettingsPage = true
                    }
                }
            }
        }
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

    if (stageRoadmapTip != null) {
        AlertDialog(
            onDismissRequest = { stageRoadmapTip = null },
            containerColor = WeReadCard,
            title = { Text("功能路线说明", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text(stageRoadmapTip!!, fontSize = 14.sp, color = WeReadTextSecondary) },
            confirmButton = {
                TextButton(onClick = { stageRoadmapTip = null }) {
                    Text("知道了", color = WeReadBlue)
                }
            }
        )
    }
}

/**
 * 独立《设置》二级页面：包含字体风格切换、字号大小调节、个人资料入口、记账体验开关、货币符号、预算预警阈值与示例数据管理。
 */
@Composable
private fun SettingsSubPage(
    uiState: MainUiState,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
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
        // 顶栏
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
            // 1. 个人资料快捷卡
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

            // 2. 字体风格与字号缩放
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

            // 3. 记账习惯与显示偏好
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

            // 4. 货币符号与预算预警阈值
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

            // 5. 实用测试工具与关于
            item(key = "settings_data_tools") {
                WeReadWhiteCard(contentPadding = PaddingValues(16.dp)) {
                    Text("数据快捷工具", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                        text = "轻记 V1 · 纯本地离线 Android 原生架构",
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
