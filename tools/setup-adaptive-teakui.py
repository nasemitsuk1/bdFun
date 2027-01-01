#!/usr/bin/env python3
"""准备构建所需的固定 AdaptiveTeakUI 提交。"""
import argparse
from pathlib import Path
import shutil
import subprocess
import tempfile


ROOT = Path(__file__).resolve().parents[1]
REVISION = (ROOT / 'gradle/adaptive-teakui/revision').read_text().strip()
TARGET = ROOT / '.local' / f'AdaptiveTeakUI-{REVISION}'
PATCH_DIR = ROOT / 'tools' / 'patches'
UPSTREAM = 'https://github.com/AritxOnly/AdaptiveTeakUI.git'


def migrate_preblur_cache():
    """仅迁移 4423c372 已打过补丁的缓存，不能覆盖开发者手工编辑。"""
    root = 'components/src/main/kotlin/com/aritxonly/teakui/'
    files = [root + 'material/GlassMaterialModifier.kt', root + 'theme/TeakContentTheme.kt']
    command = ['git', '-C', TARGET]
    ids = subprocess.check_output(command + ['hash-object', *files], text=True).splitlines()
    if ids == ['f32de107a96e59d0a9c78bb8fe236b432fceaaf6', '2b782ff69982b10b2364bd75a34d78404c0be657']:
        for path in files:
            (TARGET / path).write_bytes(subprocess.check_output(command + ['show', f'{REVISION}:{path}']))


def apply_component_patches():
    """同步固定组件库的交互、图标、玻璃采样和宿主色板补丁。"""
    command = ['git', '-C', TARGET, 'apply', '--ignore-space-change']
    quality = ROOT / 'gradle/adaptive-teakui/material-quality.patch'
    # 分档补丁继续修改了共享补丁中的普通模糊分支，已安装时只跳过这个重叠文件。
    installed = subprocess.run(command + ['--reverse', '--check', quality], stderr=subprocess.DEVNULL).returncode == 0
    for name in (
        'chip-long-click.patch',
        'selected-chip-drag.patch', 'settings-glyph-shape.patch', 'shared-glass.patch', 'provided-palette.patch',
        'stable-status-bar-insets.patch', 'sheet-finger-back.patch', 'top-bar-shadow-alpha.patch',
    ):
        patch = ROOT / 'gradle/adaptive-teakui' / name
        apply = command
        if installed and name == 'shared-glass.patch':
            apply = command + ['--exclude=*/GlassMaterialModifier.kt']
        if subprocess.run(apply + ['--reverse', '--check', patch], stderr=subprocess.DEVNULL).returncode:
            if name == 'shared-glass.patch':
                migrate_preblur_cache()
            subprocess.run(apply + [patch], check=True)
    if not installed:
        subprocess.run(command + [quality], check=True)

    # 自动采样只接到固定版本的公共材质入口，应用页面不依赖补丁类。
    for source in sorted((ROOT / 'gradle/adaptive-teakui/glass').glob('*.kt')):
        source_set = 'test' if source.name.endswith('Test.kt') else 'main'
        target = TARGET / 'components/src' / source_set / 'kotlin/com/aritxonly/teakui/material' / source.name
        if not target.is_file() or source.read_bytes() != target.read_bytes():
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(source, target)


def sync_sdk_location():
    # Android Studio 将 SDK 路径写在宿主 local.properties，组合构建使用自己的 settingsDir。
    properties = ROOT / 'local.properties'
    if properties.is_file():
        for line in properties.read_text(encoding='utf-8').splitlines():
            if line.startswith('sdk.dir='):
                (TARGET / 'local.properties').write_text(line + '\n', encoding='utf-8')
                break


def _patch_target_files(patches):
    paths = []
    seen = set()
    for patch in patches:
        for line in patch.read_text(encoding='utf-8').splitlines():
            for prefix in ('--- a/', '+++ b/'):
                if line.startswith(prefix):
                    rel = line[len(prefix):].strip()
                    if rel and rel != '/dev/null' and rel not in seen:
                        seen.add(rel)
                        paths.append(rel)
    return paths


def _is_applied_with_later_patches(patch, later_patches):
    """在临时副本中先逆向撤销已生效的后续补丁，再检查当前补丁是否已位于其下生效。"""
    rel_paths = _patch_target_files([patch, *later_patches])
    with tempfile.TemporaryDirectory() as directory:
        sandbox = Path(directory)
        subprocess.run(['git', 'init', '--quiet', str(sandbox)], check=True)
        for rel in rel_paths:
            src = TARGET / rel
            if src.is_file():
                dst = sandbox / rel
                dst.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(src, dst)
        reverse_cmd = ['git', '-C', str(sandbox), 'apply', '--ignore-space-change', '--reverse']
        for later in reversed(later_patches):
            subprocess.run(reverse_cmd + [str(later)], capture_output=True, text=True)
        return subprocess.run(reverse_cmd + ['--check', str(patch)], capture_output=True, text=True).returncode == 0


def apply_local_patch():
    if not PATCH_DIR.is_dir():
        return
    patches = sorted(PATCH_DIR.glob('*.patch'))
    command = ['git', '-C', str(TARGET), 'apply', '--ignore-space-change']
    for idx, patch in enumerate(patches):
        check = subprocess.run(command + ['--check', str(patch)], capture_output=True, text=True)
        if check.returncode == 0:
            subprocess.run(command + [str(patch)], check=True)
            continue
        already_applied = subprocess.run(
            command + ['--reverse', '--check', str(patch)], capture_output=True, text=True,
        )
        if already_applied.returncode == 0 or _is_applied_with_later_patches(patch, patches[idx + 1:]):
            continue
        raise SystemExit(f'无法应用本地 AdaptiveTeakUI 补丁 {patch.name}：{check.stderr.strip()}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, help='含固定提交的本地 Git 仓库（离线构建）')
    args = parser.parse_args()
    if TARGET.exists():
        head = subprocess.check_output(['git', '-C', TARGET, 'rev-parse', 'HEAD'], text=True).strip()
        if head != REVISION:
            raise SystemExit(f'已有目录 {TARGET} 的 HEAD 不匹配 {REVISION}')
        apply_component_patches()
        sync_sdk_location()
        apply_local_patch()
        return
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=TARGET.parent) as directory:
        checkout = Path(directory) / 'source'
        subprocess.run(['git', 'init', '--quiet', checkout], check=True)
        remote = args.source.resolve() if args.source else UPSTREAM
        subprocess.run(['git', '-C', checkout, 'fetch', '--quiet', '--depth=1', remote, REVISION], check=True)
        subprocess.run(['git', '-C', checkout, 'checkout', '--quiet', '--detach', REVISION], check=True)
        checkout.rename(TARGET)
    apply_component_patches()
    sync_sdk_location()
    apply_local_patch()
    print(f'AdaptiveTeakUI {REVISION}: {TARGET}')


if __name__ == '__main__':
    main()
