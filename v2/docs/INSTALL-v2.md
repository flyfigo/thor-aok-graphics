# 合进 OpenAok-HD 的步骤（v2，含 v1）

基准：`flyfigo/OpenAok-HD` main `cd101a44`。先在分支上做，不要直接推 main。

```bash
git checkout -b graphics-v2
```

## 1. 拷文件

```bash
# Java（新文件 + 替换）
cp v2/android/app/src/main/java/org/openaok/game/*.java \
   android/app/src/main/java/org/openaok/game/
# Native（新文件）
cp v2/src/thor/*.h v2/src/thor/*.cpp src/thor/
# 文案
cp v2/android/app/src/main/res/values/graphics_strings.xml \
   android/app/src/main/res/values/
cp v2/android/app/src/main/res/values-zh/graphics_strings.xml \
   android/app/src/main/res/values-zh/
```

`CopyActivity.java` 是完整文件，直接替换 OpenAok-HD 版（只改了标题
一行以外的部分：三入口 + 画质设置入口）。`ThorBridge.java` 也是完整
文件，替换后只多了 3 个 native 方法。

CMake 不用改（glob 会自动收新 `.cpp`）。

## 2. 打补丁（对干净 OpenAok-HD，含 v1）

```bash
git apply v2/src/main.cpp.patch
git apply v2/src/screens/Setup.cpp.patch
git apply v2/src/hal/Touch.cpp.patch
git apply v2/src/core/InputManager.cpp.patch
git apply v2/src/rendering/*.patch
```

打之前在干净的 `cd101a44` 上用 `git apply --check` 验过，都能打上。
如果上游变了打不上，按补丁头注释手工改，改动点只有：`HoldFrame`
可变上限、`main()` 读 `graphics.cfg` / `launch.cfg`、菜单 `saved`、
`Setup` 的种子和地图说明、`Touch` 的点按和双击、`InputManager` 的
UI 遮挡、`Renderer` 的缩放上下限。

## 3. 注册 Activity

`AndroidManifest.xml` 里加（v1 的画质页，v2 没变）：

```xml
<activity
    android:name=".GraphicsSettingsActivity"
    android:exported="false"
    android:screenOrientation="sensorLandscape"
    android:configChanges="layoutDirection|locale|orientation|uiMode|screenLayout|screenSize|smallestScreenSize|keyboard|keyboardHidden|navigation" />
```

`CopyActivity` 里三入口和画质入口已经是代码里加好的，不用再改
`AndroidManifest` 以外的 Java。

## 4. 编译

按你原来编 OpenAok-HD 的流程编（JDK 21 + Android SDK 36 + NDK
28.2.13676358 + CMake 3.31.6）。本仓库不提供 APK，编译由你自己做。

## 5. 真机验收（X Fold 6 内屏）

P0-3：

1. 没存档时进启动器，“继续游戏”是灰的，点不了；“新游戏”“读取存档”能点。
2. “新游戏”进游戏内配置页；“读取存档”进存档列表（没存档时列表是空的）。
3. 打一局，保存退出，再进启动器，“继续游戏”亮了，上面显示存档名，
   点它直接进那局，不经过主菜单。

P1 配置页：

4. 新游戏配置页左下有“Seed: [ ] [Random]”，点输入框弹出键盘，输
   `12345`，开局；退出再开一局，同样输 `12345`，地图应该一样。
   点 Random，输入框里出现一个 5 位数。
5. 地图下拉选“Black Forest”，右下角出现“Black Forest 黑森林 —
   密林包围……”；如果中文显示不出来（方框 / 空白），只剩英文名，
   那就是 CJK 回退没生效，把截图发回来，不要硬说中文有了。

P1 相机：

6. 双指捏合能放大到明显比以前大（2.5 倍），缩到 0.35 倍，看小地图
   视口和裁剪有没有错。
7. 轻点一下选中单位，拖动一小段（14px 以内）还是点按，不会变成框选。
8. 快速点两下同一位置再拖，出现框选；放建筑时双击不套索。
9. 手指放在下方命令面板 / 上方资源条上双指拖动，地图不动；放在
   地图上拖动，地图跟着走。

## 6. 回滚

- 只删 `LaunchMode.java`、`GraphicsSettings*.java`、`GraphicsState.*`、
  `LaunchMode.*`，把 `CopyActivity.java`、`ThorBridge.java`、`main.cpp`、
  `Setup.cpp`、`Touch.cpp`、`InputManager.cpp`、`Renderer.*`、
  `UIRenderer.*` 用 `git checkout` 恢复，再把 `AndroidManifest.xml`
  里那一行删掉，就回到 v2 之前。
- 用户数据不受影响：`SharedPreferences thor_graphics`、`graphics.cfg`、
  `launch.cfg` 留着也行，下次装回还能接着用。

## 7. 已知限制（写进发布说明，别藏着）

- DRS 未实现，150% / 200% 在 v1 里不是真超采样，帧封顶 1280×1024。
- 帧尺寸和垂直同步要重进游戏才生效。
- FPS 面板 `worst ms` 目前传 0，等 `main.cpp` 的 1 秒窗口统计出
  最差帧再接上。
- 地图中文说明要真机验 CJK 渲染；种子输入框的系统键盘弹出也要
  真机验。
- 缩放 2.5 倍那端要真机验裁剪和小地图。
