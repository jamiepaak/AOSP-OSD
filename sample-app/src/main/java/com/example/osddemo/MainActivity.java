package com.example.osddemo;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.sk.SKManager;
import com.sk.osd.OsdManager;

public class MainActivity extends Activity {
    private OsdManager osd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        osd = SKManager.getOsdManager();

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        // ── 볼륨/밝기 ──
        addHeader(root, "볼륨 / 밝기");
        addButton(root, "볼륨 50%", v -> osd.showVolume(50, 100, false));
        addButton(root, "볼륨 Mute", v -> osd.showVolume(0, 100, true));
        addButton(root, "밝기 70%", v -> osd.showBrightness(70, 100));

        // ── 채널/소스 ──
        addHeader(root, "채널 / 소스");
        addButton(root, "채널 전환", v -> osd.showChannel("KBS 1TV", "7", "뉴스 9 (21:00~22:00)"));
        addButton(root, "소스 전환", v -> osd.showSource("HDMI 1", "4K 60Hz HDR"));

        // ── 텍스트 ──
        addHeader(root, "텍스트 OSD");
        addButton(root, "좌상단", v -> osd.showText("t1", "REC ●", OsdManager.TOP_LEFT));
        addButton(root, "중앙", v -> osd.showText("t2", "입력 신호 없음", OsdManager.CENTER));
        addButton(root, "우하단", v -> osd.showText("t3", "LIVE", OsdManager.BOTTOM_RIGHT));
        addButton(root, "아이콘+텍스트", v -> osd.showIconText("it1", "📶", "Wi-Fi 연결됨", OsdManager.TOP_RIGHT, 0xFF4CAF50, 3000));

        // ── 프로그레스 ──
        addHeader(root, "프로그레스바");
        addButton(root, "OTA 업데이트", v -> {
            osd.showProgressBar("ota", "펌웨어 업데이트...", 0);
            new Thread(() -> {
                for (int i = 0; i <= 100; i += 5) {
                    try { Thread.sleep(200); } catch (Exception e) {}
                    int p = i;
                    runOnUiThread(() -> osd.updateProgressBar("ota", p, "다운로드 " + p + "%"));
                }
                runOnUiThread(() -> {
                    osd.hideProgressBar("ota");
                    osd.showToast("업데이트 완료!", 2000);
                });
            }).start();
        });

        // ── 토스트 ──
        addHeader(root, "토스트");
        addButton(root, "기본 토스트", v -> osd.showToast("설정이 저장되었습니다"));
        addButton(root, "상단 토스트", v -> osd.showToast("새 메시지", 3000, OsdManager.TOP_CENTER));

        // ── 자막 ──
        addHeader(root, "자막");
        addButton(root, "자막 표시", v -> osd.showSubtitle("안녕하세요, OSD 자막 테스트입니다."));
        addButton(root, "자막 숨기기", v -> osd.hideSubtitle());

        // ── 시스템 정보 ──
        addHeader(root, "시스템 정보 (디버그)");
        addButton(root, "시스템 정보 ON", v -> osd.showSystemInfo(true));
        addButton(root, "시스템 정보 OFF", v -> osd.showSystemInfo(false));

        // ── 워터마크 ──
        addHeader(root, "워터마크");
        addButton(root, "CONFIDENTIAL", v -> osd.showWatermark("wm", "CONFIDENTIAL", 0x44FF0000, 45f));
        addButton(root, "SAMPLE", v -> osd.showWatermark("wm", "SAMPLE", 30, 0x44000000, 0.2f, -30f));
        addButton(root, "워터마크 제거", v -> osd.hideWatermark("wm"));

        // ── 카운트다운 ──
        addHeader(root, "카운트다운");
        addButton(root, "10초 카운트다운", v -> osd.showCountdown("cd", 10, OsdManager.CENTER,
                new OsdManager.CountdownListener() {
                    @Override public void onTick(String id, int sec) {}
                    @Override public void onFinished(String id) {
                        runOnUiThread(() -> osd.showToast("카운트다운 종료!"));
                    }
                }));
        addButton(root, "카운트다운 취소", v -> osd.cancelCountdown("cd"));

        // ── 전체 클리어 ──
        addHeader(root, "제어");
        addButton(root, "전체 클리어", v -> osd.clearAll());
        addButton(root, "OSD 비활성화", v -> osd.setEnabled(false));
        addButton(root, "OSD 활성화", v -> osd.setEnabled(true));

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addHeader(LinearLayout p, String t) {
        TextView tv = new TextView(this);
        tv.setText(t); tv.setTextSize(18); tv.setTextColor(0xFF1565C0);
        tv.setPadding(0, 40, 0, 12); p.addView(tv);
    }

    private void addButton(LinearLayout p, String t, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t); b.setAllCaps(false); b.setTextSize(14);
        b.setOnClickListener(l); p.addView(b);
    }

    @Override
    protected void onDestroy() { osd.release(); super.onDestroy(); }
}
