package com.vipring.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Phone handset drawn in code, so it looks the same on every phone. */
public class PhoneIcon extends View {
    private final float rotation;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** rotation 0 = hung-up handset (decline); -135 = handset held up (answer). */
    public PhoneIcon(Context c, float rotation) {
        super(c);
        this.rotation = rotation;
        p.setColor(0xFFFFFFFF);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float s = Math.min(getWidth(), getHeight());
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = 0.24f * s, top = cy - 0.10f * s;
        cv.save();
        cv.rotate(rotation, cx, cy);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(0.075f * s);
        cv.drawArc(new RectF(cx - r, top - 0.10f * s, cx + r, top + 0.10f * s), 180, 180, false, p);
        p.setStyle(Paint.Style.FILL);
        for (int sx = -1; sx <= 1; sx += 2) {
            float x = cx + sx * r;
            cv.drawRoundRect(new RectF(x - 0.065f * s, top - 0.02f * s, x + 0.065f * s, top + 0.17f * s),
                    0.04f * s, 0.04f * s, p);
        }
        cv.restore();
    }
}
