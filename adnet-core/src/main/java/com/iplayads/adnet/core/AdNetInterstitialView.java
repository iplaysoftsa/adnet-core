package com.iplayads.adnet.core;

import android.content.Context;
import android.net.Uri;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public class AdNetInterstitialView extends FrameLayout {
    private static final String WORKSPACE_ID = "main";
    private final FrameLayout creativeHost;
    private InterstitialCreativeRenderer renderer;
    private String placementId;
    private String activeAdId;

    public AdNetInterstitialView(Context context) { this(context, null); }
    public AdNetInterstitialView(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public AdNetInterstitialView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        creativeHost = new FrameLayout(context);
        addView(creativeHost, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setBackgroundColor(0xFF172033);
    }

    public void loadAd(String placementId) {
        this.placementId = placementId;
        FirebaseFirestore db = AdNetBannerView.getAdsFirestoreForInterstitial(getContext());
        db.collection("iplayAds").document(WORKSPACE_ID).collection("publicAds")
                .whereEqualTo("appPackageName", getContext().getPackageName())
                .whereEqualTo("placementId", placementId)
                .whereIn("format", java.util.Arrays.asList(
                        "Static Interstitial", "Video Interstitial", "Interactive Interstitial"))
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) return;
                    render(snapshot.getDocuments().get(0));
                });
    }

    private void render(DocumentSnapshot ad) {
        activeAdId = ad.getId();
        creativeHost.removeAllViews();
        releaseRenderer();
        List<String> mediaUrls = getStringList(ad.get("imageUrls"));
        String mediaUrl = ad.getString("imageUrl");
        if (mediaUrls.isEmpty() && mediaUrl != null) mediaUrls.add(mediaUrl);
        InterstitialAdContent content = new InterstitialAdContent(
                ad.getId(),
                mediaUrl,
                mediaUrls,
                ad.getString("adText"),
                ad.getString("adDescription"),
                ad.getString("cta") == null ? "OPEN APP" : ad.getString("cta"),
                ad.getString("clickUrl"),
                "Interactive Interstitial".equals(ad.getString("format")),
                ad.getString("ctaChoice"),
                ad.getString("primaryCta"),
                ad.getString("secondaryCta"),
                ad.getString("primaryClickUrl"),
                ad.getString("secondaryClickUrl"));
        InterstitialDesignConfig design = InterstitialDesignConfig.from(ad.get("designConfig"));
        String format = ad.getString("format");
        if ("Video Interstitial".equals(format)) {
            renderer = new VideoInterstitialRenderer();
        } else if ("Interactive Interstitial".equals(format)) {
            renderer = new InteractiveInterstitialRenderer();
        } else {
            renderer = new StaticInterstitialRenderer();
        }
        renderer.render(getContext(), creativeHost, content, design, this::close);
        setVisibility(VISIBLE);
    }

    public void close() {
        releaseRenderer();
        creativeHost.removeAllViews();
        setVisibility(GONE);
    }

    private void releaseRenderer() {
        if (renderer instanceof VideoInterstitialRenderer) {
            ((VideoInterstitialRenderer) renderer).release();
        }
        if (renderer instanceof StaticInterstitialRenderer) {
            ((StaticInterstitialRenderer) renderer).release();
        }
        renderer = null;
    }

    private List<String> getStringList(Object value) {
        List<String> urls = new java.util.ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item instanceof String && !((String) item).trim().isEmpty()) urls.add(((String) item).trim());
            }
        }
        return urls;
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseRenderer();
        super.onDetachedFromWindow();
    }
}
