// AOSP 소스트리: frameworks/base/core/java/com/sk/osd/IOsdManager.aidl
package com.sk.osd;

import com.sk.osd.IOsdCallback;

/**
 * OSD (On-Screen Display) Manager AIDL.
 * 하드웨어 이벤트/시스템 상태를 화면에 오버레이 표시.
 *
 * TV, 셋톱박스, 키오스크, 산업용 디스플레이 등에서 사용.
 */
interface IOsdManager {

    // ── 볼륨 OSD ──
    void showVolume(int current, int max, boolean muted, int durationMs);

    // ── 밝기 OSD ──
    void showBrightness(int current, int max, int durationMs);

    // ── 채널/소스 OSD ──
    void showChannel(String channelName, String channelNumber, String programInfo, int durationMs);
    void showSource(String sourceName, String resolution, int durationMs);

    // ── 텍스트 OSD ──
    /** 단순 텍스트 (위치: top-left, top-center, top-right, center, bottom-left, bottom-center, bottom-right) */
    void showText(String id, String text, String position, int textSizeSp, int textColor, int bgColor, int durationMs);
    void hideText(String id);

    // ── 아이콘 + 텍스트 OSD ──
    void showIconText(String id, String iconChar, String text, String position, int color, int durationMs);

    // ── 프로그레스바 OSD ──
    void showProgressBar(String id, String label, int percent, String position, int barColor, int durationMs);
    void updateProgressBar(String id, int percent, String label);
    void hideProgressBar(String id);

    // ── 토스트 OSD (시스템 토스트 대체) ──
    void showToast(String text, int durationMs, String position);

    // ── 자막 OSD ──
    void showSubtitle(String text, int textSizeSp, int textColor, int bgAlpha);
    void hideSubtitle();

    // ── 시스템 정보 OSD (디버그/개발용) ──
    void showSystemInfo(boolean show);  // CPU, 메모리, FPS, 네트워크

    // ── 워터마크 ──
    void showWatermark(String id, String text, int textSizeSp, int textColor, float alpha, float rotateDeg);
    void hideWatermark(String id);

    // ── 타이머/카운트다운 ──
    void showCountdown(String id, int seconds, String position, int textSizeSp);
    void cancelCountdown(String id);

    // ── 전체 클리어 ──
    void clearAll();

    // ── 글로벌 설정 ──
    void setDefaultDuration(int durationMs);
    void setDefaultPosition(String position);
    void setEnabled(boolean enabled);

    // ── 콜백 ──
    void registerCallback(IOsdCallback callback);
    void unregisterCallback(IOsdCallback callback);
}
