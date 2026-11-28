# 习惯打卡日历应用（HabitCalendar）

纯本地的习惯打卡日历 Android 应用。Kotlin + Jetpack Compose + Material 3，无网络权限、无账号体系，所有数据仅存于本机。

当前版本：0.1.3（versionCode 3）· minSdk 26 · targetSdk 36

> 项目处于快速迭代期，接口与参数可能变动，改动后记得同步本文件。

## 功能速查

- **打卡**：三种目标类型（单次 0/1、多次计次、时长累计分钟）；主界面快捷打卡；打卡后触发水滴溅射 + 平滑进度动画
- **追踪打卡目标**：在 设置-打卡管理 中从现有打卡项目勾选；主界面「今日追踪」卡片展示总进度圆环（m/n 项）+ 各目标进度条；未勾选时整卡不展示
- **今日时间环**：可选（设置-个性化）在「今日追踪」卡片边缘叠加一圈今日剩余时间进度，起点固定在卡片上边缘中点（12 点位置），随时间推移前沿顺时针推进、进度由 1 变 0，尾部带流动光点；跨天时卡片伴随收缩回弹动画进入新的一天
- **打卡记录日历**：圆点 / 扇形两种样式，月视图可展开收起、月份切换、跳回今天；同一打卡项目一天内多次打卡只占一个视觉事件（一个圆点 / 一块扇区），重复打卡仍有动画反馈但不新增图形；打卡时日历有专属动画（圆点覆盖收缩 / 扇形扫圆）
- **个性化**：五套自研主题（Soft Focus、日落、薄荷、深海、玫瑰），深浅色模式；`dynamicColor = false`，不跟随系统壁纸取色
- **统计**：顶栏「概览 / 习惯」双视图。概览页包含今日完成度总览（较昨日变化、近 7 天打卡、今日时长）、趋势卡（柱/线切换，日/周/月 × 次数/时长/完成率，点击查看当段明细）与习惯完成度排行；习惯页展示每个习惯的当前/最长连续、本月与累计次数、距离上次打卡及近 6 个月热力图

## 应用界面部分截图
- 主界面  
  ![主界面图片](./pictures/home.png)
- 两种日历样式（默认折叠，可展开）  
  ![日历样式图片](./pictures/home2.png)
- 统计页  
  ![统计页图片](./pictures/stats.png)
- 设置页  
  ![设置页图片](./pictures/settings.png)
## 构建与运行

```powershell
# Debug 构建
.\gradlew.bat :app:assembleDebug

# Release 构建（已临时挂 debug 签名，可直接安装测试）
.\gradlew.bat :app:assembleRelease
adb install -r "app\build\outputs\apk\release\app-release.apk"
```

备忘：

- `settings.gradle.kts` 的 **dependencyResolutionManagement 已前置阿里云镜像**（google/central），国内网络可正常拉依赖；**pluginManagement 未加镜像**——改动插件仓库配置会强制 Gradle 重新联网解析，丢掉本地缓存后反而构建失败（KSP 插件踩过的坑），保持原样即可
- [app/build.gradle.kts](app/build.gradle.kts) 中 release 挂了 `signingConfig = debug`（仅本地测试用），**正式发布前必须移除**并改用正式签名
- Debug 构建启动慢（模拟器 ~1.7s）是 Compose debug 开销，release 约 750ms，属正常水平

## 项目结构

```
app/src/main/java/kai/dreamct/habitcalendar/
├── MainActivity.kt          # 入口、NavHost 导航、FloatingNavBar 底部导航
├── Config.kt                # 全局状态与偏好设置（主题、追踪目标等，SharedPreferences）
├── data/                    # Room 数据库（entity/dao/database）
├── models/                  # HabitType 等业务模型
└── ui/
    ├── animation/           # 动画系统（见下节）
    ├── components/          # CalendarView 等通用组件
    ├── screens/home/        # 主界面（每日一言、追踪目标卡、今日习惯、日历卡）
    ├── screens/settings/    # 设置页（打卡管理、追踪目标、主题）
    ├── screens/stats/       # 统计页
    └── theme/               # 调色板、主题、层次感设计系统
```

