import math
from dataclasses import dataclass
import numpy as np
from PIL import Image, ImageDraw, ImageFont


class SpringInterpolator:
    """Port of miui-framework android.view.animation.SpringInterpolator (acceleration=0, mass=1)."""

    def __init__(self, damping, response):
        self.zeta = damping
        self.response = response
        self.omega = 2.0 * math.pi / response
        self.mass = 1.0
        self.k = self.omega * self.omega * self.mass
        self.c = self.zeta * 2.0 * self.omega * self.mass
        self.p = self.c / self.mass
        self.q = self.k / self.mass
        self.g = 0.0
        self.x_star = 1.0
        delta = self.p * self.p - 4.0 * self.q
        delta_x = -self.x_star
        v0 = 0.0
        self.alpha = -self.p / 2.0
        self.beta = math.sqrt(-delta) / 2.0
        self.c1 = delta_x
        self.c2 = (v0 - self.alpha * delta_x) / self.beta
        # The original Java uses a float accumulator for tr (tr += 0.001f).
        tr = np.float32(0.0)
        while True:
            tr = np.float32(tr + np.float32(0.001))
            x = self.x(tr)
            dx = self.dx(tr)
            if abs(x - 1.0) <= 5.0e-4 and dx <= 5.0e-4:
                break
        self.seconds = float(tr)
        self.duration_ms = int(float(tr) * 1000.0)
        self.input_scale = np.float32(self.duration_ms / 1000.0)

    def x(self, t):
        t = float(np.float32(t))
        return math.exp(self.alpha * t) * (
            self.c1 * math.cos(self.beta * t) + self.c2 * math.sin(self.beta * t)
        ) + self.x_star

    def dx(self, t):
        t = float(np.float32(t))
        return math.exp(self.alpha * t) * (
            (self.c1 * self.alpha + self.c2 * self.beta) * math.cos(self.beta * t)
            + (self.c2 * self.alpha - self.c1 * self.beta) * math.sin(self.beta * t)
        )

    def get_interpolation(self, inp):
        if inp == 1.0:
            return 1.0
        return float(np.float32(self.x(np.float32(self.input_scale * np.float32(inp)))))


class MovieClip:
    def __init__(self):
        self.x = 0.0
        self.y = 0.0
        self.rotation = 0.0
        self.alpha = 1.0

    def __repr__(self):
        return f"({self.x:.2f},{self.y:.2f},r={self.rotation:.2f})"


class RedBounds:
    def __init__(self):
        self.x = 0.0
        self.y = 0.0
        self.width = 0.0
        self.height = 0.0

    def is_empty(self):
        return self.x == 0.0 and self.y == 0.0 and self.width == 0.0 and self.height == 0.0

    def __repr__(self):
        return f"({self.x:.1f},{self.y:.1f},{self.width:.1f}x{self.height:.1f})"


def cosd(d):
    return math.cos(math.radians(d))


def sind(d):
    return math.sin(math.radians(d))


def lerp(f, a, b):
    return (b - a) * f + a


def delta_rotation(from_rot, to_rot):
    return (to_rot - from_rot) & 3


