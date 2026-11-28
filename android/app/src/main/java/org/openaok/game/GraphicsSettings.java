package org.openaok.game;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/**
 * P0-1: Thor AoK graphics settings, launcher side.
 *
 * Idea borrowed from Age of Android 1.2.0's Graphics presets (Domotix.co,
 * GPL-3.0) and the Ao2Mobile mod's expanded preset list -- but this file is
 * original code for Thor AoK, written against Thor's own engine:
 *
 * Thor does NOT render like Godot. Its frame is a fixed-size SDL texture
 * (Window::SetGameSize, one of 800x600 / 1024x768 / 1280x1024, see
 * Profile.cpp), scaled to the screen in Window::Present(). So a preset here
 * maps to a frame size + fps cap + vsync, not to Godot's content_scale_size.
 * "150% / 200%" in v1 share the 1280x1024 frame; the difference is fps cap
 * and vsync. True supersampled frames above 1280x1024 need Profile.cpp's
 * validation changed first -- see README.md, do not fake it here.
 *
 * Storage, two places on purpose:
 *  1. SharedPreferences "thor_graphics" -- the launcher UI reads/writes this.
 *  2. graphics.cfg next to the game data (getFilesDir()/game/graphics.cfg)
 *     -- the native engine reads this at startup in main(), before
 *     Window::Init, because Android's SDL main gets no argv. Format is
 *     plain key=value, one per line, so it can be read without a JSON lib.
 * Frame size and vsync only take effect on the NEXT launch (the SDL renderer
 * is created once in Window::Init). Fps cap / FPS panel are read through
 * ThorBridge / GraphicsState and can change at runtime.
 */
public final class GraphicsSettings {
    private GraphicsSettings() {}

    public static final String PREFS = "thor_graphics";

    // Intent extras, for CopyActivity -> GameActivity, same values as the cfg.
    public static final String EXTRA_RENDER_SCALE = "thor_graphics_render_scale";
    public static final String EXTRA_FPS_CAP = "thor_graphics_fps_cap";
    public static final String EXTRA_VSYNC = "thor_graphics_vsync";
    public static final String EXTRA_SHOW_FPS = "thor_graphics_show_fps";
    public static final String EXTRA_SHOW_PERF = "thor_graphics_show_perf";

    // Keys in SharedPreferences and in graphics.cfg (keep them identical).
    public static final String KEY_PRESET = "preset";
    public static final String KEY_RENDER_SCALE = "render_scale";
    public static final String KEY_FPS_CAP = "fps_cap";
    public static final String KEY_VSYNC = "vsync";
    public static final String KEY_SHOW_FPS = "show_fps";
    public static final String KEY_SHOW_PERF = "show_perf";
    public static final String KEY_DRS = "drs";

    /** Presets, in the same order as the launcher UI. */
    public static final class Preset {
        public final String name;
        public final int renderScale; // 50 / 75 / 100 / 150 / 200, percent
        public final int frameWidth, frameHeight; // Thor frame, see note above
        public final int fpsCap;      // 0 = unlimited (still capped at 120 by the engine)
        public final boolean vsync;

        Preset(String name, int renderScale, int w, int h, int fpsCap, boolean vsync) {
            this.name = name;
            this.renderScale = renderScale;
            this.frameWidth = w;
            this.frameHeight = h;
            this.fpsCap = fpsCap;
            this.vsync = vsync;
        }
    }

    public static final Preset[] PRESETS = {
        new Preset("省电 50%",  50,  800,  600, 30, false),
        new Preset("均衡 75%",  75, 1024,  768, 60, true),
        new Preset("高清 100%", 100, 1280, 1024, 60, true),
        new Preset("超采样 150%", 150, 1280, 1024, 90, false),
        new Preset("极致 200%", 200, 1280, 1024, 120, false),
    };

    public static final int[] FPS_CAPS = {30, 45, 60, 90, 120, 0};
    public static final String[] FPS_LABELS = {"30", "45", "60", "90", "120", "不限"};

    public static final int DEFAULT_PRESET = 2; // 高清 100%
    public static final int DEFAULT_FPS_CAP = 60;

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int loadPreset(Context ctx) {
        int p = prefs(ctx).getInt(KEY_PRESET, DEFAULT_PRESET);
        return (p >= 0 && p < PRESETS.length) ? p : DEFAULT_PRESET;
    }

