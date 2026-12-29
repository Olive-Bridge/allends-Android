package com.olivebridge.allends.core.countryprofile

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.navigation.countryLink

/** 사진 위에서도 보이게 둥근 바탕을 깐 버튼. */
@Composable
fun PhotoButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    val colors = AllEndsTheme.colors
    IconButton(onClick) {
        Box(
            Modifier.size(40.dp).background(colors.surface.copy(alpha = OVERLAY_ALPHA), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), description, Modifier.size(IconSize.md), colors.textPrimary)
        }
    }
}

/** 그 나라의 웹 주소를 시스템 공유 창으로 보내는 버튼. */
@Composable
fun ShareCountryButton(iso2: String) {
    val context = LocalContext.current
    val language = currentAppLanguage
    val label = stringResource(R.string.cp_share)
    PhotoButton(R.drawable.cp_ic_share, label) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, countryLink(iso2, language))
        context.startActivity(Intent.createChooser(send, label))
    }
}

internal const val OVERLAY_ALPHA = 0.9f
