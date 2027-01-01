#!/usr/bin/env python3
"""由固定的 AdaptiveTeakUI 快照准备共享 Miuix。"""
import argparse
import os
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parents[1]
revision = (root / 'gradle/adaptive-teakui/revision').read_text().strip()
source = Path(os.environ.get('ADAPTIVE_TEAKUI_SOURCE', root / '.local' / f'AdaptiveTeakUI-{revision}'))
script = source / 'tools/setup-miuix.py'
if not script.is_file():
    raise SystemExit('请先运行 python3 tools/setup-adaptive-teakui.py')
env = os.environ.copy()
# Gradle escapes drive letters and backslashes in local.properties.
properties = root / 'local.properties'
if not (env.get('ANDROID_HOME') or env.get('ANDROID_SDK_ROOT')) and properties.is_file():
    for line in properties.read_text(encoding='utf-8').splitlines():
        if line.startswith('sdk.dir='):
            env['ANDROID_HOME'] = line.split('=', 1)[1].replace(r'\:', ':').replace(r'\\', '\\')
            break
subprocess.run([sys.executable, str(script), *sys.argv[1:]], check=True, env=env)


# Keep the original NavigationEvent coordinates until the app has calculated
# the distance. Only NavDisplay hosts that supply a mapping opt into this.
parser = argparse.ArgumentParser(add_help=False)
parser.add_argument('--target', type=Path)
args, _ = parser.parse_known_args()
target = args.target or source / '.local/miuix-bc1024d78a154f5167efff262ae5ed66264c481e'
adapter = target / 'miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/gesture/PredictiveBackHandler.kt'
text = adapter.read_text(encoding='utf-8')
if 'val LocalNavBackDistance' not in text:
    replacements = [
        ('    val handler = remember(dispatcher, scope)', '''    val distance = LocalNavBackDistance.current
    val handler = remember(dispatcher, scope)'''),
        ('        handler.isBackEnabled = enabled', '''        handler.distance = distance
        handler.isBackEnabled = enabled'''),
        ('    private var channel: Channel<NavBackEvent>? = null', '''    var distance: ((NavigationEvent, NavigationEvent) -> Float)? = null
    private var startEvent: NavigationEvent? = null
    private var channel: Channel<NavBackEvent>? = null'''),
        ('        ch.trySend(event.toNavBackEvent())', '''        startEvent = event
        ch.trySend(event.toNavBackEvent(distance?.invoke(event, event) ?: event.progress))'''),
        ('        channel?.trySend(event.toNavBackEvent())', '''        val start = startEvent ?: return
        channel?.trySend(event.toNavBackEvent(distance?.invoke(start, event) ?: event.progress))'''),
        ('private fun NavigationEvent.toNavBackEvent():', 'private fun NavigationEvent.toNavBackEvent(progress: Float):'),
    ]
    for old, new in replacements:
        if text.count(old) != 1:
            raise SystemExit(f'Miuix predictive back adapter changed: {old}')
        text = text.replace(old, new)
    text += '''
val LocalNavBackDistance = androidx.compose.runtime.staticCompositionLocalOf<
    ((NavigationEvent, NavigationEvent) -> Float)?
> { null }
'''
    adapter.write_text(text, encoding='utf-8')
