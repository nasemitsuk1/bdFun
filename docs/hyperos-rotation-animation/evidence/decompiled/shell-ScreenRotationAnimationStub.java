package com.android.wm.shell.common.transition;

import android.content.Context;
import android.view.animation.Animation;
import android.window.TransitionInfo;
import com.miui.base.MiuiStubUtil;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public interface ScreenRotationAnimationStub {
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_180 = 4;
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_90 = 2;
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_DEFAULT = 0;
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_OLD = 3;
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_PAD = 1;
    public static final int MIUI_SCREEN_ROTATION_ANIMATION_PHONE = 2;
    public static final int TYPE_APP = 2;
    public static final int TYPE_BACKGROUND = 3;
    public static final int TYPE_SCREEN_SHOT = 1;

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public interface CornerRadiiProvider {
        default float[] getCornerRadii() {
            return null;
        }
    }

    static ScreenRotationAnimationStub get() {
        return (ScreenRotationAnimationStub) MiuiStubUtil.getInstance(ScreenRotationAnimationStub.class);
    }

    default int[] getHoverAnimationResource() {
        return null;
    }

    default int getScreenRotationAnimationMode() {
        return 0;
    }

    default boolean getWithinApp() {
        return false;
    }

    default void init(Context context) {
    }

    default boolean isHoverModeAnimation() {
        return false;
    }

    default boolean isNeedBackColorLayer() {
        return false;
    }

    default boolean isValidRedBounds() {
        return false;
    }

    default Animation loadEnterAnimation(int i, int i2, int i3, int i4) {
        return null;
    }

    default Animation loadExitAnimation(int i, int i2, int i3, int i4) {
        return null;
    }

    default Animation loadRotation180Enter() {
        return null;
    }

    default Animation loadRotation180Exit() {
        return null;
    }

    default void setWithinApp(TransitionInfo transitionInfo) {
    }

    default void updateChangeInfo(TransitionInfo.Change change) {
    }

    default Animation loadEnterAnimation(int i, int i2, int i3, int i4, int i5) {
        return null;
    }

    default Animation loadExitAnimation(int i, int i2, int i3, int i4, int i5) {
        return null;
    }
}
