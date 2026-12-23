package com.android.server.wm;

/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\miui-services\classes.dex */
public class MiuiScreenRotationAnimationImpl implements com.android.server.wm.MiuiScreenRotationAnimationStub {
    private static final int ANIMATION_POLICY_CAPTURE_SNAPSHOT = 1;
    private static final int ANIMATION_TYPE_CENTER = 4;
    private static final int ANIMATION_TYPE_CENTER_TOP_VIDEO = 2;
    private static final int ANIMATION_TYPE_CENTER_VIDEO = 3;
    private static final int ANIMATION_TYPE_DEFAULT = 0;
    private static final int ANIMATION_TYPE_INVALID = -1;
    private static final int ANIMATION_TYPE_TOP_VIDEO = 1;
    private static final int ANIMATION_TYPE_UI = 5;
    private static final java.lang.String MIUI_SCREEN_ROTATION_ANIMTION_ACTIVITY_KEY = "screen_rotation_animation_activity_list";
    private static final java.lang.String MIUI_SCREEN_ROTATION_ANIMTION_PACKAGE_KEY = "screen_rotation_animation_package_list";
    private static final java.lang.String MODULE_NAME = "miuiScreenRotationAnimation";
    private static final java.lang.String TAG = "MiuiScreenRotationAnimationImpl";
    private int mAnimationType;
    private com.android.server.wm.ActivityTaskManagerService mAtmService;
    private android.content.Context mContext;
    public java.lang.Runnable mRemoveScreenshotLayerTimeout;
    private android.content.res.Resources mResources;
    private final java.util.Map<java.lang.String, java.lang.Integer> mRotationAnimationActivityMap;
    private final java.util.Map<java.lang.String, java.lang.Integer> mRotationAnimationActivityPolicyMap;
    private final java.util.Map<java.lang.String, java.lang.Integer> mRotationAnimationPackageMap;
    private android.view.SurfaceControl mScreenshotLayer;
    private android.graphics.Rect mStartRedBounds;


    public final class Provider implements com.miui.base.MiuiStubRegistry.ImplProvider<com.android.server.wm.MiuiScreenRotationAnimationImpl> {

        /* compiled from: MiuiScreenRotationAnimationImpl$Provider.java */
        public static final class SINGLETON {
            public static final com.android.server.wm.MiuiScreenRotationAnimationImpl INSTANCE = null;

            static {
                    com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = new com.android.server.wm.MiuiScreenRotationAnimationImpl
                    r0.<init>()
                    com.android.server.wm.MiuiScreenRotationAnimationImpl.Provider.SINGLETON.INSTANCE = r0
                    return
            }

            public SINGLETON() {
                    r0 = this;
                    r0.<init>()
                    return
            }
        }

        public Provider() {
                r0 = this;
                r0.<init>()
                return
        }

        public com.android.server.wm.MiuiScreenRotationAnimationImpl provideNewInstance() {
                r1 = this;
                com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = new com.android.server.wm.MiuiScreenRotationAnimationImpl
                r0.<init>()
                return r0
        }

        /* renamed from: provideNewInstance, reason: collision with other method in class */
        public /* bridge */ /* synthetic */ java.lang.Object m5340provideNewInstance() {
                r1 = this;
                com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = r1.provideNewInstance()
                return r0
        }

        public com.android.server.wm.MiuiScreenRotationAnimationImpl provideSingleton() {
                r1 = this;
                com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = com.android.server.wm.MiuiScreenRotationAnimationImpl.Provider.SINGLETON.INSTANCE
                return r0
        }

        /* renamed from: provideSingleton, reason: collision with other method in class */
        public /* bridge */ /* synthetic */ java.lang.Object m5341provideSingleton() {
                r1 = this;
                com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = r1.provideSingleton()
                return r0
        }
    }

    public static /* synthetic */ void $r8$lambda$qCxgB6MlChf_El4NGykaxpVUJqg(com.android.server.wm.MiuiScreenRotationAnimationImpl r0) {
            r0.removeScreenshotLayer()
            return
    }