class RotateAnim:
    def __init__(self, stage_w, stage_h, origin, current, anim_type, layer_type, status_bar=0,
                 letterboxed=False, start_red_bounds=None, use_red_bounds=True):
        self.stage_w = stage_w
        self.stage_h = stage_h
        self.origin = origin
        self.current = current
        self.anim_type = anim_type
        self.layer_type = layer_type  # 1 app, 2 background, 3 screenshot
        self.status_bar = status_bar
        self.letterboxed = letterboxed
        self.red = MovieClip()
        self.finalred = MovieClip()
        self.ver_red = RedBounds()
        self.hor_red = RedBounds()
        self.x_scale = 1.0
        self.y_scale = 1.0
        self.left = 0
        self.top = 0
        self.right = 0
        self.bottom = 0
        self.x_offset = 0.0
        self.y_offset = 0.0
        self.aspect = 16.0 / 9.0
        self._calc_red()
        if use_red_bounds and start_red_bounds is not None:
            self.set_red_bounds(start_red_bounds)

    def _calc_red(self):
        if not (self.hor_red.is_empty() or self.ver_red.is_empty()):
            return
        t = self.anim_type
        w = self.stage_w
        h = self.stage_h
        ar = self.aspect
        if t in (1, 2):
            self.hor_red.height = w
            self.hor_red.width = w * ar
            if self.letterboxed:
                x = ((h - self.status_bar - self.hor_red.width) / 2.0) + self.status_bar
            else:
                x = (h - self.hor_red.width) / 2.0
            self.hor_red.x = x
            self.hor_red.y = 0.0
            self.ver_red.width = w
            self.ver_red.height = w / ar
            self.ver_red.x = 0.0
            if t == 1:
                self.ver_red.y = self.status_bar
            else:
                self.ver_red.y = (h - self.ver_red.height) * 0.35
        elif t == 3:
            self.hor_red.height = w
            self.hor_red.width = w * ar
            if self.letterboxed:
                x = ((h - self.status_bar - self.hor_red.width) / 2.0) + self.status_bar
            else:
                x = (h - self.hor_red.width) / 2.0
            self.hor_red.x = x
            self.hor_red.y = 0.0
            self.ver_red.width = w
            self.ver_red.height = w / ar
            self.ver_red.x = 0.0
            self.ver_red.y = (h - self.ver_red.height) / 2.0
        elif t == 4:
            self.hor_red.height = w
            self.hor_red.width = w
            self.hor_red.x = (h - w) / 2.0
            self.hor_red.y = 0.0
            self.ver_red.width = w
            self.ver_red.height = w
            self.ver_red.x = 0.0
            self.ver_red.y = (h - w) / 2.0
        elif t == 5:
            # Original code uses mStageW (not mStageH) for both UI bounds.
            self.hor_red.height = w
            self.hor_red.width = w
            self.hor_red.x = 0.0
            self.hor_red.y = 0.0
            self.ver_red.width = w
            self.ver_red.height = w
            self.ver_red.x = 0.0
            self.ver_red.y = 0.0

    def set_red_bounds(self, rect):
        x, y, w, h = rect
        if self.current in (1, 3):
            self.ver_red.width, self.ver_red.height = w, h
            self.ver_red.x, self.ver_red.y = x, y
            f3 = w / h if h else 0
            f4 = self.stage_h / self.stage_w
            if f3 <= f4:
                f5 = (self.stage_w / h) * w if h else 0
                self.hor_red.width = f5
                self.hor_red.height = self.stage_w
                self.hor_red.x = (self.stage_h - f5) / 2.0
                self.hor_red.y = 0.0
            else:
                self.hor_red.width = self.stage_h
                self.hor_red.height = (self.stage_h * h) / w if w else 0
                self.hor_red.x = 0.0
                self.hor_red.y = (self.stage_w - self.hor_red.height) / 2.0
        else:
            self.hor_red.width, self.hor_red.height = w, h
            self.hor_red.x, self.hor_red.y = x, y
            f9 = w / h if h else 0
            f10 = self.stage_w / self.stage_h
            if f9 >= f10:
                self.ver_red.width = self.stage_w
                self.ver_red.height = (self.stage_w / w) * h if w else 0
                self.ver_red.x = 0.0
                self.ver_red.y = (self.stage_h - self.ver_red.height) / 2.0
            else:
                self.ver_red.height = self.stage_h
                self.ver_red.width = (self.stage_h * w) / h if h else 0
                self.ver_red.x = (self.stage_w - self.ver_red.width) / 2.0
                self.ver_red.y = 0.0

    def cal_point(self, f, f2, f3, f4, f5):
        v1 = lerp(f, f2, f3)
        v2 = lerp(f, f4, f5)
        return (
            cosd(v2) * v1 + self.stage_w * 0.5,
            self.stage_h * 0.5 - v1 * sind(v2),
        )

    def rot(self, x, y, deg):
        return (cosd(deg) * x - sind(deg) * y, y * cosd(deg) + x * sind(deg))

    def update_transformation(self, f):
        o, c = self.origin, self.current
        if (o == 3 and c == 0) or (o == 1 and c == 2):
            f -= 1.0
        elif (o == 0 and c == 3) or (o == 2 and c == 1):
            f = -f
        elif (o == 1 and c == 0) or (o == 3 and c == 2):
            f = 1.0 - f
        m = min(1.0, max(-1.0, f))
        root = math.sqrt(2.0) * ((self.stage_h / 2.0) - (self.stage_w / 2.0))
        if m >= 0.0:
            a = abs(m)
            px, py = self.cal_point(a, 0.0, root, 225.0, 135.0)
            ang = 90.0
        else:
            a = abs(m)
            px, py = self.cal_point(a, 0.0, root, -135.0, -45.0)
            ang = -90.0
        f2 = ang * a
        rx, ry = self.rot(-self.stage_w / 2.0, -self.stage_h / 2.0, f2)
        self.red.x = px + rx
        self.red.y = py + ry
        self.red.rotation = f2
        if (o == 3 and c == 0) or (o == 1 and c == 2) or (o == 1 and c == 0) or (o == 3 and c == 2):
            self.finalred = MovieClip()
            self.finalred.x, self.finalred.y, self.finalred.rotation = self.red.x, self.red.y, self.red.rotation
        elif (o == 0 and c == 3) or (o == 2 and c == 1):
            self.finalred.rotation = f2 + 90.0
            self.finalred.x = self.stage_h - self.red.y
            self.finalred.y = self.red.x
        elif (o == 0 and c == 1) or (o == 2 and c == 3):
            self.finalred.rotation = f2 - 90.0
            self.finalred.x = self.red.y
            self.finalred.y = self.stage_w - self.red.x

    def update_each_layer_transform(self, f):
        d = self.finalred.rotation
        v2 = int(lerp(f, self.stage_w, self.stage_h))  # animated width
        v3 = int(lerp(f, self.stage_h, self.stage_w))  # animated height
        cur = self.current
        empty = self.ver_red.is_empty() or self.hor_red.is_empty()
        w, h = self.stage_w, self.stage_h
        vr, hr = self.ver_red, self.hor_red
        t = self.layer_type

        if cur != 1 and cur != 3:
            # final orientation portrait
            if empty:
                if t == 1:
                    v = lerp(f, 1.0, h / w)
                    self.y_scale = self.x_scale = v
                    self.left = 0
                    self.top = int(((h * v) - v3) / (v * 2.0))
                    self.right = w
                    self.bottom = int((v3 / v) + self.top)
                    self.x_offset = -cosd(d) * self.top * self.x_scale
                    self.y_offset = -sind(d) * self.top * self.y_scale
                if t == 2:
                    v = v3 / w
                    self.y_scale = self.x_scale = v
                    self.left = 0
                    self.top = int(((h * v) - v2) / (2.0 * v))
                    self.right = w
                    self.bottom = int((v2 / v) + self.top)
                    self.x_offset = sind(d) * self.top * self.x_scale
                    self.y_offset = -cosd(d) * self.top * self.y_scale
                if t == 3:
                    self.left = 0
                    self.top = 0
                    self.right = v3
                    self.bottom = v2
                return
            v5 = lerp(f, hr.width / vr.width, 1.0)
            v6 = lerp(f, hr.height / vr.height, 1.0)
            cd = cosd(d)
            p7 = cd * lerp(f, hr.x - ((vr.x * hr.width) / vr.width), 0.0)
            sd = sind(d)
            p8 = (sd * lerp(f, ((vr.y * hr.height) / vr.height) - hr.y, 0.0)) + p7
            sd2 = sind(d)
            p9 = sd2 * lerp(f, hr.x - ((vr.x * hr.width) / vr.width), 0.0)
            cd2 = cosd(d)
            p10 = p9 - (cd2 * lerp(f, ((vr.y * hr.height) / vr.height) - hr.y, 0.0))
            if t == 2:
                self.x_scale = v5
                self.y_scale = v6
                self.left = int(lerp(f, ((vr.x * hr.width) / vr.width) + (-hr.x), 0.0))
                tmp = int(lerp(f, ((vr.y * hr.height) / vr.height) - hr.y, 0.0) / v6)
                self.top = tmp
                self.right = int(v3 / self.x_scale) + self.left
                self.bottom = int(v2 / self.y_scale) + tmp
                self.x_offset = p8
                self.y_offset = p10
            if t == 1:
                self.x_scale = (vr.width * v5) / hr.width
                self.y_scale = (vr.height * v6) / hr.height
                sq = math.sqrt((self.y_scale * cd) ** 2 + (sind(d) * self.x_scale) ** 2)
                self.left = int(lerp(f, 0.0, ((-vr.y) * hr.height / vr.height + hr.y)) / v5)
                v12raw = (hr.x - ((vr.x * hr.width) / vr.width)) - (lerp(f, hr.x - ((vr.x * hr.width) / vr.width), 0.0) / sq)
                self.top = int(v12raw)
                self.right = int(v2 / self.x_scale) + self.left
                self.bottom = int(v3 / self.y_scale) + self.top
                self.x_offset = (((hr.x * self.x_scale) - (vr.x * v5)) * (-cd)) - (
                    ((vr.y * v5) - (hr.y * self.x_scale)) * sind(d)
                ) + p8
                self.y_offset = (((vr.y * v6) - (hr.y * self.y_scale)) * cd) + (
                    ((hr.x * self.y_scale) - (vr.x * v6)) * (-sind(d))
                ) + p10
            if t == 3:
                self.left = 0
                self.top = 0
                self.right = v3
                self.bottom = v2
            return
        else:
            # final orientation landscape
            if empty:
                if t == 1:
                    v = v2 / w
                    self.y_scale = self.x_scale = v
                    self.left = int(((h * v) - v3) / (v * 2.0))
                    self.top = 0
                    self.right = int((v3 / v) + self.left)
                    self.bottom = w
                    self.x_offset = sind(d) * self.left * self.y_scale
                    self.y_offset = -cosd(d) * self.left * self.x_scale
                if t == 2:
                    v = lerp(f, h / w, 1.0)
                    self.y_scale = self.x_scale = v
                    self.left = int(((h * v) - v2) / (2.0 * v))
                    self.top = 0
                    self.right = int((v2 / v) + self.left)
                    self.bottom = w
                    self.x_offset = -cosd(d) * self.left * self.x_scale
                    self.y_offset = -sind(d) * self.left * self.y_scale
                if t == 3:
                    self.left = 0
                    self.top = 0
                    self.right = v2
                    self.bottom = v3
                return

            v14 = lerp(f, 1.0, hr.width / vr.width)
            v15 = lerp(f, 1.0, hr.height / vr.height)
            cd = cosd(d)
            p16 = cd * lerp(f, 0.0, hr.x - ((vr.x * hr.width) / vr.width))
            sd = sind(d)
            p17 = (sd * lerp(f, 0.0, ((vr.y * hr.height) / vr.height) - hr.y)) + p16
            sd2 = sind(d)
            p18 = sd2 * lerp(f, 0.0, hr.x - ((vr.x * hr.width) / vr.width))
            cd2 = cosd(d)
            p19 = p18 - (cd2 * lerp(f, 0.0, ((vr.y * hr.height) / vr.height) - hr.y))
            if t == 1:
                self.x_scale = v14
                self.y_scale = v15
                if d >= 0.0:
                    self.left = int((h - (v3 / v15)) - (lerp(f, 0.0, ((vr.y * hr.height) / vr.height) - hr.y) / self.y_scale))
                else:
                    self.left = int(lerp(f, 0.0, ((vr.y * hr.height) / vr.height) - hr.y) / self.y_scale)
                self.top = int(lerp(f, 0.0, (vr.x * hr.width) / vr.width - hr.x))
                self.right = int(v3 / self.y_scale) + self.left
                self.bottom = int(v2 / self.x_scale) + self.top
                self.x_offset = p17
                self.y_offset = p19
            if t == 2:
                self.y_scale = (vr.height * v15) / hr.height
                self.x_scale = (vr.width * v14) / hr.width
                sq = math.sqrt((cosd(d) * self.x_scale) ** 2 + (sind(d) * self.y_scale) ** 2)
                tmp = hr.x - ((vr.x * hr.width) / vr.width)
                self.left = int(tmp - (lerp(f, 0.0, tmp) / sq))
                self.top = int(lerp(f, hr.y - ((vr.y * hr.height) / vr.height), 0.0) / v15)
                self.right = int(v2 / self.x_scale) + self.left
                self.bottom = int(v3 / sq) + self.top
                self.x_offset = (((hr.x * self.x_scale) - (vr.x * v14)) * (-cosd(d))) - (
                    ((vr.y * v14) - (hr.y * self.x_scale)) * sind(d)
                ) + p17
                self.y_offset = (((vr.y * v15) - (hr.y * self.y_scale)) * cosd(d)) + (
                    ((hr.x * self.y_scale) - (vr.x * v15)) * (-sind(d))
                ) + p19
            if t == 3:
                self.left = 0
                self.top = 0
                self.right = v2
                self.bottom = v3

    def apply(self, f):
        self.update_transformation(f)
        self.update_each_layer_transform(f)
        # final matrix: translate(finalred + offset) * rotate(finalred.rotation) * scale(xscale, yscale)
        return {
            "rotation": self.finalred.rotation,
            "tx": self.finalred.x + self.x_offset,
            "ty": self.finalred.y + self.y_offset,
            "sx": self.x_scale,
            "sy": self.y_scale,
            "clip": (self.left, self.top, self.right, self.bottom),
        }


