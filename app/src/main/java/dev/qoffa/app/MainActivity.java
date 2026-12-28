package dev.qoffa.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * One app, two modes, both plain WebView - no Chrome / Custom Tabs needed.
 *
 *   متجري  -> https://qoffa.meethalfway.workers.dev   (shop + cashier)
 *   جهازي  -> https://michael92-n.github.io/seller-tools/scan.html (personal scanner)
 *
 * Each mode has its own WebView and its own origin, so the two never share
 * storage or state.
 */
public class MainActivity extends Activity {

    private static final String SHOP_HOST = "qoffa.meethalfway.workers.dev";
    private static final String SHOP_URL = "https://" + SHOP_HOST + "/";
    private static final String SCAN_HOST = "michael92-n.github.io";
    private static final String SCAN_URL = "https://" + SCAN_HOST + "/seller-tools/scan.html";

    private static final int MODE_NONE = 0;
    private static final int MODE_SHOP = 1;
    private static final int MODE_SCAN = 2;

    private static final int REQ_FILE_CHOOSER = 1001;
    private static final int REQ_CAMERA = 1002;

    private FrameLayout webContainer;
    private View chooserView;
    private View switchButton;

    private WebView shopWebView;
    private WebView scanWebView;

    private int mode = MODE_NONE;
    private ValueCallback<Uri[]> fileCallback;
    private PermissionRequest cameraRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);

        webContainer = new FrameLayout(this);
        webContainer.setVisibility(View.GONE);
        root.addView(webContainer, matchParent());

        chooserView = buildChooser();
        root.addView(chooserView, matchParent());

        switchButton = buildSwitchButton();
        switchButton.setVisibility(View.GONE);
        FrameLayout.LayoutParams switchParams = new FrameLayout.LayoutParams(dp(44), dp(44));
        switchParams.gravity = Gravity.CENTER_VERTICAL | Gravity.LEFT;
        switchParams.leftMargin = dp(6);
        root.addView(switchButton, switchParams);

        setContentView(root);

        int restoreMode = savedInstanceState == null
                ? MODE_NONE
                : savedInstanceState.getInt("mode", MODE_NONE);
        if (restoreMode == MODE_NONE) {
            showChooser();
        } else {
            showMode(restoreMode, savedInstanceState);
        }
    }

    // ---------------------------------------------------------------- modes

    private void showMode(int newMode, Bundle restore) {
        mode = newMode;
        chooserView.setVisibility(View.GONE);
        webContainer.setVisibility(View.VISIBLE);
        switchButton.setVisibility(View.VISIBLE);

        if (newMode == MODE_SHOP) {
            if (scanWebView != null) {
                scanWebView.setVisibility(View.GONE);
            }
            if (shopWebView == null) {
                shopWebView = createWebView(SHOP_HOST, "قُفّة");
                webContainer.addView(shopWebView, matchParent());
                Bundle saved = restore == null ? null : restore.getBundle("shop");
                if (saved != null) {
                    shopWebView.restoreState(saved);
                } else {
                    shopWebView.loadUrl(SHOP_URL);
                }
            }
            shopWebView.setVisibility(View.VISIBLE);
            shopWebView.requestFocus();
        } else {
            if (shopWebView != null) {
                shopWebView.setVisibility(View.GONE);
            }
            if (scanWebView == null) {
                scanWebView = createWebView(SCAN_HOST, "سِلّتي");
                webContainer.addView(scanWebView, matchParent());
                Bundle saved = restore == null ? null : restore.getBundle("scan");
                if (saved != null) {
                    scanWebView.restoreState(saved);
                } else {
                    scanWebView.loadUrl(SCAN_URL);
                }
            }
            scanWebView.setVisibility(View.VISIBLE);
            scanWebView.requestFocus();
        }
    }

    private void showChooser() {
        mode = MODE_NONE;
        chooserView.setVisibility(View.VISIBLE);
        webContainer.setVisibility(View.GONE);
        switchButton.setVisibility(View.GONE);
        if (shopWebView != null) {
            shopWebView.setVisibility(View.GONE);
        }
        if (scanWebView != null) {
            scanWebView.setVisibility(View.GONE);
        }
    }

    private WebView currentWebView() {
        if (mode == MODE_SHOP) {
            return shopWebView;
        }
        if (mode == MODE_SCAN) {
            return scanWebView;
        }
        return null;
    }

    // -------------------------------------------------------------- webview

    @SuppressLint("SetJavaScriptEnabled")
    private WebView createWebView(final String host, final String modeName) {
        WebView view = new WebView(this);

        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        view.setBackgroundColor(Color.WHITE);
        view.setWebViewClient(new AppWebViewClient(host, modeName));
        view.setWebChromeClient(new AppChromeClient());
        return view;
    }

    private boolean isInternal(Uri uri, String host) {
        if (uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return true;
        }
        if (scheme.equals("about") || scheme.equals("data") || scheme.equals("blob")
                || scheme.equals("javascript")) {
            return true;
        }
        if (!scheme.equals("http") && !scheme.equals("https")) {
            return false;
        }
        String uriHost = uri.getHost();
        return uriHost != null && (uriHost.equals(host) || uriHost.endsWith("." + host));
    }

    private void openOutside(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            Toast.makeText(this, "مش قادر يفتح الرابط", Toast.LENGTH_SHORT).show();
        }
    }

    private String offlineHtml(String startUrl, String modeName) {
        return "<!doctype html><html lang=\"ar\" dir=\"rtl\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<title>" + modeName + "</title><style>"
                + "html,body{margin:0;height:100%;background:#0f172a;color:#f8fafc;"
                + "font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif}"
                + "body{display:flex;align-items:center;justify-content:center;padding:24px;text-align:center}"
                + ".box{max-width:320px}h1{font-size:22px;margin:0 0 10px}"
                + "p{font-size:15px;line-height:1.8;color:#cbd5e1;margin:0 0 24px}"
                + "a{display:inline-block;background:#22c55e;color:#052e16;font-weight:700;"
                + "padding:13px 30px;border-radius:999px;text-decoration:none}"
                + "</style></head><body><div class=\"box\">"
                + "<h1>مفيش إنترنت</h1>"
                + "<p>اتأكد إن الموبايل متصل بالنت، وبعدين جرّب تاني. للتبديل بين الأوضاع "
                + "دوس زرار ⇄ اللي على الشمال.</p>"
                + "<a href=\"" + startUrl + "\">جرّب تاني</a>"
                + "</div></body></html>";
    }

    private class AppWebViewClient extends WebViewClient {
        private final String host;
        private final String modeName;
        private boolean offlineShown;

        AppWebViewClient(String host, String modeName) {
            this.host = host;
            this.modeName = modeName;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (isInternal(uri, host)) {
                return false;
            }
            openOutside(uri);
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            offlineShown = false;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && !offlineShown) {
                offlineShown = true;
                String startUrl = host.equals(SHOP_HOST) ? SHOP_URL : SCAN_URL;
                view.loadDataWithBaseURL(null, offlineHtml(startUrl, modeName),
                        "text/html", "utf-8", null);
            }
        }
    }

    private class AppChromeClient extends WebChromeClient {
        @Override
        public void onPermissionRequest(final PermissionRequest request) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    boolean wantsCamera = false;
                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                            wantsCamera = true;
                        }
                    }
                    if (wantsCamera && checkSelfPermission(Manifest.permission.CAMERA)
                            != PackageManager.PERMISSION_GRANTED) {
                        cameraRequest = request;
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
                        return;
                    }
                    request.grant(request.getResources());
                }
            });
        }

        @Override
        public void onPermissionRequestCanceled(PermissionRequest request) {
            if (cameraRequest == request) {
                cameraRequest = null;
            }
        }

        @Override
        public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(null);
            }
            fileCallback = callback;

            Intent intent;
            try {
                intent = params.createIntent();
            } catch (Exception e) {
                fileCallback = null;
                Toast.makeText(MainActivity.this, "مش قادر يفتح اختيار الملف", Toast.LENGTH_SHORT).show();
                return false;
            }
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            try {
                startActivityForResult(intent, REQ_FILE_CHOOSER);
            } catch (Exception e) {
                fileCallback = null;
                Toast.makeText(MainActivity.this, "مش قادر يفتح اختيار الملف", Toast.LENGTH_SHORT).show();
                return false;
            }
            return true;
        }
    }

    // --------------------------------------------------------------- system

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE_CHOOSER) {
            if (fileCallback == null) {
                return;
            }
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int count = data.getClipData().getItemCount();
                    result = new Uri[count];
                    for (int i = 0; i < count; i++) {
                        result[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    result = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_CAMERA) {
            PermissionRequest request = cameraRequest;
            cameraRequest = null;
            if (request == null) {
                return;
            }
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                request.grant(request.getResources());
            } else {
                request.deny();
                Toast.makeText(this, "لازم تسمح بالكاميرا عشان تمسح الباركود", Toast.LENGTH_LONG).show();
            }
            return;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            WebView current = currentWebView();
            if (current != null && current.canGoBack()) {
                current.goBack();
                return true;
            }
            if (mode != MODE_NONE) {
                showChooser();
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("mode", mode);
        if (shopWebView != null) {
            Bundle shop = new Bundle();
            shopWebView.saveState(shop);
            outState.putBundle("shop", shop);
        }
        if (scanWebView != null) {
            Bundle scan = new Bundle();
            scanWebView.saveState(scan);
            outState.putBundle("scan", scan);
        }
    }

    @Override
    protected void onDestroy() {
        if (shopWebView != null) {
            shopWebView.setWebChromeClient(null);
            shopWebView.destroy();
            shopWebView = null;
        }
        if (scanWebView != null) {
            scanWebView.setWebChromeClient(null);
            scanWebView.destroy();
            scanWebView = null;
        }
        super.onDestroy();
    }

    // ------------------------------------------------------------------ ui

    private View buildChooser() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#0F172A"));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = dp(22);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("قُفّة");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        title.setGravity(Gravity.CENTER);
        box.addView(title, wrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("اختار الوضع");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = wrap();
        subtitleParams.topMargin = dp(6);
        subtitleParams.bottomMargin = dp(24);
        box.addView(subtitle, subtitleParams);

        box.addView(buildCard("متجري", "قُفّة — البيع والكاشير", "#22C55E", new Runnable() {
            @Override
            public void run() {
                showMode(MODE_SHOP, null);
            }
        }), cardParams());

        box.addView(buildCard("جهازي", "سِلّتي — مسح الأسعار والباركود", "#38BDF8", new Runnable() {
            @Override
            public void run() {
                showMode(MODE_SCAN, null);
            }
        }), cardParams());

        TextView note = new TextView(this);
        note.setText("كل وضع بيفتح موقعه لوحده، وبيانات المتجر وبياناتك منفصلين.");
        note.setTextColor(Color.parseColor("#64748B"));
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteParams = wrap();
        noteParams.topMargin = dp(22);
        box.addView(note, noteParams);

        return box;
    }

    private View buildCard(String title, String subtitle, String color, final Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#1E293B"));
        background.setCornerRadius(dp(18));
        background.setStroke(dp(2), Color.parseColor(color));
        card.setBackground(background);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });

        TextView cardTitle = new TextView(this);
        cardTitle.setText(title);
        cardTitle.setTextColor(Color.parseColor(color));
        cardTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        cardTitle.setGravity(Gravity.CENTER);
        card.addView(cardTitle, wrap());

        TextView cardSubtitle = new TextView(this);
        cardSubtitle.setText(subtitle);
        cardSubtitle.setTextColor(Color.parseColor("#CBD5E1"));
        cardSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cardSubtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = wrap();
        subtitleParams.topMargin = dp(4);
        card.addView(cardSubtitle, subtitleParams);

        return card;
    }

    private View buildSwitchButton() {
        TextView button = new TextView(this);
        button.setText("⇄");
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);

        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(Color.parseColor("#0F172A"));
        background.setStroke(dp(1), Color.parseColor("#64748B"));
        button.setBackground(background);
        button.setAlpha(0.55f);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showChooser();
            }
        });
        return button;
    }

    private LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(14);
        return params;
    }

    private FrameLayout.LayoutParams matchParent() {
        return new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }
}
