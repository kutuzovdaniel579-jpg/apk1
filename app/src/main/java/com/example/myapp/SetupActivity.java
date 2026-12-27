package com.example.myapp;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;

public class SetupActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 48, 48, 48);
        add(box, "1. Allow display over other apps", () ->
            open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        add(box, "2. Allow file access", () -> {
            if (Build.VERSION.SDK_INT >= 30) open(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
            else requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, 1);
        });
        setContentView(box);
    }

    private void add(LinearLayout box, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void open(String screen) {
        startActivity(new Intent(screen, Uri.parse("package:" + getPackageName())));
    }
}
