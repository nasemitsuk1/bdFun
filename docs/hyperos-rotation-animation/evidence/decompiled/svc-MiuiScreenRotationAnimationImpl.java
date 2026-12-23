package com.android.server.wm;

import android.content.Context;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.provider.MiuiSettings;
import android.text.TextUtils;
import android.util.Slog;
import android.view.SurfaceControl;
import android.window.ScreenCaptureInternal;
import com.android.internal.policy.TransitionAnimation;
import com.android.server.MiuiBgThread;
import com.android.server.am.AdjProcessList;
import com.miui.base.MiuiStubRegistry;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import miui.util.MiuiMultiDisplayTypeInfo;
import org.json.JSONArray;
import org.json.JSONException;

/* loaded from: D:\work\.toolchain\downloads\rot-research\dex\miui-services\classes.dex */
public class MiuiScreenRotationAnimationImpl implements MiuiScreenRotationAnimationStub {
    private static final int ANIMATION_POLICY_CAPTURE_SNAPSHOT = 1;
    private static final int ANIMATION_TYPE_CENTER = 4;
    private static final int ANIMATION_TYPE_CENTER_TOP_VIDEO = 2;
    private static final int ANIMATION_TYPE_CENTER_VIDEO = 3;
    private static final int ANIMATION_TYPE_DEFAULT = 0;
    private static final int ANIMATION_TYPE_INVALID = -1;
    private static final int ANIMATION_TYPE_TOP_VIDEO = 1;
    private static final int ANIMATION_TYPE_UI = 5;
    private static final String MIUI_SCREEN_ROTATION_ANIMTION_ACTIVITY_KEY = "screen_rotation_animation_activity_list";
    private static final String MIUI_SCREEN_ROTATION_ANIMTION_PACKAGE_KEY = "screen_rotation_animation_package_list";
    private static final String MODULE_NAME = "miuiScreenRotationAnimation";
    private static final String TAG = "MiuiScreenRotationAnimationImpl";
    private ActivityTaskManagerService mAtmService;
    private Context mContext;
    public Runnable mRemoveScreenshotLayerTimeout;
    private Resources mResources;
    private SurfaceControl mScreenshotLayer;
    private final Map<String, Integer> mRotationAnimationPackageMap = new ConcurrentHashMap();
    private final Map<String, Integer> mRotationAnimationActivityMap = new ConcurrentHashMap();
    private final Map<String, Integer> mRotationAnimationActivityPolicyMap = new ConcurrentHashMap();
    private Rect mStartRedBounds = new Rect();
    private int mAnimationType = 0;

    public final class Provider implements MiuiStubRegistry.ImplProvider<MiuiScreenRotationAnimationImpl> {

        /* compiled from: MiuiScreenRotationAnimationImpl$Provider.java */
        public static final class SINGLETON {
            public static final MiuiScreenRotationAnimationImpl INSTANCE = new MiuiScreenRotationAnimationImpl();
        }

        /* renamed from: provideSingleton, reason: merged with bridge method [inline-methods] */
        public MiuiScreenRotationAnimationImpl m5341provideSingleton() {
            return SINGLETON.INSTANCE;
        }

        /* renamed from: provideNewInstance, reason: merged with bridge method [inline-methods] */
        public MiuiScreenRotationAnimationImpl m5340provideNewInstance() {
            return new MiuiScreenRotationAnimationImpl();
        }
    }

    static MiuiScreenRotationAnimationImpl getInstance() {
        return (MiuiScreenRotationAnimationImpl) MiuiScreenRotationAnimationStub.get();
    }

