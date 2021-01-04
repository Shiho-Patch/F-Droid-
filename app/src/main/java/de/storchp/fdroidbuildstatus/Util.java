package de.storchp.fdroidbuildstatus;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Menu;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

public class Util {

    public static void setMenuIconTint(final Context context, final Menu menu, final int itemId, final int color) {
        Drawable drawable = menu.findItem(itemId).getIcon();
        drawable = DrawableCompat.wrap(drawable);
        DrawableCompat.setTint(drawable, ContextCompat.getColor(context, color));
        menu.findItem(itemId).setIcon(drawable);
    }

}
