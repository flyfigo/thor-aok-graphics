package org.openaok.game;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * P0-1 launcher page: graphics presets + fps cap + vsync + FPS/perf toggles.
 * Pure-code UI, same style as CopyActivity (no XML layout to keep the diff
 * small). DRS is shown as "not implemented in v1" on purpose -- see
 * GraphicsSettings.java; do not wire it to anything.
 *
 * Frame size and vsync apply on the NEXT launch. Fps cap / FPS panel apply
 * at once through ThorBridge (and are also written to graphics.cfg, so a
 * cold start agrees with the launcher).
 */
public class GraphicsSettingsActivity extends Activity {
    private LinearLayout layout;
    private TextView status;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(96, 24, 96, 24);
        layout.setBackgroundColor(Color.rgb(12, 14, 18));
        setContentView(layout);

        TextView title = new TextView(this);
        title.setText("画质设置");
        title.setTextColor(Color.rgb(255, 200, 90));
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        status = new TextView(this);
        status.setTextColor(Color.rgb(245, 220, 150));
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 12, 0, 12);
        layout.addView(status);

        addSection("画质预设（一键切换）");
        for (int i = 0; i < GraphicsSettings.PRESETS.length; i++) {
            final int idx = i;
            GraphicsSettings.Preset p = GraphicsSettings.PRESETS[i];
            String label = p.name + "  ·  " + p.frameWidth + "×" + p.frameHeight
                    + "  ·  " + (p.fpsCap == 0 ? "不限" : p.fpsCap + " FPS")
                    + (p.vsync ? "  ·  垂直同步开" : "");
            addButton(label, idx == GraphicsSettings.loadPreset(this), () -> {
                GraphicsSettings.applyPreset(this, idx);
                refreshStatus();
            });
        }

        addSection("帧率上限");
        for (int i = 0; i < GraphicsSettings.FPS_CAPS.length; i++) {
            final int cap = GraphicsSettings.FPS_CAPS[i];
            addButton(GraphicsSettings.FPS_LABELS[i] + " FPS",
                    cap == GraphicsSettings.loadFpsCap(this), () -> {
                        GraphicsSettings.saveFpsCap(this, cap);
                        ThorBridge.setFpsCap(cap);
                        refreshStatus();
                    });
        }

        addSection("垂直同步（下次启动生效）");
        addButton("垂直同步：开", GraphicsSettings.loadVsync(this),
                () -> { GraphicsSettings.saveVsync(this, true); refreshStatus(); });
        addButton("垂直同步：关", !GraphicsSettings.loadVsync(this),
                () -> { GraphicsSettings.saveVsync(this, false); refreshStatus(); });

        addSection("性能面板");
        addButton("FPS 面板：开", GraphicsSettings.loadShowFps(this),
                () -> { GraphicsSettings.saveShowFps(this, true); refreshStatus(); });
        addButton("FPS 面板：关", !GraphicsSettings.loadShowFps(this),
                () -> { GraphicsSettings.saveShowFps(this, false); refreshStatus(); });
        addButton("性能日志（logcat --perf）：开", GraphicsSettings.loadShowPerf(this),
                () -> { GraphicsSettings.saveShowPerf(this, true); refreshStatus(); });
        addButton("性能日志（logcat --perf）：关", !GraphicsSettings.loadShowPerf(this),
                () -> { GraphicsSettings.saveShowPerf(this, false); refreshStatus(); });

        TextView note = new TextView(this);
        note.setText("自适应分辨率（DRS）：v1 未实现，Thor 的帧是固定尺寸纹理，\n"
                + "要重建帧纹理才能做，见 README。\n帧尺寸和垂直同步改完要重进游戏才生效。");
        note.setTextColor(Color.rgb(170, 165, 150));
        note.setTextSize(13);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, 16, 0, 8);
        layout.addView(note);

        Button back = new Button(this);
        back.setText("返回");
        back.setOnClickListener(v -> finish());
        layout.addView(back);
        refreshStatus();
    }

    // Only the status line is refreshed in place. The ●/○ selection on the
    // buttons is painted at creation time from loadPreset()/loadFpsCap()/etc.;
    // reopening this activity (cheap, from CopyActivity) repaints it. That is
    // deliberate in v1: rebuilding the whole button list on every tap would
    // lose scroll position and is not worth it for a 5-preset page.
    private void refreshStatus() {
        GraphicsSettings.Preset p = GraphicsSettings.loadPresetObject(this);
        status.setText("当前：" + p.name + "  ·  " + p.frameWidth + "×" + p.frameHeight
                + "  ·  " + GraphicsSettings.loadFpsCap(this) + " FPS"
                + "  ·  垂直同步" + (GraphicsSettings.loadVsync(this) ? "开" : "关")
                + "  ·  FPS 面板" + (GraphicsSettings.loadShowFps(this) ? "开" : "关"));
    }

    private void addSection(String text) {
        TextView s = new TextView(this);
        s.setText(text);
        s.setTextColor(Color.rgb(200, 185, 140));
        s.setTextSize(16);
        s.setPadding(0, 18, 0, 6);
        layout.addView(s);
    }

    private void addButton(String text, boolean selected, Runnable onClick) {
        Button b = new Button(this);
        b.setText((selected ? "● " : "○ ") + text);
        b.setOnClickListener(v -> onClick.run());
        layout.addView(b);
    }
}