    public void init(Context context, ActivityTaskManagerService atms) {
        this.mAtmService = atms;
        this.mContext = context;
        this.mResources = this.mContext.getResources();
        this.mRemoveScreenshotLayerTimeout = new Runnable() { // from class: com.android.server.wm.MiuiScreenRotationAnimationImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                MiuiScreenRotationAnimationImpl.this.removeScreenshotLayer();
            }
        };
    }

    public void onSystemReady() {
        registerDataObserver();
    }

    public void updateRedBounds(Rect originalBounds) {
        if (this.mStartRedBounds.isEmpty() && originalBounds.isValid()) {
            Slog.d(TAG, "updateRedBounds originalBounds =" + originalBounds);
            this.mStartRedBounds = originalBounds;
        }
    }

    public Rect getStartRedBounds() {
        return this.mStartRedBounds;
    }

    public void resetRedBounds() {
        this.mStartRedBounds.setEmpty();
    }

    private void registerDataObserver() {
        updateListFromLocal();
        this.mContext.getContentResolver().registerContentObserver(MiuiSettings.SettingsCloudData.getCloudDataNotifyUri(), true, new ContentObserver(MiuiBgThread.getHandler()) { // from class: com.android.server.wm.MiuiScreenRotationAnimationImpl.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                Slog.i(MiuiScreenRotationAnimationImpl.TAG, "ScreenRotationAnimationCloudData onChange--");
                MiuiScreenRotationAnimationImpl.this.updateListFromCloud();
            }
        });
    }

    private void updateListFromLocal() {
        String[] rotationAnimationPackages = this.mResources.getStringArray(285409623);
        int i = 0;
        while (true) {
            String str = "";
            if (i >= rotationAnimationPackages.length) {
                break;
            }
            String[] split = rotationAnimationPackages[i].split(",");
            if (split.length == 2) {
                str = split[1];
            }
            this.mRotationAnimationPackageMap.put(split[0], Integer.valueOf(screenRotationStringToType(split[0], str)));
            i++;
        }
        String[] rotationAnimationActivities = this.mResources.getStringArray(285409622);
        for (String str2 : rotationAnimationActivities) {
            String[] split2 = str2.split(",");
            String str3 = split2.length == 2 ? split2[1] : "";
            this.mRotationAnimationActivityMap.put(split2[0], Integer.valueOf(screenRotationStringToType(split2[0], str3)));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateListFromCloud() {
        updateListFromCloud(this.mContext, MODULE_NAME, MIUI_SCREEN_ROTATION_ANIMTION_PACKAGE_KEY);
        updateListFromCloud(this.mContext, MODULE_NAME, MIUI_SCREEN_ROTATION_ANIMTION_ACTIVITY_KEY);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    private void updateListFromCloud(Context context, String moduleName, String key) {
        char c;
        try {
            String data = MiuiSettings.SettingsCloudData.getCloudDataString(context.getContentResolver(), moduleName, key, (String) null);
            Slog.d(TAG, "updateListFromCloud: data: " + data + " moduleName=" + moduleName + " key=" + key);
            if (TextUtils.isEmpty(data)) {
            }
            JSONArray apps = new JSONArray(data);
            char c2 = 0;
            switch (key.hashCode()) {
                case 1242053125:
                    if (key.equals(MIUI_SCREEN_ROTATION_ANIMTION_ACTIVITY_KEY)) {
                        c = 1;
                        break;
                    }
                    c = 65535;
                    break;
                case 1798511584:
                    if (key.equals(MIUI_SCREEN_ROTATION_ANIMTION_PACKAGE_KEY)) {
                        c = 0;
                        break;
                    }
                    c = 65535;
                    break;
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    this.mRotationAnimationPackageMap.clear();
                    for (int i = 0; i < apps.length(); i++) {
                        String[] split = apps.getString(i).split(",");
                        String str = split.length == 2 ? split[1] : "";
                        this.mRotationAnimationPackageMap.put(split[0], Integer.valueOf(screenRotationStringToType(split[0], str)));
                    }
                    Slog.d(TAG, "updateListFromCloud: mRotationAnimationPackageMap: " + this.mRotationAnimationPackageMap);
                    break;
                case 1:
                    this.mRotationAnimationActivityMap.clear();
                    this.mRotationAnimationActivityPolicyMap.clear();
                    int i2 = 0;
                    while (i2 < apps.length()) {
                        String[] split2 = apps.getString(i2).split(",");
                        String str2 = split2.length == 2 ? split2[1] : "";
                        char c3 = c2;
                        this.mRotationAnimationActivityMap.put(split2[c2], Integer.valueOf(screenRotationStringToType(split2[c3], str2)));
                        i2++;
                        c2 = c3;
                    }
                    Slog.d(TAG, "updateListFromCloud: mRotationAnimationActivityMap: " + this.mRotationAnimationActivityMap);
                    break;
            }
        } catch (JSONException e) {
            Slog.e(TAG, "exception when updateListFromCloud: ", e);
        }
    }

    String parseScreenRotationPolicy(String name, String value) {
        String[] policys = new String[0];
        int policy = 0;
        if (!TextUtils.isEmpty(value)) {
            policys = value.split(":");
        }
        if (policys.length <= 1) {
            return value;
        }
        for (int i = policys.length - 1; i > 0; i--) {
            policy |= screenRotationStringToPolicy(policys[i]);
        }
        this.mRotationAnimationActivityPolicyMap.put(name, Integer.valueOf(policy));
        return policys[0];
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:26:0x0041, code lost:
    
        if (r6.equals("topVideo") != false) goto L27;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    int screenRotationStringToType(java.lang.String r5, java.lang.String r6) {
        /*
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
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.MiuiScreenRotationAnimationImpl.screenRotationStringToType(java.lang.String, java.lang.String):int");
    }

    int screenRotationStringToPolicy(String policyStr) {
        char c;
        if (!TextUtils.isEmpty(policyStr)) {
            switch (policyStr.hashCode()) {
                case -576930452:
                    if (policyStr.equals("captureScreenShot")) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
            }
            return 0;
        }
        return 0;
    }

    public int getRotationAnimationType(ActivityRecord activityRecord) {
        this.mAnimationType = needDefaultRotationAnimation(activityRecord) ? 0 : 4;
        if (activityRecord == null) {
            return this.mAnimationType;
        }
        int animationType = getRotationAnimationTypeByConponent(activityRecord.mActivityComponent.flattenToShortString());
        if (animationType != -1) {
            return animationType;
        }
        return getRotationAnimationTypeByPackage(activityRecord.packageName);
    }

    public boolean needCaptureScreenshot(ActivityRecord activityRecord) {
        int animationType = getRotationAnimationType(activityRecord);
        return animationType == 1 || animationType == 2;
    }

    public int getRotationAnimationTypeByPackage(String packageName) {
        Object value = this.mRotationAnimationPackageMap.get(packageName);
        return value instanceof Integer ? ((Integer) value).intValue() : this.mAnimationType;
    }

    public int getRotationAnimationTypeByConponent(String activityName) {
        Object value = this.mRotationAnimationActivityMap.get(activityName);
        if (value instanceof Integer) {
            return ((Integer) value).intValue();
        }
        return -1;
    }

    public int getRotationAnimationPolicy(String activityName) {
        Object value = this.mRotationAnimationActivityPolicyMap.get(activityName);
        if (value instanceof Integer) {
            return ((Integer) value).intValue();
        }
        return 0;
    }

    public void captureSnapShotImmeidately(ActivityRecord activityRecord, DisplayContent displayContent) {
        boolean isDisplayRotation = displayContent.isRotationChanging();
        if (!isDisplayRotation || (getRotationAnimationPolicy(activityRecord.mActivityComponent.flattenToShortString()) & 1) == 0) {
            return;
        }
        Rect cropBounds = new Rect(0, 0, displayContent.mDisplayInfo.logicalWidth, displayContent.mDisplayInfo.logicalHeight);
        SurfaceControl.Transaction t = (SurfaceControl.Transaction) displayContent.mWmService.mTransactionFactory.get();
        ScreenCaptureInternal.LayerCaptureArgs captureArgs = new ScreenCaptureInternal.LayerCaptureArgs.Builder(displayContent.getSurfaceControl()).setSourceCrop(cropBounds).setSecureContentPolicy(1).setProtectedContentPolicy(1).setPreserveDisplayColors(true).setNeedCaptureDimming(true).build();
        ScreenCaptureInternal.ScreenshotHardwareBuffer screenshotBuffer = WindowManagerServiceStub.get().getResolutionSwitchShotBuffer(isDisplayRotation, cropBounds);
        if (screenshotBuffer == null) {
            screenshotBuffer = ScreenCaptureInternal.captureLayers(captureArgs);
        }
        HardwareBuffer buffer = screenshotBuffer == null ? null : screenshotBuffer.getHardwareBuffer();
        if (buffer == null || buffer.getWidth() <= 1 || buffer.getHeight() <= 1) {
            Slog.w(TAG, "Failed to capture screenshot for ");
            return;
        }
        this.mScreenshotLayer = displayContent.makeOverlay().setName("RotationScreenshot").setOpaque(true).setCallsite("ScreenRotationAnimation").setBLASTLayer().build();
        TransitionAnimation.configureScreenshotLayer(t, this.mScreenshotLayer, screenshotBuffer);
        t.show(this.mScreenshotLayer);
        t.setLayer(this.mScreenshotLayer, AdjProcessList.ProcessEntry.LRU_ORDER_NONE);
        t.apply();
        t.close();
        buffer.close();
        displayContent.mWmService.mH.postDelayed(this.mRemoveScreenshotLayerTimeout, 200L);
    }

    public void removeScreenshotLayer(SurfaceControl.Transaction t) {
        this.mAtmService.mWindowManager.mH.removeCallbacks(this.mRemoveScreenshotLayerTimeout);
        if (this.mScreenshotLayer != null) {
            Slog.i(TAG, " removeScreenshotLayer " + this.mScreenshotLayer);
            if (this.mScreenshotLayer.isValid()) {
                t.remove(this.mScreenshotLayer);
            }
            this.mScreenshotLayer = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeScreenshotLayer() {
        if (this.mScreenshotLayer != null) {
            Slog.i(TAG, " DESTROY" + this.mScreenshotLayer);
            SurfaceControl.Transaction t = (SurfaceControl.Transaction) this.mAtmService.mWindowManager.mTransactionFactory.get();
            if (this.mScreenshotLayer.isValid()) {
                t.remove(this.mScreenshotLayer);
            }
            this.mScreenshotLayer = null;
            t.apply();
            t.close();
        }
    }

    private boolean isDisplayFolded(ActivityRecord r) {
        return r.mAtmService.mWindowManager.mPolicy.isDisplayFolded();
    }

    private boolean needDefaultRotationAnimation(ActivityRecord r) {
        return MiuiOrientationStub.IS_TABLET || (MiuiMultiDisplayTypeInfo.isFoldDevice() && !isDisplayFolded(r)) || (MiuiMultiDisplayTypeInfo.isFlipDevice() && isDisplayFolded(r));
    }
}