def matrix_from(state):
    """Return Android affine matrix [a,b,c,d,e,f] (x'=a*x+c*y+e, y'=b*x+d*y+f)."""
    r = math.radians(state["rotation"])
    a, b = cosd(state["rotation"]) * state["sx"], sind(state["rotation"]) * state["sx"]
    c, d = -sind(state["rotation"]) * state["sy"], cosd(state["rotation"]) * state["sy"]
    return [a, b, c, d, state["tx"], state["ty"]]


def transform_point(m, x, y):
    a, b, c, d, e, f = m
    return a * x + c * y + e, b * x + d * y + f


def mat_mul(p, q):
    """Return p ∘ q for Android-style affine matrices [a,b,c,d,e,f]."""
    a, b, c, d, e, f = p
    a2, b2, c2, d2, e2, f2 = q
    return [
        a * a2 + c * b2,
        b * a2 + d * b2,
        a * c2 + c * d2,
        b * c2 + d * d2,
        a * e2 + c * f2 + e,
        b * e2 + d * f2 + f,
    ]


def rotation_mat(deg):
    return [cosd(deg), sind(deg), -sind(deg), cosd(deg), 0.0, 0.0]


def translate_mat(tx, ty):
    return [1.0, 0.0, 0.0, 1.0, tx, ty]


