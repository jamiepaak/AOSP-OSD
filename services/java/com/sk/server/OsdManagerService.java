// AOSP 소스트리: frameworks/base/services/core/java/com/sk/server/OsdManagerService.java
package com.sk.server;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.util.Slog;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.sk.osd.IOsdCallback;
import com.sk.osd.IOsdManager;

import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OSD Manager 시스템 서비스.
 * WindowManager TYPE_SYSTEM_OVERLAY로 모든 앱 위에 OSD 표시.
 */
public class OsdManagerService extends IOsdManager.Stub {

    private static final String TAG = "OsdManagerService";

    private final Context mContext;
    private final WindowManager mWindowManager;
    private final Handler mHandler;
    private final RemoteCallbackList<IOsdCallback> mCallbacks = new RemoteCallbackList<>();

    private final Map<String, View> mViews = new ConcurrentHashMap<>();
    private final Map<String, Timer> mTimers = new ConcurrentHashMap<>();

    private float mDensity;
    private int mDefaultDuration = 3000;
    private String mDefaultPosition = "top-right";
    private boolean mEnabled = true;

    public OsdManagerService(Context context) {
        mContext = context;
        mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        mHandler = new Handler(Looper.getMainLooper());
        mDensity = context.getResources().getDisplayMetrics().density;
        Slog.i(TAG, "OsdManagerService 초기화");
    }

    private int dp(int v) { return (int) (v * mDensity + 0.5f); }

    // ═══════════════════════════════════════════
    //  볼륨
    // ═══════════════════════════════════════════

    @Override
    public void showVolume(int current, int max, boolean muted, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd("volume");

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.HORIZONTAL);
            layout.setGravity(Gravity.CENTER_VERTICAL);
            applyCardStyle(layout, 0xDD222222);
            layout.setPadding(dp(16), dp(12), dp(16), dp(12));

            // 아이콘
            TextView icon = new TextView(mContext);
            icon.setText(muted ? "🔇" : current == 0 ? "🔈" : current < max / 2 ? "🔉" : "🔊");
            icon.setTextSize(22);
            layout.addView(icon);

