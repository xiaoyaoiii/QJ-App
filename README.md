# 轻记 (QingJi)

**轻记** 是一款采用**简约白视觉语言**设计的纯本地离线 Android 原生个人记账 App。无广告、无社交与理财干扰，专注于 **3 秒快速记一笔、清晰的月度消费复盘与温和的预算控制**。

## 核心特点

- **极速顺手记账**：内置加减计算器键盘、一级大类单击直记 + 二级子类展开、分类双入口拖拽排序、历史常用备注免打字联想。
- **实用账户与多账本**：支持多账本独立分类与全账本汇总；全局共享资金账户与信用待还账户，支持完整增删改、一键无污染余额校准与退款冲销。
- **清晰预算与复盘**：支持自然月总预算与分类预算预警、环形二级下钻图、月/年收支趋势图、交互式账单日历及多维组合筛选。
- **纯本地隐私与便捷同步**：数据 100% 存储于手机本地 SQLite；支持 Excel 无乱码 CSV 账单导出与多格式智能导入（含微信/支付宝 CSV），支持应用内直接检测并覆盖更新。

## 技术栈

- `Kotlin 2.0` + `Jetpack Compose (Material 3)`
- `Room (SQLite)` + `Jetpack DataStore`
- `minSdk 26` (Android 8.0+) / `targetSdk 35`

## 下载与构建

- **直接安装**：前往 [GitHub Releases](https://github.com/xiaoyaoiii/QJ-App/releases) 或仓库 [`release/`](./release) 目录下载最新 `.apk` 安装包（已装 `V1.1.2+` 的用户可在 App「设置」内直接一键后台下载覆盖更新）。
- **本地构建**：配置 `JDK 17` 与 `Android SDK (API 35)` 后运行 `./gradlew assembleRelease`。

## 更新日志

每次版本的详细功能迭代与修复记录请查看 👉 **[CHANGELOG.md](./CHANGELOG.md)**。
