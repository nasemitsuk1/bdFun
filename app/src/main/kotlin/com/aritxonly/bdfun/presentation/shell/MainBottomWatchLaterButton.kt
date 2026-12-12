package com.aritxonly.bdfun

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.material.TeakGlassIconButton
import com.aritxonly.teakui.material.TeakGlassSurface
import com.aritxonly.teakui.material.TeakLensCapsule
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import com.aritxonly.teakui.systemMaterial

@Composable
internal fun MainBottomWatchLaterButton(onClick: () -> Unit) {
    val size = TeakFloatingTabBarDefaults.CurrentHeight
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = ImageVector.vectorResource(id = R.drawable.ic_nav_watch_later_filled),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(TeakFloatingTabBarDefaults.DetachedIconSize),
        )
    }
    val button = Modifier.size(size).semantics(mergeDescendants = true) {
        role = Role.Button
        contentDescription = "稍后再看"
    }
    when (LocalTeakThemeMode.current) {
        ThemeMode.Origin -> TeakGlassSurface(
            modifier = button.clickable(role = Role.Button, onClick = onClick)
                .systemMaterial(interactive = true),
            shape = TeakLensCapsule,
            neutralChrome = true,
        ) { icon() }
        ThemeMode.Color -> Box(
            modifier = button.clickable(role = Role.Button, onClick = onClick)
                .systemMaterial(interactive = true),
            contentAlignment = Alignment.Center,
        ) { icon() }
        else -> TeakGlassIconButton(
            onClick = onClick,
            size = size,
            modifier = button,
            content = icon,
        )
    }
}
