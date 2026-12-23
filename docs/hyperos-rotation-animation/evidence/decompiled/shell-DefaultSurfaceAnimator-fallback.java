package com.android.wm.shell.transition;

/* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\Miui-WindowManager-Shell\classes.dex */
public final class DefaultSurfaceAnimator implements java.lang.Runnable {
    public static final java.lang.ThreadLocal sSurfaceAnimator = null;
    public android.view.Choreographer mChoreographer;
    public long mLastAppliedVsyncId;
    public int mNumRunningAnimations;
    public boolean mScheduled;
    public android.view.SurfaceControl.Transaction mTransaction;

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    /* renamed from: com.android.wm.shell.transition.DefaultSurfaceAnimator$1, reason: invalid class name */
    public final class AnonymousClass1 extends android.animation.AnimatorListenerAdapter {
        public boolean mFinished;
        public final /* synthetic */ java.util.function.Consumer val$afterFinish;
        public final /* synthetic */ android.animation.ValueAnimator val$animator;
        public final /* synthetic */ android.animation.ValueAnimator.AnimatorUpdateListener val$updateListener;

        public AnonymousClass1(android.animation.ValueAnimator.AnimatorUpdateListener r1, android.animation.ValueAnimator r2, java.util.function.Consumer r3) {
                r0 = this;
                r0.val$updateListener = r1
                r0.val$animator = r2
                r0.val$afterFinish = r3
                r0.<init>()
                return
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public final void onAnimationCancel(android.animation.Animator r1) {
                r0 = this;
                r0.onFinish()
                return
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public final void onAnimationEnd(android.animation.Animator r1) {
                r0 = this;
                r0.onFinish()
                return
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public final void onAnimationStart(android.animation.Animator r2) {
                r1 = this;
                android.animation.ValueAnimator$AnimatorUpdateListener r1 = r1.val$updateListener
                boolean r2 = r1 instanceof com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter
                if (r2 == 0) goto L29
                com.android.wm.shell.transition.DefaultSurfaceAnimator$AnimationAdapter r1 = (com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter) r1
                java.lang.ThreadLocal r2 = com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator
                java.lang.Object r2 = r2.get()
                com.android.wm.shell.transition.DefaultSurfaceAnimator r2 = (com.android.wm.shell.transition.DefaultSurfaceAnimator) r2
                r1.mSurfaceAnimator = r2
                android.view.SurfaceControl$Transaction r0 = r2.mTransaction
                if (r0 == 0) goto L19
                r1.mTransaction = r0
                goto L23
            L19:
                com.android.wm.shell.shared.TransactionPool r0 = r1.mTransactionPool
                android.view.SurfaceControl$Transaction r0 = r0.acquire()
                r2.mTransaction = r0
                r1.mTransaction = r0
            L23:
                int r1 = r2.mNumRunningAnimations
                int r1 = r1 + 1
                r2.mNumRunningAnimations = r1
            L29:
                return
        }

        public final void onFinish() {
                r2 = this;
                boolean r0 = r2.mFinished
                if (r0 == 0) goto L5
                return
            L5:
                r0 = 1
                r2.mFinished = r0
                android.animation.ValueAnimator r0 = r2.val$animator
                float r0 = r0.getAnimatedFraction()
                r1 = 1065353216(0x3f800000, float:1.0)
                int r0 = (r0 > r1 ? 1 : (r0 == r1 ? 0 : -1))
                if (r0 >= 0) goto L19
                android.animation.ValueAnimator r0 = r2.val$animator
                r0.setCurrentFraction(r1)
            L19:
                java.util.function.Consumer r0 = r2.val$afterFinish
                android.animation.ValueAnimator r1 = r2.val$animator
                r0.accept(r1)
                android.animation.ValueAnimator r0 = r2.val$animator
                android.animation.ValueAnimator$AnimatorUpdateListener r2 = r2.val$updateListener
                r0.removeUpdateListener(r2)
                return
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public abstract class AnimationAdapter implements android.animation.ValueAnimator.AnimatorUpdateListener {
        public final android.view.SurfaceControl mLeash;
        public com.android.wm.shell.transition.DefaultSurfaceAnimator mSurfaceAnimator;
        public android.view.SurfaceControl.Transaction mTransaction;
        public com.android.wm.shell.shared.TransactionPool mTransactionPool;
        public final android.view.animation.Transformation mTransformation;

        public AnimationAdapter(android.view.SurfaceControl r2) {
                r1 = this;
                r1.<init>()
                android.view.animation.Transformation r0 = new android.view.animation.Transformation
                r0.<init>()
                r1.mTransformation = r0
                java.lang.String r0 = "leash is null in AnimationAdapter constructor"
                java.util.Objects.requireNonNull(r2, r0)
                r0 = r2
                android.view.SurfaceControl r0 = (android.view.SurfaceControl) r0
                r1.mLeash = r2
                return
        }

        public abstract void applyTransformation(android.animation.ValueAnimator r1, long r2);

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public final void onAnimationUpdate(android.animation.ValueAnimator r7) {
                r6 = this;
                float r0 = r7.getAnimatedFraction()
                r1 = 1065353216(0x3f800000, float:1.0)
                int r0 = (r0 > r1 ? 1 : (r0 == r1 ? 0 : -1))
                if (r0 < 0) goto Lf
                long r0 = r7.getDuration()
                goto L1b
            Lf:
                long r0 = r7.getDuration()
                long r2 = r7.getCurrentPlayTime()
                long r0 = java.lang.Math.min(r0, r2)
            L1b:
                com.android.wm.shell.common.transition.DefaultTransitionStub r2 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                boolean r2 = r2.isAnimatorReverse(r7)
                if (r2 == 0) goto L36
                long r0 = r7.getDuration()
                long r2 = r7.getDuration()
                long r4 = r7.getCurrentPlayTime()
                long r2 = java.lang.Math.min(r2, r4)
                long r0 = r0 - r2
            L36:
                r6.applyTransformation(r7, r0)
                com.android.wm.shell.transition.DefaultSurfaceAnimator r6 = r6.mSurfaceAnimator
                boolean r7 = r6.mScheduled
                if (r7 != 0) goto L49
                android.view.Choreographer r7 = r6.mChoreographer
                r0 = 3
                r1 = 0
                r7.postCallback(r0, r6, r1)
                r7 = 1
                r6.mScheduled = r7
            L49:
                return
        }
    }

    /* compiled from: go/retraceme e322651f676d50380df3083b78a8393460fb2f4382e35c39147db31bb1269f9d */
    public final class DefaultAnimationAdapter extends com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter {
        public boolean isCornerRadiusApplied;
        public final android.view.animation.Animation mAnim;
        public final android.graphics.Rect mAnimClipRect;
        public float mAppliedCornerRadius;
        public final android.graphics.Rect mClipRect;
        public final com.android.wm.shell.common.transition.ScreenRotationAnimationStub.CornerRadiiProvider mCornerRadiiProvider;
        public final float mCornerRadius;
        public final float[] mCornerRadiusF;
        public final boolean mHasCornerRadii;
        public final boolean mHwuiCornerTakenOver;
        public boolean mIsDisplayRotation;
        public final float[] mMatrix;
        public final android.graphics.Point mPosition;
        public final com.android.wm.shell.RootTaskDisplayAreaOrganizer mRootTDAOrganizer;
        public float[] mRotationCornerRadii;
        public final float[] mRotationMatrix;
        public final com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay mRoundedContentBounds;
        public final boolean mSkipHwuiCorner;
        public final int mWindowBottom;
        public final android.window.WindowContainerToken mWindowContainerToken;

        public DefaultAnimationAdapter(android.view.animation.Animation r13, android.view.SurfaceControl r14, android.graphics.Point r15, android.graphics.Rect r16, float r17, com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay r18) {
                r12 = this;
                r10 = 0
                r11 = 0
                r7 = 0
                r8 = 0
                r9 = 0
                r0 = r12
                r1 = r13
                r2 = r14
                r3 = r15
                r4 = r16
                r5 = r17
                r6 = r18
                r0.<init>(r1, r2, r3, r4, r5, r6, r7, r8, r9, r10, r11)
                return
        }

        public DefaultAnimationAdapter(android.view.animation.Animation r5, android.view.SurfaceControl r6, android.graphics.Point r7, android.graphics.Rect r8, float r9, com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay r10, android.window.WindowContainerToken r11, com.android.wm.shell.RootTaskDisplayAreaOrganizer r12, boolean r13, float[] r14, boolean r15) {
                r4 = this;
                r4.<init>(r6)
                r6 = 9
                float[] r0 = new float[r6]
                r4.mMatrix = r0
                r0 = 8
                float[] r0 = new float[r0]
                r4.mCornerRadiusF = r0
                r0 = 0
                r4.isCornerRadiusApplied = r0
                r1 = -1082130432(0xffffffffbf800000, float:-1.0)
                r4.mAppliedCornerRadius = r1
                r4.mSkipHwuiCorner = r0
                r4.mHasCornerRadii = r0
                r4.mIsDisplayRotation = r0
                float[] r6 = new float[r6]
                r4.mRotationMatrix = r6
                r4.mAnim = r5
                r6 = 0
                if (r7 == 0) goto L2e
                int r1 = r7.x
                if (r1 != 0) goto L2f
                int r1 = r7.y
                if (r1 == 0) goto L2e
                goto L2f
            L2e:
                r7 = r6
            L2f:
                r4.mPosition = r7
                if (r8 == 0) goto L3b
                boolean r7 = r8.isEmpty()
                if (r7 != 0) goto L3b
                r7 = r8
                goto L3c
            L3b:
                r7 = r6
            L3c:
                r4.mClipRect = r7
                if (r7 == 0) goto L46
                android.graphics.Rect r7 = new android.graphics.Rect
                r7.<init>()
                goto L47
            L46:
                r7 = r6
            L47:
                r4.mAnimClipRect = r7
                boolean r7 = r5 instanceof android.view.animation.AnimationSet
                r1 = 1
                if (r7 != 0) goto L4f
                goto L6d
            L4f:
                android.view.animation.AnimationSet r5 = (android.view.animation.AnimationSet) r5
                java.util.List r5 = r5.getAnimations()
                int r7 = r5.size()
                int r7 = r7 - r1
            L5a:
                if (r7 < 0) goto L6d
                java.lang.Object r2 = r5.get(r7)
                android.view.animation.Animation r2 = (android.view.animation.Animation) r2
                boolean r3 = r2 instanceof com.android.wm.shell.common.transition.ScreenRotationAnimationStub.CornerRadiiProvider
                if (r3 == 0) goto L6a
                r6 = r2
                com.android.wm.shell.common.transition.ScreenRotationAnimationStub$CornerRadiiProvider r6 = (com.android.wm.shell.common.transition.ScreenRotationAnimationStub.CornerRadiiProvider) r6
                goto L6d
            L6a:
                int r7 = r7 + (-1)
                goto L5a
            L6d:
                r4.mCornerRadiiProvider = r6
                r4.mCornerRadius = r9
                if (r8 == 0) goto L76
                int r5 = r8.bottom
                goto L77
            L76:
                r5 = r0
            L77:
                r4.mWindowBottom = r5
                r4.mRoundedContentBounds = r10
                r4.mWindowContainerToken = r11
                r4.mRootTDAOrganizer = r12
                r4.mSkipHwuiCorner = r13
                r4.mHwuiCornerTakenOver = r15
                if (r14 == 0) goto L91
                int r5 = r14.length
                float[] r6 = r4.mCornerRadiusF
                int r7 = r6.length
                if (r5 != r7) goto L91
                int r5 = r6.length
                java.lang.System.arraycopy(r14, r0, r6, r0, r5)
                r4.mHasCornerRadii = r1
            L91:
                return
        }

        @Override // com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter
        public final void applyTransformation(android.animation.ValueAnimator r17, long r18) {
                r16 = this;
                r0 = r16
                android.view.animation.Transformation r7 = r0.mTransformation
                android.view.SurfaceControl$Transaction r9 = r0.mTransaction
                if (r9 != 0) goto L10
                java.lang.String r0 = "DefaultAnimationAdapter"
                java.lang.String r1 = "Transaction is null?! onAnimationStart probably never got called."
                android.util.Slog.wtf(r0, r1)
                return
            L10:
                android.view.SurfaceControl r10 = r0.mLeash
                r7.clear()
                android.view.animation.Animation r1 = r0.mAnim
                r2 = r18
                r1.getTransformation(r2, r7)
                com.android.wm.shell.common.transition.ScreenRotationAnimationStub$CornerRadiiProvider r1 = r0.mCornerRadiiProvider
                r11 = 8
                if (r1 == 0) goto L2d
                float[] r1 = r1.getCornerRadii()
                if (r1 == 0) goto L2d
                int r4 = r1.length
                if (r4 != r11) goto L2d
                r0.mRotationCornerRadii = r1
            L2d:
                android.graphics.Point r1 = r0.mPosition
                if (r1 == 0) goto L40
                android.graphics.Matrix r1 = r7.getMatrix()
                android.graphics.Point r4 = r0.mPosition
                int r5 = r4.x
                float r5 = (float) r5
                int r4 = r4.y
                float r4 = (float) r4
                r1.postTranslate(r5, r4)
            L40:
                com.android.wm.shell.sosc.SoScUtils r1 = com.android.wm.shell.sosc.SoScUtils.getInstance()
                boolean r1 = r1.isDividerBackground(r10)
                if (r1 != 0) goto L53
                android.graphics.Matrix r1 = r7.getMatrix()
                float[] r4 = r0.mMatrix
                r9.setMatrix(r10, r1, r4)
            L53:
                boolean r1 = r0.mIsDisplayRotation
                if (r1 == 0) goto L60
                android.graphics.Matrix r1 = r7.getMatrix()
                float[] r4 = r0.mRotationMatrix
                r9.setRotationTransform(r10, r1, r4)
            L60:
                float r1 = r7.getAlpha()
                r9.setAlpha(r10, r1)
                android.view.animation.Animation r1 = r0.mAnim
                boolean r4 = r1 instanceof android.view.animation.AnimationSet
                r15 = 1
                if (r4 == 0) goto L8b
                android.view.animation.AnimationSet r1 = (android.view.animation.AnimationSet) r1
                java.util.List r1 = r1.getAnimations()
                int r4 = r1.size()
                int r4 = r4 - r15
            L79:
                if (r4 < 0) goto L94
                java.lang.Object r5 = r1.get(r4)
                android.view.animation.Animation r5 = (android.view.animation.Animation) r5
                com.android.wm.shell.common.transition.DefaultTransitionStub r6 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                r6.stepAnimationDimmerIfNeeded(r5, r9)
                int r4 = r4 + (-1)
                goto L79
            L8b:
                com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.view.animation.Animation r4 = r0.mAnim
                r1.stepAnimationDimmerIfNeeded(r4, r9)
            L94:
                com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.view.animation.Animation r6 = r0.mAnim
                float r8 = r0.mCornerRadius
                r4 = r9
                r5 = r10
                r1.applyScaleTransformation(r2, r4, r5, r6, r7, r8)
                com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.view.animation.Animation r2 = r0.mAnim
                float r3 = r0.mCornerRadius
                r1.applySwapAnimationTransformation(r9, r2, r10, r3)
                android.graphics.Rect r1 = r0.mClipRect
                r2 = 981668463(0x3a83126f, float:0.001)
                r3 = 0
                r4 = 0
                if (r1 == 0) goto L16f
                com.android.wm.shell.transition.TransitionAnimationHelper$RoundedContentPerDisplay r5 = r0.mRoundedContentBounds
                if (r5 == 0) goto Lc5
                android.graphics.Rect r5 = r5.mBounds
                int r5 = r5.bottom
                int r6 = r0.mWindowBottom
                int r5 = java.lang.Math.min(r5, r6)
                r1.bottom = r5
            Lc5:
                android.graphics.Rect r1 = r0.mAnimClipRect
                android.graphics.Rect r5 = r0.mClipRect
                r1.set(r5)
                boolean r1 = r7.hasClipRect()
                if (r1 == 0) goto Ldd
                android.graphics.Rect r1 = r0.mAnimClipRect
                android.graphics.Rect r5 = r7.getClipRect()
                r1.intersectUnchecked(r5)
                r1 = r15
                goto Lde
            Ldd:
                r1 = r4
            Lde:
                android.graphics.Insets r5 = r7.getInsets()
                android.graphics.Insets r6 = android.graphics.Insets.NONE
                android.graphics.Insets r5 = android.graphics.Insets.min(r5, r6)
                boolean r6 = r5.equals(r6)
                if (r6 != 0) goto Lf4
                android.graphics.Rect r1 = r0.mAnimClipRect
                r1.inset(r5)
                r1 = r15
            Lf4:
                float[] r5 = r0.mRotationCornerRadii
                if (r5 == 0) goto L110
                int r5 = r5.length
                if (r5 != r11) goto L110
                float r5 = r0.mCornerRadius
                int r5 = (r5 > r3 ? 1 : (r5 == r3 ? 0 : -1))
                if (r5 <= 0) goto L110
                android.view.animation.Animation r5 = r0.mAnim
                boolean r5 = r5.hasRoundedCorners()
                if (r5 == 0) goto L110
                float[] r1 = r0.mRotationCornerRadii
                r9.setMiCornerRadii(r10, r1)
            L10e:
                r1 = r15
                goto L166
            L110:
                float r5 = r0.mCornerRadius
                int r3 = (r5 > r3 ? 1 : (r5 == r3 ? 0 : -1))
                if (r3 <= 0) goto L166
                android.view.animation.Animation r3 = r0.mAnim
                boolean r3 = r3.hasRoundedCorners()
                if (r3 == 0) goto L166
                boolean r1 = r0.mSkipHwuiCorner
                if (r1 == 0) goto L131
                boolean r1 = r0.mHasCornerRadii
                if (r1 == 0) goto L12c
                float[] r1 = r0.mCornerRadiusF
                r9.setMiCornerRadii(r10, r1)
                goto L131
            L12c:
                float r1 = r0.mCornerRadius
                r9.setCornerRadius(r10, r1)
            L131:
                float r1 = r0.mAppliedCornerRadius
                float r3 = r0.mCornerRadius
                float r1 = r1 - r3
                float r1 = java.lang.Math.abs(r1)
                int r1 = (r1 > r2 ? 1 : (r1 == r2 ? 0 : -1))
                if (r1 <= 0) goto L13f
                r4 = r15
            L13f:
                boolean r1 = r0.mSkipHwuiCorner
                if (r1 != 0) goto L10e
                boolean r1 = r0.mHwuiCornerTakenOver
                if (r1 != 0) goto L10e
                if (r4 != 0) goto L14d
                boolean r1 = r0.isCornerRadiusApplied
                if (r1 != 0) goto L10e
            L14d:
                com.android.wm.shell.common.transition.DefaultTransitionStub r8 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.window.WindowContainerToken r11 = r0.mWindowContainerToken
                com.android.wm.shell.RootTaskDisplayAreaOrganizer r12 = r0.mRootTDAOrganizer
                float[] r13 = r0.mCornerRadiusF
                float r14 = r0.mCornerRadius
                boolean r1 = r8.setRoundedCorners(r9, r10, r11, r12, r13, r14)
                if (r1 == 0) goto L10e
                float r1 = r0.mCornerRadius
                r0.mAppliedCornerRadius = r1
                r0.isCornerRadiusApplied = r15
                goto L10e
            L166:
                if (r1 == 0) goto L1f3
                android.graphics.Rect r1 = r0.mAnimClipRect
                r9.setWindowCrop(r10, r1)
                goto L1f3
            L16f:
                float[] r1 = r0.mRotationCornerRadii
                if (r1 == 0) goto L191
                int r1 = r1.length
                if (r1 != r11) goto L191
                android.view.animation.Animation r1 = r0.mAnim
                boolean r1 = r1.hasRoundedCorners()
                if (r1 == 0) goto L191
                boolean r1 = r7.hasClipRect()
                if (r1 == 0) goto L191
                float[] r1 = r0.mRotationCornerRadii
                r9.setMiCornerRadii(r10, r1)
                android.graphics.Rect r1 = r7.getClipRect()
                r9.setWindowCrop(r10, r1)
                goto L1f3
            L191:
                android.view.animation.Animation r1 = r0.mAnim
                boolean r1 = r1.hasRoundedCorners()
                if (r1 == 0) goto L1f3
                float r1 = r0.mCornerRadius
                int r1 = (r1 > r3 ? 1 : (r1 == r3 ? 0 : -1))
                if (r1 <= 0) goto L1f3
                boolean r1 = r7.hasClipRect()
                if (r1 == 0) goto L1f3
                boolean r1 = r0.mSkipHwuiCorner
                if (r1 == 0) goto L1b8
                boolean r1 = r0.mHasCornerRadii
                if (r1 == 0) goto L1b3
                float[] r1 = r0.mCornerRadiusF
                r9.setMiCornerRadii(r10, r1)
                goto L1b8
            L1b3:
                float r1 = r0.mCornerRadius
                r9.setCornerRadius(r10, r1)
            L1b8:
                float r1 = r0.mAppliedCornerRadius
                float r3 = r0.mCornerRadius
                float r1 = r1 - r3
                float r1 = java.lang.Math.abs(r1)
                int r1 = (r1 > r2 ? 1 : (r1 == r2 ? 0 : -1))
                if (r1 <= 0) goto L1c6
                r4 = r15
            L1c6:
                boolean r1 = r0.mSkipHwuiCorner
                if (r1 != 0) goto L1ec
                boolean r1 = r0.mHwuiCornerTakenOver
                if (r1 != 0) goto L1ec
                if (r4 != 0) goto L1d4
                boolean r1 = r0.isCornerRadiusApplied
                if (r1 != 0) goto L1ec
            L1d4:
                com.android.wm.shell.common.transition.DefaultTransitionStub r8 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.window.WindowContainerToken r11 = r0.mWindowContainerToken
                com.android.wm.shell.RootTaskDisplayAreaOrganizer r12 = r0.mRootTDAOrganizer
                float[] r13 = r0.mCornerRadiusF
                float r14 = r0.mCornerRadius
                boolean r1 = r8.setRoundedCorners(r9, r10, r11, r12, r13, r14)
                if (r1 == 0) goto L1ec
                float r1 = r0.mCornerRadius
                r0.mAppliedCornerRadius = r1
                r0.isCornerRadiusApplied = r15
            L1ec:
                android.graphics.Rect r1 = r7.getClipRect()
                r9.setWindowCrop(r10, r1)
            L1f3:
                android.view.animation.Animation r1 = r0.mAnim
                boolean r2 = r1 instanceof android.view.animation.AnimationSet
                if (r2 == 0) goto L21e
                android.view.animation.AnimationSet r1 = (android.view.animation.AnimationSet) r1
                java.util.List r0 = r1.getAnimations()
                int r1 = r0.size()
                int r1 = r1 - r15
            L204:
                if (r1 < 0) goto L21d
                java.lang.Object r2 = r0.get(r1)
                android.view.animation.Animation r2 = (android.view.animation.Animation) r2
                com.android.wm.shell.common.transition.DefaultTransitionStub r3 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                r3.stepAnimationDimmerIfNeeded(r2, r9)
                com.android.wm.shell.common.transition.DefaultTransitionStub r3 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                r3.updateFloatingWindowAnimation(r2, r10, r9, r7)
                int r1 = r1 + (-1)
                goto L204
            L21d:
                return
            L21e:
                com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.view.animation.Animation r2 = r0.mAnim
                r1.stepAnimationDimmerIfNeeded(r2, r9)
                com.android.wm.shell.common.transition.DefaultTransitionStub r1 = com.android.wm.shell.common.transition.DefaultTransitionStub.getInstance()
                android.view.animation.Animation r0 = r0.mAnim
                r1.updateFloatingWindowAnimation(r0, r10, r9, r7)
                return
        }
    }

    static {
            com.android.wm.shell.transition.DefaultSurfaceAnimator$$ExternalSyntheticLambda1 r0 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$$ExternalSyntheticLambda1
            r0.<init>()
            java.lang.ThreadLocal r0 = java.lang.ThreadLocal.withInitial(r0)
            com.android.wm.shell.transition.DefaultSurfaceAnimator.sSurfaceAnimator = r0
            return
    }

    public static android.animation.ValueAnimator buildSurfaceAnimation(android.view.animation.Animation r2, com.android.wm.shell.shared.TransactionPool r3, com.android.wm.shell.transition.DefaultSurfaceAnimator.AnimationAdapter r4) {
            r4.mTransactionPool = r3
            r3 = 2
            float[] r3 = new float[r3]
            r3 = {x0030: FILL_ARRAY_DATA , data: [0, 1065353216} // fill-array
            android.animation.ValueAnimator r3 = android.animation.ValueAnimator.ofFloat(r3)
            r0 = 1065353216(0x3f800000, float:1.0)
            r3.overrideDurationScale(r0)
            long r0 = r2.computeDurationHint()
            r3.setDuration(r0)
            com.android.wm.shell.transition.DefaultSurfaceAnimator$$ExternalSyntheticLambda0 r0 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$$ExternalSyntheticLambda0
            r0.<init>()
            r0.f$0 = r4
            r0.f$1 = r2
            java.lang.invoke.VarHandle.storeStoreFence()
            r3.addUpdateListener(r4)
            com.android.wm.shell.transition.DefaultSurfaceAnimator$1 r2 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$1
            r2.<init>(r4, r3, r0)
            r3.addListener(r2)
            return r3
    }

    public static com.android.wm.shell.transition.WindowAnimation buildWindowAnimation(android.view.animation.Animation r7, android.window.TransitionInfo.Change r8, android.view.SurfaceControl r9, com.android.wm.shell.transition.DefaultTransitionHandler$$ExternalSyntheticLambda2 r10, com.android.wm.shell.shared.TransactionPool r11, com.android.wm.shell.common.ShellExecutor r12, android.graphics.Point r13, float r14, android.graphics.Rect r15, com.android.wm.shell.transition.TransitionAnimationHelper.RoundedContentPerDisplay r16) {
            com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter r0 = new com.android.wm.shell.transition.DefaultSurfaceAnimator$DefaultAnimationAdapter
            r1 = r7
            r2 = r9
            r3 = r13
            r5 = r14
            r4 = r15
            r6 = r16
            r0.<init>(r1, r2, r3, r4, r5, r6)
            int r9 = r8.getFlags()
            r9 = r9 & 32
            if (r9 == 0) goto L20
            int r9 = r8.getStartRotation()
            int r13 = r8.getEndRotation()
            if (r9 == r13) goto L20
            r9 = 1
            goto L21
        L20:
            r9 = 0
        L21:
            r0.mIsDisplayRotation = r9
            android.animation.ValueAnimator r9 = buildSurfaceAnimation(r7, r11, r0)
            com.android.wm.shell.transition.WindowAnimation r11 = new com.android.wm.shell.transition.WindowAnimation
            r11.<init>(r8, r14, r7, r9)
            if (r10 == 0) goto L3a
            if (r12 == 0) goto L3a
            android.animation.ValueAnimator r7 = r11.mAnimator
            com.android.wm.shell.transition.WindowAnimation$1 r8 = new com.android.wm.shell.transition.WindowAnimation$1
            r8.<init>(r11, r12, r10)
            r7.addListener(r8)
        L3a:
            return r11
    }

    @Override // java.lang.Runnable
    public final void run() {
            r3 = this;
            r0 = 0
            r3.mScheduled = r0
            android.view.Choreographer r0 = r3.mChoreographer
            long r0 = r0.getVsyncId()
            r3.mLastAppliedVsyncId = r0
            android.view.SurfaceControl$Transaction r2 = r3.mTransaction
            r2.setFrameTimelineVsync(r0)
            android.view.SurfaceControl$Transaction r3 = r3.mTransaction
            r3.apply()
            return
    }
}
