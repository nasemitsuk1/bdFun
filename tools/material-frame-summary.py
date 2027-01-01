"""汇总独立包 material-frames 的原始 Window.FrameMetrics 记录。"""
import argparse
import math
from pathlib import Path
import re
import statistics


def percentile(values, p):
    return sorted(values)[math.ceil(len(values) * p) - 1] / 1_000_000


def rounds(data):
    parts = re.split(r'(?=frames_ns total,deadline,draw,gpu dropped=)', data)[1:]
    if not parts:
        raise ValueError('未找到完整帧记录')
    return parts


def summarize(data):
    header = re.search(r'frames_ns total,deadline,draw,gpu dropped=(\d+)', data)
    rows = [tuple(map(int, line.split(','))) for line in data.splitlines()
            if re.fullmatch(r'-?\d+(,-?\d+){3}', line)]
    if not header or len(rows) < 10:
        raise ValueError('缺少有效帧数据')
    total = [row[0] for row in rows]
    overruns = [t - d for t, d, *_ in rows if d > 0]
    if not overruns:
        raise ValueError('设备没有提供截止时间')
    longest = current = 0
    for value in overruns:
        current = current + 1 if value > 0 else 0
        longest = max(longest, current)

    def valid_median(column):
        values = [row[column] for row in rows]
        return percentile(values, .5) if min(values) > 0 else math.nan

    return dict(drawP50=valid_median(2), gpuP50=valid_median(3), frames=len(total), missing=int(header[1]),
                totalP50=percentile(total, .5), totalP95=percentile(total, .95), totalP99=percentile(total, .99),
                overrunP95=percentile(overruns, .95),
                latePct=100 * sum(v > 0 for v in overruns) / len(overruns), streak=longest,
                drawP95=percentile([x[2] for x in rows], .95))


def verdict(full, off, premium, balanced):
    if not all(math.isfinite(v) and v > 0 for v in (full, off, premium, balanced)) or off >= full:
        return '无法判定'
    return ('精美{:.2%} {} 均衡上限{:.3f} {}'.format(
        premium / full, '达标' if premium <= .9 * full else '未达标', (full + off) / 2,
        '达标' if balanced <= (full + off) / 2 else '未达标'))


def compare(folder):
    print('主题 指标 原全效果 原关闭 精美 均衡（耗时单位 ms）')
    for theme, name in enumerate(('Hyper', 'Color', 'Origin'), 1):
        groups = []
        for tag, quality in [('old', 2), ('old', 0), ('new', 2), ('new', 1)]:
            paths = [folder / f'{tag}{batch}-{theme}-{quality}-{run}.txt'
                     for batch in 'AB' for run in range(1, 6)]
            groups.append([summarize(p.read_text()) for p in paths])
        print(name, '漏报总数', *(sum(s['missing'] for s in g) for g in groups))
        for key in ('gpuP50', 'drawP50', 'totalP95', 'overrunP95', 'latePct'):
            values = [[row[key] for row in group] for group in groups]
            medians = [statistics.median(v) if all(map(math.isfinite, v)) else math.nan for v in values]
            print(name, key, *(round(n, 4) for n in medians),
                  verdict(*medians) if key in ('gpuP50', 'drawP50') else '')


def main():
    parser = argparse.ArgumentParser(description='同一场景每轮一份文件，时间单位为毫秒')
    parser.add_argument('--targets', type=Path, help='比较同设备场景的两批各五轮原始记录')
    parser.add_argument('files', nargs='*', type=Path)
    args = parser.parse_args()
    if args.targets:
        return compare(args.targets)
    if not args.files:
        parser.error('请提供帧记录或 --targets 目录')
    samples = [(f'{f.name}#{i}', summarize(part)) for f in args.files
               for i, part in enumerate(rounds(f.read_text()), 1)]
    print('run', *samples[0][1])
    for name, sample in samples:
        print(name, *(round(v, 3) for v in sample.values()))
    print('median', *(round(statistics.median(s[k] for _, s in samples), 3) for k in samples[0][1]))


if __name__ == '__main__':
    main()
