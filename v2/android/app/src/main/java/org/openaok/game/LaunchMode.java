package org.openaok.game;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/**
 * P0-3: launcher entry mode (Continue / New Game / Load Game).
 *
 * The engine already has all three: the main menu's single-player submenu
 * has New Game (Setup::OpenSingle) and Load (SavedGames file list, greyed
 * out when there are no saves, Screens.cpp:899), and the command line has
 * --load &lt;path&gt; (main.cpp ParseFlags). The launcher only ever offered
 * "Play". This file is the launcher side of the wiring; the native side is
 * src/thor/LaunchMode.h/.cpp + src/main.cpp.patch (v2).
 *
 * How a mode reaches the engine: Android's SDL main gets no argv, so the
 * launcher writes launch.cfg next to graphics.cfg (getFilesDir()/game/),
 * and native main() reads it before the menus open:
 *   mode=continue -> latest .gam in the save folder, loaded directly
 *   mode=new      -> the GameSetup screen (launch.menu="setup")
 *   mode=load     -> the SavedGames file list (launch.menu="saved")
 *
 * Save-folder location: the engine finds saves with SDL_GetPrefPath
 * ("OpenAoK", "SaveGame") on Android, which lives under the app's files
 * dir, but the exact sub-path is SDL's, not ours. So Java does NOT guess
 * one path: it walks the files dir (depth 3) looking for *.gam / *.mgl
 * files, and reports the newest. The native side is the source of truth
 * for loading; Java only decides whether "Continue" is bright or grey.
 */
public final class LaunchMode {
    private LaunchMode() {}

    public static final String MODE_CONTINUE = "continue";
    public static final String MODE_NEW = "new";
    public static final String MODE_LOAD = "load";

    /** The newest save found, or null when there is none. */
    public static File latestSave(Context ctx) {
        File[] found = new File[1];
        long[] newest = new long[1];
        walk(ctx.getFilesDir(), 0, found, newest);
        File ext = ctx.getExternalFilesDir(null);
        if (ext != null) walk(ext, 0, found, newest);
        return found[0];
    }

    private static void walk(File dir, int depth, File[] found, long[] newest) {
        if (dir == null || !dir.isDirectory() || depth > 3) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (f.isDirectory()) {
                walk(f, depth + 1, found, newest);
            } else if (f.isFile()) {
                String n = f.getName().toLowerCase();
                if ((n.endsWith(".gam") || n.endsWith(".mgl")) && f.lastModified() > newest[0]) {
                    newest[0] = f.lastModified();
                    found[0] = f;
                }
            }
        }
    }

    /** launch.cfg, read by native main() before the menus open. */
    public static File configFile(Context ctx) {
        return new File(new File(ctx.getFilesDir(), "game"), "launch.cfg");
    }

    public static void writeMode(Context ctx, String mode) {
        File f = configFile(ctx);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileWriter w = new FileWriter(f, false)) {
            w.write("# Thor/OpenAoK launch.cfg -- written by the launcher, read by native main()\n");
            w.write("mode=" + mode + "\n");
            File save = latestSave(ctx);
            if (save != null) w.write("# latest save: " + save.getName() + "\n");
        } catch (IOException ignored) {
            // No storage yet: the engine opens the main menu as before.
        }
    }
}