    /* renamed from: -$$Nest$mupdateListFromCloud, reason: not valid java name */
    static /* bridge */ /* synthetic */ void m5339$$Nest$mupdateListFromCloud(com.android.server.wm.MiuiScreenRotationAnimationImpl r0) {
            r0.updateListFromCloud()
            return
    }

    public MiuiScreenRotationAnimationImpl() {
            r1 = this;
            r1.<init>()
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r1.mRotationAnimationPackageMap = r0
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r1.mRotationAnimationActivityMap = r0
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r1.mRotationAnimationActivityPolicyMap = r0
            android.graphics.Rect r0 = new android.graphics.Rect
            r0.<init>()
            r1.mStartRedBounds = r0
            r0 = 0
            r1.mAnimationType = r0
            return
    }

    static com.android.server.wm.MiuiScreenRotationAnimationImpl getInstance() {
            com.android.server.wm.MiuiScreenRotationAnimationStub r0 = com.android.server.wm.MiuiScreenRotationAnimationStub.get()
            com.android.server.wm.MiuiScreenRotationAnimationImpl r0 = (com.android.server.wm.MiuiScreenRotationAnimationImpl) r0
            return r0
    }

    private boolean isDisplayFolded(com.android.server.wm.ActivityRecord r2) {
            r1 = this;
            com.android.server.wm.ActivityTaskManagerService r0 = r2.mAtmService
            com.android.server.wm.WindowManagerService r0 = r0.mWindowManager
            com.android.server.policy.WindowManagerPolicy r0 = r0.mPolicy
            boolean r0 = r0.isDisplayFolded()
            return r0
    }

    private boolean needDefaultRotationAnimation(com.android.server.wm.ActivityRecord r2) {
            r1 = this;
            boolean r0 = com.android.server.wm.MiuiOrientationStub.IS_TABLET
            if (r0 != 0) goto L1f
            boolean r0 = miui.util.MiuiMultiDisplayTypeInfo.isFoldDevice()
            if (r0 == 0) goto L10
            boolean r0 = r1.isDisplayFolded(r2)
            if (r0 == 0) goto L1f
        L10:
            boolean r0 = miui.util.MiuiMultiDisplayTypeInfo.isFlipDevice()
            if (r0 == 0) goto L1d
            boolean r0 = r1.isDisplayFolded(r2)
            if (r0 == 0) goto L1d
            goto L1f
        L1d:
            r0 = 0
            goto L20
        L1f:
            r0 = 1
        L20:
            return r0
    }

    private void registerDataObserver() {
            r4 = this;
            r4.updateListFromLocal()
            android.content.Context r0 = r4.mContext
            android.content.ContentResolver r0 = r0.getContentResolver()
            android.net.Uri r1 = android.provider.MiuiSettings.SettingsCloudData.getCloudDataNotifyUri()
            com.android.server.wm.MiuiScreenRotationAnimationImpl$1 r2 = new com.android.server.wm.MiuiScreenRotationAnimationImpl$1
            android.os.Handler r3 = com.android.server.MiuiBgThread.getHandler()
            r2.<init>(r4, r3)
            r3 = 1
            r0.registerContentObserver(r1, r3, r2)
            return
    }

    private void removeScreenshotLayer() {
            r2 = this;
            android.view.SurfaceControl r0 = r2.mScreenshotLayer
            if (r0 == 0) goto L40
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = " DESTROY"
            java.lang.StringBuilder r0 = r0.append(r1)
            android.view.SurfaceControl r1 = r2.mScreenshotLayer
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "MiuiScreenRotationAnimationImpl"
            android.util.Slog.i(r1, r0)
            com.android.server.wm.ActivityTaskManagerService r0 = r2.mAtmService
            com.android.server.wm.WindowManagerService r0 = r0.mWindowManager
            java.util.function.Supplier r0 = r0.mTransactionFactory
            java.lang.Object r0 = r0.get()
            android.view.SurfaceControl$Transaction r0 = (android.view.SurfaceControl.Transaction) r0
            android.view.SurfaceControl r1 = r2.mScreenshotLayer
            boolean r1 = r1.isValid()
            if (r1 == 0) goto L37
            android.view.SurfaceControl r1 = r2.mScreenshotLayer
            r0.remove(r1)
        L37:
            r1 = 0
            r2.mScreenshotLayer = r1
            r0.apply()
            r0.close()
        L40:
            return
    }

