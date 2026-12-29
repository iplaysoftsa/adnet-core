package com.iplayads.adnet.core;

import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.os.Handler;
import android.os.Looper;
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

import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@OptIn(markerClass = UnstableApi.class)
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
    private static final long ROTATION_INTERVAL_MS = 8_000L;
    private static final long VIDEO_REPLAY_DELAY_MS = 5_000L;
    private static final long IMAGE_ZOOM_PHASE_DURATION_MS = 4_000L;
    private static final long TRANSITION_DURATION_MS = 400L;

    private final ImageView imageView;
    private final ImageView previousImageView;
    private final FrameLayout overlay;
    private final VideoAdPresentation videoPresentation;
    private final TextView adTitle;
    private final TextView adDescription;
    private final TextView callToAction;
    private final ProgressBar progressBar;
    private final boolean lowRamDevice;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AdRotation<DocumentSnapshot> adRotation =
            new AdRotation<>(DocumentSnapshot::getId);
    private final Runnable rotateRunnable = this::rotateToNextAd;
    private final Runnable imageZoomInRunnable = this::animateImageZoomIn;
    private final Runnable imageZoomOutRunnable = this::animateImageZoomOut;
    private final AccelerateDecelerateInterpolator imageZoomInterpolator =
            new AccelerateDecelerateInterpolator();
    private AdListener adListener;
    private long requestSequence;
    private String currentPlacementId;
    private String currentAdId;
    private String requestedPlacementId;
    private String pendingTitle;
    private String pendingDescription;
    private boolean currentMediaIsVideo;
    private boolean videoPlaybackFinished;
    private boolean imageZoomRunning;
    private boolean rotationScheduled;
    private boolean inventoryRequestPending;
    private boolean imageRequestPending;
    private boolean reloadAfterAttach;
    private boolean adContentRevealed;
    private boolean impressionRecordedForCurrentDisplay;
    private boolean loadedCallbackReported;

    public AdNetBannerView(Context context) {
        this(context, null);
    }

    public AdNetBannerView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AdNetBannerView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        ActivityManager activityManager =
                (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        lowRamDevice = activityManager != null && activityManager.isLowRamDevice();
        setBackground(roundedBackground(0x00000000, dp(12)));
        setClipToOutline(true);
        setMinimumHeight(dp(90));

        imageView = new ImageView(context);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setContentDescription("Advertisement. Install.");
        imageView.setVisibility(GONE);
        addView(imageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        previousImageView = new ImageView(context);
        previousImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        previousImageView.setVisibility(GONE);
        addView(previousImageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        overlay = new FrameLayout(context);
        GradientDrawable scrim = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xD90B1428, 0x000B1428}
        );
        overlay.setBackground(scrim);
        overlay.setVisibility(GONE);
        overlay.setClickable(false);
        addView(overlay, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        videoPresentation = new VideoAdPresentation(context);
        videoPresentation.setVisibility(GONE);
        addView(videoPresentation, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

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
        callToAction.setText("OPEN APP");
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

        videoPresentation.setListener(new VideoAdPresentation.Listener() {
            @Override
            public void onVideoVisible() {
                if (!currentMediaIsVideo) return;
                videoPresentation.animate()
                        .alpha(1f)
                        .setDuration(TRANSITION_DURATION_MS)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            imageView.setVisibility(GONE);
                            previousImageView.setVisibility(GONE);
                            previousImageView.setImageDrawable(null);
                            overlay.setVisibility(GONE);
                        })
                        .start();
                progressBar.setVisibility(GONE);
                markCreativeVisible();
            }

            @Override
            public void onVideoFinished() {
                if (!currentMediaIsVideo) return;
                videoPlaybackFinished = true;
                scheduleVideoRotation();
            }
        });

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
        stopRotation();
        Picasso.get().cancelRequest(imageView);
        inventoryRequestPending = false;
        imageRequestPending = false;
        reloadAfterAttach = false;
        requestedPlacementId = null;
        adRotation.setItems(new ArrayList<>());
        videoPresentation.stop();
        videoPresentation.setVisibility(GONE);
        currentPlacementId = null;
        currentAdId = null;
        adContentRevealed = false;
        impressionRecordedForCurrentDisplay = false;
        loadedCallbackReported = false;
        videoPlaybackFinished = false;
        if (placementId == null || placementId.trim().isEmpty()) {
            hideAd();
            notifyFailure("Enter the unique placement ID assigned in the developer dashboard.");
            return;
        }
        this.requestedPlacementId = requestedPlacementId;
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
            inventoryRequestPending = true;
            getAdsFirestore(getContext())
                    .collection("iplayAds")
                    .document(WORKSPACE_ID)
                    .collection("publicAds")
                    .whereEqualTo("appPackageName", getContext().getPackageName())
                    .whereEqualTo("placementId", requestedPlacementId)
                    .whereEqualTo("format", FORMAT_BANNER)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (requestId != requestSequence) return;
                        inventoryRequestPending = false;
                        if (!isAttachedToWindow()) {
                            reloadAfterAttach = true;
                            return;
                        }
                        if (snapshot.isEmpty()) {
                            adRotation.setItems(new ArrayList<>());
                            hideAd();
                            notifyFailure("No matching banner ad is available for this placement.");
                            return;
                        }
                        adRotation.setItems(snapshot.getDocuments());
                        displayAd(adRotation.next(), requestedPlacementId, requestId);
                    })
                    .addOnFailureListener(error -> {
                        if (requestId != requestSequence) return;
                        inventoryRequestPending = false;
                        if (!isAttachedToWindow()) {
                            reloadAfterAttach = true;
                            return;
                        }
                        hideAd();
                        notifyFailure(error.getLocalizedMessage());
                    });
        } catch (IllegalStateException error) {
            if (requestId != requestSequence) return;
            inventoryRequestPending = false;
            hideAd();
            notifyFailure(error.getLocalizedMessage());
        }
    }

    private void displayAd(DocumentSnapshot ad, String placementId, long requestId) {
        stopRotation();
        stopImageZoomAnimation();
        boolean transitioningFromVideo = currentMediaIsVideo;
        if (adContentRevealed) beginAdTransition();
        currentPlacementId = placementId;
        currentAdId = ad.getId();
        adContentRevealed = false;
        impressionRecordedForCurrentDisplay = false;
        loadedCallbackReported = false;
        videoPlaybackFinished = false;

        String creativeUrl = ad.getString("imageUrl");
        boolean isVideo = isMp4Url(creativeUrl);
        if (!isWebUrl(creativeUrl)) {
            hideAd();
            notifyFailure(isVideo
                    ? "The ad has no valid HTTPS or HTTP video URL."
                    : "The ad has no valid HTTPS or HTTP image URL.");
            return;
        }

        String adText = ad.getString("adText");
        String adDescriptionText = ad.getString("adDescription");
        pendingTitle = adText == null || adText.trim().isEmpty() ? "Discover more" : adText.trim();
        pendingDescription = adDescriptionText == null ? "" : adDescriptionText.trim();

        String clickUrl = ad.getString("clickUrl");
        if (isWebUrl(clickUrl)) {
            View.OnClickListener clickListener =
                    view -> openClickUrl(clickUrl, placementId, ad.getId());
            setOnClickListener(clickListener);
            callToAction.setOnClickListener(clickListener);
            callToAction.setText(normalizeCallToAction(callToAction.getText().toString()));
            callToAction.setVisibility(VISIBLE);
        } else {
            setOnClickListener(null);
            callToAction.setOnClickListener(null);
            callToAction.setVisibility(GONE);
        }
        currentMediaIsVideo = isVideo;
        if (isVideo) {
            videoPresentation.setAlpha(0f);
            videoPresentation.setVisibility(VISIBLE);
            videoPresentation.bringToFront();
            progressBar.setVisibility(GONE);
            videoPresentation.play(
                    ad.getId(),
                    creativeUrl,
                    pendingTitle,
                    pendingDescription,
                    callToAction.getText().toString(),
                    isWebUrl(clickUrl)
                            ? view -> openClickUrl(clickUrl, placementId, ad.getId())
                            : null
            );
            return;
        }

        if (transitioningFromVideo) {
            videoPresentation.pause();
        } else {
            videoPresentation.stop();
            videoPresentation.setVisibility(GONE);
            videoPresentation.setAlpha(1f);
        }
        imageView.bringToFront();
        previousImageView.bringToFront();
        overlay.bringToFront();
        progressBar.bringToFront();
        imageView.setVisibility(INVISIBLE);
        imageRequestPending = true;
        Picasso.get()
                .load(creativeUrl)
                .fit()
                .centerCrop()
                .into(imageView, new Callback() {
                    @Override
                    public void onSuccess() {
                        if (requestId != requestSequence) return;
                        imageRequestPending = false;
                        if (!isAttachedToWindow()) {
                            reloadAfterAttach = true;
                            return;
                        }
                        imageView.setAlpha(0f);
                        imageView.setTranslationX(0f);
                        float startScale = lowRamDevice ? 1f : 1.04f;
                        imageView.setScaleX(startScale);
                        imageView.setScaleY(startScale);
                        imageView.setVisibility(VISIBLE);
                        if (transitioningFromVideo) {
                            videoPresentation.animate()
                                    .alpha(0f)
                                    .setDuration(TRANSITION_DURATION_MS)
                                    .setInterpolator(new DecelerateInterpolator())
                                    .withEndAction(() -> {
                                        videoPresentation.stop();
                                        videoPresentation.setVisibility(GONE);
                                        videoPresentation.setAlpha(1f);
                                    })
                                    .start();
                        }
                        imageView.animate()
                                .alpha(1f)
                                .scaleX(lowRamDevice ? 1f : 1.02f)
                                .scaleY(lowRamDevice ? 1f : 1.02f)
                                .setDuration(TRANSITION_DURATION_MS)
                                .setInterpolator(new DecelerateInterpolator())
                                .withEndAction(AdNetBannerView.this::startImageZoomAnimation)
                                .start();
                        if (previousImageView.getVisibility() == VISIBLE) {
                            previousImageView.animate()
                                    .alpha(0f)
                                    .setDuration(TRANSITION_DURATION_MS)
                                    .setInterpolator(new DecelerateInterpolator())
                                    .withEndAction(() -> {
                                        previousImageView.setVisibility(GONE);
                                        previousImageView.setImageDrawable(null);
                                        previousImageView.setAlpha(1f);
                                        previousImageView.setTranslationX(0f);
                                    })
                                    .start();
                        }
                        revealAdContent(placementId, ad.getId(), requestId);
                    }

                    @Override
                    public void onError(Exception error) {
                        if (requestId != requestSequence) return;
                        imageRequestPending = false;
                        if (!isAttachedToWindow()) {
                            reloadAfterAttach = true;
                            return;
                        }
                        hideAd();
                        notifyFailure(error.getLocalizedMessage());
                    }
                });
    }

    private void revealAdContent(String placementId, String adId, long requestId) {
        if (requestId != requestSequence || adContentRevealed) return;
        adTitle.setText(pendingTitle);
        adDescription.setText(pendingDescription);
        adDescription.setVisibility(pendingDescription.isEmpty() ? GONE : VISIBLE);
        progressBar.setVisibility(GONE);
        overlay.setAlpha(0f);
        overlay.setTranslationY(0f);
        overlay.setTranslationX(0f);
        overlay.setVisibility(VISIBLE);
        overlay.animate()
                .alpha(1f)
                .setDuration(TRANSITION_DURATION_MS)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        adTitle.setAlpha(0f);
        adTitle.setTranslationY(dp(16));
        adTitle.setScaleX(0.97f);
        adTitle.setScaleY(0.97f);
        adTitle.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(60)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        if (adDescription.getVisibility() == VISIBLE) {
            adDescription.setAlpha(0f);
            adDescription.setTranslationY(dp(10));
            adDescription.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(170)
                    .setDuration(360)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
        if (callToAction.getVisibility() == VISIBLE) {
            callToAction.setAlpha(0f);
            callToAction.setScaleX(0.92f);
            callToAction.setScaleY(0.92f);
            callToAction.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(530)
                    .setDuration(350)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
        markCreativeVisible();
        scheduleRotation();
    }

    private void markCreativeVisible() {
        adContentRevealed = true;
        mainHandler.post(this::recordImpressionIfVisible);
        if (adListener != null && !loadedCallbackReported) {
            loadedCallbackReported = true;
            adListener.onAdLoaded();
        }
    }

    private void beginAdTransition() {
        imageView.animate().cancel();
        previousImageView.animate().cancel();
        overlay.animate().cancel();
        adTitle.animate().cancel();
        adDescription.animate().cancel();
        callToAction.animate().cancel();
        videoPresentation.animate().cancel();
        overlay.setAlpha(1f);
        overlay.setTranslationX(0f);
        overlay.setTranslationY(0f);
        adTitle.setAlpha(1f);
        adTitle.setTranslationY(0f);
        adTitle.setScaleX(1f);
        adTitle.setScaleY(1f);
        adDescription.setAlpha(1f);
        adDescription.setTranslationY(0f);
        callToAction.setAlpha(1f);
        callToAction.setScaleX(1f);
        callToAction.setScaleY(1f);
        if (!currentMediaIsVideo && imageView.getDrawable() != null) {
            previousImageView.setImageDrawable(null);
            previousImageView.setImageDrawable(imageView.getDrawable());
            previousImageView.setAlpha(1f);
            previousImageView.setTranslationX(0f);
            previousImageView.setVisibility(VISIBLE);
            previousImageView.bringToFront();
            overlay.bringToFront();
            progressBar.bringToFront();
        }
    }

    private void rotateToNextAd() {
        rotationScheduled = false;
        if (!canRotate() || currentPlacementId == null) return;
        DocumentSnapshot nextAd = adRotation.next();
        if (nextAd == null) return;
        if (currentMediaIsVideo && videoPlaybackFinished && videoPresentation.canReplay()
                && nextAd.getId().equals(currentAdId)) {
            videoPlaybackFinished = false;
            adContentRevealed = false;
            impressionRecordedForCurrentDisplay = false;
            loadedCallbackReported = false;
            videoPresentation.replay();
            return;
        }
        displayAd(nextAd, currentPlacementId, requestSequence);
    }

    private boolean canRotate() {
        return isAttachedToWindow() && hasWindowFocus() && isAdVisibleToUser();
    }

    private void scheduleRotation() {
        if (!adRotation.hasMultipleItems() || !canRotate() || rotationScheduled) return;
        if (!currentMediaIsVideo || videoPlaybackFinished) {
            rotationScheduled = true;
            mainHandler.postDelayed(rotateRunnable, ROTATION_INTERVAL_MS);
        }
    }

    private void startImageZoomAnimation() {
        if (imageZoomRunning || currentMediaIsVideo || imageView.getVisibility() != VISIBLE
                || !hasWindowFocus() || !isAdVisibleToUser()) return;
        imageZoomRunning = true;
        animateImageZoomIn();
    }

    private void animateImageZoomIn() {
        if (!canContinueImageZoom()) {
            stopImageZoomAnimation();
            return;
        }
        float peakScale = lowRamDevice ? 1.02f : 1.06f;
        imageView.animate()
                .scaleX(peakScale)
                .scaleY(peakScale)
                .setDuration(IMAGE_ZOOM_PHASE_DURATION_MS)
                .setInterpolator(imageZoomInterpolator)
                .withEndAction(imageZoomOutRunnable)
                .start();
    }

    private void animateImageZoomOut() {
        if (!canContinueImageZoom()) {
            stopImageZoomAnimation();
            return;
        }
        float baseScale = lowRamDevice ? 1f : 1.02f;
        imageView.animate()
                .scaleX(baseScale)
                .scaleY(baseScale)
                .setDuration(IMAGE_ZOOM_PHASE_DURATION_MS)
                .setInterpolator(imageZoomInterpolator)
                .withEndAction(imageZoomInRunnable)
                .start();
    }

    private boolean canContinueImageZoom() {
        return imageZoomRunning && !currentMediaIsVideo && imageView.getVisibility() == VISIBLE
                && hasWindowFocus() && isAdVisibleToUser();
    }

    private void stopImageZoomAnimation() {
        if (!imageZoomRunning) return;
        imageZoomRunning = false;
        imageView.animate().cancel();
        float baseScale = lowRamDevice ? 1f : 1.02f;
        imageView.setScaleX(baseScale);
        imageView.setScaleY(baseScale);
    }

    private void scheduleVideoRotation() {
        if (!currentMediaIsVideo || !videoPlaybackFinished || !canRotate() || rotationScheduled) return;
        if (!adRotation.hasMultipleItems() && !videoPresentation.canReplay()) return;
        rotationScheduled = true;
        mainHandler.postDelayed(rotateRunnable, VIDEO_REPLAY_DELAY_MS);
    }

    private void stopRotation() {
        mainHandler.removeCallbacks(rotateRunnable);
        rotationScheduled = false;
    }

    private boolean isAdVisibleToUser() {
        if (getVisibility() != VISIBLE || !isShown()) return false;
        Rect visibleBounds = new Rect();
        return getGlobalVisibleRect(visibleBounds) && visibleBounds.width() > 0 && visibleBounds.height() > 0;
    }

    private void recordImpressionIfVisible() {
        if (!adContentRevealed || impressionRecordedForCurrentDisplay || !isAdVisibleToUser()
                || currentPlacementId == null || currentAdId == null) return;
        impressionRecordedForCurrentDisplay = true;
        reportEvent("impression", currentPlacementId, currentAdId);
    }

    private String normalizeCallToAction(String configuredText) {
        String value = configuredText == null ? "" : configuredText.trim();
        String lowerCase = value.toLowerCase(Locale.US);
        if (lowerCase.contains("install")) return "INSTALL";
        if (lowerCase.contains("download")) return "DOWNLOAD NOW";
        if (lowerCase.isEmpty() || lowerCase.contains("open")) return "OPEN APP";
        return value.toUpperCase(Locale.US);
    }

    private boolean isMp4Url(String value) {
        if (!isWebUrl(value)) return false;
        String path = Uri.parse(value.trim()).getPath();
        return path != null && path.toLowerCase(Locale.US).endsWith(".mp4");
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateVisibilityState();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        updateVisibilityState();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        updateVisibilityState();
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        updateVisibilityState();
    }

    private void updateVisibilityState() {
        if (isAdVisibleToUser() && hasWindowFocus()) {
            mainHandler.post(this::recordImpressionIfVisible);
            if (currentMediaIsVideo) {
                if (videoPlaybackFinished) scheduleVideoRotation();
            } else {
                if (adContentRevealed) startImageZoomAnimation();
                scheduleRotation();
            }
        } else {
            stopRotation();
            stopImageZoomAnimation();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (reloadAfterAttach && requestedPlacementId != null) {
            reloadAfterAttach = false;
            loadAd(requestedPlacementId);
            return;
        }
        mainHandler.post(this::updateVisibilityState);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopRotation();
        stopImageZoomAnimation();
        mainHandler.removeCallbacks(imageZoomInRunnable);
        mainHandler.removeCallbacks(imageZoomOutRunnable);
        if (inventoryRequestPending || imageRequestPending) {
            ++requestSequence;
            inventoryRequestPending = false;
            imageRequestPending = false;
            reloadAfterAttach = requestedPlacementId != null;
            Picasso.get().cancelRequest(imageView);
        }
        settleAnimationsAfterDetach();
        super.onDetachedFromWindow();
    }

    private void settleAnimationsAfterDetach() {
        imageView.animate().cancel();
        previousImageView.animate().cancel();
        overlay.animate().cancel();
        adTitle.animate().cancel();
        adDescription.animate().cancel();
        callToAction.animate().cancel();
        videoPresentation.animate().cancel();
        if (!adContentRevealed) return;

        previousImageView.setVisibility(GONE);
        previousImageView.setImageDrawable(null);
        if (currentMediaIsVideo) {
            imageView.setVisibility(GONE);
            overlay.setVisibility(GONE);
            videoPresentation.setAlpha(1f);
            return;
        }

        imageView.setAlpha(1f);
        imageView.setTranslationX(0f);
        float baseScale = lowRamDevice ? 1f : 1.02f;
        imageView.setScaleX(baseScale);
        imageView.setScaleY(baseScale);
        overlay.setVisibility(VISIBLE);
        overlay.setAlpha(1f);
        overlay.setTranslationX(0f);
        overlay.setTranslationY(0f);
        adTitle.setAlpha(1f);
        adTitle.setTranslationY(0f);
        adTitle.setScaleX(1f);
        adTitle.setScaleY(1f);
        adDescription.setAlpha(1f);
        adDescription.setTranslationY(0f);
        callToAction.setAlpha(1f);
        callToAction.setScaleX(1f);
        callToAction.setScaleY(1f);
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

    static FirebaseFirestore getAdsFirestoreForInterstitial(Context context) {
        return getAdsFirestore(context);
    }

    private boolean isWebUrl(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        Uri uri = Uri.parse(value.trim());
        String scheme = uri.getScheme();
        return ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                && uri.getHost() != null;
    }

    private void hideAd() {
        stopRotation();
        resetBannerAnimation();
        Picasso.get().cancelRequest(imageView);
        inventoryRequestPending = false;
        imageRequestPending = false;
        videoPresentation.stop();
        videoPresentation.setVisibility(GONE);
        progressBar.setVisibility(GONE);
        imageView.setVisibility(GONE);
        previousImageView.setVisibility(GONE);
        previousImageView.setImageDrawable(null);
        overlay.setVisibility(GONE);
        setOnClickListener(null);
        callToAction.setOnClickListener(null);
        setVisibility(GONE);
        currentPlacementId = null;
        currentAdId = null;
        currentMediaIsVideo = false;
        videoPlaybackFinished = false;
        adContentRevealed = false;
        impressionRecordedForCurrentDisplay = false;
    }

    private void resetBannerAnimation() {
        stopImageZoomAnimation();
        imageView.animate().cancel();
        previousImageView.animate().cancel();
        overlay.animate().cancel();
        callToAction.animate().cancel();
        imageView.setAlpha(1f);
        imageView.setScaleX(1f);
        imageView.setScaleY(1f);
        imageView.setTranslationX(0f);
        previousImageView.setAlpha(1f);
        previousImageView.setTranslationX(0f);
        videoPresentation.animate().cancel();
        videoPresentation.setAlpha(1f);
        overlay.setAlpha(1f);
        overlay.setTranslationY(0f);
        overlay.setTranslationX(0f);
        adTitle.animate().cancel();
        adDescription.animate().cancel();
        adTitle.setAlpha(1f);
        adTitle.setTranslationY(0f);
        adTitle.setScaleX(1f);
        adTitle.setScaleY(1f);
        adDescription.setAlpha(1f);
        adDescription.setTranslationY(0f);
        callToAction.setScaleX(1f);
        callToAction.setScaleY(1f);
        callToAction.setAlpha(1f);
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
