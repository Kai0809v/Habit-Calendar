暂时的架构是这样的，未来基本按照这个架构去完善，过程中可能会有些改动
```
项目草图架构
app/src/main/java/com/example/habitcalendar/
├── data/                         <-- 数据层：负责数据的获取和存储
│   ├── local/                    <-- 本地数据库相关 (Room)
│   │   ├── AppDatabase.kt        // 数据库入口
│   │   ├── dao/                  // Data Access Objects (SQL操作)
│   │   │   ├── RecordDao.kt      // 打卡记录的增删改查
│   │   │   └── HabitDao.kt       // 习惯类型的定义
│   │   └── entity/               // 数据库表实体
│   │       ├── RecordEntity.kt   // 打卡记录表
│   │       └── HabitEntity.kt    // 习惯类型表 (如：跑步-绿色)
│   └── repository/               <-- 仓库模式，UI只跟这里交互，不直接碰数据库
│       ├── HabitRepository.kt    // 负责提供打卡数据流
│       └── QuoteRepository.kt    // 负责提供“随机一言”数据
│
├── di/                           <-- 依赖注入 (建议使用 Hilt 或 Koin)
│   └── AppModule.kt              // 提供 Database, Repository 的单例注入
│
├── model/                        <-- 领域模型 (App通用的数据类，解耦数据库实体和UI)
│   ├── HabitType.kt              // 定义习惯 (颜色、名称、图标)
│   ├── DayStats.kt               // 定义某一天的统计数据 (用于日历扇形图)
│   └── Quote.kt                  // 每日一言模型
│
├── ui/                           <-- 界面层：所有的 Compose 代码
│   ├── theme/                    <-- 主题设置 (Material Design 3)
│   │   ├── Color.kt              // 定义颜色板
│   │   ├── Type.kt               // 定义字体
│   │   └── Theme.kt              // 统一主题入口
│   │
│   ├── navigation/               <-- 导航逻辑
│   │   ├── AppNavigation.kt      // NavHost 定义，页面跳转逻辑
│   │   └── ScreenRoutes.kt       // 定义路由路径 (Home, Stats, Settings)
│   │
│   ├── components/               <-- **核心自定义组件 (复用性高)**
│   │   ├── FloatingNavBar.kt     // **悬浮导航栏**
│   │   ├── CalendarView.kt       // **日历组件** (包含日期网格、扇形绘制逻辑)
│   │   ├── WheelPicker.kt        // **轮盘打卡组件** (Canvas 绘制 + 手势处理)
│   │   └── RandomQuoteCard.kt    // 首页顶部的随机一言卡片
│   │
│   ├── screens/                  <-- 具体页面 (Screen)
│   │   ├── home/
│   │   │   ├── HomeScreen.kt     // 打卡日历主页 UI
│   │   │   └── HomeViewModel.kt  // 主页逻辑 (加载日历数据、处理打卡)
│   │   ├── stats/
│   │   │   ├── StatsScreen.kt    // 统计页面 UI
│   │   │   └── StatsViewModel.kt // 统计逻辑
│   │   └── settings/
│   │       └── SettingsScreen.kt // 设置页面 UI
│   │
│   └── MainActivity.kt           // 程序入口，承载 Scaffold 和 Navigation
│
└── utils/                        <-- 工具类
    ├── DateUtils.kt              // 日期计算、格式化 (LocalDate 扩展)
    └── ColorExtensions.kt        // 颜色转换工具
```