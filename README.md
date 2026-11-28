# thor-aok-graphics — Thor AoK 画质设置 + FPS 面板（v1）+ 启动器三入口 / 配置页 / 相机手势（v2）

**v2 在 `v2/` 目录，基准是 `flyfigo/OpenAok-HD` main `cd101a44`（`src/` 和
thor-aok `d82f238` 一模一样）。v2 的补丁包含了 v1 的全部内容，对干净
OpenAok-HD 直接打，不用先打 v1。v2 做了：P0-3 启动器继续 / 新游戏 /
读档、P1 配置页种子 + 15 种地图中文说明、P1 相机缩放 0.35–2.5 倍 /
14px 点按 / 双击套索 / 点 UI 不移相机。详见 `v2/README.md` 和
`v2/docs/INSTALL-v2.md`。**

第一个版本：P0-1 画质选项 + P0-2 FPS / 性能面板。按报告
`../age-of-android-comparison/REPORT.md` 的 P0 来做，**只做启动器层 + 已有引擎开关的接线，不动模拟、AI、Deck、半折**。

> 来源说明：思路借鉴 Age of Android 1.2.0（Domotix.co，GPL-3.0）与阿崩崩啊改包的
> `Graphics` 预设 / DRS / FPS 面板，但**这里的代码是为 Thor AoK（C++ SDL + Java）重写的原创代码，没有直接复制 GPL 代码**。
> Thor 本身是 MIT 体系，本仓库沿用 MIT 思路：只放原创接线代码，不放 AoA 的 GDScript。

## v1 做了什么

| 功能 | Thor 原来 | v1 之后 |
|---|---|---|
| 画质预设 | 无，只有命令行 `--resolution / --vsync / --fps` | 启动器 5 档：省电 / 均衡 / 高清 / 超采样 / 极致（见下表） |
| 渲染帧尺寸 | Profile 只认 800×600 / 1024×768 / 1280×1024 | 预设映射到这三个尺寸，存在 `SharedPreferences` + `graphics.cfg`，下次启动生效 |
| 帧率上限 | 硬编码 `kFpsCap = 120`（`src/main.cpp:867`） | 30 / 45 / 60 / 90 / 120，可选；`HoldFrame` 改用可变上限 |
| 垂直同步 | `Window::Config.vsync`，启动时定死 | 启动器开关，下次启动生效（SDL renderer 创建时才认，运行时改不了，这是 SDL 的限制，不是 bug） |
| FPS 面板 | `--fps` 只在顶部中央画一个数字（`UIRenderer::DrawFPS`） | 左上角半透明面板：FPS、毫秒、最差帧、帧尺寸；≥50 绿、≥30 黄、<30 红；开关在启动器 |
| 性能日志 | `--perf` 只打 logcat | 启动器开关 `show_perf`，沿用 `--perf` 的分段耗时打印，不新增格式 |
| DRS 自适应分辨率 | 无 | **v1 没有做**，只存了开关位，默认关，并在 UI 上标“未实现”。不要假装它在工作。Thor 的帧是固定尺寸纹理，DRS 要重建帧纹理，是 P2 的工作 |

### 预设映射（诚实版，不是 Godot 的超采样）

Thor 的帧是固定尺寸的 SDL 纹理（`Window::SetGameSize`），`Present()` 再缩放到屏幕，
整倍数用 nearest（锐利），非整倍用 linear。所以 v1 的“超采样”不是 Godot 那种
`content_scale_size = 屏幕 × 150%`，而是“用更大的帧 + 线性缩放”：

| 预设 | 帧尺寸 | 帧率 | 垂直同步 |
|---|---|---|---|
| 省电 50% | 800×600 | 30 | 关 |
| 均衡 75% | 1024×768 | 60 | 开 |
| 高清 100% | 1280×1024 | 60 | 开 |
| 超采样 150% | 1280×1024 | 90 | 关 |
| 极致 200% | 1280×1024 | 120 | 关 |

150% / 200% 在 v1 里帧尺寸封顶 1280×1024（Profile 只认这三个尺寸），
区别只在帧率上限和垂直同步。**真正的 1600×1200 / 1920×1440 超采样帧是后续工作**，
要改 `Profile.cpp:68` 的校验 + `SetGameSize` 的显存 / 性能测试，不要在 v1 里硬塞。

X Fold 6 内屏 2504×2312：推荐先用“高清 100%”，稳 60 帧再试“超采样 150%”。
如果 1280×1024 下还掉帧，退回“均衡 75%”。

## 文件清单

```
android/app/src/main/java/org/openaok/game/
  GraphicsSettings.java          # 预设、SharedPreferences、graphics.cfg 写盘、Intent extra 常量
  GraphicsSettingsActivity.java  # 启动器画质页（纯代码 UI，和 CopyActivity 一个风格）
  ThorBridge.java                # 基于 thor-aok main d82f238 的完整文件 + setShowFps/setShowPerf/setFpsCap
android/app/src/main/res/values/graphics_strings.xml
android/app/src/main/res/values-zh/graphics_strings.xml
src/thor/
  GraphicsState.h                # 原子全局：fpsCap / showFps / showPerf / renderScale，+ LoadGraphicsConfig()
  GraphicsState.cpp              # graphics.cfg 解析 + JNI 绑定
src/main.cpp.patch               # main.cpp 改动：启动时读 graphics.cfg，HoldFrame 用可变上限
src/rendering/
  UIRenderer.h.patch             # DrawFPS 新签名（兼容旧调用，加一个重载）
  UIRenderer.cpp.patch           # DrawFPS 改左上角面板
  Renderer.cpp.patch             # Render() 里 show_fps 改读 GraphicsState（运行时开关生效）
docs/
  INSTALL.md                     # 合进 thor-aok 的步骤 + 回滚 + 真机验收
```

## 怎么合进 thor-aok（概要，详见 docs/INSTALL.md）

1. 把 `android/.../GraphicsSettings.java`、`GraphicsSettingsActivity.java` 拷进
   `flyfigo/thor-aok/android/app/src/main/java/org/openaok/game/`。
2. `ThorBridge.java` 用本仓库的版本替换（只加了 3 个 native 方法 + 安全包装，原有方法没动）。
3. `src/thor/GraphicsState.h/.cpp` 拷进 `src/thor/`，加进 `android/app/jni/CMakeLists.txt` 的源文件列表。
4. 按 `src/main.cpp.patch`、`src/rendering/*.patch` 打补丁（都是小改动，见补丁头注释）。
5. `AndroidManifest.xml` 里注册 `GraphicsSettingsActivity`，`CopyActivity` 加一个“画质设置”按钮（补丁里给了位置）。
6. 编译、跑一局，看左上角 FPS 面板，再按 INSTALL.md 的验收表走一遍。

## 不做的事（v1 明确不做）

- 不改 `ThorDeck.java`、不改 `XFoldHalfFold.java`、不改半折 3:2 分屏。
- 不做 DRS、不做 1600×1200 以上超采样帧、不做手机直导 HD 数据（那是 P2）。
- 不做联机、不做新游戏配置页（那是 P1，下一版）。
- 不复制 AoA 的 GDScript，不复制改包的 `core_guard` / 作者声明页。