## 设计系统备忘（层次感相关参数都在这）

调试视觉效果时优先改这几个地方：

| 参数 | 位置 | 作用 |
|---|---|---|
| `LIGHT_BG_DARKEN` / `DARK_BG_DARKEN` | [Theme.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/theme/Theme.kt) | 页面背景向黑色压暗的比例（浅 1% / 深 12%），让卡片浮出页面 |
| `layeredBorder(lightAlpha, darkAlpha)` | [ModifierExtensions.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/theme/ModifierExtensions.kt) | 卡片/浮层统一描边；深色模式靠描边而非阴影区分轮廓 |
| `naturalShadow(elevation, shape, alpha)` | 同上 | 自定义阴影；层级约定：内容大卡 4dp、快捷小卡 2dp、dock 14dp |
| 底部渐隐遮罩 | MainActivity.kt | 150dp 高的背景色渐变，内容滚近 dock 前先淡出，避免白对白 |
| dock 选中抬升 | MainActivity.kt | `pillElevation`（当前 3dp），`animateDpAsState` 平滑过渡 |

整体层级：**页面背景 < 内容卡片 < 悬浮 dock < 选中项**。

## 动画系统

- [CheckInAnimations.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/animation/CheckInAnimations.kt)：打卡进度弹簧动画 + 水滴溅射粒子（`DropletSplashEffect`）；`ProgressAnimationStyle` 枚举为设置项预留（接入方式见文件内 TODO 注释）
- [CalendarAnimations.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/animation/CalendarAnimations.kt)：日历独立动画——圆点样式（色块覆盖后收缩成圆点）、扇形样式（扫出整圆/圆弧）；`CalendarAnimationStyle` 同样预留设置接口
- [ChartAnimations.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/animation/ChartAnimations.kt)：统计页图表数值过渡——切换时间尺度 / 指标或打卡更新时，柱高与折线点位以弹簧动画平滑过渡到新值
- [TimeRingAnimations.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/animation/TimeRingAnimations.kt)：今日时间环——每秒推进的剩余时间进度、尾部流动脉冲（速度可配）、跨天收缩回弹；绘制见 [TimeRingOverlay.kt](app/src/main/java/kai/dreamct/habitcalendar/ui/components/TimeRingOverlay.kt)（PathMeasure 沿圆角卡片周长取段）
- 打卡事件流：`HomeViewModel.addCheckIn` 成功后发射 `CheckInEvent`，1.5s 后自动清除，驱动主界面各卡片与日历的反馈动画
- 日期详情按打卡项目分组：同一天同一项目的多次打卡合并为一张卡片，展示总次数与每次打卡时间（时长类附带每次时长）

## 数据存储

- 打卡记录、打卡项目：Room 数据库（dao 层负责增删改查，entity 层负责数据定义），通过 `HomeViewModel` 的 StateFlow 异步加载，首帧不阻塞
- 偏好设置（主题选择、追踪打卡目标等）：`Config.kt` 基于 SharedPreferences 持久化
- 无任何网络请求，卸载即清空全部数据

## 待办 / 已知事项

- [ ] 动画样式设置项（`ProgressAnimationStyle` / `CalendarAnimationStyle` 接口已预留，待接入设置页）
- [ ] 另一种打卡追踪，每n天打卡一次
> 对于这种目标，应该怎么设置统计指标呢？统计界面应该从不同维度进行展示
- [ ] 对于追踪的打卡目标，在每日打卡页靠前展示，并且在打卡处加上缓慢低频的动画强调
- [ ] 提醒功能以及其他设置项的实现
- [ ] 导出记录功能
- [ ] 加入液态玻璃