    private void updateListFromCloud() {
            r3 = this;
            android.content.Context r0 = r3.mContext
            java.lang.String r1 = "screen_rotation_animation_package_list"
            java.lang.String r2 = "miuiScreenRotationAnimation"
            r3.updateListFromCloud(r0, r2, r1)
            android.content.Context r0 = r3.mContext
            java.lang.String r1 = "screen_rotation_animation_activity_list"
            r3.updateListFromCloud(r0, r2, r1)
            return
    }

    private void updateListFromCloud(android.content.Context r18, java.lang.String r19, java.lang.String r20) {
            r17 = this;
            r1 = r17
            r2 = r19
            r3 = r20
            java.lang.String r4 = "MiuiScreenRotationAnimationImpl"
            android.content.ContentResolver r0 = r18.getContentResolver()     // Catch: org.json.JSONException -> L113
            r5 = 0
            java.lang.String r0 = android.provider.MiuiSettings.SettingsCloudData.getCloudDataString(r0, r2, r3, r5)     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r5 = new java.lang.StringBuilder     // Catch: org.json.JSONException -> L113
            r5.<init>()     // Catch: org.json.JSONException -> L113
            java.lang.String r6 = "updateListFromCloud: data: "
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r5 = r5.append(r0)     // Catch: org.json.JSONException -> L113
            java.lang.String r6 = " moduleName="
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r5 = r5.append(r2)     // Catch: org.json.JSONException -> L113
            java.lang.String r6 = " key="
            java.lang.StringBuilder r5 = r5.append(r6)     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r5 = r5.append(r3)     // Catch: org.json.JSONException -> L113
            java.lang.String r5 = r5.toString()     // Catch: org.json.JSONException -> L113
            android.util.Slog.d(r4, r5)     // Catch: org.json.JSONException -> L113
            boolean r5 = android.text.TextUtils.isEmpty(r0)     // Catch: org.json.JSONException -> L113
            if (r5 == 0) goto L43
            return
        L43:
            org.json.JSONArray r5 = new org.json.JSONArray     // Catch: org.json.JSONException -> L113
            r5.<init>(r0)     // Catch: org.json.JSONException -> L113
            int r6 = r3.hashCode()     // Catch: org.json.JSONException -> L113
            r7 = 0
            r8 = 1
            switch(r6) {
                case 1242053125: goto L5d;
                case 1798511584: goto L52;
                default: goto L51;
            }     // Catch: org.json.JSONException -> L113
        L51:
            goto L68
        L52:
            java.lang.String r6 = "screen_rotation_animation_package_list"
            boolean r6 = r3.equals(r6)     // Catch: org.json.JSONException -> L113
            if (r6 == 0) goto L51
            r6 = r7
            goto L69
        L5d:
            java.lang.String r6 = "screen_rotation_animation_activity_list"
            boolean r6 = r3.equals(r6)     // Catch: org.json.JSONException -> L113
            if (r6 == 0) goto L51
            r6 = r8
            goto L69
        L68:
            r6 = -1
        L69:
            java.lang.String r9 = ""
            r10 = 2
            java.lang.String r11 = ","
            switch(r6) {
                case 0: goto Lc6;
                case 1: goto L73;
                default: goto L71;
            }
        L71:
            goto L112
        L73:
            java.util.Map<java.lang.String, java.lang.Integer> r6 = r1.mRotationAnimationActivityMap     // Catch: org.json.JSONException -> L113
            r6.clear()     // Catch: org.json.JSONException -> L113
            java.util.Map<java.lang.String, java.lang.Integer> r6 = r1.mRotationAnimationActivityPolicyMap     // Catch: org.json.JSONException -> L113
            r6.clear()     // Catch: org.json.JSONException -> L113
            r6 = 0
        L7e:
            int r12 = r5.length()     // Catch: org.json.JSONException -> L113
            if (r6 >= r12) goto Lac
            java.lang.String r12 = r5.getString(r6)     // Catch: org.json.JSONException -> L113
            java.lang.String[] r12 = r12.split(r11)     // Catch: org.json.JSONException -> L113
            int r13 = r12.length     // Catch: org.json.JSONException -> L113
            if (r13 != r10) goto L92
            r13 = r12[r8]     // Catch: org.json.JSONException -> L113
            goto L93
        L92:
            r13 = r9
        L93:
            java.util.Map<java.lang.String, java.lang.Integer> r14 = r1.mRotationAnimationActivityMap     // Catch: org.json.JSONException -> L113
            r15 = r12[r7]     // Catch: org.json.JSONException -> L113
            r16 = r7
            r7 = r12[r16]     // Catch: org.json.JSONException -> L113
            int r7 = r1.screenRotationStringToType(r7, r13)     // Catch: org.json.JSONException -> L113
            java.lang.Integer r7 = java.lang.Integer.valueOf(r7)     // Catch: org.json.JSONException -> L113
            r14.put(r15, r7)     // Catch: org.json.JSONException -> L113
            int r6 = r6 + 1
            r7 = r16
            goto L7e
        Lac:
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: org.json.JSONException -> L113
            r6.<init>()     // Catch: org.json.JSONException -> L113
            java.lang.String r7 = "updateListFromCloud: mRotationAnimationActivityMap: "
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: org.json.JSONException -> L113
            java.util.Map<java.lang.String, java.lang.Integer> r7 = r1.mRotationAnimationActivityMap     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: org.json.JSONException -> L113
            java.lang.String r6 = r6.toString()     // Catch: org.json.JSONException -> L113
            android.util.Slog.d(r4, r6)     // Catch: org.json.JSONException -> L113
            goto L112
        Lc6:
            r16 = r7
            java.util.Map<java.lang.String, java.lang.Integer> r6 = r1.mRotationAnimationPackageMap     // Catch: org.json.JSONException -> L113
            r6.clear()     // Catch: org.json.JSONException -> L113
            r6 = 0
        Lce:
            int r7 = r5.length()     // Catch: org.json.JSONException -> L113
            if (r6 >= r7) goto Lf8
            java.lang.String r7 = r5.getString(r6)     // Catch: org.json.JSONException -> L113
            java.lang.String[] r7 = r7.split(r11)     // Catch: org.json.JSONException -> L113
            int r12 = r7.length     // Catch: org.json.JSONException -> L113
            if (r12 != r10) goto Le2
            r12 = r7[r8]     // Catch: org.json.JSONException -> L113
            goto Le3
        Le2:
            r12 = r9
        Le3:
            java.util.Map<java.lang.String, java.lang.Integer> r13 = r1.mRotationAnimationPackageMap     // Catch: org.json.JSONException -> L113
            r14 = r7[r16]     // Catch: org.json.JSONException -> L113
            r15 = r7[r16]     // Catch: org.json.JSONException -> L113
            int r15 = r1.screenRotationStringToType(r15, r12)     // Catch: org.json.JSONException -> L113
            java.lang.Integer r15 = java.lang.Integer.valueOf(r15)     // Catch: org.json.JSONException -> L113
            r13.put(r14, r15)     // Catch: org.json.JSONException -> L113
            int r6 = r6 + 1
            goto Lce
        Lf8:
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: org.json.JSONException -> L113
            r6.<init>()     // Catch: org.json.JSONException -> L113
            java.lang.String r7 = "updateListFromCloud: mRotationAnimationPackageMap: "
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: org.json.JSONException -> L113
            java.util.Map<java.lang.String, java.lang.Integer> r7 = r1.mRotationAnimationPackageMap     // Catch: org.json.JSONException -> L113
            java.lang.StringBuilder r6 = r6.append(r7)     // Catch: org.json.JSONException -> L113
            java.lang.String r6 = r6.toString()     // Catch: org.json.JSONException -> L113
            android.util.Slog.d(r4, r6)     // Catch: org.json.JSONException -> L113
        L112:
            goto L11a
        L113:
            r0 = move-exception
            java.lang.String r5 = "exception when updateListFromCloud: "
            android.util.Slog.e(r4, r5, r0)
        L11a:
            return
    }

