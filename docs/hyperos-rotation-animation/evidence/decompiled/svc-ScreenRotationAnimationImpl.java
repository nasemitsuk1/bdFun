package com.android.server.wm;

import android.R;
import android.content.Context;
import android.graphics.Rect;
import android.util.RotationUtils;
import android.util.proto.ProtoOutputStream;
import android.view.SurfaceControl;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ClipRectAnimation;
import android.view.animation.Interpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.view.animation.Transformation;
import com.android.server.wm.LocalAnimationAdapter;
import com.android.server.wm.MiuiRotationAnimationUtils;
import com.android.server.wm.ScreenRotationAnimationImpl;
import com.miui.base.MiuiStubRegistry;
import java.io.PrintWriter;
import java.util.function.Supplier;
import miui.os.Build;

/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\miui-services\classes.dex */
public class ScreenRotationAnimationImpl implements ScreenRotationAnimationStub {
    private static String[] OPAQUE_APPNAME_LIST = null;
    private static final float SCALE_FACTOR = 0.94f;
    private static final String TAG = "ScreenRotationAnimationImpl";
    private int mAlphaDuration;
    private Interpolator mAlphaInterpolator;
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
    private Interpolator mShortAlphaInterpolator;
    private int mShortDuration;
    private Interpolator mShortEaseInterpolater;
    SurfaceControl mSurfaceControlCoverBt;
    SurfaceControl mSurfaceControlCoverLt;
    SurfaceControl mSurfaceControlCoverRt;
    SurfaceControl mSurfaceControlCoverTp;
    private WindowManagerService mWms;
    private Interpolator mSinEaseOutInterpolator = new MiuiRotationAnimationUtils.SineEaseOutInterpolater();
    private final Interpolator mQuartEaseOutInterpolator = new MiuiRotationAnimationUtils.EaseQuartOutInterpolator();
    private final Interpolator mSinEaseInOutInterpolator = new MiuiRotationAnimationUtils.EaseSineInOutInterpolator();

    public final class Provider implements MiuiStubRegistry.ImplProvider<ScreenRotationAnimationImpl> {

        /* compiled from: ScreenRotationAnimationImpl$Provider.java */
        public static final class SINGLETON {
            public static final ScreenRotationAnimationImpl INSTANCE = new ScreenRotationAnimationImpl();
        }

        /* renamed from: provideSingleton, reason: merged with bridge method [inline-methods] */
        public ScreenRotationAnimationImpl m5559provideSingleton() {
            return SINGLETON.INSTANCE;
        }

        /* renamed from: provideNewInstance, reason: merged with bridge method [inline-methods] */
        public ScreenRotationAnimationImpl m5558provideNewInstance() {
            return new ScreenRotationAnimationImpl();
        }
    }

