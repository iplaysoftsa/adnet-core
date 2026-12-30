package com.iplayads.adnet.core;

import android.graphics.Color;

import java.util.Map;

final class InterstitialDesignConfig {
    final int buttonBackground;
    final int buttonText;
    final int buttonBorder;
    final int buttonBorderWidth;
    final int buttonRadius;
    final int buttonTextSize;
    final int buttonFontWeight;
    final int buttonPadding;
    final int headlineColor;
    final int descriptionColor;
    final int headlineSize;
    final int descriptionSize;
    final int headlineWeight;
    final int textAlign;
    final float lineHeight;
    final int backgroundColor;
    final int gradientStart;
    final int gradientEnd;
    final int gradientDirection;
    final boolean gradientEnabled;
    final int overlayColor;
    final float overlayOpacity;
    final int badgeBackground;
    final int badgeText;
    final int badgeRadius;
    final int badgeTextSize;
    final int closeIcon;
    final int closeBackground;
    final float closeOpacity;
    final int closeSize;
    final String imageScaleType;
    final String imageTransitionType;
    final long imageDisplayDuration;
    final Map<String, Map<String, Object>> elements;

    private InterstitialDesignConfig(Builder builder) {
        buttonBackground = builder.buttonBackground;
        buttonText = builder.buttonText;
        buttonBorder = builder.buttonBorder;
        buttonBorderWidth = builder.buttonBorderWidth;
        buttonRadius = builder.buttonRadius;
        buttonTextSize = builder.buttonTextSize;
        buttonFontWeight = builder.buttonFontWeight;
        buttonPadding = builder.buttonPadding;
        headlineColor = builder.headlineColor;
        descriptionColor = builder.descriptionColor;
        headlineSize = builder.headlineSize;
        descriptionSize = builder.descriptionSize;
        headlineWeight = builder.headlineWeight;
        textAlign = builder.textAlign;
        lineHeight = builder.lineHeight;
        backgroundColor = builder.backgroundColor;
        gradientStart = builder.gradientStart;
        gradientEnd = builder.gradientEnd;
        gradientDirection = builder.gradientDirection;
        gradientEnabled = builder.gradientEnabled;
        overlayColor = builder.overlayColor;
        overlayOpacity = builder.overlayOpacity;
        badgeBackground = builder.badgeBackground;
        badgeText = builder.badgeText;
        badgeRadius = builder.badgeRadius;
        badgeTextSize = builder.badgeTextSize;
        closeIcon = builder.closeIcon;
        closeBackground = builder.closeBackground;
        closeOpacity = builder.closeOpacity;
        closeSize = builder.closeSize;
        imageScaleType = builder.imageScaleType;
        imageTransitionType = builder.imageTransitionType;
        imageDisplayDuration = builder.imageDisplayDuration;
        elements = builder.elements;
    }

    static InterstitialDesignConfig from(Object value) {
        Builder builder = new Builder();
        if (!(value instanceof Map)) return builder.build();
        Map<?, ?> root = (Map<?, ?>) value;
        apply(root, "button", builder::applyButton);
        apply(root, "typography", builder::applyTypography);
        apply(root, "background", builder::applyBackground);
        apply(root, "badge", builder::applyBadge);
        apply(root, "closeButton", builder::applyClose);
        apply(root, "animation", builder::applyAnimation);
        apply(root, "elements", builder::applyElements);
        return builder.build();
    }

    private static void apply(Map<?, ?> root, String name, java.util.function.Consumer<Map<?, ?>> consumer) {
        Object value = root.get(name);
        if (value instanceof Map) consumer.accept((Map<?, ?>) value);
    }

