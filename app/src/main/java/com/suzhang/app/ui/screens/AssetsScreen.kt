package com.suzhang.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.ui.MainUiState
import com.suzhang.app.ui.components.MinimalIconBadge
import com.suzhang.app.ui.components.MinimalIconCatalog
import com.suzhang.app.ui.components.WeReadCapsuleChip
import com.suzhang.app.ui.components.WeReadThinDivider
import com.suzhang.app.ui.components.WeReadWhiteCard
import com.suzhang.app.ui.theme.LocalCurrencySymbol
import com.suzhang.app.ui.theme.PastelBadgeColors
import com.suzhang.app.ui.theme.TabularNumberStyles
import com.suzhang.app.ui.theme.WeReadBackground
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadDangerRed
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary
import com.suzhang.app.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsScreen(
    uiState: MainUiState,
    onToggleHideAmounts: () -> Unit,
    onCalibrateAccount: (Long, Long) -> Unit,
    onRepayCreditAccount: (AccountEntity) -> Unit,
    onCreateAccount: (String, AccountType, Long, String, Int) -> Unit
) {
    val currency = LocalCurrencySymbol.current
    var activeAccountSheet by remember { mutableStateOf<AccountEntity?>(null) }
    var calibratingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WeReadBackground)
    ) {
        // 顶部简洁大标题栏（参考图 2“书架   +导入”）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "资产",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = WeReadTextPrimary,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(WeReadSurfaceGray)
                    .clickable { showCreateAccountDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "添加账户",
                    tint = WeReadTextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("添加账户", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 净资产纯白总览大卡 + 小眼睛
            item(key = "net_worth_hero") {
                WeReadWhiteCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (currency.isNotEmpty()) "净资产（$currency）" else "净资产",
                            fontSize = 13.sp,
                            color = WeReadTextTertiary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onToggleHideAmounts,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "显隐金额",
                                tint = WeReadTextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = MoneyUtils.formatCents(uiState.netWorthCents, uiState.hideAmounts),
                        style = TabularNumberStyles.HeroAmount,
                        color = WeReadTextPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    WeReadThinDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("总资产", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyUtils.formatCents(uiState.totalAssetsCents, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = WeReadTextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("信用待还", fontSize = 12.sp, color = WeReadTextTertiary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = MoneyUtils.formatCents(uiState.totalDebtCents, uiState.hideAmounts),
                                style = TabularNumberStyles.ListAmount,
                                color = if (uiState.totalDebtCents > 0L) WeReadDangerRed else WeReadTextPrimary
                            )
                        }
                    }
                }
            }

            // 2. 普通资金账户分组卡片
            item(key = "debit_group") {
                AccountSectionCard(
                    title = "资金账户",
                    subtitle = "点击任意账户可一键「余额校准」平账，差额不污染月报",
                    accounts = uiState.debitAccounts,
                    hideAmounts = uiState.hideAmounts,
                    isCreditGroup = false,
                    onAccountClick = { activeAccountSheet = it }
                )
            }

            // 3. 信用账户分组卡片
            item(key = "credit_group") {
                AccountSectionCard(
                    title = "信用账户",
                    subtitle = "展示当前待还欠款，点击可一键发起转账还款或校准待还额",
                    accounts = uiState.creditAccounts,
                    hideAmounts = uiState.hideAmounts,
                    isCreditGroup = true,
                    onAccountClick = { activeAccountSheet = it }
                )
            }
        }
    }

    // --- 账户操作底部抽屉（一键无污染余额校准 + 信用还款） ---
    if (activeAccountSheet != null) {
        val acc = activeAccountSheet!!
        ModalBottomSheet(
            onDismissRequest = { activeAccountSheet = null },
            containerColor = WeReadCard,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.name, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (acc.accountType == AccountType.CREDIT) "信用账户（待还欠款）" else "普通资金账户",
                            fontSize = 12.sp,
                            color = WeReadTextTertiary
                        )
                    }
                    Text(
                        text = "$currency${MoneyUtils.formatCents(acc.balanceCents, uiState.hideAmounts)}",
                        style = TabularNumberStyles.CardAmount,
                        color = if (acc.accountType == AccountType.CREDIT && acc.balanceCents > 0L) WeReadDangerRed else WeReadTextPrimary
                    )
                }

                WeReadThinDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WeReadSurfaceGray)
                            .clickable {
                                val target = acc
                                activeAccountSheet = null
                                calibratingAccount = target
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (acc.accountType == AccountType.CREDIT) "校准待还金额" else "一键余额校准",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WeReadTextPrimary
                        )
                    }

                    if (acc.accountType == AccountType.CREDIT) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WeReadBlue)
                                .clickable {
                                    val target = acc
                                    activeAccountSheet = null
                                    onRepayCreditAccount(target)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "去还款（转账）",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // --- 一键无污染余额校准弹窗 ---
    if (calibratingAccount != null) {
        val acc = calibratingAccount!!
        var realInput by remember(acc) {
            mutableStateOf(MoneyUtils.formatCents(acc.balanceCents, withGrouping = false).removeSuffix(".00"))
        }
        AlertDialog(
            onDismissRequest = { calibratingAccount = null },
            containerColor = WeReadCard,
            title = {
                Text(
                    text = if (acc.accountType == AccountType.CREDIT) "校准「${acc.name}」当前待还" else "校准「${acc.name}」当前余额",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "直接输入你手机银行/钱包里的真实数字即可。系统会自动生成一条平账记录对齐差额，且绝不计入本月消费与收入统计。",
                        fontSize = 12.sp,
                        color = WeReadTextTertiary
                    )
                    OutlinedTextField(
                        value = realInput,
                        onValueChange = { realInput = it },
                        label = {
                            Text(if (acc.accountType == AccountType.CREDIT) "真实待还金额（元）" else "真实可用余额（元）")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cents = MoneyUtils.evaluateExpressionToCents(realInput, allowZero = true)
                        if (cents != null) {
                            onCalibrateAccount(acc.id, cents)
                            calibratingAccount = null
                        }
                    }
                ) {
                    Text("确认校准", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { calibratingAccount = null }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }

    // --- 新建账户弹窗 ---
    if (showCreateAccountDialog) {
        var name by remember { mutableStateOf("") }
        var accType by remember { mutableStateOf(AccountType.DEBIT) }
        var initBalanceStr by remember { mutableStateOf("0") }
        var colorIdx by remember { mutableIntStateOf(1) }
        var iconKey by remember { mutableStateOf("bank") }

        AlertDialog(
            onDismissRequest = { showCreateAccountDialog = false },
            containerColor = WeReadCard,
            title = { Text("添加资金账户", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeReadCapsuleChip(
                            text = "普通账户（储蓄/钱包）",
                            selected = accType == AccountType.DEBIT,
                            onClick = {
                                accType = AccountType.DEBIT
                                iconKey = "bank"
                            }
                        )
                        WeReadCapsuleChip(
                            text = "信用账户（待还）",
                            selected = accType == AccountType.CREDIT,
                            onClick = {
                                accType = AccountType.CREDIT
                                iconKey = "card"
                            }
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("例如：招商银行卡 / 京东白条") },
                        label = { Text("账户名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = initBalanceStr,
                        onValueChange = { initBalanceStr = it },
                        label = {
                            Text(if (accType == AccountType.CREDIT) "初始待还欠款（元）" else "初始可用余额（元）")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("图标配色", fontSize = 12.sp, color = WeReadTextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = name.trim()
                        val cents = MoneyUtils.evaluateExpressionToCents(initBalanceStr, allowZero = true) ?: 0L
                        if (trimmed.isNotEmpty()) {
                            onCreateAccount(trimmed, accType, cents, iconKey, colorIdx)
                            showCreateAccountDialog = false
                        }
                    }
                ) {
                    Text("保存", color = WeReadBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateAccountDialog = false }) {
                    Text("取消", color = WeReadTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccountSectionCard(
    title: String,
    subtitle: String,
    accounts: List<AccountEntity>,
    hideAmounts: Boolean,
    isCreditGroup: Boolean,
    onAccountClick: (AccountEntity) -> Unit
) {
    WeReadWhiteCard(contentPadding = PaddingValues(vertical = 14.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = WeReadTextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = WeReadTextTertiary)
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (accounts.isEmpty()) {
            Text(
                text = "暂无账户，点击右上角添加",
                fontSize = 13.sp,
                color = WeReadTextTertiary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            accounts.forEachIndexed { index, acc ->
                if (index > 0) {
                    WeReadThinDivider(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAccountClick(acc) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MinimalIconBadge(acc.iconKey, acc.colorIndex, size = 38.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = WeReadTextPrimary)
                        Text(
                            text = if (isCreditGroup) "当前待还" else "可用余额",
                            fontSize = 11.sp,
                            color = WeReadTextTertiary
                        )
                    }
                    Text(
                        text = MoneyUtils.formatCents(acc.balanceCents, hideAmounts),
                        style = TabularNumberStyles.ListAmount,
                        color = if (isCreditGroup && acc.balanceCents > 0L) WeReadDangerRed else WeReadTextPrimary
                    )
                }
            }
        }
    }
}
