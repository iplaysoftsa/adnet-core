package com.iplayads.adnet.core;

import android.content.Context;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;

final class InteractiveInterstitialRenderer extends InterstitialRendererBase {
    @Override
    public View render(Context context, FrameLayout host, InterstitialAdContent content,
                InterstitialDesignConfig design, Runnable onClose) {
        WebView web = new WebView(context);
        web.setLayoutParams(fill());
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        web.setBackgroundColor(design.backgroundColor);
        if (content.mediaUrl != null) web.loadUrl(content.mediaUrl);
        host.addView(web);
        addChrome(context, host, content, design, onClose);
        return web;
    }
}
