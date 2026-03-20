// AOSP 소스트리: frameworks/base/core/java/com/sk/osd/OsdManager.java
package com.sk.osd;

import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

/**
 * OSD (On-Screen Display) Manager 클라이언트 API.
 *
 * TV, 셋톱박스, 키오스크, 산업용 디스플레이에서
 * 볼륨, 밝기, 채널, 자막, 시스템 정보 등을 화면에 오버레이 표시.
 *
 * <pre>
 *   OsdManager osd = SKManager.getOsdManager();
 *
 *   // 볼륨 OSD
 *   osd.showVolume(75, 100, false);
 *
 *   // 소스 전환
 *   osd.showSource("HDMI 1", "4K 60Hz");
 *
 *   // 자막
 *   osd.showSubtitle("안녕하세요, 반갑습니다.");
 *
 *   // 워터마크
 *   osd.showWatermark("demo", "CONFIDENTIAL", 0x44FF0000, 45f);
 *
 *   // 시스템 디버그 정보
 *   osd.showSystemInfo(true);
 * </pre>
 */
public class OsdManager {

    private static final String TAG = "OsdManager";
    private static final String SERVICE_NAME = "sk_osd";

    private static volatile OsdManager sInstance;
    private IOsdManager mService;
    private IOsdCallback mCallbackBinder;
    private boolean mRegistered = false;

    // ── 리스너 ──
    public interface OsdListener {
        default void onShown(String id, String type) {}
        default void onDismissed(String id, String type) {}
    }

    public interface CountdownListener {
        void onTick(String id, int remainingSec);
        void onFinished(String id);
    }

    private OsdListener mOsdListener;
    private CountdownListener mCountdownListener;

    // ── Position 상수 ──
    public static final String TOP_LEFT = "top-left";
    public static final String TOP_CENTER = "top-center";
    public static final String TOP_RIGHT = "top-right";
    public static final String CENTER = "center";
    public static final String BOTTOM_LEFT = "bottom-left";
    public static final String BOTTOM_CENTER = "bottom-center";
    public static final String BOTTOM_RIGHT = "bottom-right";

    // ── 싱글톤 ──

    private OsdManager() {
        IBinder binder = ServiceManager.getService(SERVICE_NAME);
        if (binder != null) {
            mService = IOsdManager.Stub.asInterface(binder);
        } else {
            Log.e(TAG, "sk_osd 서비스를 찾을 수 없습니다");
        }
    }

    public static OsdManager getInstance() {
        if (sInstance == null) {
            synchronized (OsdManager.class) {
                if (sInstance == null) {
                    sInstance = new OsdManager();
                }
            }
        }
        return sInstance;
    }

    // ── 콜백 ──

    private IOsdCallback getCallbackBinder() {
        if (mCallbackBinder == null) {
            mCallbackBinder = new IOsdCallback.Stub() {
                @Override
                public void onOsdShown(String id, String type) {
                    if (mOsdListener != null) mOsdListener.onShown(id, type);
                }
                @Override
                public void onOsdDismissed(String id, String type) {
                    if (mOsdListener != null) mOsdListener.onDismissed(id, type);
                }
                @Override
                public void onCountdownFinished(String id) {
                    if (mCountdownListener != null) mCountdownListener.onFinished(id);
                }
                @Override
                public void onCountdownTick(String id, int remainingSec) {
                    if (mCountdownListener != null) mCountdownListener.onTick(id, remainingSec);
                }
            };
        }
        return mCallbackBinder;
    }

    private void ensureRegistered() {
        if (!mRegistered && mService != null) {
            try {
                mService.registerCallback(getCallbackBinder());
                mRegistered = true;
            } catch (RemoteException e) {
                Log.e(TAG, "콜백 등록 실패", e);
            }
        }
    }

    // ═══════════════════════════════════════════
    //  볼륨 OSD
    // ═══════════════════════════════════════════

