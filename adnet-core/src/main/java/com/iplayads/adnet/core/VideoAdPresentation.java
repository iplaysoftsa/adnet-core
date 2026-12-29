package com.iplayads.adnet.core;

import android.content.Context;
import android.app.ActivityManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.view.ViewPropertyAnimator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector;

import java.util.Locale;

@UnstableApi
final class VideoAdPresentation extends FrameLayout {
    private static final String TAG = "VideoAdPresentation";
    private static final long CTA_LEAD_TIME_MS = 4_000L;
    private static final long MAX_PLAYBACK_MS = 30_000L;
    private static final long PROGRESS_CHECK_INTERVAL_MS = 500L;

    interface Listener {
        void onVideoVisible();

        void onVideoFinished();
    }

    private final TextureView videoSurface;
    private final ImageView fallbackImage;
    private final View bottomGradient;
    private final TextView headline;
    private final TextView description;
    private final TextView callToAction;
    private final ProgressBar progressBar;
    private final boolean lowRamDevice;
    private final android.os.Handler mainHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable progressCheck = this::checkPlaybackProgress;
    private final Runnable loadTimeout;

    private ExoPlayer player;
    private Listener listener;
    private String mediaUrl;
    private String currentAdKey;
    private long resumePositionMs;
    private boolean firstFrameRendered;
    private boolean callToActionShown;
    private boolean finished;
    private boolean failed;

    VideoAdPresentation(Context context) {
        super(context);
        ActivityManager activityManager =
                (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        lowRamDevice = activityManager != null && activityManager.isLowRamDevice();
        setBackgroundColor(0xFF111A2E);

        videoSurface = new TextureView(context);
        addView(videoSurface, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        fallbackImage = new ImageView(context);
        fallbackImage.setImageResource(R.drawable.adnet_video_fallback);
        fallbackImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        fallbackImage.setVisibility(GONE);
        addView(fallbackImage, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        bottomGradient = new View(context);
        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x000B1428, 0xE60B1428}
        );
        bottomGradient.setBackground(gradient);
        LayoutParams gradientParams = new LayoutParams(
                LayoutParams.MATCH_PARENT,
                dp(82),
                Gravity.BOTTOM
        );
        addView(bottomGradient, gradientParams);

        TextView sponsored = new TextView(context);
        sponsored.setText("SPONSORED");
        sponsored.setTextColor(0xF2FFFFFF);
        sponsored.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        sponsored.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        sponsored.setLetterSpacing(0.08f);
        sponsored.setPadding(dp(7), dp(3), dp(7), dp(3));
        sponsored.setBackground(roundedBackground(0x660B1428, dp(6)));
        LayoutParams sponsoredParams = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START
        );
        sponsoredParams.setMargins(dp(12), dp(10), 0, 0);
        addView(sponsored, sponsoredParams);

        LinearLayout textBlock = new LinearLayout(context);
        textBlock.setOrientation(LinearLayout.VERTICAL);
        textBlock.setGravity(Gravity.BOTTOM);
        LayoutParams textParams = new LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START
        );
        textParams.setMargins(dp(12), 0, dp(110), dp(12));
        addView(textBlock, textParams);

