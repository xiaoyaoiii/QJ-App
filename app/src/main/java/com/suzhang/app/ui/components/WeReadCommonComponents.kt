package com.suzhang.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.WeReadBlueSoft
import com.suzhang.app.ui.theme.WeReadCard
import com.suzhang.app.ui.theme.WeReadDivider
import com.suzhang.app.ui.theme.WeReadSurfaceGray
import com.suzhang.app.ui.theme.WeReadTextPrimary
import com.suzhang.app.ui.theme.WeReadTextSecondary
import com.suzhang.app.ui.theme.WeReadTextTertiary

/**
 * 微信读书风格纯白无边框圆角卡片（零重阴影、纯粹靠雾灰底色 #F6F7F9 衬托层次）。
 */
@Composable
fun WeReadWhiteCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(cornerRadius),
        color = WeReadCard,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * 对齐参考图 1/2/3 的胶囊形冷灰搜索框（#EEF0F4 底色 + 右侧可选细竖线分区按钮）。
 */
@Composable
fun WeReadSearchCapsule(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "搜索分类、备注、账户或 #标签",
    trailingActionText: String? = null,
    onTrailingActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .background(WeReadSurfaceGray)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "搜索",
            tint = WeReadTextTertiary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = WeReadTextTertiary,
                    fontSize = 14.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = WeReadTextPrimary,
                    fontSize = 14.sp
                ),
                cursorBrush = SolidColor(WeReadBlue),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "清除",
                    tint = WeReadTextTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (trailingActionText != null && onTrailingActionClick != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(Color(0xFFD5D8DF))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = trailingActionText,
                color = WeReadTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onTrailingActionClick)
            )
        }
    }
}

/**
 * 柔和胶囊小按钮/标签（参考图 1 顶部“学生权益 >”“分类 >”“榜单 >”胶囊风格）。
 */
@Composable
fun WeReadCapsuleChip(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = if (selected) WeReadBlueSoft else WeReadSurfaceGray,
    textColor: Color = if (selected) WeReadBlue else WeReadTextSecondary
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun WeReadThinDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = WeReadDivider
    )
}