    private static int color(Object value, int fallback) {
        if (!(value instanceof String)) return fallback;
        try {
            return Color.parseColor((String) value);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static int number(Object value, int fallback, int min, int max) {
        if (!(value instanceof Number)) return fallback;
        int number = ((Number) value).intValue();
        return Math.max(min, Math.min(max, number));
    }

    private static float decimal(Object value, float fallback, float min, float max) {
        if (!(value instanceof Number)) return fallback;
        float number = ((Number) value).floatValue();
        return Math.max(min, Math.min(max, number));
    }

    private static boolean bool(Object value, boolean fallback) {
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    private static final class Builder {
        int buttonBackground = 0xFF4169F5;
        int buttonText = 0xFFFFFFFF;
        int buttonBorder = 0xFF4169F5;
        int buttonBorderWidth;
        int buttonRadius = 14;
        int buttonTextSize = 14;
        int buttonFontWeight = 700;
        int buttonPadding = 12;
        int headlineColor = 0xFFFFFFFF;
        int descriptionColor = 0xE6FFFFFF;
        int headlineSize = 26;
        int descriptionSize = 13;
        int headlineWeight = 800;
        int textAlign = android.view.Gravity.START;
        float lineHeight = 1.35f;
        int backgroundColor = 0xFF172033;
        int gradientStart = 0xFF4169F5;
        int gradientEnd = 0xFF20B78A;
        int gradientDirection = 135;
        boolean gradientEnabled;
        int overlayColor = 0xFF172033;
        float overlayOpacity = .55f;
        int badgeBackground = 0xCC172033;
        int badgeText = 0xFFFFFFFF;
        int badgeRadius = 7;
        int badgeTextSize = 5;
        int closeIcon = 0xFFFFFFFF;
        int closeBackground = 0xFF172033;
        float closeOpacity = .60f;
        int closeSize = 12;
        String imageScaleType = "cover";
        String imageTransitionType = "crossfade";
        long imageDisplayDuration = 5000L;
        final Map<String, Map<String, Object>> elements = new java.util.HashMap<>();

        void applyButton(Map<?, ?> value) {
            buttonBackground = color(value.get("backgroundColor"), buttonBackground);
            buttonText = color(value.get("textColor"), buttonText);
            buttonBorder = color(value.get("borderColor"), buttonBorder);
            buttonBorderWidth = number(value.get("borderWidth"), buttonBorderWidth, 0, 8);
            buttonRadius = number(value.get("borderRadius"), buttonRadius, 0, 40);
            buttonTextSize = number(value.get("fontSize"), buttonTextSize, 10, 26);
            buttonPadding = number(value.get("padding"), buttonPadding, 4, 24);
            Object weight = value.get("fontWeight");
            if (weight != null) buttonFontWeight = number(weight, buttonFontWeight, 600, 800);
        }

        void applyTypography(Map<?, ?> value) {
            headlineColor = color(value.get("headlineColor"), headlineColor);
            descriptionColor = color(value.get("descriptionColor"), descriptionColor);
            headlineSize = number(value.get("headlineSize"), headlineSize, 14, 42);
            descriptionSize = number(value.get("descriptionSize"), descriptionSize, 9, 24);
            headlineWeight = number(value.get("headlineWeight"), headlineWeight, 600, 800);
            lineHeight = decimal(value.get("lineHeight"), lineHeight, 1f, 2f);
            Object alignment = value.get("textAlign");
            if ("center".equals(alignment)) textAlign = android.view.Gravity.CENTER;
            else if ("right".equals(alignment)) textAlign = android.view.Gravity.END;
            else textAlign = android.view.Gravity.START;
        }

        void applyBackground(Map<?, ?> value) {
            backgroundColor = color(value.get("color"), backgroundColor);
            gradientStart = color(value.get("gradientStart"), gradientStart);
            gradientEnd = color(value.get("gradientEnd"), gradientEnd);
            gradientEnabled = bool(value.get("gradientEnabled"), gradientEnabled);
            overlayColor = color(value.get("overlayColor"), overlayColor);
            overlayOpacity = decimal(value.get("overlayOpacity"), overlayOpacity * 100f, 0f, 100f) / 100f;
            Object direction = value.get("gradientDirection");
            if ("90deg".equals(direction)) gradientDirection = 90;
            else if ("180deg".equals(direction)) gradientDirection = 180;
            else gradientDirection = 135;
        }

        void applyAnimation(Map<?, ?> value) {
            Object scale = value.get("imageScaleType");
            if ("contain".equals(scale) || "fill".equals(scale)) imageScaleType = (String) scale;
            Object transition = value.get("imageTransitionType");
            if ("slideLeft".equals(transition) || "slideRight".equals(transition)
                    || "zoom".equals(transition) || "panZoom".equals(transition)
                    || "crossfade".equals(transition)) imageTransitionType = (String) transition;
            imageDisplayDuration = number(value.get("imageDisplayDuration"),
                    (int) imageDisplayDuration, 1500, 30000);
        }

        void applyElements(Map<?, ?> value) {
            for (Object key : value.keySet()) {
                Object item = value.get(key);
                if (item instanceof Map) {
                    Map<String, Object> element = new java.util.HashMap<>();
                    for (Object entryKey : ((Map<?, ?>) item).keySet()) {
                        element.put(String.valueOf(entryKey), ((Map<?, ?>) item).get(entryKey));
                    }
                    elements.put(String.valueOf(key), element);
                }
            }
        }

        void applyBadge(Map<?, ?> value) {
            badgeBackground = color(value.get("backgroundColor"), badgeBackground);
            badgeText = color(value.get("textColor"), badgeText);
            badgeRadius = number(value.get("borderRadius"), badgeRadius, 0, 30);
            badgeTextSize = number(value.get("fontSize"), badgeTextSize, 4, 16);
        }

        void applyClose(Map<?, ?> value) {
            closeIcon = color(value.get("iconColor"), closeIcon);
            closeBackground = color(value.get("backgroundColor"), closeBackground);
            closeOpacity = decimal(value.get("backgroundOpacity"), closeOpacity * 100f, 0f, 100f) / 100f;
            closeSize = number(value.get("size"), closeSize, 12, 48);
        }

        InterstitialDesignConfig build() {
            return new InterstitialDesignConfig(this);
        }
    }
}
