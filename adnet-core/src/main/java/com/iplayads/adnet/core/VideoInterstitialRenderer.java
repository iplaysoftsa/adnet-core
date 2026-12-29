package com.iplayads.adnet.core;

import android.content.Context;
import android.net.Uri;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;

@UnstableApi
final class VideoInterstitialRenderer extends InterstitialRendererBase {
    private ExoPlayer player;

    @Override
    public View render(Context context, FrameLayout host, InterstitialAdContent content,
                InterstitialDesignConfig design, Runnable onClose) {
        FrameLayout surface = new FrameLayout(context);
        surface.setLayoutParams(fill());
        host.addView(surface);
        player = new ExoPlayer.Builder(context).build();
        player.setRepeatMode(androidx.media3.common.Player.REPEAT_MODE_ALL);
        player.setVolume(0f);
        player.setMediaItem(MediaItem.fromUri(Uri.parse(content.mediaUrl)));
        player.prepare();
        android.view.TextureView texture = new android.view.TextureView(context);
        texture.setLayoutParams(fill());
        surface.addView(texture);
        player.setVideoTextureView(texture);
        player.play();
        addChrome(context, host, content, design, onClose);
        return surface;
    }

    void release() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
