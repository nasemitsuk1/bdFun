package android.view.animation;

import android.animation.TimeInterpolator;
import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;

/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\miui-framework\classes.dex */
public class SpringInterpolator extends BaseInterpolator implements TimeInterpolator {
    private static final String APP_RES = "http://schemas.android.com/apk/res-auto";
    private float acceleration;
    private final double animThreshold;
    private float dampingRatio;
    private long duration;
    private long fakeDuration;
    private double g;
    private float inputScale;
    private float mass;
    private double omega;
    private double p;
    private double q;
    private float response;
    private SpringSolution solution;
    private final double threshold;
    private float velocity;
    private double xStar;
    private double zeta;

    public SpringInterpolator() {
        this(0.85f, 0.3f);
    }

    public SpringInterpolator(Context context, AttributeSet attrs) {
        this(context.getResources(), context.getTheme(), attrs);
    }

    public SpringInterpolator(Resources res, Resources.Theme theme, AttributeSet attrs) {
        this.threshold = 1.0E-6d;
        this.animThreshold = 5.0E-4d;
        this.fakeDuration = 1000L;
        this.duration = 1000L;
        this.inputScale = 1.0f;
        this.velocity = 0.0f;
        this.dampingRatio = attrs.getAttributeFloatValue(APP_RES, "springDamping", 0.85f);
        this.response = attrs.getAttributeFloatValue(APP_RES, "springResponse", 0.3f);
        this.mass = attrs.getAttributeFloatValue(APP_RES, "springMass", 1.0f);
        this.acceleration = attrs.getAttributeFloatValue(APP_RES, "springAccelerate", 0.0f);
        updateParameters();
    }

    public SpringInterpolator(float damping, float response) {
        this(damping, response, 1.0f);
    }

    public SpringInterpolator(float damping, float response, float mass) {
        this(damping, response, mass, 0.0f);
    }

    public SpringInterpolator(float damping, float response, float mass, float acceleration) {
        this.threshold = 1.0E-6d;
        this.animThreshold = 5.0E-4d;
        this.fakeDuration = 1000L;
        this.duration = 1000L;
        this.inputScale = 1.0f;
        this.velocity = 0.0f;
        this.dampingRatio = damping;
        this.response = response;
        this.mass = mass;
        this.acceleration = acceleration;
        updateParameters();
    }

    @Override // android.animation.TimeInterpolator
    public float getInterpolation(float input) {
        if (input == 1.0f) {
            return 1.0f;
        }
        float originOutput = this.inputScale * input;
        float output = (float) this.solution.x(originOutput);
        this.velocity = (float) this.solution.dX(originOutput);
        return output;
    }

    public float getDamping() {
        return this.dampingRatio;
    }

    public float getResponse() {
        return this.response;
    }

    public SpringInterpolator setDampingAndResponse(float damping, float response) {
        this.dampingRatio = damping;
        this.response = response;
        updateParameters();
        return this;
    }

    public SpringInterpolator setResponse(float response) {
        this.response = response;
        updateParameters();
        return this;
    }

    public SpringInterpolator setDamping(float damping) {
        this.dampingRatio = damping;
        updateParameters();
        return this;
    }

    public SpringInterpolator setMass(float mass) {
        this.mass = mass;
        updateParameters();
        return this;
    }

    public SpringInterpolator setAcceleration(float acceleration) {
        this.acceleration = acceleration;
        updateParameters();
        return this;
    }

    public SpringInterpolator setFakeDuration(long duration) {
        this.fakeDuration = duration;
        updateParameters();
        this.inputScale = this.fakeDuration / 1000.0f;
        return this;
    }

    public long getDuration() {
        return this.duration;
    }

    private void updateParameters() {
        this.zeta = this.dampingRatio;
        this.omega = 6.283185307179586d / this.response;
        double k = this.omega * this.omega * this.mass;
        double c = this.zeta * 2.0d * this.omega * this.mass;
        this.p = c / this.mass;
        this.q = k / this.mass;
        this.g = this.acceleration;
        this.xStar = ((-this.g) / this.q) + 1.0d;
        double delta = (this.p * this.p) - (this.q * 4.0d);
        double deltaX = 0.0d - this.xStar;
        if (delta > 0.0d) {
            this.solution = new OverDampingSolution(delta, deltaX, this.p, this.velocity, this.xStar);
        } else if (delta == 0.0d) {
            this.solution = new CriticalDampingSolution(delta, deltaX, this.p, this.velocity, this.xStar);
        } else {
            this.solution = new UnderDampingSolution(delta, deltaX, this.p, this.velocity, this.xStar);
        }
        this.duration = (long) (solveDuration() * 1000.0d);
        this.inputScale = this.duration / 1000.0f;
    }

