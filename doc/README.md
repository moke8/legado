# Legado 双屏版开发文档

> 目标设备：Retroid Pocket Duo（Android 16 / SDK 36）
> 基线代码：`moke8/legado` 的 `master`（`da17bb2`，2026-04-27）
> 当前状态：双屏第一版代码已完成并成功编译出 debug APK；**尚未在 RP Duo 真机上验证**
> 更新日期：2026-12-18

## 1. 我们要做的事

用户目标（原话）：

> 把开源阅读做成双屏版本：下屏书架，上屏是书籍封面、阅读时间、阅读进度等信息，效果参照图片。

已确认的方向：

- 目标设备是 **Retroid Pocket Duo**。
- **上屏**显示当前选中书籍的详情；打开阅读后，上屏使用原有阅读界面。
- **下屏**平时是书架；进入阅读后，下屏显示目录、翻页/换章等控制信息。
- 下屏书架做成**简洁封面网格**（不照搬现有带分组标签的完整书架界面）。
- 风格参照双屏游戏启动器：上屏是当前选中项的详情，下屏是可选网格，优先支持手柄，也支持触摸。

这是给 **原生 Android 版 legado** 增加双屏功能，不是用 Flutter 重写。另一份参考项目 `duo-manga` 是 Flutter 项目，只用于研究 RP Duo 的双屏机制，没有复用它的代码。

## 2. 风格参考

参考图（用户提供）：

![双屏游戏启动器风格参考](images/duo-launcher-reference.jpg)

图的解释与对应实现：

| 参考图 | legado 双屏版 |
|---|---|
| 上屏：大封面/背景图、标题、游玩时长 | 上屏：模糊封面背景 + 封面图、书名、作者、累计阅读时长 |
| 上屏：上次退出地点 | 上屏：上次阅读时间、上次读到的章节 |
| 上屏：进度信息 | 上屏：阅读进度条 + 第 X/Y 章/百分比 |
| 上屏：A 继续、Y 收藏、X 详情、Start 菜单提示 | 上屏：A 继续阅读、X 书籍详情、Start 打开完整界面；Y 暂未映射 |
| 下屏：封面网格、选中高亮 | 下屏：简洁书籍封面网格，选中项高亮 |
| 下屏：选中项可继续游玩 | 下屏：点未选中的书=选中，再点一次或按 A=打开阅读 |
| 手柄优先，触摸也可用 | 十字键选择、A 打开、X 详情、Start 完整界面、B 返回；触摸点按/长按同样可用 |

关键感觉：

- 两块屏各有职责：上屏看信息，下屏负责挑选。
- 上屏只展示当前选中项，随下屏选择实时更新。
- 下屏网格不要放太多工具栏和分组标签，先保持简洁。
- 参考图是游戏启动器，书籍封面是竖版，网格列数和信息密度需要按书名/封面适配；当前下屏按约 96dp 一列自动计算列数（RP Duo 下屏约 6 列）。

## 3. 设备与双屏机制

Retroid Pocket Duo 的显示拓扑：

- 上屏：默认屏 `displayId=0`，1920×1080，120Hz。
- 下屏：`displayId=2`，1280×960，120Hz，属于 `DisplayManager` 的 presentation 显示。
- 系统提供双屏焦点锁/按键映射；真实按键在上下屏分配需要真机确认。

实现选择：

- 上屏主 Activity 留在默认屏；下屏用 Android 的 `Presentation` 承载独立视图。
- 设备识别在 `DualScreenHelper.isSupportedDevice()`：`Build.MODEL` 以 `Retroid Pocket Duo` 开头（Lite 也会匹配），或设备/板卡代号为 `sun`。不匹配时应用仍按普通单屏 legado 启动。
- `findDisplays()` 优先选择 `displayId=2` 作为下屏，避免连接外接屏时选错。
- 下屏内容固定为：
  - 主页：`DualShelfPresentation`
  - 阅读：`DualReaderPresentation`
