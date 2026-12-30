package com.algodon.bridge;

import android.app.Activity;
import android.app.KeyguardManager;
import android.os.Bundle;
import android.content.Intent;
import android.widget.Toast;

public class LaunchActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        // Record only the public intent action, not its extras or screen context.
        String action = getIntent().getAction();
        String source = Intent.ACTION_VOICE_COMMAND.equals(action) ? "Comando de voz Bluetooth / Android" : Intent.ACTION_ASSIST.equals(action) ? "Asistente del sistema" : "Acceso rápido";
        getSharedPreferences("bridge", MODE_PRIVATE).edit().putString("last_trigger", source).putLong("last_trigger_time", System.currentTimeMillis()).apply();
        KeyguardManager manager = getSystemService(KeyguardManager.class);
        if (manager != null && manager.isDeviceLocked()) {
            Toast.makeText(this, "Desbloquea el teléfono y vuelve a solicitar Algodón", Toast.LENGTH_LONG).show();
            finish(); return;
        }
        BridgeLauncher.open(this);
        finish();
    }
}