    private double solveDuration() {
        if (this.g != 0.0d) {
            double e0 = this.solution.solve(0.0d, this.q, this.g, this.xStar);
            double eStop = this.q * this.xStar * this.xStar;
            double eTh = (e0 - eStop) * 1.0E-6d;
            double tl = 0.0d;
            double tr = 1.0d;
            double e = this.solution.solve(1.0d, this.q, this.g, this.xStar);
            while (e > eStop + eTh) {
                tl = tr;
                double tr2 = tr + 1.0d;
                SpringSolution springSolution = this.solution;
                double d = this.q;
                double d2 = this.g;
                double e2 = this.xStar;
                e = springSolution.solve(tr2, d, d2, e2);
                tr = tr2;
            }
            do {
                double e3 = tl + tr;
                double tm = e3 / 2.0d;
                double em = this.solution.solve(tm, this.q, this.g, this.xStar);
                if (em > eStop + eTh) {
                    tl = tm;
                } else {
                    double tl2 = eStop - eTh;
                    if (em < tl2) {
                        tr = tm;
                    } else {
                        tr = tm;
                    }
                }
            } while (tr - tl >= 1.0E-6d);
            return tr;
        }
        float tr3 = 0.0f;
        double x = 0.0d;
        while (Math.abs(x - 1.0d) > 5.0E-4d) {
            tr3 += 0.001f;
            x = this.solution.x(tr3);
            double dx = this.solution.dX(tr3);
            if (Math.abs(x - 1.0d) <= 5.0E-4d && dx <= 5.0E-4d) {
                break;
            }
        }
        return tr3;
    }

    static abstract class SpringSolution {
        abstract double dX(float f);

        abstract double x(float f);

        SpringSolution() {
        }

        double solve(double time, double q, double g, double xStar) {
            double x = x((float) time);
            double v = dX((float) time);
            return (((q * x) * x) + (v * v)) - ((2.0d * g) * (x - xStar));
        }
    }

    static class OverDampingSolution extends SpringSolution {
        private final double c1;
        private final double c2;
        private final double r1;
        private final double r2;
        private final double xStar;

        OverDampingSolution(double delta, double deltaX, double p, double velocity, double xStar) {
            double deltaRoot = Math.sqrt(delta);
            this.r1 = (deltaRoot - p) / 2.0d;
            this.r2 = ((-deltaRoot) - p) / 2.0d;
            this.c1 = (velocity - (this.r2 * deltaX)) / deltaRoot;
            this.c2 = (-(velocity - (this.r1 * deltaX))) / deltaRoot;
            this.xStar = xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double x(float time) {
            return (this.c1 * Math.exp(this.r1 * time)) + (this.c2 * Math.exp(this.r2 * time)) + this.xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double dX(float time) {
            return (this.c1 * this.r1 * Math.exp(this.r1 * time)) + (this.c2 * this.r2 * Math.exp(this.r2 * time));
        }
    }

    static class CriticalDampingSolution extends SpringSolution {
        private final double c1;
        private final double c2;
        private final double r;
        private final double xStar;

        CriticalDampingSolution(double delta, double deltaX, double p, double velocity, double xStar) {
            this.r = (-p) / 2.0d;
            this.c1 = deltaX;
            this.c2 = velocity - (this.r * deltaX);
            this.xStar = xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double x(float time) {
            return ((this.c1 + (this.c2 * time)) * Math.exp(this.r * time)) + this.xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double dX(float time) {
            return ((this.c1 * this.r) + (this.c2 * ((this.r * time) + 1.0d))) * Math.exp(this.r * time);
        }
    }

    static class UnderDampingSolution extends SpringSolution {
        private final double alpha;
        private final double beta;
        private final double c1;
        private final double c2;
        private final double xStar;

        UnderDampingSolution(double delta, double deltaX, double p, double velocity, double xStar) {
            this.alpha = (-p) / 2.0d;
            this.beta = Math.sqrt(-delta) / 2.0d;
            this.c1 = deltaX;
            this.c2 = (velocity - (this.alpha * deltaX)) / this.beta;
            this.xStar = xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double x(float time) {
            return (Math.exp(this.alpha * time) * ((this.c1 * Math.cos(this.beta * time)) + (this.c2 * Math.sin(this.beta * time)))) + this.xStar;
        }

        @Override // android.view.animation.SpringInterpolator.SpringSolution
        double dX(float time) {
            return Math.exp(this.alpha * time) * ((((this.c1 * this.alpha) + (this.c2 * this.beta)) * Math.cos(this.beta * time)) + (((this.c2 * this.alpha) - (this.c1 * this.beta)) * Math.sin(this.beta * time)));
        }
    }
}
