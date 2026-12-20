# 时钟日历 · Clock & Calendar

一个对标 Google 时钟 + Google 日历的 Android 应用，纯 Java + 原生 View 手写，无 Gradle、无 AndroidX 依赖，APK 不到 100KB，适配手机与 240×320 小屏手表。

## 功能

**时钟**
- 模拟表盘 + 数字时间 + 秒针开关，日期、农历、干支生肖、法定节假日
- 世界时钟：26 个城市时区，可增删
- 下一个闹钟常驻显示

**闹钟**
- 时/分步进设置，7 个星期可多选，支持「仅一次 / 每天 / 工作日」快选
- 标签、铃声开关、震动开关、稍后提醒间隔（5/10/15 分钟）
- 使用 `AlarmManager.setAlarmClock`（状态栏显示闹钟图标），精确闹钟权限缺失时自动降级并在设置页提示
- 响铃全屏界面（锁屏可见、自动亮屏），可停止或稍后提醒；单次闹钟响过自动关闭
- 开机、改时间、应用升级后自动重建全部提醒

**日历**
- 7×6 月历，今天圈选、选中高亮、日程圆点、农历与节假日小字
- 长按日期新建日程；日程含标题、日期、时间、全天、7 档提醒（准时/5/10/15/30 分钟/1 小时/1 天）、5 档重复（不重复/每天/每周/每月/每年）、备注
- 可直接写入系统日历（`CalendarContract`，含系统 Reminder），也可只在本应用内提醒，互不干扰
- 列表视图按天汇总日程与节假日

**计时器 / 秒表**
- 计时器：1/3/5/10/15/30/60 分钟预设 + 自定义，开始/暂停/继续/重置，进度条，前台服务倒计时通知
- 秒表：开始/暂停/计次/重置，保留最近 6 次计次

**提醒链路**
- 闹钟、日程、计时器共用一个 `AlarmReceiver` 入口，`RingService` 负责响铃（循环 MediaPlayer + 震动 + WakeLock + 全屏通知），`RingActivity` 负责全屏响铃

**设置**
- 语言：简体中文 / 繁體中文 / English / 日本語，切换即时生效（内置查表翻译，无需重启）
- 字体大小：0.9 / 1.0 / 1.15 / 1.3 倍
- 字体家族：系统 / 衬线 / 等宽 / 导入 TTF-OTF（全局递归应用）
- 主题：深色 / 浅色 / 跟随系统；12/24 小时制；每周首日；表盘秒针
- 权限入口：通知、日历、精确闹钟、电池优化
- 检查更新（读取 `ClockCalendar-update` 仓库的 update.json，支持应用内下载安装）

## 兼容性

- minSdk 19（Android 4.4），targetSdk 33
- 自适应手机与 240×320 手表屏（自动缩放布局）
- 精确闹钟：Android 12/12L 需手动授予「闹钟和提醒」，Android 13+ 由 `USE_EXACT_ALARM` 安装即得

## 构建

无需 Gradle，脚本走 aapt2 → javac → d8 → zipalign → apksigner：

```bash
# 需要 Android SDK build-tools 33.0.2 与 platforms/android-33
SDK=/path/to/android-sdk JDK=/path/to/jdk17 ./build.sh
# 产物：build/ClockCalendar.apk
```

签名密钥 `keystore.jks`（storepass/keypass 均为 `clockcalendar`，alias `clockcal`），升级安装需沿用同一密钥。

## 目录

```
app/src/main/java/com/clockcalendar/watch/
├── App / Prefs / Ui / Lang / LangPacks / FontManager / BaseActivity / Ic / SwitchView / Notify / TimeU
├── MainActivity（时钟/日历/闹钟/计时四个页面 + 底部导航 + 左右滑动切换）
├── ClockPage / ClockView / WorldClockActivity
├── CalendarPage / MonthView / EventEditActivity / SystemCalendar
├── Lunar / Holidays（1900-2100 农历 + 国务院节假日）
├── AlarmPage / AlarmEditActivity / AlarmScheduler / EventScheduler
├── AlarmReceiver / RingService / RingActivity / BootReceiver / TimerService
├── TimerPage / Stopwatch / TimerStore / BarView
├── SettingsActivity / UpdateActivity / UpdateChecker / ExtFileProvider
└── res/（strings、styles、图标）
```

## 更新清单

`ClockCalendar-update` 仓库的 `update.json`：

```json
{
  "versionCode": 1,
  "versionName": "1.0.0",
  "apkUrl": "https://aka.doubaocdn.com/s/swsJRBle1M",
  "apkUrlGithub": "https://github.com/honkainexusanima/ClockCalendar/releases/download/v1.0.0/ClockCalendar-1.0.0.apk",
  "apkUrlDoubao": "https://aka.doubaocdn.com/s/swsJRBle1M",
  "size": 99328,
  "sha256": "4f2d2672e71af14f5d242cb8f209650d6d16949d37c32f570d34b5b63c05cafa",
  "notes": "首个版本",
  "updated": "2026-12-20"
}
```
