package com.rashadooz.space;

import android.graphics.*;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import java.io.InputStream;
import java.util.HashMap;

public class GameView extends View {
    static final int NEON = 0xFF00E5FF, RED = 0xFF8B0F24, PURPLE = 0xFF6A1FB0;
    static final int STORY = 0, PLAY = 1, WIN = 2, LOSE = 3;

    static final String[][] STORY11 = {
        {"pad", "16 يوليو 1969. ثلاثة رجال فوق صاروخ Saturn V، والعالم كله يحبس أنفاسه."},
        {"rocket", "انطلاق! أرمسترونغ وألدرن وكولينز في طريقهم إلى القمر."},
        {"cabin", "20 يوليو. المركبة Eagle تنفصل، وكولينز يبقى وحيداً في المدار."},
        {"sky", "إنذار 1202! وموقع الهبوط مليء بالصخور. أرمسترونغ يتحكم يدوياً... الآن دورك.\nتجاوز المنطقة الحمراء واهبط في الزرقاء ببطء قبل نفاد الوقود."}};
    static final String[][] STORY17 = {
        {"v17", "ديسمبر 1972. Apollo 17، آخر رحلة بشر إلى القمر في برنامج أبولو."},
        {"moon", "سيرنان وشميت في وادي Taurus-Littrow، ومعهما العربة القمرية."},
        {"man", "اجمع العينات من 3 مواقع (توقف عند كل علم) ثم عد إلى المركبة قبل نفاد الأكسجين.\nالقفز العنيف يكسر العربة."}};

    final MainActivity host;
    final Paint paint = new Paint();
    final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final HashMap<String, Bitmap> images = new HashMap<>();
    int level, mode = STORY, page;
    boolean left, right, up;
    long last;
    float W, H;
    String message = "";
    // المركبة / العربة
    float x, y, vx, vy, fuel, time, alarm;
    boolean air, alarmDone;
    int damage, got;
    final boolean[] taken = new boolean[3];
    final float[] stations = {150, 300, 450};

    GameView(MainActivity host, int level) {
        super(host);
        this.host = host;
        this.level = Math.min(level, 2);
    }

