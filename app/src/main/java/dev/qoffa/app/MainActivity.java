package dev.qoffa.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * One app, two modes, both plain WebView - no Chrome / Custom Tabs needed.
 *
 *   كاشير  -> https://qoffa.meethalfway.workers.dev              (shop + cashier)
 *   مشتري  -> https://michael92-n.github.io/seller-tools/scan.html (personal scanner)
 *
 * Each mode has its own WebView and its own origin, so the two never share
 * storage or state. A slim header above the page carries the mode name and the
 * way back to the home screen, so nothing floats over the sites themselves.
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

    private boolean night;
    private int colBg;
    private int colSurface;
    private int colCard;
    private int colStroke;
    private int colTitle;
    private int colMuted;
    private int colShopFill;
    private int colShopText;
    private int colOnShop;
    private int colScanFill;
    private int colScanText;
    private int colOnScan;

    private View homeView;
    private View modeView;
    private FrameLayout webContainer;
    private TextView headerTitle;
    private LinearLayout headerSwitch;
    private TextView headerSwitchLabel;
    private ImageView headerSwitchIcon;

    private WebView shopWebView;
    private WebView scanWebView;

    private int mode = MODE_NONE;
    private ValueCallback<Uri[]> fileCallback;
    private PermissionRequest cameraRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadPalette();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(colBg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        modeView = buildModeView();
        modeView.setVisibility(View.GONE);
        root.addView(modeView, matchParent());

        homeView = buildHome();
        root.addView(homeView, matchParent());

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

    private void loadPalette() {
        night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (night) {
            // Warm dark, built for these two hues rather than darkened from the light set.
            colBg = Color.parseColor("#171310");
            colSurface = Color.parseColor("#1C1713");
            colCard = Color.parseColor("#221C17");
            colStroke = Color.parseColor("#362D25");
            colTitle = Color.parseColor("#FCF8F2");
            colMuted = Color.parseColor("#BDAF9F");
            colShopFill = Color.parseColor("#2DD4BF");
            colShopText = Color.parseColor("#2DD4BF");
            colOnShop = Color.parseColor("#04231E");
            colScanFill = Color.parseColor("#FBBF24");
            colScanText = Color.parseColor("#FBBF24");
            colOnScan = Color.parseColor("#2A1A00");
        } else {
            // Option A - teal and saffron on cream. Exact values, do not drift.
            colBg = Color.parseColor("#FDF8F1");
            colSurface = Color.parseColor("#FFFFFF");
            colCard = Color.parseColor("#FFFFFF");
            colStroke = Color.parseColor("#E7E6E4");
            colTitle = Color.parseColor("#14201D");
            colMuted = Color.parseColor("#6B6156");
            colShopFill = Color.parseColor("#0F766E");
            colShopText = Color.parseColor("#0B5B55");
            colOnShop = Color.parseColor("#FFFFFF");
            colScanFill = Color.parseColor("#EA8C1B");
            colScanText = Color.parseColor("#9A5A08");
            colOnScan = Color.parseColor("#14201D");
        }
    }

    // ------------------------------------------------------------- home view

    private View buildHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(colBg);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = dp(24);
        column.setPadding(pad, dp(32), pad, dp(32));

        FrameLayout logo = new FrameLayout(this);
        GradientDrawable logoBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#12B39A"), Color.parseColor("#0E977A")});
        logoBackground.setCornerRadius(dp(20));
        logo.setBackground(logoBackground);
        ImageView logoMark = new ImageView(this);
        logoMark.setImageResource(R.drawable.ic_launcher_foreground);
        logo.addView(logoMark, matchParent());
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(84), dp(84));
        column.addView(logo, logoParams);

        TextView brand = new TextView(this);
        brand.setText("قُفّة وسِلّتي");
        brand.setTextColor(colTitle);
        brand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 27);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams brandParams = wrap();
        brandParams.topMargin = dp(14);
        column.addView(brand, brandParams);

        TextView tagline = new TextView(this);
        tagline.setText("متجرك وعدّتك في تطبيق واحد");
        tagline.setTextColor(colMuted);
        tagline.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tagline.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams taglineParams = wrap();
        taglineParams.topMargin = dp(6);
        taglineParams.bottomMargin = dp(30);
        column.addView(tagline, taglineParams);

        column.addView(buildModeCard(R.drawable.ic_store, "كاشير",
                "قُفّة — البيع والتحصيل", colShopFill, colOnShop, colShopText, new Runnable() {
                    @Override
                    public void run() {
                        showMode(MODE_SHOP, null);
                    }
                }), cardParams());

        column.addView(buildModeCard(R.drawable.ic_barcode, "مشتري",
                "سِلّتي — امسح الباركود واعرف السعر", colScanFill, colOnScan, colScanText, new Runnable() {
                    @Override
                    public void run() {
                        showMode(MODE_SCAN, null);
                    }
                }), cardParams());

        TextView note = new TextView(this);
        note.setText("كل وضع لوحده — بيانات المتجر وبياناتك منفصلين");
        note.setTextColor(colMuted);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteParams = wrap();
        noteParams.topMargin = dp(26);
        column.addView(note, noteParams);

        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private View buildModeCard(int iconRes, String title, String subtitle,
                               int fill, int onFill, int textColor, final Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setMinimumHeight(dp(112));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        GradientDrawable background = new GradientDrawable();
        background.setColor(colCard);
        background.setCornerRadius(dp(20));
        background.setStroke(dp(1), colStroke);
        card.setBackground(background);
        card.setElevation(dp(night ? 0 : 2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });

        FrameLayout badge = new FrameLayout(this);
        GradientDrawable badgeBackground = new GradientDrawable();
        badgeBackground.setShape(GradientDrawable.OVAL);
        badgeBackground.setColor(fill);
        badge.setBackground(badgeBackground);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(onFill);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(dp(26), dp(26));
        iconParams.gravity = Gravity.CENTER;
        badge.addView(icon, iconParams);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(54), dp(54));
        card.addView(badge, badgeParams);

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textParams.rightMargin = dp(14);
        textParams.leftMargin = dp(14);
        card.addView(text, textParams);

        TextView cardTitle = new TextView(this);
        cardTitle.setText(title);
        cardTitle.setTextColor(textColor);
        cardTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        cardTitle.setTypeface(Typeface.DEFAULT_BOLD);
        text.addView(cardTitle, wrap());

        TextView cardSubtitle = new TextView(this);
        cardSubtitle.setText(subtitle);
        cardSubtitle.setTextColor(colMuted);
        cardSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        LinearLayout.LayoutParams subtitleParams = wrap();
        subtitleParams.topMargin = dp(5);
        text.addView(cardSubtitle, subtitleParams);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron);
        chevron.setColorFilter(colMuted);
        card.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));

        return card;
    }

    // ------------------------------------------------------------- mode view

    private View buildModeView() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        column.setBackgroundColor(colBg);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(colSurface);
        header.setPadding(dp(14), dp(6), dp(8), dp(6));
        header.setMinimumHeight(dp(58));

        headerTitle = new TextView(this);
        headerTitle.setTextColor(colTitle);
        headerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        headerTitle.setTypeface(Typeface.DEFAULT_BOLD);
        headerTitle.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(headerTitle, titleParams);

        headerSwitch = new LinearLayout(this);
        headerSwitch.setOrientation(LinearLayout.HORIZONTAL);
        headerSwitch.setGravity(Gravity.CENTER_VERTICAL);
        headerSwitch.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        headerSwitch.setPadding(dp(14), dp(9), dp(12), dp(9));
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(100));
        pill.setColor(withAlpha(colShopText, 0.14f));
        headerSwitch.setBackground(pill);
        headerSwitch.setClickable(true);
        headerSwitch.setFocusable(true);
        headerSwitch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showChooser();
            }
        });

        headerSwitchLabel = new TextView(this);
        headerSwitchLabel.setText("الأوضاع");
        headerSwitchLabel.setTextColor(colShopText);
        headerSwitchLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        headerSwitchLabel.setTypeface(Typeface.DEFAULT_BOLD);
        headerSwitch.addView(headerSwitchLabel, wrap());

        headerSwitchIcon = new ImageView(this);
        headerSwitchIcon.setImageResource(R.drawable.ic_chevron);
        headerSwitchIcon.setColorFilter(colShopText);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(16), dp(16));
        iconParams.leftMargin = dp(6);
        headerSwitch.addView(headerSwitchIcon, iconParams);

        header.addView(headerSwitch, wrap());

        column.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        View divider = new View(this);
        divider.setBackgroundColor(colStroke);
        column.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));

        webContainer = new FrameLayout(this);
        webContainer.setBackgroundColor(colSurface);
        column.addView(webContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        return column;
    }

    private void showMode(int newMode, Bundle restore) {
        mode = newMode;
        homeView.setVisibility(View.GONE);
        modeView.setVisibility(View.VISIBLE);

        boolean shop = newMode == MODE_SHOP;
        headerTitle.setText(shop ? "كاشير" : "مشتري");
        int accent = shop ? colShopText : colScanText;
        headerSwitchLabel.setTextColor(accent);
        headerSwitchIcon.setColorFilter(accent);
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(100));
        pill.setColor(withAlpha(accent, 0.14f));
        headerSwitch.setBackground(pill);

        if (shop) {
            if (scanWebView != null) {
                scanWebView.setVisibility(View.GONE);
            }
            if (shopWebView == null) {
                shopWebView = createWebView(SHOP_HOST, "كاشير");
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
                scanWebView = createWebView(SCAN_HOST, "مشتري");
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
        homeView.setVisibility(View.VISIBLE);
        modeView.setVisibility(View.GONE);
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

        view.setBackgroundColor(colSurface);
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
                + "html,body{margin:0;height:100%;background:" + hex(colBg) + ";color:" + hex(colTitle) + ";"
                + "font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif}"
                + "body{display:flex;align-items:center;justify-content:center;padding:24px;text-align:center}"
                + ".box{max-width:320px}h1{font-size:22px;margin:0 0 10px}"
                + "p{font-size:15px;line-height:1.8;color:" + hex(colMuted) + ";margin:0 0 24px}"
                + "a{display:inline-block;background:" + hex(colShopFill) + ";color:" + hex(colOnShop) + ";font-weight:700;"
                + "padding:13px 30px;border-radius:999px;text-decoration:none}"
                + "</style></head><body><div class=\"box\">"
                + "<h1>مفيش إنترنت</h1>"
                + "<p>وضع " + modeName + " محتاج نت. اتأكد إن الموبايل متصل، وبعدين جرّب تاني. "
                + "للتبديل بين الأوضاع دوس «الأوضاع» فوق على الشمال.</p>"
                + "<a href=\"" + startUrl + "\">جرّب تاني</a>"
                + "</div></body></html>";
    }

    private static String hex(int color) {
        return String.format("#%06X", 0xFFFFFF & color);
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

    private int withAlpha(int color, float alpha) {
        return Color.argb(Math.round(255 * alpha), Color.red(color), Color.green(color), Color.blue(color));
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
