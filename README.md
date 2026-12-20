# 时钟日历 · Clock & Calendar

一个对标 Google 时钟 + Google 日历的 Android 应用，纯 Java + 原生 View 手写，无 Gradle、无 AndroidX 依赖，APK 约 130KB，适配手机与 240×320 小屏手表。

## 1.2.0 更新要点

- **待办事项**：日历页新增「待办」视图，支持快速添加、勾选完成、到期日与时间、提醒、备注、逾期标红、已完成折叠；可独立提醒并联动时钟页与当天日程卡
- **多计时器**：最多 4 个并行计时器，各自独立通知、独立加时 / 暂停 / 继续 / 停止，重启后自动恢复
- **闹钟「跳过下一次」**：长按闹钟卡片即可只跳过下一次，不影响后续重复
- **日程地点**：日程可填写地点，地点参与搜索，并在列表与提醒中显示
- **日历跳转到指定日期**：点月份标题弹出年 / 月 / 日步进选择，月历标题显示 ISO 周数
- **世界时钟**：本地时间置顶，城市按昼夜显示太阳 / 月亮图标
- **布局再优化**：时钟页 2×2 信息方块（下一个闹钟 / 今日日程 / 待办 / 本周日程）、底部导航图标加大到 20dp、页面留白与分割线统一

## 1.1.0 更新要点

- 全新的设计系统：大标题页头 + 圆形图标按钮、圆角卡片（16dp）、信息方块、分段控件、分组设置卡片
- 时钟页：表盘 / 数字两种样式可切换，农历干支与节假日条，下一个闹钟 / 今日日程两个信息方块，世界时钟卡
- 新增夜间大字时钟页（纯黑常亮，点击退出）
- 日历页：月视图 / 议程分段切换，月历左右滑动切月，按日程颜色画点，时间轴样式当天日程，未来 30 天议程
- 新增日程搜索页（标题 / 备注关键字，按时间接近度排序）
- 闹钟：铃声可选（系统默认 + 闹钟 / 来电 / 通知三类系统铃声，可试听），响铃时长（一直响 / 5 / 10 / 15 / 30 分钟），音量渐强（20 秒升到最大）
- 日程：6 种颜色、自定义提醒（−5/+5 分钟）、可指定写入某个系统日历
- 计时器：8 个预设、−1/+1/+5 分钟加减、+1 分加时、进度条；秒表：全部计次列表并标记最快 / 最慢
- 设置页改为分组卡片，新增表盘样式、夜间时钟入口、系统闹钟音量

## 功能

**时钟**
- 模拟表盘 + 数字时间 + 秒针开关，日期、农历、干支生肖、法定节假日（放假 / 调休上班）
- 世界时钟：26 个城市时区，可增删，最多 4 城常驻时钟页，本地时间置顶并按昼夜显示太阳 / 月亮
- 下一个闹钟、今日日程数量常驻显示，可点击跳转

**闹钟**
- 时/分步进设置，7 个星期可多选，支持「仅一次 / 每天 / 工作日 / 周末」快选
- 标签、铃声（系统铃声可选 + 试听）、震动、音量渐强、响铃时长、稍后提醒间隔（5/10/15/30 分钟）
- 长按卡片可「跳过下一次」或删除
- 使用 `AlarmManager.setAlarmClock`（状态栏显示闹钟图标），精确闹钟权限缺失时自动降级并在设置页提示
- 响铃全屏界面（锁屏可见、自动亮屏），显示铃音名与自动停止时间，可停止或稍后提醒；单次闹钟响过自动关闭
- 开机、改时间、应用升级后自动重建全部提醒

**日历**
- 月视图：7×6 月历，今天圈选、选中高亮、日程彩色圆点、农历与节假日小字，左右滑动切月，长按新建
- 议程视图：未来 30 天按天分组，显示有日程的天数；待办视图单独一栏
- 点月份标题可跳到指定年月日，标题显示 ISO 周数
- 日程含标题、地点、日期、时间、全天、7 档提醒 + 自定义、5 档重复（不重复/每天/每周/每月/每年）、6 种颜色、备注
- 可直接写入系统日历（`CalendarContract`，含系统 Reminder，可选具体日历），也可只在本应用内提醒，互不干扰
- 系统日程只读展示（来源系统日历，点击提示去系统日历修改）
- 日程搜索：标题 / 备注关键字过滤，按与当前时间接近度排序

**待办**
- 快速输入框回车即添加，支持勾选完成、长按删除
- 到期日与时间、提醒（不提醒 / 准时 / 10 / 30 / 60 分钟 / 1 天）、备注
- 逾期未完成标红并单独分组，已完成折叠显示最近 8 条

**计时器 / 秒表**
- 多计时器：最多 4 个并行，1/3/5/10/15/30/45/60 分钟预设 + −1/+1/+5 分调节，每个计时器可单独 +1 分、暂停 / 继续、停止，前台通知按计时器分条显示
- 秒表：开始/暂停/计次/重置，全部计次列表，自动标记最快（绿）/ 最慢（红）与总时长

**提醒链路**
- 闹钟、日程、计时器共用一个 `AlarmReceiver` 入口，`RingService` 负责响铃（循环 MediaPlayer + 震动 + WakeLock + 全屏通知，支持自定义铃声、音量渐强、超时自动停止），`RingActivity` 负责全屏响铃

**设置**
- 语言：简体中文 / 繁體中文 / English / 日本語，切换即时生效（内置查表翻译，无需重启）
- 字体大小：0.9 / 1.0 / 1.15 / 1.3 倍；字体家族：系统 / 衬线 / 等宽 / 导入 TTF-OTF（全局递归应用）
- 主题：深色 / 浅色 / 跟随系统；表盘样式；12/24 小时制；每周首日；秒针；夜间大字时钟
- 权限入口：通知、日历、精确闹钟、电池优化、系统闹钟音量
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
├── ClockPage / ClockView / NightActivity / WorldClockActivity
├── CalendarPage / MonthView / EventEditActivity / EventSearchActivity / SystemCalendar
├── Task / TaskEditActivity（待办）
├── Lunar / Holidays（1900-2100 农历 + 国务院节假日）
├── AlarmPage / AlarmEditActivity / RingtoneActivity / AlarmScheduler / EventScheduler
├── AlarmReceiver / RingService / RingActivity / BootReceiver / TimerService
├── TimerPage / Stopwatch / TimerStore / BarView
├── SettingsActivity / UpdateActivity / UpdateChecker / ExtFileProvider
└── res/（strings、styles、图标）
```

## 更新清单

`ClockCalendar-update` 仓库的 `update.json`：

```json
{
  "versionCode": 3,
  "versionName": "1.2.0",
  "apkUrl": "https://aka.doubaocdn.com/s/xxxx",
  "apkUrlGithub": "https://github.com/honkainexusanima/ClockCalendar/releases/download/v1.2.0/ClockCalendar-1.2.0.apk",
  "apkUrlDoubao": "https://aka.doubaocdn.com/s/xxxx",
  "size": 0,
  "sha256": "…",
  "notes": "待办、多计时器、闹钟跳过、日程地点、跳转日期、世界时钟昼夜",
  "updated": "2026-12-20"
}
```
