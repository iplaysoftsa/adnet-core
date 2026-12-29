package com.iplayads.adnet.core;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

final class StaticInterstitialRenderer extends InterstitialRendererBase {
    @Override
    public View render(Context context, FrameLayout host, InterstitialAdContent content,
                InterstitialDesignConfig design, Runnable onClose) {
        ImageView media = new ImageView(context);
        media.setScaleType(ImageView.ScaleType.CENTER_CROP);
        media.setLayoutParams(fill());
        host.addView(media);
        loadImage(media, content.mediaUrl);
        addChrome(context, host, content, design, onClose);
        host.setBackgroundColor(design.backgroundColor);
        return media;
    }
}
