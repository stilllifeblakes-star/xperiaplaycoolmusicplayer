package my.cdplayer;
import android.content.Context;
import android.graphics.*;
import android.view.View;

public class CdView extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    float angle;
    public CdView(Context c) { super(c); }
    // Original summer-rave backdrop: sunburst, palms, speakers, slanted yellow strip
    void banner(Canvas c, float x, float y) {
        float w = getWidth(), h = getHeight(), u = Math.min(w, h) / 100;
        p.setShader(new RadialGradient(x, y, Math.max(w, h) * .65f, new int[]{0xffffffff, 0xfffff23a,
                0xff24c8f0, 0xff0a3f9e}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setColor(0x55ffffff);
        RectF sun = new RectF(x - w, y - w, x + w, y + w);
        for (int a = 0; a < 360; a += 24) c.drawArc(sun, a, 9, true, p);
        for (int side = -1; side <= 1; side += 2) {
            float px = x + side * (w / 2 - 14 * u), top = 24 * u;
            p.setColor(0xff06334a);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * u);
            c.drawLine(px, h, px - side * 4 * u, top, p);
            for (int k = -2; k <= 2; k++) {
                Path leaf = new Path();
                leaf.moveTo(px - side * 4 * u, top);
                leaf.quadTo(px + k * 8 * u, top - 16 * u, px + k * 13 * u, top + Math.abs(k) * 5 * u);
                c.drawPath(leaf, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff111111);
            c.drawRect(px - 11 * u, h - 46 * u, px + 11 * u, h, p);
            for (int k = 0; k < 2; k++) {
                float sy = h - 35 * u + k * 21 * u;
                p.setColor(0xffbbbbbb);
                c.drawCircle(px, sy, 8 * u, p);
                p.setColor(0xff222222);
                c.drawCircle(px, sy, 5 * u, p);
            }
        }
        c.save();
        c.rotate(-5, x, h);
        p.setColor(0xffffe600);
        c.drawRect(-w, h - 17 * u, 2 * w, h - 3 * u, p);
        p.setColor(0xff111111);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC));
        p.setTextSize(11 * u);
        c.drawText("TURN IT UP!", x, h - 6 * u, p);
        c.restore();
    }
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(x, y) * .95f;
        banner(c, x, y);
        c.save();
        c.rotate(angle, x, y);
        p.setShader(new SweepGradient(x, y, new int[]{0xffdddddd, 0xff39ff14, 0xff00e5ff, 0xffeeeeee,
                0xffff2bd6, 0xffffe600, 0xffdddddd}, null));
        c.drawCircle(x, y, r, p);
        p.setShader(new RadialGradient(x, y, r * .4f, 0xff333333, 0xff000000, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r * .4f, p);
        p.setShader(null);
        p.setColor(0xff39ff14);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .11f);
        c.drawText("PHAT BEATS", x, y - r * .2f, p);
        p.setColor(0xffcccccc);
        c.drawCircle(x, y, r * .11f, p);
        p.setColor(0xff000000);
        c.drawCircle(x, y, r * .07f, p);
        c.restore();
        if (PlayerService.me != null && PlayerService.me.playing()) {
            angle = (angle + 6) % 360;
        }
        postInvalidateDelayed(50);
    }
}