- Presentation 跟随所属的上屏 Activity：上屏 `onPause` 时收起，`onResume` 时重建。因此打开书籍详情、原版目录页、原版主界面时，下屏会暂时空闲，返回后恢复。这是当前实现的已知行为。
- 上屏和下屏窗口都处理手柄按键；上屏会把按键转发给当前下屏面板。下屏窗口设置全屏、保持亮屏，不设置“不可焦点”；在 Android 16 上额外关闭 inset 适配并隐藏系统栏。RP Duo 系统若把焦点锁到某一块屏，需要分别测试上下屏。

## 4. 功能与交互

### 4.1 主页的上屏

`DualHomeActivity`：

- 背景：当前书籍封面的模糊图 + 暗色渐变遮罩。
- 封面：`CoverImageView`，显示当前书籍封面。
- 文字：书名、作者、累计阅读时间、上次阅读时间。
- 进度：进度条、`第 X / Y 章 · Z%`、上次读到的章节。
- 操作：`继续阅读`、`书籍详情`、`完整界面` 三个按钮。
- 提示：`A 继续阅读   X 书籍详情   Start 完整界面`。
- 信息列放在 `ScrollView` 中，避免字体放大时裁掉底部按钮。
- 空书架时显示空状态和“完整界面”入口。
- 默认选中最近读的书（数据库按 `durChapterTime` 排序后的第一本）。
- 阅读统计：
  - `阅读时长` 来自 `ReadRecordDao.getReadTime(book.name)`（按书名累计）。
  - `上次阅读` 来自新增的 `getLastReadTime(book.name)`；没有记录时回退到书籍的 `durChapterTime`。
  - **是否开始阅读**不直接用 `durChapterTime`：新书该字段默认是加入书架的时间。当前用章节序号/章节标题判断，避免新书显示“上次阅读 刚刚”和假进度。

按键（主页）：

- `A` / 回车 / DPAD_CENTER：打开当前选中书籍的阅读。
- `X`：打开书籍详情。
- `Start` / MENU：打开原版 legado 主界面（“完整界面”）。
- `B` / Back：退出双屏主页。
- 方向键：由下屏书架处理选择。

### 4.2 下屏书架

`DualShelfPresentation` + `DualShelfAdapter`：

- `RecyclerView` + `GridLayoutManager`，显示封面 + 书名（2 行，超出省略）。
- 只显示**文字书**。音频书、以及启用漫画 UI 时的在线漫画书会被过滤，仍可在“完整界面”里打开。
- 选中项使用 `bg_dual_item_selected` 高亮。
- 触摸：
  - 点未选中的书：选中并更新上屏。
  - 再点已选中的书：打开阅读。
  - 长按：打开书籍详情。
- 方向键：上下左右移动选择并滚动到可见位置。
- `A`：打开选中的书。
- `X`：书籍详情。
- `Start` / MENU：打开原版主界面。
- `B` / Back：退出双屏主页。

### 4.3 阅读模式

- 上屏：原有 `ReadBookActivity`，阅读逻辑不变。
- 下屏：`DualReaderPresentation`，显示：
  - 书名、`第 X / Y 章`、当前章节标题。
  - 目录列表（来自数据库 `BookChapterDao.getChapterList(bookUrl)`）。
  - 四个按钮：上一章、上一页、下一页、下一章。
- 按键（下屏面板有焦点时）：
  - 十字键上下：在目录中移动选择。
  - `A`：跳到选中的章节。
  - 十字键左右：上一页/下一页。
  - `L1` / `R1`：上一章/下一章。
  - `B` / Back：调用阅读页返回逻辑。
  - `Start` / MENU：打开阅读页菜单。
- 上屏阅读页也会把相关按键转发给下屏面板（`ReadBookActivity.handleDualPanelKey`）；以下情况不转发：
  - 阅读菜单打开、搜索结果界面打开、正在选字；
  - 用户把该键配置成了原有翻页键（此时保留原有翻页行为）。
- 下屏目录只在“书变了”或阅读页章节数变化时重载；章数不变但章节标题发生变化的刷新不会反映到下屏，属于待改进项。
- 阅读页暂停时收起下屏面板，恢复时重建并重新读取目录。

### 4.4 启动与隐私

双屏主页绕过了原 `MainActivity`，所以 `DualHomeStartup` 复刻了 `MainActivity.onPostCreate` 的关键流程：

