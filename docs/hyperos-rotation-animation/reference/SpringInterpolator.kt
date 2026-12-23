package com.aritxonly.rotanim.preview

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin port of HyperOS 4.0.8 `android.view.animation.SpringInterpolator`
 * (defined in /system_ext/framework/miui-framework.jar), specialised for mass = 1
 * and acceleration = 0, which is how the rotation animation uses it.
 *
 * Unlike the framework class this one does NOT implement android.view.animation.Interpolator;
 * that keeps the math testable on a plain JVM. The caller simply invokes getInterpolation().
 */
class SpringInterpolator(
    val damping: Float,
    val response: Float,
) {
    /** Duration in milliseconds, as computed by the original class. */
    val durationMs: Int

    private val alpha: Double
    private val beta: Double
    private val c1: Double
    private val c2: Double
    private val inputScale: Float

    init {
        require(damping > 0f && damping < 1f) { "Only the under-damped case is needed by this app" }
        require(response > 0f)
        val zeta = damping.toDouble()
        val omega = 2.0 * Math.PI / response.toDouble()
        val mass = 1.0
        val k = omega * omega * mass
        val c = zeta * 2.0 * omega * mass
        val p = c / mass
        val q = k / mass
        val xStar = 1.0
        val delta = p * p - 4.0 * q
        require(delta < 0.0) { "Expected under-damped spring" }
        alpha = -p / 2.0
        beta = sqrt(-delta) / 2.0
        c1 = -xStar
        c2 = (0.0 - alpha * -xStar) / beta

        // solveDuration(), g == 0 branch
        var tr = 0f
        while (true) {
            tr += 0.001f
            val x = x(tr)
            val dx = dX(tr)
            if (abs(x - 1.0) <= 5.0e-4 && dx <= 5.0e-4) break
        }
        val duration = (tr * 1000.0).toLong()
        durationMs = duration.toInt()
        inputScale = duration.toFloat() / 1000f
    }

    private fun x(t: Float): Double {
        return exp(alpha * t) * (c1 * cos(beta * t) + c2 * sin(beta * t)) + 1.0
    }

    private fun dX(t: Float): Double {
        return exp(alpha * t) * (
            (c1 * alpha + c2 * beta) * cos(beta * t) +
                (c2 * alpha - c1 * beta) * sin(beta * t)
            )
    }

    /** Original: if input == 1 return 1; else evaluate the damped spring at input * duration. */
    fun getInterpolation(input: Float): Float {
        if (input == 1f) return 1f
        return x(inputScale * input).toFloat()
    }
}