    private void updateListFromLocal() {
            r13 = this;
            android.content.res.Resources r0 = r13.mResources
            r1 = 285409623(0x11030157, float:1.0334491E-28)
            java.lang.String[] r0 = r0.getStringArray(r1)
            r1 = 0
        La:
            int r2 = r0.length
            java.lang.String r3 = ""
            r4 = 2
            java.lang.String r5 = ","
            r6 = 0
            r7 = 1
            if (r1 >= r2) goto L33
            r2 = r0[r1]
            java.lang.String[] r2 = r2.split(r5)
            int r5 = r2.length
            if (r5 != r4) goto L1f
            r3 = r2[r7]
        L1f:
            java.util.Map<java.lang.String, java.lang.Integer> r4 = r13.mRotationAnimationPackageMap
            r5 = r2[r6]
            r6 = r2[r6]
            int r6 = r13.screenRotationStringToType(r6, r3)
            java.lang.Integer r6 = java.lang.Integer.valueOf(r6)
            r4.put(r5, r6)
            int r1 = r1 + 1
            goto La
        L33:
            android.content.res.Resources r1 = r13.mResources
            r2 = 285409622(0x11030156, float:1.033449E-28)
            java.lang.String[] r1 = r1.getStringArray(r2)
            r2 = 0
        L3d:
            int r8 = r1.length
            if (r2 >= r8) goto L61
            r8 = r1[r2]
            java.lang.String[] r8 = r8.split(r5)
            int r9 = r8.length
            if (r9 != r4) goto L4c
            r9 = r8[r7]
            goto L4d
        L4c:
            r9 = r3
        L4d:
            java.util.Map<java.lang.String, java.lang.Integer> r10 = r13.mRotationAnimationActivityMap
            r11 = r8[r6]
            r12 = r8[r6]
            int r12 = r13.screenRotationStringToType(r12, r9)
            java.lang.Integer r12 = java.lang.Integer.valueOf(r12)
            r10.put(r11, r12)
            int r2 = r2 + 1
            goto L3d
        L61:
            return
    }