- 隐私协议确认（必须在加载书架/封面之前完成）。
- 版本更新/首次帮助弹窗。
- 本地密码设置弹窗。
- 崩溃日志提示。
- WebDAV 备份检查。
- 自动刷新书架。
- `MainViewModel.postLoad()`。
- `defaultToRead`：打开上次阅读的书籍，推迟到隐私和启动流程完成之后。

如果隐私协议是在“完整界面”里同意的，回到双屏主页时 `onResume` 会补启动书架加载。

### 4.5 主题与系统栏

- 上屏主要使用暗色封面遮罩 + 白字，保证封面背景上的可读性；继续阅读按钮和进度条在代码中跟随 legado 当前强调色。
- 下屏两个 Presentation 使用 `DualScreenPresentation` 主题；布局使用 legado 的 `@color/background`、`@color/primaryText` 等颜色资源，支持系统明暗模式。
- 下屏在 Android 11+ 使用 `WindowCompat.setDecorFitsSystemWindows(false)` + `WindowInsetsControllerCompat` 隐藏系统栏，并设置 `fitInsetsTypes=0`，适配 Android 16 下屏 NavigationBar2。
- 下屏部分颜色（网格选中描边、按钮等）仍使用静态 `@color/accent`，没有完全跟随 ThemeStore 的自定义强调色。

## 5. 代码结构

### 5.1 新增文件

| 文件 | 作用 |
|---|---|
| `app/src/main/java/io/legado/app/ui/dual/DualScreenHelper.kt` | 设备识别、上下屏查找、启动双屏主页 |
| `app/src/main/java/io/legado/app/ui/dual/DualHomeActivity.kt` | 上屏书籍详情主页 |
| `app/src/main/java/io/legado/app/ui/dual/DualHomeStartup.kt` | 双屏主页复刻 MainActivity 的启动/隐私/备份流程 |
| `app/src/main/java/io/legado/app/ui/dual/DualShelfPresentation.kt` | 下屏书架的 Presentation 与按键处理 |
| `app/src/main/java/io/legado/app/ui/dual/DualShelfAdapter.kt` | 书架封面网格适配器 |
| `app/src/main/java/io/legado/app/ui/dual/DualReaderPresentation.kt` | 阅读时下屏目录/控制面板 |
| `app/src/main/java/io/legado/app/ui/dual/DualChapterAdapter.kt` | 目录列表适配器 |
| `app/src/main/res/layout/activity_dual_home.xml` | 上屏详情布局 |
| `app/src/main/res/layout/view_dual_shelf.xml` | 下屏书架布局 |
| `app/src/main/res/layout/view_dual_reader.xml` | 下屏阅读面板布局 |
| `app/src/main/res/layout/item_dual_shelf_book.xml` | 书架封面条目 |
| `app/src/main/res/layout/item_dual_chapter.xml` | 目录条目 |
| `app/src/main/res/drawable/bg_dual_*.xml` | 背景渐变、按钮、选中高亮资源 |
| `doc/images/duo-launcher-reference.jpg` | 本文件引用的风格参考图 |

### 5.2 修改文件

| 文件 | 修改 |
|---|---|
| `app/src/main/AndroidManifest.xml` | 注册 `DualHomeActivity`（singleTask、sensorLandscape） |
| `app/src/main/java/io/legado/app/ui/welcome/WelcomeActivity.kt` | 识别到双屏设备时启动双屏主页；defaultToRead 交给双屏主页 |
| `app/src/main/java/io/legado/app/ui/book/read/ReadBookActivity.kt` | 阅读时创建/维护下屏面板；转发按键；恢复/收起面板；目录加载 |
| `app/src/main/java/io/legado/app/data/dao/ReadRecordDao.kt` | 增加按书名查最近阅读时间的查询 `getLastReadTime` |
| `app/src/main/res/values/strings.xml`、`values-zh/strings.xml` | 双屏界面中英文文案 |
| `app/src/main/res/values/styles.xml` | 下屏 Presentation 主题、阅读面板按钮样式 |

`local.properties` 只在当前构建机用于指定 Android SDK 路径，不应提交。

### 5.3 关键流程

