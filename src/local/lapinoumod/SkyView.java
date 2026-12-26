package local.lapinoumod;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/** Quiet painted sky behind the page that matches the current weather. */
class SkyView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int code = -1;
    private boolean day;

    SkyView(Context context) {
        super(context);
    }

    void setWeather(int code, boolean day) {
        if (code == this.code && day == this.day) return;
        this.code = code;
        this.day = day;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        boolean clear = code >= 0 && code <= 2;
        boolean cloudy = code >= 1;
        boolean snow = (code >= 71 && code <= 77) || code == 85 || code == 86;
        boolean rain = code >= 51 && !snow;
        int top;
        int bottom;
        if (code < 0) { top = 0xFF10151A; bottom = 0xFF10151A; }
        else if (!day) { top = clear ? 0xFF0A1533 : 0xFF10161F; bottom = clear ? 0xFF1B2B52 : 0xFF232C38; }
        else if (clear) { top = 0xFF1C5C9C; bottom = 0xFF2E7DB8; }
        else { top = 0xFF35424F; bottom = 0xFF4A5866; }
        paint.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        if (code < 0) return;

        Random random = new Random(7);
        if (clear && !day) {
            paint.setColor(0x99FFFFFF);
            for (int i = 0; i < 90; i++) {
                canvas.drawCircle(random.nextFloat() * w, random.nextFloat() * h, 1 + random.nextFloat() * 2, paint);
            }
        }
        if (clear) {
            paint.setColor(day ? 0x33FFE08A : 0x22FFFFFF);
            canvas.drawCircle(w * 0.62f, h * 0.2f, h * 0.17f, paint);
            paint.setColor(day ? 0x88FFE08A : 0x55FFFFFF);
            canvas.drawCircle(w * 0.62f, h * 0.2f, h * 0.11f, paint);
        }
        if (cloudy) {
            paint.setColor(day ? 0x22FFFFFF : 0x14FFFFFF);
            cloud(canvas, w * 0.45f, h * 0.24f, h * 0.10f);
            cloud(canvas, w * 0.80f, h * 0.45f, h * 0.13f);
            if (code >= 3) cloud(canvas, w * 0.12f, h * 0.55f, h * 0.14f);
        }
        if (rain) {
            paint.setColor(0x44A9D0F5);
            paint.setStrokeWidth(3);
            for (int i = 0; i < 130; i++) {
                float x = random.nextFloat() * w;
                float y = random.nextFloat() * h;
                canvas.drawLine(x, y, x - h * 0.012f, y + h * 0.04f, paint);
            }
        }
        if (snow) {
            paint.setColor(0x77FFFFFF);
            for (int i = 0; i < 130; i++) {
                canvas.drawCircle(random.nextFloat() * w, random.nextFloat() * h, 2 + random.nextFloat() * 4, paint);
            }
        }
    }

    private void cloud(Canvas canvas, float x, float y, float r) {
        android.graphics.Path path = new android.graphics.Path();
        android.graphics.Path.Op union = android.graphics.Path.Op.UNION;
        path.addRoundRect(x - r * 2, y, x + r * 2, y + r, r / 2, r / 2, android.graphics.Path.Direction.CW);
        for (float[] c : new float[][] {{-0.9f, 0.1f, 0.7f}, {0.1f, -0.2f, 1f}, {1.1f, 0.2f, 0.65f}}) {
            android.graphics.Path puff = new android.graphics.Path();
            puff.addCircle(x + c[0] * r, y + c[1] * r, c[2] * r, android.graphics.Path.Direction.CW);
            path.op(puff, union);
        }
        canvas.drawPath(path, paint);
    }
}