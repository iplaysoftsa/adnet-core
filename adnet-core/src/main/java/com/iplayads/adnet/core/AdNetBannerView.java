package com.iplayads.adnet.core;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.squareup.picasso.Callback;
import com.squareup.picasso.Picasso;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdNetBannerView extends FrameLayout {
    private static final String TAG = "AdNetBannerView";
    private static final String FIREBASE_APP_NAME = "iPlayAdsNetwork";
    private static final String FIREBASE_API_KEY = "AIzaSyA-3XQaGoV67fiuc4Ld2LzJrEL4Xy1Zt3E";
    private static final String FIREBASE_APPLICATION_ID = "1:140123343979:web:ae6ff326aacf0a4dbff52e";
    private static final String FIREBASE_PROJECT_ID = "iplayadnet";
    private static final String FIREBASE_MESSAGING_SENDER_ID = "140123343979";
    private static final String FIREBASE_STORAGE_BUCKET = "iplayadnet.firebasestorage.app";
    private static final String WORKSPACE_ID = "main";
    private static final String FORMAT_BANNER = "Banner";

    private final ImageView imageView;
    private final FrameLayout overlay;
    private final TextView adTitle;
    private final TextView adDescription;
    private final TextView callToAction;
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
        setBackground(roundedBackground(0x00000000, dp(18)));
        setClipToOutline(true);
        setMinimumHeight(dp(90));

        imageView = new ImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setContentDescription("Advertisement. Install.");
        imageView.setVisibility(GONE);
        addView(imageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        overlay = new FrameLayout(context);
        GradientDrawable scrim = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xD90B1428, 0x000B1428}
        );
        overlay.setBackground(scrim);
        overlay.setVisibility(GONE);
        overlay.setClickable(false);
        addView(overlay, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        TextView sponsoredLabel = new TextView(context);
        sponsoredLabel.setText("SPONSORED");
        sponsoredLabel.setTextColor(0xFFFFFFFF);
        sponsoredLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        sponsoredLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        sponsoredLabel.setLetterSpacing(0.08f);
        sponsoredLabel.setPadding(dp(7), dp(3), dp(7), dp(3));
        sponsoredLabel.setBackground(roundedBackground(0x660B1428, dp(6)));
        FrameLayout.LayoutParams labelParams = new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START
        );
        labelParams.setMargins(dp(14), dp(12), 0, 0);
        overlay.addView(sponsoredLabel, labelParams);

        LinearLayout textContainer = new LinearLayout(context);
        textContainer.setOrientation(LinearLayout.VERTICAL);
        textContainer.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams textParams = new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.MATCH_PARENT,
                Gravity.START
        );
        textParams.setMargins(dp(14), dp(20), dp(112), dp(8));
        overlay.addView(textContainer, textParams);

        adTitle = new TextView(context);
        adTitle.setText("Discover more");
        adTitle.setTextColor(0xFFFFFFFF);
        adTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        adTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        adTitle.setMaxLines(1);
        adTitle.setEllipsize(TextUtils.TruncateAt.END);
        textContainer.addView(adTitle, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));

        adDescription = new TextView(context);
        adDescription.setTextColor(0xE6FFFFFF);
        adDescription.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        adDescription.setMaxLines(1);
        adDescription.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        );
        descriptionParams.topMargin = dp(3);
        textContainer.addView(adDescription, descriptionParams);

        callToAction = new TextView(context);
        callToAction.setText("Install");
        callToAction.setTextColor(0xFF2449C6);
        callToAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        callToAction.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        callToAction.setGravity(Gravity.CENTER);
        callToAction.setPadding(dp(14), dp(8), dp(14), dp(8));
        callToAction.setBackground(roundedBackground(0xFFFFFFFF, dp(18)));
        FrameLayout.LayoutParams actionParams = new FrameLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL
        );
        actionParams.setMargins(0, 0, dp(14), 0);
        overlay.addView(callToAction, actionParams);

        progressBar = new ProgressBar(context);
        LayoutParams progressParams = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        addView(progressBar, progressParams);
        progressBar.setVisibility(GONE);

        if (attrs != null) {
            android.content.res.TypedArray attributes = context.obtainStyledAttributes(
                    attrs,
                    R.styleable.AdNetBannerView,
                    defStyleAttr,
                    0
            );
            String placementId;
            try {
                placementId = attributes.getString(R.styleable.AdNetBannerView_adnetPlacementId);
                String actionText = attributes.getString(R.styleable.AdNetBannerView_adnetCallToActionText);
                if (actionText != null && !actionText.trim().isEmpty()) {
                    callToAction.setText(actionText.trim());
                }
            } finally {
                attributes.recycle();
            }
            if (placementId != null && !placementId.trim().isEmpty() && !isInEditMode()) {
                String xmlPlacementId = placementId.trim();
                post(() -> loadAd(xmlPlacementId));
            }
        }
    }

    public void setAdListener(AdListener listener) {
        adListener = listener;
    }

    public void loadAd(String placementId) {
        long requestId = ++requestSequence;
        if (placementId == null || placementId.trim().isEmpty()) {
            hideAd();
            notifyFailure("Enter the unique placement ID assigned in the developer dashboard.");
            return;
        }
        String requestedPlacementId = placementId.trim();
        if (!requestedPlacementId.matches("ADP-ID-[0-9]{7}-[0-9]{5}-[0-9]{5}")) {
            hideAd();
            notifyFailure("Use the ADP-ID placement ID assigned in the developer dashboard.");
            return;
        }

        resetBannerAnimation();
        imageView.setVisibility(GONE);
        overlay.setVisibility(GONE);
        setOnClickListener(null);
        progressBar.setVisibility(VISIBLE);
        setVisibility(VISIBLE);
        reportEvent("request", requestedPlacementId, null);

        try {
            getAdsFirestore(getContext())
                    .collection("iplayAds")
                    .document(WORKSPACE_ID)
                    .collection("publicAds")
                    .whereEqualTo("appPackageName", getContext().getPackageName())
                    .whereEqualTo("placementId", requestedPlacementId)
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
                        displayAd(snapshot.getDocuments().get(0), requestedPlacementId, requestId);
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

    private void displayAd(DocumentSnapshot ad, String placementId, long requestId) {
        String imageUrl = ad.getString("imageUrl");
        if (!isWebUrl(imageUrl)) {
            hideAd();
            notifyFailure("The ad has no valid HTTPS or HTTP image URL.");
            return;
        }

        String adText = ad.getString("adText");
        String adDescriptionText = ad.getString("adDescription");
        adTitle.setText(adText == null || adText.trim().isEmpty() ? "Discover more" : adText.trim());
        adDescription.setText(adDescriptionText == null ? "" : adDescriptionText.trim());
        adDescription.setVisibility(adDescriptionText == null || adDescriptionText.trim().isEmpty() ? GONE : VISIBLE);

        String clickUrl = ad.getString("clickUrl");
        if (isWebUrl(clickUrl)) {
            setOnClickListener(view -> openClickUrl(clickUrl, placementId, ad.getId()));
            callToAction.setVisibility(VISIBLE);
        } else {
            setOnClickListener(null);
            callToAction.setVisibility(GONE);
        }
        Picasso.get()
                .load(imageUrl)
                .into(imageView, new Callback() {
                    @Override
                    public void onSuccess() {
                        if (requestId != requestSequence) return;
                        progressBar.setVisibility(GONE);
                        imageView.setAlpha(0f);
                        imageView.setScaleX(1.025f);
                        imageView.setScaleY(1.025f);
                        imageView.setVisibility(VISIBLE);
                        imageView.animate()
                                .alpha(1f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(360)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        overlay.setAlpha(0f);
                        overlay.setTranslationY(dp(6));
                        overlay.setVisibility(VISIBLE);
                        overlay.animate()
                                .alpha(1f)
                                .translationY(0f)
                                .setStartDelay(60)
                                .setDuration(320)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                        if (callToAction.getVisibility() == VISIBLE) {
                            callToAction.setScaleX(0.94f);
                            callToAction.setScaleY(0.94f);
                            callToAction.animate()
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .setStartDelay(120)
                                    .setDuration(260)
                                    .setInterpolator(new DecelerateInterpolator())
                                    .start();
                        }
                        reportEvent("impression", placementId, ad.getId());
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

    private void openClickUrl(String clickUrl, String placementId, String adId) {
        if (!isWebUrl(clickUrl)) {
            notifyFailure("The ad has no valid HTTPS or HTTP click URL.");
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(clickUrl.trim()));
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            getContext().startActivity(intent);
            reportEvent("click", placementId, adId);
            if (adListener != null) adListener.onAdClicked();
        } catch (ActivityNotFoundException error) {
            notifyFailure("No browser app can open this ad's click URL.");
        } catch (SecurityException error) {
            notifyFailure(error.getLocalizedMessage());
        }
    }

    private void reportEvent(String eventType, String placementId, String adId) {
        try {
            String countryCode = Locale.getDefault().getCountry().toUpperCase(Locale.US);
            if (!countryCode.matches("[A-Z]{2}")) countryCode = "ZZ";
            Map<String, Object> event = new HashMap<>();
            event.put("eventType", eventType);
            event.put("packageName", getContext().getPackageName());
            event.put("placementId", placementId);
            event.put("countryCode", countryCode);
            event.put("timestamp", FieldValue.serverTimestamp());
            if (adId != null) event.put("adId", adId);
            getAdsFirestore(getContext())
                    .collection("iplayAds")
                    .document(WORKSPACE_ID)
                    .collection("adEvents")
                    .add(event)
                    .addOnFailureListener(error -> Log.e(TAG, "Failed to record " + eventType + " event.", error));
        } catch (IllegalStateException error) {
            Log.e(TAG, "Firebase is unavailable; could not record " + eventType + " event.", error);
        }
    }

    private static FirebaseFirestore getAdsFirestore(Context context) {
        FirebaseApp firebaseApp;
        synchronized (AdNetBannerView.class) {
            try {
                firebaseApp = FirebaseApp.getInstance(FIREBASE_APP_NAME);
            } catch (IllegalStateException notInitialized) {
                FirebaseOptions options = new FirebaseOptions.Builder()
                        .setApiKey(FIREBASE_API_KEY)
                        .setApplicationId(FIREBASE_APPLICATION_ID)
                        .setProjectId(FIREBASE_PROJECT_ID)
                        .setGcmSenderId(FIREBASE_MESSAGING_SENDER_ID)
                        .setStorageBucket(FIREBASE_STORAGE_BUCKET)
                        .build();
                firebaseApp = FirebaseApp.initializeApp(
                        context.getApplicationContext(),
                        options,
                        FIREBASE_APP_NAME
                );
                if (firebaseApp == null) {
                    throw new IllegalStateException("Could not initialize the iPlay Ads Firebase app.");
                }
            }
        }
        if (!FIREBASE_PROJECT_ID.equals(firebaseApp.getOptions().getProjectId())) {
            throw new IllegalStateException("The iPlay Ads Firebase app is configured for a different project.");
        }
        return FirebaseFirestore.getInstance(firebaseApp);
    }

    private boolean isWebUrl(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        Uri uri = Uri.parse(value.trim());
        String scheme = uri.getScheme();
        return ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                && uri.getHost() != null;
    }

    private void hideAd() {
        resetBannerAnimation();
        progressBar.setVisibility(GONE);
        imageView.setVisibility(GONE);
        overlay.setVisibility(GONE);
        setOnClickListener(null);
        setVisibility(GONE);
    }

    private void resetBannerAnimation() {
        imageView.animate().cancel();
        overlay.animate().cancel();
        callToAction.animate().cancel();
        imageView.setAlpha(1f);
        imageView.setScaleX(1f);
        imageView.setScaleY(1f);
        overlay.setAlpha(1f);
        overlay.setTranslationY(0f);
        callToAction.setScaleX(1f);
        callToAction.setScaleY(1f);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable roundedBackground(int color, float radiusDp) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radiusDp));
        return background;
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