```
WelcomeActivity
  └─ 双屏设备
       └─ DualHomeActivity（上屏）
            ├─ DualHomeStartup：隐私协议 → 启动初始化 → 书架加载
            ├─ DualShelfPresentation（下屏）：书架网格
            ├─ 选中书籍 → 上屏详情刷新
            └─ A / 继续阅读 → ReadBookActivity（上屏）
                                   └─ DualReaderPresentation（下屏）：目录/控制

普通单屏设备：保持原有 WelcomeActivity → MainActivity → ReadBookActivity 流程。
```

## 6. 构建与安装

### 6.1 基础环境

- JDK 17。
- Android SDK：
  - Platform 36（`platforms;android-36`）
  - Build Tools 36.0.0
  - Platform Tools
- Gradle 8.13（项目自带 wrapper）。
- AGP 8.13.2、Kotlin 2.3.0、KSP 2.3.4。
- `compileSdk=36`、`targetSdk=36`、`minSdk=21`。

普通 x86_64 开发机：

```bash
# 在项目根目录创建 local.properties
# sdk.dir=/path/to/android-sdk
./gradlew assembleDebug
```

> 建议用 JDK 17；项目 `gradle.properties` 默认 Gradle 堆为 6G，内存较小的机器可以调低。

### 6.2 当前 arm64 手机环境

当前这台开发机是 Android 手机上的 Ubuntu proot（arm64）。Google 的 AAPT2 只有 x86_64 版本，直接运行会失败；Ubuntu 自带的 arm64 aapt2 2.19 又无法解析 Android 36 的 `android.jar`。因此本机采用了：

- 安装 `qemu-user-static`，用 qemu-x86_64 运行 AGP 自带的 AAPT2 2.20。
- amd64 的 glibc/libgcc 运行库解压在 `/opt/x86_64-sysroot`。
- AAPT2 包装脚本在 `/opt/aapt2-wrapper/aapt2`（文件名必须以 `aapt2` 结尾，否则 AGP 会拒绝）。
- 通过 `-Pandroid.aapt2FromMavenOverride=/opt/aapt2-wrapper/aapt2` 指定。

本机构建命令：

```bash
cd /root/workspace/legado
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64 \
ANDROID_HOME=/opt/android-sdk \
./gradlew \
  -Dorg.gradle.jvmargs="-Xmx3g -Xms512m -XX:MaxMetaspaceSize=768m -XX:+UseParallelGC -Dfile.encoding=UTF-8" \
  -Pkotlin.daemon.jvmargs=-Xmx1536m \
  -Pandroid.aapt2FromMavenOverride=/opt/aapt2-wrapper/aapt2 \
  --max-workers=2 \
  assembleDebug
```

当前构建机已安装 JDK 17、Android SDK 36、Build Tools 36.0.0；Gradle 缓存约 1.4GB，Android SDK 约 626MB。内存占用较大，构建时建议插电并避免切换其他大应用。普通 x86_64 电脑不需要 qemu/AAPT2 包装这一套，直接使用 Android SDK 自带工具即可。

### 6.3 本次产物

- 构建成功，debug 签名验证通过（APK Signature Scheme v1 + v2）。
- 包名：`io.legado.app.debug`；应用名：`阅读·DUO`；版本名：`3.26.121812debug`。
- APK 路径（构建机）：
  - `app/build/outputs/apk/app/debug/legado_app_3.26.121812.apk`
  - `/sdcard/Download/DSH-Go/legado-dual-debug-3.26.121812.apk`
  - `/root/workspace/legado-dual-debug-3.26.121812.apk`
- 大小约 31MB。
- SHA-256：`6954b0f2fb5ecd887aa6ec95a9df55ed2447a2cae0eb145b7b239390c4a7b34b`
- 这是 **debug 包**，不是 release 包；没有配置正式签名，也没有做 R8 压缩。
- 安装时如果手机上已有旧的 debug 版 legado，需要先卸载旧 debug 版；debug 与正式版包名不同，可以共存。

## 7. 测试状态与验收清单

已经做过的：

- Kotlin/Java 源码编译通过。
- Android 资源链接、打包、debug 签名通过。
- 唯一编译错误已修复：`DualHomeActivity` 中阅读时长格式化的 `Long`/`Int` 比较。
- 运行期仅剩非致命的废弃 API 警告。

