package com.iplayads.adnet.core;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.List;

final class StaticInterstitialRenderer extends InterstitialRendererBase {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable nextImage = this::showNextImage;
    private final List<ImageView> images = new ArrayList<>();
    private int currentIndex;
    private boolean released;
    private long displayDuration = 5000L;
    private String transitionType = "crossfade";

    @Override
    public View render(Context context, FrameLayout host, InterstitialAdContent content,
                InterstitialDesignConfig design, Runnable onClose) {
        if (content.mediaUrls.isEmpty()) {
            host.setBackgroundColor(design.backgroundColor);
        } else {
            displayDuration = design.imageDisplayDuration;
            transitionType = design.imageTransitionType;
            for (String url : content.mediaUrls) {
                ImageView media = new ImageView(context);
                media.setScaleType(scaleType(design));
                media.setLayoutParams(fill());
                media.setAlpha(images.isEmpty() ? 1f : 0f);
                media.setVisibility(images.isEmpty() ? View.VISIBLE : View.INVISIBLE);
                host.addView(media);
                Picasso.get().load(url).fit().centerCrop().into(media);
                images.add(media);
            }
            if (images.size() > 1)                 scheduleNext(design.imageDisplayDuration);
        }
        addChrome(context, host, content, design, onClose);
        host.setBackgroundColor(design.backgroundColor);
        return images.isEmpty() ? host : images.get(0);
    }

    private void scheduleNext(long delay) {
        if (released || images.size() < 2) return;
        handler.removeCallbacks(nextImage);
        handler.postDelayed(nextImage, delay);
    }

    private void showNextImage() {
        if (released || images.size() < 2) return;
        int nextIndex = (currentIndex + 1) % images.size();
        ImageView previous = images.get(currentIndex);
        ImageView next = images.get(nextIndex);
        next.setVisibility(View.VISIBLE);
        next.setAlpha(0f);
        next.setTranslationX("slideLeft".equals(transitionType) ? next.getWidth() : "slideRight".equals(transitionType) ? -next.getWidth() : 0f);
        next.setScaleX("zoom".equals(transitionType) || "panZoom".equals(transitionType) ? 1.08f : 1f);
        next.setScaleY(next.getScaleX());
        next.animate().alpha(1f).translationX(0f).scaleX(1f).scaleY(1f)
                .setDuration(450).setInterpolator(new DecelerateInterpolator()).start();
        previous.animate().alpha(0f).translationX("slideLeft".equals(transitionType) ? -previous.getWidth() : "slideRight".equals(transitionType) ? previous.getWidth() : 0f)
                .setDuration(450).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> previous.setVisibility(View.INVISIBLE)).start();
        currentIndex = nextIndex;
        scheduleNext(displayDuration);
    }

    void release() {
        released = true;
        handler.removeCallbacks(nextImage);
        for (ImageView image : images) {
            image.animate().cancel();
            Picasso.get().cancelRequest(image);
            image.setImageDrawable(null);
        }
        images.clear();
    }

    private ImageView.ScaleType scaleType(InterstitialDesignConfig design) {
        if ("contain".equals(design.imageScaleType)) return ImageView.ScaleType.FIT_CENTER;
        if ("fill".equals(design.imageScaleType)) return ImageView.ScaleType.FIT_XY;
        return ImageView.ScaleType.CENTER_CROP;
    }
}
