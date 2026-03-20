// AOSP 소스트리: frameworks/base/core/java/com/sk/osd/IOsdCallback.aidl
package com.sk.osd;

/**
 * OSD 이벤트 콜백.
 */
interface IOsdCallback {
    /** OSD 표시됨 */
    void onOsdShown(String id, String type);
    /** OSD 사라짐 (타임아웃 또는 수동) */
    void onOsdDismissed(String id, String type);
    /** 카운트다운 완료 */
    void onCountdownFinished(String id);
    /** 카운트다운 틱 (매초) */
    void onCountdownTick(String id, int remainingSec);
}