        headline = new TextView(context);
        headline.setTextColor(0xFFFFFFFF);
        headline.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        headline.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        headline.setMaxLines(1);
        headline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        headline.setAlpha(0f);
        textBlock.addView(headline, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        ));

        description = new TextView(context);
        description.setTextColor(0xE6FFFFFF);
        description.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        description.setMaxLines(1);
        description.setEllipsize(android.text.TextUtils.TruncateAt.END);
        description.setAlpha(0f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT
        );
        descriptionParams.topMargin = dp(2);
        textBlock.addView(description, descriptionParams);

        callToAction = new TextView(context);
        callToAction.setTextColor(0xFF2449C6);
        callToAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        callToAction.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        callToAction.setGravity(Gravity.CENTER);
        callToAction.setPadding(dp(10), dp(7), dp(10), dp(7));
        callToAction.setBackground(roundedBackground(0xFFFFFFFF, dp(14)));
        callToAction.setVisibility(GONE);
        callToAction.setAlpha(0f);
        callToAction.setScaleX(0.94f);
        callToAction.setScaleY(0.94f);
        LayoutParams actionParams = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END
        );
        actionParams.setMargins(0, 0, dp(12), dp(12));
        addView(callToAction, actionParams);

        progressBar = new ProgressBar(context);
        LayoutParams progressParams = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        addView(progressBar, progressParams);
        loadTimeout = () -> {
            if (!firstFrameRendered && !failed && !finished && mediaUrl != null) {
                showFallback("Video ad timed out before playback started.");
            }
        };
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    void play(String adKey, String url, String title, String subtitle, String actionText,
              OnClickListener actionClickListener) {
        if (url != null && url.equals(mediaUrl) && adKey != null
                && adKey.equals(currentAdKey) && player != null) return;
        mainHandler.removeCallbacks(progressCheck);
        mainHandler.removeCallbacks(loadTimeout);
        videoSurface.animate().cancel();
        fallbackImage.animate().cancel();
        headline.animate().cancel();
        description.animate().cancel();
        callToAction.animate().cancel();
        if (player != null) {
            player.stop();
            player.clearMediaItems();
        }
        currentAdKey = adKey;
        mediaUrl = url;
        resumePositionMs = 0L;
        firstFrameRendered = false;
        callToActionShown = false;
        finished = false;
        failed = false;
        headline.setText(title);
        description.setText(subtitle);
        description.setVisibility(subtitle == null || subtitle.trim().isEmpty() ? GONE : VISIBLE);
        callToAction.setText(actionText);
        callToAction.setOnClickListener(actionClickListener);
        callToAction.setAlpha(0f);
        callToAction.setScaleX(0.94f);
        callToAction.setScaleY(0.94f);
        callToAction.setVisibility(GONE);
        videoSurface.setAlpha(0f);
        videoSurface.setTranslationX(0f);
        float startScale = lowRamDevice ? 1f : 1.02f;
        videoSurface.setScaleX(startScale);
        videoSurface.setScaleY(startScale);
        fallbackImage.setVisibility(GONE);
        progressBar.setVisibility(VISIBLE);
        headline.setAlpha(0f);
        headline.setTranslationY(0f);
        headline.setScaleX(1f);
        headline.setScaleY(1f);
        description.setAlpha(0f);
        description.setTranslationY(0f);
        preparePlayer(false);
    }

    void stop() {
        mainHandler.removeCallbacks(progressCheck);
        mainHandler.removeCallbacks(loadTimeout);
        releasePlayer();
        mediaUrl = null;
        currentAdKey = null;
        resumePositionMs = 0L;
        firstFrameRendered = false;
        callToActionShown = false;
        finished = false;
        failed = false;
        videoSurface.animate().cancel();
        fallbackImage.animate().cancel();
        headline.animate().cancel();
        description.animate().cancel();
        callToAction.animate().cancel();
        progressBar.setVisibility(GONE);
        videoSurface.setVisibility(VISIBLE);
        videoSurface.setAlpha(1f);
        videoSurface.setTranslationX(0f);
        videoSurface.setScaleX(1f);
        videoSurface.setScaleY(1f);
        fallbackImage.setVisibility(GONE);
        callToAction.setVisibility(GONE);
        callToAction.setOnClickListener(null);
        headline.setAlpha(0f);
        headline.setTranslationY(0f);
        description.setAlpha(0f);
        description.setTranslationY(0f);
    }

    void pause() {
        mainHandler.removeCallbacks(progressCheck);
        if (player != null) player.pause();
    }

    boolean canReplay() {
        return mediaUrl != null && !failed;
    }

    void replay() {
        if (!canReplay() || player == null) return;
        mainHandler.removeCallbacks(progressCheck);
        mainHandler.removeCallbacks(loadTimeout);
        headline.animate().cancel();
        description.animate().cancel();
        callToAction.animate().cancel();
        headline.setAlpha(0f);
        headline.setTranslationY(dp(16));
        headline.setScaleX(0.97f);
        headline.setScaleY(0.97f);
        description.setAlpha(0f);
        description.setTranslationY(dp(10));
        callToAction.setAlpha(0f);
        callToAction.setScaleX(0.92f);
        callToAction.setScaleY(0.92f);
        callToAction.setVisibility(GONE);
        callToActionShown = false;
        finished = false;
        firstFrameRendered = false;
        videoSurface.setAlpha(0f);
        videoSurface.animate()
                .alpha(1f)
                .setDuration(450)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        player.seekTo(0L);
        player.play();
        headline.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(60)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        if (description.getVisibility() == VISIBLE) {
            description.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(170)
                    .setDuration(360)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
        if (listener != null) listener.onVideoVisible();
        startProgressCheck();
        startLoadTimeout();
    }

    private void preparePlayer(boolean resume) {
        if (mediaUrl == null || failed || finished) return;
        if (player == null) {
            Context applicationContext = getContext().getApplicationContext();
            DefaultTrackSelector trackSelector = new DefaultTrackSelector(applicationContext);
            int maxVideoWidth = lowRamDevice ? 640 : 1280;
            int maxVideoHeight = lowRamDevice ? 360 : 720;
            trackSelector.setParameters(trackSelector.buildUponParameters()
                    .setMaxVideoSize(maxVideoWidth, maxVideoHeight)
                    .setMaxVideoBitrate(lowRamDevice ? 900_000 : 1_800_000)
                    .build());
            DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                    .setBufferDurationsMs(1_000, 4_000, 500, 1_000)
                    .setTargetBufferBytes(lowRamDevice ? 2_097_152 : 4_194_304)
                    .build();
            ExoPlayer nextPlayer = new ExoPlayer.Builder(applicationContext)
                    .setTrackSelector(trackSelector)
                    .setLoadControl(loadControl)
                    .build();
            player = nextPlayer;
            nextPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                            .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
                            .build(),
                    true
            );
            nextPlayer.setVolume(0f);
            nextPlayer.setRepeatMode(Player.REPEAT_MODE_OFF);
            nextPlayer.setVideoTextureView(videoSurface);
            nextPlayer.addListener(new Player.Listener() {
                @Override
                public void onRenderedFirstFrame() {
                    if (isCurrentMedia()) showVideoText();
                }

                @Override
                public void onPlaybackStateChanged(int playbackState) {
                    if (!isCurrentMedia()) return;
                    if (playbackState == Player.STATE_BUFFERING && !firstFrameRendered) {
                        progressBar.setVisibility(VISIBLE);
                    } else if (playbackState == Player.STATE_READY) {
                        progressBar.setVisibility(GONE);
                    } else if (playbackState == Player.STATE_ENDED) {
                        finishPlayback();
                    }
                }

                @Override
                public void onPlayerError(PlaybackException error) {
                    if (isCurrentMedia()) showFallback(error);
                }
            });
        }
        player.setMediaItem(new MediaItem.Builder()
                .setMediaId(currentAdKey == null ? "" : currentAdKey)
                .setUri(Uri.parse(mediaUrl))
                .build());
        player.prepare();
        if (resume && resumePositionMs > 0L) player.seekTo(resumePositionMs);
        if (isShown()) {
            player.play();
            startProgressCheck();
            if (!firstFrameRendered) startLoadTimeout();
        } else {
            player.pause();
        }
    }

    private boolean isCurrentMedia() {
        if (player == null || currentAdKey == null || player.getCurrentMediaItem() == null) return false;
        return currentAdKey.equals(player.getCurrentMediaItem().mediaId);
    }

    private void showVideoText() {
        progressBar.setVisibility(GONE);
        mainHandler.removeCallbacks(loadTimeout);
        fallbackImage.setVisibility(GONE);
        videoSurface.setVisibility(VISIBLE);
        if (firstFrameRendered) return;
        firstFrameRendered = true;
        videoSurface.setAlpha(0f);
        ViewPropertyAnimator videoTransition = videoSurface.animate()
                .alpha(1f)
                .setDuration(450)
                .setInterpolator(new DecelerateInterpolator());
        if (!lowRamDevice) {
            videoTransition.scaleX(1f).scaleY(1f);
        }
        videoTransition.start();
        headline.setTranslationY(dp(16));
        headline.setScaleX(0.97f);
        headline.setScaleY(0.97f);
        headline.animate()
                .alpha(1f)
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(60)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        if (description.getVisibility() == VISIBLE) {
            description.setTranslationY(dp(10));
            description.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(170)
                    .setDuration(360)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
        if (listener != null) listener.onVideoVisible();
        startProgressCheck();
    }

    private void checkPlaybackProgress() {
        if (player == null || !isShown() || finished || failed) return;
        long currentPosition = player.getCurrentPosition();
        long duration = player.getDuration();
        if (currentPosition >= MAX_PLAYBACK_MS) {
            finishPlayback();
            return;
        }
        if (duration > 0L && duration != androidx.media3.common.C.TIME_UNSET
                && duration - currentPosition <= Math.min(CTA_LEAD_TIME_MS, duration / 3L)) {
            showCallToAction();
        }
        mainHandler.postDelayed(progressCheck, PROGRESS_CHECK_INTERVAL_MS);
    }

    private void startProgressCheck() {
        mainHandler.removeCallbacks(progressCheck);
        if (player != null && isShown() && !finished && !failed) {
            mainHandler.postDelayed(progressCheck, PROGRESS_CHECK_INTERVAL_MS);
        }
    }

    private void startLoadTimeout() {
        mainHandler.removeCallbacks(loadTimeout);
        if (!firstFrameRendered && mediaUrl != null && !failed && !finished && isShown()) {
            mainHandler.postDelayed(loadTimeout, 15_000L);
        }
    }

    private void finishPlayback() {
        if (finished || failed) return;
        finished = true;
        mainHandler.removeCallbacks(progressCheck);
        if (player != null) player.pause();
        showCallToAction();
        if (listener != null) listener.onVideoFinished();
    }

    private void showFallback(PlaybackException error) {
        showFallback(error.getMessage(), error);
    }

    private void showFallback(String message) {
        showFallback(message, null);
    }

    private void showFallback(String message, PlaybackException error) {
        if (failed || finished) return;
        failed = true;
        mainHandler.removeCallbacks(progressCheck);
        mainHandler.removeCallbacks(loadTimeout);
        if (player != null) player.pause();
        if (error == null) android.util.Log.w(TAG, message);
        else android.util.Log.w(TAG, message, error);
        releasePlayer();
        progressBar.setVisibility(GONE);
        fallbackImage.setVisibility(VISIBLE);
        fallbackImage.setAlpha(0f);
        fallbackImage.animate().alpha(1f).setDuration(350)
                .setInterpolator(new DecelerateInterpolator()).start();
        headline.setAlpha(0f);
        headline.setTranslationY(dp(16));
        headline.setScaleX(0.97f);
        headline.setScaleY(0.97f);
        headline.animate().alpha(1f).translationY(0f)
                .scaleX(1f).scaleY(1f)
                .setDuration(400).setInterpolator(new DecelerateInterpolator()).start();
        if (description.getVisibility() == VISIBLE) {
            description.setAlpha(0f);
            description.setTranslationY(dp(10));
            description.animate().alpha(1f).translationY(0f).setStartDelay(170)
                    .setDuration(360).setInterpolator(new DecelerateInterpolator()).start();
        }
        if (listener != null) listener.onVideoVisible();
        showCallToAction();
        if (listener != null) listener.onVideoFinished();
    }

    private void showCallToAction() {
        if (callToActionShown || !callToAction.hasOnClickListeners()) return;
        callToActionShown = true;
        callToAction.setVisibility(VISIBLE);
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

    private void releasePlayer() {
        if (player == null) return;
        resumePositionMs = player.getCurrentPosition();
        player.clearVideoTextureView(videoSurface);
        player.release();
        player = null;
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (player == null) {
            if (isVisible) preparePlayer(true);
            return;
        }
        if (isVisible && !finished && !failed) {
            player.play();
            startProgressCheck();
            if (!firstFrameRendered) startLoadTimeout();
        } else {
            player.pause();
            mainHandler.removeCallbacks(progressCheck);
            mainHandler.removeCallbacks(loadTimeout);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (mediaUrl != null && player == null && !finished && !failed) {
            preparePlayer(true);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        mainHandler.removeCallbacks(progressCheck);
        mainHandler.removeCallbacks(loadTimeout);
        releasePlayer();
        if (finished) fallbackImage.setVisibility(VISIBLE);
        super.onDetachedFromWindow();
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
}