def scale_mat(sx, sy):
    return [sx, 0.0, 0.0, sy, 0.0, 0.0]


def snapshot_child_matrix(start_w, start_h, start_rot, end_rot):
    delta = delta_rotation(end_rot, start_rot)
    if delta == 1:
        # setRotate(90); postTranslate(startH, 0) -> T * R
        return mat_mul(translate_mat(start_h, 0.0), rotation_mat(90))
    if delta == 2:
        return mat_mul(translate_mat(start_w, start_h), rotation_mat(180))
    if delta == 3:
        return mat_mul(translate_mat(0.0, start_w), rotation_mat(270))
    return [1.0, 0.0, 0.0, 1.0, 0.0, 0.0]


def forward_init_matrix(stage_w, stage_h, origin, current):
    delta = delta_rotation(origin, current)
    if delta == 0:
        return [1.0, 0.0, 0.0, 1.0, 0.0, 0.0]
    w, h = (stage_h, stage_w) if origin in (1, 3) else (stage_w, stage_h)
    i = h if origin in (1, 3) else stage_w
    i2 = stage_w if origin in (1, 3) else stage_h
    if delta == 1:
        # R90 then preTranslate(0,-i): R90 * T(0,-i)
        return mat_mul(rotation_mat(90), translate_mat(0.0, -i))
    if delta == 2:
        return mat_mul(rotation_mat(180), translate_mat(-i, -i2))
    if delta == 3:
        return mat_mul(rotation_mat(270), translate_mat(-i2, 0.0))
    return [1.0, 0.0, 0.0, 1.0, 0.0, 0.0]


