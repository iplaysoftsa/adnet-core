package com.iplayads.adnet.core;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

interface InterstitialCreativeRenderer {
    View render(Context context, FrameLayout host, InterstitialAdContent content,
                InterstitialDesignConfig design, Runnable onClose);
}
