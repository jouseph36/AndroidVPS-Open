package com.jouseph.androidvps;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.text.InputType;
import java.net.URI;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private String server;
    private Uri base;
    private boolean clearHistoryOnLoad;
    private static final String PREFS = "server_settings";
    private static final String ENDPOINT = "endpoint";
    private static final int PICK_FILE = 110;
    private WebView web;
    private LinearLayout toolbar;
    private ValueCallback<Uri[]> fileCallback;
    private boolean fullScreen = false;
    private final String popupFix =
        "(function(){if(window.__androidVpsPopupFix)return;window.__androidVpsPopupFix=true;" +
        "var original=window.open;window.open=function(u,t,f){try{var n=new URL(u,location.href);" +
        "if(n.origin===location.origin&&n.pathname.indexOf('/screen/')===0){location.assign(n.href);return null;}" +
        "}catch(e){}return original.call(window,u,t,f);};})();";

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }
    private static Uri validEndpoint(String input) {
        if (input == null) return null;
        try {
            URI u = new URI(input.trim());
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost() == null ||
                u.getRawUserInfo() != null || u.getRawQuery() != null ||
                u.getRawFragment() != null || u.getPort() == 0 || u.getPort() > 65535) return null;
            return Uri.parse(u.toASCIIString());
        } catch (Exception e) { return null; }
    }
    private static int effectivePort(Uri u) {
        return u.getPort() == -1 ? 443 : u.getPort();
    }
    private boolean allowed(String url) {
        if (url == null || base == null || base.getHost() == null) return false;
        Uri u = Uri.parse(url);
        return "https".equalsIgnoreCase(u.getScheme()) &&
            base.getHost().equalsIgnoreCase(u.getHost()) &&
            effectivePort(u) == effectivePort(base) && u.getUserInfo() == null;
    }
    private boolean goBackIfAllowed() {
        if (!web.canGoBack()) return false;
        android.webkit.WebBackForwardList history = web.copyBackForwardList();
        int previous = history.getCurrentIndex() - 1;
        if (previous >= 0 && allowed(history.getItemAtIndex(previous).getUrl())) {
            web.goBack();
            return true;
        }
        return false;
    }
    private void connect() {
        if (server == null) { chooseServer(); return; }
        web.loadUrl(server);
    }
    private void chooseServer() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://server.example.com");
        if (server != null) input.setText(server);
        LinearLayout holder = new LinearLayout(this);
        holder.setPadding(dp(20), dp(8), dp(20), dp(8));
        holder.addView(input, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Server settings")
            .setMessage("Enter the HTTPS address of your own remote-access web gateway.")
            .setView(holder)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Connect", null)
            .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Uri endpoint = validEndpoint(input.getText().toString());
            if (endpoint == null) {
                input.setError("Use HTTPS without credentials, a query or a fragment.");
                return;
            }
            web.stopLoading();
            web.clearHistory();
            clearHistoryOnLoad = true;
            base = endpoint;
            server = endpoint.toString();
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(ENDPOINT, server).apply();
            dialog.dismiss();
            connect();
        }));
        dialog.show();
    }
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
    private TextView control(String label, String description, Runnable action) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(16);
        t.setTextColor(Color.rgb(150, 240, 195));
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(description);
        t.setPadding(dp(12), 0, dp(12), 0);
        t.setMinWidth(dp(48));
        t.setOnClickListener(v -> action.run());
        return t;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        base = validEndpoint(getSharedPreferences(PREFS, MODE_PRIVATE).getString(ENDPOINT, null));
        server = base == null ? null : base.toString();
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(Color.rgb(21, 35, 30));
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(48)));
        toolbar.addView(control("‹", "Back to previous page", () -> {
            if (!goBackIfAllowed()) connect();
        }), new LinearLayout.LayoutParams(-2, -1));
        TextView title = new TextView(this);
        title.setText("Android VPS");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16);
        title.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        toolbar.addView(control("↻", "Reconnect", () -> {
            if (allowed(web.getUrl())) web.reload(); else connect();
        }), new LinearLayout.LayoutParams(-2, -1));
        toolbar.addView(control("⚙", "Server settings", this::chooseServer), new LinearLayout.LayoutParams(-2, -1));
        toolbar.addView(control("⛶", "Full screen", () -> setFullScreen(true)),
            new LinearLayout.LayoutParams(-2, -1));
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);
        CookieManager.getInstance().setAcceptCookie(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return request.isForMainFrame() && !allowed(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !allowed(url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (allowed(url)) {
                    if (clearHistoryOnLoad) {
                        view.clearHistory();
                        clearHistoryOnLoad = false;
                    }
                    view.evaluateJavascript(popupFix, null);
                }
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) toast("Connection failed. Check your network, VPN if required, and server.");
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                WebView popup = new WebView(MainActivity.this);
                popup.setWebViewClient(new WebViewClient() {
                    private boolean handled;
                    private void forward(String url) {
                        if (handled || url == null || "about:blank".equals(url)) return;
                        handled = true;
                        if (allowed(url)) web.loadUrl(url);
                        else toast("External link blocked");
                        web.post(popup::destroy);
                    }
                    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                        forward(request.getUrl().toString());
                        return true;
                    }
                    @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        forward(url);
                        return true;
                    }
                    @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap favicon) {
                        forward(url);
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                    return true;
                } catch (Exception e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                    return false;
                }
            }
        });
        connect();
    }

    private void setFullScreen(boolean enabled) {
        fullScreen = enabled;
        toolbar.setVisibility(enabled ? View.GONE : View.VISIBLE);
        int flags = enabled ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION : 0;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        if (enabled) toast("Swipe from the edge and use Back to exit full screen");
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && fullScreen) {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }
    @Override public void onBackPressed() {
        if (fullScreen) { setFullScreen(false); return; }
        if (goBackIfAllowed()) return;
        super.onBackPressed();
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileCallback = null;
        }
    }
    @Override protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        if (web != null) {
            web.stopLoading();
            web.destroy();
        }
        super.onDestroy();
    }
}
