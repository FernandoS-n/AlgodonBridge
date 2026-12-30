package com.algodon.bridge;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

final class BridgeLauncher {
    private static final String CHATGPT = "com.openai.chatgpt";
    private BridgeLauncher() {}
    static String savedLink(Context c) {
        return c.getSharedPreferences("bridge", Context.MODE_PRIVATE).getString("dot_url", "");
    }
    static boolean isAllowedLink(String s) {
        try {
            java.net.URI uri = new java.net.URI(s);
            String path = uri.getPath();
            return "https".equalsIgnoreCase(uri.getScheme())
                && "chatgpt.com".equalsIgnoreCase(uri.getHost())
                && uri.getUserInfo() == null && uri.getPort() == -1
                && path != null && (path.equals("/dots") || path.equals("/dots/") || path.startsWith("/c/"));
        } catch (Exception e) { return false; }
    }
    static void open(Activity activity) {
        CallService.arm(activity);
        String link = savedLink(activity);
        if (isAllowedLink(link)) {
            Intent deep = new Intent(Intent.ACTION_VIEW, Uri.parse(link));
            deep.setPackage(CHATGPT);
            try { activity.startActivity(deep); return; } catch (RuntimeException ignored) {}
            // Official HTTPS only: use Android's normal URL handler if the ChatGPT app cannot handle the link.
            try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); return; }
            catch (RuntimeException ignored) {}
        }
        Intent official = activity.getPackageManager().getLaunchIntentForPackage(CHATGPT);
        if (official != null) {
            try { activity.startActivity(official); return; } catch (RuntimeException ignored) {}
        }
        Toast.makeText(activity, "Instala e inicia sesión en la app oficial de ChatGPT", Toast.LENGTH_LONG).show();
    }
}
