// AOSP 소스트리: frameworks/base/core/java/com/sk/SKManager.java
package com.sk;

import com.sk.osd.OsdManager;

/**
 * SK 플랫폼 매니저 팩토리 — OSD Manager.
 *
 * <pre>
 *   OsdManager osd = SKManager.getOsdManager();
 *   osd.showVolume(75, 100, false);
 *   osd.showSource("HDMI 1", "4K 60Hz");
 *   osd.showSubtitle("자막 텍스트");
 *   osd.showSystemInfo(true);
 * </pre>
 */
public final class SKManager {
    public static final String OSD_SERVICE = "sk_osd";
    private SKManager() {}
    public static OsdManager getOsdManager() { return OsdManager.getInstance(); }
}
