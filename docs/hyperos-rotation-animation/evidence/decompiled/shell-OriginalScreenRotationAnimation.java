package com.android.wm.shell.common.transition;

import android.R;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.util.RotationUtils;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ClipRectAnimation;
import android.view.animation.Interpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.view.animation.Transformation;
import com.android.miui.airbnb.lottie.animation.content.PolystarContent$$ExternalSyntheticOutline0;
import com.android.wm.shell.common.transition.MiuiRotationAnimationUtils;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public class OriginalScreenRotationAnimation {
    private static final float SCALE_FACTOR = 0.94f;
    private static final String TAG = "OriginalScreenRotationAnimation";
    private int mAlphaDuration;
    private Context mContext;
    private boolean mEnableRotationAnimation;
    private int mFirstPhaseDuration;
    private Interpolator mFirstPhaseInterpolator;
    private int mLongDuration;
    private Interpolator mLongEaseInterpolator;
    private int mMiddleDuration;
    private Interpolator mMiddleEaseInterpolater;
    private int mMiuiScreenRotationMode;
    private int mScaleDelayTime;
    private int mScaleDuration;
    private float mScaleFactor;
    private int mScreenRotationDuration;
    private int mShortAlphaDuration;
    private int mShortDuration;
    private Interpolator mShortEaseInterpolater;
    private boolean mWithinApp;
    private Interpolator mSinEaseOutInterpolator = new MiuiRotationAnimationUtils.SineEaseOutInterpolater();
    private final Interpolator mQuartEaseOutInterpolator = new MiuiRotationAnimationUtils.EaseQuartOutInterpolator();
    private final Interpolator mSinEaseInOutInterpolator = new MiuiRotationAnimationUtils.EaseSineInOutInterpolator();
    private Interpolator mAlphaInterpolator = this.mSinEaseOutInterpolator;
    private Interpolator mShortAlphaInterpolator = new MiuiRotationAnimationUtils.SineEaseInInterpolater();

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class ScreenScaleAnimation extends Animation {
        private float mFinalScale;
        private int mFirstPhaseDuration;
        private Interpolator mLongEaseInterpolator;
        private float mMiddleScale;
        private float mPivotX;
        private int mPivotXType;
        private float mPivotXValue;
        private float mPivotY;
        private int mPivotYType;
        private float mPivotYValue;
        private int mScaleDelayTime;
        private int mSecPhaseDuration;
        private Interpolator mShortEaseInterpolator;
        private float mScale = 1.0f;
        private float mNextPhaseScale = 1.0f;
        private boolean isGetCurScale = true;
        private float mScaleBreakOffset = 0.0f;

        public ScreenScaleAnimation(float f, float f2, int i, float f3, int i2, float f4) {
            this.mMiddleScale = f;
            this.mFinalScale = f2;
            this.mPivotXValue = f3;
            this.mPivotXType = i;
            this.mPivotYValue = f4;
            this.mPivotYType = i2;
            initializePivotPoint();
        }

        private void initializePivotPoint() {
            if (this.mPivotXType == 0) {
                this.mPivotX = this.mPivotXValue;
            }
            if (this.mPivotYType == 0) {
                this.mPivotY = this.mPivotYValue;
            }
        }

        @Override // android.view.animation.Animation
        public void applyTransformation(float f, Transformation transformation) {
            float scaleFactor = getScaleFactor();
            if (this.mPivotX == 0.0f && this.mPivotY == 0.0f) {
                Matrix matrix = transformation.getMatrix();
                float f2 = this.mScale;
                matrix.setScale(f2, f2);
            } else {
                Matrix matrix2 = transformation.getMatrix();
                float f3 = this.mScale;
                matrix2.setScale(f3, f3, this.mPivotX * scaleFactor, scaleFactor * this.mPivotY);
            }
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long j, Transformation transformation) {
            long startOffset = getStartOffset();
            long duration = getDuration();
            float f = duration != 0 ? (j - (r4 + startOffset)) / duration : j < getStartTime() ? 0.0f : 1.0f;
            boolean fillAfter = getFillAfter();
            boolean fillBefore = getFillBefore();
            boolean isFillEnabled = isFillEnabled();
            if (!isFillEnabled) {
                f = Math.max(Math.min(f, 1.0f), 0.0f);
            }
            if ((f >= 0.0f || fillBefore) && (f <= 1.0f || fillAfter)) {
                if (isFillEnabled) {
                    f = Math.max(Math.min(f, 1.0f), 0.0f);
                }
                if (f <= this.mScaleBreakOffset) {
                    float interpolation = this.mShortEaseInterpolator.getInterpolation((f * ((int) duration)) / this.mFirstPhaseDuration);
                    float f2 = this.mFinalScale;
                    this.mScale = PolystarContent$$ExternalSyntheticOutline0.m(this.mMiddleScale, f2, interpolation, f2);
                } else {
                    if (this.isGetCurScale) {
                        this.mNextPhaseScale = this.mScale;
                        this.isGetCurScale = false;
                    }
                    Interpolator interpolator = this.mLongEaseInterpolator;
                    float f3 = f * ((int) duration);
                    int i = this.mSecPhaseDuration;
                    float interpolation2 = interpolator.getInterpolation((f3 / i) - ((this.mScaleDelayTime * 1.0f) / i));
                    float f4 = this.mNextPhaseScale;
                    this.mScale = PolystarContent$$ExternalSyntheticOutline0.m(this.mFinalScale, f4, interpolation2, f4);
                }
            }
            return super.getTransformation(j, transformation);
        }

        @Override // android.view.animation.Animation
        public void initialize(int i, int i2, int i3, int i4) {
            super.initialize(i, i2, i3, i4);
            this.mPivotX = resolveSize(this.mPivotXType, this.mPivotXValue, i, i3);
            this.mPivotY = resolveSize(this.mPivotYType, this.mPivotYValue, i2, i4);
        }

        public void setAnimationInterpolator(Interpolator interpolator, Interpolator interpolator2) {
            this.mLongEaseInterpolator = interpolator;
            this.mShortEaseInterpolator = interpolator2;
        }

        public void setFirstPhaseDuration(int i) {
            this.mFirstPhaseDuration = i;
        }

        public void setScaleBreakOffset(float f) {
            this.mScaleBreakOffset = f;
        }

        public void setScaleDelayTime(int i) {
            this.mScaleDelayTime = i;
        }

        public void setSecPhaseDuration(int i) {
            this.mSecPhaseDuration = i;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class ShotClipAnimation extends Animation {
        private int mCurHeight;
        private int mCurWidth;
        protected final Rect mFromRect;
        private float mFromScale;
        private Interpolator mInterpolator;
        private float mPivotX;
        private int mPivotXType;
        private float mPivotXValue;
        private float mPivotY;
        private int mPivotYType;
        private float mPivotYValue;
        private int mShotBottom;
        private int mShotLeft;
        private int mShotRight;
        private float mShotScale;
        private int mShotTop;
        protected final Rect mToRect;
        private float mToScale;

        public ShotClipAnimation(int i, int i2, float f, float f2, int i3, float f3, int i4, float f4, int i5, int i6, int i7, int i8, int i9, int i10, int i11, int i12) {
            this.mPivotXType = 0;
            this.mPivotYType = 0;
            this.mPivotXValue = 0.0f;
            this.mPivotYValue = 0.0f;
            this.mFromRect = new Rect(i5, i6, i7, i8);
            this.mToRect = new Rect(i9, i10, i11, i12);
            this.mFromScale = f;
            this.mToScale = f2;
            this.mPivotXValue = f3;
            this.mPivotXType = i3;
            this.mPivotYValue = f4;
            this.mPivotYType = i4;
            this.mCurWidth = i;
            this.mCurHeight = i2;
            initializePivotPoint();
        }

        private void initializePivotPoint() {
            if (this.mPivotXType == 0) {
                this.mPivotX = this.mPivotXValue;
            }
            if (this.mPivotYType == 0) {
                this.mPivotY = this.mPivotYValue;
            }
        }

        @Override // android.view.animation.Animation
        public void applyTransformation(float f, Transformation transformation) {
            float scaleFactor = getScaleFactor();
            transformation.setClipRect(this.mShotLeft, this.mShotTop, this.mShotRight, this.mShotBottom);
            if (this.mPivotX == 0.0f && this.mPivotY == 0.0f) {
                Matrix matrix = transformation.getMatrix();
                float f2 = this.mShotScale;
                matrix.setScale(f2, f2);
            } else {
                Matrix matrix2 = transformation.getMatrix();
                float f3 = this.mShotScale;
                matrix2.setScale(f3, f3, this.mPivotX * scaleFactor, scaleFactor * this.mPivotY);
            }
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long j, Transformation transformation) {
            long startOffset = getStartOffset();
            long duration = getDuration();
            float f = duration != 0 ? (j - (r4 + startOffset)) / duration : j < getStartTime() ? 0.0f : 1.0f;
            boolean fillAfter = getFillAfter();
            boolean fillBefore = getFillBefore();
            boolean isFillEnabled = isFillEnabled();
            if (!isFillEnabled) {
                f = Math.max(Math.min(f, 1.0f), 0.0f);
            }
            if ((f >= 0.0f || fillBefore) && (f <= 1.0f || fillAfter)) {
                if (isFillEnabled) {
                    f = Math.max(Math.min(f, 1.0f), 0.0f);
                }
                float interpolation = this.mInterpolator.getInterpolation(f);
                int min = Math.min(this.mCurWidth, this.mCurHeight);
                float f2 = this.mToScale;
                float m = PolystarContent$$ExternalSyntheticOutline0.m(this.mFromScale, f2, interpolation, f2);
                Rect rect = this.mToRect;
                int i = rect.left;
                Rect rect2 = this.mFromRect;
                int i2 = i + ((int) ((rect2.left - i) * interpolation));
                int i3 = rect.top + ((int) ((rect2.top - r6) * interpolation));
                int i4 = rect.right + ((int) ((rect2.right - r7) * interpolation));
                int i5 = rect.bottom + ((int) ((rect2.bottom - r3) * interpolation));
                int i6 = this.mCurWidth;
                int i7 = this.mCurHeight;
                float f3 = min;
                float f4 = ((i6 > i7 ? i4 - i2 : i5 - i3) * m) / (1.0f * f3);
                this.mShotScale = f4;
                int i8 = (int) ((m * f3) / f4);
                if (i6 > i7) {
                    this.mShotLeft = (i6 - i8) / 2;
                    this.mShotTop = 0;
                    this.mShotRight = (i6 + i8) / 2;
                    this.mShotBottom = i7;
                } else {
                    this.mShotLeft = 0;
                    this.mShotTop = (i7 - i8) / 2;
                    this.mShotRight = i6;
                    this.mShotBottom = (i7 + i8) / 2;
                }
            }
            return super.getTransformation(j, transformation);
        }

        @Override // android.view.animation.Animation
        public void initialize(int i, int i2, int i3, int i4) {
            super.initialize(i, i2, i3, i4);
            this.mPivotX = resolveSize(this.mPivotXType, this.mPivotXValue, i, i3);
            this.mPivotY = resolveSize(this.mPivotYType, this.mPivotYValue, i2, i4);
        }

        @Override // android.view.animation.Animation
        public void setInterpolator(Interpolator interpolator) {
            this.mInterpolator = interpolator;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class TmpValues {
        final Transformation transformation = new Transformation();
        final float[] floats = new float[9];
    }

    public OriginalScreenRotationAnimation(Context context) {
        this.mContext = context;
        this.mMiuiScreenRotationMode = context.getResources().getInteger(R.integer.config_autoBrightnessShortTermModelTimeout);
        this.mLongEaseInterpolator = new MiuiRotationAnimationUtils.PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.controls_thumbnail_image_max_height));
        this.mMiddleEaseInterpolater = new MiuiRotationAnimationUtils.PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.controls_thumbnail_image_max_width));
        this.mShortEaseInterpolater = new MiuiRotationAnimationUtils.PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.conversation_avatar_size));
        this.mFirstPhaseInterpolator = this.mMiuiScreenRotationMode == 2 ? this.mSinEaseOutInterpolator : this.mShortEaseInterpolater;
        this.mLongDuration = this.mContext.getResources().getInteger(R.integer.config_autoBrightnessDarkeningLightDebounce);
        this.mMiddleDuration = this.mContext.getResources().getInteger(R.integer.config_autoBrightnessLightSensorRate);
        this.mShortDuration = this.mContext.getResources().getInteger(R.integer.config_backgroundUserScheduledStopTimeSecs);
        this.mScaleDuration = this.mContext.getResources().getInteger(R.integer.config_autoGroupAtCount);
        this.mScaleDelayTime = this.mContext.getResources().getInteger(R.integer.config_autoPowerModeAnyMotionSensor);
        this.mAlphaDuration = this.mContext.getResources().getInteger(R.integer.config_autoBrightnessBrighteningLightDebounce);
        this.mShortAlphaDuration = this.mContext.getResources().getInteger(R.integer.config_autoPowerModeThresholdAngle);
        this.mFirstPhaseDuration = this.mMiuiScreenRotationMode == 2 ? this.mScaleDuration : this.mShortDuration;
        this.mScaleFactor = this.mContext.getResources().getFloat(R.dimen.conversation_avatar_size_group_expanded);
        this.mScreenRotationDuration = this.mScaleDelayTime + this.mLongDuration;
        this.mEnableRotationAnimation = this.mContext.getResources().getBoolean(R.bool.config_hotspotNetworksEnabledForService);
    }

    public Animation createRotationEnterAnimation(int i, int i2, int i3, int i4) {
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.setHasRoundedCorners(true);
        int i5 = i2;
        int i6 = i;
        float f = i5 / i6;
        int deltaRotation = RotationUtils.deltaRotation(i3, i4);
        if (i4 != 1 && i4 != 3) {
            i6 = i5;
            i5 = i6;
        }
        RotateAnimation rotateAnimation = new RotateAnimation(deltaRotation == 3 ? 90.0f : -90.0f, 0.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mMiddleEaseInterpolater);
        rotateAnimation.setDuration(this.mMiddleDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(rotateAnimation);
        float f2 = i5;
        float f3 = i6;
        float f4 = f3 / f;
        float f5 = f2 / f;
        Animation clipRectAnimation = new ClipRectAnimation(((int) (f2 - f4)) / 2, ((int) (f3 - f5)) / 2, ((int) (f2 + f4)) / 2, ((int) (f3 + f5)) / 2, 0, 0, i5, i6);
        clipRectAnimation.setInterpolator(this.mShortEaseInterpolater);
        clipRectAnimation.setDuration(this.mShortDuration);
        clipRectAnimation.setFillAfter(true);
        clipRectAnimation.setFillBefore(true);
        clipRectAnimation.setFillEnabled(true);
        animationSet.addAnimation(clipRectAnimation);
        ScaleAnimation scaleAnimation = new ScaleAnimation(f, 1.0f, f, 1.0f, 1, 0.5f, 1, 0.5f);
        scaleAnimation.setInterpolator(this.mShortEaseInterpolater);
        scaleAnimation.setDuration(this.mShortDuration);
        scaleAnimation.setFillAfter(false);
        scaleAnimation.setFillBefore(false);
        scaleAnimation.setFillEnabled(true);
        animationSet.addAnimation(scaleAnimation);
        ScreenScaleAnimation screenScaleAnimation = new ScreenScaleAnimation(this.mScaleFactor, 1.0f, 1, 0.5f, 1, 0.5f);
        screenScaleAnimation.setDuration(this.mScreenRotationDuration);
        screenScaleAnimation.setFirstPhaseDuration(this.mFirstPhaseDuration);
        screenScaleAnimation.setSecPhaseDuration(this.mLongDuration);
        screenScaleAnimation.setAnimationInterpolator(this.mLongEaseInterpolator, this.mFirstPhaseInterpolator);
        screenScaleAnimation.setScaleBreakOffset((this.mScaleDelayTime * 1.0f) / this.mScreenRotationDuration);
        screenScaleAnimation.setScaleDelayTime(this.mScaleDelayTime);
        screenScaleAnimation.setFillAfter(true);
        screenScaleAnimation.setFillBefore(true);
        screenScaleAnimation.setFillEnabled(true);
        animationSet.addAnimation(screenScaleAnimation);
        return animationSet;
    }

    public Animation createRotationExitAnimation(int i, int i2, int i3, int i4) {
        int i5;
        int i6;
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.setHasRoundedCorners(true);
        float f = i2 / i;
        int deltaRotation = RotationUtils.deltaRotation(i3, i4);
        if (i4 == 1 || i4 == 3) {
            if (this.mMiuiScreenRotationMode == 2) {
                this.mAlphaDuration = this.mScaleDuration;
            }
            i5 = i2;
            i6 = i;
        } else {
            if (this.mMiuiScreenRotationMode == 2) {
                this.mAlphaInterpolator = this.mShortAlphaInterpolator;
                this.mAlphaDuration = this.mShortAlphaDuration;
            }
            i6 = i2;
            i5 = i;
        }
        RotateAnimation rotateAnimation = new RotateAnimation(0.0f, deltaRotation == 1 ? 90.0f : -90.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mMiddleEaseInterpolater);
        rotateAnimation.setDuration(this.mMiddleDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(rotateAnimation);
        AlphaAnimation alphaAnimation = new AlphaAnimation(1.0f, 0.0f);
        alphaAnimation.setInterpolator(this.mAlphaInterpolator);
        alphaAnimation.setDuration(this.mAlphaDuration);
        alphaAnimation.setFillAfter(true);
        alphaAnimation.setFillBefore(true);
        alphaAnimation.setFillEnabled(true);
        animationSet.addAnimation(alphaAnimation);
        float f2 = i5;
        float f3 = i6;
        float f4 = f3 / f;
        float f5 = f2 / f;
        ShotClipAnimation shotClipAnimation = new ShotClipAnimation(i5, i6, 1.0f, f, 1, 0.5f, 1, 0.5f, 0, 0, i5, i6, ((int) (f2 - f4)) / 2, ((int) (f3 - f5)) / 2, ((int) (f2 + f4)) / 2, ((int) (f3 + f5)) / 2);
        shotClipAnimation.setDuration(this.mShortDuration);
        shotClipAnimation.setInterpolator(this.mShortEaseInterpolater);
        shotClipAnimation.setFillAfter(true);
        shotClipAnimation.setFillBefore(false);
        shotClipAnimation.setFillEnabled(true);
        animationSet.addAnimation(shotClipAnimation);
        ScreenScaleAnimation screenScaleAnimation = new ScreenScaleAnimation(this.mScaleFactor, 1.0f, 1, 0.5f, 1, 0.5f);
        screenScaleAnimation.setDuration(this.mScreenRotationDuration);
        screenScaleAnimation.setFirstPhaseDuration(this.mFirstPhaseDuration);
        screenScaleAnimation.setSecPhaseDuration(this.mLongDuration);
        screenScaleAnimation.setAnimationInterpolator(this.mLongEaseInterpolator, this.mFirstPhaseInterpolator);
        screenScaleAnimation.setScaleBreakOffset((this.mScaleDelayTime * 1.0f) / this.mScreenRotationDuration);
        screenScaleAnimation.setScaleDelayTime(this.mScaleDelayTime);
        screenScaleAnimation.setFillAfter(true);
        screenScaleAnimation.setFillBefore(true);
        screenScaleAnimation.setFillEnabled(true);
        animationSet.addAnimation(screenScaleAnimation);
        return animationSet;
    }

    public int getScreenRotationAnimationMode() {
        return this.mMiuiScreenRotationMode;
    }

    public Animation loadEnterAnimation(int i, int i2, int i3, int i4) {
        return createRotationEnterAnimation(i, i2, i3, i4);
    }

    public Animation loadExitAnimation(int i, int i2, int i3, int i4) {
        return createRotationExitAnimation(i, i2, i3, i4);
    }
}
