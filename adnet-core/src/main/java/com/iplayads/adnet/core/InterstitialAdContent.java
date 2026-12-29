package com.iplayads.adnet.core;

import android.net.Uri;

final class InterstitialAdContent {
    final String id;
    final String mediaUrl;
    final String headline;
    final String description;
    final String cta;
    final String clickUrl;
    final boolean interactive;

    InterstitialAdContent(String id, String mediaUrl, String headline, String description,
                          String cta, String clickUrl, boolean interactive) {
        this.id = id;
        this.mediaUrl = mediaUrl;
        this.headline = headline;
        this.description = description;
        this.cta = cta;
        this.clickUrl = clickUrl;
        this.interactive = interactive;
    }

    boolean isVideo() {
        if (mediaUrl == null) return false;
        String path = Uri.parse(mediaUrl).getPath();
        return path != null && path.toLowerCase().endsWith(".mp4");
    }
}
