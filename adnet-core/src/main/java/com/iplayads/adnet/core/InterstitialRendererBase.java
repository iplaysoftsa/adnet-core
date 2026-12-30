package com.iplayads.adnet.core;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.squareup.picasso.Picasso;
import java.util.Map;

abstract class InterstitialRendererBase implements InterstitialCreativeRenderer {
    protected static FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );
    }

    protected void loadImage(ImageView target, String url) {
        if (!TextUtils.isEmpty(url)) Picasso.get().load(url).fit().centerCrop().into(target);
    }

    protected void addChrome(Context context, FrameLayout host, InterstitialAdContent content,
                             InterstitialDesignConfig design, Runnable onClose) {
        View overlay = new View(context);
        overlay.setLayoutParams(fill());
        overlay.setBackground(gradient(design));
        overlay.setAlpha(design.overlayOpacity);
        host.addView(overlay);

        TextView badge = new TextView(context);
        badge.setText("SPONSORED");
        badge.setTextColor(design.badgeText);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, design.badgeTextSize);
        badge.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        badge.setPadding(dp(context,3), dp(context,1), dp(context,3), dp(context,1));
        badge.setBackground(rounded(design.badgeBackground, design.badgeRadius));
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        badgeParams.setMargins(dp(context,22), dp(context,54), 0, 0);
        host.addView(badge, badgeParams);

        TextView close = new TextView(context);
        close.setText("×");
        close.setTextColor(design.closeIcon);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        close.setGravity(Gravity.CENTER);
        close.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        close.setBackground(rounded(design.closeBackground, design.closeSize / 2));
        close.setAlpha(design.closeOpacity);
        close.setOnClickListener(view -> onClose.run());
        FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(
                dp(context,design.closeSize), dp(context,design.closeSize),
                Gravity.TOP | Gravity.END);
        closeParams.setMargins(0, dp(context,54), dp(context,22), 0);
        host.addView(close, closeParams);

        TextView title = new TextView(context);
        title.setText(content.headline);
        title.setTextColor(design.headlineColor);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, design.headlineSize);
        title.setTypeface(android.graphics.Typeface.DEFAULT, design.headlineWeight);
        title.setGravity(design.textAlign);
        title.setLineSpacing(0f, design.lineHeight);
        title.setPadding(dp(context,18), 0, dp(context,18), dp(context,6));
        title.setAlpha(0f);

        TextView description = new TextView(context);
        description.setText(content.description);
        description.setTextColor(design.descriptionColor);
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, design.descriptionSize);
        description.setGravity(design.textAlign);
        description.setLineSpacing(0f, design.lineHeight);
        description.setPadding(dp(context,18), 0, dp(context,18), dp(context,14));
        description.setAlpha(0f);

        TextView cta = new TextView(context);
        boolean learnMore = "secondary".equals(content.ctaChoice);
        cta.setText(learnMore
                ? content.secondaryCta
                : content.primaryCta);
        if (learnMore) {
            cta.setBackground(rounded(0x88172033, design.buttonRadius));
            cta.setTextColor(0xFFFFFFFF);
            GradientDrawable learnMoreBackground = rounded(0x88172033, design.buttonRadius);
            learnMoreBackground.setStroke(dp(context,1), 0x80FFFFFF);
            cta.setBackground(learnMoreBackground);
        }
        cta.setTextColor(design.buttonText);
        cta.setTextSize(TypedValue.COMPLEX_UNIT_SP, design.buttonTextSize);
        cta.setTypeface(android.graphics.Typeface.DEFAULT, design.buttonFontWeight);
        cta.setGravity(Gravity.CENTER);
        cta.setPadding(dp(context,design.buttonPadding),
                dp(context,design.buttonPadding),
                dp(context,design.buttonPadding),
                dp(context,design.buttonPadding));
        cta.setBackground(rounded(design.buttonBackground, design.buttonRadius));
        if (design.buttonBorderWidth > 0) {
            GradientDrawable ctaBackground = rounded(design.buttonBackground, design.buttonRadius);
            ctaBackground.setStroke(dp(context, design.buttonBorderWidth), design.buttonBorder);
            cta.setBackground(ctaBackground);
        }
        cta.setAlpha(0f);
        cta.setOnClickListener(view -> {
            String destination = learnMore ? content.secondaryClickUrl : content.primaryClickUrl;
            if (destination != null) {
                android.content.Intent intent = new android.content.Intent(
                        android.content.Intent.ACTION_VIEW, android.net.Uri.parse(destination));
                context.startActivity(intent);
            }
        });


        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        titleParams.leftMargin = dp(context,25);
        titleParams.rightMargin = dp(context,25);
        titleParams.bottomMargin = dp(context,220);
        host.addView(title, titleParams);
        FrameLayout.LayoutParams descriptionParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        descriptionParams.leftMargin = dp(context,25);
        descriptionParams.rightMargin = dp(context,25);
        descriptionParams.bottomMargin = dp(context,142);
        host.addView(description, descriptionParams);
        FrameLayout.LayoutParams ctaParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        ctaParams.leftMargin = dp(context,25);
        ctaParams.rightMargin = dp(context,25);
        ctaParams.bottomMargin = dp(context,49);
        host.addView(cta, ctaParams);

        host.post(() -> applySavedElements(context, host, badge, title, description, cta, design));

        title.animate().alpha(1f).translationY(0f).setStartDelay(60).setDuration(400).start();
        description.animate().alpha(1f).translationY(0f).setStartDelay(170).setDuration(360).start();
        cta.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(280).setDuration(350).start();
    }

    private void applySavedElements(Context context, FrameLayout host, TextView badge,
                                    TextView title, TextView description, TextView cta,
                                    InterstitialDesignConfig design) {
        if (host.getWidth() <= 0) return;
        float scale = host.getWidth() / 1080f;
        applyElement(context, badge, design.elements.get("badge"), scale);
        applyElement(context, title, design.elements.get("headline"), scale);
        applyElement(context, description, design.elements.get("description"), scale);
        applyElement(context, cta, design.elements.get("cta"), scale);
    }

    private void applyElement(Context context, View view, Map<String, Object> element, float scale) {
        if (element == null) return;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        if (element.containsKey("left")) params.leftMargin = Math.round(number(element.get("left"), 0) * scale);
        if (element.containsKey("right")) params.rightMargin = Math.round(number(element.get("right"), 0) * scale);
        if (element.containsKey("top")) {
            params.gravity = Gravity.TOP | Gravity.START;
            params.topMargin = Math.round(number(element.get("top"), 0) * scale);
        }
        if (element.containsKey("bottom")) params.bottomMargin = Math.round(number(element.get("bottom"), 0) * scale);
        if (element.containsKey("width")) params.width = Math.round(number(element.get("width"), 0) * scale);
        if (element.containsKey("height")) params.height = Math.round(number(element.get("height"), 0) * scale);
        view.setLayoutParams(params);
    }

    private int number(Object value, int fallback) {
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private GradientDrawable gradient(InterstitialDesignConfig design) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(design.gradientEnabled
                ? design.gradientStart : design.overlayColor);
        drawable.setCornerRadius(0f);
        if (design.gradientEnabled) drawable.setColors(new int[]{design.gradientStart, design.gradientEnd});
        return drawable;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
