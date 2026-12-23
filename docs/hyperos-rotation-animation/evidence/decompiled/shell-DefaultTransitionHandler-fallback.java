package com.android.wm.shell.transition;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public final class DefaultTransitionHandler implements com.android.wm.shell.transition.Transitions.TransitionHandler {
    public static final boolean MIUI_ANIMATION_HWUI_CORNER_SUPPORTED = false;
    public final com.android.wm.shell.common.ShellExecutor mAnimExecutor;
    public android.view.animation.Animation mAnimationDimmer;
    final java.util.concurrent.ConcurrentHashMap mAnimationSize;
    public final android.content.Context mContext;
    public final android.app.admin.DevicePolicyManager mDevicePolicyManager;
    public final com.android.wm.shell.common.DisplayController mDisplayController;
    public final com.android.wm.shell.transition.DefaultTransitionHandler.AnonymousClass1 mEnterpriseResourceUpdatedReceiver;
    public android.graphics.drawable.Drawable mEnterpriseThumbnailDrawable;
    public final android.util.ArrayMap mFinishCallbacks;
    public final android.graphics.Rect mInsets;
    public final com.android.internal.jank.InteractionJankMonitor mInteractionJankMonitor;
    public final com.android.wm.shell.common.ShellExecutor mMainExecutor;
    public final android.os.Handler mMainHandler;
    public final com.android.wm.shell.RootTaskDisplayAreaOrganizer mRootTDAOrganizer;
    public final com.android.wm.shell.transition.CounterRotatorHelper mRotator;
    public final com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentTracker mRoundedContentBounds;
    public final com.android.wm.shell.shared.TransactionPool mTransactionPool;
    public final com.android.internal.policy.TransitionAnimation mTransitionAnimation;
    public float mTransitionAnimationScaleSetting;
    public final android.util.ArrayMap mTransitionAnimators;
    final java.util.concurrent.ConcurrentHashMap mTransitions;


    static {
            java.lang.String r0 = "persist.sys.device.animation_hwui_corner_supported"
            r1 = 0
            boolean r0 = android.os.SystemProperties.getBoolean(r0, r1)
            com.android.wm.shell.transition.DefaultTransitionHandler.MIUI_ANIMATION_HWUI_CORNER_SUPPORTED = r0
            return
    }

    public DefaultTransitionHandler(android.content.Context r3, com.android.wm.shell.sysui.ShellInit r4, com.android.wm.shell.common.DisplayController r5, com.android.wm.shell.common.DisplayInsetsController r6, com.android.wm.shell.shared.TransactionPool r7, com.android.wm.shell.common.ShellExecutor r8, android.os.Handler r9, com.android.wm.shell.common.ShellExecutor r10, com.android.wm.shell.RootTaskDisplayAreaOrganizer r11, com.android.internal.jank.InteractionJankMonitor r12) {
            r2 = this;
            r2.<init>()
            android.util.ArrayMap r0 = new android.util.ArrayMap
            r0.<init>()
            r2.mTransitionAnimators = r0
            android.util.ArrayMap r0 = new android.util.ArrayMap
            r0.<init>()
            r2.mFinishCallbacks = r0
            com.android.wm.shell.transition.CounterRotatorHelper r0 = new com.android.wm.shell.transition.CounterRotatorHelper
            r0.<init>()
            r2.mRotator = r0
            android.graphics.Rect r0 = new android.graphics.Rect
            r1 = 0
            r0.<init>(r1, r1, r1, r1)
            r2.mInsets = r0
            r0 = 1065353216(0x3f800000, float:1.0)
            r2.mTransitionAnimationScaleSetting = r0
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r2.mTransitions = r0
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r2.mAnimationSize = r0
            com.android.wm.shell.transition.DefaultTransitionHandler$1 r0 = new com.android.wm.shell.transition.DefaultTransitionHandler$1
            r0.<init>(r2)
            r2.mEnterpriseResourceUpdatedReceiver = r0
            r2.mDisplayController = r5
            r2.mTransactionPool = r7
            r2.mContext = r3
            r2.mMainHandler = r9
            r2.mMainExecutor = r8
            r2.mAnimExecutor = r10
            com.android.internal.policy.TransitionAnimation r7 = new com.android.internal.policy.TransitionAnimation
            java.lang.String r8 = "ShellTransitions"
            r7.<init>(r3, r1, r8)
            r2.mTransitionAnimation = r7
            android.os.UserHandle.myUserId()
            java.lang.Class<android.app.admin.DevicePolicyManager> r8 = android.app.admin.DevicePolicyManager.class
            java.lang.Object r8 = r3.getSystemService(r8)
            android.app.admin.DevicePolicyManager r8 = (android.app.admin.DevicePolicyManager) r8
            r2.mDevicePolicyManager = r8
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda0 r8 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda0
            r8.<init>(r1)
            r8.f$0 = r2
            java.lang.invoke.VarHandle.storeStoreFence()
            r4.addInitCallback(r8, r2)
            r2.mRootTDAOrganizer = r11
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r4.initContext(r3, r9)
            com.android.wm.shell.common.transition.DefaultTransitionStub r3 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r3.setTransitionAnimation(r7)
            com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentTracker r3 = new com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentTracker
            r3.<init>()
            android.util.SparseArray r4 = new android.util.SparseArray
            r4.<init>()
            r3.mPerDisplay = r4
            r3.mDisplayController = r5
            r3.mDisplayInsetsController = r6
            java.lang.invoke.VarHandle.storeStoreFence()
            r2.mRoundedContentBounds = r3
            r2.mInteractionJankMonitor = r12
            return
    }

    public static int getRotationAnimationHint(android.window.TransitionInfo.Change r18, android.window.TransitionInfo r19, com.android.wm.shell.common.DisplayController r20) {
            boolean[] r0 = com.android.internal.protolog.ProtoLogImpl_2006817261.Cache.WM_SHELL_TRANSITIONS_enabled
            r1 = 0
            boolean r2 = r0[r1]
            if (r2 == 0) goto L14
            com.android.wm.shell.protolog.ShellProtoLogGroup r3 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r6 = 0
            r8 = 0
            r4 = -7541648108389319031(0x9756af00b6753e89, double:-3.034554241152218E-196)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r3, r4, r6, r8)
        L14:
            int r2 = r18.getRotationAnimation()
            r3 = 3
            if (r2 != r3) goto L2d
            boolean r0 = r0[r1]
            if (r0 == 0) goto L2c
            com.android.wm.shell.protolog.ShellProtoLogGroup r4 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r7 = 0
            r9 = 0
            r5 = -318194249311505831(0xfb958c0420373259, double:-2.0506023081943435E287)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r4, r5, r7, r9)
        L2c:
            return r3
        L2d:
            java.util.List r2 = r19.getChanges()
            int r2 = r2.size()
            r4 = 0
            r5 = r1
            r6 = r5
            r7 = r6
            r8 = r7
        L3a:
            if (r5 >= r2) goto Le6
            java.util.List r9 = r19.getChanges()
            java.lang.Object r9 = r9.get(r5)
            android.window.TransitionInfo$Change r9 = (android.window.TransitionInfo.Change) r9
            int r10 = r9.getMode()
            r11 = 6
            if (r10 == r11) goto L4f
            goto Le2
        L4f:
            int r10 = r9.getEndRotation()
            int r11 = r9.getStartRotation()
            if (r10 != r11) goto L5b
            goto Le2
        L5b:
            int r10 = r9.getFlags()
            r10 = r10 & 32
            r11 = 1
            if (r10 == 0) goto L81
            int r9 = r9.getFlags()
            r9 = r9 & 128(0x80, float:1.8E-43)
            if (r9 == 0) goto Le2
            boolean r7 = r0[r1]
            if (r7 == 0) goto L7e
            com.android.wm.shell.protolog.ShellProtoLogGroup r12 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r15 = 0
            r17 = 0
            r13 = 7261468683300714502(0x64c5eb4b67c33806, double:2.7756874686804E177)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r12, r13, r15, r17)
        L7e:
            r7 = r11
            goto Le2
        L81:
            int r10 = r9.getFlags()
            r10 = r10 & 2
            if (r10 == 0) goto La2
            int r9 = r9.getRotationAnimation()
            if (r9 == r3) goto Le2
            boolean r7 = r0[r1]
            if (r7 == 0) goto L7e
            com.android.wm.shell.protolog.ShellProtoLogGroup r12 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r15 = 0
            r17 = 0
            r13 = 5449828478871288392(0x4ba1ae2089ee3a48, double:2.167584251648076E56)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r12, r13, r15, r17)
            goto L7e
        La2:
            android.app.ActivityManager$RunningTaskInfo r10 = r9.getTaskInfo()
            if (r10 == 0) goto Le2
            int r10 = r9.getRotationAnimation()
            android.app.ActivityManager$RunningTaskInfo r9 = r9.getTaskInfo()
            if (r4 != 0) goto Lb4
            r12 = r11
            goto Lb5
        Lb4:
            r12 = r1
        Lb5:
            if (r12 == 0) goto Lc0
            r4 = -1
            if (r10 == r4) goto Lbf
            if (r10 == r3) goto Lbf
            r4 = r9
            r8 = r10
            goto Lc0
        Lbf:
            r4 = r9
        Lc0:
            if (r10 == r3) goto Ldf
            boolean r6 = r0[r1]
            if (r6 == 0) goto Ldd
            int r6 = r9.taskId
            long r9 = (long) r6
            com.android.wm.shell.protolog.ShellProtoLogGroup r11 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            java.lang.Long r6 = java.lang.Long.valueOf(r9)
            java.lang.Object[] r16 = new java.lang.Object[]{r6}
            r12 = -2736282678145239828(0xda06c566d41934ec, double:-4.816950963731E125)
            r14 = 1
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r11, r12, r14, r16)
        Ldd:
            r6 = r1
            goto Le2
        Ldf:
            if (r12 == 0) goto Le2
            r6 = r11
        Le2:
            int r5 = r5 + 1
            goto L3a
        Le6:
            if (r6 == 0) goto L157
            if (r7 == 0) goto Leb
            goto L157
        Leb:
            int r2 = r4.displayId
            r4 = r20
            com.android.wm.shell.common.DisplayLayout r2 = r4.getDisplayLayout(r2)
            boolean r4 = r2.allowSeamlessRotationDespiteNavBarMoving()
            if (r4 == 0) goto L10b
            boolean r0 = r0[r1]
            if (r0 == 0) goto L10a
            com.android.wm.shell.protolog.ShellProtoLogGroup r4 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r7 = 0
            r9 = 0
            r5 = 6706234276054184697(0x5d11548afcc232f9, double:2.0637767652732548E140)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r4, r5, r7, r9)
        L10a:
            return r3
        L10b:
            int r4 = r2.getUpsideDownRotation()
            int r5 = r18.getStartRotation()
            if (r5 == r4) goto L146
            int r5 = r18.getEndRotation()
            if (r5 != r4) goto L11c
            goto L146
        L11c:
            boolean r2 = r2.navigationBarCanMove()
            if (r2 != 0) goto L134
            boolean r0 = r0[r1]
            if (r0 == 0) goto L157
            com.android.wm.shell.protolog.ShellProtoLogGroup r1 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r4 = 0
            r6 = 0
            r2 = 2597835766514531195(0x240d5ddd9fe73b7b, double:5.050409050821263E-135)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r1, r2, r4, r6)
            return r8
        L134:
            boolean r0 = r0[r1]
            if (r0 == 0) goto L145
            com.android.wm.shell.protolog.ShellProtoLogGroup r4 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r7 = 0
            r9 = 0
            r5 = -2751141420127473180(0xd9d1fb745e7031e4, double:-4.754907996746802E124)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r4, r5, r7, r9)
        L145:
            return r3
        L146:
            boolean r0 = r0[r1]
            if (r0 == 0) goto L157
            com.android.wm.shell.protolog.ShellProtoLogGroup r1 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r4 = 0
            r6 = 0
            r2 = 8225236208583391558(0x7225e8c0a64b3946, double:7.304539623070159E241)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r1, r2, r4, r6)
        L157:
            return r8
    }

    public static boolean isSupportedOverrideAnimation(android.window.TransitionInfo.AnimationOptions r2) {
            int r2 = r2.getType()
            r0 = 1
            if (r2 == r0) goto L1f
            r1 = 2
            if (r2 == r1) goto L1f
            r1 = 3
            if (r2 == r1) goto L1f
            r1 = 4
            if (r2 == r1) goto L1f
            r1 = 11
            if (r2 == r1) goto L1f
            r1 = 12
            if (r2 == r1) goto L1f
            r1 = 14
            if (r2 != r1) goto L1d
            goto L1f
        L1d:
            r2 = 0
            return r2
        L1f:
            return r0
    }

    public final java.util.Optional attachThumbnailAnimation(com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda1 r10, android.window.TransitionInfo.Change r11, android.window.TransitionInfo.AnimationOptions r12, float r13) {
            r9 = this;
            android.graphics.Rect r2 = r11.getEndAbsBounds()
            android.content.Context r1 = r9.mContext
            android.content.res.Resources r1 = r1.getResources()
            android.content.res.Configuration r1 = r1.getConfiguration()
            int r5 = r1.orientation
            com.android.internal.policy.TransitionAnimation r1 = r9.mTransitionAnimation
            android.graphics.Rect r3 = r9.mInsets
            android.hardware.HardwareBuffer r4 = r12.getThumbnail()
            android.graphics.Rect r7 = r12.getTransitionBounds()
            int r6 = r12.getType()
            r8 = 3
            if (r6 != r8) goto L26
            r6 = 1
        L24:
            r8 = r6
            goto L28
        L26:
            r6 = 0
            goto L24
        L28:
            r6 = 0
            android.view.animation.Animation r5 = r1.createThumbnailAspectScaleAnimationLocked(r2, r3, r4, r5, r6, r7, r8)
            android.hardware.HardwareBuffer r4 = r12.getThumbnail()
            r0 = r9
            r1 = r10
            r2 = r11
            r3 = r13
            java.util.Optional r0 = r0.startThumbnailAnimation(r1, r2, r3, r4, r5)
            return r0
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final boolean canHandleTransition(android.os.IBinder r1, android.window.TransitionInfo r2) {
            r0 = this;
            r0 = 1
            return r0
    }

    public final void endAllAnimations(java.util.List r6) {
            r5 = this;
            int r0 = r6.size()
            r1 = 1
            int r0 = r0 - r1
        L6:
            if (r0 < 0) goto L23
            java.lang.Object r2 = r6.get(r0)
            com.android.wm.shell.transition.WindowAnimation r2 = (com.android.wm.shell.transition.WindowAnimation) r2
            com.android.wm.shell.common.ShellExecutor r3 = r5.mAnimExecutor
            java.util.Objects.requireNonNull(r2)
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda0 r4 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda0
            r4.<init>(r1)
            r4.f$0 = r2
            java.lang.invoke.VarHandle.storeStoreFence()
            r3.execute(r4)
            int r0 = r0 + (-1)
            goto L6
        L23:
            return
    }

    public void finishTransition(android.os.IBinder r2, android.window.TransitionInfo r3, com.android.wm.shell.transition.Transitions.TransitionFinishCallback r4, boolean r5) {
            r1 = this;
            if (r5 == 0) goto L9
            com.android.internal.jank.InteractionJankMonitor r5 = r1.mInteractionJankMonitor
            r0 = 128(0x80, float:1.8E-43)
            r5.end(r0)
        L9:
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub r5 = com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub.getInstance()
            r5.onTransitionFinished(r3)
            android.util.ArrayMap r3 = r1.mTransitionAnimators
            r3.remove(r2)
            android.util.ArrayMap r3 = r1.mFinishCallbacks
            r3.remove(r2)
            java.util.concurrent.ConcurrentHashMap r3 = r1.mTransitions
            r3.remove(r2)
            java.util.concurrent.ConcurrentHashMap r1 = r1.mAnimationSize
            r1.remove(r2)
            r1 = 0
            r4.onTransitionFinished(r1)
            return
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final int getTransitionType() {
            r0 = this;
            r0 = 0
            return r0
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final android.window.WindowContainerTransaction handleRequest(android.os.IBinder r1, android.window.TransitionRequestInfo r2) {
            r0 = this;
            r0 = 0
            return r0
    }

    public final android.view.animation.Animation loadAnimation(int r20, android.window.TransitionInfo r21, android.window.TransitionInfo.Change r22, int r23, boolean r24) {
            r19 = this;
            r0 = r19
            r2 = r20
            r4 = r21
            r3 = r22
            int r1 = r4.getFlags()
            int r9 = r3.getMode()
            int r5 = r3.getFlags()
            boolean r6 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r2)
            boolean r7 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r9)
            android.app.ActivityManager$RunningTaskInfo r8 = r3.getTaskInfo()
            if (r8 == 0) goto L24
            r8 = 1
            goto L25
        L24:
            r8 = 0
        L25:
            android.window.TransitionInfo$AnimationOptions r12 = r3.getAnimationOptions()
            if (r12 == 0) goto L30
            int r13 = r12.getType()
            goto L31
        L30:
            r13 = 0
        L31:
            if (r12 == 0) goto L38
            int r14 = r12.getUserId()
            goto L39
        L38:
            r14 = -2
        L39:
            boolean r15 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r9)
            if (r15 == 0) goto L5f
            com.android.wm.shell.transition.CounterRotatorHelper r15 = r0.mRotator
            int r10 = r15.mLastRotationDelta
            if (r10 != 0) goto L4c
            android.graphics.Rect r10 = r3.getEndAbsBounds()
            r16 = 1
            goto L65
        L4c:
            android.graphics.Rect r10 = new android.graphics.Rect
            r16 = 1
            android.graphics.Rect r11 = r3.getEndAbsBounds()
            r10.<init>(r11)
            android.graphics.Rect r11 = r15.mLastDisplayBounds
            int r15 = r15.mLastRotationDelta
            android.util.RotationUtils.rotateBounds(r10, r11, r15)
            goto L65
        L5f:
            r16 = 1
            android.graphics.Rect r10 = r3.getEndAbsBounds()
        L65:
            boolean r11 = r4.isKeyguardGoingAway()
            if (r11 == 0) goto L7e
            com.android.internal.policy.TransitionAnimation r2 = r0.mTransitionAnimation
            r5 = r5 & 1
            if (r5 == 0) goto L74
            r5 = r16
            goto L75
        L74:
            r5 = 0
        L75:
            android.view.animation.Animation r1 = r2.loadKeyguardExitAnimation(r1, r5)
        L79:
            r14 = r3
            r11 = r4
        L7b:
            r4 = r10
            goto L269
        L7e:
            r1 = 9
            if (r2 != r1) goto L89
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            android.view.animation.Animation r1 = r1.loadKeyguardUnoccludeAnimation(r14)
            goto L79
        L89:
            r1 = r5 & 16
            if (r1 == 0) goto L9b
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            if (r6 == 0) goto L96
            android.view.animation.Animation r1 = r1.loadVoiceActivityOpenAnimation(r7, r14)
            goto L79
        L96:
            android.view.animation.Animation r1 = r1.loadVoiceActivityExitAnimation(r7, r14)
            goto L79
        L9b:
            r1 = 6
            r15 = 5
            r11 = 1065353216(0x3f800000, float:1.0)
            r17 = 0
            if (r9 != r1) goto L10a
            android.window.TransitionInfoStub$MiuiChange r1 = r3.getMiuiChange()
            if (r1 == 0) goto Lb7
            android.window.TransitionInfoStub$MiuiChange r1 = r3.getMiuiChange()
            r2 = 134217728(0x8000000, float:3.85186E-34)
            boolean r1 = r1.hasMiuiFlags(r2)
            if (r1 == 0) goto Lb7
            goto L1ef
        Lb7:
            android.app.ActivityManager$RunningTaskInfo r1 = r3.getTaskInfo()
            if (r1 == 0) goto Lc9
            android.app.ActivityManager$RunningTaskInfo r1 = r3.getTaskInfo()
            int r1 = r1.getWindowingMode()
            if (r1 != r15) goto Lc9
            goto L1ef
        Lc9:
            android.app.ActivityManager$RunningTaskInfo r1 = r3.getTaskInfo()
            if (r1 == 0) goto Le5
            android.app.ActivityManager$RunningTaskInfo r1 = r3.getTaskInfo()
            int r1 = r1.getActivityType()
            r2 = 2
            if (r1 != r2) goto Le5
            android.view.animation.AlphaAnimation r1 = new android.view.animation.AlphaAnimation
            r1.<init>(r11, r11)
            r5 = 50
            r1.setDuration(r5)
            goto L79
        Le5:
            android.app.ActivityManager$RunningTaskInfo r1 = r3.getTaskInfo()
            if (r1 == 0) goto Lfe
            android.window.TransitionInfoStub$MiuiChange r1 = r3.getMiuiChange()
            r2 = 268435456(0x10000000, float:2.524355E-29)
            boolean r1 = r1.hasMiuiFlags(r2)
            if (r1 == 0) goto Lfe
            r14 = r3
            r11 = r4
            r4 = r10
            r1 = r17
            goto L269
        Lfe:
            android.view.animation.AlphaAnimation r1 = new android.view.animation.AlphaAnimation
            r1.<init>(r11, r11)
            r5 = 336(0x150, double:1.66E-321)
            r1.setDuration(r5)
            goto L79
        L10a:
            float r1 = r0.mTransitionAnimationScaleSetting
            r18 = 0
            int r1 = (r1 > r18 ? 1 : (r1 == r18 ? 0 : -1))
            if (r1 == 0) goto L126
            com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r1 = r1.isScaleType(r4)
            if (r1 == 0) goto L126
            com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            android.view.animation.Animation r1 = r1.loadScaleAnimation(r4, r3)
            goto L79
        L126:
            if (r2 != r15) goto L132
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            android.graphics.Rect r2 = r0.mInsets
            android.view.animation.Animation r1 = r1.createRelaunchAnimation(r10, r2, r10)
            goto L79
        L132:
            r1 = r16
            if (r13 != r1) goto L13f
            if (r8 == 0) goto L142
            boolean r8 = r12.getOverrideTaskTransition()
            if (r8 == 0) goto L13f
            goto L142
        L13f:
            r11 = r3
            r8 = r4
            goto L19e
        L142:
            com.android.internal.policy.TransitionAnimation r2 = r0.mTransitionAnimation
            java.lang.String r5 = r12.getPackageName()
            if (r7 == 0) goto L14f
            int r6 = r12.getEnterResId()
            goto L153
        L14f:
            int r6 = r12.getExitResId()
        L153:
            android.view.animation.Animation r2 = r2.loadAnimationRes(r5, r6, r14)
            java.lang.StringBuilder r5 = new java.lang.StringBuilder
            java.lang.String r6 = " overrideType == ANIM_CUSTOM, load custom animation, enter="
            r5.<init>(r6)
            r5.append(r7)
            java.lang.String r6 = " a="
            r5.append(r6)
            r5.append(r2)
            java.lang.String r5 = r5.toString()
            java.lang.String r6 = "DefaultTransitionHandler"
            android.util.Slog.d(r6, r5)
            android.window.TransitionInfoStub$MiuiChange r5 = r3.getMiuiChange()
            float r5 = r5.getFloatWindowTaskScale()
            android.window.TransitionInfoStub$MiuiChange r6 = r3.getMiuiChange()
            float r6 = r6.getFloatWindowActivityRecordScale()
            float r5 = java.lang.Math.min(r5, r6)
            int r5 = (r5 > r11 ? 1 : (r5 == r11 ? 0 : -1))
            if (r5 >= 0) goto L18c
            r6 = r1
            goto L18d
        L18c:
            r6 = 0
        L18d:
            com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r3 = r2
            android.content.Context r2 = r0.mContext
            r5 = r22
            android.view.animation.Animation r1 = r1.updateAnimationIfNeed(r2, r3, r4, r5, r6)
            r11 = r4
            r14 = r5
            goto L7b
        L19e:
            r3 = 12
            if (r13 != r3) goto L1af
            if (r7 == 0) goto L1af
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            android.view.animation.Animation r1 = r1.loadCrossProfileAppEnterAnimation(r14)
        L1aa:
            r4 = r10
        L1ab:
            r14 = r11
            r11 = r8
            goto L269
        L1af:
            r3 = 11
            if (r13 != r3) goto L1c4
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            r4 = r7
            android.graphics.Rect r7 = r12.getTransitionBounds()
            r6 = r10
            r3 = r23
            r5 = r10
            android.view.animation.Animation r1 = r1.createClipRevealAnimationLocked(r2, r3, r4, r5, r6, r7)
        L1c2:
            r4 = r5
            goto L1ab
        L1c4:
            r2 = r7
            r4 = r10
            r3 = 2
            if (r13 != r3) goto L1da
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            android.graphics.Rect r6 = r12.getTransitionBounds()
            r3 = r23
            r5 = r4
            r4 = r2
            r2 = r20
            android.view.animation.Animation r1 = r1.createScaleUpAnimationLocked(r2, r3, r4, r5, r6)
            goto L1c2
        L1da:
            r10 = r4
            r4 = r2
            r2 = 3
            if (r13 == r2) goto L1e2
            r3 = 4
            if (r13 != r3) goto L1e6
        L1e2:
            r14 = r11
            r11 = r8
            goto L250
        L1e6:
            r1 = r5 & 8
            if (r1 == 0) goto L1ed
            if (r6 == 0) goto L1ed
            goto L1ef
        L1ed:
            if (r13 != r15) goto L1f0
        L1ef:
            return r17
        L1f0:
            r1 = 536870912(0x20000000, float:1.0842022E-19)
            boolean r1 = r11.hasFlags(r1)
            if (r1 == 0) goto L23e
            android.window.TransitionInfoStub$MiuiChange r1 = r11.getMiuiChange()
            boolean r1 = r1.isEmbeddedFillParent()
            if (r1 != 0) goto L23e
            boolean r1 = r11.hasFlags(r3)
            if (r1 != 0) goto L23e
            android.window.TransitionInfoStub r1 = r8.getMiuiTransitionInfo()
            boolean r1 = r1.isDisplayFolded()
            if (r1 != 0) goto L23e
            r1 = 14
            if (r13 == r1) goto L230
            r1 = 1024(0x400, float:1.435E-42)
            boolean r1 = r11.hasFlags(r1)
            if (r1 != 0) goto L230
            int r1 = r11.getMode()
            if (r1 == r2) goto L230
            int r1 = r11.getMode()
            if (r1 == r3) goto L230
            int r1 = r11.getEndWindowMode()
            if (r1 != r15) goto L23e
        L230:
            com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            java.lang.Boolean r2 = java.lang.Boolean.valueOf(r6)
            android.view.animation.Animation r1 = r1.createSpecificEmbeddedOpenAndCloseAnimation(r8, r11, r2)
            goto L1aa
        L23e:
            com.android.internal.policy.TransitionAnimation r5 = r0.mTransitionAnimation
            r1 = r20
            r4 = r23
            r6 = r24
            r2 = r8
            r3 = r11
            android.view.animation.Animation r1 = com.android.wm.shell.transition.TransitionAnimationHelper.loadAttributeAnimation(r1, r2, r3, r4, r5, r6)
            r11 = r2
            r14 = r3
            goto L7b
        L250:
            if (r13 != r2) goto L254
            r3 = r1
            goto L255
        L254:
            r3 = 0
        L255:
            com.android.internal.policy.TransitionAnimation r1 = r0.mTransitionAnimation
            android.hardware.HardwareBuffer r7 = r12.getThumbnail()
            android.graphics.Rect r8 = r12.getTransitionBounds()
            r5 = r20
            r6 = r23
            r2 = r4
            r4 = r10
            android.view.animation.Animation r1 = r1.createThumbnailEnterExitAnimationLocked(r2, r3, r4, r5, r6, r7, r8)
        L269:
            if (r1 == 0) goto L2b3
            boolean r2 = r1.isInitialized()
            if (r2 != 0) goto L2a1
            boolean r2 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r9)
            if (r2 == 0) goto L27c
            android.graphics.Rect r2 = r14.getStartAbsBounds()
            goto L280
        L27c:
            android.graphics.Rect r2 = r14.getEndAbsBounds()
        L280:
            int r3 = r2.width()
            int r2 = r2.height()
            int r5 = r4.width()
            int r4 = r4.height()
            r1.initialize(r3, r2, r5, r4)
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r2.updateTranslateAnimationIfNeeded(r11, r1, r14)
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r2.updateTranslateAnimationForFreeform(r11, r1, r14)
        L2a1:
            r2 = 1500(0x5dc, double:7.41E-321)
            r1.restrictDuration(r2)
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            float r0 = r0.mTransitionAnimationScaleSetting
            float r0 = r2.getScaleCurrentDuration(r11, r0)
            r1.scaleCurrentDuration(r0)
        L2b3:
            return r1
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final void mergeAnimation(android.os.IBinder r10, android.window.TransitionInfo r11, android.view.SurfaceControl.Transaction r12, android.view.SurfaceControl.Transaction r13, android.os.IBinder r14, com.android.wm.shell.transition.Transitions.TransitionFinishCallback r15) {
            r9 = this;
            android.util.ArrayMap r12 = r9.mTransitionAnimators
            java.lang.Object r12 = r12.get(r14)
            r5 = r12
            java.util.ArrayList r5 = (java.util.ArrayList) r5
            if (r5 != 0) goto Lc
            goto L52
        Lc:
            com.android.wm.shell.common.transition.DefaultTransitionStub r12 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r12 = r12.hasShowCoverLeash()
            if (r12 == 0) goto L1d
            java.lang.String r12 = "DefaultTransitionHandler"
            java.lang.String r13 = "When merge, swap animation is running"
            android.util.Slog.d(r12, r13)
        L1d:
            java.util.concurrent.ConcurrentHashMap r12 = r9.mAnimationSize
            java.lang.Object r12 = r12.get(r14)
            java.lang.Integer r12 = (java.lang.Integer) r12
            if (r12 != 0) goto L2a
            r12 = 0
        L28:
            r7 = r12
            goto L2f
        L2a:
            int r12 = r12.intValue()
            goto L28
        L2f:
            com.android.wm.shell.common.transition.DefaultTransitionStub r0 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            com.android.wm.shell.common.ShellExecutor r1 = r9.mAnimExecutor
            com.android.wm.shell.common.ShellExecutor r2 = r9.mMainExecutor
            java.util.concurrent.ConcurrentHashMap r12 = r9.mTransitions
            java.lang.Object r12 = r12.get(r14)
            r6 = r12
            android.window.TransitionInfo r6 = (android.window.TransitionInfo) r6
            r3 = r10
            r4 = r11
            r8 = r15
            boolean r10 = r0.mergeAnimation(r1, r2, r3, r4, r5, r6, r7, r8)
            if (r10 == 0) goto L4a
            goto L52
        L4a:
            int r10 = r4.getType()
            r11 = 1022(0x3fe, float:1.432E-42)
            if (r10 != r11) goto L53
        L52:
            return
        L53:
            r9.endAllAnimations(r5)
            return
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final void onTransitionConsumed(android.os.IBinder r1, boolean r2, android.view.SurfaceControl.Transaction r3) {
            r0 = this;
            com.android.internal.jank.InteractionJankMonitor r2 = r0.mInteractionJankMonitor
            r3 = 128(0x80, float:1.8E-43)
            r2.cancel(r3)
            android.util.ArrayMap r0 = r0.mFinishCallbacks
            r0.remove(r1)
            return
    }

    public boolean rejectValueAnimatorOnlyMergeConflictIfNeeded(android.util.ArrayMap r4, java.util.ArrayList r5, com.android.wm.shell.transition.Transitions.TransitionFinishCallback r6) {
            r3 = this;
            r0 = 0
            r1 = r0
        L2:
            int r2 = r4.size()
            if (r1 >= r2) goto L1e
            java.lang.Object r2 = r4.keyAt(r1)
            com.android.wm.shell.transition.WindowAnimation r2 = (com.android.wm.shell.transition.WindowAnimation) r2
            android.view.animation.Animation r2 = r2.mAnimation
            if (r2 != 0) goto L1b
            r3.endAllAnimations(r5)
            r3 = 0
            r6.onTransitionFinished(r3)
            r3 = 1
            return r3
        L1b:
            int r1 = r1 + 1
            goto L2
        L1e:
            return r0
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final void setAnimScaleSetting(float r1) {
            r0 = this;
            r0.mTransitionAnimationScaleSetting = r1
            com.android.wm.shell.common.transition.DefaultTransitionStub r0 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r0.setTransitionAnimationScale(r1)
            return
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final boolean startAnimation(android.os.IBinder r71, android.window.TransitionInfo r72, android.view.SurfaceControl.Transaction r73, android.view.SurfaceControl.Transaction r74, com.android.wm.shell.transition.Transitions.TransitionFinishCallback r75) {
            r70 = this;
            r0 = r70
            r7 = r71
            r11 = r72
            r1 = r73
            r8 = r74
            r9 = r75
            com.android.wm.shell.common.ShellExecutor r10 = r0.mMainExecutor
            boolean[] r16 = com.android.internal.protolog.ProtoLogImpl_2006817261.Cache.WM_SHELL_TRANSITIONS_enabled
            r12 = 0
            boolean r2 = r16[r12]
            if (r2 == 0) goto L29
            java.lang.String r2 = java.lang.String.valueOf(r11)
            com.android.wm.shell.protolog.ShellProtoLogGroup r17 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            r20 = 0
            java.lang.Object[] r22 = new java.lang.Object[]{r2}
            r18 = -1860574116773740964(0xe62de9b2d36a3e5c, double:-1.5887869653520993E184)
            com.android.internal.protolog.ProtoLogImpl_2006817261.v(r17, r18, r20, r22)
        L29:
            int r2 = r11.getType()
            r3 = 11
            r13 = 0
            r14 = 1
            if (r2 != r3) goto L47
            boolean r2 = r11.isKeyguardGoingAway()
            if (r2 != 0) goto L47
            r1.apply()
            r9.onTransitionFinished(r13)
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub r0 = com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub.getInstance()
            r0.saveLoadAnimationNullResult(r12, r11)
            return r14
        L47:
            int r2 = r11.getRootCount()
            r3 = r12
            r4 = r3
        L4d:
            com.android.wm.shell.common.DisplayController r15 = r0.mDisplayController
            if (r3 >= r2) goto L61
            android.window.TransitionInfo$Root r5 = r11.getRoot(r3)
            int r5 = r5.getDisplayId()
            boolean r5 = r15.isAnimationsDisabled(r5)
            r4 = r4 | r5
            int r3 = r3 + 1
            goto L4d
        L61:
            if (r4 != 0) goto L96
            boolean r2 = com.android.wm.shell.shared.TransitionUtil.isAllNoAnimation(r11)
            if (r2 != 0) goto L6f
            boolean r2 = com.android.wm.shell.shared.TransitionUtil.isAllStationary(r11)
            if (r2 == 0) goto L79
        L6f:
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r2 = r2.isScaleType(r11)
            if (r2 == 0) goto L96
        L79:
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r2 = r2.shouldNoAnimationForChange(r11)
            if (r2 != 0) goto L96
            int r2 = r11.getFlags()
            r3 = 1024(0x400, float:1.435E-42)
            r2 = r2 & r3
            if (r2 == 0) goto L9d
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r2 = r2.shouldApplySwapAnimation(r11)
            if (r2 != 0) goto L9d
        L96:
            r8 = r9
            r15 = r12
            r26 = r14
            r9 = r1
            goto L106b
        L9d:
            android.util.ArrayMap r2 = r0.mTransitionAnimators
            boolean r2 = r2.containsKey(r7)
            if (r2 != 0) goto L1064
            java.util.ArrayList r2 = new java.util.ArrayList
            r2.<init>()
            android.util.ArrayMap r4 = r0.mTransitionAnimators
            r4.put(r7, r2)
            android.util.ArrayMap r4 = r0.mFinishCallbacks
            r4.put(r7, r9)
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda1 r6 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda1
            r6.<init>()
            r6.f$0 = r0
            r6.f$1 = r2
            r6.f$2 = r11
            r6.f$3 = r8
            r6.f$4 = r7
            r6.f$5 = r9
            java.lang.invoke.VarHandle.storeStoreFence()
            java.util.concurrent.ConcurrentHashMap r4 = r0.mTransitions
            r4.put(r7, r11)
            android.view.animation.Animation r4 = r0.mAnimationDimmer
            if (r4 != 0) goto Ld2
            goto Ld4
        Ld2:
            r0.mAnimationDimmer = r13
        Ld4:
            int r4 = com.android.wm.shell.back.BackAnimationController$$ExternalSyntheticOutline0.m(r11, r14)
            r5 = r12
            r17 = r5
            r18 = r17
        Ldd:
            r13 = 2
            if (r4 < 0) goto L11e
            java.util.List r3 = r11.getChanges()
            java.lang.Object r3 = r3.get(r4)
            android.window.TransitionInfo$Change r3 = (android.window.TransitionInfo.Change) r3
            int r21 = r3.getFlags()
            r21 = r21 & 1
            if (r21 != 0) goto Lfa
            int r21 = r3.getFlags()
            r13 = r21 & 2
            if (r13 == 0) goto L119
        Lfa:
            int r13 = r3.getMode()
            boolean r13 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r13)
            if (r13 == 0) goto L108
            r5 = r14
            r18 = r5
            goto L119
        L108:
            int r3 = r3.getMode()
            boolean r3 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r3)
            if (r3 == 0) goto L117
            r17 = r14
            r18 = r17
            goto L119
        L117:
            r18 = r14
        L119:
            int r4 = r4 + (-1)
            r3 = 1024(0x400, float:1.435E-42)
            goto Ldd
        L11e:
            r13 = 4
            if (r5 == 0) goto L131
            if (r17 == 0) goto L131
            int r5 = r11.getType()
            boolean r5 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r5)
            if (r5 == 0) goto L12f
            r5 = r13
            goto L13e
        L12f:
            r5 = 5
            goto L13e
        L131:
            if (r5 == 0) goto L135
            r5 = 2
            goto L13e
        L135:
            if (r17 == 0) goto L139
            r5 = 3
            goto L13e
        L139:
            if (r18 == 0) goto L13d
            r5 = r14
            goto L13e
        L13d:
            r5 = r12
        L13e:
            boolean r17 = com.android.wm.shell.shared.TransitionUtil.isDreamTransition(r11)
            int r18 = com.android.wm.shell.back.BackAnimationController$$ExternalSyntheticOutline0.m(r11, r14)
            r23 = r12
            r3 = r18
            r18 = r23
        L14c:
            r12 = 6
            if (r3 < 0) goto L17d
            java.util.List r4 = r11.getChanges()
            java.lang.Object r4 = r4.get(r3)
            android.window.TransitionInfo$Change r4 = (android.window.TransitionInfo.Change) r4
            int r14 = r4.getMode()
            if (r14 != r12) goto L160
            goto L175
        L160:
            boolean r14 = r4.hasFlags(r13)
            if (r14 == 0) goto L179
            int r4 = r4.getMode()
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r4)
            if (r4 == 0) goto L173
            int r18 = r18 + 1
            goto L175
        L173:
            int r23 = r23 + 1
        L175:
            int r3 = r3 + (-1)
            r14 = 1
            goto L14c
        L179:
            r3 = 1
            r18 = 0
            goto L184
        L17d:
            int r18 = r18 + r23
            if (r18 <= 0) goto L179
            r3 = 1
            r18 = 1
        L184:
            int r4 = com.android.wm.shell.back.BackAnimationController$$ExternalSyntheticOutline0.m(r11, r3)
        L188:
            if (r4 < 0) goto L1a0
            java.util.List r3 = r11.getChanges()
            java.lang.Object r3 = r3.get(r4)
            android.window.TransitionInfo$Change r3 = (android.window.TransitionInfo.Change) r3
            android.content.ComponentName r3 = r3.getActivityComponent()
            if (r3 != 0) goto L19d
            r23 = 0
            goto L1a2
        L19d:
            int r4 = r4 + (-1)
            goto L188
        L1a0:
            r23 = 1
        L1a2:
            com.android.wm.shell.sosc.SoScUtils r3 = com.android.wm.shell.sosc.SoScUtils.getInstance()
            boolean r27 = r3.isSplitModeChangeWithRotation(r11)
            r3 = 0
        L1ab:
            java.util.List r4 = r11.getChanges()
            int r4 = r4.size()
            r14 = 32
            if (r3 >= r4) goto L1d9
            java.util.List r4 = r11.getChanges()
            java.lang.Object r4 = r4.get(r3)
            android.window.TransitionInfo$Change r4 = (android.window.TransitionInfo.Change) r4
            boolean r28 = r4.hasFlags(r14)
            if (r28 == 0) goto L1d6
            r28 = r14
            int r14 = r4.getStartRotation()
            int r4 = r4.getEndRotation()
            if (r14 == r4) goto L1d6
            r29 = 1
            goto L1dd
        L1d6:
            int r3 = r3 + 1
            goto L1ab
        L1d9:
            r28 = r14
            r29 = 0
        L1dd:
            java.util.List r3 = r11.getChanges()
            int r3 = r3.size()
            r4 = 1
            if (r3 <= r4) goto L1f0
            if (r5 == r13) goto L1f0
            r3 = 5
            if (r5 == r3) goto L1f1
            r25 = 1
            goto L1f3
        L1f0:
            r3 = 5
        L1f1:
            r25 = 0
        L1f3:
            com.android.wm.shell.multiplesplit.MultipleSplitUtils r4 = com.android.wm.shell.multiplesplit.MultipleSplitUtils.getInstance()
            boolean r30 = r4.isInQuickViewMode()
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r31 = r4.isSecondaryPageTransition(r11)
            boolean r32 = com.android.wm.shell.shared.TransitionUtil.isDisplayRotationInOpenOrClose(r11)
            r14 = 1
            int r4 = com.android.wm.shell.back.BackAnimationController$$ExternalSyntheticOutline0.m(r11, r14)
            r26 = -2147483648(0xffffffff80000000, float:-0.0)
            r13 = r4
            r34 = r26
            r4 = 0
            r26 = 0
            r35 = 0
            r36 = 0
        L218:
            java.lang.String r3 = "DefaultTransitionHandler"
            com.android.wm.shell.RootTaskDisplayAreaOrganizer r14 = r0.mRootTDAOrganizer
            com.android.wm.shell.transition.CounterRotatorHelper r12 = r0.mRotator
            r40 = r4
            if (r13 < 0) goto Lf42
            java.util.List r4 = r11.getChanges()
            java.lang.Object r4 = r4.get(r13)
            android.window.TransitionInfo$Change r4 = (android.window.TransitionInfo.Change) r4
            r8 = 268435456(0x10000000, float:2.524355E-29)
            if (r4 == 0) goto L245
            android.window.TransitionInfoStub$MiuiChange r42 = r4.getMiuiChange()
            if (r42 == 0) goto L245
            r42 = r5
            android.window.TransitionInfoStub$MiuiChange r5 = r4.getMiuiChange()
            boolean r5 = r5.hasMiuiFlags(r8)
            if (r5 == 0) goto L247
            r26 = 1
            goto L247
        L245:
            r42 = r5
        L247:
            com.android.wm.shell.common.transition.MiuiSizeCompatSwitchAnimStub r5 = com.android.wm.shell.common.transition.MiuiSizeCompatSwitchAnimStub.getInstance()
            java.util.Optional r5 = r5.buildAnimatorIfNeeded(r11, r4, r1)
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda2 r8 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda2
            r9 = 0
            r8.<init>(r9)
            r8.f$0 = r0
            r8.f$1 = r4
            r8.f$2 = r6
            r8.f$3 = r2
            java.lang.invoke.VarHandle.storeStoreFence()
            r5.ifPresent(r8)
            android.window.TransitionInfoStub$MiuiChange r5 = r4.getMiuiChange()
            if (r5 == 0) goto L276
            android.window.TransitionInfoStub$MiuiChange r5 = r4.getMiuiChange()
            r8 = 134217728(0x8000000, float:3.85186E-34)
            boolean r5 = r5.hasMiuiFlags(r8)
            if (r5 == 0) goto L276
            goto L29a
        L276:
            com.android.wm.shell.common.transition.MiuiSizeCompatSwitchAnimStub r5 = com.android.wm.shell.common.transition.MiuiSizeCompatSwitchAnimStub.getInstance()
            boolean r5 = r5.isSizeCompatSwitchFollower(r11, r4)
            if (r5 == 0) goto L281
            goto L29a
        L281:
            r5 = 16896(0x4200, float:2.3676E-41)
            boolean r5 = r4.hasAllFlags(r5)
            if (r5 == 0) goto L28a
            goto L29a
        L28a:
            r5 = 65794(0x10102, float:9.2197E-41)
            boolean r5 = r4.hasFlags(r5)
            if (r5 == 0) goto L2b4
            com.android.wm.shell.common.transition.DefaultTransitionStub r3 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r3.resetWallpaperAlphaIfNeeded(r4, r11, r1)
        L29a:
            r8 = r75
            r9 = r1
            r1 = r6
            r22 = r15
            r20 = r34
            r4 = r40
            r5 = 5
            r7 = 4
            r12 = 1
            r21 = 1024(0x400, float:1.435E-42)
            r33 = 2
            r6 = r74
            r15 = r2
            r34 = r17
            r17 = r13
            goto Lf2c
        L2b4:
            android.window.TransitionInfoStub$MiuiChange r5 = r4.getMiuiChange()
            boolean r5 = r5.isSkipHwuiCorner()
            if (r5 == 0) goto L2c1
            r52 = 1
            goto L2c3
        L2c1:
            r52 = r40
        L2c3:
            android.app.ActivityManager$RunningTaskInfo r5 = r4.getTaskInfo()
            if (r5 == 0) goto L2cc
            r24 = 1
            goto L2ce
        L2cc:
            r24 = r9
        L2ce:
            if (r24 == 0) goto L2dc
            android.app.ActivityManager$RunningTaskInfo r5 = r4.getTaskInfo()
            boolean r5 = r5.isFreeform()
            if (r5 == 0) goto L2dc
            r8 = 1
            goto L2dd
        L2dc:
            r8 = r9
        L2dd:
            int r5 = r4.getMode()
            boolean r40 = r11.isTransitInHover()
            if (r40 == 0) goto L353
            java.lang.String r9 = "ShellTransitions"
            java.lang.String r0 = "This transition involves the handling of hoverMode"
            android.util.Slog.d(r9, r0)
            int r0 = r4.getFlags()
            r9 = 512(0x200, float:7.17E-43)
            r0 = r0 & r9
            if (r0 == 0) goto L333
            android.graphics.Rect r0 = r4.getEndAbsBounds()
            android.view.SurfaceControl r3 = r4.getLeash()
            int r5 = r0.left
            float r5 = (float) r5
            int r8 = r0.top
            float r8 = (float) r8
            r1.setPosition(r3, r5, r8)
            android.view.SurfaceControl r3 = r4.getLeash()
            int r4 = r0.width()
            int r0 = r0.height()
            r1.setWindowCrop(r3, r4, r0)
        L317:
            r9 = r1
            r0 = r10
            r1 = r13
            r12 = r34
            r19 = 0
            r21 = 1024(0x400, float:1.435E-42)
            r37 = 5
            r38 = 1
            r39 = 6
            r43 = 0
            r44 = 3
            r46 = 2
            r10 = r2
            r2 = r15
            r15 = r6
        L32f:
            r6 = r74
            goto L7cd
        L333:
            int r0 = r4.getStartRotation()
            int r9 = r4.getEndRotation()
            if (r0 == r9) goto L33f
            r0 = 1
            goto L340
        L33f:
            r0 = 0
        L340:
            int r9 = r4.getFlags()
            r9 = r9 & 32
            if (r9 == 0) goto L34a
            r9 = 1
            goto L34b
        L34a:
            r9 = 0
        L34b:
            if (r0 == 0) goto L350
            if (r9 != 0) goto L353
            goto L352
        L350:
            if (r24 != 0) goto L353
        L352:
            goto L317
        L353:
            r0 = 2147483631(0x7fffffef, float:NaN)
            r9 = 6
            if (r5 != r9) goto L361
            r9 = r28
            boolean r28 = r4.hasFlags(r9)
            if (r28 != 0) goto L367
        L361:
            int r9 = r11.getType()
            if (r9 != r0) goto L381
        L367:
            int r9 = r11.getType()
            r0 = 6
            if (r9 == r0) goto L38b
            if (r18 != 0) goto L38b
            if (r27 != 0) goto L38b
            int r0 = r11.getType()
            r9 = 2147483631(0x7fffffef, float:NaN)
            if (r0 == r9) goto L38b
            if (r32 == 0) goto L37e
            goto L38b
        L37e:
            r12.handleClosingChanges(r1, r4, r11)
        L381:
            r9 = r2
            r2 = r4
            r20 = 1024(0x400, float:1.435E-42)
            r37 = 5
            r44 = 3
            goto L422
        L38b:
            int r0 = getRotationAnimationHint(r4, r11, r15)
            r9 = 3
            if (r0 != r9) goto L395
            r22 = 1
            goto L397
        L395:
            r22 = 0
        L397:
            if (r32 == 0) goto L39b
            r22 = 0
        L39b:
            if (r22 != 0) goto L419
            r9 = 2
            if (r0 == r9) goto L410
            com.android.wm.shell.common.transition.DefaultTransitionStub r9 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r9 = r9.allowDisplayRotationAnimation(r11, r4, r13)
            if (r9 == 0) goto L410
            android.window.TransitionInfoStub$MiuiChange r9 = r4.getMiuiChange()
            r45 = r0
            r0 = 2
            boolean r9 = r9.hasMiuiFlags(r0)
            if (r9 != 0) goto L410
            com.android.wm.shell.common.transition.DefaultTransitionStub r0 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r0.showCoverLeashIfNeeded(r4, r7, r11)
            if (r42 == 0) goto L3d9
            com.android.wm.shell.sosc.SoScUtils r0 = com.android.wm.shell.sosc.SoScUtils.getInstance()
            boolean r0 = r0.isSoScActive()
            if (r0 != 0) goto L3d9
            r5 = 1
        L3cb:
            r0 = r70
            r9 = r2
            r2 = r4
            r3 = r11
            r4 = r45
            r20 = 1024(0x400, float:1.435E-42)
            r37 = 5
            r44 = 3
            goto L3db
        L3d9:
            r5 = 0
            goto L3cb
        L3db:
            java.util.Optional r4 = r0.startRotationAnimation(r1, r2, r3, r4, r5, r6)
            r11 = r3
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3 r0 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3
            r0.<init>()
            r0.f$0 = r9
            java.lang.invoke.VarHandle.storeStoreFence()
            r4.ifPresent(r0)
            int r0 = r2.getEndDisplayId()
            r8 = r75
            r22 = r15
            r34 = r17
            r21 = r20
            r5 = r37
            r4 = r52
            r7 = 4
            r12 = 1
            r28 = 32
            r33 = 2
            r20 = r0
            r15 = r9
            r17 = r13
            r0 = r70
            r9 = r1
            r1 = r6
            r6 = r74
            goto Lf2c
        L410:
            r9 = r2
            r2 = r4
            r20 = 1024(0x400, float:1.435E-42)
            r37 = 5
            r44 = 3
            goto L424
        L419:
            r44 = r9
            r20 = 1024(0x400, float:1.435E-42)
            r37 = 5
            r9 = r2
            r2 = r4
            goto L424
        L422:
            r22 = 0
        L424:
            r4 = 6
            if (r5 != r4) goto L776
            if (r30 == 0) goto L455
            if (r24 == 0) goto L455
            com.android.wm.shell.multiplesplit.MultipleSplitUtils r4 = com.android.wm.shell.multiplesplit.MultipleSplitUtils.getInstance()
            android.app.ActivityManager$RunningTaskInfo r0 = r2.getTaskInfo()
            int r0 = r0.taskId
            boolean r0 = r4.isStageRoot(r0)
            if (r0 == 0) goto L455
        L43b:
            r0 = r10
            r2 = r15
            r21 = r20
            r12 = r34
            r19 = 0
            r28 = 32
            r38 = 1
            r39 = 6
            r43 = 0
            r46 = 2
            r15 = r6
            r10 = r9
            r6 = r74
            r9 = r1
            r1 = r13
            goto L7cd
        L455:
            if (r24 == 0) goto L4b6
            android.window.WindowContainerToken r0 = r2.getParent()
            if (r0 == 0) goto L4b6
            android.window.WindowContainerToken r0 = r2.getParent()
            android.window.TransitionInfo$Change r0 = r11.getChange(r0)
            if (r0 == 0) goto L4b6
            android.window.WindowContainerToken r0 = r2.getParent()
            android.window.TransitionInfo$Change r0 = r11.getChange(r0)
            android.app.ActivityManager$RunningTaskInfo r0 = r0.getTaskInfo()
            if (r0 == 0) goto L4b6
            android.app.ActivityManager$RunningTaskInfo r0 = r2.getTaskInfo()
            android.graphics.Point r0 = r0.positionInParent
            android.view.SurfaceControl r3 = r2.getLeash()
            int r4 = r0.x
            float r4 = (float) r4
            int r0 = r0.y
            float r0 = (float) r0
            r1.setPosition(r3, r4, r0)
            android.graphics.Rect r0 = r2.getEndAbsBounds()
            android.window.WindowContainerToken r3 = r2.getParent()
            android.window.TransitionInfo$Change r3 = r11.getChange(r3)
            android.graphics.Rect r3 = r3.getEndAbsBounds()
            boolean r0 = r0.equals(r3)
            if (r0 != 0) goto L43b
            android.view.SurfaceControl r0 = r2.getLeash()
            android.graphics.Rect r3 = r2.getEndAbsBounds()
            int r3 = r3.width()
            android.graphics.Rect r2 = r2.getEndAbsBounds()
            int r2 = r2.height()
            r1.setWindowCrop(r0, r3, r2)
            goto L43b
        L4b6:
            if (r24 == 0) goto L536
            android.app.ActivityManager$RunningTaskInfo r0 = r2.getTaskInfo()
            android.content.res.Configuration r0 = r0.configuration
            android.app.WindowConfiguration r0 = r0.windowConfiguration
            int r0 = r0.getWindowingMode()
            r4 = 2
            if (r0 != r4) goto L51f
            int r0 = r2.getStartRotation()
            int r5 = r2.getEndRotation()
            if (r0 == r5) goto L504
            java.lang.String r0 = "startPipRotateAnimForDisplayRotation start!"
            android.util.Slog.i(r3, r0)
            com.android.wm.shell.pip.Pip2ShellStub r8 = com.android.wm.shell.pip.Pip2ShellStub.getInstance()
            r12 = 0
            r0 = r13
            r13 = 0
            r3 = r4
            r4 = r0
            r0 = r10
            r10 = r2
            r2 = r15
            r15 = r6
            r6 = r3
            r14 = r9
            r3 = 32
            r19 = 0
            r33 = 4
            r38 = 1
            r39 = 6
            r43 = 0
            r9 = r1
            r1 = r20
            r8.startPipRotateAnimForDisplayRotation(r9, r10, r11, r12, r13, r14, r15)
            r21 = r1
            r28 = r3
            r1 = r4
            r46 = r6
            r10 = r14
            r12 = r34
            goto L32f
        L504:
            r0 = r10
            r2 = r15
            r19 = 0
            r33 = 4
            r38 = 1
            r39 = 6
            r43 = 0
            r15 = r6
            r10 = r9
            r9 = r1
            r6 = r4
            r46 = r6
            r1 = r13
            r21 = r20
            r12 = r34
            r28 = 32
            goto L32f
        L51f:
            r0 = r13
            r13 = r2
            r2 = r15
            r15 = r6
            r6 = r4
            r4 = r0
        L525:
            r0 = r10
            r3 = 32
            r19 = 0
            r39 = 6
            r43 = 0
            r10 = r9
            r9 = r1
            r1 = r20
            r20 = r12
            r12 = 1
            goto L53c
        L536:
            r4 = r13
            r13 = r2
            r2 = r15
            r15 = r6
            r6 = 2
            goto L525
        L53c:
            android.window.WindowContainerToken r21 = r13.getParent()
            if (r21 != 0) goto L572
            int r12 = com.android.wm.shell.shared.TransitionUtil.rootIndexFor(r13, r11)
            android.view.SurfaceControl r3 = r13.getLeash()
            android.graphics.Rect r1 = r13.getEndAbsBounds()
            int r1 = r1.left
            android.window.TransitionInfo$Root r33 = r11.getRoot(r12)
            android.graphics.Point r6 = r33.getOffset()
            int r6 = r6.x
            int r1 = r1 - r6
            float r1 = (float) r1
            android.graphics.Rect r6 = r13.getEndAbsBounds()
            int r6 = r6.top
            android.window.TransitionInfo$Root r12 = r11.getRoot(r12)
            android.graphics.Point r12 = r12.getOffset()
            int r12 = r12.y
            int r6 = r6 - r12
            float r6 = (float) r6
            r9.setPosition(r3, r1, r6)
            goto L587
        L572:
            android.view.SurfaceControl r1 = r13.getLeash()
            android.graphics.Point r3 = r13.getEndRelOffset()
            int r3 = r3.x
            float r3 = (float) r3
            android.graphics.Point r6 = r13.getEndRelOffset()
            int r6 = r6.y
            float r6 = (float) r6
            r9.setPosition(r1, r3, r6)
        L587:
            if (r22 != 0) goto L76a
            android.window.TransitionInfoStub$MiuiChange r1 = r13.getMiuiChange()
            r6 = 2
            boolean r1 = r1.hasMiuiFlags(r6)
            if (r1 == 0) goto L5a1
            r1 = r4
            r46 = r6
            r12 = r34
            r21 = 1024(0x400, float:1.435E-42)
            r28 = 32
            r38 = 1
            goto L32f
        L5a1:
            if (r24 != 0) goto L5b4
            r1 = 512(0x200, float:7.17E-43)
            boolean r3 = r13.hasFlags(r1)
            if (r3 == 0) goto L5cd
            r1 = 1024(0x400, float:1.435E-42)
            boolean r3 = r13.hasFlags(r1)
            if (r3 != 0) goto L5cd
            goto L5b6
        L5b4:
            r1 = 1024(0x400, float:1.435E-42)
        L5b6:
            android.view.SurfaceControl r3 = r13.getLeash()
            android.graphics.Rect r12 = r13.getEndAbsBounds()
            int r12 = r12.width()
            android.graphics.Rect r21 = r13.getEndAbsBounds()
            int r1 = r21.height()
            r9.setWindowCrop(r3, r12, r1)
        L5cd:
            android.window.WindowContainerToken r1 = r13.getParent()
            if (r1 != 0) goto L62c
            r3 = 32
            boolean r1 = r13.hasFlags(r3)
            if (r1 != 0) goto L61a
            int r1 = r13.getStartRotation()
            int r12 = r13.getEndRotation()
            if (r1 == r12) goto L61a
            r1 = r4
            r4 = 0
            r5 = 0
            r12 = r2
            r28 = r3
            r46 = r6
            r3 = r11
            r2 = r13
            r6 = r15
            r13 = r19
            r15 = r43
            r21 = 1024(0x400, float:1.435E-42)
            r11 = r1
            r1 = r9
            r9 = r0
            r0 = r70
            java.util.Optional r2 = r0.startRotationAnimation(r1, r2, r3, r4, r5, r6)
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3 r0 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3
            r0.<init>()
            r0.f$0 = r10
            java.lang.invoke.VarHandle.storeStoreFence()
            r2.ifPresent(r0)
            r0 = r9
            r2 = r12
            r12 = r34
            r38 = 1
            r9 = r1
            r15 = r6
            r1 = r11
        L615:
            r6 = r74
            r11 = r3
            goto L7cd
        L61a:
            r12 = r2
            r28 = r3
            r46 = r6
            r1 = r9
            r3 = r11
            r2 = r13
            r6 = r15
            r13 = r19
            r15 = r43
            r21 = 1024(0x400, float:1.435E-42)
        L629:
            r9 = r0
            r11 = r4
            goto L63c
        L62c:
            r12 = r2
            r46 = r6
            r1 = r9
            r3 = r11
            r2 = r13
            r6 = r15
            r13 = r19
            r15 = r43
            r21 = 1024(0x400, float:1.435E-42)
            r28 = 32
            goto L629
        L63c:
            if (r24 == 0) goto L705
            boolean r0 = android.window.TransitionInfo.isIndependent(r2, r3)
            if (r0 == 0) goto L705
            android.view.SurfaceControl r0 = r2.getSnapshot()
            if (r0 == 0) goto L705
            com.android.wm.shell.animation.SizeChangeAnimation r0 = new com.android.wm.shell.animation.SizeChangeAnimation
            android.graphics.Rect r4 = r2.getStartAbsBounds()
            android.graphics.Rect r5 = r2.getEndAbsBounds()
            r8 = 1065353216(0x3f800000, float:1.0)
            r0.<init>(r4, r5, r8)
            android.view.SurfaceControl r4 = r2.getLeash()
            android.view.SurfaceControl r5 = r2.getSnapshot()
            if (r5 == 0) goto L676
            r1.reparent(r5, r4)
            r8 = 0
            r1.setPosition(r5, r8, r8)
            boolean r14 = r0.mIsCollapsing
            if (r14 == 0) goto L672
            r1.hide(r5)
            goto L677
        L672:
            r1.show(r5)
            goto L677
        L676:
            r8 = 0
        L677:
            r1.show(r4)
            r0.apply(r1, r4, r5, r8)
            android.view.SurfaceControl r4 = r2.getLeash()
            android.view.SurfaceControl r5 = r2.getSnapshot()
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda8 r8 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda8
            r8.<init>(r15)
            android.view.SurfaceControl$Transaction r14 = new android.view.SurfaceControl$Transaction
            r14.<init>()
            android.view.Choreographer r15 = android.view.Choreographer.getInstance()
            com.android.wm.shell.animation.SizeChangeAnimation$$ExternalSyntheticLambda0 r13 = new com.android.wm.shell.animation.SizeChangeAnimation$$ExternalSyntheticLambda0
            r1 = 1
            r13.<init>(r1)
            r13.f$0 = r0
            r13.f$2 = r14
            r13.f$3 = r4
            r13.f$4 = r5
            r13.f$1 = r15
            java.lang.invoke.VarHandle.storeStoreFence()
            android.animation.ValueAnimator r15 = r0.mAnimator
            com.android.wm.shell.animation.SizeChangeAnimation$$ExternalSyntheticLambda1 r1 = new com.android.wm.shell.animation.SizeChangeAnimation$$ExternalSyntheticLambda1
            r1.<init>()
            r1.f$0 = r5
            r1.f$1 = r14
            r5 = 0
            r1.f$2 = r5
            r1.f$3 = r4
            r1.f$4 = r8
            java.lang.invoke.VarHandle.storeStoreFence()
            java.lang.ThreadLocal r4 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            r15.addUpdateListener(r13)
            com.android.wm.shell.transition.DefaultSurfaceAnimator$1 r4 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$1
            r4.<init>(r13, r15, r1)
            r15.addListener(r4)
            r13 = 400(0x190, double:1.976E-321)
            r15.setDuration(r13)
            android.view.animation.Interpolator r1 = com.android.wm.shell.shared.animation.Interpolators.EMPHASIZED
            r15.setInterpolator(r1)
            com.android.wm.shell.transition.WindowAnimation r1 = new com.android.wm.shell.transition.WindowAnimation
            android.view.animation.Animation r0 = r0.mAnimation
            r4 = 0
            r1.<init>(r2, r4, r0, r15)
            android.animation.ValueAnimator r0 = r1.mAnimator
            com.android.wm.shell.transition.WindowAnimation$1 r2 = new com.android.wm.shell.transition.WindowAnimation$1
            r2.<init>(r1, r9, r6)
            r0.addListener(r2)
            java.util.Optional r0 = java.util.Optional.of(r1)
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3 r1 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3
            r1.<init>()
            r1.f$0 = r10
            java.lang.invoke.VarHandle.storeStoreFence()
            r0.ifPresent(r1)
            r19 = r5
            r15 = r6
            r0 = r9
            r1 = r11
            r2 = r12
            r12 = r34
            r38 = 1
            r43 = 0
            r9 = r73
            goto L615
        L705:
            r19 = r13
            r4 = 0
            if (r8 == 0) goto L732
            int r0 = r2.getStartRotation()
            int r1 = r2.getEndRotation()
            if (r0 == r1) goto L732
            com.android.wm.shell.dagger.MultiTaskingControllerStub r8 = com.android.wm.shell.dagger.MultiTaskingControllerStub.getInstance()
            r0 = r12
            r12 = 0
            r13 = 0
            r15 = r6
            r14 = r10
            r1 = r11
            r38 = 1
            r43 = 0
            r6 = r74
            r10 = r2
            r11 = r3
            r2 = r0
            r0 = r9
            r9 = r73
            r8.startFreeformRotateAnimForDisplayRotation(r9, r10, r11, r12, r13, r14, r15)
            r10 = r14
        L72e:
            r12 = r34
            goto L7cd
        L732:
            r13 = r2
            r15 = r6
            r0 = r9
            r1 = r11
            r2 = r12
            r38 = 1
            r43 = 0
            r9 = r73
            r6 = r74
            r11 = r3
            android.window.TransitionInfoStub$MiuiChange r3 = r13.getMiuiChange()
            r12 = 8
            boolean r3 = r3.hasMiuiFlags(r12)
            if (r3 == 0) goto L790
            int r3 = r13.getEndFixedRotation()
            r12 = -1
            if (r3 == r12) goto L790
            com.android.wm.shell.dagger.MultiTaskingControllerStub r3 = com.android.wm.shell.dagger.MultiTaskingControllerStub.getInstance()
            int r12 = r13.getEndFixedRotation()
            r3.applyRotateAnimation(r12)
            com.android.wm.shell.pip.Pip2ShellStub r3 = com.android.wm.shell.pip.Pip2ShellStub.getInstance()
            int r12 = r13.getEndFixedRotation()
            r3.handleOrientationChange(r12)
            goto L790
        L76a:
            r6 = r74
            r1 = r4
            r21 = 1024(0x400, float:1.435E-42)
            r28 = 32
            r38 = 1
            r46 = 2
            goto L72e
        L776:
            r39 = r4
            r0 = r10
            r21 = r20
            r4 = 0
            r19 = 0
            r28 = 32
            r38 = 1
            r43 = 0
            r46 = 2
            r10 = r9
            r20 = r12
            r9 = r1
            r1 = r13
            r13 = r2
            r2 = r15
            r15 = r6
            r6 = r74
        L790:
            int r3 = r13.getEndDisplayId()
            r12 = r34
            if (r12 != r3) goto L7b0
            boolean r3 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r5)
            if (r3 == 0) goto L7a8
            com.android.wm.shell.common.transition.DefaultTransitionStub r3 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r3 = r3.hasShowCoverLeash()
            if (r3 == 0) goto L7b9
        L7a8:
            r3 = 512(0x200, float:7.17E-43)
            boolean r22 = r13.hasFlags(r3)
            if (r22 != 0) goto L7b9
        L7b0:
            r3 = 2147483632(0x7ffffff0, float:NaN)
            int r4 = r11.getType()
            if (r3 != r4) goto L7c7
        L7b9:
            boolean r3 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r5)
            if (r3 == 0) goto L7cd
            android.view.SurfaceControl r3 = r13.getLeash()
            r9.hide(r3)
            goto L7cd
        L7c7:
            boolean r3 = android.window.TransitionInfo.isIndependent(r13, r11)
            if (r3 != 0) goto L7e7
        L7cd:
            r8 = r75
            r22 = r2
            r20 = r12
            r34 = r17
            r5 = r37
            r12 = r38
            r33 = r46
            r4 = r52
            r7 = 4
            r17 = r1
            r1 = r15
            r15 = r10
            r10 = r0
            r0 = r70
            goto Lf2c
        L7e7:
            r4 = r1
            int r1 = com.android.wm.shell.transition.TransitionAnimationHelper.getTransitionTypeFromInfo(r11)
            r33 = r0
            r19 = r5
            r21 = r8
            r3 = r13
            r5 = r17
            r0 = r70
            r8 = r2
            r17 = r10
            r2 = r11
            r11 = r52
            r10 = r4
            r4 = r42
            android.view.animation.Animation r13 = r0.loadAnimation(r1, r2, r3, r4, r5)
            r34 = r4
            r4 = r1
            r1 = r2
            r2 = r34
            r34 = r5
            boolean r5 = com.android.wm.shell.shared.TransitionUtil.isOpeningMode(r19)
            if (r5 == 0) goto L821
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub r5 = com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub.getInstance()
            r37 = r4
            if (r13 == 0) goto L81c
            r4 = 1
            goto L81d
        L81c:
            r4 = 0
        L81d:
            r5.saveLoadAnimationNullResult(r4, r3)
            goto L823
        L821:
            r37 = r4
        L823:
            if (r13 == 0) goto Lee0
            if (r24 == 0) goto L82e
            android.app.ActivityManager$RunningTaskInfo r4 = r3.getTaskInfo()
            int r4 = r4.displayId
            goto L83a
        L82e:
            int r4 = com.android.wm.shell.shared.TransitionUtil.rootIndexFor(r3, r1)
            android.window.TransitionInfo$Root r4 = r1.getRoot(r4)
            int r4 = r4.getDisplayId()
        L83a:
            android.content.Context r4 = r8.getDisplayContext(r4)
            if (r4 == 0) goto L852
            android.content.res.Resources r5 = r4.getResources()
            android.content.res.Configuration r5 = r5.getConfiguration()
            boolean r5 = r5.isScreenRound()
            if (r5 == 0) goto L852
            r5 = 1
            r13.setHasRoundedCorners(r5)
        L852:
            if (r24 == 0) goto L96d
            int r5 = r3.getFlags()
            r41 = r4
            r4 = 4
            r5 = r5 & r4
            if (r5 == 0) goto L85f
            goto L882
        L85f:
            boolean r5 = com.android.wm.shell.shared.TransitionUtil.isOpenOrCloseMode(r19)
            if (r5 == 0) goto L882
            int r5 = r1.getType()
            boolean r5 = com.android.wm.shell.shared.TransitionUtil.isOpenOrCloseMode(r5)
            if (r5 == 0) goto L882
            if (r2 != 0) goto L882
            if (r25 == 0) goto L882
            android.app.ActivityThread r5 = android.app.ActivityThread.currentActivityThread()
            android.content.Context r5 = r5.getSystemUiContext()
            r4 = 17171236(0x1060324, float:2.4614166E-38)
            int r35 = r5.getColor(r4)
        L882:
            r4 = 2
            if (r2 != r4) goto L8ba
            int r4 = r1.getType()
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r4)
            if (r4 == 0) goto L8ba
            java.util.List r4 = r1.getChanges()
            int r4 = r4.size()
            int r5 = r4 + 1
            boolean r21 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r19)
            if (r21 == 0) goto L8a9
            int r5 = r5 - r10
            android.view.SurfaceControl r4 = r3.getLeash()
            r9.setLayer(r4, r5)
            goto L96f
        L8a9:
            boolean r21 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r21 == 0) goto L96f
            int r5 = r5 + r4
            int r5 = r5 - r10
            android.view.SurfaceControl r4 = r3.getLeash()
            r9.setLayer(r4, r5)
            goto L96f
        L8ba:
            boolean r4 = com.android.wm.shell.transition.TransitionAnimationHelper.isCoveredByOpaqueFullscreenChange(r1, r3)
            if (r4 != 0) goto L8de
            if (r21 == 0) goto L8de
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isOpeningMode(r37)
            if (r4 == 0) goto L8de
            int r4 = r3.getMode()
            r5 = 4
            if (r4 != r5) goto L8de
            android.app.ActivityManager$RunningTaskInfo r4 = r3.getTaskInfo()
            int r4 = r4.displayId
            android.view.SurfaceControl r5 = r3.getLeash()
            r14.reparentToDisplayArea(r4, r5, r9)
            goto L96f
        L8de:
            if (r18 == 0) goto L904
            int r4 = r1.getType()
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r4)
            if (r4 == 0) goto L904
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r4 == 0) goto L904
            java.util.List r4 = r1.getChanges()
            int r4 = r4.size()
            int r5 = r4 + 1
            int r5 = r5 + r4
            int r5 = r5 - r10
            android.view.SurfaceControl r4 = r3.getLeash()
            r9.setLayer(r4, r5)
            goto L96f
        L904:
            r4 = 3
            if (r2 != r4) goto L93b
            int r4 = r1.getType()
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r4)
            if (r4 == 0) goto L93b
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r4 == 0) goto L93b
            android.app.ActivityManager$RunningTaskInfo r4 = r3.getTaskInfo()
            if (r4 == 0) goto L93b
            android.app.ActivityManager$RunningTaskInfo r4 = r3.getTaskInfo()
            int r4 = r4.getActivityType()
            r5 = 2
            if (r4 != r5) goto L93b
            java.util.List r4 = r1.getChanges()
            int r4 = r4.size()
            r5 = 1
            int r4 = r4 + r5
            int r4 = r4 - r10
            android.view.SurfaceControl r5 = r3.getLeash()
            r9.setLayer(r5, r4)
            goto L96f
        L93b:
            int r4 = r13.getZAdjustment()
            r5 = 1
            if (r4 != r5) goto L96f
            android.window.TransitionInfoStub$MiuiChange r4 = r3.getMiuiChange()
            boolean r4 = r4.isAllowModifyAnimation()
            if (r4 == 0) goto L96f
            int r4 = r1.getType()
            boolean r4 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r4)
            if (r4 == 0) goto L96f
            java.util.List r4 = r1.getChanges()
            int r4 = r4.size()
            int r5 = r4 + 1
            int r5 = r5 + r4
            r38 = 1
            int r5 = r5 + 1
            android.view.SurfaceControl r4 = r3.getLeash()
            r9.setLayer(r4, r5)
            goto L96f
        L96d:
            r41 = r4
        L96f:
            boolean r4 = r13.hasRoundedCorners()
            if (r4 == 0) goto L9b5
            if (r41 == 0) goto L9b5
            android.window.TransitionInfoStub r4 = r1.getMiuiTransitionInfo()
            boolean r4 = r4.isInNoAnimationDisplay()
            if (r4 == 0) goto L982
            goto L9b5
        L982:
            if (r24 == 0) goto L9ac
            android.window.TransitionInfoStub$MiuiChange r4 = r3.getMiuiChange()
            r5 = 268435456(0x10000000, float:2.524355E-29)
            boolean r4 = r4.hasMiuiFlags(r5)
            if (r4 == 0) goto L9ac
            com.android.wm.shell.multiplesplit.MultipleSplitUtils r4 = com.android.wm.shell.multiplesplit.MultipleSplitUtils.getInstance()
            boolean r4 = r4.isMultipleSplitActive()
            if (r4 == 0) goto L9a4
            com.android.wm.shell.multiplesplit.MultipleSplitUtils r4 = com.android.wm.shell.multiplesplit.MultipleSplitUtils.getInstance()
            int r4 = r4.getMultiSplitRadius()
            float r4 = (float) r4
            goto L9a6
        L9a4:
            r4 = 1102053376(0x41b00000, float:22.0)
        L9a6:
            r42 = r2
            r2 = 5
        L9a9:
            r53 = 0
            goto L9fe
        L9ac:
            if (r24 != 0) goto L9ba
            int r4 = r3.getEndWindowMode()
            r5 = 6
            if (r4 != r5) goto L9bb
        L9b5:
            r42 = r2
            r2 = 5
        L9b8:
            r4 = 0
            goto L9a9
        L9ba:
            r5 = 6
        L9bb:
            if (r24 != 0) goto L9ec
            int r4 = r3.getEndWindowMode()
            r42 = r2
            r2 = 5
            if (r4 != r2) goto L9ef
            android.content.ComponentName r4 = r3.getActivityComponent()
            if (r4 != 0) goto L9d4
            r4 = 512(0x200, float:7.17E-43)
            boolean r4 = r3.hasFlags(r4)
            if (r4 == 0) goto L9ef
        L9d4:
            if (r11 == 0) goto L9d7
            goto L9b8
        L9d7:
            android.content.ComponentName r4 = r3.getActivityComponent()
            com.android.wm.shell.common.transition.DefaultTransitionStub r5 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            if (r4 == 0) goto L9e6
            java.lang.String r4 = r4.getClassName()
            goto L9e7
        L9e6:
            r4 = 0
        L9e7:
            float r4 = r5.getFreeformWindowCornerRadius(r4)
            goto L9a9
        L9ec:
            r42 = r2
            r2 = 5
        L9ef:
            android.view.RoundedCorners r4 = com.android.wm.shell.common.transition.MiuiTransitionUtils.getDisplayRoundedCorners(r41)
            float r5 = com.android.internal.policy.ScreenDecorationsUtils.getMiuiWindowCornerRadius(r41)
            float[] r4 = com.android.wm.shell.common.transition.MiuiTransitionUtils.roundedCornersToFloatArray(r4)
            r53 = r4
            r4 = r5
        L9fe:
            if (r25 == 0) goto La1c
            boolean r5 = r13.getShowBackdrop()
            if (r5 != 0) goto La07
            goto La1c
        La07:
            int r5 = r13.getBackdropColor()
            if (r5 == 0) goto La12
            int r35 = r13.getBackdropColor()
            goto La1c
        La12:
            int r5 = r3.getBackgroundColor()
            if (r5 == 0) goto La1c
            int r35 = r3.getBackgroundColor()
        La1c:
            android.window.TransitionInfoStub r5 = r1.getMiuiTransitionInfo()
            boolean r5 = r5.isDisplayFolded()
            if (r5 != 0) goto La54
            r5 = 536870912(0x20000000, float:1.0842022E-19)
            boolean r5 = r3.hasFlags(r5)
            if (r5 == 0) goto La54
            java.util.List r5 = r1.getChanges()
            java.util.Iterator r5 = r5.iterator()
        La36:
            boolean r21 = r5.hasNext()
            if (r21 == 0) goto La54
            java.lang.Object r21 = r5.next()
            r2 = r21
            android.window.TransitionInfo$Change r2 = (android.window.TransitionInfo.Change) r2
            r21 = r5
            r5 = 1024(0x400, float:1.435E-42)
            boolean r2 = r2.hasFlags(r5)
            if (r2 == 0) goto La50
            r2 = 1
            goto La57
        La50:
            r5 = r21
            r2 = 5
            goto La36
        La54:
            r5 = 1024(0x400, float:1.435E-42)
            r2 = 0
        La57:
            int r5 = r1.getType()
            r22 = r2
            r2 = 1
            if (r5 == r2) goto La6d
            r2 = 3
            if (r5 == r2) goto La6d
            r2 = 2
            if (r5 == r2) goto La6d
            r2 = 4
            if (r5 != r2) goto La6a
            goto La6e
        La6a:
            r41 = r8
            goto Lac5
        La6d:
            r2 = 4
        La6e:
            boolean r5 = r3.hasFlags(r2)
            if (r5 != 0) goto La6a
            if (r22 != 0) goto La6a
            boolean r2 = r13 instanceof android.view.animation.AnimationSet
            if (r2 == 0) goto Lab5
            r2 = r13
            android.view.animation.AnimationSet r2 = (android.view.animation.AnimationSet) r2
            java.util.List r2 = r2.getAnimations()
            if (r2 == 0) goto La6a
            int r5 = r2.size()
            if (r5 <= 0) goto La6a
            java.util.Iterator r2 = r2.iterator()
        La8d:
            boolean r5 = r2.hasNext()
            if (r5 == 0) goto La6a
            java.lang.Object r5 = r2.next()
            android.view.animation.Animation r5 = (android.view.animation.Animation) r5
            r40 = r2
            android.view.animation.Animation r2 = r0.mAnimationDimmer
            if (r2 == 0) goto Laa0
            goto La6a
        Laa0:
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r41 = r8
            android.view.SurfaceControl r8 = r3.getLeash()
            android.view.animation.Animation r2 = r2.dimAnimationDimmerAboveIfNeeded(r5, r8, r9)
            r0.mAnimationDimmer = r2
            r2 = r40
            r8 = r41
            goto La8d
        Lab5:
            r41 = r8
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            android.view.SurfaceControl r5 = r3.getLeash()
            android.view.animation.Animation r2 = r2.dimAnimationDimmerAboveIfNeeded(r13, r5, r9)
            r0.mAnimationDimmer = r2
        Lac5:
            if (r24 != 0) goto Lae0
            int r2 = r1.getType()
            r5 = 1
            if (r2 == r5) goto Lad7
            int r2 = r1.getType()
            r8 = 2
            if (r2 != r8) goto Lae2
        Lad5:
            r2 = 4
            goto Lad9
        Lad7:
            r8 = 2
            goto Lad5
        Lad9:
            boolean r38 = r3.hasFlags(r2)
            if (r38 != 0) goto Lae4
            goto Lae2
        Lae0:
            r5 = 1
            r8 = 2
        Lae2:
            if (r22 == 0) goto Lb31
        Lae4:
            boolean r2 = r13 instanceof android.view.animation.AnimationSet
            if (r2 == 0) goto Lb23
            r2 = r13
            android.view.animation.AnimationSet r2 = (android.view.animation.AnimationSet) r2
            java.util.List r2 = r2.getAnimations()
            if (r2 == 0) goto Lb31
            int r22 = r2.size()
            if (r22 <= 0) goto Lb31
            java.util.Iterator r2 = r2.iterator()
        Lafb:
            boolean r22 = r2.hasNext()
            if (r22 == 0) goto Lb31
            java.lang.Object r22 = r2.next()
            r5 = r22
            android.view.animation.Animation r5 = (android.view.animation.Animation) r5
            android.view.animation.Animation r8 = r0.mAnimationDimmer
            if (r8 == 0) goto Lb0e
            goto Lb31
        Lb0e:
            com.android.wm.shell.common.transition.DefaultTransitionStub r8 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r22 = r2
            android.view.SurfaceControl r2 = r1.getRootLeash()
            android.view.animation.Animation r2 = r8.dimAnimationDimmerBelowIfNeeded(r5, r9, r2)
            r0.mAnimationDimmer = r2
            r2 = r22
            r5 = 1
            r8 = 2
            goto Lafb
        Lb23:
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            android.view.SurfaceControl r5 = r1.getRootLeash()
            android.view.animation.Animation r2 = r2.dimAnimationDimmerBelowIfNeeded(r13, r9, r5)
            r0.mAnimationDimmer = r2
        Lb31:
            boolean r2 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r2 == 0) goto Lb62
            android.graphics.Rect r2 = new android.graphics.Rect
            r5 = r20
            int r8 = r5.mLastRotationDelta
            if (r8 != 0) goto Lb48
            android.graphics.Rect r8 = r3.getEndAbsBounds()
            r59 = r13
            r20 = r15
            goto Lb5c
        Lb48:
            android.graphics.Rect r8 = new android.graphics.Rect
            r59 = r13
            android.graphics.Rect r13 = r3.getEndAbsBounds()
            r8.<init>(r13)
            android.graphics.Rect r13 = r5.mLastDisplayBounds
            r20 = r15
            int r15 = r5.mLastRotationDelta
            android.util.RotationUtils.rotateBounds(r8, r13, r15)
        Lb5c:
            r2.<init>(r8)
        Lb5f:
            r13 = r2
            r2 = 0
            goto Lb72
        Lb62:
            r59 = r13
            r5 = r20
            r20 = r15
            android.graphics.Rect r2 = new android.graphics.Rect
            android.graphics.Rect r8 = r3.getEndAbsBounds()
            r2.<init>(r8)
            goto Lb5f
        Lb72:
            r13.offsetTo(r2, r2)
            android.window.TransitionInfo$Root r8 = com.android.wm.shell.shared.TransitionUtil.getRootFor(r3, r1)
            android.graphics.Rect r15 = r3.getEndAbsBounds()
            boolean r22 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r22 == 0) goto Lb8c
            android.graphics.Rect r22 = r3.getStartAbsBounds()
        Lb87:
            r2 = r22
            r22 = r8
            goto Lb91
        Lb8c:
            android.graphics.Rect r22 = r3.getEndAbsBounds()
            goto Lb87
        Lb91:
            android.graphics.Point r8 = new android.graphics.Point
            r48 = r4
            if (r26 == 0) goto Lb9c
            int r4 = r2.left
        Lb99:
            r40 = r4
            goto Lb9f
        Lb9c:
            int r4 = r15.left
            goto Lb99
        Lb9f:
            android.graphics.Point r4 = r22.getOffset()
            int r4 = r4.x
            int r4 = r40 - r4
            if (r26 == 0) goto Lbac
            int r2 = r2.top
            goto Lbae
        Lbac:
            int r2 = r15.top
        Lbae:
            android.graphics.Point r15 = r22.getOffset()
            int r15 = r15.y
            int r2 = r2 - r15
            r8.<init>(r4, r2)
            android.content.ComponentName r2 = r3.getActivityComponent()
            if (r2 == 0) goto Lbc0
            r2 = 1
            goto Lbc1
        Lbc0:
            r2 = 0
        Lbc1:
            if (r2 == 0) goto Lbdf
            int r4 = r8.x
            android.graphics.Point r15 = r3.getEndRelOffset()
            int r15 = r15.x
            int r4 = java.lang.Math.max(r4, r15)
            r8.x = r4
            int r4 = r8.y
            android.graphics.Point r15 = r3.getEndRelOffset()
            int r15 = r15.y
            int r4 = java.lang.Math.max(r4, r15)
            r8.y = r4
        Lbdf:
            r4 = 1536(0x600, float:2.152E-42)
            boolean r15 = r3.hasAllFlags(r4)
            if (r15 == 0) goto Lc12
            android.window.WindowContainerToken r15 = r3.getParent()
            if (r15 == 0) goto Lc12
            android.window.WindowContainerToken r15 = r3.getParent()
            android.window.TransitionInfo$Change r15 = r1.getChange(r15)
            if (r15 == 0) goto Lc12
            if (r29 == 0) goto Lc12
            com.android.wm.shell.sosc.SoScUtils r15 = com.android.wm.shell.sosc.SoScUtils.getInstance()
            boolean r15 = r15.isSoScActive()
            if (r15 == 0) goto Lc12
            android.graphics.Point r15 = r3.getEndRelOffset()
            int r15 = r15.x
            android.graphics.Point r4 = r3.getEndRelOffset()
            int r4 = r4.y
            r8.set(r15, r4)
        Lc12:
            if (r24 != 0) goto Lc3c
            int r4 = r59.getExtensionEdges()
            if (r4 == 0) goto Lc3c
            r4 = 1536(0x600, float:2.152E-42)
            boolean r4 = r3.hasFlags(r4)
            if (r4 == 0) goto Lc3c
            r4 = 4
            boolean r15 = r3.hasFlags(r4)
            if (r15 != 0) goto Lc3c
            android.view.SurfaceControl r15 = r3.getLeash()
            int r4 = r59.getExtensionEdges()
            r9.setEdgeExtensionEffect(r15, r4)
            android.view.SurfaceControl r4 = r3.getLeash()
            r15 = 0
            r6.setEdgeExtensionEffect(r4, r15)
        Lc3c:
            if (r2 == 0) goto Lc50
            if (r23 != 0) goto Lc50
            int r4 = r5.mLastRotationDelta
            if (r4 == 0) goto Lc57
            android.util.ArrayMap r4 = r5.mRotatorMap
            android.window.WindowContainerToken r5 = r3.getParent()
            boolean r4 = r4.containsKey(r5)
            if (r4 == 0) goto Lc57
        Lc50:
            r40 = r2
            r4 = 0
            r5 = 0
            r15 = 0
            goto Lce9
        Lc57:
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            int r5 = r3.getEndDisplayId()
            if (r12 != r5) goto Lc63
            r5 = 1
            goto Lc64
        Lc63:
            r5 = 0
        Lc64:
            boolean r4 = r4.cauUseActivityWrap(r3, r1, r5)
            if (r4 == 0) goto Lc50
            android.content.ComponentName r4 = r3.getActivityComponent()
            boolean r4 = android.window.WindowManagerStub.isHyperHomeComponent(r4)
            if (r4 == 0) goto Lc76
            r4 = 0
            goto Lc86
        Lc76:
            java.util.List r4 = r1.getChanges()
            int r4 = r4.size()
            int r5 = r1.getType()
            int r4 = com.android.wm.shell.shared.TransitionUtil.calculateAnimLayer(r3, r10, r4, r5)
        Lc86:
            android.view.SurfaceControl$Builder r5 = new android.view.SurfaceControl$Builder
            r5.<init>()
            java.lang.StringBuilder r15 = new java.lang.StringBuilder
            r40 = r2
            java.lang.String r2 = "Transition ActivityWrap: "
            r15.<init>(r2)
            android.content.ComponentName r2 = r3.getActivityComponent()
            java.lang.String r2 = r2.toShortString()
            r15.append(r2)
            java.lang.String r2 = r15.toString()
            android.view.SurfaceControl$Builder r2 = r5.setName(r2)
            android.view.SurfaceControl r5 = r22.getLeash()
            android.view.SurfaceControl$Builder r2 = r2.setParent(r5)
            java.lang.String r5 = "DefaultTransitionHandler.startAnimation"
            android.view.SurfaceControl$Builder r2 = r2.setCallsite(r5)
            android.view.SurfaceControl$Builder r2 = r2.setContainerLayer()
            android.view.SurfaceControl r2 = r2.build()
            r9.setCrop(r2, r13)
            int r5 = r8.x
            float r5 = (float) r5
            int r15 = r8.y
            float r15 = (float) r15
            r9.setPosition(r2, r5, r15)
            r9.setLayer(r2, r4)
            r9.show(r2)
            android.view.SurfaceControl r4 = r3.getLeash()
            r9.reparent(r4, r2)
            android.view.SurfaceControl r4 = r3.getLeash()
            r5 = 0
            r9.setPosition(r4, r5, r5)
            r4 = 0
            r8.set(r4, r4)
            r15 = 0
            r6.reparent(r2, r15)
            r2.release()
        Lce9:
            float r2 = r0.mTransitionAnimationScaleSetting
            int r2 = (r2 > r5 ? 1 : (r2 == r5 ? 0 : -1))
            if (r2 == 0) goto Lcf6
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r2.prepareScaleAnimation(r1, r3, r9, r7)
        Lcf6:
            r56 = r15
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub$SecondPageAnimSurfaceRequest r15 = new com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub$SecondPageAnimSurfaceRequest
            boolean r2 = com.android.wm.shell.transition.DefaultTransitionHandler.MIUI_ANIMATION_HWUI_CORNER_SUPPORTED
            if (r31 == 0) goto Ld04
            if (r2 == 0) goto Ld04
            r5 = 1
        Ld01:
            r4 = r48
            goto Ld06
        Ld04:
            r5 = r4
            goto Ld01
        Ld06:
            r15.<init>(r5, r11, r4, r14)
            r61 = r8
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub r8 = com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub.getInstance()
            r5 = r10
            r10 = 1
            r14 = r12
            android.graphics.Point r12 = r3.getEndRelOffset()
            r1 = r17
            r17 = r5
            r5 = r1
            r52 = r11
            r1 = r20
            r22 = r41
            r7 = 3
            r21 = 1024(0x400, float:1.435E-42)
            r11 = r3
            r20 = r14
            r3 = r33
            r33 = 2
            r14 = r9
            r9 = r59
            r8.addSecondPageAnimSurface(r9, r10, r11, r12, r13, r14, r15)
            r10 = r11
            r9 = r14
            if (r24 != 0) goto Ld41
            if (r40 != 0) goto Ld41
            boolean r8 = r10.isInMiuiSizeCompatMode()
            if (r8 != 0) goto Ld3e
            goto Ld41
        Ld3e:
            r11 = 5
            r12 = 1
            goto Ld69
        Ld41:
            boolean r8 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r19)
            if (r8 != 0) goto Ld3e
            r8 = r19
            r12 = 1
            if (r8 == r7) goto Ld51
            if (r8 != r12) goto Ld4f
            goto Ld51
        Ld4f:
            r11 = 5
            goto Ld58
        Ld51:
            int r8 = r10.getEndWindowMode()
            r11 = 5
            if (r8 == r11) goto Ld69
        Ld58:
            int r8 = r10.getEndDisplayId()
            com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentTracker r14 = r0.mRoundedContentBounds
            android.util.SparseArray r14 = r14.mPerDisplay
            java.lang.Object r8 = r14.get(r8)
            com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentPerDisplay r8 = (com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay) r8
            r49 = r8
            goto Ld6b
        Ld69:
            r49 = 0
        Ld6b:
            com.android.wm.shell.shared.TransactionPool r8 = r0.mTransactionPool
            if (r31 == 0) goto Ldac
            if (r2 == 0) goto Ldac
            android.view.SurfaceControl r45 = r10.getLeash()
            android.window.WindowContainerToken r50 = r10.getContainer()
            boolean r2 = r15.mHwuiCornerTakenOver
            java.lang.ThreadLocal r14 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r43 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            com.android.wm.shell.RootTaskDisplayAreaOrganizer r14 = r0.mRootTDAOrganizer
            r54 = r2
            r48 = r4
            r47 = r13
            r51 = r14
            r44 = r59
            r46 = r61
            r43.<init>(r44, r45, r46, r47, r48, r49, r50, r51, r52, r53, r54)
            r13 = r43
            r2 = r44
            android.animation.ValueAnimator r8 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r2, r8, r13)
            com.android.wm.shell.transition.WindowAnimation r13 = new com.android.wm.shell.transition.WindowAnimation
            r13.<init>(r10, r4, r2, r8)
            if (r3 == 0) goto Lda9
            android.animation.ValueAnimator r8 = r13.mAnimator
            com.android.wm.shell.transition.WindowAnimation$1 r14 = new com.android.wm.shell.transition.WindowAnimation$1
            r14.<init>(r13, r3, r1)
            r8.addListener(r14)
        Lda9:
            r8 = r13
            r13 = r2
            goto Lde4
        Ldac:
            r2 = r59
            android.view.SurfaceControl r60 = r10.getLeash()
            java.lang.ThreadLocal r14 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r58 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r65 = 0
            r66 = 0
            r67 = 1
            r69 = 0
            r59 = r2
            r63 = r4
            r62 = r13
            r64 = r49
            r68 = r53
            r58.<init>(r59, r60, r61, r62, r63, r64, r65, r66, r67, r68, r69)
            r2 = r58
            r13 = r59
            android.animation.ValueAnimator r2 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r13, r8, r2)
            com.android.wm.shell.transition.WindowAnimation r8 = new com.android.wm.shell.transition.WindowAnimation
            r8.<init>(r10, r4, r13, r2)
            if (r3 == 0) goto Lde4
            android.animation.ValueAnimator r2 = r8.mAnimator
            com.android.wm.shell.transition.WindowAnimation$1 r14 = new com.android.wm.shell.transition.WindowAnimation$1
            r14.<init>(r8, r3, r1)
            r2.addListener(r14)
        Lde4:
            r5.add(r8)
            android.window.TransitionInfo$AnimationOptions r2 = r10.getAnimationOptions()
            if (r2 == 0) goto Leb1
            int r8 = r10.getMode()
            boolean r8 = com.android.wm.shell.shared.TransitionUtil.isOpeningType(r8)
            int r14 = r10.getMode()
            boolean r14 = com.android.wm.shell.shared.TransitionUtil.isClosingType(r14)
            if (r8 == 0) goto Le87
            int r8 = r2.getType()
            r14 = 12
            if (r8 != r14) goto Le68
            android.graphics.Rect r2 = r10.getEndAbsBounds()
            r8 = 4096(0x1000, float:5.74E-42)
            boolean r8 = r10.hasFlags(r8)
            if (r8 == 0) goto Le1d
            android.content.Context r8 = r0.mContext
            r14 = 17302471(0x10803c7, float:2.4981965E-38)
            android.graphics.drawable.Drawable r8 = r8.getDrawable(r14)
            goto Le29
        Le1d:
            r8 = 8192(0x2000, float:1.148E-41)
            boolean r8 = r10.hasFlags(r8)
            if (r8 == 0) goto Le28
            android.graphics.drawable.Drawable r8 = r0.mEnterpriseThumbnailDrawable
            goto Le29
        Le28:
            r8 = 0
        Le29:
            if (r8 != 0) goto Le3a
            java.util.Optional r2 = java.util.Optional.empty()
        Le2f:
            r8 = r75
            r15 = r5
            r4 = r10
            r5 = r11
            r7 = 4
            r11 = r72
            r10 = r3
            goto Lea3
        Le3a:
            com.android.internal.policy.TransitionAnimation r14 = r0.mTransitionAnimation
            android.hardware.HardwareBuffer r8 = r14.createCrossProfileAppsThumbnail(r8, r2)
            if (r8 != 0) goto Le47
            java.util.Optional r2 = java.util.Optional.empty()
            goto Le2f
        Le47:
            com.android.internal.policy.TransitionAnimation r14 = r0.mTransitionAnimation
            android.view.animation.Animation r2 = r14.createCrossProfileAppsThumbnailAnimationLocked(r2)
            r15 = r5
            r37 = r11
            r55 = 4
            r57 = 0
            r11 = r72
            r5 = r2
            r2 = r10
            r10 = r3
            r3 = r4
            r4 = r8
            r8 = r75
            java.util.Optional r3 = r0.startThumbnailAnimation(r1, r2, r3, r4, r5)
            r4 = r2
            r2 = r3
        Le63:
            r5 = r37
            r7 = r55
            goto Lea3
        Le68:
            r8 = r10
            r10 = r3
            r3 = r4
            r4 = r8
            r8 = r75
            r15 = r5
            r37 = r11
            r55 = 4
            r57 = 0
            r11 = r72
            int r5 = r2.getType()
            if (r5 != r7) goto Le82
            java.util.Optional r2 = r0.attachThumbnailAnimation(r1, r4, r2, r3)
            goto Le63
        Le82:
            r5 = r37
            r7 = r55
            goto Le9f
        Le87:
            r7 = r10
            r10 = r3
            r3 = r4
            r4 = r7
            r8 = r75
            r15 = r5
            r5 = r11
            r7 = 4
            r11 = r72
            if (r14 == 0) goto Le9f
            int r14 = r2.getType()
            if (r14 != r7) goto Le9f
            java.util.Optional r2 = r0.attachThumbnailAnimation(r1, r4, r2, r3)
            goto Lea3
        Le9f:
            java.util.Optional r2 = java.util.Optional.empty()
        Lea3:
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3 r3 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda3
            r3.<init>()
            r3.f$0 = r15
            java.lang.invoke.VarHandle.storeStoreFence()
            r2.ifPresent(r3)
            goto Leba
        Leb1:
            r8 = r75
            r15 = r5
            r4 = r10
            r5 = r11
            r7 = 4
            r11 = r72
            r10 = r3
        Leba:
            boolean r2 = r13.getShowBackdrop()
            if (r2 == 0) goto Lf1b
            android.sizecompat.MiuiAppSizeCompatModeStub r2 = android.sizecompat.MiuiAppSizeCompatModeStub.get()
            boolean r2 = r2.isFlip()
            if (r2 == 0) goto Ledd
            java.util.List r2 = r11.getChanges()
            int r2 = r2.size()
            if (r2 != r12) goto Ledd
            boolean r2 = r4.hasFlags(r7)
            if (r2 == 0) goto Ledd
            r36 = 0
            goto Lf1b
        Ledd:
            r36 = r12
            goto Lf1b
        Lee0:
            r42 = r2
            r4 = r3
            r22 = r8
            r52 = r11
            r20 = r12
            r5 = 5
            r7 = 4
            r12 = 1
            r21 = 1024(0x400, float:1.435E-42)
            r8 = r75
            r11 = r1
            r1 = r15
            r15 = r17
            r17 = r10
            r10 = r33
            r33 = 2
            int r2 = r4.getEndWindowMode()
            if (r2 != r5) goto Lf1b
            int r2 = r4.getMode()
            if (r2 != r12) goto Lf1b
            android.view.SurfaceControl r2 = r4.getLeash()
            android.graphics.Rect r3 = r4.getStartAbsBounds()
            int r3 = r3.left
            float r3 = (float) r3
            android.graphics.Rect r14 = r4.getStartAbsBounds()
            int r14 = r14.top
            float r14 = (float) r14
            r9.setPosition(r2, r3, r14)
        Lf1b:
            com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            java.util.List r3 = r11.getChanges()
            int r3 = r3.size()
            r2.updateAlphaIfNeeded(r9, r13, r4, r3)
            r4 = r52
        Lf2c:
            int r13 = r17 + (-1)
            r2 = r6
            r6 = r1
            r1 = r9
            r9 = r8
            r8 = r2
            r7 = r71
            r14 = r12
            r2 = r15
            r15 = r22
            r17 = r34
            r5 = r42
            r12 = 6
            r34 = r20
            goto L218
        Lf42:
            r15 = r2
            r6 = r8
            r8 = r9
            r5 = r12
            r12 = 1
            r33 = 2
            r37 = 5
            r9 = r1
            if (r35 == 0) goto Lf5b
            com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r1 = r1.isCompatibilityMode()
            if (r1 != 0) goto Lf5f
            if (r36 == 0) goto Lf5b
            goto Lf5f
        Lf5b:
            r26 = r12
            goto L1020
        Lf5f:
            android.graphics.Color r1 = android.graphics.Color.valueOf(r35)
            float r2 = r1.red()
            float r4 = r1.green()
            float r1 = r1.blue()
            r7 = 3
            float[] r7 = new float[r7]
            r10 = 0
            r7[r10] = r2
            r7[r12] = r4
            r7[r33] = r1
            java.util.List r1 = r11.getChanges()
            java.util.Iterator r1 = r1.iterator()
            r2 = r10
        Lf82:
            boolean r4 = r1.hasNext()
            if (r4 == 0) goto Lfa5
            java.lang.Object r4 = r1.next()
            android.window.TransitionInfo$Change r4 = (android.window.TransitionInfo.Change) r4
            android.app.ActivityManager$RunningTaskInfo r13 = r4.getTaskInfo()
            if (r13 == 0) goto Lfa1
            android.app.ActivityManager$RunningTaskInfo r4 = r4.getTaskInfo()
            int r4 = r4.getWindowingMode()
            r13 = 6
            if (r4 != r13) goto Lfa2
            r4 = r12
            goto Lfa3
        Lfa1:
            r13 = 6
        Lfa2:
            r4 = r10
        Lfa3:
            r2 = r2 | r4
            goto Lf82
        Lfa5:
            r1 = r10
        Lfa6:
            int r4 = r11.getRootCount()
            if (r1 >= r4) goto Lf5b
            android.window.TransitionInfo$Root r4 = r11.getRoot(r1)
            int r4 = r4.getDisplayId()
            android.view.SurfaceControl$Builder r13 = new android.view.SurfaceControl$Builder
            r13.<init>()
            r26 = r12
            java.lang.StringBuilder r12 = new java.lang.StringBuilder
            java.lang.String r10 = "animation-background for #"
            r12.<init>(r10)
            int r10 = r11.getDebugId()
            r12.append(r10)
            java.lang.String r10 = r12.toString()
            android.view.SurfaceControl$Builder r10 = r13.setName(r10)
            android.view.SurfaceControl$Builder r10 = r10.setCallsite(r3)
            android.view.SurfaceControl$Builder r10 = r10.setColorLayer()
            android.window.TransitionInfo$Root r12 = r11.getRoot(r1)
            android.view.SurfaceControl r12 = r12.getLeash()
            android.view.SurfaceControl$Builder r10 = r10.setParent(r12)
            android.view.SurfaceControl r10 = r10.build()
            android.view.SurfaceControl$Transaction r12 = r9.setColor(r10, r7)
            r13 = -1
            android.view.SurfaceControl$Transaction r12 = r12.setLayer(r10, r13)
            r12.show(r10)
            if (r2 == 0) goto Lffa
            r14.relZToDisplayArea(r4, r10, r9, r13)     // Catch: java.util.NoSuchElementException -> Lffc
        Lffa:
            r12 = r14
            goto L1016
        Lffc:
            boolean r12 = r16[r37]
            if (r12 == 0) goto Lffa
            r12 = r14
            long r13 = (long) r4
            com.android.wm.shell.protolog.ShellProtoLogGroup r17 = com.android.wm.shell.protolog.ShellProtoLogGroup.WM_SHELL_TRANSITIONS
            java.lang.Long r4 = java.lang.Long.valueOf(r13)
            java.lang.Object[] r22 = new java.lang.Object[]{r4}
            r18 = 12109505223802670(0x2b0587e5453f2e, double:7.515633321417627E-308)
            r20 = 1
            com.android.internal.protolog.ProtoLogImpl_2006817261.wtf(r17, r18, r20, r22)
        L1016:
            r6.remove(r10)
            int r1 = r1 + 1
            r14 = r12
            r12 = r26
            r10 = 0
            goto Lfa6
        L1020:
            com.android.wm.shell.sosc.SoScUtils r1 = com.android.wm.shell.sosc.SoScUtils.getInstance()
            r1.adjustDockSurfaceForTransition(r11, r9, r6)
            r9.apply()
            boolean r1 = r15.isEmpty()
            if (r1 != 0) goto L1051
            java.util.concurrent.ConcurrentHashMap r2 = r0.mAnimationSize
            int r3 = r15.size()
            java.lang.Integer r3 = java.lang.Integer.valueOf(r3)
            r7 = r71
            r2.put(r7, r3)
            com.android.wm.shell.common.ShellExecutor r2 = r0.mAnimExecutor
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda4 r3 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda4
            r3.<init>()
            r3.f$0 = r15
            r3.f$1 = r11
            java.lang.invoke.VarHandle.storeStoreFence()
            r2.execute(r3)
            goto L1053
        L1051:
            r7 = r71
        L1053:
            r5.cleanUp(r6)
            android.window.TransitionMetrics r2 = android.window.TransitionMetrics.getInstance()
            r2.reportAnimationStart(r7)
            if (r1 == 0) goto L1063
            r15 = 0
            r0.finishTransition(r7, r11, r8, r15)
        L1063:
            return r26
        L1064:
            r15 = r12
            java.lang.String r0 = "Got a duplicate startAnimation call for "
            com.android.wm.shell.transition.Transitions$$ExternalSyntheticBUOutline0.m(r7, r0)
            return r15
        L106b:
            r9.apply()
            r13 = 0
            r8.onTransitionFinished(r13)
            com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub r0 = com.android.wm.shell.common.animation.SecondPageAnimSpeedShellControllerStub.getInstance()
            r0.saveLoadAnimationNullResult(r15, r11)
            return r26
    }

    @Override // com.android.wm.shell.transition.Transitions.TransitionHandler
    public final boolean startAnimation(android.os.IBinder r1, android.window.TransitionInfo r2, com.android.wm.shell.transition.TransitionDispatchState r3, android.view.SurfaceControl.Transaction r4, android.view.SurfaceControl.Transaction r5, com.android.wm.shell.transition.Transitions.TransitionFinishCallback r6) {
            r0 = this;
            if (r2 != 0) goto L4
            r0 = 0
            return r0
        L4:
            r3 = r2
            r2 = r1
            r1 = r0
            r1.startAnimation(r2, r3, r4, r5, r6)
            r0 = 1
            return r0
    }

    public final java.util.Optional startRotationAnimation(android.view.SurfaceControl.Transaction r30, android.window.TransitionInfo.Change r31, android.window.TransitionInfo r32, int r33, int r34, com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda1 r35) {
            r29 = this;
            r1 = r29
            r2 = r30
            r3 = r31
            r8 = r32
            int r0 = com.android.wm.shell.shared.TransitionUtil.rootIndexFor(r31, r32)
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r4 = com.android.wm.shell.common.transition.ScreenRotationAnimationStub.get()
            r4.setWithinApp(r8)
            android.window.TransitionInfoStub r4 = r8.getMiuiTransitionInfo()
            boolean r4 = r4.getRelateSwapAnimation()
            com.android.wm.shell.transition.ScreenRotationAnimation.sSkipScreenshot = r4
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r9 = 1
            r4.reportRotationAnimationState(r9)
            com.android.wm.shell.transition.ScreenRotationAnimation r10 = new com.android.wm.shell.transition.ScreenRotationAnimation
            android.content.Context r4 = r1.mContext
            android.window.TransitionInfo$Root r0 = r8.getRoot(r0)
            android.view.SurfaceControl r5 = r0.getLeash()
            java.lang.String r11 = "ShellTransitions"
            r10.<init>()
            r0 = 9
            float[] r0 = new float[r0]
            r10.mTmpFloats = r0
            r12 = 0
            r10.mRelateSwapAnimation = r12
            r10.mContext = r4
            com.android.wm.shell.shared.TransactionPool r0 = r1.mTransactionPool
            r10.mTransactionPool = r0
            r0 = r33
            r10.mAnimHint = r0
            r10.mChange = r3
            r10.mStartTransaction = r2
            android.view.SurfaceControl r0 = r3.getLeash()
            r10.mSurfaceControl = r0
            r10.mRootLeash = r5
            android.graphics.Rect r4 = r3.getStartAbsBounds()
            int r13 = r4.width()
            android.graphics.Rect r4 = r3.getStartAbsBounds()
            int r14 = r4.height()
            android.graphics.Rect r4 = r3.getEndAbsBounds()
            int r15 = r4.width()
            android.graphics.Rect r4 = r3.getEndAbsBounds()
            int r4 = r4.height()
            int r6 = r3.getStartRotation()
            r10.mStartRotation = r6
            int r7 = r3.getEndRotation()
            r10.mEndRotation = r7
            android.view.SurfaceControl$Builder r12 = new android.view.SurfaceControl$Builder
            r12.<init>()
            android.view.SurfaceControl$Builder r12 = r12.setParent(r5)
            android.view.SurfaceControl$Builder r12 = r12.setEffectLayer()
            java.lang.String r9 = "ShellRotationAnimation"
            android.view.SurfaceControl$Builder r12 = r12.setCallsite(r9)
            java.lang.String r8 = "Animation leash of screenshot rotation"
            android.view.SurfaceControl$Builder r8 = r12.setName(r8)
            if (r15 <= r13) goto L9e
            r12 = 1
            goto L9f
        L9e:
            r12 = 0
        L9f:
            if (r4 <= r14) goto La3
            r1 = 1
            goto La4
        La3:
            r1 = 0
        La4:
            if (r12 != r1) goto Lba
            if (r15 != r13) goto Laa
            if (r4 == r14) goto Lba
        Laa:
            int r1 = r3.getFlags()
            r1 = r1 & 32
            if (r1 == 0) goto Lba
            android.content.ComponentName r1 = r3.getActivityComponent()
            if (r1 != 0) goto Lba
            r1 = 1
            goto Lbb
        Lba:
            r1 = 0
        Lbb:
            r12 = 0
            if (r1 == 0) goto Lc9
            android.view.SurfaceControl$Builder r8 = r8.setParent(r12)
            android.view.SurfaceControl r8 = r8.build()
            r10.mAnimLeash = r8
            goto Lcf
        Lc9:
            android.view.SurfaceControl r8 = r8.build()
            r10.mAnimLeash = r8
        Lcf:
            if (r6 == r7) goto Ld3
            r8 = 1
            goto Ld4
        Ld3:
            r8 = 0
        Ld4:
            r18 = 1036831949(0x3dcccccd, float:0.1)
            android.view.SurfaceControl r21 = r3.getSnapshot()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r21 != 0) goto L116
            boolean r21 = com.android.wm.shell.transition.ScreenRotationAnimation.sSkipScreenshot     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r21 == 0) goto L116
            android.view.SurfaceControl$Builder r0 = new android.view.SurfaceControl$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r12 = r10.mAnimLeash     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setParent(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setBLASTLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setCallsite(r9)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r12 = "EmptyRotationLayer"
            android.view.SurfaceControl$Builder r0 = r0.setName(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mScreenshotLayer = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r12 = r10.mAnimLeash     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.reparent(r0, r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 0
            r10.mStartLuma = r12     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r0 = "Skip screenshot for swap screen"
            android.util.Slog.w(r11, r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L10d:
            r22 = r1
            r23 = r8
            goto L1f6
        L113:
            r0 = move-exception
            goto L3ae
        L116:
            android.view.SurfaceControl r12 = r3.getSnapshot()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r12 == 0) goto L12e
            android.view.SurfaceControl r0 = r3.getSnapshot()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mScreenshotLayer = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r12 = r10.mAnimLeash     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.reparent(r0, r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r0 = r3.getSnapshotLuma()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mStartLuma = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            goto L10d
        L12e:
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r12 = new android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12.<init>(r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r22 = r1
            r1 = 1
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r0 = r12.setSecureContentPolicy(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r0 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r0 = r0.setProtectedContentPolicy(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r0 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.graphics.Rect r1 = new android.graphics.Rect     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 0
            r1.<init>(r12, r12, r13, r14)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r0 = r0.setSourceCrop(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r0 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r1 = 1
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r0 = r0.setPreserveDisplayColors(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r0 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r0 = r0.setNeedCaptureDimming(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r0 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$LayerCaptureArgs r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer r1 = android.window.ScreenCaptureInternal.captureLayers(r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r1 != 0) goto L174
            java.lang.String r0 = "Unable to take screenshot of display"
            android.util.Slog.w(r11, r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.invoke.VarHandle.storeStoreFence()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r1 = r4
            r8 = r6
            r9 = r7
        L170:
            r16 = 0
            goto L457
        L174:
            android.view.SurfaceControl$Builder r0 = new android.view.SurfaceControl$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r12 = r10.mAnimLeash     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setParent(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setBLASTLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            boolean r12 = r1.containsSecureLayers()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setSecure(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            android.view.SurfaceControl$Builder r0 = r0.setOpaque(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setCallsite(r9)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r12 = "RotationLayer"
            android.view.SurfaceControl$Builder r0 = r0.setName(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mScreenshotLayer = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            com.xiaomi.screenprojection.IMiuiScreenProjectionStub r12 = com.xiaomi.screenprojection.IMiuiScreenProjectionStub.getInstance()     // Catch: java.lang.Exception -> L1c3
            boolean r23 = r3.isScreenProjectionPrivace()     // Catch: java.lang.Exception -> L1c3
            if (r23 == 0) goto L1c0
            if (r0 == 0) goto L1c0
            r23 = r8
            android.view.SurfaceControl$Transaction r8 = new android.view.SurfaceControl$Transaction     // Catch: java.lang.Exception -> L1be
            r8.<init>()     // Catch: java.lang.Exception -> L1be
            int r12 = r12.getExtraScreenProjectFlag()     // Catch: java.lang.Exception -> L1be
            r8.setMiVisibleStateForDisplay(r0, r12)     // Catch: java.lang.Exception -> L1be
            r8.apply()     // Catch: java.lang.Exception -> L1be
            goto L1cb
        L1be:
            r0 = move-exception
            goto L1c6
        L1c0:
            r23 = r8
            goto L1cb
        L1c3:
            r0 = move-exception
            r23 = r8
        L1c6:
            java.lang.String r8 = "getMiuiInScreeningSettingsKey exception:"
            android.util.Slog.w(r11, r8, r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L1cb:
            android.view.SurfaceControl r0 = r10.mScreenshotLayer     // Catch: android.view.Surface.OutOfResourcesException -> L113
            com.android.internal.policy.TransitionAnimation.configureScreenshotLayer(r2, r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.hardware.HardwareBuffer r0 = r1.getHardwareBuffer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r8 = r10.mScreenshotLayer     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.show(r8)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            int r8 = r10.mAnimHint     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            if (r8 == r12) goto L1e4
            r12 = 2
            if (r8 != r12) goto L1e2
            goto L1e4
        L1e2:
            r8 = 0
            goto L1e5
        L1e4:
            r8 = 1
        L1e5:
            if (r8 != 0) goto L1f3
            android.graphics.ColorSpace r1 = r1.getColorSpace()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r8 = r10.mSurfaceControl     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r1 = com.android.internal.policy.TransitionAnimation.getBorderLuma(r0, r1, r8)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mStartLuma = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L1f3:
            r0.close()     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L1f6:
            if (r23 == 0) goto L240
            r17 = 1
            r0 = r34 & 1
            if (r0 == 0) goto L240
            boolean r0 = com.android.wm.shell.transition.ScreenRotationAnimation.sSkipScreenshot     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r0 != 0) goto L240
            android.view.SurfaceControl$Builder r0 = new android.view.SurfaceControl$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setCallsite(r9)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setParent(r5)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setEffectLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            android.view.SurfaceControl$Builder r0 = r0.setOpaque(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r1 = "BackEffect"
            android.view.SurfaceControl$Builder r0 = r0.setName(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mBackEffectSurface = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r1 = r10.mSurfaceControl     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.reparent(r1, r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r1 = r10.mStartLuma     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r8 = 3
            float[] r12 = new float[r8]     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r16 = 0
            r12[r16] = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r17 = 1
            r12[r17] = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r20 = 2
            r12[r20] = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.setColor(r0, r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.show(r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L240:
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r0 = com.android.wm.shell.common.transition.ScreenRotationAnimationStub.get()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mSRAImpl = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.content.Context r1 = r10.mContext     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.init(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            boolean r1 = r0.getWithinApp()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mWithinApp = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            int r1 = r0.getScreenRotationAnimationMode()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mMiuiScreenRotationMode = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            boolean r1 = com.android.wm.shell.transition.ScreenRotationAnimation.SUPPORT_CORNER     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r1 == 0) goto L262
            android.content.Context r1 = r10.mContext     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r1 = com.android.internal.policy.ScreenDecorationsUtils.getMiuiWindowCornerRadius(r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            goto L263
        L262:
            r1 = 0
        L263:
            r10.mCornerRadius = r1     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.updateChangeInfo(r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r10.mAnimLeash
            if (r22 == 0) goto L273
            r1 = 2147483647(0x7fffffff, float:NaN)
            r2.setLayer(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            goto L279
        L273:
            r1 = 2010000(0x1eab90, float:2.81661E-39)
            r2.setLayer(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L279:
            android.view.SurfaceControl r0 = r10.mAnimLeash     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.show(r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r10.mBackEffectSurface     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r0 == 0) goto L283
            goto L285
        L283:
            android.view.SurfaceControl r0 = r10.mSurfaceControl     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L285:
            android.graphics.Rect r1 = new android.graphics.Rect     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 0
            r1.<init>(r12, r12, r15, r4)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.setCrop(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r23 == 0) goto L3b3
            int r0 = r10.mAnimHint     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            if (r0 == r12) goto L29b
            r12 = 2
            if (r0 != r12) goto L299
            goto L29b
        L299:
            r0 = 0
            goto L29c
        L29b:
            r0 = 1
        L29c:
            if (r0 != 0) goto L3b3
            int r0 = r3.getEndDisplayId()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.util.List r1 = r32.getChanges()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            int r1 = r1.size()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r3 = 0
        L2ab:
            if (r3 >= r1) goto L2d9
            java.util.List r8 = r32.getChanges()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.Object r8 = r8.get(r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.window.TransitionInfo$Change r8 = (android.window.TransitionInfo.Change) r8     // Catch: android.view.Surface.OutOfResourcesException -> L113
            int r12 = r8.getEndDisplayId()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r12 == r0) goto L2be
            goto L2d6
        L2be:
            boolean r12 = r8.isInMiuiSizeCompatMode()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r12 == 0) goto L2c6
            goto L3b3
        L2c6:
            android.app.ActivityManager$RunningTaskInfo r8 = r8.getTaskInfo()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r8 == 0) goto L2d6
            android.app.AppCompatTaskInfo r8 = r8.appCompatTaskInfo     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r8 == 0) goto L2d6
            boolean r8 = r8.topActivityInMiuiSizeCompat     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r8 == 0) goto L2d6
            goto L3b3
        L2d6:
            int r3 = r3 + 1
            goto L2ab
        L2d9:
            boolean r0 = r10.mWithinApp     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r0 == 0) goto L2f0
            int r0 = android.util.RotationUtils.deltaRotation(r7, r6)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 2
            if (r0 == r12) goto L3b3
            boolean r0 = r10.mWithinApp     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r0 == 0) goto L3b3
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r0 = r10.mSRAImpl     // Catch: android.view.Surface.OutOfResourcesException -> L113
            boolean r0 = r0.isNeedBackColorLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r0 == 0) goto L3b3
        L2f0:
            float r0 = r10.mStartLuma     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r8 = 3
            float[] r1 = new float[r8]     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r16 = 0
            r1[r16] = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r17 = 1
            r1[r17] = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r20 = 2
            r1[r20] = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = new android.view.SurfaceControl$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setParent(r5)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setColorLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            android.view.SurfaceControl$Builder r0 = r0.setOpaque(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setCallsite(r9)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r3 = "BackColorSurface"
            android.view.SurfaceControl$Builder r0 = r0.setName(r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mBackColorSurface = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r3 = -1
            r2.setLayer(r0, r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r3 = r10.mSurfaceControl     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r3 = com.android.internal.policy.TransitionAnimation.getBorderLuma(r3, r15, r4)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mEndLuma = r3     // Catch: android.view.Surface.OutOfResourcesException -> L113
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r8 = r10.mSRAImpl     // Catch: android.view.Surface.OutOfResourcesException -> L113
            boolean r8 = r8.isValidRedBounds()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            if (r8 == 0) goto L35b
            float r8 = r10.mStartLuma     // Catch: android.view.Surface.OutOfResourcesException -> L113
            int r8 = (r8 > r18 ? 1 : (r8 == r18 ? 0 : -1))
            if (r8 < 0) goto L346
            int r8 = (r3 > r18 ? 1 : (r3 == r18 ? 0 : -1))
            if (r8 >= 0) goto L342
            goto L346
        L342:
            r31 = 1065353216(0x3f800000, float:1.0)
        L344:
            r12 = 3
            goto L349
        L346:
            r31 = 0
            goto L344
        L349:
            float[] r8 = new float[r12]     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r16 = 0
            r8[r16] = r31     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r17 = 1
            r8[r17] = r31     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r20 = 2
            r8[r20] = r31     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.setColor(r0, r8)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            goto L35e
        L35b:
            r2.setColor(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
        L35e:
            java.lang.StringBuilder r8 = new java.lang.StringBuilder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r8.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r12 = "mBackColorSurface init. mStartLuma = "
            r8.append(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            float r12 = r10.mStartLuma     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r8.append(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r12 = "mEndLuma =  "
            r8.append(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r8.append(r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r3 = r8.toString()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.util.Slog.d(r11, r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.show(r0)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = new android.view.SurfaceControl$Builder     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r0.<init>()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setCallsite(r9)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setParent(r5)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl$Builder r0 = r0.setColorLayer()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r12 = 1
            android.view.SurfaceControl$Builder r0 = r0.setOpaque(r12)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            java.lang.String r3 = "ColorOverlay"
            android.view.SurfaceControl$Builder r0 = r0.setName(r3)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            android.view.SurfaceControl r0 = r0.build()     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r10.mColorOverlay = r0     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.setColor(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r1 = 2009999(0x1eab8f, float:2.816609E-39)
            r2.setLayer(r0, r1)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            r2.setWindowCrop(r0, r15, r4)     // Catch: android.view.Surface.OutOfResourcesException -> L113
            goto L3b3
        L3ae:
            java.lang.String r1 = "Unable to allocate freeze surface"
            android.util.Slog.w(r11, r1, r0)
        L3b3:
            float[] r0 = r10.mTmpFloats
            android.view.SurfaceControl r1 = r10.mScreenshotLayer
            if (r1 != 0) goto L3be
            r1 = r4
            r8 = r6
            r9 = r7
            goto L438
        L3be:
            android.graphics.Matrix r1 = new android.graphics.Matrix
            r1.<init>()
            int r3 = android.util.RotationUtils.deltaRotation(r7, r6)
            if (r3 == 0) goto L3f5
            r12 = 1
            if (r3 == r12) goto L3ea
            r12 = 2
            if (r3 == r12) goto L3de
            r8 = 3
            if (r3 == r8) goto L3d3
            goto L412
        L3d3:
            r3 = 1132920832(0x43870000, float:270.0)
            r12 = 0
            r1.setRotate(r3, r12, r12)
            float r3 = (float) r13
            r1.postTranslate(r12, r3)
            goto L412
        L3de:
            r12 = 0
            r3 = 1127481344(0x43340000, float:180.0)
            r1.setRotate(r3, r12, r12)
            float r3 = (float) r13
            float r5 = (float) r14
            r1.postTranslate(r3, r5)
            goto L412
        L3ea:
            r12 = 0
            r3 = 1119092736(0x42b40000, float:90.0)
            r1.setRotate(r3, r12, r12)
            float r3 = (float) r14
            r1.postTranslate(r3, r12)
            goto L412
        L3f5:
            if (r15 <= r13) goto L3f9
            r3 = 1
            goto L3fa
        L3f9:
            r3 = 0
        L3fa:
            if (r4 <= r14) goto L3fe
            r5 = 1
            goto L3ff
        L3fe:
            r5 = 0
        L3ff:
            if (r3 != r5) goto L412
            if (r15 != r13) goto L405
            if (r4 == r14) goto L412
        L405:
            float r3 = (float) r15
            float r5 = (float) r13
            float r3 = r3 / r5
            float r5 = (float) r4
            float r8 = (float) r14
            float r5 = r5 / r8
            float r3 = java.lang.Math.max(r3, r5)
            r1.setScale(r3, r3)
        L412:
            r1.getValues(r0)
            r20 = 2
            r1 = r0[r20]
            r3 = 5
            r3 = r0[r3]
            android.view.SurfaceControl r5 = r10.mScreenshotLayer
            r2.setPosition(r5, r1, r3)
            android.view.SurfaceControl r3 = r10.mScreenshotLayer
            r1 = r4
            r16 = 0
            r4 = r0[r16]
            r8 = 3
            r5 = r0[r8]
            r8 = r6
            r17 = 1
            r6 = r0[r17]
            r9 = 4
            r0 = r0[r9]
            r9 = r7
            r7 = r0
            r2.setMatrix(r3, r4, r5, r6, r7)
        L438:
            com.android.wm.shell.common.transition.DefaultTransitionStub r0 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r0 = r0.hasShowCoverLeash()
            if (r0 == 0) goto L452
            android.view.SurfaceControl r0 = r10.mAnimLeash
            r12 = 0
            r2.setAlpha(r0, r12)
            android.view.SurfaceControl r0 = r10.mAnimLeash
            r2.show(r0)
            java.lang.String r0 = "Need swap animation, hide shell RotationLayer"
            android.util.Slog.d(r11, r0)
        L452:
            java.lang.invoke.VarHandle.storeStoreFence()
            goto L170
        L457:
            com.android.wm.shell.transition.ScreenRotationAnimation.sSkipScreenshot = r16
            android.window.TransitionInfoStub r0 = r32.getMiuiTransitionInfo()
            boolean r0 = r0.getRelateSwapAnimation()
            r10.mRelateSwapAnimation = r0
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda10 r0 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda10
            r0.<init>()
            r0.f$0 = r10
            r2 = r35
            r0.f$1 = r2
            java.lang.invoke.VarHandle.storeStoreFence()
            r2 = r29
            float r3 = r2.mTransitionAnimationScaleSetting
            r21 = 0
            int r4 = (r3 > r21 ? 1 : (r3 == r21 ? 0 : -1))
            if (r4 != 0) goto L48e
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            boolean r4 = r4.hasShowCoverLeash()
            if (r4 == 0) goto L48e
            java.lang.String r3 = "DefaultTransitionHandler"
            java.lang.String r4 = "We always need swap animations,even mTransitionAnimationScaleSetting is 0"
            android.util.Slog.d(r3, r4)
            r3 = 1065353216(0x3f800000, float:1.0)
        L48e:
            com.android.wm.shell.common.transition.DefaultTransitionStub r4 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            r5 = r32
            float r3 = r4.getScaleCurrentDuration(r5, r3)
            com.android.wm.shell.common.ShellExecutor r2 = r2.mMainExecutor
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r4 = r10.mSRAImpl
            android.view.SurfaceControl r5 = r10.mScreenshotLayer
            if (r5 != 0) goto L4a4
            r3 = r10
            r12 = 0
            goto L894
        L4a4:
            java.util.ArrayList r5 = new java.util.ArrayList
            r5.<init>()
            int r6 = r10.mAnimHint
            r12 = 1
            if (r6 == r12) goto L4b4
            r12 = 2
            if (r6 != r12) goto L4b2
            goto L4b4
        L4b2:
            r6 = 0
            goto L4b5
        L4b4:
            r6 = 1
        L4b5:
            boolean r7 = r10.mRelateSwapAnimation
            r12 = 17432718(0x10a008e, float:2.5346995E-38)
            if (r7 == 0) goto L4eb
            android.content.Context r7 = r10.mContext
            r8 = 17432724(0x10a0094, float:2.5347012E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r12)
            r10.mRotateEnterAnimation = r7
            com.android.wm.shell.common.transition.DefaultTransitionStub r7 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            android.view.animation.Animation r8 = r10.mRotateExitAnimation
            r12 = 0
            android.view.animation.Animation r7 = r7.replaceWithSwapAnimationIfNeeded(r8, r12)
            r10.mRotateExitAnimation = r7
            com.android.wm.shell.common.transition.DefaultTransitionStub r7 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
            android.view.animation.Animation r8 = r10.mRotateEnterAnimation
            r12 = 1
            android.view.animation.Animation r7 = r7.replaceWithSwapAnimationIfNeeded(r8, r12)
            r10.mRotateEnterAnimation = r7
            goto L692
        L4eb:
            boolean r7 = r4.isHoverModeAnimation()
            if (r7 == 0) goto L518
            int[] r7 = r4.getHoverAnimationResource()
            if (r7 == 0) goto L511
            android.content.Context r8 = r10.mContext
            r16 = 0
            r9 = r7[r16]
            android.view.animation.Animation r8 = android.view.animation.AnimationUtils.loadAnimation(r8, r9)
            r10.mRotateExitAnimation = r8
            android.content.Context r8 = r10.mContext
            r17 = 1
            r7 = r7[r17]
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r8, r7)
            r10.mRotateEnterAnimation = r7
            goto L692
        L511:
            java.lang.String r7 = "Build Animation: The animation resource of hoverMode is null!"
            android.util.Slog.d(r11, r7)
            goto L692
        L518:
            if (r6 == 0) goto L543
            android.content.Context r7 = r10.mContext
            int r8 = r10.mAnimHint
            r9 = 2
            if (r8 != r9) goto L525
            r8 = 17432719(0x10a008f, float:2.5346998E-38)
            goto L528
        L525:
            r8 = 17432720(0x10a0090, float:2.5347E-38)
        L528:
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r12)
            r10.mRotateEnterAnimation = r7
            android.content.Context r7 = r10.mContext
            r8 = 17432728(0x10a0098, float:2.5347023E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateAlphaAnimation = r7
            goto L692
        L543:
            int r7 = android.util.RotationUtils.deltaRotation(r9, r8)
            int r8 = r10.mMiuiScreenRotationMode
            if (r8 == 0) goto L59f
            r9 = 1
            if (r7 == r9) goto L551
            r9 = 3
            if (r7 != r9) goto L59f
        L551:
            boolean r9 = r10.mWithinApp
            if (r9 == 0) goto L59f
            int r25 = java.lang.Math.max(r14, r1)
            int r24 = java.lang.Math.min(r13, r15)
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r7 = r10.mSRAImpl
            int r8 = r10.mStartRotation
            int r9 = r10.mEndRotation
            r23 = 1
            r22 = r7
            r26 = r8
            r27 = r9
            android.view.animation.Animation r7 = r22.loadExitAnimation(r23, r24, r25, r26, r27)
            r10.mRotateExitAnimation = r7
            android.view.SurfaceControl r7 = r10.mBackColorSurface
            if (r7 == 0) goto L589
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r7 = r10.mSRAImpl
            int r8 = r10.mStartRotation
            int r9 = r10.mEndRotation
            r23 = 3
            r22 = r7
            r26 = r8
            r27 = r9
            android.view.animation.Animation r7 = r22.loadEnterAnimation(r23, r24, r25, r26, r27)
            r10.mRotateBackgroundAnimation = r7
        L589:
            com.android.wm.shell.common.transition.ScreenRotationAnimationStub r7 = r10.mSRAImpl
            int r8 = r10.mStartRotation
            int r9 = r10.mEndRotation
            r23 = 2
            r22 = r7
            r26 = r8
            r27 = r9
            android.view.animation.Animation r7 = r22.loadEnterAnimation(r23, r24, r25, r26, r27)
            r10.mRotateEnterAnimation = r7
            goto L614
        L59f:
            r9 = 2
            if (r8 == 0) goto L5b1
            if (r7 != r9) goto L5b1
            android.view.animation.Animation r7 = r4.loadRotation180Exit()
            r10.mRotateExitAnimation = r7
            android.view.animation.Animation r7 = r4.loadRotation180Enter()
            r10.mRotateEnterAnimation = r7
            goto L614
        L5b1:
            if (r7 == 0) goto L601
            r8 = 1
            if (r7 == r8) goto L5ea
            if (r7 == r9) goto L5d3
            r8 = 3
            if (r7 == r8) goto L5bc
            goto L614
        L5bc:
            android.content.Context r7 = r10.mContext
            r8 = 17432733(0x10a009d, float:2.5347037E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            r8 = 17432732(0x10a009c, float:2.5347034E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateEnterAnimation = r7
            goto L614
        L5d3:
            android.content.Context r7 = r10.mContext
            r8 = 17432726(0x10a0096, float:2.5347017E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            r8 = 17432725(0x10a0095, float:2.5347015E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateEnterAnimation = r7
            goto L614
        L5ea:
            android.content.Context r7 = r10.mContext
            r8 = 17432735(0x10a009f, float:2.5347043E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            r8 = 17432734(0x10a009e, float:2.534704E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateEnterAnimation = r7
            goto L614
        L601:
            android.content.Context r7 = r10.mContext
            r8 = 17432724(0x10a0094, float:2.5347012E-38)
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r8)
            r10.mRotateExitAnimation = r7
            android.content.Context r7 = r10.mContext
            android.view.animation.Animation r7 = android.view.animation.AnimationUtils.loadAnimation(r7, r12)
            r10.mRotateEnterAnimation = r7
        L614:
            android.view.SurfaceControl r7 = r10.mColorOverlay
            if (r7 == 0) goto L692
            android.view.animation.Animation r7 = r10.mRotateEnterAnimation
            android.view.animation.AnimationSet r7 = (android.view.animation.AnimationSet) r7
            java.util.List r7 = r7.getAnimations()
            int r8 = r7.size()
            r17 = 1
            int r8 = r8 + (-1)
        L628:
            if (r8 < 0) goto L692
            java.lang.Object r9 = r7.get(r8)
            android.view.animation.Animation r9 = (android.view.animation.Animation) r9
            boolean r12 = r9 instanceof android.view.animation.AlphaAnimation
            if (r12 != 0) goto L637
            int r8 = r8 + (-1)
            goto L628
        L637:
            r7.remove(r8)
            android.view.SurfaceControl$Transaction r7 = r10.mStartTransaction
            android.view.SurfaceControl r8 = r10.mColorOverlay
            r7.show(r8)
            android.view.animation.AlphaAnimation r7 = new android.view.animation.AlphaAnimation
            r8 = 1065353216(0x3f800000, float:1.0)
            r12 = 0
            r7.<init>(r8, r12)
            android.view.animation.Interpolator r8 = r9.getInterpolator()
            r7.setInterpolator(r8)
            r29 = r9
            long r8 = r29.getStartOffset()
            r7.setStartOffset(r8)
            long r8 = r29.getDuration()
            r7.setDuration(r8)
            r7.scaleCurrentDuration(r3)
            android.view.SurfaceControl r8 = r10.mColorOverlay
            com.android.wm.shell.shared.TransactionPool r9 = r10.mTransactionPool
            java.lang.ThreadLocal r12 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r12 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r17 = 0
            r19 = 0
            r20 = 0
            r21 = 0
            r30 = r7
            r31 = r8
            r29 = r12
            r35 = r17
            r32 = r19
            r33 = r20
            r34 = r21
            r29.<init>(r30, r31, r32, r33, r34, r35)
            r8 = r29
            android.animation.ValueAnimator r7 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r7, r9, r8)
            r5.add(r7)
            java.lang.String r7 = "A fade-out anim is successfully applied to ColorOverlay"
            android.util.Slog.i(r11, r7)
        L692:
            android.view.animation.Animation r7 = r10.mRotateExitAnimation
            r8 = 1500(0x5dc, double:7.41E-321)
            if (r7 == 0) goto L6a6
            r7.initialize(r15, r1, r13, r14)
            android.view.animation.Animation r7 = r10.mRotateExitAnimation
            r7.restrictDuration(r8)
            android.view.animation.Animation r7 = r10.mRotateExitAnimation
            r7.scaleCurrentDuration(r3)
            goto L6ab
        L6a6:
            java.lang.String r7 = "buildAnimation, mRotateExitAnimation is null !"
            android.util.Slog.d(r11, r7)
        L6ab:
            android.view.animation.Animation r7 = r10.mRotateEnterAnimation
            if (r7 == 0) goto L6bd
            r7.initialize(r15, r1, r13, r14)
            android.view.animation.Animation r7 = r10.mRotateEnterAnimation
            r7.restrictDuration(r8)
            android.view.animation.Animation r7 = r10.mRotateEnterAnimation
            r7.scaleCurrentDuration(r3)
            goto L6c2
        L6bd:
            java.lang.String r7 = "buildAnimation, mRotateEnterAnimation is null !"
            android.util.Slog.d(r11, r7)
        L6c2:
            android.view.animation.Animation r7 = r10.mRotateBackgroundAnimation
            if (r7 == 0) goto L6d4
            r7.initialize(r15, r1, r13, r14)
            android.view.animation.Animation r7 = r10.mRotateBackgroundAnimation
            r7.restrictDuration(r8)
            android.view.animation.Animation r7 = r10.mRotateBackgroundAnimation
            r7.scaleCurrentDuration(r3)
            goto L6d9
        L6d4:
            java.lang.String r7 = "buildAnimation, mRotateBackgroundAnimation is null !"
            android.util.Slog.d(r11, r7)
        L6d9:
            if (r6 == 0) goto L749
            android.view.animation.Animation r4 = r10.mRotateAlphaAnimation
            if (r4 == 0) goto L715
            r4.initialize(r15, r1, r13, r14)
            android.view.animation.Animation r1 = r10.mRotateAlphaAnimation
            r1.restrictDuration(r8)
            android.view.animation.Animation r1 = r10.mRotateAlphaAnimation
            r1.scaleCurrentDuration(r3)
            android.view.animation.Animation r1 = r10.mRotateAlphaAnimation
            android.view.SurfaceControl r3 = r10.mAnimLeash
            com.android.wm.shell.shared.TransactionPool r4 = r10.mTransactionPool
            java.lang.ThreadLocal r6 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r6 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r7 = 0
            r8 = 0
            r9 = 0
            r11 = 0
            r30 = r1
            r31 = r3
            r29 = r6
            r35 = r7
            r32 = r8
            r33 = r9
            r34 = r11
            r29.<init>(r30, r31, r32, r33, r34, r35)
            r3 = r29
            android.animation.ValueAnimator r1 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r1, r4, r3)
            r5.add(r1)
            goto L71a
        L715:
            java.lang.String r1 = "buildAnimation, mRotateAlphaAnimation is null !"
            android.util.Slog.d(r11, r1)
        L71a:
            android.view.animation.Animation r1 = r10.mRotateEnterAnimation
            if (r1 == 0) goto L745
            android.window.TransitionInfo$Change r3 = r10.mChange
            android.view.SurfaceControl r4 = r10.mBackEffectSurface
            if (r4 == 0) goto L727
        L724:
            r20 = r4
            goto L72a
        L727:
            android.view.SurfaceControl r4 = r10.mSurfaceControl
            goto L724
        L72a:
            com.android.wm.shell.shared.TransactionPool r4 = r10.mTransactionPool
            float r6 = r10.mCornerRadius
            r26 = 0
            r27 = 0
            r21 = 0
            r23 = 0
            r24 = 0
            r18 = r1
            r19 = r3
            r22 = r4
            r25 = r6
            com.android.wm.shell.transition.WindowAnimation r12 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildWindowAnimation(r18, r19, r20, r21, r22, r23, r24, r25, r26, r27)
            goto L746
        L745:
            r12 = 0
        L746:
            r3 = r10
            goto L820
        L749:
            android.view.animation.Animation r1 = r10.mRotateEnterAnimation
            if (r1 == 0) goto L775
            android.window.TransitionInfo$Change r6 = r10.mChange
            android.view.SurfaceControl r7 = r10.mBackEffectSurface
            if (r7 == 0) goto L756
        L753:
            r21 = r7
            goto L759
        L756:
            android.view.SurfaceControl r7 = r10.mSurfaceControl
            goto L753
        L759:
            com.android.wm.shell.shared.TransactionPool r7 = r10.mTransactionPool
            float r8 = r10.mCornerRadius
            r27 = 0
            r28 = 0
            r22 = 0
            r24 = 0
            r25 = 0
            r19 = r1
            r20 = r6
            r23 = r7
            r26 = r8
            com.android.wm.shell.transition.WindowAnimation r1 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildWindowAnimation(r19, r20, r21, r22, r23, r24, r25, r26, r27, r28)
            r12 = r1
            goto L776
        L775:
            r12 = 0
        L776:
            android.view.animation.Animation r1 = r10.mRotateExitAnimation
            if (r1 != 0) goto L77c
            r1 = 0
            goto L7a0
        L77c:
            android.view.SurfaceControl r6 = r10.mAnimLeash
            com.android.wm.shell.shared.TransactionPool r7 = r10.mTransactionPool
            float r8 = r10.mCornerRadius
            java.lang.ThreadLocal r9 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r9 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r11 = 0
            r13 = 0
            r14 = 0
            r30 = r1
            r31 = r6
            r34 = r8
            r29 = r9
            r35 = r11
            r32 = r13
            r33 = r14
            r29.<init>(r30, r31, r32, r33, r34, r35)
            r6 = r29
            android.animation.ValueAnimator r1 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r1, r7, r6)
        L7a0:
            if (r1 == 0) goto L7a5
            r5.add(r1)
        L7a5:
            android.view.SurfaceControl r1 = r10.mBackEffectSurface
            if (r1 == 0) goto L7c7
            float r6 = r10.mStartLuma
            int r7 = (r6 > r18 ? 1 : (r6 == r18 ? 0 : -1))
            if (r7 <= 0) goto L7c7
            r4 = 0
            r7 = 1
            r32 = r1
            r33 = r3
            r31 = r4
            r30 = r6
            r34 = r7
            r29 = r10
            android.animation.ValueAnimator r1 = r29.buildLumaAnimation(r30, r31, r32, r33, r34)
            r3 = r29
            r5.add(r1)
            goto L820
        L7c7:
            r1 = r3
            r3 = r10
            android.view.SurfaceControl r6 = r3.mBackColorSurface
            if (r6 == 0) goto L820
            android.view.animation.Animation r6 = r3.mRotateBackgroundAnimation
            if (r6 == 0) goto L820
            boolean r4 = r4.isValidRedBounds()
            if (r4 != 0) goto L820
            float r4 = r3.mStartLuma
            float r6 = r3.mEndLuma
            android.view.SurfaceControl r7 = r3.mBackColorSurface
            r8 = 0
            r33 = r1
            r29 = r3
            r30 = r4
            r31 = r6
            r32 = r7
            r34 = r8
            android.animation.ValueAnimator r1 = r29.buildLumaAnimation(r30, r31, r32, r33, r34)
            r5.add(r1)
            android.view.SurfaceControl r1 = r3.mBackColorSurface
            if (r1 == 0) goto L81c
            android.view.animation.Animation r4 = r3.mRotateBackgroundAnimation
            if (r4 == 0) goto L81c
            com.android.wm.shell.shared.TransactionPool r6 = r3.mTransactionPool
            float r7 = r3.mCornerRadius
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r8 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r9 = 0
            r10 = 0
            r11 = 0
            r31 = r1
            r30 = r4
            r34 = r7
            r29 = r8
            r35 = r9
            r32 = r10
            r33 = r11
            r29.<init>(r30, r31, r32, r33, r34, r35)
            r4 = r29
            r1 = r30
            android.animation.ValueAnimator r1 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildSurfaceAnimation(r1, r6, r4)
            goto L81d
        L81c:
            r1 = 0
        L81d:
            r5.add(r1)
        L820:
            com.android.wm.shell.transition.MultiPartWindowAnimation r1 = new com.android.wm.shell.transition.MultiPartWindowAnimation
            android.window.TransitionInfo$Change r4 = r12.mChange
            float r6 = r12.mCornerRadius
            android.view.animation.Animation r7 = r12.mAnimation
            android.animation.ValueAnimator r8 = r12.mAnimator
            r1.<init>(r4, r6, r7, r8)
            android.util.ArraySet r4 = new android.util.ArraySet
            r4.<init>()
            r1.mFinished = r4
            java.util.ArrayList r4 = new java.util.ArrayList
            r4.<init>()
            r1.mAnimators = r4
            android.animation.ValueAnimator r6 = r12.mAnimator
            r4.add(r6)
            r12 = 0
        L841:
            int r4 = r5.size()
            if (r12 >= r4) goto L857
            java.lang.Object r4 = r5.get(r12)
            android.animation.Animator r4 = (android.animation.Animator) r4
            if (r4 == 0) goto L854
            java.util.List r6 = r1.mAnimators
            r6.add(r4)
        L854:
            int r12 = r12 + 1
            goto L841
        L857:
            java.lang.invoke.VarHandle.storeStoreFence()
            java.util.List r4 = r1.mAnimators
            boolean r4 = r4.isEmpty()
            if (r4 == 0) goto L873
            com.android.wm.shell.transition.MultiPartWindowAnimation$$ExternalSyntheticLambda0 r4 = new com.android.wm.shell.transition.MultiPartWindowAnimation$$ExternalSyntheticLambda0
            r12 = 0
            r4.<init>(r12)
            r4.f$0 = r1
            r4.f$1 = r0
            java.lang.invoke.VarHandle.storeStoreFence()
            r2.execute(r4)
            goto L893
        L873:
            r12 = 0
            com.android.wm.shell.transition.MultiPartWindowAnimation$1 r4 = new com.android.wm.shell.transition.MultiPartWindowAnimation$1
            r4.<init>(r1, r2, r0)
        L879:
            java.util.List r0 = r1.mAnimators
            java.util.ArrayList r0 = (java.util.ArrayList) r0
            int r0 = r0.size()
            if (r12 >= r0) goto L893
            java.util.List r0 = r1.mAnimators
            java.util.ArrayList r0 = (java.util.ArrayList) r0
            java.lang.Object r0 = r0.get(r12)
            android.animation.Animator r0 = (android.animation.Animator) r0
            r0.addListener(r4)
            int r12 = r12 + 1
            goto L879
        L893:
            r12 = r1
        L894:
            if (r12 != 0) goto L89e
            r3.kill()
            java.util.Optional r0 = java.util.Optional.empty()
            return r0
        L89e:
            java.util.Optional r0 = java.util.Optional.of(r12)
            return r0
    }

    public final java.util.Optional startThumbnailAnimation(com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda1 r11, android.window.TransitionInfo.Change r12, float r13, android.hardware.HardwareBuffer r14, android.view.animation.Animation r15) {
            r10 = this;
            if (r14 == 0) goto Lbc
            if (r15 != 0) goto L6
            goto Lbc
        L6:
            com.android.wm.shell.shared.TransactionPool r2 = r10.mTransactionPool
            android.view.SurfaceControl$Transaction r2 = r2.acquire()
            android.view.SurfaceControl r3 = r12.getLeash()
            com.android.wm.shell.transition.WindowThumbnail r4 = new com.android.wm.shell.transition.WindowThumbnail
            r4.<init>()
            android.view.SurfaceControl$Builder r5 = new android.view.SurfaceControl$Builder
            r5.<init>()
            android.view.SurfaceControl$Builder r5 = r5.setParent(r3)
            java.lang.StringBuilder r6 = new java.lang.StringBuilder
            java.lang.String r7 = "WindowThumanil : "
            r6.<init>(r7)
            java.lang.String r3 = r3.toString()
            r6.append(r3)
            java.lang.String r3 = r6.toString()
            android.view.SurfaceControl$Builder r3 = r5.setName(r3)
            java.lang.String r5 = "WindowThumanil"
            android.view.SurfaceControl$Builder r3 = r3.setCallsite(r5)
            r5 = -3
            android.view.SurfaceControl$Builder r3 = r3.setFormat(r5)
            android.view.SurfaceControl r3 = r3.build()
            r4.mSurfaceControl = r3
            android.graphics.GraphicBuffer r3 = android.graphics.GraphicBuffer.createFromHardwareBuffer(r14)
            android.view.SurfaceControl r5 = r4.mSurfaceControl
            r2.setBuffer(r5, r3)
            android.view.SurfaceControl r3 = r4.mSurfaceControl
            android.graphics.ColorSpace$Named r5 = android.graphics.ColorSpace.Named.SRGB
            android.graphics.ColorSpace r5 = android.graphics.ColorSpace.get(r5)
            r2.setColorSpace(r3, r5)
            android.view.SurfaceControl r3 = r4.mSurfaceControl
            r5 = 2147483647(0x7fffffff, float:NaN)
            r2.setLayer(r3, r5)
            android.view.SurfaceControl r3 = r4.mSurfaceControl
            r2.show(r3)
            r2.apply()
            com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda2 r3 = new com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda2
            r5 = 1
            r3.<init>(r5)
            r3.f$0 = r10
            r3.f$1 = r4
            r3.f$3 = r2
            r3.f$2 = r11
            java.lang.invoke.VarHandle.storeStoreFence()
            r5 = 1500(0x5dc, double:7.41E-321)
            r15.restrictDuration(r5)
            float r2 = r10.mTransitionAnimationScaleSetting
            r15.scaleCurrentDuration(r2)
            android.view.SurfaceControl r2 = r4.mSurfaceControl
            com.android.wm.shell.common.ShellExecutor r5 = r10.mMainExecutor
            android.graphics.Point r6 = r12.getEndRelOffset()
            android.graphics.Rect r8 = r12.getEndAbsBounds()
            android.app.ActivityManager$RunningTaskInfo r4 = r12.getTaskInfo()
            if (r4 != 0) goto L9f
            android.content.ComponentName r4 = r12.getActivityComponent()
            if (r4 != 0) goto L9f
            r4 = 0
        L9d:
            r9 = r4
            goto Lae
        L9f:
            int r4 = r12.getEndDisplayId()
            com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentTracker r7 = r10.mRoundedContentBounds
            android.util.SparseArray r7 = r7.mPerDisplay
            java.lang.Object r4 = r7.get(r4)
            com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentPerDisplay r4 = (com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay) r4
            goto L9d
        Lae:
            com.android.wm.shell.shared.TransactionPool r4 = r10.mTransactionPool
            r1 = r12
            r7 = r13
            r0 = r15
            com.android.wm.shell.transition.WindowAnimation r0 = com.android.wm.shell.transition.DefaultSurfaceAnimator.buildWindowAnimation(r0, r1, r2, r3, r4, r5, r6, r7, r8, r9)
            java.util.Optional r0 = java.util.Optional.of(r0)
            return r0
        Lbc:
            java.util.Optional r0 = java.util.Optional.empty()
            return r0
    }
}
