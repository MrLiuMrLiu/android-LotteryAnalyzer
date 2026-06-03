# 彩票分析 App - LotteryAnalyzer

Android 彩票历史记录分析 + 预测推荐 App

## 项目特性

- 支持彩票类型：双色球、大乐透
- 历史开奖记录查询（官网实时同步）
- 号码统计分析：频率、遗漏、奇偶大小分布
- 多策略预测引擎（5种算法）
- 自选号码管理 + 自动对奖
- 开奖提醒推送通知（WorkManager 定时任务）

## 技术栈

| 模块 | 技术 |
|------|------|
| UI | Jetpack Compose + Material3 |
| 架构 | MVVM + StateFlow |
| 数据库 | Room |
| 网络 | Retrofit2 + OkHttp |
| 后台任务 | WorkManager |
| 导航 | Navigation Compose |

## 项目结构

```
app/src/main/java/com/lottery/analyzer/
├── LotteryApp.kt              # Application 启动类
├── data/
│   ├── db/
│   │   ├── AppDatabase.kt     # Room 数据库
│   │   ├── entity/            # 4张表实体
│   │   └── dao/               # 4个 DAO
│   ├── network/               # Retrofit API
│   └── repository/            # 单一数据仓库
├── domain/prediction/         # 预测引擎（5种算法）
├── ui/
│   ├── navigation/            # Navigation + BottomBar
│   ├── home/                  # 首页（最新开奖）
│   ├── history/               # 历史记录
│   ├── analysis/              # 统计分析（频率/遗漏/分布）
│   ├── prediction/            # 预测推荐
│   ├── mine/                  # 自选号码管理
│   ├── common/                # 公共组件（号码球等）
│   └── theme/                 # Material3 主题
├── worker/                    # WorkManager 定时同步
└── util/                      # 工具类
```

## 构建步骤

```bash
# 克隆/打开项目后，用 Android Studio 直接构建
./gradlew assembleDebug

# 安装到设备
./gradlew installDebug
```

## 数据来源

- 双色球：`https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice`
- 大乐透：`https://static.sporttery.cn/api/lottery/pc/dlt/findDrawNotice`

## 免责声明

本 App 仅供学习参考，彩票开奖为随机事件，任何分析预测均不构成投注建议。请理性购彩。