**尚未做**：

- 未在 Retroid Pocket Duo 真机上安装运行。
- 未验证双屏显示、焦点、手柄、任务栈、真实系统栏行为。

建议真机验收：

1. 首次启动：隐私协议、帮助/密码弹窗是否正常；完成后进入双屏主页。
2. 上屏详情：封面、书名、作者、累计阅读时间、上次阅读、进度、上次章节显示正确；切书后同步更新。
3. 下屏书架：D-pad 选择、A 打开、X 详情、Start 完整界面、B 返回；触摸点选/双击/长按。
4. 阅读：上屏正常翻页；下屏目录加载、当前章高亮、点击章节跳转、四个按钮、手柄按键。
5. 焦点：分别测试系统焦点锁到上屏/下屏时手柄是否可用；必要时调整 `DualShelfPresentation`/`DualReaderPresentation` 的焦点策略。
6. 生命周期：从阅读返回主页、从“完整界面”返回、从书籍详情返回；下屏能否重新出现。
7. `defaultToRead` 开启后，隐私确认后是否能在上屏打开上次阅读，同时下屏显示阅读面板。
8. 若系统把任务移到下屏，观察 `otherDisplay` 逻辑和上屏详情布局是否可用。
9. Android 16 下屏 NavigationBar2 是否会遮挡底部提示。

## 8. 已知限制与待办

- 双屏书架只支持文字书；音频书、在线漫画书的双屏阅读面板未接入。
- Presentation 的生命周期跟随上屏 Activity；打开书中详情、目录页、完整界面时下屏会暂时消失，返回后重建。若产品要求下屏始终常驻，需要改成跨 Activity 的宿主。
- 从下屏按 Start 打开上屏阅读菜单时，如果手柄焦点仍在下屏，菜单可能无法直接用方向键操作；需触摸上屏或后续增加焦点切换。真机确认后可改进。
- 目录只在章节数变化时重载；章数不变、仅标题变化的 TOC 更新不会反映到下屏。
- 下屏主题色使用部分静态颜色，未完全跟随用户自定义强调色。上屏信息列已做 ScrollView，但超大字号/窄屏仍需真机确认。
- 设备识别目前限定 RP Duo 系列（`Build.MODEL` 或代号 `sun`）；如果实机型号字符串不同，需要调整 `DualScreenHelper.isSupportedDevice()`。
- 没有 release 签名/发布包，没有自动化测试与真机截图。后续真机测试完成后，建议补充实际界面截图到 `doc/images/`。

## 9. 参考资料

- 用户提供的双屏风格参考图：`doc/images/duo-launcher-reference.jpg`
- DuoLauncher（双屏游戏启动器，界面风格参考）：https://github.com/GenKnot/DuoLauncher
- duo-manga（Flutter 双屏漫画阅读器，RP Duo 双屏实现参考）：https://github.com/littin0815/duo-manga
- RP Duo 硬件与多屏拓扑参考（第三方）：https://github.com/stormpanda/better-dual-screen-assistant/blob/main/docs/devices/RETROID_POCKET_DUO.md

## 10. H5 交互原型（2026-12-18）

为把“完整原生双屏感”的交互方向先定下来，新增纯静态 H5 原型：

- 入口：`doc/mockup/index.html`（浏览器直接打开，单文件、无依赖）
- 说明与交互清单：`doc/mockup/README.md`
- 预览图：`doc/mockup/preview-*.png`

原型在现有“下屏书架 + 阅读控制”之外，把完整管理能力放到了下屏：分组、书源、本地导入、替换净化、备份恢复、TTS、存储缓存、书籍详情编辑、多选批量操作、搜索与阅读设置；上屏同步展示当前书籍详情、阅读页或模块上下文，调整阅读设置时上屏实时预览。原型不提供“切换完整界面”入口，用于验证彻底去掉兼容层后的体验方向。

阅读时下屏主界面参考主页上屏，展示封面、阅读时间与阅读进度；底部固定“目录 / 朗读 / 界面 / 设置”四个功能按钮，分别进入二级页面，不再把目录常驻在阅读主界面。

