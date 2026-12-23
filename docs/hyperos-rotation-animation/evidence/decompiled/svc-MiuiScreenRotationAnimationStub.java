package com.android.server.wm;

import android.graphics.Rect;
import android.view.SurfaceControl;
import com.miui.base.MiuiStubUtil;

/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\services\classes4.dex */
public interface MiuiScreenRotationAnimationStub {

    public static class SINGLETON {
        private static final MiuiScreenRotationAnimationStub sInstance = (MiuiScreenRotationAnimationStub) MiuiStubUtil.getInstance(MiuiScreenRotationAnimationStub.class);
    }

    static MiuiScreenRotationAnimationStub get() {
        return SINGLETON.sInstance;
    }

    default int getRotationAnimationType(ActivityRecord activityRecord) {
        return -1;
    }

    default void updateRedBounds(Rect originalBounds) {
    }

    default Rect getStartRedBounds() {
        return new Rect();
    }

    default void resetRedBounds() {
    }

    default void captureSnapShotImmeidately(ActivityRecord activityRecord, DisplayContent displayContent) {
    }

    default void removeScreenshotLayer(SurfaceControl.Transaction t) {
    }
}
