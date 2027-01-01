package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.presentation.common.card.rememberCoverClip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.AppGraph
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.pgc.SearchPgcItem
import com.aritxonly.bdfun.presentation.pgc.BangumiVipBadge
import com.aritxonly.bdfun.presentation.pgc.openBangumi
import com.kyant.shapes.Capsule
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val BangumiRowCoverWidth = 95.dp

@Composable
internal fun SearchPgcRow(item: SearchPgcItem) {
    val context = LocalContext.current
    val anchor = rememberOneTakeAnchor()
    val cover = rememberCoverClip()
    val colors = MiuixTheme.colorScheme
    val open = { anchor.openSeason(context, item.seasonId, cover.radiusPx()) { openBangumi(context, item.seasonId) } }
    Row(Modifier.fillMaxWidth().then(anchor.modifier).reuseMediaCardLayer()
        .clickable(interactionSource = null, indication = null) { open() }.padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.width(BangumiRowCoverWidth).aspectRatio(3f / 4f).then(cover.modifier).background(colors.surfaceContainerHigh)) {
            AsyncImage(rememberImageRequest(item.cover), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            if (item.badge == "大会员") BangumiVipBadge()
        }
        Column(Modifier.weight(1f).heightIn(min = 126.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(item.title, color = colors.onBackground, fontSize = 14.sp, lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val date = remember(item.pubdate) {
                    if (item.pubdate > 0) {
                        val day = java.time.Instant.ofEpochSecond(item.pubdate).atZone(java.time.ZoneId.of("Asia/Shanghai"))
                        "${day.year}年${day.monthValue}月${day.dayOfMonth}日"
                    } else ""
                }
                if (date.isNotEmpty()) PgcNote(date)
                if (item.areas.isNotBlank()) PgcNote(item.areas)
                PgcNote(item.styles.ifBlank { item.indexShow }, maxLines = 2)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if ((item.score.toFloatOrNull() ?: 0f) > 0f) {
                    Text(item.score + " 分", color = Color(0xFFF58124), fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
                    if (item.votes > 0L) PgcNote(formatCount(item.votes) + "人评分")
                } else PgcNote(item.indexShow.takeUnless { item.styles.isBlank() }.orEmpty().ifBlank { "暂无评分" })
            }
        }
        val buttonWidth = with(androidx.compose.ui.platform.LocalDensity.current) { 52.sp.toDp() } + 28.dp
        Column(Modifier.width(buttonWidth), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            com.aritxonly.bdfun.design.FollowChip(
                followed = false, surface = colors.surfaceContainerHigh, accent = colors.primary,
                secondary = colors.onBackgroundVariant, modifier = Modifier.fillMaxWidth(),
                label = "立即观看", showIcon = false, onClick = { open() },
            )
            PgcFollowButton(item)
        }
    }
}

@Composable
internal fun PgcNote(value: String, maxLines: Int = 1) {
    Text(value, color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 12.sp, lineHeight = 16.sp,
        maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun PgcFollowButton(item: SearchPgcItem) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var followed by androidx.compose.runtime.saveable.rememberSaveable(item.seasonId, item.followed) { mutableStateOf(item.followed) }
    var busy by remember(item.seasonId) { mutableStateOf(false) }
    val color = if (followed == true) MiuixTheme.colorScheme.onBackgroundVariant else MiuixTheme.colorScheme.primary
    val label = if (item.typeName == "番剧" || item.typeName == "国创") "追番" else "追剧"
    Text(if (busy) "处理中" else if (followed == true) "已$label" else label, Modifier
        .fillMaxWidth().clip(Capsule()).border(1.dp, color.copy(alpha = .65f), Capsule()).clickable(enabled = !busy) {
            busy = true
            scope.launch {
                try {
                    val api = AppGraph.videoActions
                    val before = followed ?: (api.pgcFollowed(item.seasonId) as? Outcome.Success)?.value
                    if (before == true && followed == null) {
                        followed = true
                        return@launch
                    }
                    if (before != null && api.setPgcFollowed(item.seasonId, !before) is Outcome.Success) followed = !before
                    else android.widget.Toast.makeText(context, "操作失败，请检查登录状态", android.widget.Toast.LENGTH_SHORT).show()
                } finally { busy = false }
            }
        }.padding(vertical = 5.dp), color = color, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
}
