# 合进 thor-aok 的步骤（v1）

基准：`flyfigo/thor-aok` main `d82f238`。先在分支上做，不要直接推 main。

```bash
git checkout -b graphics-settings-v1
```

## 1. 拷文件

```bash
# Java（新文件）
cp android/app/src/main/java/org/openaok/game/GraphicsSettings.java \
   android/app/src/main/java/org/openaok/game/GraphicsSettingsActivity.java \
   <thor-aok>/android/app/src/main/java/org/openaok/game/
# ThorBridge 用本仓库的版本替换（只加了 3 个 native 方法）
cp android/app/src/main/java/org/openaok/game/ThorBridge.java \
   <thor-aok>/android/app/src/main/java/org/openaok/game/ThorBridge.java
# Native（新文件）
cp src/thor/GraphicsState.h src/thor/GraphicsState.cpp <thor-aok>/src/thor/
# 文案
cp android/app/src/main/res/values/graphics_strings.xml \
   <thor-aok>/android/app/src/main/res/values/
cp android/app/src/main/res/values-zh/graphics_strings.xml \
   <thor-aok>/android/app/src/main/res/values-zh/
```

`android/app/jni/CMakeLists.txt` 里把 `src/thor/GraphicsState.cpp` 加进源文件列表，
和 `Thor.cpp` 放一起。

## 2. 打补丁

```bash
git apply src/main.cpp.patch
git apply src/rendering/UIRenderer.h.patch
git apply src/rendering/UIRenderer.cpp.patch
git apply src/rendering/Renderer.cpp.patch
```

如果补丁打不上（main 上游变了），按补丁头注释手工改，改动点只有三处：
`HoldFrame` 用可变上限、`main()` 启动时读 `graphics.cfg`、`Renderer::Render` 里
`show_fps` 改读 `Thor::ShowFps()`。

## 3. 注册 Activity + 启动器入口

`AndroidManifest.xml` 的 `<application>` 里加：

```xml
<activity
    android:name=".GraphicsSettingsActivity"
    android:exported="false"
    android:screenOrientation="sensorLandscape"
    android:configChanges="layoutDirection|locale|orientation|uiMode|screenLayout|screenSize|smallestScreenSize|keyboard|keyboardHidden|navigation" />
```

`CopyActivity.java` 的 `build()` 里，在“开始游戏”按钮旁加一个“画质设置”按钮：

```java
Button graphics = new Button(this);
graphics.setText(getString(R.string.graphics_settings));
graphics.setOnClickListener(v -> startActivity(
    new Intent(this, GraphicsSettingsActivity.class)));
layout.addView(graphics);
```

`GameActivity.java` 的 `play()` / 启动处（`CopyActivity.play()` 里调 `GameActivity` 的地方）
加一行，让设置跟进游戏：

```java
GraphicsSettings.putExtras(this, intent); // 在 startActivity(intent) 之前
```

`GraphicsSettings.writeConfigFile()` 在每次改设置时已经写了 `graphics.cfg`，
所以即使 Intent extra 丢了，下次启动 native 也能读到同一份设置。

## 4. 编译

按你原来编 Thor 的流程编（JDK 21 + Android SDK 36 + NDK + CMake）。
本仓库**没有**提供 APK，也没有替你编译——按 2026-11-28 的约定，编译由你自己做。

先编桌面版过一遍 `main.cpp` 的改动也行：`graphics.cfg` 放运行目录，
`--fps` 和 `--perf` 仍可用，启动器那套只在 Android 上走。

## 5. 真机验收（X Fold 6 内屏）

1. 进启动器 → 画质设置 → 选“高清 100%”，返回，开始游戏：左上角没有 FPS 面板（默认关）。
2. 退出，画质设置 → FPS 面板开 → 开始游戏：左上角出现 `60 FPS  16 ms / worst 0 ms  100%`，
   颜色绿色；帧率掉到 30 以下变黄，30 以下变红。
3. 画质设置 → 帧率上限改 30：进游戏看 FPS 面板稳定在 30 左右。
4. 画质设置 → 预设改“省电 50%”：重进游戏，画面变糊、帧变大（800×600 帧放大），FPS 上来。
5. 画质设置 → 预设改“超采样 150%”：重进游戏，帧是 1280×1024（v1 封顶），
   和“高清 100%”同帧尺寸，区别只在帧率上限 90 + 垂直同步关——**这是符合预期的**，
   不是 bug。真超采样帧要等后续版本。
6. 垂直同步改关 → 重进游戏：画面撕裂可能出现，但帧率上限放宽；改回开 → 恢复。

## 6. 回滚

- 只删 `GraphicsSettings*` 两个 Java 文件 + `GraphicsState.*`，把
  `ThorBridge.java`、`main.cpp`、`UIRenderer.*`、`Renderer.cpp` 用 `git checkout` 恢复，
  再把 `AndroidManifest.xml` 里那一行删掉，就回到 v1 之前。
- 用户数据不受影响：`SharedPreferences thor_graphics` 和 `graphics.cfg`
  留着也行，下次装回 v1 还能接着用。

## 7. 已知限制（写进发布说明，别藏着）

- DRS 未实现，UI 上写明了。
- 150% / 200% 在 v1 里不是真超采样，帧封顶 1280×1024。
- 帧尺寸和垂直同步要重进游戏才生效，帧率上限和 FPS 面板可以运行时改。
- `Renderer.cpp.patch` 里 `worst ms` 目前传 0，等 `main.cpp` 的 1 秒窗口
  统计出最差帧再接上，不要编一个假数。
