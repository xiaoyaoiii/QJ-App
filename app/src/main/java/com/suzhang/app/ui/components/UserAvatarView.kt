package com.suzhang.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CrueltyFree
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.suzhang.app.ui.theme.WeReadBlue
import com.suzhang.app.ui.theme.badgeColorAt
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object AvatarHelper {
    val presetAvatars: List<Pair<String, ImageVector>> = listOf(
        "晴日" to Icons.Rounded.WbSunny,
        "阅读" to Icons.Rounded.SelfImprovement,
        "咖啡" to Icons.Rounded.LocalCafe,
        "萌宠" to Icons.Rounded.Pets,
        "小兔" to Icons.Rounded.CrueltyFree,
        "绿意" to Icons.Rounded.Eco,
        "星光" to Icons.Rounded.AutoAwesome,
        "微笑" to Icons.Rounded.Face
    )

    /**
     * 将系统相册选取的任意图片裁剪为居中正方形并压缩保存到本地私有目录，无需任何读写存储敏感权限且持久有效。
     */
    fun copyAndCropGalleryAvatar(context: Context, uri: Uri): String? {
        return try {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val side = min(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
            val x = (rawBitmap.width - side) / 2
            val y = (rawBitmap.height - side) / 2
            val square = Bitmap.createBitmap(rawBitmap, x, y, side, side)
            val targetSize = min(side, 360)
            val scaled = if (side > targetSize) {
                Bitmap.createScaledBitmap(square, targetSize, targetSize, true)
            } else {
                square
            }

            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            // 清理旧头像释放空间
            dir.listFiles()?.forEach { it.delete() }
            val outFile = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            "FILE:${outFile.absolutePath}"
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun UserAvatarView(
    avatarSpec: String,
    size: Dp = 62.dp,
    selectedRing: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val fileBitmap = remember(avatarSpec) {
        if (avatarSpec.startsWith("FILE:")) {
            val path = avatarSpec.removePrefix("FILE:")
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else {
            null
        }
    }

    val presetIdx = remember(avatarSpec) {
        if (avatarSpec.startsWith("PRESET:")) {
            avatarSpec.removePrefix("PRESET:").toIntOrNull() ?: 1
        } else {
            1
        }
    }

    val ringMod = if (selectedRing) {
        Modifier.border(2.dp, WeReadBlue, CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(ringMod)
            .clip(CircleShape)
            .background(badgeColorAt(presetIdx))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (fileBitmap != null) {
            Image(
                bitmap = fileBitmap,
                contentDescription = "用户头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val safeIdx = ((presetIdx % AvatarHelper.presetAvatars.size) + AvatarHelper.presetAvatars.size) % AvatarHelper.presetAvatars.size
            Icon(
                imageVector = AvatarHelper.presetAvatars[safeIdx].second,
                contentDescription = "预设头像",
                tint = Color.White,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}
