import os
import math
from PIL import Image, ImageDraw, ImageFont
from sim_rotation import (
    RotateAnim, SpringInterpolator, mat_mul, translate_mat, rotation_mat, scale_mat,
    snapshot_child_matrix, render_frame, draw_transformed, crop_image,
)

BASE = r"D:\work\.toolchain\downloads\rot-research"
OUT = os.path.join(BASE, "sheets")
os.makedirs(OUT, exist_ok=True)
W, H = 1220, 2656
FONT = r"C:\Windows\Fonts\msyh.ttc"
FONT_B = r"C:\Windows\Fonts\msyhbd.ttc"


def font(size, bold=False):
    try:
        return ImageFont.truetype(FONT_B if bold else FONT, size)
    except Exception:
        return ImageFont.load_default()


def make_portrait():
    img = Image.new("RGB", (W, H), "#101218")
    d = ImageDraw.Draw(img)
    # status bar
    d.rectangle([0, 0, W, 110], fill="#0b0c10")
    d.text((40, 28), "9:41", font=font(52, True), fill="white")
    d.text((W - 420, 28), "HyperOS 4.0.8", font=font(40), fill="#b8c0cc")
    # video area at top under status bar: 1220 x 686
    vy0, vy1 = 120, 120 + int(W * 9 / 16)
    for y in range(vy0, vy1):
        t = (y - vy0) / (vy1 - vy0)
        c = (int(20 + 120 * t), int(70 + 100 * (1 - t)), int(160 - 60 * t))
        d.line([(0, y), (W, y)], fill=c)
    # big play triangle & text
    cx, cy = W // 2, (vy0 + vy1) // 2
    d.polygon([(cx - 80, cy - 100), (cx - 80, cy + 100), (cx + 100, cy)], fill=(255, 255, 255, 230))
    d.text((50, vy0 + 120), "VIDEO 视频 16:9", font=font(86, True), fill="white")
    d.text((50, vy1 - 130), "top = 120px   height = 686px", font=font(46), fill="#e8f0ff")
    # app UI below
    d.rectangle([0, vy1, W, vy1 + 140], fill="#1b1e27")
    d.text((50, vy1 + 40), "Bilibili 视频标题 / UP 主", font=font(58, True), fill="white")
    d.text((50, vy1 + 190), "简介 · 弹幕 · 评论 · 推荐", font=font(46), fill="#9aa4b2")
    palette = ["#2b3a55", "#3f4f6b", "#574b6b", "#6b4b4b", "#4b6b58", "#6b654b"]
    y = vy1 + 330
    i = 0
    while y + 380 < H:
        d.rounded_rectangle([40, y, W - 40, y + 320], radius=28, fill=palette[i % len(palette)])
        d.text((80, y + 40), f"推荐卡片 {i+1}", font=font(68, True), fill="white")
        d.text((80, y + 160), "左下角标记 L / 右下角标记 R", font=font(42), fill="#e0e6ef")
        d.ellipse([W - 230, y + 200, W - 90, y + 340], fill="#ffffff")
        d.text((W - 195, y + 232), str(i + 1), font=font(70, True), fill="#20242c")
        y += 380
        i += 1
    # bottom nav
    d.rectangle([0, H - 150, W, H], fill="#0b0c10")
    for j, t in enumerate(["首页", "动态", "我的"]):
        d.text((160 + j * 360, H - 105), t, font=font(48), fill="#c9d2df")
    # corner labels
    d.text((40, H - 240), "PORTRAIT", font=font(44, True), fill="#ffcc00")
    return img


def make_landscape():
    img = Image.new("RGB", (H, W), "#101218")
    d = ImageDraw.Draw(img)
    # fullscreen video renders the same video artwork in 16:9
    vh = H  # 2656 wide
    vheight = int(vh * 9 / 16)  # 1494
    vy0 = (W - vheight) // 2
    for y in range(vy0, vy0 + vheight):
        t = (y - vy0) / vheight
        c = (int(20 + 120 * t), int(70 + 100 * (1 - t)), int(160 - 60 * t))
        d.line([(0, y), (H, y)], fill=c)
    d.text((120, vy0 + 180), "VIDEO 视频 16:9", font=font(150, True), fill="white")
    d.text((120, vy0 + 420), "LANDSCAPE 全屏播放", font=font(88), fill="#e8f0ff")
    cx, cy = H // 2, W // 2
    d.polygon([(cx - 130, cy - 160), (cx - 130, cy + 160), (cx + 160, cy)], outline="white", fill=(255, 255, 255, 80))
    d.rectangle([0, 0, H, 100], fill="#000000")
    d.text((40, 25), "9:41", font=font(52, True), fill="white")
    d.polygon([(cx, W - 30), (cx - 180, W - 90), (cx + 180, W - 90)], fill="#ffffff")
    d.text((120, W - 240), "◀ 返回", font=font(56), fill="white")
    d.text((H - 520, W - 240), "评论 2.3万", font=font(56), fill="white")
    d.text((120, 110), "LANDSCAPE / NEW APP LAYER", font=font(44, True), fill="#ffcc00")
    return img


def place_child(old_portrait, start_w, start_h, start_rot, end_rot, frame_size):
    """Place old snapshot into new display frame using the display-rotation initial matrix."""
    child = snapshot_child_matrix(start_w, start_h, start_rot, end_rot)
    dst = Image.new("RGBA", frame_size, (0, 0, 0, 0))
    draw_transformed(dst, old_portrait.convert("RGBA"), (0, 0), child, 1.0)
    return dst


def make_sheet(anim_type, start_rot, end_rot, stage_w=W, stage_h=H, status_bar=120, frames=(0, .08, .16, .25, .35, .5, .7, 1.0)):
    old = make_portrait() if start_rot in (0, 2) else make_landscape()
    new = make_landscape() if end_rot in (1, 3) else make_portrait()
    start_w, start_h = old.size
    end_w, end_h = new.size
    frame_size = (end_w, end_h)
    old_frame = place_child(old, start_w, start_h, start_rot, end_rot, frame_size)
    rot = SpringInterpolator(0.93, 0.36)
    alpha = SpringInterpolator(0.95, 0.15)
    imgs = []
    for t in frames:
        fr = render_frame(old_frame, new.convert("RGBA"), stage_w, stage_h, start_rot, end_rot, anim_type, t, rot, alpha, status_bar)
        d = ImageDraw.Draw(fr)
        label = f"type {anim_type}  t={t:.2f}"
        d.rectangle([0, 0, 560, 74], fill=(0, 0, 0))
        d.text((18, 10), label, font=font(48, True), fill="#ffd400")
        imgs.append(fr)
    # contact sheet: scale each frame to width 600
    cols = 4
    rows = math.ceil(len(imgs) / cols)
    tw = 600
    th = int(tw * end_h / end_w)
    sheet = Image.new("RGB", (cols * tw, rows * th), "black")
    for i, im in enumerate(imgs):
        thumb = im.resize((tw, th), Image.Resampling.LANCZOS)
        sheet.paste(thumb, ((i % cols) * tw, (i // cols) * th))
    path = os.path.join(OUT, f"type{anim_type}_{start_rot}to{end_rot}.png")
    sheet.save(path)
    return path


if __name__ == "__main__":
    for a in range(1, 6):
        print(make_sheet(a, 0, 1))
    print(make_sheet(1, 1, 0))
    print(make_sheet(2, 1, 0))
    print(make_sheet(4, 1, 0))
