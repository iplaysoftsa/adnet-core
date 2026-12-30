package com.iplayads.adnet.core;

import android.net.Uri;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class InterstitialAdContent {
    final String id;
    final String mediaUrl;
    final List<String> mediaUrls;
    final String headline;
    final String description;
    final String cta;
    final String clickUrl;
    final boolean interactive;

    InterstitialAdContent(String id, String mediaUrl, String headline, String description,
                          String cta, String clickUrl, boolean interactive) {
        this(id, mediaUrl, Collections.singletonList(mediaUrl), headline, description, cta, clickUrl, interactive);
    }

    InterstitialAdContent(String id, String mediaUrl, List<String> mediaUrls, String headline,
                          String description, String cta, String clickUrl, boolean interactive) {
        this.id = id;
        this.mediaUrl = mediaUrl;
        this.mediaUrls = new ArrayList<>();
        if (mediaUrls != null) {
            for (String url : mediaUrls) {
                if (url != null && !url.trim().isEmpty() && !this.mediaUrls.contains(url.trim())) {
                    this.mediaUrls.add(url.trim());
                }
            }
        }
        if (this.mediaUrls.isEmpty() && mediaUrl != null) this.mediaUrls.add(mediaUrl);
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