    public void captureSnapShotImmeidately(com.android.server.wm.ActivityRecord r11, com.android.server.wm.DisplayContent r12) {
            r10 = this;
            boolean r0 = r12.isRotationChanging()
            if (r0 == 0) goto Lcc
            android.content.ComponentName r1 = r11.mActivityComponent
            java.lang.String r1 = r1.flattenToShortString()
            int r1 = r10.getRotationAnimationPolicy(r1)
            r2 = 1
            r1 = r1 & r2
            if (r1 != 0) goto L16
            goto Lcc
        L16:
            android.graphics.Rect r1 = new android.graphics.Rect
            android.view.DisplayInfo r3 = r12.mDisplayInfo
            int r3 = r3.logicalWidth
            android.view.DisplayInfo r4 = r12.mDisplayInfo
            int r4 = r4.logicalHeight
            r5 = 0
            r1.<init>(r5, r5, r3, r4)
            com.android.server.wm.WindowManagerService r3 = r12.mWmService
            java.util.function.Supplier r3 = r3.mTransactionFactory
            java.lang.Object r3 = r3.get()
            android.view.SurfaceControl$Transaction r3 = (android.view.SurfaceControl.Transaction) r3
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = new android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder
            android.view.SurfaceControl r5 = r12.getSurfaceControl()
            r4.<init>(r5)
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r4 = r4.setSourceCrop(r1)
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r4
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r4 = r4.setSecureContentPolicy(r2)
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r4
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r4 = r4.setProtectedContentPolicy(r2)
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r4
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r4 = r4.setPreserveDisplayColors(r2)
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r4
            android.window.ScreenCaptureInternal$CaptureArgs$Builder r4 = r4.setNeedCaptureDimming(r2)
            android.window.ScreenCaptureInternal$LayerCaptureArgs$Builder r4 = (android.window.ScreenCaptureInternal.LayerCaptureArgs.Builder) r4
            android.window.ScreenCaptureInternal$LayerCaptureArgs r4 = r4.build()
            com.android.server.wm.WindowManagerServiceStub r5 = com.android.server.wm.WindowManagerServiceStub.get()
            android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer r5 = r5.getResolutionSwitchShotBuffer(r0, r1)
            if (r5 != 0) goto L67
            android.window.ScreenCaptureInternal$ScreenshotHardwareBuffer r5 = android.window.ScreenCaptureInternal.captureLayers(r4)
        L67:
            if (r5 != 0) goto L6b
            r6 = 0
            goto L6f
        L6b:
            android.hardware.HardwareBuffer r6 = r5.getHardwareBuffer()
        L6f:
            if (r6 == 0) goto Lc4
            int r7 = r6.getWidth()
            if (r7 <= r2) goto Lc4
            int r7 = r6.getHeight()
            if (r7 > r2) goto L7f
            goto Lc4
        L7f:
            android.view.SurfaceControl$Builder r7 = r12.makeOverlay()
            java.lang.String r8 = "RotationScreenshot"
            android.view.SurfaceControl$Builder r7 = r7.setName(r8)
            android.view.SurfaceControl$Builder r2 = r7.setOpaque(r2)
            java.lang.String r7 = "ScreenRotationAnimation"
            android.view.SurfaceControl$Builder r2 = r2.setCallsite(r7)
            android.view.SurfaceControl$Builder r2 = r2.setBLASTLayer()
            android.view.SurfaceControl r2 = r2.build()
            r10.mScreenshotLayer = r2
            android.view.SurfaceControl r2 = r10.mScreenshotLayer
            com.android.internal.policy.TransitionAnimation.configureScreenshotLayer(r3, r2, r5)
            android.view.SurfaceControl r2 = r10.mScreenshotLayer
            r3.show(r2)
            android.view.SurfaceControl r2 = r10.mScreenshotLayer
            r7 = 2147483647(0x7fffffff, float:NaN)
            r3.setLayer(r2, r7)
            r3.apply()
            r3.close()
            r6.close()
            com.android.server.wm.WindowManagerService r2 = r12.mWmService
            com.android.server.wm.WindowManagerService$H r2 = r2.mH
            java.lang.Runnable r7 = r10.mRemoveScreenshotLayerTimeout
            r8 = 200(0xc8, double:9.9E-322)
            r2.postDelayed(r7, r8)
            return
        Lc4:
            java.lang.String r2 = "MiuiScreenRotationAnimationImpl"
            java.lang.String r7 = "Failed to capture screenshot for "
            android.util.Slog.w(r2, r7)
            return
        Lcc:
            return
    }

