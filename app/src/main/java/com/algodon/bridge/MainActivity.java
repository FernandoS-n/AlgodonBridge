package com.algodon.bridge;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = (int)(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(p,p,p,p);
        scroll.addView(layout); setContentView(scroll);
        TextView title = new TextView(this); title.setTextSize(25);
        title.setText("Algodón Bridge · 0.2"); layout.addView(title);
        TextView summary = new TextView(this);
        summary.setText("Acceso rápido a ChatGPT. Sin accesibilidad, micrófono, lectura de pantalla ni servicio en segundo plano. La voz se gestiona exclusivamente en la app de ChatGPT.\n");
        layout.addView(summary);
        EditText url = new EditText(this);
        url.setSingleLine(true); url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("Enlace de tu Dot (opcional)");
        url.setText(BridgeLauncher.savedLink(this)); layout.addView(url);
        Button save = new Button(this); save.setText("Guardar enlace"); layout.addView(save);
        save.setOnClickListener(v -> {
            String value = url.getText().toString().trim();
            if (!value.isEmpty() && !BridgeLauncher.isAllowedLink(value)) {
                url.setError("Usa un enlace HTTPS a chatgpt.com/dots o /c"); return;
            }
            getSharedPreferences("bridge", MODE_PRIVATE).edit().putString("dot_url", value).apply();
            Toast.makeText(this, "Enlace guardado solo en este dispositivo", Toast.LENGTH_SHORT).show();
        });
        Button open = new Button(this); open.setText("Abrir Algodón / ChatGPT"); layout.addView(open);
        open.setOnClickListener(v -> BridgeLauncher.open(this));
        TextView instructions = new TextView(this);
        instructions.setText("\nLentes Bluetooth: primero empareja los lentes. Si tienen un botón que solicita el asistente del teléfono, puedes probar Bridge como asistente digital predeterminado. Los botones de reproducir/pausar no se interceptan. La disponibilidad depende de Android y del accesorio.");
        layout.addView(instructions);
        Button assist = new Button(this); assist.setText("Configurar asistente digital"); layout.addView(assist);
        assist.setOnClickListener(v -> configureAssistant());
        TextView quick = new TextView(this);
        quick.setText("\nAcceso alternativo: edita los ajustes rápidos y añade «Abrir Algodón». Android pedirá desbloquear el teléfono cuando haga falta. No se inicia una llamada de voz automáticamente; abre la conversación e inicia la voz desde ChatGPT. Puedes cambiar de asistente nuevamente en los ajustes del sistema.");
        layout.addView(quick);
    }
    private void configureAssistant() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager manager = getSystemService(RoleManager.class);
            if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                if (manager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                    Toast.makeText(this, "Bridge ya es el asistente predeterminado", Toast.LENGTH_SHORT).show(); return;
                }
                try { startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT), 23); return; }
                catch (RuntimeException ignored) { /* use normal system settings */ }
            }
        }
        try { startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)); }
        catch (RuntimeException ex) { Toast.makeText(this, "Busca Asistente digital en Ajustes de Android", Toast.LENGTH_LONG).show(); }
    }
}