“界面”二级页尽量保留原版阅读界面配置：字重（中/粗/细）、字体、缩进、简/繁、边距、信息、字号/字距/行距/段距、翻页动画（覆盖/滑动/仿真/滚动/无动画）、文字颜色和背景预设、共用布局；上屏实时预览。后续 Android 落地时应复用原版阅读样式配置项，而不是另造精简字段。

注意：H5 仅作为交互原型保留，不再继续扩展；Android 原生实现已按该方向落地，见下一节。



## 11. Android 原生双屏实现（2026-12-18，整体重构版）

H5 原型只作为交互参考保留；Android 端已按原型完成下屏整体重构，并移除了双屏流程里的“完整界面”入口和旧版管理 Activity 跳转。原有功能改为在下屏的原生页面里完成，上屏负责当前上下文与实时预览。

### 11.1 上屏（上下文屏）

- 书架/阅读：显示当前选中书籍的封面、书名、作者、累计阅读、上次阅读、进度和章节。
- 管理根页：切换为“阅读总览”，展示书架藏书、分组数、累计阅读、近 7 天阅读、连续阅读、近 7 天柱状图和最常读书籍。
- 管理模块：切换为对应模块的上下文（标题、说明、实时统计与列表预览）。
- 设置：切换为阅读界面实时预览，字号、字距、行距、背景颜色等修改立即生效。
- 编辑书籍：上屏实时预览书名/作者草稿。
- 已删除上屏“完整界面”按钮和“更多功能里打开完整界面”的兜底。

### 11.2 下屏书架

- 顶部为「书架 / 管理 / 设置」三个标签，不再只有书架和管理两个入口。
- 书架支持：真实分组筛选 chips、搜索、多选（全选、加入分组、从书架移除）、封面阅读进度、手柄方向键选择、A 继续阅读、X 编辑、Y 多选、Start 切换管理、B 返回。
- 书籍详情改为下屏原生编辑页：书名、作者、分组、简介，上屏实时预览，保存后写回数据库。

### 11.3 下屏管理与工具

管理总览按 H5 原型使用原生两列卡片，当前只保留：分组、书源、导入本地书籍、替换净化、订阅、订阅源、发现、规则订阅、书签；所有入口都在下屏原生页面内完成，不再启动旧版 Activity：

- 分组管理：真实分组列表、新建分组、选择后筛选书架。
- 书源管理：真实书源列表、启用/停用、JSON 导入/编辑（支持单个对象、数组和 URL 拉取）。
- 导入本地书籍：系统文件选择（多选 EPUB/TXT 等）、文件列表、勾选、导入到书架。
- 替换净化：真实规则列表、启用/停用、原生 JSON 编辑与新建。
- 书签：下屏原生书签列表。
- 发现：真实发现书源列表；进入书源后发现列表、加入书架/已有书籍直接阅读。
- 订阅：启用订阅源列表、订阅分类选择、订阅文章列表、原生内嵌 WebView 阅读。
- 订阅源管理：订阅源启用/停用、导入和编辑。
- 规则订阅：自动更新开关、规则订阅 URL 拉取应用（书源/订阅源/替换规则）和 JSON 编辑。
- 备份与恢复、朗读与 TTS、存储与缓存、更多设置（阅读记录、字典规则、TXT 目录规则、主题、其他设置、远程书籍、文件管理）已移入设置标签。
- 旧的“完整界面”入口、旧 Activity 启动和旧样式页面均不再出现在双屏主流程中。

### 11.4 下屏阅读与设置

- 阅读下屏保持主页 + 目录 + 朗读 + 界面 + 设置结构；主页卡片支持与音乐动态卡片左右滑动切换。
- 设置标签新增原生「阅读界面」：字重、字体、缩进、简/繁、边距、信息、字号/字距/行距/段距、翻页动画、文字颜色与背景预设、共用布局；长按预设可打开原生 JSON 编辑器直接修改颜色/背景等配置；所有改动上屏实时预览。
- 设置标签包含：阅读界面、阅读偏好、按键与手柄、朗读与 TTS、存储与缓存、备份与恢复、更多设置、关于。
- 按键与手柄改为可绑定页面：确认/打开、返回、详情/编辑、多选/分组、上一标签、下一标签、管理菜单均可点击后按手柄或键盘按键重新绑定；默认 LB/RB 切换下屏“书架 / 管理 / 设置”，Start 打开管理。
- 底部按键提示行和管理页的“已在下屏完成”说明已移除。

