#pragma once
// P0-1 / P0-2: runtime graphics state shared between main(), the renderer
// and the Java launcher (via ThorBridge JNI in Thor.cpp).
//
// Original code for Thor AoK. The *idea* (presets + fps cap + FPS panel) is
// borrowed from Age of Android 1.2.0's Graphics (Domotix.co, GPL-3.0); the
// implementation here is Thor-native and does not copy that GDScript:
//  - Thor's frame is a fixed SDL texture, so "render scale" is a frame size
//    (800x600 / 1024x768 / 1280x1024, Profile.cpp), not Godot's
//    content_scale_size. 150%/200% share the 1280x1024 frame in v1.
//  - The fps cap replaces the hardcoded kFpsCap in main.cpp's HoldFrame.
//  - show_fps / show_perf are read by Renderer::Render each frame, so a
//    runtime toggle takes effect without restarting the game. Frame size and
//    vsync do NOT: the SDL renderer is created once in Window::Init.
#include <atomic>
#include <string>

namespace Thor {

// Set at startup from graphics.cfg (see LoadGraphicsConfig), and at runtime
// from Java through ThorBridge.setFpsCap / setShowFps / setShowPerf.
void SetFpsCap(int cap);          // 0 = unlimited (engine still caps at 120)
int FpsCap();                     // current cap, 0 = unlimited
void SetShowFps(bool on);
bool ShowFps();
void SetShowPerf(bool on);
bool ShowPerf();

// Render scale in percent, for display only (50/75/100/150/200). The frame
// size itself is what the engine uses; this is what the FPS panel shows.
void SetRenderScale(int pct);
int RenderScale();

// Reads <dir>/graphics.cfg (key=value, see GraphicsSettings.java). Missing
// file or bad values leave the defaults untouched. Call before Window::Init,
// with dir = the game folder (on Android: <internal storage>/game).
// Returns the frame size the cfg asks for, or {0,0} for "use Profile".
struct FrameSize { int w = 0; int h = 0; };
FrameSize LoadGraphicsConfig(const std::string& dir, bool& vsyncOut);

} // namespace Thor
