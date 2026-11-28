# thor-aok-graphics — v2

基准：`flyfigo/OpenAok-HD` main `cd101a44`（不是 thor-aok；`src/` 和 thor-aok
`d82f238` 一模一样，`android/` 只差启动器标题、包名和半折接口版本，见 v1
报告后的核对）。本目录的补丁**都是对干净 OpenAok-HD 打的**，而且**包含了
v1 的全部内容**（画质 + FPS 面板），不用先打 v1 再打 v2。

## v2 做了什么

### P0-3 启动器三入口（`android/.../CopyActivity.java` + `LaunchMode.java` + `src/thor/LaunchMode.*` + `src/main.cpp.patch`）

启动器原来只有“开始游戏 / 选择数据文件夹”，现在是三入口：

- **继续游戏**：有存档才亮。亮不亮由 `LaunchMode.latestSave()` 决定，
  它在应用文件目录下扫 `*.gam / *.mgl`，取最新的，按钮上还显示存档名。
  没存档时是灰的，点不了。
- **新游戏**：进游戏内配置页（`Setup::OpenSingle`，复用 `launch.menu="setup"`）。
- **读取存档**：进存档列表（`Screens::OpenSavedGames`，复用 `launch.menu="saved"`）。

引擎的存档 / 读档本身不用重写：主菜单里已经有读档（没存档时灰掉），
命令行也有 `--load`。传参用 `launch.cfg`（和 v1 的 `graphics.cfg` 同一个
办法，Android 的 SDL main 没有命令行参数）：启动器写 `mode=continue/new/load`，
`main()` 启动时读，继续时由 native 在 `PrefPath("SaveGame")` 里找最新
`.gam` 直接加载。Java 只决定按钮亮不亮，native 才是加载的权威。

### P1 新游戏配置页（`src/screens/Setup.cpp.patch`）

游戏里现成的配置页（`Setup.cpp`）已经有了地图尺寸、15 种地图、资源、
胜利、可见度、对手文明 / 队伍、难度等，只补两样：

- **种子**：配置页左下加了一行“Seed: [输入框] [Random]”。点输入框弹出
  系统键盘输数字，空着就是随机（以前的行为）；点 Random 填一个随机
  种子，方便记下来重开同一张图。`BuildGame` 只认数字，其他字符忽略，
  种子为 0 时回落到随机。种子相同两次开局地图相同。
- **地图中文说明**：15 种地图各一句中文名 + 一句话说明，画在配置页
  右下角，前面还带英文原名。AoA 的 9 种（大陆 / 群岛 / 湖泊 / 干旱 /
  森林 / 河流 / 绿洲 / 黑森林 / 沿海）是这 15 种的简化版，说明文字是
  为 Thor 的地图重写的中文，不是抄 AoA 的 GDScript。
  注意：中文能不能在配置页上显示出来，取决于 Phase 2 的 CJK 字体
  回退在真机上是否生效，**需要真机验证**；英文原名一直都在，就算
  中文显示不出来，这行也不会变成空白。

### P1 相机手势（`src/hal/Touch.cpp.patch` + `src/rendering/Renderer.h.patch` + `src/core/InputManager.cpp.patch`）

数值直接用 AoA `rts_camera.gd` 的：

- 缩放范围 `0.35–2.5` 倍（原来是 0.4–1.25）。2.5 倍那端要真机验，
  视野只剩四分之一，裁剪和小地图视口可能有问题。
- 点按容差改成绝对 **14px**（原来是屏幕高度的 2%，X Fold 6 内屏上
  是 46px，800×600 上是 12px，跟着设备变）。长按右键还是 300ms，
  所以点按实际是短于 300ms 的一次触摸；350ms 是双击窗口，不是点按时长。
- **双击套索**：300ms 内、90px 内第二次点按，立刻进入框选拖动，
  拖出的就是游戏现成的框选（不是 Touch 自己画的）。放建筑 / 等
  待下命令时不触发套索，拖动还是瞄准。
- **点 UI 不移相机**：捏合中心在界面上不缩放，双指拖动起点在
  界面上不平移。用的是现成的 `UIRenderer::OverInterface`，和滚轮
  缩放同一个判断。被挡掉的那一帧手势量照常消耗，不会攒起来下次
  突然跳一下。

## 文件清单

```
v2/android/app/src/main/java/org/openaok/game/
  CopyActivity.java            # 完整文件：三入口 + 画质设置入口（基于 OpenAok-HD 版）
  LaunchMode.java              # 新：存档扫描 + launch.cfg 写盘
  GraphicsSettings.java        # v1 原样
  GraphicsSettingsActivity.java# v1 原样
  ThorBridge.java              # v1 原样（补丁版见 .patch）
v2/android/app/src/main/res/values(+ -zh)/graphics_strings.xml  # v1 原样
v2/src/thor/
  LaunchMode.h / LaunchMode.cpp# 新：launch.cfg 解析 + 最新存档查找
  GraphicsState.h / .cpp       # v1 原样（在 v2/src/thor/ 下）
v2/src/*.patch                 # 对干净 OpenAok-HD 的补丁，含 v1 + v2
  main.cpp.patch               # HoldFrame 可变上限 + graphics.cfg + launch.cfg + menu "saved"
  screens/Setup.cpp.patch      # 种子 + 地图中文说明
  hal/Touch.cpp.patch          # 14px 点按 + 双击套索
  core/InputManager.cpp.patch  # UI 挡平移/缩放
  rendering/*.patch            # FPS 面板（v1）+ 缩放 0.35-2.5
v2/docs/INSTALL-v2.md          # 合进 OpenAok-HD 的步骤 + 验收
```

CMake 不用改：`android/app/jni/CMakeLists.txt` 和顶层 `CMakeLists.txt`
都是 `GLOB_RECURSE src/*.cpp`，新加的 `GraphicsState.cpp` /
`LaunchMode.cpp` 会自动编进去。

## 不做的事（v2 明确不做）

- 不做 DRS、不做 1600×1200 以上超采样帧（v1 的限制还在）。
- 不在启动器再造一个配置页去抄 `Setup.cpp`，那是重复造轮子。
- 不改 `ThorDeck.java`、不改半折 3:2 分屏、不改联机。
- 不复制 AoA 的 GDScript，不复制改包的 `core_guard` / 作者声明页。