### 11.5 构建与验证

- Kotlin 编译通过：`./gradlew :app:compileAppDebugKotlin --console=plain ...`。
- debug APK 构建成功：`app/build/outputs/apk/app/debug/legado_app_3.26.121903.apk`（约 33.3MB；SHA-256 `9638789b5e582ab30be5bfb10a0a753c427fabe311d1275aa2a966552c0e5216`；构建耗时 6 分 53 秒）。
- 本轮交互调整：一级界面（书架/管理/设置、阅读下屏）留在下屏；二级/三级页面改为上屏覆盖层显示并由上屏接管手柄。A=确定，B=返回，X=更多菜单（替代长按），Y=书架多选/分组，Start 不再承担隐藏的页面操作。列表页新建/导入/恢复等操作进入 X 更多菜单。阅读下屏的字体/边距/信息/TTS/更多设置/定时/样式入口改为上屏原生页面。首页按 B 弹出退出确认（默认聚焦退出，A 退出，B 取消）。
- 最新改动：一级标签增加“发现/订阅”；发现/订阅/管理/设置的全部管理页面回到下屏，只有阅读正文、书籍详情、订阅文章和统计预览留在上屏。发现列表在下屏，进入分类后下屏为 5 列×2 行书籍网格，上屏实时显示悬浮书籍预览与 A/X/B 提示。弹窗改为更小的居中毛玻璃卡片（模糊背景、小图标）；列表右上角按钮支持摇杆上下聚焦；发现书源 X 菜单恢复编辑/置顶/登录/搜索/刷新/删除。
- 下屏创建安全修复：页面改为按需 inflate（WebView 等只在进入对应页面时加载），页面级异常显示在当前下屏页并可按 B 返回；下屏 Presentation 创建/显示失败会在上屏 Toast 显示具体异常（不再静默吞掉），Start 在下屏缺失时会重试创建下屏。
- 修复阅读界面布局（`view_dual_page_appearance.xml`）工具按钮缺少 `layout_height` 导致的 `InflateException`。
- 修复主题设置：先在宿主 Activity 中关闭下屏 Presentation，再应用主题并重建 Activity；恢复备份重建前也先关闭 Presentation，避免 `Window type mismatch`。
- 仍需在 Retroid Pocket Duo 真机验证：H5 风格下屏布局在 4:3 下屏的实际排布、手柄导航焦点、文件选择器在副屏任务中的返回、WebView/软键盘、通知使用权与音乐卡片联动、各 JSON 编辑页的保存后刷新。

## 12. 宣传渲染（2026-12-19）

- 入口：[`doc/promo/index.html`](promo/index.html)（成品总览）。
- 机身查看器：[`doc/promo/device.html`](promo/device.html)；宣传图渲染器：[`doc/promo/poster.html`](promo/poster.html)。
- 成品：`doc/promo/renders/promo-{reading,shelf,discover,music}.png`（1440×1800，4:5）以及 `rpduo-device.png`（1600×1400，透明底）、`rpduo-studio.png`（棚拍底）。
- 正式成图采用“用户提供的官方产品渲染底图 + H5 屏幕内容透视贴合”：官方底图保留真实材质与按键，`screen.html` / `compose-device.py` 把 H5 渲染的上下屏按透视贴进设备；书封、唱片、场景背景和 App 图标仍由 H5/SVG 绘制。
- 纯 H5/CSS 3D 机身保留为可切换原型：`device.html` 和 `poster.html` 的工具栏可在“官方底图 / H5 绘制”之间切换；纯 H5 版为风格化原型，不再作为正式海报默认机身。
- 详细说明、改文案/换场景/重新导出的方法见 [`doc/promo/README.md`](promo/README.md)。
- 应用名按仓库信息使用 **阅读·DUO**，掌机名使用 **RP DUO / rpduo**；实机照片只用于观察界面，未放进仓库；正式投放前需确认官方渲染底图的使用授权。
