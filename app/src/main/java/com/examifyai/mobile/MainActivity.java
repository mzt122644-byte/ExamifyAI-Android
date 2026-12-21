package com.examifyai.mobile;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.animation.ValueAnimator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient.FileChooserParams;
import android.webkit.CookieManager;

public class MainActivity extends Activity {

    private WebView webView;
    private FrameLayout rootLayout;
    private FrameLayout splashLayout;

    private ValueCallback<Uri[]> filePathCallback;

    private static final int FILE_CHOOSER_REQUEST = 100;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private long splashStartTime;
    private boolean pageLoaded = false;
    private boolean splashHidden = false;

    private ValueAnimator loadingAnimator;

    private final Runnable minimumSplashRunnable = () -> {
        if (pageLoaded) {
            hideSplash();
        }
    };

    private final Runnable timeoutRunnable = () -> {
        hideSplash();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        splashStartTime = System.currentTimeMillis();

        rootLayout = new FrameLayout(this);
        setContentView(rootLayout);

        webView = new WebView(this);
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        FrameLayout.LayoutParams webParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                );

        rootLayout.addView(webView, webParams);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
                
                pageLoaded = true;

                long elapsed =
                        System.currentTimeMillis() - splashStartTime;

                long remaining = Math.max(0, 1800 - elapsed);

                handler.removeCallbacks(minimumSplashRunnable);
                handler.postDelayed(minimumSplashRunnable, remaining);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onShowFileChooser(
                    WebView webView,
                    ValueCallback<Uri[]> callback,
                    FileChooserParams params) {

                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }

                filePathCallback = callback;

                Intent intent = params.createIntent();

                try {
                    startActivityForResult(
                            intent,
                            FILE_CHOOSER_REQUEST
                    );
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }

                return true;
            }
        });

        showSplash();

        handler.postDelayed(timeoutRunnable, 10000);

        webView.loadUrl(
                "https://examifyai-imzyj5gag6vgzgtmqmwech.streamlit.app/"
        );
    }

    private void showSplash() {

        splashLayout = new FrameLayout(this);

        FrameLayout.LayoutParams splashParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                );

        rootLayout.addView(splashLayout, splashParams);

        ImageView splashImage = new ImageView(this);

        splashImage.setImageResource(R.drawable.splash_screen);
        splashImage.setScaleType(ImageView.ScaleType.CENTER_CROP);

        splashLayout.addView(
                splashImage,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );

        createLoadingBar();
    }

    private void createLoadingBar() {

        FrameLayout track = new FrameLayout(this);

        GradientDrawable trackBackground = new GradientDrawable();
        trackBackground.setColor(Color.argb(90, 255, 255, 255));
        trackBackground.setCornerRadius(dp(20));

        track.setBackground(trackBackground);
        track.setClipChildren(false);

        FrameLayout.LayoutParams trackParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(6),
                        Gravity.BOTTOM
                );

        trackParams.setMargins(
                dp(56),
                0,
                dp(56),
                dp(74)
        );

        splashLayout.addView(track, trackParams);

        View movingBar = new View(this);

        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.rgb(124, 77, 255),
                        Color.rgb(0, 212, 255)
                }
        );

        gradient.setCornerRadius(dp(20));
        movingBar.setBackground(gradient);

        FrameLayout.LayoutParams movingParams =
                new FrameLayout.LayoutParams(
                        dp(80),
                        dp(6)
                );

        track.addView(movingBar, movingParams);

        track.post(() -> {

            float trackWidth = track.getWidth();
            float barWidth = movingBar.getWidth();

            loadingAnimator = ValueAnimator.ofFloat(
                    -barWidth,
                    trackWidth
            );

            loadingAnimator.setDuration(1100);
            loadingAnimator.setRepeatCount(ValueAnimator.INFINITE);
            loadingAnimator.setInterpolator(new LinearInterpolator());

            loadingAnimator.addUpdateListener(animation -> {

                float position = (float) animation.getAnimatedValue();

                movingBar.setTranslationX(position);
            });

            loadingAnimator.start();
        });
    }

    private void hideSplash() {

        if (splashHidden || splashLayout == null) {
            return;
        }

        splashHidden = true;

        handler.removeCallbacks(timeoutRunnable);
        handler.removeCallbacks(minimumSplashRunnable);

        if (loadingAnimator != null) {
            loadingAnimator.cancel();
        }

        rootLayout.removeView(splashLayout);
        splashLayout = null;
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_CHOOSER_REQUEST) {

            if (filePathCallback == null) return;

            Uri[] results = null;

            if (resultCode == Activity.RESULT_OK && data != null) {

                Uri uri = data.getData();

                if (uri != null) {
                    results = new Uri[]{uri};
                }
            }

            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (loadingAnimator != null) {
            loadingAnimator.cancel();
        }

        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
                }
