// P0-1 / P0-2 implementation. See GraphicsState.h for the design note.
#include "GraphicsState.h"

#include <algorithm>
#include <fstream>
#include <jni.h>
#include <string>

namespace Thor {
namespace {
std::atomic<int> g_fps_cap{60};
std::atomic<bool> g_show_fps{false};
std::atomic<bool> g_show_perf{false};
std::atomic<int> g_render_scale{100};
} // namespace

void SetFpsCap(int cap) {
    if (cap < 0) cap = 0;
    if (cap > 120) cap = 120; // engine ceiling, same as the old kFpsCap
    g_fps_cap.store(cap, std::memory_order_relaxed);
}
int FpsCap() { return g_fps_cap.load(std::memory_order_relaxed); }
void SetShowFps(bool on) { g_show_fps.store(on, std::memory_order_relaxed); }
bool ShowFps() { return g_show_fps.load(std::memory_order_relaxed); }
void SetShowPerf(bool on) { g_show_perf.store(on, std::memory_order_relaxed); }
bool ShowPerf() { return g_show_perf.load(std::memory_order_relaxed); }
void SetRenderScale(int pct) {
    if (pct < 50) pct = 50;
    if (pct > 200) pct = 200;
    g_render_scale.store(pct, std::memory_order_relaxed);
}
int RenderScale() { return g_render_scale.load(std::memory_order_relaxed); }

static int ParseInt(const std::string& s, int fallback) {
    try {
        size_t used = 0;
        int v = std::stoi(s, &used);
        return used > 0 ? v : fallback;
    } catch (...) {
        return fallback;
    }
}

FrameSize LoadGraphicsConfig(const std::string& dir, bool& vsyncOut) {
    FrameSize out;
    std::ifstream in(dir + "/graphics.cfg");
    if (!in) return out;
    std::string line;
    while (std::getline(in, line)) {
        if (line.empty() || line[0] == '#') continue;
        const size_t eq = line.find('=');
        if (eq == std::string::npos) continue;
        const std::string key = line.substr(0, eq);
        const std::string val = line.substr(eq + 1);
        if (key == "render_scale") SetRenderScale(ParseInt(val, 100));
        else if (key == "frame_width") out.w = ParseInt(val, 0);
        else if (key == "frame_height") out.h = ParseInt(val, 0);
        else if (key == "fps_cap") SetFpsCap(ParseInt(val, 60));
        else if (key == "vsync") vsyncOut = ParseInt(val, 1) != 0;
        else if (key == "show_fps") SetShowFps(ParseInt(val, 0) != 0);
        else if (key == "show_perf") SetShowPerf(ParseInt(val, 0) != 0);
        // "drs" is read and ignored in v1: Thor has no dynamic resolution yet.
    }
    // Only the three Profile sizes are valid frames in v1.
    const bool ok = (out.w == 800 && out.h == 600) ||
                    (out.w == 1024 && out.h == 768) ||
                    (out.w == 1280 && out.h == 1024);
    if (!ok) { out.w = 0; out.h = 0; }
    return out;
}

} // namespace Thor

#ifdef __ANDROID__
// JNI for org.openaok.game.ThorBridge, same pattern as setDualScreen /
// setCover in Thor.cpp. Add these three declarations to ThorBridge.java
// (this repo ships a patched copy); the native methods are no-ops until
// the engine is running, because the atomics above are process-wide.
extern "C" {
JNIEXPORT void JNICALL Java_org_openaok_game_ThorBridge_setFpsCapNative(
    JNIEnv*, jclass, jint cap) {
    Thor::SetFpsCap(static_cast<int>(cap));
}
JNIEXPORT void JNICALL Java_org_openaok_game_ThorBridge_setShowFpsNative(
    JNIEnv*, jclass, jboolean on) {
    Thor::SetShowFps(on == JNI_TRUE);
}
JNIEXPORT void JNICALL Java_org_openaok_game_ThorBridge_setShowPerfNative(
    JNIEnv*, jclass, jboolean on) {
    Thor::SetShowPerf(on == JNI_TRUE);
}
} // extern "C"
#endif