    public int getRotationAnimationPolicy(java.lang.String r3) {
            r2 = this;
            java.util.Map<java.lang.String, java.lang.Integer> r0 = r2.mRotationAnimationActivityPolicyMap
            java.lang.Object r0 = r0.get(r3)
            boolean r1 = r0 instanceof java.lang.Integer
            if (r1 == 0) goto L12
            r1 = r0
            java.lang.Integer r1 = (java.lang.Integer) r1
            int r1 = r1.intValue()
            goto L13
        L12:
            r1 = 0
        L13:
            return r1
    }

    public int getRotationAnimationType(com.android.server.wm.ActivityRecord r3) {
            r2 = this;
            boolean r0 = r2.needDefaultRotationAnimation(r3)
            if (r0 == 0) goto L8
            r0 = 0
            goto L9
        L8:
            r0 = 4
        L9:
            r2.mAnimationType = r0
            if (r3 != 0) goto L10
            int r0 = r2.mAnimationType
            return r0
        L10:
            android.content.ComponentName r0 = r3.mActivityComponent
            java.lang.String r0 = r0.flattenToShortString()
            int r0 = r2.getRotationAnimationTypeByConponent(r0)
            r1 = -1
            if (r0 == r1) goto L1e
            return r0
        L1e:
            java.lang.String r1 = r3.packageName
            int r0 = r2.getRotationAnimationTypeByPackage(r1)
            return r0
    }

