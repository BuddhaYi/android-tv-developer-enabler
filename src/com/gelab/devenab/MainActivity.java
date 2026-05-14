package com.gelab.devenab;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Attempts to open the hidden Developer Options settings activity
 * on Samsung TVs where the UI entry point is removed.
 *
 * Tries multiple known Intent paths for different Android/Tizen versions.
 */
public class MainActivity extends Activity {

    private TextView logView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        TextView title = new TextView(this);
        title.setText("GELab Dev Enabler");
        title.setTextSize(28);
        layout.addView(title);

        // Button 1: Standard Developer Options Intent
        addButton(layout, "1. 打开开发者选项", () -> {
            tryLaunch("ACTION_APPLICATION_DEVELOPMENT_SETTINGS",
                new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
        });

        // Button 2: Direct component name
        addButton(layout, "2. 直接启动 DevelopmentSettings", () -> {
            Intent intent = new Intent();
            intent.setClassName("com.android.settings",
                "com.android.settings.DevelopmentSettings");
            tryLaunch("DevelopmentSettings", intent);
        });

        // Button 3: Samsung-specific development settings
        addButton(layout, "3. Samsung DevelopmentSettings", () -> {
            Intent intent = new Intent();
            intent.setClassName("com.android.settings",
                "com.android.settings.development.DevelopmentSettingsActivity");
            tryLaunch("Samsung DevelopmentSettingsActivity", intent);
        });

        // Button 4: Sub-settings development
        addButton(layout, "4. SubSettings Development", () -> {
            Intent intent = new Intent();
            intent.setClassName("com.android.settings",
                "com.android.settings.SubSettings");
            intent.putExtra(":android:show_fragment",
                "com.android.settings.development.DevelopmentSettingsDashboardFragment");
            tryLaunch("SubSettings+Fragment", intent);
        });

        // Button 5: About phone (to click build number)
        addButton(layout, "5. 打开关于手机/设备", () -> {
            tryLaunch("ACTION_DEVICE_INFO_SETTINGS",
                new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS));
        });

        // Button 6: Try enabling ADB directly via Settings.Global
        addButton(layout, "6. 直接开启 ADB (需要权限)", () -> {
            try {
                Settings.Global.putInt(getContentResolver(),
                    Settings.Global.ADB_ENABLED, 1);
                log("ADB_ENABLED set to 1 — SUCCESS!");

                // Also try development settings enabled
                Settings.Global.putInt(getContentResolver(),
                    "development_settings_enabled", 1);
                log("development_settings_enabled set to 1");
            } catch (SecurityException e) {
                log("SecurityException: " + e.getMessage());
                log("需要 WRITE_SECURE_SETTINGS 权限");
            } catch (Exception e) {
                log("Error: " + e.getMessage());
            }
        });

        // Button 7: Try shell command
        addButton(layout, "7. Shell 命令开启 ADB", () -> {
            try {
                execCmd("setprop service.adb.tcp.port 5555");
                execCmd("stop adbd");
                execCmd("start adbd");
                execCmd("settings put global adb_enabled 1");
                execCmd("settings put global development_settings_enabled 1");
            } catch (Exception e) {
                log("Shell error: " + e.getMessage());
            }
        });

        // Button 8: Open all settings
        addButton(layout, "8. 打开系统设置", () -> {
            tryLaunch("ACTION_SETTINGS",
                new Intent(Settings.ACTION_SETTINGS));
        });

        // Button 9: Open wireless settings (might show ADB option on some ROMs)
        addButton(layout, "9. 无线和网络设置", () -> {
            tryLaunch("ACTION_WIRELESS_SETTINGS",
                new Intent(Settings.ACTION_WIRELESS_SETTINGS));
        });

        // Log area
        logView = new TextView(this);
        logView.setTextSize(14);
        logView.setPadding(0, 20, 0, 0);
        layout.addView(logView);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);

        log("Ready. 逐个尝试按钮。");
    }

    private void addButton(LinearLayout layout, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(18);
        btn.setOnClickListener(v -> action.run());
        layout.addView(btn);
    }

    private void tryLaunch(String name, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            log(name + " → 启动成功!");
        } catch (Exception e) {
            log(name + " → 失败: " + e.getMessage());
        }
    }

    private void execCmd(String cmd) {
        try {
            log("$ " + cmd);
            Process p = Runtime.getRuntime().exec(new String[]{"sh", "-c", cmd});
            p.waitFor();
            java.io.InputStream is = p.getInputStream();
            byte[] buf = new byte[1024];
            int len = is.read(buf);
            if (len > 0) log("  stdout: " + new String(buf, 0, len));

            is = p.getErrorStream();
            len = is.read(buf);
            if (len > 0) log("  stderr: " + new String(buf, 0, len));

            log("  exit: " + p.exitValue());
        } catch (Exception e) {
            log("  exec error: " + e.getMessage());
        }
    }

    private void log(String msg) {
        if (logView != null) {
            logView.setText(logView.getText() + "\n" + msg);
        }
    }
}
