package com.android.wm.shell.transition;

import android.R;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.SystemProperties;
import android.util.Slog;
import android.view.SurfaceControl;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.Animation;
import android.window.TransitionInfo;
import com.android.miui.airbnb.lottie.animation.content.PolystarContent$$ExternalSyntheticOutline0;
import com.android.wm.shell.common.transition.ScreenRotationAnimationStub;
import com.android.wm.shell.shared.TransactionPool;
import com.android.wm.shell.transition.DefaultSurfaceAnimator;
import java.lang.invoke.VarHandle;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public final class ScreenRotationAnimation {
    public static final boolean SUPPORT_CORNER;
    public static boolean sSkipScreenshot;
    public int mAnimHint;
    public SurfaceControl mAnimLeash;
    public SurfaceControl mBackColorSurface;
    public SurfaceControl mBackEffectSurface;
    public TransitionInfo.Change mChange;
    public SurfaceControl mColorOverlay;
    public Context mContext;
    public float mCornerRadius;
    public float mEndLuma;
    public int mEndRotation;
    public int mMiuiScreenRotationMode;
    public boolean mRelateSwapAnimation;
    public SurfaceControl mRootLeash;
    public Animation mRotateAlphaAnimation;
    public Animation mRotateBackgroundAnimation;
    public Animation mRotateEnterAnimation;
    public Animation mRotateExitAnimation;
    public ScreenRotationAnimationStub mSRAImpl;
    public SurfaceControl mScreenshotLayer;
    public float mStartLuma;
    public int mStartRotation;
    public SurfaceControl.Transaction mStartTransaction;
    public SurfaceControl mSurfaceControl;
    public float[] mTmpFloats;
    public TransactionPool mTransactionPool;
    public boolean mWithinApp;

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public final class LumaAnimation extends Animation {
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public final class LumaAnimationAdapter extends DefaultSurfaceAnimator.AnimationAdapter {
        public float[] mColorArray;
        public float mEndLuma;
        public AccelerateInterpolator mInterpolation;
        public float mStartLuma;

        @Override // com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter
        public final void applyTransformation(ValueAnimator valueAnimator, long j) {
            AccelerateInterpolator accelerateInterpolator = this.mInterpolation;
            float interpolation = accelerateInterpolator != null ? accelerateInterpolator.getInterpolation(valueAnimator.getAnimatedFraction()) : valueAnimator.getAnimatedFraction();
            float f = this.mStartLuma;
            float m = PolystarContent$$ExternalSyntheticOutline0.m(this.mEndLuma, f, interpolation, f);
            float[] fArr = this.mColorArray;
            fArr[0] = m;
            fArr[1] = m;
            fArr[2] = m;
            this.mTransaction.setColor(this.mLeash, fArr);
        }
    }

    static {
        boolean z = false;
        if (Math.min(SystemProperties.getInt("persist.sys.computility.cpulevel", 0), SystemProperties.getInt("persist.sys.computility.gpulevel", 0)) >= 4 && !SystemProperties.getBoolean("ro.config.disable_rotation_corner", false)) {
            z = true;
        }
        SUPPORT_CORNER = z;
    }

    public final ValueAnimator buildLumaAnimation(float f, float f2, SurfaceControl surfaceControl, float f3, boolean z) {
        Animation animation;
        long integer = (long) (this.mContext.getResources().getInteger(R.integer.device_idle_sensing_to_ms) * f3);
        LumaAnimation lumaAnimation = new LumaAnimation();
        lumaAnimation.setDuration(integer);
        if (z && (animation = this.mRotateEnterAnimation) != null) {
            lumaAnimation.setStartOffset(animation.getDuration() - integer);
        }
        LumaAnimationAdapter lumaAnimationAdapter = new LumaAnimationAdapter(surfaceControl);
        lumaAnimationAdapter.mColorArray = new float[3];
        lumaAnimationAdapter.mStartLuma = f;
        lumaAnimationAdapter.mEndLuma = f2;
        float min = Math.min(3.0f, (Math.max(0.5f, f) - 0.5f) * 10.0f);
        Slog.d("ShellTransitions", "Luma=" + f + " factor=" + min);
        lumaAnimationAdapter.mInterpolation = min > 0.5f ? new AccelerateInterpolator(min) : null;
        VarHandle.storeStoreFence();
        return DefaultSurfaceAnimator.buildSurfaceAnimation(lumaAnimation, this.mTransactionPool, lumaAnimationAdapter);
    }

    public final void kill() {
        SurfaceControl surfaceControl;
        TransactionPool transactionPool = this.mTransactionPool;
        SurfaceControl.Transaction acquire = transactionPool.acquire();
        if (this.mAnimLeash.isValid()) {
            acquire.remove(this.mAnimLeash);
        }
        SurfaceControl surfaceControl2 = this.mScreenshotLayer;
        if (surfaceControl2 != null && surfaceControl2.isValid()) {
            acquire.remove(this.mScreenshotLayer);
        }
        SurfaceControl surfaceControl3 = this.mBackColorSurface;
        if (surfaceControl3 != null && surfaceControl3.isValid()) {
            acquire.remove(this.mBackColorSurface);
        }
        SurfaceControl surfaceControl4 = this.mColorOverlay;
        if (surfaceControl4 != null && surfaceControl4.isValid()) {
            acquire.remove(this.mColorOverlay);
        }
        SurfaceControl surfaceControl5 = this.mBackEffectSurface;
        if (surfaceControl5 != null && surfaceControl5.isValid()) {
            SurfaceControl surfaceControl6 = this.mSurfaceControl;
            if (surfaceControl6 != null && surfaceControl6.isValid() && (surfaceControl = this.mRootLeash) != null && surfaceControl.isValid()) {
                acquire.reparent(this.mSurfaceControl, this.mRootLeash);
            }
            acquire.remove(this.mBackEffectSurface);
        }
        acquire.apply();
        transactionPool.release(acquire);
    }
}
