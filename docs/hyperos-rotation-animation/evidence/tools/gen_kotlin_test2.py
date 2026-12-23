import os

src = open(r"D:\work\.toolchain\downloads\rot-research\test_cases.txt", encoding="utf-16").read().splitlines()

head = '''package com.aritxonly.rotanim.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RotationMathTest {
    @Test fun springDurationsAndSamplesMatchFramework() {
        val rot = SpringInterpolator(0.93f, 0.36f)
        val alpha = SpringInterpolator(0.95f, 0.15f)
        assertEquals(485, rot.durationMs)
        assertEquals(237, alpha.durationMs)
        val rotSamples = listOf(0.1f to 0.214229f, 0.25f to 0.652367f, 0.5f to 0.950313f, 0.75f to 0.996895f, 1f to 1f)
        for ((x, expected) in rotSamples) assertEquals(expected, rot.getInterpolation(x), 2e-4f)
        val alphaSamples = listOf(0.1f to 0.267736f, 0.25f to 0.730944f, 0.5f to 0.972574f, 0.75f to 0.998701f, 1f to 1f)
        for ((x, expected) in alphaSamples) assertEquals(expected, alpha.getInterpolation(x), 2e-4f)
    }

    @Test fun layerGeometryMatchesExtractedFrameworkMath() {
        val rot = SpringInterpolator(0.93f, 0.36f)
        for (c in GOLDEN) {
            val a = RotationLayerMath(1220, 2656, c.startRot, c.endRot, c.layerType)
            a.configure(c.type, 120, false)
            val s = a.compute(rot.getInterpolation(c.progress))
            assertEquals("rotation $c", c.rotation, s.rotation, 0.01f)
            assertEquals("tx $c", c.tx, s.tx, 0.08f)
            assertEquals("ty $c", c.ty, s.ty, 0.08f)
            assertEquals("sx $c", c.sx, s.scaleX, 1e-4f)
            assertEquals("sy $c", c.sy, s.scaleY, 1e-4f)
            assertTrue("clipL $c: ${s.clipLeft}", kotlin.math.abs(c.cl - s.clipLeft) <= 2)
            assertTrue("clipT $c: ${s.clipTop}", kotlin.math.abs(c.ct - s.clipTop) <= 2)
            assertTrue("clipR $c: ${s.clipRight}", kotlin.math.abs(c.cr - s.clipRight) <= 2)
            assertTrue("clipB $c: ${s.clipBottom}", kotlin.math.abs(c.cb - s.clipBottom) <= 2)
        }
    }

    private data class Golden(
        val startRot: Int, val endRot: Int, val type: Int, val layerType: Int, val progress: Float,
        val rotation: Float, val tx: Float, val ty: Float, val sx: Float, val sy: Float,
        val cl: Int, val ct: Int, val cr: Int, val cb: Int,
    )

    private companion object {
        val GOLDEN = listOf(
'''

out = [head]
for line in src:
    body = line.strip().removeprefix("RobotCase(").removesuffix("),").removesuffix(")")
    p = [x.strip() for x in body.split(",")]
    # [startRot, endRot, type, layer, progress, rot, tx, ty, sx, sy, cl, ct, cr, cb]
    out.append(
        f"            Golden({p[0]}, {p[1]}, {p[2]}, {p[3]}, {p[4]}f, {p[5]}f, {p[6]}f, {p[7]}f, "
        f"{p[8]}f, {p[9]}f, {p[10]}, {p[11]}, {p[12]}, {p[13]}),\n"
    )
out.append("        )\n    }\n}\n")

path = r"D:\work\bdFun\tools\rotanim-preview\app\src\test\java\com\aritxonly\rotanim\preview\RotationMathTest.kt"
os.makedirs(os.path.dirname(path), exist_ok=True)
open(path, "w", encoding="utf-8").write("".join(out))
print("wrote", path)
