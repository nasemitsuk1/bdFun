"""Generate bdFun artwork from the Android monochrome vector. Requires resvg-py."""
from pathlib import Path
import re
from resvg_py import svg_to_bytes

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'app/src/main/res'
OUT = ROOT / 'docs/brand'
OUT.mkdir(exist_ok=True)
source = (RES / 'drawable/ic_launcher_monochrome.xml').read_text()
path = re.search(r'pathData="([^"]+)"', source)[1]
tv = f'<path fill-rule="evenodd" transform="rotate(-7.5 54 56.5) translate(1.08 1.13) scale(.98)" d="{path}"/>'

def render(file, art, width=1080, height=1080, box='0 0 108 108'):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="{box}">{art}</svg>'
    file.write_bytes(svg_to_bytes(svg_string=svg))

backgrounds = [
    ('', 'FB7299'), ('_blue', '3482FF'), ('_orange', 'FF7E00'), ('_green', '006B33'),
]
mark = f'<g fill="white">{tv}</g>'
def background(color):
    return f'''<rect width="108" height="108" fill="#{color}"/>
    <path fill="white" opacity=".105" d="M0 79 Q52 80 108 29 V108 H0Z"/>
    <path fill="white" opacity=".095" d="M0 63 Q50 83 108 48 V108 H0Z"/>'''

for suffix, color in backgrounds:
    bg = background(color)
    render(RES/f'drawable-nodpi/ic_launcher_adaptive_background{suffix}.png', bg, 1080, 1080)
    render(OUT/f'bdFun{suffix}.png' if suffix else ROOT/'docs/icon.png', bg+mark, 1024, 1024, '18 18 72 72')
pink = background(backgrounds[0][1])
render(RES/'drawable-nodpi/ic_launcher_adaptive_foreground.png',mark)
render(RES/'drawable-nodpi/ic_launcher_foreground.png',tv,512,512,'26 25 56 56')

for density,size in zip(['mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi'],[48,72,96,144,192]):
    render(RES/f'mipmap-{density}/ic_launcher.png',pink+mark,size,size,'18 18 72 72')

# Landscape artwork uses its own 192 x 108 composition.
poster = f'<g transform="scale(1.778 1)">{pink}</g>'
poster += f'<g transform="translate(42 -10)">{mark}</g>'
# Rounded, hand-lettered wordmark.
wordmark = '''<g transform="translate(66 76) skewX(-7)" fill="none" stroke="white" stroke-width="3.3" stroke-linecap="round" stroke-linejoin="round">
<path d="M2 0V8a4 4 0 1 0 4-4Q2 4 2 8 M22 0V8a4 4 0 1 1-4-4Q22 4 22 8 M28 12V0H37 M28 6H34 M41 4V8a4 4 0 0 0 8 0V4M49 8V12 M54 12V8a4 4 0 0 1 8 0V12M54 8V4"/>
</g>
'''
poster += wordmark
# Tight lettering bounds with a transparent margin for the About outline.
wordmark_box = '65.125 74.15 63.8 15.7'
render(OUT/'bdFun-wordmark.png', wordmark, 2552, 628, wordmark_box)
render(RES/'drawable-nodpi/bdfun_wordmark.png', wordmark, 1276, 314, wordmark_box)
render(OUT/'bdFun-16x9.png',poster,3840,2160,'0 0 192 108')

# A circular launcher mask for each preset, in settings order.
preview = '<rect width="320" height="80" fill="#202026"/>'
for i, (_, color) in enumerate(backgrounds):
    art = background(color) + mark
    preview += f'<g transform="translate({80*i-14} -14)"><clipPath id="mask{i}"><circle cx="54" cy="54" r="36"/></clipPath><g clip-path="url(#mask{i})">{art}</g></g>'
render(ROOT/'docs/adaptive-icon-preview.png',preview,960,240,'0 0 320 80')