    Bitmap img(String name) {
        Bitmap b = images.get(name);
        if (b == null) {
            try (InputStream in = getContext().getAssets().open(name + ".png")) {
                b = BitmapFactory.decodeStream(in);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            images.put(name, b);
        }
        return b;
    }

    void start() {
        mode = PLAY;
        left = right = up = air = alarmDone = false;
        damage = got = 0;
        alarm = 0;
        x = 0;
        taken[0] = taken[1] = taken[2] = false;
        if (level == 1) { y = 150; vx = 8; vy = -4; fuel = 45; }
        else { y = ground(0); vx = vy = 0; time = 100; }
    }

    float ground(float px) {
        float fade = Math.max(0, Math.min(1, (px - 15) / 25));
        return fade * (float) (2.5 * Math.sin(px / 17) + 0.5 * Math.sin(px / 4.5));
    }

    void updateLanding(float dt) {
        boolean main = up && fuel > 0;
        float side = fuel > 0 ? (right ? 1 : 0) - (left ? 1 : 0) : 0;
        vy += ((main ? 4f : 0) - 1.62f) * dt;
        vx += side * 1.8f * dt;
        fuel = Math.max(0, fuel - ((main ? 1 : 0) + Math.abs(side) * 0.35f) * dt);
        x += vx * dt;
        y += vy * dt;
        if (!alarmDone && y < 90) { alarmDone = true; alarm = 4; }
        alarm -= dt;
        if (y > 0) return;
        y = 0;
        if (x > 200 && x < 390) end(false, "ارتطمت بالصخور في المنطقة الحمراء.");
        else if (x < 420 || x > 520) end(false, "هبطت خارج منطقة الهبوط.");
        else if (vy < -2.5f || Math.abs(vx) > 1.5f) end(false, "الهبوط عنيف جداً.");
        else end(true, "هنا قاعدة السكون... النسر قد هبط!");
    }

    void updateRover(float dt) {
        time -= dt;
        float slope = (ground(x + 0.5f) - ground(x - 0.5f));
        if (!air) {
            if (right) vx += 6 * dt;
            if (left) vx -= 6 * dt;
            if (up) vx *= 1 - 3 * dt;
            vx -= slope * 3 * dt;
            vx *= 1 - 0.25f * dt;
            vx = Math.max(-16, Math.min(16, vx));
        }
        x = Math.max(0, x + vx * dt);
        float g = ground(x);
        float follow = (ground(x + 0.5f) - ground(x - 0.5f)) * vx;
        float nextVy = vy - 1.62f * dt;
        if (y + nextVy * dt > g + 0.05f) {
            air = true;
            vy = nextVy;
            y += vy * dt;
        } else {
            if (air && vy - follow < -4.5f) { damage++; vx *= 0.3f; }
            air = false;
            y = g;
            vy = follow;
        }
        for (int i = 0; i < 3; i++) {
            if (!taken[i] && !air && Math.abs(x - stations[i]) < 6 && Math.abs(vx) < 2) {
                taken[i] = true;
                got++;
            }
        }
        if (damage >= 3) end(false, "تحطمت العربة.");
        else if (time <= 0) end(false, "نفد الأكسجين.");
        else if (got == 3 && x < 8 && Math.abs(vx) < 3) end(true, "عدت بالعينات، ومنها التربة البرتقالية الشهيرة!");
    }

    void end(boolean won, String why) {
        mode = won ? WIN : LOSE;
        message = why;
        if (won && level == 1) host.save(2);
    }

    void image(Canvas c, String name, float cx, float bottom, float h, boolean flip) {
        Bitmap b = img(name);
        float w = h * b.getWidth() / b.getHeight();
        c.save();
        if (flip) c.scale(-1, 1, cx, 0);
        c.drawBitmap(b, null, new RectF(cx - w / 2, bottom - h, cx + w / 2, bottom), paint);
        c.restore();
    }

    void write(Canvas c, String s, float top, float size, int color) {
        text.setTextSize(H * size);
        text.setColor(color);
        text.setShadowLayer(8, 0, 0, Color.BLACK);
        StaticLayout l = StaticLayout.Builder.obtain(s, 0, s.length(), text, (int) (W * 0.9f))
                .setAlignment(Layout.Alignment.ALIGN_CENTER).build();
        c.save();
        c.translate(W * 0.05f, top);
        l.draw(c);
        c.restore();
    }

    void box(Canvas c, float l, float t, float r, float b, int color) {
        paint.setColor(color);
        c.drawRect(l, t, r, b, paint);
        paint.setColor(Color.WHITE);
    }

    @Override
    protected void onDraw(Canvas c) {
        W = getWidth();
        H = getHeight();
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        if (mode == PLAY && hasWindowFocus()) {
            if (level == 1) updateLanding(dt);
            else updateRover(dt);
        }
        c.drawColor(0xFF05030C);
        paint.setColor(Color.WHITE);
        if (mode == STORY) drawStory(c);
        else {
            image(c, "sky", W / 2, H, Math.max(H, W * 9 / 16), false);
            if (level == 1) drawLanding(c);
            else drawRover(c);
            if (mode == PLAY) drawButtons(c);
            else {
                box(c, 0, 0, W, H, 0xCC05030C);
                write(c, mode == WIN ? "نجحت المهمة" : "فشلت المهمة", H * 0.2f, 0.12f, mode == WIN ? NEON : 0xFFFF3355);
                write(c, message, H * 0.45f, 0.07f, Color.WHITE);
                write(c, mode == LOSE ? "اضغط للمحاولة مرة أخرى" : level == 1 ? "اضغط للانتقال إلى Apollo 17" : "Starship قريباً. اضغط للعودة", H * 0.75f, 0.06f, NEON);
            }
        }
        invalidate();
    }

    void drawStory(Canvas c) {
        String[] s = (level == 1 ? STORY11 : STORY17)[page];
        Bitmap b = img(s[0]);
        image(c, s[0], W / 2, H * 0.68f, Math.min(H * 0.68f, W * b.getHeight() / b.getWidth()), false);
        box(c, 0, H * 0.68f, W, H, 0xEE2A1248);
        box(c, 0, H * 0.68f, W, H * 0.69f, NEON);
        write(c, s[1], H * 0.71f, 0.055f, Color.WHITE);
        write(c, "اضغط للمتابعة ◀", H * 0.02f, 0.045f, NEON);
    }

    void drawLanding(Canvas c) {
        float m = H * 0.6f / 170, floor = H * 0.78f, cam = x - W / 2 / m;
        box(c, 0, floor, W, H, 0xFF55525C);
        box(c, (200 - cam) * m, floor, (390 - cam) * m, floor + H * 0.03f, RED);
        box(c, (420 - cam) * m, floor, (520 - cam) * m, floor + H * 0.03f, NEON);
        for (int i = 205; i < 390; i += 17) {
            paint.setColor(0xFF2E2B33);
            c.drawCircle((i - cam) * m, floor, H * (0.012f + (i % 5) * 0.005f), paint);
        }
        paint.setColor(Color.WHITE);
        float base = floor - y * m;
        if (up && fuel > 0 && mode == PLAY) box(c, W / 2 - H * 0.015f, base - H * 0.02f, W / 2 + H * 0.015f, base + H * 0.06f, 0xFFFF8A30);
        image(c, "lm", W / 2, base, H * 0.16f, false);
        write(c, String.format("الارتفاع %.0f م   السرعة ↓%.1f  ↔%.1f   الوقود %.0f\nمنطقة الهبوط: %.0f م", y, -vy, vx, fuel, 470 - x), H * 0.02f, 0.045f, fuel < 10 ? 0xFFFF3355 : NEON);
        if (alarm > 0) write(c, "⚠ إنذار 1202 - استمر!", H * 0.2f, 0.08f, 0xFFFF3355);
    }

    void drawRover(Canvas c) {
        float m = H / 40, floor = H * 0.65f, cam = x - W / 3 / m;
        Path p = new Path();
        p.moveTo(0, H);
        for (float sx = 0; sx <= W + 8; sx += 8) p.lineTo(sx, floor - ground(cam + sx / m) * m);
        p.lineTo(W + 8, H);
        paint.setColor(0xFF55525C);
        c.drawPath(p, paint);
        paint.setColor(Color.WHITE);
        image(c, "lm", (-6 - cam) * m, floor, H * 0.3f, false);
        for (int i = 0; i < 3; i++) {
            float sx = (stations[i] - cam) * m, gy = floor - ground(stations[i]) * m;
            box(c, sx, gy - H * 0.2f, sx + 6, gy, Color.LTGRAY);
            box(c, sx + 6, gy - H * 0.2f, sx + H * 0.1f, gy - H * 0.14f, taken[i] ? NEON : PURPLE);
        }
        image(c, "rover", W / 3, floor - y * m, H * 0.18f, vx >= 0);
        float next = 0;
        for (int i = 2; i >= 0; i--) if (!taken[i]) next = stations[i];
        write(c, String.format("الأكسجين %.0f ث   العينات %d/3   الضرر %d/3\n%s %.0f م", time, got, damage, got == 3 ? "عد إلى المركبة" : "الموقع التالي", Math.abs(next - x)), H * 0.02f, 0.045f, time < 20 ? 0xFFFF3355 : NEON);
    }

    RectF button(int i) {
        float s = H * 0.2f, l = i == 0 ? s * 0.3f : i == 1 ? s * 1.5f : W - s * 1.3f;
        return new RectF(l, H - s * 1.1f, l + s, H - s * 0.1f);
    }

    void drawButtons(Canvas c) {
        String[] labels = {"◀", "▶", level == 1 ? "▲" : "■"};
        boolean[] on = {left, right, up};
        text.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) {
            RectF r = button(i);
            paint.setColor(on[i] ? 0xCC6A1FB0 : 0x882A1248);
            c.drawRoundRect(r, 30, 30, paint);
            text.setTextSize(H * 0.09f);
            text.setColor(NEON);
            c.drawText(labels[i], r.centerX(), r.centerY() + H * 0.03f, text);
        }
        text.setTextAlign(Paint.Align.LEFT);
        paint.setColor(Color.WHITE);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (mode != PLAY) {
            if (action != MotionEvent.ACTION_DOWN) return true;
            if (mode == STORY) {
                if (++page >= (level == 1 ? STORY11 : STORY17).length) start();
            } else if (mode == LOSE) start();
            else if (level == 1) { level = 2; page = 0; mode = STORY; }
            else host.showMenu();
            return true;
        }
        left = right = up = false;
        for (int i = 0; i < e.getPointerCount(); i++) {
            boolean lifted = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                    || (action == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex());
            if (lifted) continue;
            float px = e.getX(i), py = e.getY(i);
            left |= button(0).contains(px, py);
            right |= button(1).contains(px, py);
            up |= button(2).contains(px, py);
        }
        return true;
    }
}
