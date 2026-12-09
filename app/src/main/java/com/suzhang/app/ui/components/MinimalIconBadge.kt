package com.suzhang.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsTransit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.badgeColorAt

data class IconCatalogItem(
    val key: String,
    val label: String,
    val vector: ImageVector
)

object MinimalIconCatalog {
    val allItems = listOf(
        IconCatalogItem("dining", "餐饮", Icons.Rounded.Restaurant),
        IconCatalogItem("transit", "交通", Icons.Rounded.DirectionsTransit),
        IconCatalogItem("shopping", "购物", Icons.Rounded.LocalMall),
        IconCatalogItem("home", "居住", Icons.Rounded.Home),
        IconCatalogItem("entertainment", "娱乐", Icons.Rounded.SportsEsports),
        IconCatalogItem("medical", "医疗", Icons.Rounded.LocalHospital),
        IconCatalogItem("study", "学习", Icons.Rounded.AutoStories),
        IconCatalogItem("gift", "人情", Icons.Rounded.CardGiftcard),
        IconCatalogItem("salary", "薪资", Icons.Rounded.Payments),
        IconCatalogItem("invest", "理财", Icons.Rounded.TrendingUp),
        IconCatalogItem("income_other", "入账", Icons.Rounded.Savings),
        IconCatalogItem("flight", "机酒出行", Icons.Rounded.Flight),
        IconCatalogItem("hotel", "酒店", Icons.Rounded.Hotel),
        IconCatalogItem("ticket", "门票", Icons.Rounded.ConfirmationNumber),
        IconCatalogItem("build", "施工", Icons.Rounded.Build),
        IconCatalogItem("sofa", "软装", Icons.Rounded.Weekend),
        IconCatalogItem("appliance", "家电", Icons.Rounded.Kitchen),
        IconCatalogItem("wechat", "微信", Icons.Rounded.ChatBubble),
        IconCatalogItem("alipay", "支付宝", Icons.Rounded.QrCode2),
        IconCatalogItem("bank", "银行卡", Icons.Rounded.AccountBalance),
        IconCatalogItem("cash", "现金", Icons.Rounded.MonetizationOn),
        IconCatalogItem("credit", "花呗/白条", Icons.Rounded.CreditCard),
        IconCatalogItem("card", "信用卡", Icons.Rounded.CreditCard),
        IconCatalogItem("book", "账本", Icons.Rounded.MenuBook),
        IconCatalogItem("wallet", "钱包", Icons.Rounded.AccountBalanceWallet),
        IconCatalogItem("transfer", "转账", Icons.Rounded.SwapHoriz),
        IconCatalogItem("refund", "退款", Icons.Rounded.Replay),
        IconCatalogItem("adjust", "校准", Icons.Rounded.Tune)
    )

    private val iconMap = allItems.associateBy { it.key }

    fun resolve(key: String?): ImageVector {
        return iconMap[key]?.vector ?: Icons.Rounded.AccountBalanceWallet
    }
}

/**
 * 参考图四规范：低饱和柔和纯色圆底 + 纯白极简中心图形，不带任何冗余渐变与拟物光影。
 */
@Composable
fun MinimalIconBadge(
    iconKey: String?,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    selected: Boolean = false,
    overrideBackground: Color? = null
) {
    val bgColor = overrideBackground ?: badgeColorAt(colorIndex)
    val ringModifier = if (selected) {
        Modifier
            .border(width = 2.dp, color = WeReadBlue, shape = CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(ringModifier)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = MinimalIconCatalog.resolve(iconKey),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
