package com.iplayads.adnet.core;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.squareup.picasso.Callback;
import com.squareup.picasso.Picasso;

public final class AdNetBannerView extends FrameLayout {
    private static final String TAG = "AdNetBannerView";
    private static final String WORKSPACE_ID = "main";
    private static final String FORMAT_BANNER = "Banner";

    private final ImageView imageView;
    private final ProgressBar progressBar;
    private AdListener adListener;
    private long requestSequence;

    public AdNetBannerView(Context context) {
        this(context, null);
    }

    public AdNetBannerView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AdNetBannerView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        imageView = new ImageView(context);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setContentDescription("Advertisement");
        imageView.setVisibility(GONE);
        addView(imageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        progressBar = new ProgressBar(context);
        LayoutParams progressParams = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        addView(progressBar, progressParams);
        progressBar.setVisibility(GONE);
    }

    public void setAdListener(AdListener listener) {
        adListener = listener;
    }

    public void loadAd(String placementId) {
        long requestId = ++requestSequence;
        if (placementId == null || placementId.trim().isEmpty()) {
            hideAd();
            notifyFailure("A non-empty placement ID is required.");
            return;
        }

        imageView.setVisibility(GONE);
        progressBar.setVisibility(VISIBLE);
        setVisibility(VISIBLE);

        try {
            FirebaseFirestore.getInstance()
                    .collection("iplayAds")
                    .document(WORKSPACE_ID)
                    .collection("publicAds")
                    .whereEqualTo("appPackageName", getContext().getPackageName())
                    .whereEqualTo("placementId", placementId.trim())
                    .whereEqualTo("format", FORMAT_BANNER)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (requestId != requestSequence) return;
                        if (snapshot.isEmpty()) {
                            hideAd();
                            notifyFailure("No matching banner ad is available for this placement.");
                            return;
                        }
                        displayAd(snapshot.getDocuments().get(0), requestId);
                    })
                    .addOnFailureListener(error -> {
                        if (requestId != requestSequence) return;
                        hideAd();
                        notifyFailure(error.getLocalizedMessage());
                    });
        } catch (IllegalStateException error) {
            if (requestId != requestSequence) return;
            hideAd();
            notifyFailure(error.getLocalizedMessage());
        }
    }

    private void displayAd(DocumentSnapshot ad, long requestId) {
        String imageUrl = ad.getString("imageUrl");
        if (!isWebUrl(imageUrl)) {
            hideAd();
            notifyFailure("The ad has no valid HTTPS or HTTP image URL.");
            return;
        }

        String clickUrl = ad.getString("clickUrl");
        if (isWebUrl(clickUrl)) {
            imageView.setOnClickListener(view -> openClickUrl(clickUrl));
            imageView.setClickable(true);
        } else {
            imageView.setOnClickListener(null);
            imageView.setClickable(false);
        }
        Picasso.get()
                .load(imageUrl)
                .into(imageView, new Callback() {
                    @Override
                    public void onSuccess() {
                        if (requestId != requestSequence) return;
                        progressBar.setVisibility(GONE);
                        imageView.setVisibility(VISIBLE);
                        if (adListener != null) adListener.onAdLoaded();
                    }

                    @Override
                    public void onError(Exception error) {
                        if (requestId != requestSequence) return;
                        hideAd();
                        notifyFailure(error.getLocalizedMessage());
                    }
                });
    }

    private void openClickUrl(String clickUrl) {
        if (!isWebUrl(clickUrl)) {
            notifyFailure("The ad has no valid HTTPS or HTTP click URL.");
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(clickUrl.trim()));
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            getContext().startActivity(intent);
            if (adListener != null) adListener.onAdClicked();
        } catch (ActivityNotFoundException error) {
            notifyFailure("No browser app can open this ad's click URL.");
        } catch (SecurityException error) {
            notifyFailure(error.getLocalizedMessage());
        }
    }

    private boolean isWebUrl(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        Uri uri = Uri.parse(value.trim());
        String scheme = uri.getScheme();
        return ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                && uri.getHost() != null;
    }

    private void hideAd() {
        progressBar.setVisibility(GONE);
        imageView.setVisibility(GONE);
        setVisibility(GONE);
    }

    private void notifyFailure(String message) {
        String detail = message == null || message.trim().isEmpty()
                ? "The banner ad could not be loaded."
                : message;
        if (adListener != null) {
            adListener.onAdFailedToLoad(detail);
        } else {
            Log.e(TAG, detail);
        }
    }

    public interface AdListener {
        void onAdLoaded();

        void onAdFailedToLoad(String message);

        void onAdClicked();
    }
}
