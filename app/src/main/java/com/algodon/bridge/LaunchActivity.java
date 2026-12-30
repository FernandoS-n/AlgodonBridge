package com.algodon.bridge;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;
import android.widget.Toast;

public class LaunchActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        // Never read assist intent extras or any screen context. No microphone or background capture.
        KeyguardManager manager = getSystemService(KeyguardManager.class);
        if (manager != null && manager.isDeviceLocked()) {
            Toast.makeText(this, "Desbloquea el teléfono y vuelve a solicitar Algodón", Toast.LENGTH_LONG).show();
            finish(); return;
        }
        BridgeLauncher.open(this);
        finish();
    }
}
