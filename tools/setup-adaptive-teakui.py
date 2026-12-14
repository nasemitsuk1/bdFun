#!/usr/bin/env python3
"""准备构建所需的固定 AdaptiveTeakUI 提交。"""
import argparse
from pathlib import Path
import subprocess
import tempfile


ROOT = Path(__file__).resolve().parents[1]
REVISION = (ROOT / 'gradle/adaptive-teakui/revision').read_text().strip()
TARGET = ROOT / '.local' / f'AdaptiveTeakUI-{REVISION}'
PATCH_DIR = ROOT / 'tools' / 'patches'
UPSTREAM = 'https://github.com/AritxOnly/AdaptiveTeakUI.git'


def apply_chip_drag_patch():
    """Keep unselected chip drags available for scrolling the strip."""
    command = ['git', '-C', TARGET, 'apply', '--ignore-space-change']
    for name in ('selected-chip-drag.patch', 'settings-glyph-shape.patch'):
        patch = ROOT / 'gradle/adaptive-teakui' / name
        if subprocess.run(command + ['--reverse', '--check', patch], stderr=subprocess.DEVNULL).returncode:
            subprocess.run(command + [patch], check=True)


def sync_sdk_location():
    # Android Studio 将 SDK 路径写在宿主 local.properties，组合构建使用自己的 settingsDir。
    properties = ROOT / 'local.properties'
    if properties.is_file():
        for line in properties.read_text(encoding='utf-8').splitlines():
            if line.startswith('sdk.dir='):
                (TARGET / 'local.properties').write_text(line + '\n', encoding='utf-8')
                break


def apply_local_patch():
    if not PATCH_DIR.is_dir():
        return
    command = ['git', '-C', str(TARGET), 'apply']
    for patch in sorted(PATCH_DIR.glob('*.patch')):
        check = subprocess.run(command + ['--check', str(patch)], capture_output=True, text=True)
        if check.returncode == 0:
            subprocess.run(command + [str(patch)], check=True)
            continue
        already_applied = subprocess.run(
            command + ['--reverse', '--check', str(patch)], capture_output=True, text=True,
        )
        if already_applied.returncode != 0:
            raise SystemExit(f'无法应用本地 AdaptiveTeakUI 补丁 {patch.name}：{check.stderr.strip()}')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--source', type=Path, help='含固定提交的本地 Git 仓库（离线构建）')
    args = parser.parse_args()
    if TARGET.exists():
        head = subprocess.check_output(['git', '-C', TARGET, 'rev-parse', 'HEAD'], text=True).strip()
        if head != REVISION:
            raise SystemExit(f'已有目录 {TARGET} 的 HEAD 不匹配 {REVISION}')
        apply_chip_drag_patch()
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
    apply_chip_drag_patch()
    sync_sdk_location()
    apply_local_patch()
    print(f'AdaptiveTeakUI {REVISION}: {TARGET}')


if __name__ == '__main__':
    main()
