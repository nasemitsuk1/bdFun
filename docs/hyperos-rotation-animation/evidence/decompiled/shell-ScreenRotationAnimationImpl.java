package com.android.wm.shell.common.transition;

import android.R;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.Rect;
import android.util.RotationUtils;
import android.util.Slog;
import android.view.Display;
import android.view.RoundedCorner;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.Interpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.view.animation.SpringInterpolator;
import android.view.animation.Transformation;
import android.window.TransitionInfo;
import com.android.internal.policy.SystemBarUtils;
import com.android.miui.airbnb.lottie.animation.content.PolystarContent$$ExternalSyntheticOutline0;
import com.android.wm.shell.common.transition.MiuiRotationAnimationUtils;
import com.android.wm.shell.common.transition.ScreenRotationAnimationStub;
import com.miui.base.MiuiStubRegistry;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public class ScreenRotationAnimationImpl implements ScreenRotationAnimationStub {
    private static final int ANIMATION_MODE_INVALID = -1;
    private static final int ANIMATION_TYPE_CENTER = 4;
    private static final int ANIMATION_TYPE_CENTER_TOP_VIDEO = 2;
    private static final int ANIMATION_TYPE_CENTER_VIDEO = 3;
    private static final int ANIMATION_TYPE_DEFAULT = 0;
    private static final int ANIMATION_TYPE_TOP_VIDEO = 1;
    private static final int ANIMATION_TYPE_UI = 5;
    private static final int CORNER_RADII_LENGTH = 8;
    private static final float SCALE_FACTOR = 0.94f;
    private static final String TAG = "ScreenRotationAnimationImpl";
    public static final int TYPE_APP = 2;
    public static final int TYPE_BACKGROUND = 3;
    public static final int TYPE_SCREEN_SHOT = 1;
    private SpringInterpolator mAlphaInterpolator;
    private int mAnimationType;
    private Context mContext;
    private boolean mIsLetterboxedForDisplayCutout;
    private boolean mIsMultiWindowMode;
    private int mMiuiScreenRotationMode;
    private boolean mNeedBackColorLayer;
    private OriginalScreenRotationAnimation mOriginalScreenRotationAnimation;
    private SpringInterpolator mRotationInterpolator;
    private int mStatusBarHeight;
    private boolean mWithinApp;
    private boolean mHasMultiCornerRadius = false;
    private float[] mRadii0 = null;
    private float[] mRadii90 = null;
    private float[] mRadii180 = null;
    private float[] mRadii270 = null;
    private Interpolator mSinEaseOutInterpolator = new MiuiRotationAnimationUtils.SineEaseOutInterpolater();
    private final Interpolator mQuartEaseOutInterpolator = new MiuiRotationAnimationUtils.EaseQuartOutInterpolator();
    private final Interpolator mSinEaseInOutInterpolator = new MiuiRotationAnimationUtils.EaseSineInOutInterpolator();
    private float mRotationAnimDamping = 0.93f;
    private float mRotationAnimResponse = 0.36f;
    private float mAlphaAnimDamping = 0.95f;
    private float mAlphaAnimResponse = 0.15f;
    private Rect mStartRedBounds = new Rect();
    private int mStartWindowMode = 0;
    private int mEndWindowMode = 0;

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class CornerRadiusAnimation extends Animation implements ScreenRotationAnimationStub.CornerRadiiProvider {
        private float[] mCurrentRadii;
        private int mCurrentRotation;
        private float[] mEndRadii;
        private int mOriginRotation;
        private float[] mStartRadii;
        private int mType;

        public CornerRadiusAnimation(int i, int i2, int i3) {
            this.mOriginRotation = i;
            this.mCurrentRotation = i2;
            this.mType = i3;
            this.mStartRadii = getRadiiForRotation(i);
            this.mEndRadii = getRadiiForRotation(i2);
            if (i3 == 1) {
                int deltaRotation = RotationUtils.deltaRotation(i, i2);
                this.mStartRadii = rotateRadiiArray(this.mStartRadii, deltaRotation);
                this.mEndRadii = rotateRadiiArray(this.mEndRadii, deltaRotation);
            }
            float[] fArr = new float[8];
            this.mCurrentRadii = fArr;
            System.arraycopy(this.mStartRadii, 0, fArr, 0, 8);
        }

        private float[] getRadiiForRotation(int i) {
            float[] radiiFromDisplayAPI = getRadiiFromDisplayAPI(i);
            return radiiFromDisplayAPI != null ? radiiFromDisplayAPI : new float[]{0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f};
        }

        private float[] getRadiiFromDisplayAPI(int i) {
            float[] cornerRadiiForRotation;
            if (!ScreenRotationAnimationImpl.this.hasMultiCornerRadius() || i < 0 || i >= 4 || (cornerRadiiForRotation = ScreenRotationAnimationImpl.this.getCornerRadiiForRotation(i)) == null) {
                return null;
            }
            return (float[]) cornerRadiiForRotation.clone();
        }

        private static float[] rotateRadiiArray(float[] fArr, int i) {
            if (i == 0 || fArr == null || fArr.length != 8) {
                return fArr;
            }
            float[] fArr2 = new float[8];
            if (i == 1) {
                fArr2[0] = fArr[2];
                fArr2[1] = fArr[3];
                fArr2[2] = fArr[4];
                fArr2[3] = fArr[5];
                fArr2[4] = fArr[6];
                fArr2[5] = fArr[7];
                fArr2[6] = fArr[0];
                fArr2[7] = fArr[1];
                return fArr2;
            }
            if (i == 2) {
                fArr2[0] = fArr[4];
                fArr2[1] = fArr[5];
                fArr2[2] = fArr[6];
                fArr2[3] = fArr[7];
                fArr2[4] = fArr[0];
                fArr2[5] = fArr[1];
                fArr2[6] = fArr[2];
                fArr2[7] = fArr[3];
                return fArr2;
            }
            if (i != 3) {
                return (float[]) fArr.clone();
            }
            fArr2[0] = fArr[6];
            fArr2[1] = fArr[7];
            fArr2[2] = fArr[0];
            fArr2[3] = fArr[1];
            fArr2[4] = fArr[2];
            fArr2[5] = fArr[3];
            fArr2[6] = fArr[4];
            fArr2[7] = fArr[5];
            return fArr2;
        }

        @Override // android.view.animation.Animation
        public void applyTransformation(float f, Transformation transformation) {
            for (int i = 0; i < 8; i++) {
                float[] fArr = this.mCurrentRadii;
                float f2 = this.mStartRadii[i];
                fArr[i] = PolystarContent$$ExternalSyntheticOutline0.m(this.mEndRadii[i], f2, f, f2);
            }
        }

        @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub.CornerRadiiProvider
        public float[] getCornerRadii() {
            return (float[]) this.mCurrentRadii.clone();
        }

        @Override // android.view.animation.Animation
        public void initialize(int i, int i2, int i3, int i4) {
            super.initialize(i, i2, i3, i4);
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class MovieClip {
        public float alpha;
        public float rotation;
        public float x;
        public float y;

        public String toString() {
            return "x:" + this.x + " y:" + this.y + " rotation:" + this.rotation + " alpha:" + this.alpha;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class RedBounds {
        public float height;
        public float width;
        public float x;
        public float y;

        public boolean isEmpty() {
            return this.x == 0.0f && this.y == 0.0f && this.width == 0.0f && this.height == 0.0f;
        }

        public String toString() {
            return "x:" + this.x + " y:" + this.y + " width:" + this.width + " height:" + this.height;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class ScreenScale180Animation extends ScaleAnimation {
        public ScreenScale180Animation(float f, float f2, float f3, float f4, int i, float f5, int i2, float f6) {
            super(f, f2, f3, f4, i, f5, i2, f6);
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long j, Transformation transformation) {
            if (getDuration() != 0) {
                return super.getTransformation(j, transformation);
            }
            return false;
        }
    }

    private void calculateCornerRadiiForAllRotations(int i, int i2, int i3, int i4, int i5) {
        if (i == 0) {
            float f = i2;
            float f2 = i3;
            float f3 = i4;
            float f4 = i5;
            this.mRadii0 = new float[]{f, f, f2, f2, f3, f3, f4, f4};
            this.mRadii90 = new float[]{f2, f2, f3, f3, f4, f4, f, f};
            this.mRadii180 = new float[]{f3, f3, f4, f4, f, f, f2, f2};
            this.mRadii270 = new float[]{f4, f4, f, f, f2, f2, f3, f3};
        } else if (i == 1) {
            float f5 = i2;
            float f6 = i3;
            float f7 = i4;
            float f8 = i5;
            this.mRadii90 = new float[]{f5, f5, f6, f6, f7, f7, f8, f8};
            this.mRadii0 = new float[]{f8, f8, f5, f5, f6, f6, f7, f7};
            this.mRadii180 = new float[]{f6, f6, f7, f7, f8, f8, f5, f5};
            this.mRadii270 = new float[]{f7, f7, f8, f8, f5, f5, f6, f6};
        } else if (i == 2) {
            float f9 = i2;
            float f10 = i3;
            float f11 = i4;
            float f12 = i5;
            this.mRadii180 = new float[]{f9, f9, f10, f10, f11, f11, f12, f12};
            this.mRadii0 = new float[]{f11, f11, f12, f12, f9, f9, f10, f10};
            this.mRadii90 = new float[]{f12, f12, f9, f9, f10, f10, f11, f11};
            this.mRadii270 = new float[]{f10, f10, f11, f11, f12, f12, f9, f9};
        } else if (i != 3) {
            Slog.w(TAG, "unexpected rotation=" + i);
            this.mHasMultiCornerRadius = false;
        } else {
            float f13 = i2;
            float f14 = i3;
            float f15 = i4;
            float f16 = i5;
            this.mRadii270 = new float[]{f13, f13, f14, f14, f15, f15, f16, f16};
            this.mRadii0 = new float[]{f14, f14, f15, f15, f16, f16, f13, f13};
            this.mRadii90 = new float[]{f15, f15, f16, f16, f13, f13, f14, f14};
            this.mRadii180 = new float[]{f16, f16, f13, f13, f14, f14, f15, f15};
        }
        Slog.d(TAG, "calculateCornerRadiiForAllRotations: 0°=" + formatRadii(this.mRadii0) + " 90°=" + formatRadii(this.mRadii90) + " 180°=" + formatRadii(this.mRadii180) + " 270°=" + formatRadii(this.mRadii270));
    }

    private void detectAndCalculateMultiCornerRadius() {
        ScreenRotationAnimationImpl screenRotationAnimationImpl;
        int i;
        int i2;
        int i3;
        try {
            Display display = this.mContext.getDisplay();
            if (display == null) {
                Slog.d(TAG, "detectAndCalculateMultiCornerRadius: Display is null");
                return;
            }
            int rotation = display.getRotation();
            RoundedCorner roundedCorner = display.getRoundedCorner(0);
            RoundedCorner roundedCorner2 = display.getRoundedCorner(1);
            RoundedCorner roundedCorner3 = display.getRoundedCorner(2);
            RoundedCorner roundedCorner4 = display.getRoundedCorner(3);
            int radius = roundedCorner != null ? roundedCorner.getRadius() : 0;
            int radius2 = roundedCorner2 != null ? roundedCorner2.getRadius() : 0;
            int radius3 = roundedCorner3 != null ? roundedCorner3.getRadius() : 0;
            int radius4 = roundedCorner4 != null ? roundedCorner4.getRadius() : 0;
            try {
                if (radius == radius2 && radius2 == radius3 && radius3 == radius4) {
                    this.mHasMultiCornerRadius = false;
                    screenRotationAnimationImpl = this;
                    Slog.d(TAG, "mHasMultiCornerRadius:" + screenRotationAnimationImpl.mHasMultiCornerRadius);
                    return;
                }
                screenRotationAnimationImpl.calculateCornerRadiiForAllRotations(rotation, radius, i, i2, i3);
                Slog.d(TAG, "mHasMultiCornerRadius:" + screenRotationAnimationImpl.mHasMultiCornerRadius);
                return;
            } catch (Exception e) {
                e = e;
                Slog.e(TAG, "detectAndCalculateMultiCornerRadius: Exception", e);
                screenRotationAnimationImpl.mHasMultiCornerRadius = false;
                return;
            }
            this.mHasMultiCornerRadius = true;
            i = radius2;
            i2 = radius3;
            i3 = radius4;
            screenRotationAnimationImpl = this;
        } catch (Exception e2) {
            e = e2;
            screenRotationAnimationImpl = this;
        }
    }

    private static String formatRadii(float[] fArr) {
        if (fArr == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fArr.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(String.format("%.0f", Float.valueOf(fArr[i])));
        }
        return sb.toString();
    }

    public Animation createRotation180Enter() {
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.setHasRoundedCorners(true);
        int rotationDuration = MiuiRotationAnimationUtils.getRotationDuration();
        RotateAnimation rotateAnimation = new RotateAnimation(180.0f, 0.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        rotateAnimation.setDuration(rotationDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(rotateAnimation);
        ScreenScale180Animation screenScale180Animation = new ScreenScale180Animation(1.0f, SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1, 0.5f, 1, 0.5f);
        screenScale180Animation.setInterpolator(this.mQuartEaseOutInterpolator);
        long j = rotationDuration / 3;
        screenScale180Animation.setDuration(j);
        screenScale180Animation.setFillAfter(false);
        screenScale180Animation.setFillBefore(false);
        screenScale180Animation.setFillEnabled(true);
        animationSet.addAnimation(screenScale180Animation);
        ScreenScale180Animation screenScale180Animation2 = new ScreenScale180Animation(SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1.0f, 1, 0.5f, 1, 0.5f);
        screenScale180Animation2.setInterpolator(this.mSinEaseInOutInterpolator);
        screenScale180Animation2.setStartOffset(j);
        screenScale180Animation2.setDuration((rotationDuration * 2) / 3);
        screenScale180Animation2.setFillAfter(true);
        screenScale180Animation2.setFillBefore(false);
        screenScale180Animation2.setFillEnabled(true);
        animationSet.addAnimation(screenScale180Animation2);
        return animationSet;
    }

    public Animation createRotation180Exit() {
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.setHasRoundedCorners(true);
        int rotationDuration = MiuiRotationAnimationUtils.getRotationDuration();
        RotateAnimation rotateAnimation = new RotateAnimation(0.0f, -180.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        rotateAnimation.setDuration(rotationDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(rotateAnimation);
        AlphaAnimation alphaAnimation = new AlphaAnimation(1.0f, 0.0f);
        alphaAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        alphaAnimation.setDuration(rotationDuration / 2);
        alphaAnimation.setFillAfter(true);
        alphaAnimation.setFillBefore(true);
        alphaAnimation.setFillEnabled(true);
        animationSet.addAnimation(alphaAnimation);
        ScreenScale180Animation screenScale180Animation = new ScreenScale180Animation(1.0f, SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1, 0.5f, 1, 0.5f);
        screenScale180Animation.setInterpolator(this.mQuartEaseOutInterpolator);
        long j = rotationDuration / 3;
        screenScale180Animation.setDuration(j);
        screenScale180Animation.setFillAfter(false);
        screenScale180Animation.setFillBefore(false);
        screenScale180Animation.setFillEnabled(true);
        animationSet.addAnimation(screenScale180Animation);
        ScreenScale180Animation screenScale180Animation2 = new ScreenScale180Animation(SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1.0f, 1, 0.5f, 1, 0.5f);
        screenScale180Animation2.setInterpolator(this.mSinEaseInOutInterpolator);
        screenScale180Animation2.setStartOffset(j);
        screenScale180Animation2.setDuration((rotationDuration * 2) / 3);
        screenScale180Animation2.setFillAfter(true);
        screenScale180Animation2.setFillBefore(false);
        screenScale180Animation2.setFillEnabled(true);
        animationSet.addAnimation(screenScale180Animation2);
        return animationSet;
    }

    public Animation createRotationEnter(int i, int i2, int i3, int i4, int i5) {
        AnimationSet animationSet = new AnimationSet(false);
        if (!this.mIsMultiWindowMode || this.mNeedBackColorLayer) {
            animationSet.setHasRoundedCorners(true);
        }
        ScreenRotationRotateAnimation screenRotationRotateAnimation = new ScreenRotationRotateAnimation(i, i2, i3, i4, i5);
        screenRotationRotateAnimation.updateAnimationTypeAndInfo(this.mAnimationType, this.mStatusBarHeight, this.mIsLetterboxedForDisplayCutout);
        if (isValidRedBounds()) {
            screenRotationRotateAnimation.setRedBounds(this.mStartRedBounds);
        }
        screenRotationRotateAnimation.setInterpolator(this.mRotationInterpolator);
        screenRotationRotateAnimation.setDuration(this.mRotationInterpolator.getDuration());
        screenRotationRotateAnimation.setFillAfter(true);
        screenRotationRotateAnimation.setFillBefore(true);
        screenRotationRotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(screenRotationRotateAnimation);
        if (this.mHasMultiCornerRadius) {
            CornerRadiusAnimation cornerRadiusAnimation = new CornerRadiusAnimation(i4, i5, i);
            cornerRadiusAnimation.setInterpolator(this.mRotationInterpolator);
            cornerRadiusAnimation.setDuration(this.mRotationInterpolator.getDuration());
            cornerRadiusAnimation.setFillAfter(true);
            cornerRadiusAnimation.setFillBefore(true);
            cornerRadiusAnimation.setFillEnabled(true);
            animationSet.addAnimation(cornerRadiusAnimation);
        }
        return animationSet;
    }

    public Animation createRotationExit(int i, int i2, int i3, int i4, int i5) {
        AnimationSet animationSet = new AnimationSet(false);
        if (!this.mIsMultiWindowMode || this.mNeedBackColorLayer) {
            animationSet.setHasRoundedCorners(true);
        }
        ScreenRotationRotateAnimation screenRotationRotateAnimation = new ScreenRotationRotateAnimation(i, i2, i3, i4, i5);
        screenRotationRotateAnimation.updateAnimationTypeAndInfo(this.mAnimationType, this.mStatusBarHeight, this.mIsLetterboxedForDisplayCutout);
        if (isValidRedBounds()) {
            screenRotationRotateAnimation.setRedBounds(this.mStartRedBounds);
        }
        screenRotationRotateAnimation.setInterpolator(this.mRotationInterpolator);
        screenRotationRotateAnimation.setDuration(this.mRotationInterpolator.getDuration());
        screenRotationRotateAnimation.setFillAfter(true);
        screenRotationRotateAnimation.setFillBefore(true);
        screenRotationRotateAnimation.setFillEnabled(true);
        animationSet.addAnimation(screenRotationRotateAnimation);
        if (this.mHasMultiCornerRadius) {
            CornerRadiusAnimation cornerRadiusAnimation = new CornerRadiusAnimation(i4, i5, i);
            cornerRadiusAnimation.setInterpolator(this.mRotationInterpolator);
            cornerRadiusAnimation.setDuration(this.mRotationInterpolator.getDuration());
            cornerRadiusAnimation.setFillAfter(true);
            cornerRadiusAnimation.setFillBefore(true);
            cornerRadiusAnimation.setFillEnabled(true);
            animationSet.addAnimation(cornerRadiusAnimation);
        }
        AlphaAnimation alphaAnimation = new AlphaAnimation(1.0f, 0.0f);
        alphaAnimation.setInterpolator(this.mAlphaInterpolator);
        alphaAnimation.setDuration(this.mAlphaInterpolator.getDuration());
        alphaAnimation.setFillAfter(true);
        alphaAnimation.setFillBefore(true);
        alphaAnimation.setFillEnabled(true);
        animationSet.addAnimation(alphaAnimation);
        return animationSet;
    }

    public float[] getCornerRadiiForRotation(int i) {
        if (!this.mHasMultiCornerRadius) {
            return null;
        }
        if (i == 0) {
            return this.mRadii0;
        }
        if (i == 1) {
            return this.mRadii90;
        }
        if (i == 2) {
            return this.mRadii180;
        }
        if (i != 3) {
            return null;
        }
        return this.mRadii270;
    }

    public boolean getEnterOrExitHoverMode() {
        return this.mStartWindowMode != 101;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public int[] getHoverAnimationResource() {
        boolean enterOrExitHoverMode = getEnterOrExitHoverMode();
        return new int[]{enterOrExitHoverMode ? 285278230 : 285278232, enterOrExitHoverMode ? 285278229 : 285278231};
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public int getScreenRotationAnimationMode() {
        return this.mMiuiScreenRotationMode;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public boolean getWithinApp() {
        return this.mWithinApp;
    }

    public boolean hasMultiCornerRadius() {
        return this.mHasMultiCornerRadius;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public void init(Context context) {
        this.mContext = context;
        this.mOriginalScreenRotationAnimation = new OriginalScreenRotationAnimation(context);
        this.mMiuiScreenRotationMode = this.mContext.getResources().getInteger(R.integer.config_autoBrightnessShortTermModelTimeout);
        this.mAlphaInterpolator = new SpringInterpolator(this.mAlphaAnimDamping, this.mAlphaAnimResponse);
        this.mRotationInterpolator = new SpringInterpolator(this.mRotationAnimDamping, this.mRotationAnimResponse);
        this.mStatusBarHeight = SystemBarUtils.getStatusBarHeight(this.mContext);
        detectAndCalculateMultiCornerRadius();
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public boolean isHoverModeAnimation() {
        int i = this.mStartWindowMode;
        int i2 = this.mEndWindowMode;
        if (i != i2) {
            return i == 101 || i2 == 101;
        }
        return false;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public boolean isNeedBackColorLayer() {
        if (!this.mNeedBackColorLayer) {
            return false;
        }
        Rect rect = this.mStartRedBounds;
        if (rect == null || !rect.isValid() || this.mStartRedBounds.isEmpty()) {
            int i = this.mAnimationType;
            return i == 4 || i == 5;
        }
        Rect rect2 = this.mStartRedBounds;
        return rect2.left >= 0 && rect2.top >= 0;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public boolean isValidRedBounds() {
        Rect rect = this.mStartRedBounds;
        if (rect == null || !rect.isValid() || this.mStartRedBounds.isEmpty()) {
            return false;
        }
        Rect rect2 = this.mStartRedBounds;
        return rect2.left >= 0 && rect2.top >= 0;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadEnterAnimation(int i, int i2, int i3, int i4) {
        return this.mOriginalScreenRotationAnimation.loadEnterAnimation(i, i2, i3, i4);
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadExitAnimation(int i, int i2, int i3, int i4) {
        return this.mOriginalScreenRotationAnimation.loadExitAnimation(i, i2, i3, i4);
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadRotation180Enter() {
        return createRotation180Enter();
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadRotation180Exit() {
        return createRotation180Exit();
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public void setWithinApp(TransitionInfo transitionInfo) {
        this.mWithinApp = (transitionInfo.getType() == 1 || transitionInfo.getType() == 2) ? false : true;
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public void updateChangeInfo(TransitionInfo.Change change) {
        this.mIsLetterboxedForDisplayCutout = change.isLetterboxedForDisplayCutout();
        this.mAnimationType = change.getScreenRotationAnimationType();
        this.mStartRedBounds = change.getStartRedBounds();
        this.mNeedBackColorLayer = change.isNeedBackColorLayer();
        this.mIsMultiWindowMode = change.isMultiWindowMode();
        this.mStartWindowMode = change.getStartWindowMode();
        this.mEndWindowMode = change.getEndWindowMode();
        StringBuilder sb = new StringBuilder(" mAnimationType = ");
        sb.append(this.mAnimationType);
        sb.append(" mIsLetterboxedForDisplayCutout = ");
        sb.append(this.mIsLetterboxedForDisplayCutout);
        sb.append("mNeedBackColorLayer = ");
        sb.append(this.mNeedBackColorLayer);
        sb.append(" mIsMultiWindowMode = ");
        sb.append(this.mIsMultiWindowMode);
        sb.append(" mStartWindowMode = ");
        sb.append(this.mStartWindowMode);
        sb.append(" mEndWindowMode = ");
        MiuiTransitionHandler$$ExternalSyntheticOutline0.m(sb, this.mEndWindowMode, TAG);
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public final class Provider implements MiuiStubRegistry.ImplProvider {

        /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
        public final class SINGLETON {
            public static final ScreenRotationAnimationImpl INSTANCE = new ScreenRotationAnimationImpl();
        }

        /* renamed from: provideNewInstance, reason: merged with bridge method [inline-methods] */
        public ScreenRotationAnimationImpl m555provideNewInstance() {
            return new ScreenRotationAnimationImpl();
        }

        /* renamed from: provideSingleton, reason: merged with bridge method [inline-methods] */
        public ScreenRotationAnimationImpl m556provideSingleton() {
            return SINGLETON.INSTANCE;
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    class ScreenRotationRotateAnimation extends Animation {
        private int mAnimationType;
        private int mBottom;
        private int mCurrentRotation;
        private Interpolator mInterpolator;
        private boolean mIsLetterboxedForDisplayCutout;
        private int mLeft;
        private int mOriginRotation;
        private int mRigit;
        private int mStageH;
        private int mStageW;
        private int mStatusBarHeight;
        private int mTop;
        private int mType;
        private float mXOffset;
        private float mYOffset;
        private float mXScale = 1.0f;
        private float mYScale = 1.0f;
        private float aspectRadio = 1.7777778f;
        MovieClip red = new MovieClip();
        MovieClip finalred = new MovieClip();
        private Transformation mTempTransform = new Transformation();
        private final Matrix mScreenShotInitialMatrix = new Matrix();
        private RedBounds verRed = new RedBounds();
        private RedBounds horRed = new RedBounds();

        public ScreenRotationRotateAnimation(int i, int i2, int i3, int i4, int i5) {
            this.mType = i;
            this.mStageW = i2;
            this.mStageH = i3;
            this.mOriginRotation = i4;
            this.mCurrentRotation = i5;
        }

        private void calculateRed() {
            float f;
            float f2;
            float f3;
            if (this.horRed.isEmpty() || this.verRed.isEmpty()) {
                int i = this.mAnimationType;
                if (i == 1) {
                    RedBounds redBounds = this.horRed;
                    int i2 = this.mStageW;
                    float f4 = i2;
                    redBounds.height = f4;
                    float f5 = this.aspectRadio;
                    float f6 = f4 * f5;
                    redBounds.width = f6;
                    if (this.mIsLetterboxedForDisplayCutout) {
                        f = (((this.mStageH - r6) - f6) / 2.0f) + this.mStatusBarHeight;
                    } else {
                        f = (this.mStageH - f6) / 2.0f;
                    }
                    redBounds.x = f;
                    redBounds.y = 0.0f;
                    RedBounds redBounds2 = this.verRed;
                    float f7 = i2;
                    redBounds2.width = f7;
                    redBounds2.height = f7 / f5;
                    redBounds2.x = 0.0f;
                    redBounds2.y = this.mStatusBarHeight;
                    return;
                }
                if (i == 2) {
                    RedBounds redBounds3 = this.horRed;
                    int i3 = this.mStageW;
                    float f8 = i3;
                    redBounds3.height = f8;
                    float f9 = this.aspectRadio;
                    float f10 = f8 * f9;
                    redBounds3.width = f10;
                    if (this.mIsLetterboxedForDisplayCutout) {
                        f2 = (((this.mStageH - r6) - f10) / 2.0f) + this.mStatusBarHeight;
                    } else {
                        f2 = (this.mStageH - f10) / 2.0f;
                    }
                    redBounds3.x = f2;
                    redBounds3.y = 0.0f;
                    RedBounds redBounds4 = this.verRed;
                    float f11 = i3;
                    redBounds4.width = f11;
                    float f12 = f11 / f9;
                    redBounds4.height = f12;
                    redBounds4.x = 0.0f;
                    redBounds4.y = (this.mStageH - f12) * 0.35f;
                    return;
                }
                if (i == 3) {
                    RedBounds redBounds5 = this.horRed;
                    int i4 = this.mStageW;
                    float f13 = i4;
                    redBounds5.height = f13;
                    float f14 = this.aspectRadio;
                    float f15 = f13 * f14;
                    redBounds5.width = f15;
                    if (this.mIsLetterboxedForDisplayCutout) {
                        f3 = (((this.mStageH - r6) - f15) / 2.0f) + this.mStatusBarHeight;
                    } else {
                        f3 = (this.mStageH - f15) / 2.0f;
                    }
                    redBounds5.x = f3;
                    redBounds5.y = 0.0f;
                    RedBounds redBounds6 = this.verRed;
                    float f16 = i4;
                    redBounds6.width = f16;
                    float f17 = f16 / f14;
                    redBounds6.height = f17;
                    redBounds6.x = 0.0f;
                    redBounds6.y = (this.mStageH - f17) / 2.0f;
                    return;
                }
                if (i == 4) {
                    RedBounds redBounds7 = this.horRed;
                    int i5 = this.mStageW;
                    redBounds7.height = i5;
                    redBounds7.width = i5;
                    int i6 = this.mStageH;
                    redBounds7.x = (i6 - i5) / 2;
                    redBounds7.y = 0.0f;
                    RedBounds redBounds8 = this.verRed;
                    redBounds8.width = i5;
                    redBounds8.height = i5;
                    redBounds8.x = 0.0f;
                    redBounds8.y = (i6 - i5) / 2;
                    return;
                }
                if (i != 5) {
                    return;
                }
                RedBounds redBounds9 = this.horRed;
                int i7 = this.mStageW;
                redBounds9.height = i7;
                redBounds9.width = i7;
                redBounds9.x = 0.0f;
                redBounds9.y = 0.0f;
                RedBounds redBounds10 = this.verRed;
                redBounds10.width = i7;
                redBounds10.height = i7;
                redBounds10.x = 0.0f;
                redBounds10.y = 0.0f;
            }
        }

        private void updateTransformation(float f) {
            ScreenRotationRotateAnimation screenRotationRotateAnimation;
            float abs;
            PointF calPoint;
            int i;
            int i2 = this.mOriginRotation;
            if ((i2 == 3 && this.mCurrentRotation == 0) || (i2 == 1 && this.mCurrentRotation == 2)) {
                f -= 1.0f;
            } else if ((i2 == 0 && this.mCurrentRotation == 3) || (i2 == 2 && this.mCurrentRotation == 1)) {
                f = -f;
            } else if ((i2 == 1 && this.mCurrentRotation == 0) || (i2 == 3 && this.mCurrentRotation == 2)) {
                f = 1.0f - f;
            }
            float min = Math.min(1.0f, Math.max(-1.0f, f));
            float sqrt = ((float) Math.sqrt(2.0d)) * ((this.mStageH / 2) - (this.mStageW / 2));
            if (min >= 0.0f) {
                abs = Math.abs(min);
                screenRotationRotateAnimation = this;
                calPoint = screenRotationRotateAnimation.calPoint(abs, 0.0f, sqrt, 225.0f, 135.0f);
                i = 90;
            } else {
                screenRotationRotateAnimation = this;
                abs = Math.abs(min);
                calPoint = screenRotationRotateAnimation.calPoint(abs, 0.0f, sqrt, -135.0f, -45.0f);
                i = -90;
            }
            float f2 = i * abs;
            PointF rot = screenRotationRotateAnimation.rot((-screenRotationRotateAnimation.mStageW) / 2, (-screenRotationRotateAnimation.mStageH) / 2, f2);
            MovieClip movieClip = screenRotationRotateAnimation.red;
            float f3 = calPoint.x + rot.x;
            movieClip.x = f3;
            float f4 = calPoint.y + rot.y;
            movieClip.y = f4;
            movieClip.rotation = f2;
            int i3 = screenRotationRotateAnimation.mOriginRotation;
            if ((i3 == 3 && screenRotationRotateAnimation.mCurrentRotation == 0) || ((i3 == 1 && screenRotationRotateAnimation.mCurrentRotation == 2) || ((i3 == 1 && screenRotationRotateAnimation.mCurrentRotation == 0) || (i3 == 3 && screenRotationRotateAnimation.mCurrentRotation == 2)))) {
                MovieClip movieClip2 = screenRotationRotateAnimation.finalred;
                movieClip2.rotation = f2;
                movieClip2.x = f3;
                movieClip2.y = f4;
                return;
            }
            if ((i3 == 0 && screenRotationRotateAnimation.mCurrentRotation == 3) || (i3 == 2 && screenRotationRotateAnimation.mCurrentRotation == 1)) {
                MovieClip movieClip3 = screenRotationRotateAnimation.finalred;
                movieClip3.rotation = f2 + 90.0f;
                movieClip3.x = screenRotationRotateAnimation.mStageH - f4;
                movieClip3.y = movieClip.x;
                return;
            }
            if ((i3 == 0 && screenRotationRotateAnimation.mCurrentRotation == 1) || (i3 == 2 && screenRotationRotateAnimation.mCurrentRotation == 3)) {
                MovieClip movieClip4 = screenRotationRotateAnimation.finalred;
                movieClip4.rotation = f2 - 90.0f;
                movieClip4.x = f4;
                movieClip4.y = screenRotationRotateAnimation.mStageW - movieClip.x;
            }
        }

        @Override // android.view.animation.Animation
        public void applyTransformation(float f, Transformation transformation) {
            transformation.getMatrix().setRotate(this.finalred.rotation);
            transformation.setClipRect(this.mLeft, this.mTop, this.mRigit, this.mBottom);
            transformation.getMatrix().preScale(this.mXScale, this.mYScale);
            Matrix matrix = transformation.getMatrix();
            MovieClip movieClip = this.finalred;
            matrix.postTranslate(movieClip.x + this.mXOffset, movieClip.y + this.mYOffset);
        }

        public PointF calPoint(float f, float f2, float f3, float f4, float f5) {
            float valFromPer = valFromPer(f, f2, f3);
            float valFromPer2 = valFromPer(f, f4, f5);
            PointF pointF = new PointF();
            double d = valFromPer;
            double d2 = valFromPer2;
            pointF.x = (float) ((cos(d2) * d) + (this.mStageW * 0.5d));
            pointF.y = (float) ((this.mStageH * 0.5d) - (d * sin(d2)));
            return pointF;
        }

        public double cos(double d) {
            return Math.cos(d * 0.017453292519943295d);
        }

        public void createScreenShotInitMatrix(Matrix matrix) {
            int i;
            int i2;
            int deltaRotation = RotationUtils.deltaRotation(this.mOriginRotation, this.mCurrentRotation);
            int i3 = this.mOriginRotation;
            if (i3 == 1 || i3 == 3) {
                i = this.mStageH;
                i2 = this.mStageW;
            } else {
                i = this.mStageW;
                i2 = this.mStageH;
            }
            if (deltaRotation == 0) {
                matrix.reset();
                return;
            }
            if (deltaRotation == 1) {
                matrix.setRotate(90.0f, 0.0f, 0.0f);
                matrix.preTranslate(0.0f, -i);
            } else if (deltaRotation == 2) {
                matrix.setRotate(180.0f, 0.0f, 0.0f);
                matrix.preTranslate(-i, -i2);
            } else if (deltaRotation != 3) {
                matrix.reset();
            } else {
                matrix.setRotate(270.0f, 0.0f, 0.0f);
                matrix.preTranslate(-i2, 0.0f);
            }
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long j, Transformation transformation) {
            Transformation transformation2 = this.mTempTransform;
            transformation.clear();
            long startOffset = getStartOffset();
            long duration = getDuration();
            float f = 0.0f;
            float f2 = duration != 0 ? (j - (r5 + startOffset)) / duration : j < (getStartTime() == -1 ? j : getStartTime()) ? 0.0f : 1.0f;
            boolean fillAfter = getFillAfter();
            boolean fillBefore = getFillBefore();
            boolean isFillEnabled = isFillEnabled();
            if (!isFillEnabled) {
                f2 = Math.max(Math.min(f2, 1.0f), 0.0f);
            }
            if ((f2 >= 0.0f || fillBefore) && (f2 <= 1.0f || fillAfter)) {
                if (isFillEnabled) {
                    f2 = Math.max(Math.min(f2, 1.0f), 0.0f);
                }
                f = this.mInterpolator.getInterpolation(f2);
            }
            if (this.mType == 1) {
                transformation.getMatrix().set(this.mScreenShotInitialMatrix);
            }
            updateTransformation(f);
            updateEachLayerTransform(f);
            transformation2.clear();
            boolean transformation3 = super.getTransformation(j, transformation2);
            transformation.postCompose(transformation2);
            return transformation3;
        }

        @Override // android.view.animation.Animation
        public void initialize(int i, int i2, int i3, int i4) {
            super.initialize(i, i2, i3, i4);
            if (this.mType == 1) {
                createScreenShotInitMatrix(this.mScreenShotInitialMatrix);
            }
            calculateRed();
        }

        public PointF rot(float f, float f2, float f3) {
            PointF pointF = new PointF();
            double d = f;
            double d2 = f3;
            double d3 = f2;
            pointF.x = (float) ((cos(d2) * d) - (sin(d2) * d3));
            pointF.y = (float) ((d3 * cos(d2)) + (d * sin(d2)));
            return pointF;
        }

        @Override // android.view.animation.Animation
        public void setInterpolator(Interpolator interpolator) {
            this.mInterpolator = interpolator;
        }

        public void setRedBounds(Rect rect) {
            int i = this.mCurrentRotation;
            if (i == 1 || i == 3) {
                this.verRed.width = rect.width();
                this.verRed.height = rect.height();
                RedBounds redBounds = this.verRed;
                redBounds.x = rect.left;
                redBounds.y = rect.top;
                float f = redBounds.width;
                float f2 = redBounds.height;
                float f3 = f / f2;
                int i2 = this.mStageH;
                int i3 = this.mStageW;
                float f4 = (i2 * 1.0f) / i3;
                RedBounds redBounds2 = this.horRed;
                if (f3 <= f4) {
                    float f5 = (i3 / f2) * f;
                    redBounds2.width = f5;
                    redBounds2.height = i3;
                    redBounds2.x = (i2 - f5) / 2.0f;
                    redBounds2.y = 0.0f;
                } else {
                    redBounds2.width = i2;
                    float f6 = (i2 * f2) / redBounds.width;
                    redBounds2.height = f6;
                    redBounds2.x = 0.0f;
                    redBounds2.y = (i3 - f6) / 2.0f;
                }
            } else {
                this.horRed.width = rect.width();
                this.horRed.height = rect.height();
                RedBounds redBounds3 = this.horRed;
                redBounds3.x = rect.left;
                redBounds3.y = rect.top;
                float f7 = redBounds3.width;
                float f8 = redBounds3.height;
                float f9 = f7 / f8;
                int i4 = this.mStageW;
                int i5 = this.mStageH;
                float f10 = (i4 * 1.0f) / i5;
                RedBounds redBounds4 = this.verRed;
                if (f9 >= f10) {
                    redBounds4.width = i4;
                    float f11 = (i4 / redBounds3.width) * f8;
                    redBounds4.height = f11;
                    redBounds4.x = 0.0f;
                    redBounds4.y = (i5 - f11) / 2.0f;
                } else {
                    redBounds4.height = i5;
                    float f12 = (i5 * f7) / redBounds3.height;
                    redBounds4.width = f12;
                    redBounds4.x = (i4 - f12) / 2.0f;
                    redBounds4.y = 0.0f;
                }
            }
            Slog.d(ScreenRotationAnimationImpl.TAG, "verRed = " + this.verRed + "horRed = " + this.horRed);
        }

        public double sin(double d) {
            return Math.sin(d * 0.017453292519943295d);
        }

        public void updateAnimationTypeAndInfo(int i, int i2, boolean z) {
            this.mAnimationType = i;
            this.mStatusBarHeight = i2;
            this.mIsLetterboxedForDisplayCutout = z;
        }

        public void updateEachLayerTransform(float f) {
            int valFromPer;
            double d = this.finalred.rotation;
            int valFromPer2 = (int) valFromPer(f, this.mStageW, this.mStageH);
            int valFromPer3 = (int) valFromPer(f, this.mStageH, this.mStageW);
            int i = this.mCurrentRotation;
            if (i != 1 && i != 3) {
                if (this.verRed.isEmpty() || this.horRed.isEmpty()) {
                    if (this.mType == 1) {
                        float valFromPer4 = valFromPer(f, 1.0f, (this.mStageH * 1.0f) / this.mStageW);
                        this.mYScale = valFromPer4;
                        this.mXScale = valFromPer4;
                        this.mLeft = 0;
                        float f2 = valFromPer3;
                        int i2 = (int) (((this.mStageH * valFromPer4) - f2) / (valFromPer4 * 2.0f));
                        this.mTop = i2;
                        this.mRigit = this.mStageW;
                        this.mBottom = (int) ((f2 / valFromPer4) + i2);
                        this.mXOffset = (-((float) cos(d))) * this.mTop * this.mXScale;
                        this.mYOffset = (-((float) sin(d))) * this.mTop * this.mYScale;
                    }
                    if (this.mType == 2) {
                        int i3 = this.mStageW;
                        float f3 = valFromPer3 / i3;
                        this.mYScale = f3;
                        this.mXScale = f3;
                        this.mLeft = 0;
                        float f4 = valFromPer2;
                        int i4 = (int) (((this.mStageH * f3) - f4) / (2.0f * f3));
                        this.mTop = i4;
                        this.mRigit = i3;
                        this.mBottom = (int) ((f4 / f3) + i4);
                        this.mXOffset = ((float) sin(d)) * this.mTop * this.mXScale;
                        this.mYOffset = (-((float) cos(d))) * this.mTop * this.mYScale;
                    }
                    if (this.mType == 3) {
                        this.mLeft = 0;
                        this.mTop = 0;
                        this.mRigit = valFromPer3;
                        this.mBottom = valFromPer2;
                        return;
                    }
                    return;
                }
                float valFromPer5 = valFromPer(f, this.horRed.width / this.verRed.width, 1.0f);
                float valFromPer6 = valFromPer(f, this.horRed.height / this.verRed.height, 1.0f);
                float cos = (float) cos(d);
                RedBounds redBounds = this.horRed;
                float f5 = redBounds.x;
                RedBounds redBounds2 = this.verRed;
                float valFromPer7 = cos * valFromPer(f, f5 - ((redBounds2.x * redBounds.width) / redBounds2.width), 0.0f);
                float sin = (float) sin(d);
                RedBounds redBounds3 = this.verRed;
                float f6 = redBounds3.y;
                RedBounds redBounds4 = this.horRed;
                float valFromPer8 = (sin * valFromPer(f, ((f6 * redBounds4.height) / redBounds3.height) - redBounds4.y, 0.0f)) + valFromPer7;
                float sin2 = (float) sin(d);
                RedBounds redBounds5 = this.horRed;
                float f7 = redBounds5.x;
                RedBounds redBounds6 = this.verRed;
                float valFromPer9 = sin2 * valFromPer(f, f7 - ((redBounds6.x * redBounds5.width) / redBounds6.width), 0.0f);
                float cos2 = (float) cos(d);
                RedBounds redBounds7 = this.verRed;
                float f8 = redBounds7.y;
                RedBounds redBounds8 = this.horRed;
                float valFromPer10 = valFromPer9 - (cos2 * valFromPer(f, ((f8 * redBounds8.height) / redBounds7.height) - redBounds8.y, 0.0f));
                if (this.mType == 2) {
                    this.mXScale = valFromPer5;
                    this.mYScale = valFromPer6;
                    RedBounds redBounds9 = this.horRed;
                    float f9 = -redBounds9.x;
                    RedBounds redBounds10 = this.verRed;
                    this.mLeft = (int) valFromPer(f, ((redBounds10.x * redBounds9.width) / redBounds10.width) + f9, 0.0f);
                    RedBounds redBounds11 = this.verRed;
                    float f10 = redBounds11.y;
                    RedBounds redBounds12 = this.horRed;
                    int valFromPer11 = (int) (valFromPer(f, ((f10 * redBounds12.height) / redBounds11.height) - redBounds12.y, 0.0f) / valFromPer6);
                    this.mTop = valFromPer11;
                    this.mRigit = ((int) (valFromPer3 / this.mXScale)) + this.mLeft;
                    this.mBottom = ((int) (valFromPer2 / this.mYScale)) + valFromPer11;
                    this.mXOffset = valFromPer8;
                    this.mYOffset = valFromPer10;
                }
                if (this.mType == 1) {
                    RedBounds redBounds13 = this.verRed;
                    float f11 = redBounds13.width * valFromPer5;
                    RedBounds redBounds14 = this.horRed;
                    this.mXScale = f11 / redBounds14.width;
                    this.mYScale = (redBounds13.height * valFromPer6) / redBounds14.height;
                    float sqrt = (float) Math.sqrt(Math.pow(this.mYScale * cos(d), 2.0d) + Math.pow(sin(d) * this.mXScale, 2.0d));
                    RedBounds redBounds15 = this.verRed;
                    float f12 = -redBounds15.y;
                    RedBounds redBounds16 = this.horRed;
                    this.mLeft = (int) (valFromPer(f, 0.0f, ((f12 * redBounds16.height) / redBounds15.height) + redBounds16.y) / valFromPer5);
                    RedBounds redBounds17 = this.horRed;
                    float f13 = redBounds17.x;
                    RedBounds redBounds18 = this.verRed;
                    float f14 = redBounds18.x;
                    float f15 = redBounds17.width;
                    float f16 = redBounds18.width;
                    int valFromPer12 = (int) ((f13 - ((f14 * f15) / f16)) - (valFromPer(f, f13 - ((f14 * f15) / f16), 0.0f) / sqrt));
                    this.mTop = valFromPer12;
                    this.mRigit = ((int) (valFromPer2 / this.mXScale)) + this.mLeft;
                    this.mBottom = ((int) (valFromPer3 / this.mYScale)) + valFromPer12;
                    this.mXOffset = ((((this.horRed.x * this.mXScale) - (this.verRed.x * valFromPer5)) * (-((float) cos(d)))) - (((this.verRed.y * valFromPer5) - (this.horRed.y * this.mXScale)) * ((float) sin(d)))) + valFromPer8;
                    this.mYOffset = (((this.verRed.y * valFromPer6) - (this.horRed.y * this.mYScale)) * ((float) cos(d))) + (((this.horRed.x * this.mYScale) - (this.verRed.x * valFromPer6)) * (-((float) sin(d)))) + valFromPer10;
                }
                if (this.mType == 3) {
                    this.mLeft = 0;
                    this.mTop = 0;
                    this.mRigit = valFromPer3;
                    this.mBottom = valFromPer2;
                    return;
                }
                return;
            }
            if (this.verRed.isEmpty() || this.horRed.isEmpty()) {
                if (this.mType == 1) {
                    int i5 = this.mStageW;
                    float f17 = valFromPer2 / i5;
                    this.mYScale = f17;
                    this.mXScale = f17;
                    float f18 = valFromPer3;
                    int i6 = (int) (((this.mStageH * f17) - f18) / (f17 * 2.0f));
                    this.mLeft = i6;
                    this.mTop = 0;
                    this.mRigit = (int) ((f18 / f17) + i6);
                    this.mBottom = i5;
                    this.mXOffset = ((float) sin(d)) * this.mLeft * this.mYScale;
                    this.mYOffset = (-((float) cos(d))) * this.mLeft * this.mXScale;
                }
                if (this.mType == 2) {
                    float valFromPer13 = valFromPer(f, (this.mStageH * 1.0f) / this.mStageW, 1.0f);
                    this.mYScale = valFromPer13;
                    this.mXScale = valFromPer13;
                    float f19 = valFromPer2;
                    int i7 = (int) (((this.mStageH * valFromPer13) - f19) / (2.0f * valFromPer13));
                    this.mLeft = i7;
                    this.mTop = 0;
                    this.mRigit = (int) ((f19 / valFromPer13) + i7);
                    this.mBottom = this.mStageW;
                    this.mXOffset = (-((float) cos(d))) * this.mLeft * this.mXScale;
                    this.mYOffset = (-((float) sin(d))) * this.mLeft * this.mYScale;
                }
                if (this.mType == 3) {
                    this.mLeft = 0;
                    this.mTop = 0;
                    this.mRigit = valFromPer2;
                    this.mBottom = valFromPer3;
                    return;
                }
                return;
            }
            float valFromPer14 = valFromPer(f, 1.0f, this.horRed.width / this.verRed.width);
            float valFromPer15 = valFromPer(f, 1.0f, this.horRed.height / this.verRed.height);
            float cos3 = (float) cos(d);
            RedBounds redBounds19 = this.horRed;
            float f20 = redBounds19.x;
            RedBounds redBounds20 = this.verRed;
            float valFromPer16 = cos3 * valFromPer(f, 0.0f, f20 - ((redBounds20.x * redBounds19.width) / redBounds20.width));
            float sin3 = (float) sin(d);
            RedBounds redBounds21 = this.verRed;
            float f21 = redBounds21.y;
            RedBounds redBounds22 = this.horRed;
            float valFromPer17 = (sin3 * valFromPer(f, 0.0f, ((f21 * redBounds22.height) / redBounds21.height) - redBounds22.y)) + valFromPer16;
            float sin4 = (float) sin(d);
            RedBounds redBounds23 = this.horRed;
            float f22 = redBounds23.x;
            RedBounds redBounds24 = this.verRed;
            float valFromPer18 = sin4 * valFromPer(f, 0.0f, f22 - ((redBounds24.x * redBounds23.width) / redBounds24.width));
            float cos4 = (float) cos(d);
            RedBounds redBounds25 = this.verRed;
            float f23 = redBounds25.y;
            RedBounds redBounds26 = this.horRed;
            float valFromPer19 = valFromPer18 - (cos4 * valFromPer(f, 0.0f, ((f23 * redBounds26.height) / redBounds25.height) - redBounds26.y));
            if (this.mType == 1) {
                this.mXScale = valFromPer14;
                this.mYScale = valFromPer15;
                if (d >= 0.0d) {
                    RedBounds redBounds27 = this.verRed;
                    float f24 = redBounds27.y;
                    RedBounds redBounds28 = this.horRed;
                    valFromPer = (int) ((this.mStageH - (valFromPer3 / valFromPer15)) - (valFromPer(f, 0.0f, ((f24 * redBounds28.height) / redBounds27.height) - redBounds28.y) / this.mYScale));
                } else {
                    RedBounds redBounds29 = this.verRed;
                    float f25 = redBounds29.y;
                    RedBounds redBounds30 = this.horRed;
                    valFromPer = (int) (valFromPer(f, 0.0f, ((f25 * redBounds30.height) / redBounds29.height) - redBounds30.y) / this.mYScale);
                }
                this.mLeft = valFromPer;
                RedBounds redBounds31 = this.horRed;
                float f26 = -redBounds31.x;
                RedBounds redBounds32 = this.verRed;
                int valFromPer20 = (int) valFromPer(f, 0.0f, ((redBounds32.x * redBounds31.width) / redBounds32.width) + f26);
                this.mTop = valFromPer20;
                this.mRigit = ((int) (valFromPer3 / this.mYScale)) + this.mLeft;
                this.mBottom = ((int) (valFromPer2 / this.mXScale)) + valFromPer20;
                this.mXOffset = valFromPer17;
                this.mYOffset = valFromPer19;
            }
            if (this.mType == 2) {
                RedBounds redBounds33 = this.verRed;
                float f27 = redBounds33.height * valFromPer15;
                RedBounds redBounds34 = this.horRed;
                this.mYScale = f27 / redBounds34.height;
                this.mXScale = (redBounds33.width * valFromPer14) / redBounds34.width;
                float sqrt2 = (float) Math.sqrt(Math.pow(cos(d) * this.mXScale, 2.0d) + Math.pow(sin(d) * this.mYScale, 2.0d));
                RedBounds redBounds35 = this.horRed;
                float f28 = redBounds35.x;
                RedBounds redBounds36 = this.verRed;
                float f29 = redBounds36.x;
                float f30 = redBounds35.width;
                float f31 = redBounds36.width;
                this.mLeft = (int) ((f28 - ((f29 * f30) / f31)) - (valFromPer(f, 0.0f, f28 - ((f29 * f30) / f31)) / sqrt2));
                RedBounds redBounds37 = this.horRed;
                float f32 = redBounds37.y;
                RedBounds redBounds38 = this.verRed;
                int valFromPer21 = (int) (valFromPer(f, f32 - ((redBounds38.y * redBounds37.height) / redBounds38.height), 0.0f) / valFromPer15);
                this.mTop = valFromPer21;
                this.mRigit = ((int) (valFromPer2 / this.mXScale)) + this.mLeft;
                this.mBottom = ((int) (valFromPer3 / sqrt2)) + valFromPer21;
                this.mXOffset = ((((this.horRed.x * this.mXScale) - (this.verRed.x * valFromPer14)) * (-((float) cos(d)))) - (((this.verRed.y * valFromPer14) - (this.horRed.y * this.mXScale)) * ((float) sin(d)))) + valFromPer17;
                this.mYOffset = (((this.verRed.y * valFromPer15) - (this.horRed.y * this.mYScale)) * ((float) cos(d))) + (((this.horRed.x * this.mYScale) - (this.verRed.x * valFromPer15)) * (-((float) sin(d)))) + valFromPer19;
            }
            if (this.mType == 3) {
                this.mLeft = 0;
                this.mTop = 0;
                this.mRigit = valFromPer2;
                this.mBottom = valFromPer3;
            }
        }

        public float valFromPer(float f, int i, int i2) {
            return ((i2 - i) * f) + i;
        }

        public float valFromPer(float f, float f2, float f3) {
            return PolystarContent$$ExternalSyntheticOutline0.m(f3, f2, f, f2);
        }
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadEnterAnimation(int i, int i2, int i3, int i4, int i5) {
        return createRotationEnter(i, i2, i3, i4, i5);
    }

    @Override // com.android.wm.shell.common.transition.ScreenRotationAnimationStub
    public Animation loadExitAnimation(int i, int i2, int i3, int i4, int i5) {
        return createRotationExit(i, i2, i3, i4, i5);
    }
}