def anim_matrix(state):
    return mat_mul(
        translate_mat(state["tx"], state["ty"]),
        mat_mul(rotation_mat(state["rotation"]), scale_mat(state["sx"], state["sy"])),
    )


def crop_image(img, clip):
    l, t, r, b = [int(v) for v in clip]
    if r <= l or b <= t:
        return None, (0, 0)
    canvas = Image.new("RGBA", (r - l, b - t), (0, 0, 0, 0))
    sx0, sy0 = max(l, 0), max(t, 0)
    sx1, sy1 = min(r, img.width), min(b, img.height)
    if sx1 > sx0 and sy1 > sy0:
        canvas.paste(img.crop((sx0, sy0, sx1, sy1)), (sx0 - l, sy0 - t))
    return canvas, (l, t)


def draw_transformed(dst, src, offset, matrix, alpha=1.0):
    """Draw src (whose top-left is at offset in parent coords) through matrix onto dst."""
    a, b, c, d, e, f = matrix
    # Parent point p maps to screen M*p; src pixel q corresponds to parent point q+offset.
    # So screen = M*(q+offset) = M*q + M*offset. Inverse mapping screen->q:
    det = a * d - b * c
    if abs(det) < 1e-9:
        return
    ia, ib, ic, id_ = d / det, -b / det, -c / det, a / det
    ox, oy = offset
    e2 = e + a * ox + c * oy
    f2 = f + b * ox + d * oy
    # q = M^-1 * (screen - (e2,f2))
    coeffs = (ia, ic, ia * -e2 + ic * -f2, ib, id_, ib * -e2 + id_ * -f2)
    out = src.transform(
        dst.size, Image.Transform.AFFINE, coeffs, resample=Image.Resampling.BICUBIC
    )
    if alpha < 1.0:
        r, g, b_, a_ = out.split()
        a_ = a_.point(lambda v: int(v * alpha))
        out = Image.merge("RGBA", (r, g, b_, a_))
    dst.alpha_composite(out)


