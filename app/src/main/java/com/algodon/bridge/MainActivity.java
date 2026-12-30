package com.algodon.bridge;

import android.app.Activity;
import android.app.AlertDialog;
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
    private TextView assistantStatus;
    private TextView activationStatus;
    private TextView callStatus;
    private String roleResult = "";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = (int)(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(p,p,p,p);
        scroll.addView(layout); setContentView(scroll);
        TextView title = new TextView(this); title.setTextSize(25);
        title.setText("Algodón Bridge · 0.5 experimental"); layout.addView(title);
        TextView summary = new TextView(this);
        summary.setText("Acceso rápido a ChatGPT. La llamada experimental requiere consentimiento y acceso de accesibilidad a ChatGPT. Bridge no tiene permiso de micrófono ni Internet.\n");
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
        TextView callDisclosure = new TextView(this);
        callDisclosure.setText("\nLlamada experimental: tras tu pulsación o comando de asistente, Bridge puede leer las etiquetas del encabezado de ChatGPT durante hasta 12 segundos y pulsar un único botón de llamada solo si identifica Algodón. No guarda ni envía contenido, no graba audio, no actúa en otras apps ni desbloquea el teléfono.");
        layout.addView(callDisclosure);
        Button enableCall = new Button(this); enableCall.setText("Autorizar llamada experimental"); layout.addView(enableCall);
        enableCall.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Accesibilidad opcional")
            .setMessage("Android permite al servicio consultar contenido de pantalla. Bridge se limita a ChatGPT y a una acción iniciada por ti. Solo continúa si deseas autorizar esa automatización. Puedes revocarla en cualquier momento.")
            .setNegativeButton("No autorizar", (d,w) -> {})
            .setPositiveButton("Autorizar y abrir ajustes", (d,w) -> {
                getSharedPreferences("bridge",MODE_PRIVATE).edit().putBoolean("call_consent",true).apply();
                updateStatus();
                try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                catch (RuntimeException e) { Toast.makeText(this,"Abre Accesibilidad en Ajustes de Android",Toast.LENGTH_LONG).show(); }
            }).show());
        Button disableCall = new Button(this); disableCall.setText("Desactivar llamada experimental"); layout.addView(disableCall);
        disableCall.setOnClickListener(v -> { getSharedPreferences("bridge",MODE_PRIVATE).edit().putBoolean("call_consent",false).apply(); CallService.cancel(); updateStatus(); });
        callStatus=new TextView(this); layout.addView(callStatus);
        TextView instructions = new TextView(this);
        instructions.setText("\nLentes Bluetooth: primero empareja los lentes. Si tienen un botón que solicita el asistente del teléfono, puedes probar Bridge como asistente digital predeterminado. También admite el comando de voz estándar de auriculares Bluetooth. Los botones de reproducir/pausar no se interceptan. La disponibilidad depende de Android y del accesorio.");
        layout.addView(instructions);
        assistantStatus = new TextView(this); assistantStatus.setTextSize(15); layout.addView(assistantStatus);
        Button assist = new Button(this); assist.setText("Abrir ajustes de apps predeterminadas"); layout.addView(assist);
        assist.setOnClickListener(v -> openSettings());
        Button request = new Button(this); request.setText("Solicitar selector de asistente Android"); layout.addView(request);
        request.setOnClickListener(v -> requestAssistant());
        TextView manual = new TextView(this);
        manual.setText("Xiaomi / HyperOS: busca «Asistente digital» o «Aplicaciones predeterminadas» desde Ajustes. Si Bridge no aparece, prueba seleccionar ChatGPT oficial si está disponible. No cambies la protección de Android.");
        layout.addView(manual);
        activationStatus = new TextView(this); activationStatus.setTextSize(15); layout.addView(activationStatus);
        updateStatus();
        TextView quick = new TextView(this);
        quick.setText("\nAcceso alternativo: edita los ajustes rápidos y añade «Abrir Algodón». Android pedirá desbloquear el teléfono cuando haga falta. Si la llamada experimental no reconoce el botón, abre la conversación e inicia la llamada desde ChatGPT. Puedes cambiar de asistente nuevamente en los ajustes del sistema.");
        layout.addView(quick);
    }
    @Override protected void onResume() {
        super.onResume();
        if (assistantStatus != null) updateStatus();
    }

    private void updateStatus() {
        String status = "Estado: revisa el asistente predeterminado en Ajustes.";
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager manager = getSystemService(RoleManager.class);
            if (manager == null || !manager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                status = "Estado: Android no ofrece el selector de rol a Bridge. Puedes abrir Ajustes.";
            } else if (manager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                status = "Estado: Bridge es el asistente predeterminado.";
            } else {
                status = "Estado: Bridge no está seleccionado como asistente.";
            }
        }
        assistantStatus.setText(status + (roleResult.isEmpty() ? "" : "\n" + roleResult));
        if (callStatus != null) {
            android.content.SharedPreferences prefs = getSharedPreferences("bridge",MODE_PRIVATE);
            callStatus.setText("Llamada: " + (prefs.getBoolean("call_consent",false) ? "autorizada" : "desactivada") + " · Servicio: " + (CallService.connected() ? "activo" : "no activo") + "\nResultado: " + prefs.getString("call_result","Sin prueba"));
        }
        if (activationStatus != null) {
            android.content.SharedPreferences saved = getSharedPreferences("bridge", MODE_PRIVATE);
            long time = saved.getLong("last_trigger_time", 0L);
            activationStatus.setText(time == 0L ? "Última activación del sistema: ninguna todavía." : "Última activación: " + saved.getString("last_trigger", "") + " · " + java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(time)));
        }
    }

    private void openSettings() {
        roleResult = "En Ajustes, busca Asistente digital o Aplicaciones predeterminadas.";
        updateStatus();
        // Use public intents only; no hidden OEM activity or permission.
        try { startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)); return; }
        catch (RuntimeException ignored) { }
        try { startActivity(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)); return; }
        catch (RuntimeException ignored) { }
        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); return; }
        catch (RuntimeException ignored) { }
        roleResult = "Android no abrió Ajustes. Abre la app Ajustes manualmente.";
        updateStatus();
    }

    private void requestAssistant() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager manager = getSystemService(RoleManager.class);
            if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                if (manager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                    roleResult = "Ya está seleccionado."; updateStatus(); return;
                }
                try {
                    roleResult = "Abriendo selector de Android…"; updateStatus();
                    startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT), 23);
                    return;
                } catch (RuntimeException ignored) { }
            }
        }
        roleResult = "El selector no está disponible; usa Ajustes.";
        updateStatus();
        openSettings();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 23) {
            roleResult = resultCode == Activity.RESULT_OK
                ? "Android aceptó la solicitud. Comprueba el estado."
                : "Android cerró o rechazó el selector. Usa el botón Abrir ajustes de apps predeterminadas.";
            updateStatus();
        }
    }
}
