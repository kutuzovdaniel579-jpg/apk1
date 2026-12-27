package com.example.myapp;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

public class PlayActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Open Overlay FX and allow permissions", Toast.LENGTH_LONG).show();
        } else if (getIntent().getData() != null) {
            startForegroundService(new Intent(this, PlayService.class).setData(getIntent().getData()));
        }
        finish();
    }
}
