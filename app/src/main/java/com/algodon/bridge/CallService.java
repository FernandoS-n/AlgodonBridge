package com.algodon.bridge;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class CallService extends AccessibilityService {
    private static final String CHATGPT = "com.openai.chatgpt";
    private static CallService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long deadline;
    private boolean sawChatGpt;
    private static final Set<String> LABELS = new HashSet<>();
    static {
        for (String s : new String[]{"llamar","iniciar llamada","llamada de voz","llamar a algodon",
            "iniciar llamada con algodon","llamar a tu dot","call","start call","voice call",
            "call algodon","call your dot","start voice call"}) LABELS.add(s);
    }
    private final Runnable poll = new Runnable() {
        @Override public void run() { inspect(); if (deadline != 0L) handler.postDelayed(this, 350); }
    };

    static boolean connected() { return instance != null; }
    static void arm(Context context) {
        if (!context.getSharedPreferences("bridge",MODE_PRIVATE).getBoolean("call_consent", false)) return;
        if (instance == null) {
            context.getSharedPreferences("bridge",MODE_PRIVATE).edit().putString("call_result","Servicio no activo").apply(); return;
        }
        instance.handler.removeCallbacks(instance.poll);
        instance.deadline = SystemClock.elapsedRealtime() + 12000;
        instance.sawChatGpt = false;
        instance.status("Esperando la conversación de Algodón…");
        instance.handler.postDelayed(instance.poll, 650);
    }
    static void cancel() { if (instance != null) instance.finish("Modo de llamada desactivado"); }
    @Override protected void onServiceConnected() { instance = this; }
    @Override public void onInterrupt() { finish("Interrumpido por Android"); }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* only an explicit user activation arms polling */ }
    @Override public void onDestroy() { if (instance == this) instance = null; deadline=0; handler.removeCallbacks(poll); super.onDestroy(); }

    private boolean locked() {
        KeyguardManager km = getSystemService(KeyguardManager.class);
        return km == null || km.isKeyguardLocked() || km.isDeviceLocked();
    }
    private void status(String result) { getSharedPreferences("bridge", MODE_PRIVATE).edit().putString("call_result",result).apply(); }
    private void finish(String result) { deadline=0L; handler.removeCallbacks(poll); status(result); }
    private static String normalized(CharSequence value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+","").trim().toLowerCase(Locale.ROOT);
    }
    private void inspect() {
        if (deadline == 0L) return;
        if (!getSharedPreferences("bridge",MODE_PRIVATE).getBoolean("call_consent",false)) { finish("Consentimiento desactivado"); return; }
        if (locked()) { finish("El teléfono está bloqueado; no se intentó llamar"); return; }
        if (SystemClock.elapsedRealtime() > deadline) { finish("No se encontró un botón de llamada inequívoco en el encabezado de Algodón"); return; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        if (!CHATGPT.contentEquals(root.getPackageName() == null ? "" : root.getPackageName())) {
            if (sawChatGpt) finish("Se salió de ChatGPT; cancelado");
            root.recycle(); return;
        }
        sawChatGpt=true;
        // Only inspect the top band of the active ChatGPT window. Never retain text or audio.
        Rect window = new Rect(); root.getBoundsInScreen(window);
        if (window.height() < 1) { root.recycle(); return; }
        Rect header = new Rect(window.left,window.top,window.right,window.top + Math.max(1,(int)(window.height()*0.32)));
        Search search = new Search(header);
        search.scan(root,0);
        root.recycle();
        try {
            if (search.actions.size()==1 && search.inSameHeaderRow(search.actions.get(0)) && !locked() && SystemClock.elapsedRealtime() <= deadline) {
                AccessibilityNodeInfo target=search.actions.get(0);
                // Consume this explicit invocation before clicking. No retries after a click attempt.
                deadline=0L; handler.removeCallbacks(poll);
                boolean clicked=target.isVisibleToUser() && target.isEnabled() && target.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                status(clicked ? "Se solicitó pulsar llamada de Algodón; conexión no verificada" : "Android no permitió pulsar el botón");
            }
        } finally { for (AccessibilityNodeInfo n:search.actions) n.recycle(); }
    }
    private static final class Search {
        final Rect header;
        final ArrayList<AccessibilityNodeInfo> actions=new ArrayList<>();
        final ArrayList<Integer> dotCenters = new ArrayList<>();
        int visited;
        Search(Rect header){this.header=header;}
        void scan(AccessibilityNodeInfo node,int depth) {
            if (node==null || depth>35 || ++visited>600) return;
            CharSequence pkg=node.getPackageName();
            if (pkg==null || !CHATGPT.contentEquals(pkg)) return;
            Rect bounds=new Rect(); node.getBoundsInScreen(bounds);
            if (!Rect.intersects(bounds,header)) return;
            boolean inHeader=bounds.top>=header.top && bounds.bottom<=header.bottom && node.isVisibleToUser();
            if (inHeader) {
                String text=normalized(node.getText()),desc=normalized(node.getContentDescription());
                if ("algodon".equals(text) || "algodon".equals(desc)) dotCenters.add(bounds.centerY());
                if (LABELS.contains(text) || LABELS.contains(desc)) addCandidate(node);
            }
            for(int i=0;i<node.getChildCount() && visited<600;i++) {
                AccessibilityNodeInfo child=node.getChild(i);
                if(child!=null) { scan(child,depth+1); child.recycle(); }
            }
        }
        boolean inSameHeaderRow(AccessibilityNodeInfo candidate) {
            Rect bounds = new Rect(); candidate.getBoundsInScreen(bounds);
            int tolerance = Math.max(12, header.height()/5);
            for (int y:dotCenters) if (Math.abs(y-bounds.centerY()) <= tolerance) return true;
            return false;
        }
        void addCandidate(AccessibilityNodeInfo node) {
            AccessibilityNodeInfo current=AccessibilityNodeInfo.obtain(node);
            try {
                for(int i=0;i<3 && current!=null;i++) {
                    Rect bounds=new Rect();current.getBoundsInScreen(bounds);
                    CharSequence pkg=current.getPackageName();
                    if (pkg==null || !CHATGPT.contentEquals(pkg) || bounds.top<header.top || bounds.bottom>header.bottom) return;
                    if(current.isClickable() && current.isEnabled() && current.isVisibleToUser()) {
                        if(!actions.contains(current)) actions.add(AccessibilityNodeInfo.obtain(current));
                        return;
                    }
                    AccessibilityNodeInfo parent=current.getParent();current.recycle();current=parent;
                }
            } finally { if(current!=null) current.recycle(); }
        }
    }
}