    public int getRotationAnimationTypeByConponent(java.lang.String r3) {
            r2 = this;
            java.util.Map<java.lang.String, java.lang.Integer> r0 = r2.mRotationAnimationActivityMap
            java.lang.Object r0 = r0.get(r3)
            boolean r1 = r0 instanceof java.lang.Integer
            if (r1 == 0) goto L12
            r1 = r0
            java.lang.Integer r1 = (java.lang.Integer) r1
            int r1 = r1.intValue()
            goto L13
        L12:
            r1 = -1
        L13:
            return r1
    }

    public int getRotationAnimationTypeByPackage(java.lang.String r3) {
            r2 = this;
            java.util.Map<java.lang.String, java.lang.Integer> r0 = r2.mRotationAnimationPackageMap
            java.lang.Object r0 = r0.get(r3)
            boolean r1 = r0 instanceof java.lang.Integer
            if (r1 == 0) goto L12
            r1 = r0
            java.lang.Integer r1 = (java.lang.Integer) r1
            int r1 = r1.intValue()
            goto L14
        L12:
            int r1 = r2.mAnimationType
        L14:
            return r1
    }

    public android.graphics.Rect getStartRedBounds() {
            r1 = this;
            android.graphics.Rect r0 = r1.mStartRedBounds
            return r0
    }

    public void init(android.content.Context r2, com.android.server.wm.ActivityTaskManagerService r3) {
            r1 = this;
            r1.mAtmService = r3
            r1.mContext = r2
            android.content.Context r0 = r1.mContext
            android.content.res.Resources r0 = r0.getResources()
            r1.mResources = r0
            com.android.server.wm.MiuiScreenRotationAnimationImpl$$ExternalSyntheticLambda0 r0 = new com.android.server.wm.MiuiScreenRotationAnimationImpl$$ExternalSyntheticLambda0
            r0.<init>(r1)
            r1.mRemoveScreenshotLayerTimeout = r0
            return
    }

    public boolean needCaptureScreenshot(com.android.server.wm.ActivityRecord r4) {
            r3 = this;
            int r0 = r3.getRotationAnimationType(r4)
            r1 = 1
            if (r0 == r1) goto Lc
            r2 = 2
            if (r0 != r2) goto Lb
            goto Lc
        Lb:
            r1 = 0
        Lc:
            return r1
    }

    public void onSystemReady() {
            r0 = this;
            r0.registerDataObserver()
            return
    }

    java.lang.String parseScreenRotationPolicy(java.lang.String r6, java.lang.String r7) {
            r5 = this;
            r0 = 0
            java.lang.String[] r1 = new java.lang.String[r0]
            r2 = 0
            boolean r3 = android.text.TextUtils.isEmpty(r7)
            if (r3 != 0) goto L10
            java.lang.String r3 = ":"
            java.lang.String[] r1 = r7.split(r3)
        L10:
            int r3 = r1.length
            r4 = 1
            if (r3 > r4) goto L15
            return r7
        L15:
            int r3 = r1.length
            int r3 = r3 - r4
        L17:
            if (r3 <= 0) goto L23
            r4 = r1[r3]
            int r4 = r5.screenRotationStringToPolicy(r4)
            r2 = r2 | r4
            int r3 = r3 + (-1)
            goto L17
        L23:
            java.util.Map<java.lang.String, java.lang.Integer> r3 = r5.mRotationAnimationActivityPolicyMap
            java.lang.Integer r4 = java.lang.Integer.valueOf(r2)
            r3.put(r6, r4)
            r0 = r1[r0]
            return r0
    }

    public void removeScreenshotLayer(android.view.SurfaceControl.Transaction r3) {
            r2 = this;
            com.android.server.wm.ActivityTaskManagerService r0 = r2.mAtmService
            com.android.server.wm.WindowManagerService r0 = r0.mWindowManager
            com.android.server.wm.WindowManagerService$H r0 = r0.mH
            java.lang.Runnable r1 = r2.mRemoveScreenshotLayerTimeout
            r0.removeCallbacks(r1)
            android.view.SurfaceControl r0 = r2.mScreenshotLayer
            if (r0 == 0) goto L39
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = " removeScreenshotLayer "
            java.lang.StringBuilder r0 = r0.append(r1)
            android.view.SurfaceControl r1 = r2.mScreenshotLayer
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "MiuiScreenRotationAnimationImpl"
            android.util.Slog.i(r1, r0)
            android.view.SurfaceControl r0 = r2.mScreenshotLayer
            boolean r0 = r0.isValid()
            if (r0 == 0) goto L36
            android.view.SurfaceControl r0 = r2.mScreenshotLayer
            r3.remove(r0)
        L36:
            r0 = 0
            r2.mScreenshotLayer = r0
        L39:
            return
    }