    /** 볼륨 OSD (프로그레스바 + 아이콘) */
    public void showVolume(int current, int max, boolean muted) {
        showVolume(current, max, muted, 2000);
    }

    public void showVolume(int current, int max, boolean muted, int durationMs) {
        try {
            mService.showVolume(current, max, muted, durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "showVolume 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  밝기 OSD
    // ═══════════════════════════════════════════

    /** 밝기 OSD */
    public void showBrightness(int current, int max) {
        showBrightness(current, max, 2000);
    }

    public void showBrightness(int current, int max, int durationMs) {
        try {
            mService.showBrightness(current, max, durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "showBrightness 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  채널 / 소스
    // ═══════════════════════════════════════════

    /** 채널 전환 OSD */
    public void showChannel(String name, String number, String programInfo) {
        try {
            mService.showChannel(name, number, programInfo, 3000);
        } catch (RemoteException e) {
            Log.e(TAG, "showChannel 실패", e);
        }
    }

    /** 소스 전환 OSD (HDMI, AV, etc.) */
    public void showSource(String sourceName, String resolution) {
        try {
            mService.showSource(sourceName, resolution, 3000);
        } catch (RemoteException e) {
            Log.e(TAG, "showSource 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  텍스트 OSD
    // ═══════════════════════════════════════════

    /** 화면 아무 위치에 텍스트 표시 */
    public void showText(String id, String text, String position) {
        showText(id, text, position, 18, 0xFFFFFFFF, 0x88000000, 3000);
    }

    public void showText(String id, String text, String position, int textSizeSp,
                          int textColor, int bgColor, int durationMs) {
        try {
            mService.showText(id, text, position, textSizeSp, textColor, bgColor, durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "showText 실패", e);
        }
    }

    /** 텍스트 숨기기 */
    public void hideText(String id) {
        try {
            mService.hideText(id);
        } catch (RemoteException e) {
            Log.e(TAG, "hideText 실패", e);
        }
    }

    /** 아이콘 + 텍스트 */
    public void showIconText(String id, String iconChar, String text, String position, int color, int durationMs) {
        try {
            mService.showIconText(id, iconChar, text, position, color, durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "showIconText 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  프로그레스바 OSD
    // ═══════════════════════════════════════════

    /** 프로그레스바 */
    public void showProgressBar(String id, String label, int percent) {
        showProgressBar(id, label, percent, BOTTOM_CENTER, 0xFF2196F3, 0);
    }

    public void showProgressBar(String id, String label, int percent,
                                 String position, int barColor, int durationMs) {
        try {
            mService.showProgressBar(id, label, percent, position, barColor, durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "showProgressBar 실패", e);
        }
    }

    public void updateProgressBar(String id, int percent, String label) {
        try {
            mService.updateProgressBar(id, percent, label);
        } catch (RemoteException e) {
            Log.e(TAG, "updateProgressBar 실패", e);
        }
    }

    public void hideProgressBar(String id) {
        try {
            mService.hideProgressBar(id);
        } catch (RemoteException e) {
            Log.e(TAG, "hideProgressBar 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  토스트 OSD
    // ═══════════════════════════════════════════

    /** 시스템 토스트 대체 (위치 지정 가능) */
    public void showToast(String text) {
        showToast(text, 2000, BOTTOM_CENTER);
    }

    public void showToast(String text, int durationMs) {
        showToast(text, durationMs, BOTTOM_CENTER);
    }

    public void showToast(String text, int durationMs, String position) {
        try {
            mService.showToast(text, durationMs, position);
        } catch (RemoteException e) {
            Log.e(TAG, "showToast 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  자막
    // ═══════════════════════════════════════════

    /** 자막 표시 */
    public void showSubtitle(String text) {
        showSubtitle(text, 24, 0xFFFFFFFF, 0xCC);
    }

    public void showSubtitle(String text, int textSizeSp, int textColor, int bgAlpha) {
        try {
            mService.showSubtitle(text, textSizeSp, textColor, bgAlpha);
        } catch (RemoteException e) {
            Log.e(TAG, "showSubtitle 실패", e);
        }
    }

    /** 자막 숨기기 */
    public void hideSubtitle() {
        try {
            mService.hideSubtitle();
        } catch (RemoteException e) {
            Log.e(TAG, "hideSubtitle 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  시스템 정보 (디버그)
    // ═══════════════════════════════════════════

    /** CPU, 메모리, FPS, 네트워크 정보 오버레이 */
    public void showSystemInfo(boolean show) {
        try {
            mService.showSystemInfo(show);
        } catch (RemoteException e) {
            Log.e(TAG, "showSystemInfo 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  워터마크
    // ═══════════════════════════════════════════

    /** 워터마크 (기밀 문서, 보안 표시 등) */
    public void showWatermark(String id, String text, int textColor, float rotateDeg) {
        try {
            mService.showWatermark(id, text, 20, textColor, 0.15f, rotateDeg);
        } catch (RemoteException e) {
            Log.e(TAG, "showWatermark 실패", e);
        }
    }

    public void showWatermark(String id, String text, int sizeSp, int color, float alpha, float rotate) {
        try {
            mService.showWatermark(id, text, sizeSp, color, alpha, rotate);
        } catch (RemoteException e) {
            Log.e(TAG, "showWatermark 실패", e);
        }
    }

    public void hideWatermark(String id) {
        try {
            mService.hideWatermark(id);
        } catch (RemoteException e) {
            Log.e(TAG, "hideWatermark 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  카운트다운
    // ═══════════════════════════════════════════

    /** 카운트다운 타이머 OSD */
    public void showCountdown(String id, int seconds, String position, CountdownListener listener) {
        ensureRegistered();
        mCountdownListener = listener;
        try {
            mService.showCountdown(id, seconds, position, 48);
        } catch (RemoteException e) {
            Log.e(TAG, "showCountdown 실패", e);
        }
    }

    public void showCountdown(String id, int seconds) {
        try {
            mService.showCountdown(id, seconds, CENTER, 48);
        } catch (RemoteException e) {
            Log.e(TAG, "showCountdown 실패", e);
        }
    }

    public void cancelCountdown(String id) {
        try {
            mService.cancelCountdown(id);
        } catch (RemoteException e) {
            Log.e(TAG, "cancelCountdown 실패", e);
        }
    }

    // ═══════════════════════════════════════════
    //  전체 클리어 / 설정
    // ═══════════════════════════════════════════

    /** 모든 OSD 제거 */
    public void clearAll() {
        try {
            mService.clearAll();
        } catch (RemoteException e) {
            Log.e(TAG, "clearAll 실패", e);
        }
    }

    /** 기본 표시 시간 설정 */
    public void setDefaultDuration(int durationMs) {
        try {
            mService.setDefaultDuration(durationMs);
        } catch (RemoteException e) {
            Log.e(TAG, "setDefaultDuration 실패", e);
        }
    }

    /** 기본 위치 설정 */
    public void setDefaultPosition(String position) {
        try {
            mService.setDefaultPosition(position);
        } catch (RemoteException e) {
            Log.e(TAG, "setDefaultPosition 실패", e);
        }
    }

    /** OSD 전체 on/off */
    public void setEnabled(boolean enabled) {
        try {
            mService.setEnabled(enabled);
        } catch (RemoteException e) {
            Log.e(TAG, "setEnabled 실패", e);
        }
    }

    /** 리스너 설정 */
    public void setOsdListener(OsdListener listener) {
        ensureRegistered();
        mOsdListener = listener;
    }

    /** 리소스 정리 */
    public void release() {
        if (mRegistered && mService != null) {
            try {
                mService.unregisterCallback(getCallbackBinder());
            } catch (RemoteException e) {
                Log.e(TAG, "unregisterCallback 실패", e);
            }
            mRegistered = false;
        }
        mOsdListener = null;
        mCountdownListener = null;
    }
}
