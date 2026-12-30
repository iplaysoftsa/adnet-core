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
    final String ctaChoice;
    final String primaryCta;
    final String secondaryCta;
    final String primaryClickUrl;
    final String secondaryClickUrl;
    final boolean interactive;

    InterstitialAdContent(String id, String mediaUrl, String headline, String description,
                          String cta, String clickUrl, boolean interactive) {
        this(id, mediaUrl, Collections.singletonList(mediaUrl), headline, description, cta, clickUrl,
                interactive, "primary", cta, "Learn more", clickUrl, clickUrl);
    }

    InterstitialAdContent(String id, String mediaUrl, List<String> mediaUrls, String headline,
                          String description, String cta, String clickUrl, boolean interactive) {
        this(id, mediaUrl, mediaUrls, headline, description, cta, clickUrl, interactive,
                "primary", cta, "Learn more", clickUrl, clickUrl);
    }

    InterstitialAdContent(String id, String mediaUrl, List<String> mediaUrls, String headline,
                          String description, String cta, String clickUrl, boolean interactive,
                          String ctaChoice, String primaryCta, String secondaryCta,
                          String primaryClickUrl, String secondaryClickUrl) {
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
        this.ctaChoice = ctaChoice == null ? "primary" : ctaChoice;
        this.primaryCta = primaryCta == null ? cta : primaryCta;
        this.secondaryCta = secondaryCta == null ? "Learn more" : secondaryCta;
        this.primaryClickUrl = primaryClickUrl == null ? clickUrl : primaryClickUrl;
        this.secondaryClickUrl = secondaryClickUrl == null ? clickUrl : secondaryClickUrl;
    }

    boolean isVideo() {
        if (mediaUrl == null) return false;
        String path = Uri.parse(mediaUrl).getPath();
        return path != null && path.toLowerCase().endsWith(".mp4");
    }
}