    public static Preset loadPresetObject(Context ctx) {
        return PRESETS[loadPreset(ctx)];
    }

    public static int loadFpsCap(Context ctx) {
        return prefs(ctx).getInt(KEY_FPS_CAP, DEFAULT_FPS_CAP);
    }

    public static boolean loadVsync(Context ctx) {
        return prefs(ctx).getBoolean(KEY_VSYNC, true);
    }

    public static boolean loadShowFps(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SHOW_FPS, false);
    }

    public static boolean loadShowPerf(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SHOW_PERF, false);
    }

    /** DRS is stored but NOT implemented in v1. Keep it off and say so in UI. */
    public static boolean loadDrs(Context ctx) {
        return prefs(ctx).getBoolean(KEY_DRS, false);
    }

    public static void applyPreset(Context ctx, int presetIndex) {
        if (presetIndex < 0 || presetIndex >= PRESETS.length) return;
        Preset p = PRESETS[presetIndex];
        prefs(ctx).edit()
                .putInt(KEY_PRESET, presetIndex)
                .putInt(KEY_RENDER_SCALE, p.renderScale)
                .putInt(KEY_FPS_CAP, p.fpsCap)
                .putBoolean(KEY_VSYNC, p.vsync)
                .apply();
        writeConfigFile(ctx);
    }

    public static void saveFpsCap(Context ctx, int fpsCap) {
        prefs(ctx).edit().putInt(KEY_FPS_CAP, fpsCap).apply();
        writeConfigFile(ctx);
    }

    public static void saveVsync(Context ctx, boolean vsync) {
        prefs(ctx).edit().putBoolean(KEY_VSYNC, vsync).apply();
        writeConfigFile(ctx);
    }

    public static void saveShowFps(Context ctx, boolean show) {
        prefs(ctx).edit().putBoolean(KEY_SHOW_FPS, show).apply();
        writeConfigFile(ctx);
        ThorBridge.setShowFps(show);
    }

    public static void saveShowPerf(Context ctx, boolean show) {
        prefs(ctx).edit().putBoolean(KEY_SHOW_PERF, show).apply();
        writeConfigFile(ctx);
        ThorBridge.setShowPerf(show);
    }

    /** Attach the current settings to the GameActivity intent. */
    public static void putExtras(Context ctx, Intent intent) {
        Preset p = loadPresetObject(ctx);
        intent.putExtra(EXTRA_RENDER_SCALE, p.renderScale);
        intent.putExtra(EXTRA_FPS_CAP, loadFpsCap(ctx));
        intent.putExtra(EXTRA_VSYNC, loadVsync(ctx));
        intent.putExtra(EXTRA_SHOW_FPS, loadShowFps(ctx));
        intent.putExtra(EXTRA_SHOW_PERF, loadShowPerf(ctx));
    }

    /** graphics.cfg, read by native main() before Window::Init. */
    public static File configFile(Context ctx) {
        return new File(new File(ctx.getFilesDir(), "game"), "graphics.cfg");
    }

    public static void writeConfigFile(Context ctx) {
        Preset p = loadPresetObject(ctx);
        File f = configFile(ctx);
        // The game folder may not exist yet on first launch; that is fine,
        // the engine falls back to its defaults when the file is absent.
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileWriter w = new FileWriter(f, false)) {
            w.write("# Thor AoK graphics.cfg -- written by the launcher, read by native main()\n");
            w.write("# Frame size and vsync apply on next launch; fps cap / FPS panel can change at runtime.\n");
            w.write(KEY_RENDER_SCALE + "=" + p.renderScale + "\n");
            w.write("frame_width=" + p.frameWidth + "\n");
            w.write("frame_height=" + p.frameHeight + "\n");
            w.write(KEY_FPS_CAP + "=" + loadFpsCap(ctx) + "\n");
            w.write(KEY_VSYNC + "=" + (loadVsync(ctx) ? 1 : 0) + "\n");
            w.write(KEY_SHOW_FPS + "=" + (loadShowFps(ctx) ? 1 : 0) + "\n");
            w.write(KEY_SHOW_PERF + "=" + (loadShowPerf(ctx) ? 1 : 0) + "\n");
            w.write(KEY_DRS + "=0\n"); // v1: not implemented, always 0
        } catch (IOException ignored) {
            // No storage yet: the engine uses its defaults.
        }
    }
}
