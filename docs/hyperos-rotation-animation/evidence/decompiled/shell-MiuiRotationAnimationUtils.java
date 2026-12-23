package com.android.wm.shell.common.transition;

import android.view.animation.Interpolator;
import miui.os.Build;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public class MiuiRotationAnimationUtils {
    private static final int DEVICE_HIGH_END = 3;
    private static final int DEVICE_LOW_END = 1;
    private static final int DEVICE_MIDDLE_END = 2;
    private static final int HIGH_ROTATION_ANIMATION_DURATION = 500;
    private static final int LOW_ROTATION_ANIMATION_DURATION = 300;
    private static final int MIDDLE_ROTATION_ANIMATION_DURATION = 500;
    private static final String TAG = "MiuiRotationAnimationUtil";

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public class EaseQuartOutInterpolator implements Interpolator {
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float f) {
            float f2 = f - 1.0f;
            return 1.0f - (((f2 * f2) * f2) * f2);
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public class EaseSineInOutInterpolator implements Interpolator {
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float f) {
            return (((float) Math.cos((f * 3.141592653589793d) / 1.0d)) - 1.0f) * (-0.5f);
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public class PhysicBasedInterpolator implements Interpolator {
        private float c;
        private float c2;
        private float k;
        private float r;
        private float w;
        private float mInitial = -1.0f;
        private float m = 1.0f;
        private float c1 = -1.0f;

        /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
        public final class Builder {
            private float mDamping = 0.95f;
            private float mResponse = 0.6f;

            public PhysicBasedInterpolator build() {
                return new PhysicBasedInterpolator(this.mDamping, this.mResponse);
            }

            public Builder setDamping(float f) {
                this.mDamping = f;
                return this;
            }

            public Builder setResponse(float f) {
                this.mResponse = f;
                return this;
            }
        }

        public PhysicBasedInterpolator(float f, float f2) {
            double d = f2;
            double pow = Math.pow(6.283185307179586d / d, 2.0d);
            float f3 = this.m;
            this.k = (float) (pow * f3);
            this.c = (float) (((f * 12.566370614359172d) * f3) / d);
            float sqrt = (float) Math.sqrt(((f3 * 4.0f) * r2) - (r8 * r8));
            float f4 = this.m;
            float f5 = sqrt / (f4 * 2.0f);
            this.w = f5;
            float f6 = -((this.c / 2.0f) * f4);
            this.r = f6;
            this.c2 = (0.0f - (f6 * this.mInitial)) / f5;
        }

        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float f) {
            return (float) ((((Math.sin(this.w * f) * this.c2) + (Math.cos(this.w * f) * this.c1)) * Math.pow(2.718281828459045d, this.r * f)) + 1.0d);
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public class SineEaseInInterpolater implements Interpolator {
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float f) {
            return (-((float) Math.cos(f * 1.5707963267948966d))) + 1.0f;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public class SineEaseOutInterpolater implements Interpolator {
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float f) {
            return (float) Math.sin(f * 1.5707963267948966d);
        }
    }

    public static int getRotationDuration() {
        if (Build.IS_MIUI_LITE_VERSION || Build.getDeviceLevelForAnimation() == 1) {
            return LOW_ROTATION_ANIMATION_DURATION;
        }
        return 500;
    }
}
