package com.ict602.pawsmap.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.ict602.pawsmap.R;

public final class MarkerUtils {
    private MarkerUtils() {}

    public static BitmapDescriptor createMarker(Context context, String category) {
        int color = Color.rgb(0, 109, 109);
        int icon = R.drawable.ic_location;
        if ("Needs Help".equals(category)) {
            color = Color.rgb(198, 40, 40);
            icon = R.drawable.ic_needs_help;
        } else if ("Feeding Spot".equals(category)) {
            color = Color.rgb(178, 110, 0);
            icon = R.drawable.ic_feeding_spot;
        } else if ("Up for Adoption".equals(category)) {
            color = Color.rgb(123, 48, 164);
            icon = R.drawable.ic_adoption;
        }

        float density = context.getResources().getDisplayMetrics().density;
        Bitmap bitmap = Bitmap.createBitmap(Math.round(40 * density),
                Math.round(50 * density), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(bitmap.getWidth() / 40f, bitmap.getHeight() / 50f);
        Path pin = new Path();
        pin.moveTo(20, 48);
        pin.cubicTo(17, 43, 2, 30, 2, 20);
        pin.cubicTo(2, 10, 10, 2, 20, 2);
        pin.cubicTo(30, 2, 38, 10, 38, 20);
        pin.cubicTo(38, 30, 23, 43, 20, 48);
        pin.close();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        canvas.drawPath(pin, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(2);
        paint.setColor(Color.WHITE);
        canvas.drawPath(pin, paint);

        Drawable symbol = ContextCompat.getDrawable(context, icon);
        if (symbol != null) {
            symbol = symbol.mutate();
            symbol.setTint(Color.WHITE);
            symbol.setBounds(10, 10, 30, 30);
            symbol.draw(canvas);
        }
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }
}
