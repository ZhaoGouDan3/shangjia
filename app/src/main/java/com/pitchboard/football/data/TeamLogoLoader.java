package com.pitchboard.football.data;

import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.pitchboard.football.R;

/**
 * Loads football club crests via Glide with automatic memory and disk caching.
 */
public final class TeamLogoLoader {

    private TeamLogoLoader() {
    }

    public static void load(ImageView imageView, String url) {
        if (imageView == null) return;
        if (url == null || url.trim().isEmpty()) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageResource(R.drawable.ic_team_shield);
            return;
        }
        Glide.with(imageView)
                .load(url.trim())
                .placeholder(R.drawable.ic_team_shield)
                .error(R.drawable.ic_team_shield)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .into(imageView);
    }
}