            // 프로그레스
            ProgressBar pb = new ProgressBar(mContext, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(max);
            pb.setProgress(muted ? 0 : current);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), dp(8));
            lp.setMarginStart(dp(12));
            layout.addView(pb, lp);

            // 숫자
            TextView num = new TextView(mContext);
            num.setText(muted ? "Mute" : String.valueOf(current));
            num.setTextColor(Color.WHITE);
            num.setTextSize(16);
            num.setTypeface(Typeface.DEFAULT_BOLD);
            num.setPadding(dp(12), 0, 0, 0);
            layout.addView(num);

            addOsd("volume", layout, "top-center", durationMs);
        });
    }

    // ═══════════════════════════════════════════
    //  밝기
    // ═══════════════════════════════════════════

    @Override
    public void showBrightness(int current, int max, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd("brightness");

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.HORIZONTAL);
            layout.setGravity(Gravity.CENTER_VERTICAL);
            applyCardStyle(layout, 0xDD222222);
            layout.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView icon = new TextView(mContext);
            icon.setText(current < max / 3 ? "🌙" : current < max * 2 / 3 ? "☀" : "☀️");
            icon.setTextSize(22);
            layout.addView(icon);

            ProgressBar pb = new ProgressBar(mContext, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(max);
            pb.setProgress(current);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), dp(8));
            lp.setMarginStart(dp(12));
            layout.addView(pb, lp);

            TextView num = new TextView(mContext);
            num.setText(String.valueOf((int) ((float) current / max * 100)) + "%");
            num.setTextColor(Color.WHITE);
            num.setTextSize(16);
            num.setPadding(dp(12), 0, 0, 0);
            layout.addView(num);

            addOsd("brightness", layout, "top-center", durationMs);
        });
    }

    // ═══════════════════════════════════════════
    //  채널 / 소스
    // ═══════════════════════════════════════════

    @Override
    public void showChannel(String name, String number, String programInfo, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd("channel");

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.VERTICAL);
            applyCardStyle(layout, 0xEE1A1A2E);
            layout.setPadding(dp(20), dp(16), dp(20), dp(16));

            // 채널 번호 + 이름
            LinearLayout row = new LinearLayout(mContext);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvNum = new TextView(mContext);
            tvNum.setText(number);
            tvNum.setTextColor(0xFF00BCD4);
            tvNum.setTextSize(28);
            tvNum.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(tvNum);

            TextView tvName = new TextView(mContext);
            tvName.setText("  " + name);
            tvName.setTextColor(Color.WHITE);
            tvName.setTextSize(20);
            row.addView(tvName);

            layout.addView(row);

            if (programInfo != null && !programInfo.isEmpty()) {
                TextView tvProg = new TextView(mContext);
                tvProg.setText(programInfo);
                tvProg.setTextColor(0xFFAAAAAA);
                tvProg.setTextSize(14);
                tvProg.setPadding(0, dp(4), 0, 0);
                layout.addView(tvProg);
            }

            addOsd("channel", layout, "top-left", durationMs);
        });
    }

    @Override
    public void showSource(String sourceName, String resolution, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd("source");

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.VERTICAL);
            applyCardStyle(layout, 0xEE1A1A2E);
            layout.setPadding(dp(20), dp(14), dp(20), dp(14));

            TextView tvSrc = new TextView(mContext);
            tvSrc.setText(sourceName);
            tvSrc.setTextColor(Color.WHITE);
            tvSrc.setTextSize(22);
            tvSrc.setTypeface(Typeface.DEFAULT_BOLD);
            layout.addView(tvSrc);

            if (resolution != null) {
                TextView tvRes = new TextView(mContext);
                tvRes.setText(resolution);
                tvRes.setTextColor(0xFF00BCD4);
                tvRes.setTextSize(14);
                layout.addView(tvRes);
            }

            addOsd("source", layout, "top-center", durationMs);
        });
    }

    // ═══════════════════════════════════════════
    //  텍스트 / 아이콘텍스트
    // ═══════════════════════════════════════════

    @Override
    public void showText(String id, String text, String position, int textSizeSp,
                          int textColor, int bgColor, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd(id);

            TextView tv = new TextView(mContext);
            tv.setText(text);
            tv.setTextColor(textColor);
            tv.setTextSize(textSizeSp);
            tv.setPadding(dp(12), dp(6), dp(12), dp(6));
            if (bgColor != 0) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(bgColor);
                bg.setCornerRadius(dp(8));
                tv.setBackground(bg);
            }

            addOsd(id, tv, position, durationMs);
        });
    }

    @Override
    public void hideText(String id) {
        mHandler.post(() -> removeOsd(id));
    }

    @Override
    public void showIconText(String id, String iconChar, String text, String position, int color, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd(id);

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.HORIZONTAL);
            layout.setGravity(Gravity.CENTER_VERTICAL);
            applyCardStyle(layout, 0xDD222222);
            layout.setPadding(dp(14), dp(10), dp(14), dp(10));

            TextView icon = new TextView(mContext);
            icon.setText(iconChar);
            icon.setTextSize(20);
            layout.addView(icon);

            TextView tv = new TextView(mContext);
            tv.setText("  " + text);
            tv.setTextColor(color != 0 ? color : Color.WHITE);
            tv.setTextSize(15);
            layout.addView(tv);

            addOsd(id, layout, position, durationMs);
        });
    }

    // ═══════════════════════════════════════════
    //  프로그레스바
    // ═══════════════════════════════════════════

    @Override
    public void showProgressBar(String id, String label, int percent, String position, int barColor, int durationMs) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd(id);

            LinearLayout layout = new LinearLayout(mContext);
            layout.setOrientation(LinearLayout.VERTICAL);
            applyCardStyle(layout, 0xDD222222);
            layout.setPadding(dp(16), dp(10), dp(16), dp(10));

            if (label != null) {
                TextView tv = new TextView(mContext);
                tv.setText(label);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(14);
                tv.setTag("label");
                layout.addView(tv);
            }

            ProgressBar pb = new ProgressBar(mContext, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100);
            pb.setProgress(percent);
            pb.setTag("bar");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(250), dp(6));
            lp.topMargin = dp(6);
            layout.addView(pb, lp);

            addOsd(id, layout, position, durationMs);
        });
    }

    @Override
    public void updateProgressBar(String id, int percent, String label) {
        mHandler.post(() -> {
            View v = mViews.get(id);
            if (v != null) {
                ProgressBar pb = v.findViewWithTag("bar");
                if (pb != null) pb.setProgress(percent);
                TextView tv = v.findViewWithTag("label");
                if (tv != null && label != null) tv.setText(label);
            }
        });
    }

    @Override
    public void hideProgressBar(String id) {
        mHandler.post(() -> removeOsd(id));
    }

    // ═══════════════════════════════════════════
    //  토스트
    // ═══════════════════════════════════════════

    @Override
    public void showToast(String text, int durationMs, String position) {
        String id = "toast_" + System.currentTimeMillis();
        showText(id, text, position, 15, Color.WHITE, 0xCC333333, durationMs);
    }

    // ═══════════════════════════════════════════
    //  자막
    // ═══════════════════════════════════════════

    @Override
    public void showSubtitle(String text, int textSizeSp, int textColor, int bgAlpha) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd("subtitle");

            TextView tv = new TextView(mContext);
            tv.setText(text);
            tv.setTextColor(textColor);
            tv.setTextSize(textSizeSp);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(3);
            tv.setPadding(dp(24), dp(8), dp(24), dp(8));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(bgAlpha, 0, 0, 0));
            bg.setCornerRadius(dp(4));
            tv.setBackground(bg);

            addOsd("subtitle", tv, "bottom-center", 0); // 수동 닫기
        });
    }

    @Override
    public void hideSubtitle() {
        mHandler.post(() -> removeOsd("subtitle"));
    }

    // ═══════════════════════════════════════════
    //  시스템 정보
    // ═══════════════════════════════════════════

    @Override
    public void showSystemInfo(boolean show) {
        mHandler.post(() -> {
            if (!show) {
                removeOsd("sysinfo");
                Timer t = mTimers.remove("sysinfo");
                if (t != null) t.cancel();
                return;
            }

            removeOsd("sysinfo");

            TextView tv = new TextView(mContext);
            tv.setTextColor(0xFF00FF00);
            tv.setTextSize(11);
            tv.setTypeface(Typeface.MONOSPACE);
            tv.setPadding(dp(8), dp(4), dp(8), dp(4));
            tv.setBackgroundColor(0x88000000);
            tv.setTag("sysinfo_text");

            addOsd("sysinfo", tv, "top-left", 0);

            // 1초마다 업데이트
            Timer timer = new Timer();
            timer.scheduleAtFixedRate(new TimerTask() {
                @Override
                public void run() {
                    Runtime rt = Runtime.getRuntime();
                    long usedMem = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
                    long totalMem = rt.totalMemory() / 1024 / 1024;
                    int cpus = rt.availableProcessors();
                    String info = String.format(
                            "CPU: %d cores\nMEM: %dMB / %dMB\nThreads: %d",
                            cpus, usedMem, totalMem,
                            Thread.activeCount()
                    );
                    mHandler.post(() -> {
                        View v = mViews.get("sysinfo");
                        if (v != null) {
                            TextView t = v.findViewWithTag("sysinfo_text");
                            if (t != null) t.setText(info);
                        }
                    });
                }
            }, 0, 1000);
            mTimers.put("sysinfo", timer);
        });
    }

    // ═══════════════════════════════════════════
    //  워터마크
    // ═══════════════════════════════════════════

    @Override
    public void showWatermark(String id, String text, int textSizeSp, int textColor, float alpha, float rotateDeg) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd(id);

            TextView tv = new TextView(mContext);
            tv.setText(text);
            tv.setTextColor(textColor);
            tv.setTextSize(textSizeSp);
            tv.setAlpha(alpha);
            tv.setRotation(rotateDeg);
            tv.setGravity(Gravity.CENTER);
            tv.setTypeface(Typeface.DEFAULT_BOLD);

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
            );

            mWindowManager.addView(tv, params);
            mViews.put(id, tv);
            broadcastShown(id, "watermark");
        });
    }

    @Override
    public void hideWatermark(String id) {
        mHandler.post(() -> removeOsd(id));
    }

    // ═══════════════════════════════════════════
    //  카운트다운
    // ═══════════════════════════════════════════

    @Override
    public void showCountdown(String id, int seconds, String position, int textSizeSp) {
        if (!mEnabled) return;
        mHandler.post(() -> {
            removeOsd(id);
            cancelTimer(id);

            TextView tv = new TextView(mContext);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(textSizeSp);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(20), dp(12), dp(20), dp(12));
            tv.setBackgroundColor(0x88000000);
            tv.setText(String.valueOf(seconds));
            tv.setTag("countdown");

            addOsd(id, tv, position, 0);

            Timer timer = new Timer();
            final int[] remaining = {seconds};
            timer.scheduleAtFixedRate(new TimerTask() {
                @Override
                public void run() {
                    remaining[0]--;
                    broadcastCountdownTick(id, remaining[0]);

                    mHandler.post(() -> {
                        View v = mViews.get(id);
                        if (v != null) {
                            TextView t = v.findViewWithTag("countdown");
                            if (t != null) t.setText(String.valueOf(remaining[0]));
                        }
                    });

                    if (remaining[0] <= 0) {
                        timer.cancel();
                        mTimers.remove(id);
                        broadcastCountdownFinished(id);
                        mHandler.post(() -> removeOsd(id));
                    }
                }
            }, 1000, 1000);
            mTimers.put(id, timer);
        });
    }

    @Override
    public void cancelCountdown(String id) {
        mHandler.post(() -> {
            cancelTimer(id);
            removeOsd(id);
        });
    }

    // ═══════════════════════════════════════════
    //  글로벌 설정
    // ═══════════════════════════════════════════

    @Override
    public void clearAll() {
        mHandler.post(() -> {
            for (String id : mViews.keySet()) removeOsd(id);
            for (String id : mTimers.keySet()) cancelTimer(id);
        });
    }

    @Override
    public void setDefaultDuration(int durationMs) { mDefaultDuration = durationMs; }

    @Override
    public void setDefaultPosition(String position) { mDefaultPosition = position; }

    @Override
    public void setEnabled(boolean enabled) {
        mEnabled = enabled;
        if (!enabled) clearAll();
    }

    // ── 콜백 ──

    @Override
    public void registerCallback(IOsdCallback callback) { mCallbacks.register(callback); }

    @Override
    public void unregisterCallback(IOsdCallback callback) { mCallbacks.unregister(callback); }

    // ═══════════════════════════════════════════
    //  내부 유틸
    // ═══════════════════════════════════════════

    private void addOsd(String id, View view, String position, int durationMs) {
        int gravity = positionToGravity(position);
        int margin = dp(24);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = gravity;
        if (position.contains("top")) params.y = margin;
        if (position.contains("bottom")) params.y = margin;
        if (position.contains("left")) params.x = margin;
        if (position.contains("right")) params.x = margin;

        // 페이드인 애니메이션
        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(200);
        view.startAnimation(fadeIn);

        mWindowManager.addView(view, params);
        mViews.put(id, view);
        broadcastShown(id, "osd");

        // 자동 닫기
        if (durationMs > 0) {
            mHandler.postDelayed(() -> {
                View v = mViews.get(id);
                if (v != null) {
                    AlphaAnimation fadeOut = new AlphaAnimation(1f, 0f);
                    fadeOut.setDuration(300);
                    fadeOut.setAnimationListener(new Animation.AnimationListener() {
                        public void onAnimationStart(Animation a) {}
                        public void onAnimationRepeat(Animation a) {}
                        public void onAnimationEnd(Animation a) {
                            mHandler.post(() -> removeOsd(id));
                        }
                    });
                    v.startAnimation(fadeOut);
                }
            }, durationMs);
        }
    }

    private void removeOsd(String id) {
        View v = mViews.remove(id);
        if (v != null) {
            try { mWindowManager.removeView(v); } catch (Exception e) { /* ok */ }
            broadcastDismissed(id, "osd");
        }
    }

    private void cancelTimer(String id) {
        Timer t = mTimers.remove(id);
        if (t != null) t.cancel();
    }

    private void applyCardStyle(View view, int bgColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(12));
        view.setBackground(bg);
        view.setElevation(dp(4));
    }

    private int positionToGravity(String pos) {
        if (pos == null) pos = mDefaultPosition;
        switch (pos) {
            case "top-left": return Gravity.TOP | Gravity.START;
            case "top-center": return Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            case "top-right": return Gravity.TOP | Gravity.END;
            case "center": return Gravity.CENTER;
            case "bottom-left": return Gravity.BOTTOM | Gravity.START;
            case "bottom-center": return Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            case "bottom-right": return Gravity.BOTTOM | Gravity.END;
            default: return Gravity.TOP | Gravity.END;
        }
    }

    // ── 브로드캐스트 헬퍼 ──

    private void broadcastShown(String id, String type) {
        int n = mCallbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try { mCallbacks.getBroadcastItem(i).onOsdShown(id, type); }
            catch (RemoteException e) {}
        }
        mCallbacks.finishBroadcast();
    }

    private void broadcastDismissed(String id, String type) {
        int n = mCallbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try { mCallbacks.getBroadcastItem(i).onOsdDismissed(id, type); }
            catch (RemoteException e) {}
        }
        mCallbacks.finishBroadcast();
    }

    private void broadcastCountdownTick(String id, int remaining) {
        int n = mCallbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try { mCallbacks.getBroadcastItem(i).onCountdownTick(id, remaining); }
            catch (RemoteException e) {}
        }
        mCallbacks.finishBroadcast();
    }

    private void broadcastCountdownFinished(String id) {
        int n = mCallbacks.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try { mCallbacks.getBroadcastItem(i).onCountdownFinished(id); }
            catch (RemoteException e) {}
        }
        mCallbacks.finishBroadcast();
    }

    @Override
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("=== OsdManagerService dump ===");
        pw.println("Enabled: " + mEnabled);
        pw.println("Default duration: " + mDefaultDuration + "ms");
        pw.println("Default position: " + mDefaultPosition);
        pw.println("Active views: " + mViews.size() + " " + mViews.keySet());
        pw.println("Active timers: " + mTimers.size() + " " + mTimers.keySet());
        pw.println("Callbacks: " + mCallbacks.getRegisteredCallbackCount());
    }
}
