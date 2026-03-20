# AOSP OSD Manager

On-Screen Display 시스템 서비스. TV, 셋톱박스, 키오스크, 산업 디스플레이용.
`SKManager.getOsdManager()` 한 줄로 모든 앱 위에 OSD 표시.

## OSD 타입

| OSD | 메서드 | 용도 |
|-----|--------|------|
| **볼륨** | `showVolume(cur, max, muted)` | 볼륨 변경 표시 (아이콘+바+숫자) |
| **밝기** | `showBrightness(cur, max)` | 밝기 변경 표시 |
| **채널** | `showChannel(name, num, info)` | TV 채널 전환 |
| **소스** | `showSource(name, resolution)` | 입력 소스 전환 (HDMI, AV) |
| **텍스트** | `showText(id, text, position)` | 자유 텍스트 (9개 위치) |
| **아이콘텍스트** | `showIconText(id, icon, text, pos)` | 아이콘 + 텍스트 조합 |
| **프로그레스** | `showProgressBar(id, label, %)` | OTA, 다운로드 진행 |
| **토스트** | `showToast(text)` | 시스템 토스트 대체 |
| **자막** | `showSubtitle(text)` | 하단 자막 |
| **시스템정보** | `showSystemInfo(true)` | CPU/MEM/FPS 디버그 오버레이 |
| **워터마크** | `showWatermark(id, text, color, deg)` | 보안 워터마크 |
| **카운트다운** | `showCountdown(id, seconds)` | 카운트다운 타이머 |

## Position

```
top-left      top-center      top-right
         ┌─────────────────┐
         │                 │
center   │     center      │
         │                 │
         └─────────────────┘
bottom-left  bottom-center  bottom-right
```

## Quick Start

```java
OsdManager osd = SKManager.getOsdManager();

// 볼륨
osd.showVolume(75, 100, false);

// 소스 전환
osd.showSource("HDMI 1", "4K 60Hz HDR");

// 채널
osd.showChannel("KBS 1TV", "7", "뉴스 9");

// 자막
osd.showSubtitle("자막 텍스트");

// 시스템 정보 오버레이
osd.showSystemInfo(true);

// 텍스트
osd.showText("rec", "● REC", OsdManager.TOP_LEFT);

// 워터마크
osd.showWatermark("wm", "CONFIDENTIAL", 0x44FF0000, 45f);

// 카운트다운
osd.showCountdown("cd", 10, OsdManager.CENTER, new CountdownListener() {
    public void onTick(String id, int sec) {}
    public void onFinished(String id) { /* done */ }
});

// 프로그레스
osd.showProgressBar("ota", "펌웨어 업데이트", 0);
osd.updateProgressBar("ota", 50, "50%...");
osd.hideProgressBar("ota");

// 전체 제어
osd.clearAll();
osd.setEnabled(false);
osd.setDefaultDuration(5000);
```

## Architecture

```
App                              system_server
┌──────────────┐                ┌──────────────────────────┐
│ SKManager    │                │                          │
│ └ getOsd() ──┼──Binder──→    │  OsdManagerService       │
│   showVolume │                │    (sk_osd)              │
│   showSource │                │    WindowManager         │
│   showSubtit │                │    TYPE_SYSTEM_OVERLAY   │
└──────────────┘                │    fade in/out animation │
                                └──────────────────────────┘
```

## Files

```
framework/core/java/com/sk/osd/
├── IOsdManager.aidl      # AIDL
├── IOsdCallback.aidl     # 콜백 AIDL
└── OsdManager.java       # 클라이언트 API

services/java/com/sk/server/
└── OsdManagerService.java  # 서비스 구현

sample-app/                 # 전체 OSD 데모
sepolicy/                   # SELinux
system-integration/         # SystemServer 패치
```

## Use Cases

- **TV / 셋톱박스**: 볼륨, 채널, 소스, 자막
- **산업 디스플레이**: 상태 텍스트, 경고, 시스템 정보
- **키오스크**: 알림, 카운트다운, 프로그레스
- **보안**: 워터마크, 기밀 표시
- **개발/디버그**: 시스템 정보 오버레이