    public void init(Context context, WindowManagerService wms) {
        this.mContext = context;
        this.mWms = wms;
        this.mMiuiScreenRotationMode = this.mContext.getResources().getInteger(R.integer.config_autoBrightnessShortTermModelTimeout);
        this.mLongEaseInterpolator = new PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.controls_thumbnail_image_max_height));
        this.mMiddleEaseInterpolater = new PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.controls_thumbnail_image_max_width));
        this.mShortEaseInterpolater = new PhysicBasedInterpolator(this.mContext.getResources().getFloat(R.dimen.control_padding_material), this.mContext.getResources().getFloat(R.dimen.conversation_avatar_size));
        this.mAlphaInterpolator = this.mSinEaseOutInterpolator;
        this.mShortAlphaInterpolator = new MiuiRotationAnimationUtils.SineEaseInInterpolater();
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
        if (Build.IS_TABLET) {
            OPAQUE_APPNAME_LIST = new String[]{"com.miui.video", "com.miui.mediaviewer", "com.youku.phone"};
        } else {
            OPAQUE_APPNAME_LIST = new String[]{"com.miui.video", "com.miui.mediaviewer", "tv.danmaku.bili", "com.youku.phone"};
        }
    }

    public int getScreenRotationAnimationMode() {
        return this.mMiuiScreenRotationMode;
    }

    public boolean getIsCancelRotationAnimation() {
        return !this.mEnableRotationAnimation && this.mWms.isKeyguardShowingAndNotOccluded();
    }

    public Animation loadExitAnimation(int width, int height, int originRotation, int curRotation) {
        return createRotationExitAnimation(width, height, originRotation, curRotation);
    }

    public Animation loadEnterAnimation(int width, int height, int originRotation, int curRotation, SurfaceControl surfaceControlBg, SurfaceControl.Transaction t) {
        t.hide(surfaceControlBg);
        return createRotationEnterAnimation(width, height, originRotation, curRotation);
    }

    public Animation loadRotation180Exit() {
        return createRotation180Exit();
    }

    public Animation loadRotation180Enter() {
        return createRotation180Enter();
    }

    public Animation createRotationExitAnimation(int width, int height, int originRotation, int curRotation) {
        int curWidth;
        int curHeight;
        AnimationSet set = new AnimationSet(false);
        float scale = height / width;
        int delta = RotationUtils.deltaRotation(originRotation, curRotation);
        if (curRotation == 1 || curRotation == 3) {
            curWidth = height;
            curHeight = width;
            if (this.mMiuiScreenRotationMode == 2) {
                this.mAlphaDuration = this.mScaleDuration;
            }
        } else {
            curWidth = width;
            curHeight = height;
            if (this.mMiuiScreenRotationMode == 2) {
                this.mAlphaInterpolator = this.mShortAlphaInterpolator;
                this.mAlphaDuration = this.mShortAlphaDuration;
            }
        }
        RotateAnimation rotateAnimation = new RotateAnimation(0.0f, delta == 1 ? 90.0f : -90.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mMiddleEaseInterpolater);
        rotateAnimation.setDuration(this.mMiddleDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        set.addAnimation(rotateAnimation);
        AlphaAnimation alphaAnimation = new AlphaAnimation(1.0f, 0.0f);
        alphaAnimation.setInterpolator(this.mAlphaInterpolator);
        alphaAnimation.setDuration(this.mAlphaDuration);
        alphaAnimation.setFillAfter(true);
        alphaAnimation.setFillBefore(true);
        alphaAnimation.setFillEnabled(true);
        set.addAnimation(alphaAnimation);
        ShotClipAnimation shotClipAnimation = new ShotClipAnimation(curWidth, curHeight, 1.0f, scale, 1, 0.5f, 1, 0.5f, 0, 0, curWidth, curHeight, ((int) (curWidth - (curHeight / scale))) / 2, ((int) (curHeight - (curWidth / scale))) / 2, ((int) (curWidth + (curHeight / scale))) / 2, ((int) (curHeight + (curWidth / scale))) / 2);
        shotClipAnimation.setDuration(this.mShortDuration);
        shotClipAnimation.setInterpolator(this.mShortEaseInterpolater);
        shotClipAnimation.setFillAfter(true);
        shotClipAnimation.setFillBefore(false);
        shotClipAnimation.setFillEnabled(true);
        set.addAnimation(shotClipAnimation);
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
        set.addAnimation(screenScaleAnimation);
        return set;
    }

    public Animation createRotationEnterAnimation(int width, int height, int originRotation, int curRotation) {
        int curWidth;
        int curHeight;
        AnimationSet set = new AnimationSet(false);
        float scale = height / width;
        int delta = RotationUtils.deltaRotation(originRotation, curRotation);
        if (curRotation == 1 || curRotation == 3) {
            curWidth = height;
            curHeight = width;
        } else {
            curWidth = width;
            curHeight = height;
        }
        RotateAnimation rotateAnimation = new RotateAnimation(delta == 3 ? 90.0f : -90.0f, 0.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mMiddleEaseInterpolater);
        rotateAnimation.setDuration(this.mMiddleDuration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        set.addAnimation(rotateAnimation);
        ClipRectAnimation clipRectAnimation = new ClipRectAnimation(((int) (curWidth - (curHeight / scale))) / 2, ((int) (curHeight - (curWidth / scale))) / 2, ((int) (curWidth + (curHeight / scale))) / 2, ((int) (curHeight + (curWidth / scale))) / 2, 0, 0, curWidth, curHeight);
        clipRectAnimation.setInterpolator(this.mShortEaseInterpolater);
        clipRectAnimation.setDuration(this.mShortDuration);
        clipRectAnimation.setFillAfter(true);
        clipRectAnimation.setFillBefore(true);
        clipRectAnimation.setFillEnabled(true);
        set.addAnimation(clipRectAnimation);
        ScaleAnimation scaleAnimation = new ScaleAnimation(scale, 1.0f, scale, 1.0f, 1, 0.5f, 1, 0.5f);
        scaleAnimation.setInterpolator(this.mShortEaseInterpolater);
        scaleAnimation.setDuration(this.mShortDuration);
        scaleAnimation.setFillAfter(false);
        scaleAnimation.setFillBefore(false);
        scaleAnimation.setFillEnabled(true);
        set.addAnimation(scaleAnimation);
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
        set.addAnimation(screenScaleAnimation);
        return set;
    }

    public LocalAnimationAdapter.AnimationSpec createScreenRotationSpec(Animation animation, int originalWidth, int originalHeight) {
        return new ScreenRotationSpec(animation, originalWidth, originalHeight);
    }

    public void kill(SurfaceControl.Transaction t) {
        if (this.mSurfaceControlCoverLt != null) {
            if (this.mSurfaceControlCoverLt.isValid()) {
                t.remove(this.mSurfaceControlCoverLt);
            }
            this.mSurfaceControlCoverLt = null;
        }
        if (this.mSurfaceControlCoverTp != null) {
            if (this.mSurfaceControlCoverTp.isValid()) {
                t.remove(this.mSurfaceControlCoverTp);
            }
            this.mSurfaceControlCoverTp = null;
        }
        if (this.mSurfaceControlCoverRt != null) {
            if (this.mSurfaceControlCoverRt.isValid()) {
                t.remove(this.mSurfaceControlCoverRt);
            }
            this.mSurfaceControlCoverRt = null;
        }
        if (this.mSurfaceControlCoverBt != null) {
            if (this.mSurfaceControlCoverBt.isValid()) {
                t.remove(this.mSurfaceControlCoverBt);
            }
            this.mSurfaceControlCoverBt = null;
        }
    }

    private static class ScreenRotationSpec implements LocalAnimationAdapter.AnimationSpec {
        private Animation mAnimation;
        private int mHeight;
        private final ThreadLocal<TmpValues> mThreadLocalTmps = ThreadLocal.withInitial(new Supplier() { // from class: com.android.server.wm.ScreenRotationAnimationImpl$ScreenRotationSpec$$ExternalSyntheticLambda0
            @Override // java.util.function.Supplier
            public final Object get() {
                return new ScreenRotationAnimationImpl.TmpValues();
            }
        });
        private int mWidth;

        public ScreenRotationSpec(Animation animation, int originalWidth, int originalHeight) {
            this.mAnimation = animation;
            this.mWidth = originalWidth;
            this.mHeight = originalHeight;
        }

        public long getDuration() {
            return this.mAnimation.computeDurationHint();
        }

        public void apply(SurfaceControl.Transaction t, SurfaceControl leash, long currentPlayTime) {
            TmpValues tmp = this.mThreadLocalTmps.get();
            tmp.transformation.clear();
            this.mAnimation.getTransformation(currentPlayTime, tmp.transformation);
            t.setMatrix(leash, tmp.transformation.getMatrix(), tmp.floats);
            t.setAlpha(leash, tmp.transformation.getAlpha());
            if (tmp.transformation.hasClipRect()) {
                t.setCornerRadius(leash, AppTransitionInjector.DISPLAY_ROUND_CORNER_RADIUS);
                t.setWindowCrop(leash, new Rect(tmp.transformation.getClipRect().left, tmp.transformation.getClipRect().top, tmp.transformation.getClipRect().right, tmp.transformation.getClipRect().bottom));
            } else {
                t.setCornerRadius(leash, AppTransitionInjector.DISPLAY_ROUND_CORNER_RADIUS);
                t.setWindowCrop(leash, new Rect(0, 0, this.mWidth, this.mHeight));
            }
        }

        public void dump(PrintWriter pw, String prefix) {
            pw.print(prefix);
            pw.println(this.mAnimation);
        }

        public void dumpDebugInner(ProtoOutputStream proto) {
            long token = proto.start(1146756268033L);
            proto.write(1138166333441L, this.mAnimation.toString());
            proto.end(token);
        }
    }

    private static class ScreenScaleAnimation extends Animation {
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

        public ScreenScaleAnimation(float middleScale, float finalScale, int pivotXType, float pivotXValue, int pivotYType, float pivotYValue) {
            this.mPivotXType = 0;
            this.mPivotYType = 0;
            this.mPivotXValue = 0.0f;
            this.mPivotYValue = 0.0f;
            this.mMiddleScale = middleScale;
            this.mFinalScale = finalScale;
            this.mPivotXValue = pivotXValue;
            this.mPivotXType = pivotXType;
            this.mPivotYValue = pivotYValue;
            this.mPivotYType = pivotYType;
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

        public void setFirstPhaseDuration(int firstPhaseDuration) {
            this.mFirstPhaseDuration = firstPhaseDuration;
        }

        public void setSecPhaseDuration(int secPhaseDuration) {
            this.mSecPhaseDuration = secPhaseDuration;
        }

        public void setAnimationInterpolator(Interpolator longEaseInterpolator, Interpolator shortEaseInterpolator) {
            this.mLongEaseInterpolator = longEaseInterpolator;
            this.mShortEaseInterpolator = shortEaseInterpolator;
        }

        public void setScaleBreakOffset(float scaleBreakOffset) {
            this.mScaleBreakOffset = scaleBreakOffset;
        }

        public void setScaleDelayTime(int scaleDelayTime) {
            this.mScaleDelayTime = scaleDelayTime;
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long currentTime, Transformation outTransformation) {
            float normalizedTime;
            long startOffset = getStartOffset();
            long duration = getDuration();
            long startTime = getStartTime();
            if (duration != 0) {
                normalizedTime = (currentTime - (startTime + startOffset)) / duration;
            } else {
                normalizedTime = currentTime < startTime ? 0.0f : 1.0f;
            }
            boolean fillAfter = getFillAfter();
            boolean fillBefore = getFillBefore();
            boolean fillEnabled = isFillEnabled();
            if (!fillEnabled) {
                normalizedTime = Math.max(Math.min(normalizedTime, 1.0f), 0.0f);
            }
            if ((normalizedTime >= 0.0f || fillBefore) && (normalizedTime <= 1.0f || fillAfter)) {
                if (fillEnabled) {
                    normalizedTime = Math.max(Math.min(normalizedTime, 1.0f), 0.0f);
                }
                if (normalizedTime <= this.mScaleBreakOffset) {
                    float interpolatedTime = this.mShortEaseInterpolator.getInterpolation((((int) duration) * normalizedTime) / this.mFirstPhaseDuration);
                    this.mScale = this.mFinalScale + ((this.mMiddleScale - this.mFinalScale) * interpolatedTime);
                } else {
                    if (this.isGetCurScale) {
                        this.mNextPhaseScale = this.mScale;
                        this.isGetCurScale = false;
                    }
                    float interpolatedTime2 = this.mLongEaseInterpolator.getInterpolation(((((int) duration) * normalizedTime) / this.mSecPhaseDuration) - ((this.mScaleDelayTime * 1.0f) / this.mSecPhaseDuration));
                    this.mScale = this.mNextPhaseScale + ((this.mFinalScale - this.mNextPhaseScale) * interpolatedTime2);
                }
            }
            boolean more = super.getTransformation(currentTime, outTransformation);
            return more;
        }

        @Override // android.view.animation.Animation
        protected void applyTransformation(float interpolatedTime, Transformation t) {
            float scale = getScaleFactor();
            if (this.mPivotX == 0.0f && this.mPivotY == 0.0f) {
                t.getMatrix().setScale(this.mScale, this.mScale);
            } else {
                t.getMatrix().setScale(this.mScale, this.mScale, this.mPivotX * scale, this.mPivotY * scale);
            }
        }

        @Override // android.view.animation.Animation
        public void initialize(int width, int height, int parentWidth, int parentHeight) {
            super.initialize(width, height, parentWidth, parentHeight);
            this.mPivotX = resolveSize(this.mPivotXType, this.mPivotXValue, width, parentWidth);
            this.mPivotY = resolveSize(this.mPivotYType, this.mPivotYValue, height, parentHeight);
        }
    }

    private static class ShotClipAnimation extends Animation {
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

        public ShotClipAnimation(int curWidth, int curHeight, float fromScale, float toScale, int pivotXType, float pivotXValue, int pivotYType, float pivotYValue, int fromL, int fromT, int fromR, int fromB, int toL, int toT, int toR, int toB) {
            this.mPivotXType = 0;
            this.mPivotYType = 0;
            this.mPivotXValue = 0.0f;
            this.mPivotYValue = 0.0f;
            this.mFromRect = new Rect(fromL, fromT, fromR, fromB);
            this.mToRect = new Rect(toL, toT, toR, toB);
            this.mFromScale = fromScale;
            this.mToScale = toScale;
            this.mPivotXValue = pivotXValue;
            this.mPivotXType = pivotXType;
            this.mPivotYValue = pivotYValue;
            this.mPivotYType = pivotYType;
            this.mCurWidth = curWidth;
            this.mCurHeight = curHeight;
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
        public void setInterpolator(Interpolator interpolator) {
            this.mInterpolator = interpolator;
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long currentTime, Transformation outTransformation) {
            float normalizedTime;
            int appLength;
            long startOffset = getStartOffset();
            long duration = getDuration();
            long startTime = getStartTime();
            if (duration != 0) {
                normalizedTime = (currentTime - (startTime + startOffset)) / duration;
            } else {
                normalizedTime = currentTime < startTime ? 0.0f : 1.0f;
            }
            boolean fillAfter = getFillAfter();
            boolean fillBefore = getFillBefore();
            boolean fillEnabled = isFillEnabled();
            if (!fillEnabled) {
                normalizedTime = Math.max(Math.min(normalizedTime, 1.0f), 0.0f);
            }
            if ((normalizedTime >= 0.0f || fillBefore) && (normalizedTime <= 1.0f || fillAfter)) {
                if (fillEnabled) {
                    normalizedTime = Math.max(Math.min(normalizedTime, 1.0f), 0.0f);
                }
                float interpolatedTime = this.mInterpolator.getInterpolation(normalizedTime);
                int shortLength = Math.min(this.mCurWidth, this.mCurHeight);
                float appScale = this.mToScale + ((this.mFromScale - this.mToScale) * interpolatedTime);
                int appLeft = this.mToRect.left + ((int) ((this.mFromRect.left - this.mToRect.left) * interpolatedTime));
                int appTop = this.mToRect.top + ((int) ((this.mFromRect.top - this.mToRect.top) * interpolatedTime));
                int appRight = this.mToRect.right + ((int) ((this.mFromRect.right - this.mToRect.right) * interpolatedTime));
                int appBottom = this.mToRect.bottom + ((int) ((this.mFromRect.bottom - this.mToRect.bottom) * interpolatedTime));
                int appBottom2 = this.mCurWidth;
                if (appBottom2 <= this.mCurHeight) {
                    appLength = appBottom - appTop;
                } else {
                    appLength = appRight - appLeft;
                }
                this.mShotScale = (appLength * appScale) / (shortLength * 1.0f);
                int shotClipLength = (int) ((shortLength * appScale) / this.mShotScale);
                int i = this.mCurWidth;
                int appLength2 = this.mCurHeight;
                if (i > appLength2) {
                    this.mShotLeft = (this.mCurWidth - shotClipLength) / 2;
                    this.mShotTop = 0;
                    this.mShotRight = (this.mCurWidth + shotClipLength) / 2;
                    this.mShotBottom = this.mCurHeight;
                } else {
                    this.mShotLeft = 0;
                    this.mShotTop = (this.mCurHeight - shotClipLength) / 2;
                    this.mShotRight = this.mCurWidth;
                    this.mShotBottom = (this.mCurHeight + shotClipLength) / 2;
                }
            }
            boolean more = super.getTransformation(currentTime, outTransformation);
            return more;
        }

        @Override // android.view.animation.Animation
        protected void applyTransformation(float interpolatedTime, Transformation tr) {
            float scale = getScaleFactor();
            tr.setClipRect(this.mShotLeft, this.mShotTop, this.mShotRight, this.mShotBottom);
            if (this.mPivotX == 0.0f && this.mPivotY == 0.0f) {
                tr.getMatrix().setScale(this.mShotScale, this.mShotScale);
            } else {
                tr.getMatrix().setScale(this.mShotScale, this.mShotScale, this.mPivotX * scale, this.mPivotY * scale);
            }
        }

        @Override // android.view.animation.Animation
        public void initialize(int width, int height, int parentWidth, int parentHeight) {
            super.initialize(width, height, parentWidth, parentHeight);
            this.mPivotX = resolveSize(this.mPivotXType, this.mPivotXValue, width, parentWidth);
            this.mPivotY = resolveSize(this.mPivotYType, this.mPivotYValue, height, parentHeight);
        }
    }

    static class TmpValues {
        final Transformation transformation = new Transformation();
        final float[] floats = new float[9];

        TmpValues() {
        }
    }

    public int getDisplayRoundCornerRadius() {
        return AppTransitionInjector.DISPLAY_ROUND_CORNER_RADIUS;
    }

    public boolean isOpaqueHasVideo(DisplayContent displayContent) {
        return false;
    }

    public Animation createRotation180Exit() {
        AnimationSet set = new AnimationSet(false);
        int screenrotationduration = MiuiRotationAnimationUtils.getRotationDuration();
        RotateAnimation rotateAnimation = new RotateAnimation(0.0f, -180.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        rotateAnimation.setDuration(screenrotationduration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        set.addAnimation(rotateAnimation);
        AlphaAnimation alphaAnimation = new AlphaAnimation(1.0f, 0.0f);
        alphaAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        alphaAnimation.setDuration(screenrotationduration / 2);
        alphaAnimation.setFillAfter(true);
        alphaAnimation.setFillBefore(true);
        alphaAnimation.setFillEnabled(true);
        set.addAnimation(alphaAnimation);
        ScreenScale180Animation scalephase1 = new ScreenScale180Animation(1.0f, SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1, 0.5f, 1, 0.5f);
        scalephase1.setInterpolator(this.mQuartEaseOutInterpolator);
        scalephase1.setDuration(screenrotationduration / 3);
        scalephase1.setFillAfter(false);
        scalephase1.setFillBefore(false);
        scalephase1.setFillEnabled(true);
        set.addAnimation(scalephase1);
        ScreenScale180Animation scalephase2 = new ScreenScale180Animation(SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1.0f, 1, 0.5f, 1, 0.5f);
        scalephase2.setInterpolator(this.mSinEaseInOutInterpolator);
        scalephase2.setStartOffset(screenrotationduration / 3);
        scalephase2.setDuration((screenrotationduration * 2) / 3);
        scalephase2.setFillAfter(true);
        scalephase2.setFillBefore(false);
        scalephase2.setFillEnabled(true);
        set.addAnimation(scalephase2);
        return set;
    }

    public Animation createRotation180Enter() {
        AnimationSet set = new AnimationSet(false);
        int screenrotationduration = MiuiRotationAnimationUtils.getRotationDuration();
        RotateAnimation rotateAnimation = new RotateAnimation(180.0f, 0.0f, 1, 0.5f, 1, 0.5f);
        rotateAnimation.setInterpolator(this.mQuartEaseOutInterpolator);
        rotateAnimation.setDuration(screenrotationduration);
        rotateAnimation.setFillAfter(true);
        rotateAnimation.setFillBefore(true);
        rotateAnimation.setFillEnabled(true);
        set.addAnimation(rotateAnimation);
        ScreenScale180Animation scalephase1 = new ScreenScale180Animation(1.0f, SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1, 0.5f, 1, 0.5f);
        scalephase1.setInterpolator(this.mQuartEaseOutInterpolator);
        scalephase1.setDuration(screenrotationduration / 3);
        scalephase1.setFillAfter(false);
        scalephase1.setFillBefore(false);
        scalephase1.setFillEnabled(true);
        set.addAnimation(scalephase1);
        ScreenScale180Animation scalephase2 = new ScreenScale180Animation(SCALE_FACTOR, 1.0f, SCALE_FACTOR, 1.0f, 1, 0.5f, 1, 0.5f);
        scalephase2.setInterpolator(this.mSinEaseInOutInterpolator);
        scalephase2.setStartOffset(screenrotationduration / 3);
        scalephase2.setDuration((screenrotationduration * 2) / 3);
        scalephase2.setFillAfter(true);
        scalephase2.setFillBefore(false);
        scalephase2.setFillEnabled(true);
        set.addAnimation(scalephase2);
        return set;
    }

    private static class ScreenScale180Animation extends ScaleAnimation {
        public ScreenScale180Animation(float fromX, float toX, float fromY, float toY, int pivotXType, float pivotXValue, int pivotYType, float pivotYValue) {
            super(fromX, toX, fromY, toY, pivotXType, pivotXValue, pivotYType, pivotYValue);
        }

        @Override // android.view.animation.Animation
        public boolean getTransformation(long currentTime, Transformation outTransformation) {
            if (getDuration() != 0) {
                return super.getTransformation(currentTime, outTransformation);
            }
            return false;
        }
    }
}
