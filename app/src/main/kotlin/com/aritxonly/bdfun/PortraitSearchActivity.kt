package com.aritxonly.bdfun

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.input.setContent
import com.aritxonly.bdfun.ui.TeakBareTheme
import com.aritxonly.bdfun.ui.SearchOverlay

class PortraitSearchActivity : BdFunActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = AppGraph.settings
        setContent {
            TeakBareTheme(settings) { _, _ -> PortraitSearch(settings, ::finish) }
        }
    }
}

@Composable
private fun PortraitSearch(settings: SettingsBindings, dismiss: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf<String?>(null) }
    val searchFactory = AppGraph::searchStateHolder
    Box(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(Modifier.fillMaxSize().background(top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.background)) {
            TextField(query, { query = it; submitted = null }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("搜索") },
                leadingIcon = { Text("返回", Modifier.clickable(onClick = dismiss).padding(8.dp)) },
                trailingIcon = { Text("搜索", Modifier.clickable { submitted = query }.padding(8.dp)) })
            SearchOverlay(settings, submitted, query, 1f, { query = it; submitted = it },
                { navigateToVideo(context, it) }, { navigateToSpace(context, it.mid) },
                searchFactory, Modifier.fillMaxSize())
        }
    }
}