    public void resetRedBounds() {
            r1 = this;
            android.graphics.Rect r0 = r1.mStartRedBounds
            r0.setEmpty()
            return
    }

    int screenRotationStringToPolicy(java.lang.String r3) {
            r2 = this;
            r0 = 0
            boolean r1 = android.text.TextUtils.isEmpty(r3)
            if (r1 != 0) goto L1f
            int r1 = r3.hashCode()
            switch(r1) {
                case -576930452: goto Lf;
                default: goto Le;
            }
        Le:
            goto L19
        Lf:
            java.lang.String r1 = "captureScreenShot"
            boolean r1 = r3.equals(r1)
            if (r1 == 0) goto Le
            r1 = 0
            goto L1a
        L19:
            r1 = -1
        L1a:
            switch(r1) {
                case 0: goto L1e;
                default: goto L1d;
            }
        L1d:
            goto L1f
        L1e:
            r0 = 1
        L1f:
            return r0
    }

    int screenRotationStringToType(java.lang.String r5, java.lang.String r6) {
            r4 = this;
            java.lang.String r6 = r4.parseScreenRotationPolicy(r5, r6)
            boolean r0 = com.android.server.wm.MiuiOrientationStub.IS_TABLET
            r1 = 0
            r2 = 4
            if (r0 == 0) goto Lc
            r0 = r1
            goto Ld
        Lc:
            r0 = r2
        Ld:
            boolean r3 = android.text.TextUtils.isEmpty(r6)
            if (r3 != 0) goto L5d
            int r3 = r6.hashCode()
            switch(r3) {
                case -1364013995: goto L44;
                case -974655450: goto L3a;
                case 3732: goto L2f;
                case 1663419686: goto L25;
                case 1772223387: goto L1b;
                default: goto L1a;
            }
        L1a:
            goto L4e
        L1b:
            java.lang.String r1 = "centerTopVideo"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 1
            goto L4f
        L25:
            java.lang.String r1 = "centerVideo"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 2
            goto L4f
        L2f:
            java.lang.String r1 = "ui"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1a
            r1 = r2
            goto L4f
        L3a:
            java.lang.String r2 = "topVideo"
            boolean r2 = r6.equals(r2)
            if (r2 == 0) goto L1a
            goto L4f
        L44:
            java.lang.String r1 = "center"
            boolean r1 = r6.equals(r1)
            if (r1 == 0) goto L1a
            r1 = 3
            goto L4f
        L4e:
            r1 = -1
        L4f:
            switch(r1) {
                case 0: goto L5b;
                case 1: goto L59;
                case 2: goto L57;
                case 3: goto L55;
                case 4: goto L53;
                default: goto L52;
            }
        L52:
            goto L5d
        L53:
            r0 = 5
            goto L5d
        L55:
            r0 = 4
            goto L5d
        L57:
            r0 = 3
            goto L5d
        L59:
            r0 = 2
            goto L5d
        L5b:
            r0 = 1
        L5d:
            return r0
    }

    public void updateRedBounds(android.graphics.Rect r3) {
            r2 = this;
            android.graphics.Rect r0 = r2.mStartRedBounds
            boolean r0 = r0.isEmpty()
            if (r0 == 0) goto L29
            boolean r0 = r3.isValid()
            if (r0 == 0) goto L29
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "updateRedBounds originalBounds ="
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.String r0 = r0.toString()
            java.lang.String r1 = "MiuiScreenRotationAnimationImpl"
            android.util.Slog.d(r1, r0)
            r2.mStartRedBounds = r3
        L29:
            return
    }
}
