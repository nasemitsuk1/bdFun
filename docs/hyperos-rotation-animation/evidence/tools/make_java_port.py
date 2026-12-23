import re
import os

BASE = r"D:\work\.toolchain\downloads\rot-research"
src = open(os.path.join(BASE, "decompiled", "ScreenRotationAnimationImpl.java"), encoding="utf-8").read()
lines = src.splitlines()


def find_class(line_prefix, start=0):
    for i in range(start, len(lines)):
        if lines[i].strip().startswith(line_prefix):
            return i
    raise RuntimeError(line_prefix)


# Nested helper classes (MovieClip, RedBounds)
mc_start = find_class("class MovieClip")
rb_start = find_class("class RedBounds", mc_start)
mc_block = "\n".join(lines[mc_start:rb_start]).strip()
rb_depth = 0
rb_end = None
for i in range(rb_start, len(lines)):
    rb_depth += lines[i].count("{") - lines[i].count("}")
    if rb_depth == 0:
        rb_end = i
        break
assert rb_end is not None
rb_block = "\n".join(lines[rb_start:rb_end + 1]).strip()
mc_block = mc_block.replace("class MovieClip", "public static class MovieClip", 1)
rb_block = rb_block.replace("class RedBounds", "public static class RedBounds", 1)

# The main animation inner class
anim_start = find_class("class ScreenRotationRotateAnimation")
depth = 0
anim_end = None
for i in range(anim_start, len(lines)):
    depth += lines[i].count("{") - lines[i].count("}")
    if depth == 0:
        anim_end = i
        break
assert anim_end is not None
# anim_end currently points at the closing brace of ScreenRotationRotateAnimation
anim_block = "\n".join(lines[anim_start:anim_end + 1]).strip()
anim_block = anim_block.replace("class ScreenRotationRotateAnimation extends Animation",
                                "public class PortScreenRotationRotateAnimation extends Animation", 1)
anim_block = anim_block.replace("public ScreenRotationRotateAnimation(", "public PortScreenRotationRotateAnimation(")
# fix inner nested class declarations
anim_block = anim_block.replace("MovieClip red = new MovieClip();", "public MovieClip red = new MovieClip();")
anim_block = anim_block.replace("MovieClip finalred = new MovieClip();", "public MovieClip finalred = new MovieClip();")
anim_block = anim_block.replace("private RedBounds verRed = new RedBounds();", "public RedBounds verRed = new RedBounds();")
anim_block = anim_block.replace("private RedBounds horRed = new RedBounds();", "public RedBounds horRed = new RedBounds();")
anim_block = anim_block.replace("RotationUtils.deltaRotation(", "deltaRotation(")
anim_block = anim_block.replace("(this.mStageH - r6)", "(this.mStageH - this.mStatusBarHeight)")
anim_block = anim_block.replace('Slog.d("PortRotationAnim", "verRed = " + this.verRed + "horRed = " + this.horRed);', "// debug log removed")
# Remove inner-outer references if any
anim_block = anim_block.replace("ScreenRotationAnimationImpl.TAG", '"PortRotationAnim"')
# Replace helper call
anim_block = anim_block.replace(
    "return PolystarContent$$ExternalSyntheticOutline0.m(f3, f2, f, f2);",
    "return f2 + ((f3 - f2) * f);",
)
# Make several methods/fields accessible for debugging/diagnostics
anim_block = anim_block.replace("public PointF calPoint", "public PointF calPoint")
# Rename the secondary overloads to avoid constructor confusion? Keep names as original.

header = """package com.aritxonly.rotanim.preview;

import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.Rect;
import android.view.animation.Animation;
import android.view.animation.Interpolator;
import android.view.animation.Transformation;

/**
 * Faithful port of com.android.wm.shell.common.transition.ScreenRotationAnimationImpl$ScreenRotationRotateAnimation
 * from HyperOS 4.0.8 (Xiaomi 17 / pudding, Android 17, CP2A.260605.016).
 * Only dependencies on hidden MIUI classes were replaced by local equivalents.
 */
public class PortScreenRotationRotateAnimation extends Animation {
"""

footer = """
    /** android.util.RotationUtils.deltaRotation replacement */
    private static int deltaRotation(int from, int to) {
        return (to - from) & 3;
    }
}
"""

# The extracted block already begins with "public class Port..." and includes class body braces.
# We need to wrap helpers inside the same class, so strip its header line and trailing brace.
anim_lines = anim_block.splitlines()
assert anim_lines[0].startswith("public class PortScreenRotationRotateAnimation")
body = "\n".join(anim_lines[1:])
assert body.rstrip().endswith("}")
body = body.rstrip()[:-1]

out = header + mc_block + "\n\n" + rb_block + "\n\n" + body + "\n" + footer
out_path = os.path.join(BASE, "java-port", "PortScreenRotationRotateAnimation.java")
os.makedirs(os.path.dirname(out_path), exist_ok=True)
with open(out_path, "w", encoding="utf-8") as f:
    f.write(out)
print("wrote", out_path, len(out))
# sanity: unresolved references
for needle in ["ScreenRotationAnimationImpl", "PolystarContent", "RotationUtils", "MiuiStub"]:
    if needle in out:
        print("WARNING leftover", needle)
