package com.suzhang.app.ui.theme

import androidx.compose.ui.graphics.Color

// 微信读书「简约白」核心色彩语言
val WeReadBackground = Color(0xFFF6F7F9)      // 全局微冷雾灰白底色
val WeReadCard = Color(0xFFFFFFFF)            // 纯白无边框卡片底色
val WeReadSurfaceGray = Color(0xFFEEF0F4)     // 胶囊搜索框 / 次级灰底按钮 / 标签底色
val WeReadSurfaceLight = Color(0xFFF3F4F7)    // 极轻悬停/内嵌灰块

val WeReadBlue = Color(0xFF1B88EE)            // 微信读书主品牌点缀蓝
val WeReadBlueSoft = Color(0xFFEAF4FE)        // 选中态微浅蓝底

val WeReadTextPrimary = Color(0xFF191A1C)     // 一级标题与主要金额（深炭黑）
val WeReadTextSecondary = Color(0xFF5C5E66)   // 二级正文
val WeReadTextTertiary = Color(0xFF999CA3)    // 三级说明灰 / 辅助时间戳
val WeReadDivider = Color(0xFFECEEF2)         // 0.5dp 极细分割线

// 语义辅助色（克制低饱和）
val WeReadIncomeGreen = Color(0xFF28A767)
val WeReadWarningAmber = Color(0xFFF59E0B)
val WeReadDangerRed = Color(0xFFE5484D)

// 参考图四：分类与账户图标「低饱和柔和纯色圆底」色板
val PastelBadgeColors = listOf(
    Color(0xFFFF8A75), // 0: 柔和珊瑚橙粉
    Color(0xFF4CA8F8), // 1: 清澈天蓝
    Color(0xFFF8BD49), // 2: 暖金杏黄
    Color(0xFF36C69E), // 3: 薄荷青绿
    Color(0xFF9B8AFB), // 4: 浅薰衣草紫
    Color(0xFFFF7A93), // 5: 柔和山茶粉
    Color(0xFF6F9CEB), // 6: 静谧灰雾蓝
    Color(0xFF44C7E8)  // 7: 清浅湖青
)

fun badgeColorAt(index: Int): Color {
    val safeIdx = ((index % PastelBadgeColors.size) + PastelBadgeColors.size) % PastelBadgeColors.size
    return PastelBadgeColors[safeIdx]
}