def render_frame(old_portrait, new_landscape, stage_w, stage_h, start_rot, end_rot, anim_type, f,
                 rotation_anim=None, alpha_anim=None, status_bar=120):
    """Render the composited frame at animation-time fraction f (0..1).

    old_portrait: screenshot after rotation, already transformed by the display's start matrix
    into the parent (new display) frame. new_landscape: new app layer, same parent frame.
    """
    out = Image.new("RGBA", new_landscape.size, (0, 0, 0, 255))
    # Parent frame size (current orientation)
    exit_a = RotateAnim(stage_w, stage_h, start_rot, end_rot, anim_type, 1, status_bar=status_bar)
    enter_a = RotateAnim(stage_w, stage_h, start_rot, end_rot, anim_type, 2, status_bar=status_bar)
    if rotation_anim is None:
        rotation_anim = SpringInterpolator(0.93, 0.36)
    if alpha_anim is None:
        alpha_anim = SpringInterpolator(0.95, 0.15)
    interp = rotation_anim.get_interpolation(f)
    exit_state = exit_a.apply(interp)
    enter_state = enter_a.apply(interp)
    # Enter layer (new app surface)
    ec_img, ec_off = crop_image(new_landscape, enter_state["clip"])
    if ec_img is not None:
        draw_transformed(out, ec_img, ec_off, anim_matrix(enter_state), 1.0)
    # Exit layer (old screen snapshot) on top
    xc_img, xc_off = crop_image(old_portrait, exit_state["clip"])
    if xc_img is not None:
        m_exit = mat_mul(forward_init_matrix(stage_w, stage_h, start_rot, end_rot), anim_matrix(exit_state))
        # AlphaAnimation(1 -> 0) with the spring interpolator. The alpha child runs on its own
        # 237 ms duration, so its normalized time is elapsed / 237, not the rotation fraction.
        elapsed_ms = f * rotation_anim.duration_ms
        alpha_pos = min(1.0, max(0.0, elapsed_ms / alpha_anim.duration_ms))
        alpha = min(1.0, max(0.0, 1.0 - alpha_anim.get_interpolation(alpha_pos)))
        draw_transformed(out, xc_img, xc_off, m_exit, alpha)
    return out.convert("RGB")


if __name__ == "__main__":
    rot = SpringInterpolator(0.93, 0.36)
    alpha = SpringInterpolator(0.95, 0.15)
    print("rotation spring", rot.duration_ms, rot.seconds)
    print("alpha spring", alpha.duration_ms, alpha.seconds)
    for t in [0, 0.05, 0.1, 0.2, 0.3, 0.5, 0.7, 1.0]:
        print("f", t, "-> rot", round(rot.get_interpolation(t), 4), "alpha", round(alpha.get_interpolation(t), 4))
    W, H = 1220, 2656
    for anim_type in range(1, 6):
        for layer_type in (1, 2):
            print(f"\n=== animType={anim_type} layerType={layer_type} 0->1 ===")
            a = RotateAnim(W, H, 0, 1, anim_type, layer_type, status_bar=120)
            for f in [0.0, 0.25, 0.5, 0.75, 1.0]:
                s = a.apply(f)
                print(f"f={f:.2f} rot={s['rotation']:.2f} tx={s['tx']:.1f} ty={s['ty']:.1f} s={s['sx']:.3f}/{s['sy']:.3f} clip={s['clip']}")
