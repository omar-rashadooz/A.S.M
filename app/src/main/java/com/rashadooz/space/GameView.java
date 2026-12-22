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
    static final int STORY = 0, PLAY = 1, WIN = 2, LOSE = 3, OUTRO = 4;
    static boolean en;
    static String t(String s) { String[] p = s.split("~"); return en && p.length > 1 ? p[1] : p[0]; }

    static final String[][][] INTRO = {{
        {"pad", "16 يوليو 1969. ثلاثة رجال فوق Saturn V والعالم يحبس أنفاسه.~16 July 1969. Three men atop a Saturn V. The world holds its breath."},
        {"rocket", "انطلاق! 2900 طن تترك الأرض.~Liftoff! 2,900 tonnes leave the Earth."},
        {"cabin", "ثلاثة أيام إلى القمر، ثم تنفصل Eagle ويبقى كولينز وحيداً.~Three days to the Moon. Eagle undocks and Collins stays alone."},
        {"lm", "إنذار 1202 وصخور تحتك! تجاوز الأحمر واهبط ببطء في الأزرق.~1202 alarm, boulders below! Clear the red zone, land softly in the blue."}
    }, {
        {"v17", "ديسمبر 1972. Apollo 17 تنطلق ليلاً، آخر رحلة في برنامج أبولو.~December 1972. Apollo 17 launches at night, the last of Apollo."},
        {"man", "اجمع العينات من 3 مواقع (توقف عند كل علم) وعد قبل نفاد الأكسجين.~Sample 3 sites (stop at each flag) and return before oxygen runs out."}
    }, {
        {"ship", "2033. أول طاقم إلى المريخ على متن Starship.~2033. The first crew to Mars rides Starship."},
        {"sun", "اليوم 112: عاصفة شمسية تحرق الملاحة، وخزان الوقود يتسرب!~Day 112: a solar storm fries navigation and a tank starts leaking!"},
        {"mars", "قد المركبة يدوياً وسط الحطام. اجمع الجليد للطاقة، وشغّل الدرع عند التوهج.~Fly manually through debris. Grab ice for power; raise the shield for flares."}
    }};
    static final String[][][] OUTRO_PAGES = {{
        {"man", "خطوة صغيرة لإنسان، وقفزة عملاقة للبشرية.~One small step for man, one giant leap for mankind."},
        {"ascent", "بعد 21 ساعة ترتفع Eagle وتلتحم بمركبة كولينز.~After 21 hours Eagle lifts off and docks with Collins."},
        {"splash", "24 يوليو: سقوط آمن في المحيط الهادئ. عدتم أبطالاً.~24 July: safe splashdown in the Pacific. Heroes are home."}
    }, {
        {"ascent", "سيرنان آخر من يغادر سطح القمر.~Cernan is the last person to leave the surface."},
        {"splash", "19 ديسمبر 1972: العودة إلى الأرض. انتهى عصر وبدأ حلم.~19 December 1972: home. An era ends, a dream begins."}
    }, {
        {"mars", "على آخر قطرة وقود تدخلون مدار المريخ. القادم: عصر المستقبل.~On the last drop of fuel you reach Mars orbit. Next: the Future Age."}
    }};

    final MainActivity host;
    final Paint paint = new Paint();
    BitmapShader soil;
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
        this.level = Math.min(level, 13);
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
        for (float[] o : rocks) o[0] = -1;
        power = 100; hull = 3; spawn = hit = 0;
        foes.clear(); shots.clear(); kills = 0; cool = 0; boss = false;
        if (level >= 4) { y = 0.5f; hull = 5 + (level - 3) / 2; }
        damage = got = 0;
        alarm = 0;
        x = 0;
        taken[0] = taken[1] = taken[2] = false;
        if (level == 1) { y = 150; vx = 8; vy = -4; fuel = 45; }
        else if (level >= 3) { y = 0.5f; time = 0; }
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
        if (x > 200 && x < 390) end(false, t("ارتطمت بالصخور في المنطقة الحمراء.~You hit the boulders."));
        else if (x < 420 || x > 520) end(false, t("هبطت خارج منطقة الهبوط.~You missed the landing zone."));
        else if (vy < -2.5f || Math.abs(vx) > 1.5f) end(false, t("الهبوط عنيف جداً.~Landing too hard."));
        else end(true, t("هنا قاعدة السكون... النسر قد هبط!~Tranquility Base here. The Eagle has landed!"));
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
        if (damage >= 3) end(false, t("تحطمت العربة.~The rover broke."));
        else if (time <= 0) end(false, t("نفد الأكسجين.~Out of oxygen."));
        else if (got == 3 && x < 8 && Math.abs(vx) < 3) end(true, t("عدت بالعينات، ومنها التربة البرتقالية الشهيرة!~Samples secured, including the famous orange soil!"));
    }

    final float[][] rocks = new float[9][4]; // x, y, size, ice
    final java.util.Random random = new java.util.Random();
    float power, spawn, hit;
    int hull;

    boolean flare() { return time % 15 > 11; }

    void updateShip(float dt) {
        time += dt; spawn -= dt; hit -= dt;
        y = Math.max(0.12f, Math.min(0.78f, y + ((right ? 1 : 0) - (left ? 1 : 0)) * 0.55f * dt));
        boolean shield = up && power > 0;
        power = Math.max(0, Math.min(100, power - (shield ? 16 : -1) * dt));
        for (float[] o : rocks) {
            if (o[0] < -0.1f) {
                if (spawn > 0) continue;
                spawn = 0.65f - time * 0.004f;
                o[0] = 1.1f; o[1] = 0.1f + random.nextFloat() * 0.7f;
                o[2] = 0.07f + random.nextFloat() * 0.08f; o[3] = random.nextInt(6) == 0 ? 1 : 0;
            }
            o[0] -= (0.35f + time * 0.004f) * dt;
            if (Math.abs(o[0] - 0.2f) * W < H * (0.12f + o[2] / 2) && Math.abs(o[1] - y) < 0.04f + o[2] / 2) {
                if (o[3] == 1) power = Math.min(100, power + 30);
                else if (!shield) { hull--; hit = 0.3f; }
                o[0] = -1;
            }
        }
        if (flare() && !shield && hit <= 0) { hull--; hit = 2; }
        if (hull <= 0) end(false, t("تحطمت Starship.~Starship was destroyed."));
        else if (time >= 75) end(true, t("وصلتم إلى المريخ!~You made it to Mars!"));
    }

    static final String[] WAR = {
        "تدريب: القمر الصناعي يصد طائرات الاستطلاع.~Training: the satellite repels scout drones.",
        "أول مقاتلة لك. احمِ قاعدة المريخ.~Your first fighter. Defend the Mars base.",
        "كمين في حزام الكويكبات.~Ambush in the asteroid belt.",
        "رافق قافلة الوقود قرب المشتري.~Escort the fuel convoy near Jupiter.",
        "قائد الأسطول الأحمر يظهر عند زحل!~The Red Fleet commander appears at Saturn!",
        "اخترق الحصار حول أورانوس.~Break the blockade around Uranus.",
        "إشارة استغاثة من نبتون.~A distress call from Neptune.",
        "الهجوم المضاد عند بلوتو.~Counterattack at Pluto.",
        "بوابة العدو على حافة النظام الشمسي.~The enemy gate at the edge of the system.",
        "المعركة الأخيرة: السفينة الأم ضد السفينة الأم.~Final battle: mothership against mothership."};
    static final String[][] FINALE = {{"earth", "انتصرت البشرية. الفضاء صار حراً.~Humanity wins. Space is free."}};
    final java.util.ArrayList<float[]> foes = new java.util.ArrayList<>(); // x, y, hp, size, cool, boss
    final java.util.ArrayList<float[]> shots = new java.util.ArrayList<>(); // x, y, vx, vy
    int kills;
    float cool;
    boolean boss;

    int mission() { return level - 3; }
    String hero() { return "s" + Math.min(9, mission()); }
    int quota() { return 6 + 2 * mission(); }

    String[][] pages() {
        if (level < 4) return (mode == OUTRO ? OUTRO_PAGES : INTRO)[level - 1];
        if (mode == OUTRO) return FINALE;
        return new String[][]{{hero(), WAR[mission() - 1]}};
    }

    void updateWar(float dt) {
        int n = mission();
        time += dt; spawn -= dt; cool -= dt; hit -= dt;
        y = Math.max(0.15f, Math.min(0.75f, y + ((right ? 1 : 0) - (left ? 1 : 0)) * 0.6f * dt));
        boolean shield = up && power > 0;
        power = Math.max(0, Math.min(100, power - (shield ? 30 : -8) * dt));
        if (cool <= 0) {
            cool = 0.4f - n * 0.02f;
            int guns = n <= 3 ? 1 : n <= 6 ? 2 : 3;
            for (int i = 0; i < guns; i++) shots.add(new float[]{0.24f, y + (i - (guns - 1) / 2f) * 0.05f, 0.9f, 0});
        }
        if (spawn <= 0 && kills < quota()) {
            spawn = 1.4f - n * 0.08f;
            foes.add(new float[]{1.1f, 0.18f + random.nextFloat() * 0.55f, 1 + n / 3, 0.13f, 1, 0});
        }
        if (kills >= quota() && !boss && n % 5 == 0) {
            boss = true;
            foes.add(new float[]{1.2f, 0.45f, 8 * n, 0.4f, 1, 1});
        }
        for (float[] f : foes) {
            boolean big = f[5] == 1;
            if (big) { f[0] = Math.max(0.78f, f[0] - 0.15f * dt); f[1] = 0.45f + 0.2f * (float) Math.sin(time); }
            else { f[0] -= (0.12f + n * 0.012f) * dt; if (f[0] < -0.1f) f[0] = 1.1f; }
            f[4] -= dt;
            if (f[4] <= 0 && f[0] < 1) {
                f[4] = big ? 0.7f : 2.2f - n * 0.1f;
                for (int i = big ? -1 : 0; i <= (big ? 1 : 0); i++)
                    shots.add(new float[]{f[0] - 0.04f, f[1], -(0.4f + n * 0.02f), i * 0.15f});
            }
            if (Math.abs(f[0] - 0.2f) * W < H * (f[3] / 2 + 0.07f) && Math.abs(f[1] - y) < f[3] / 2 + 0.04f) {
                if (!shield && hit <= 0) { hull--; hit = 1; }
            }
        }
        for (java.util.Iterator<float[]> it = shots.iterator(); it.hasNext(); ) {
            float[] s = it.next();
            s[0] += s[2] * dt; s[1] += s[3] * dt;
            boolean gone = s[0] < -0.05f || s[0] > 1.05f;
            if (s[2] > 0) {
                for (float[] f : foes) {
                    if (!gone && f[2] > 0 && Math.abs(f[0] - s[0]) * W < H * f[3] / 2 && Math.abs(f[1] - s[1]) < f[3] / 2) {
                        gone = true;
                        if (--f[2] <= 0 && f[5] == 0) kills++;
                    }
                }
            } else if (Math.abs(s[0] - 0.2f) * W < H * 0.07f && Math.abs(s[1] - y) < 0.05f) {
                gone = true;
                if (!shield && hit <= 0) { hull--; hit = 0.6f; }
            }
            if (gone) it.remove();
        }
        boolean bossDown = false;
        for (java.util.Iterator<float[]> it = foes.iterator(); it.hasNext(); ) {
            float[] f = it.next();
            if (f[2] <= 0) { bossDown |= f[5] == 1; it.remove(); }
        }
        if (hull <= 0) end(false, t("تحطمت مركبتك.~Your ship was destroyed."));
        else if (bossDown || (kills >= quota() && n % 5 != 0)) end(true, t("المنطقة آمنة.~Sector secured."));
    }

    void ship(Canvas c, String name, float cx, float cy, float size, float angle) {
        c.save();
        c.rotate(angle, cx, cy);
        image(c, name, cx, cy + size / 2, size, false);
        c.restore();
    }

    void drawWar(Canvas c) {
        space(c, time * W * 0.15f);
        for (float[] s : shots) {
            paint.setColor(s[2] > 0 ? NEON : 0xFFFF3355);
            c.drawRoundRect(new RectF(s[0] * W - H * 0.02f, s[1] * H - 5, s[0] * W + H * 0.02f, s[1] * H + 5), 5, 5, paint);
        }
        paint.setColor(Color.WHITE);
        paint.setColorFilter(new PorterDuffColorFilter(0xFFFF6070, PorterDuff.Mode.MULTIPLY));
        for (float[] f : foes) ship(c, f[5] == 1 ? "s" + (mission() == 10 ? 9 : 7) : "s" + (2 + mission() % 3), f[0] * W, f[1] * H, f[3] * H, -90);
        paint.setColorFilter(null);
        if (hit <= 0 || (int) (hit * 10) % 2 == 0) ship(c, hero(), W * 0.2f, y * H, H * 0.2f, 90);
        if (up && power > 0) { paint.setColor(0x5500E5FF); c.drawCircle(W * 0.2f, y * H, H * 0.14f, paint); paint.setColor(Color.WHITE); }
        write(c, String.format(t("المهمة %d/10   الأعداء %d/%d   الهيكل %d   الدرع %.0f~MISSION %d/10   KILLS %d/%d   HULL %d   SHIELD %.0f"), mission(), Math.min(kills, quota()), quota(), hull, power), H * 0.02f, 0.045f, NEON);
    }

    void end(boolean won, String why) {
        mode = won ? WIN : LOSE;
        message = why;
        if (won) host.save(Math.min(13, level + 1));
    }

    void image(Canvas c, String name, float cx, float bottom, float h, boolean flip) {
        Bitmap b = img(name);
        float w = h * b.getWidth() / b.getHeight();
        c.drawBitmap(b, null, new RectF(cx - w / 2, bottom - h, cx + w / 2, bottom), paint);
    }

    void space(Canvas c, float scroll) {
        c.drawColor(0xFF020106);
        java.util.Random stars = new java.util.Random(7);
        for (int i = 0; i < 140; i++) {
            float sx = ((stars.nextFloat() * W - scroll * (i % 3 + 1) * 0.2f) % W + W) % W;
            float sy = stars.nextFloat() * H;
            paint.setColor(i % 9 == 0 ? NEON : 0xFFCFD8FF);
            c.drawCircle(sx, sy, H * (i % 17 == 0 ? 0.004f : 0.0018f), paint);
        }
        paint.setColor(Color.WHITE);
        image(c, "sun", W * 0.04f, H * 0.24f, H * 0.3f, false);
        image(c, "earth", W * 0.88f, H * 0.3f, H * 0.14f, false);
    }

    // أرض متصلة: الصورة تتكرر معكوسة فلا تظهر حدود
    void tiles(Canvas c, float shift, float top) {
        if (soil == null) soil = new BitmapShader(img("tile"), Shader.TileMode.MIRROR, Shader.TileMode.MIRROR);
        Matrix m = new Matrix();
        float s = H * 0.4f / img("tile").getWidth();
        m.setScale(s, s);
        m.postTranslate(-shift, top);
        soil.setLocalMatrix(m);
        paint.setShader(soil);
        c.drawRect(0, top, W, H, paint);
        paint.setShader(null);
    }

    void panel(Canvas c, RectF r, boolean lit) {
        float k = H * 0.035f;
        Path p = new Path();
        p.moveTo(r.left + k, r.top); p.lineTo(r.right, r.top); p.lineTo(r.right, r.bottom - k);
        p.lineTo(r.right - k, r.bottom); p.lineTo(r.left, r.bottom); p.lineTo(r.left, r.top + k); p.close();
        paint.setColor(lit ? 0xCC6A1FB0 : 0xB00A0620);
        c.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(H * 0.006f); paint.setColor(NEON);
        c.drawPath(p, paint);
        paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE);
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
            else if (level == 2) updateRover(dt);
            else if (level == 3) updateShip(dt);
            else updateWar(dt);
        }
        if (mode == STORY || mode == OUTRO) {
            String[] s = pages()[page];
            space(c, now / 1e8f % 100000);
            image(c, s[0], W / 2, H * 0.66f, H * 0.6f, false);
            panel(c, new RectF(W * 0.03f, H * 0.68f, W * 0.97f, H * 0.97f), false);
            write(c, t(s[1]), H * 0.73f, 0.055f, Color.WHITE);
            write(c, t("اضغط للمتابعة~Tap to continue"), H * 0.02f, 0.045f, NEON);
        } else {
            if (level == 1) drawLanding(c);
            else if (level == 2) drawRover(c);
            else if (level == 3) drawShip(c);
            else drawWar(c);
            if (mode == PLAY) drawButtons(c);
            else {
                panel(c, new RectF(W * 0.08f, H * 0.14f, W * 0.92f, H * 0.88f), false);
                write(c, t(mode == WIN ? "نجحت المهمة~MISSION COMPLETE" : "فشلت المهمة~MISSION FAILED"), H * 0.22f, 0.11f, mode == WIN ? NEON : 0xFFFF3355);
                write(c, message, H * 0.46f, 0.065f, Color.WHITE);
                write(c, t(mode == WIN ? "اضغط للمتابعة~Tap to continue" : "اضغط للمحاولة مرة أخرى~Tap to retry"), H * 0.73f, 0.055f, NEON);
            }
        }
        invalidate();
    }

    void drawLanding(Canvas c) {
        float m = H * 0.6f / 170, floor = H * 0.78f, cam = x - W / 2 / m;
        space(c, x);
        tiles(c, cam * m, floor);
        box(c, (200 - cam) * m, floor, (390 - cam) * m, floor + H * 0.02f, RED);
        box(c, (420 - cam) * m, floor, (520 - cam) * m, floor + H * 0.02f, NEON);
        for (int i = 205; i < 390; i += 17) image(c, "rock", (i - cam) * m, floor + H * 0.01f, H * (0.03f + (i % 5) * 0.01f), false);
        float base = floor - y * m;
        if (up && fuel > 0 && mode == PLAY) box(c, W / 2 - H * 0.012f, base - H * 0.02f, W / 2 + H * 0.012f, base + H * 0.07f, 0xFFFF8A30);
        image(c, "lm", W / 2, base, H * 0.18f, false);
        write(c, String.format(t("الارتفاع %.0f   السرعة ↓%.1f ↔%.1f   الوقود %.0f\nالهدف: %.0f م~ALT %.0f   SPEED ↓%.1f ↔%.1f   FUEL %.0f\nTARGET: %.0f m"), y, -vy, vx, fuel, 470 - x), H * 0.02f, 0.045f, fuel < 10 ? 0xFFFF3355 : NEON);
        if (alarm > 0) write(c, t("إنذار 1202 - استمر!~1202 ALARM - GO!"), H * 0.2f, 0.08f, 0xFFFF3355);
    }

    void drawRover(Canvas c) {
        float m = H / 40, floor = H * 0.68f, cam = x - W / 3 / m;
        space(c, x * 0.5f);
        Path p = new Path();
        p.moveTo(0, H);
        for (float sx = 0; sx <= W + 8; sx += 8) p.lineTo(sx, floor - ground(cam + sx / m) * m);
        p.lineTo(W + 8, H);
        p.close();
        c.save(); c.clipPath(p); tiles(c, cam * m, floor - 4 * m); c.restore();
        image(c, "lm", (-6 - cam) * m, floor, H * 0.3f, false);
        for (int i = 0; i < 3; i++) {
            float sx = (stations[i] - cam) * m, gy = floor - ground(stations[i]) * m;
            box(c, sx, gy - H * 0.2f, sx + 6, gy, Color.LTGRAY);
            box(c, sx + 6, gy - H * 0.2f, sx + H * 0.1f, gy - H * 0.14f, taken[i] ? NEON : PURPLE);
        }
        // عربة بعجلتين على التضاريس
        float r = m * 1.1f, lift = y - ground(x);
        float lx = W / 3 - 2.4f * m, rx = W / 3 + 2.4f * m;
        float ly = floor - (ground(x - 2.4f) + lift) * m - r, ry = floor - (ground(x + 2.4f) + lift) * m - r;
        c.save();
        c.rotate((float) Math.toDegrees(Math.atan2(ry - ly, rx - lx)), W / 3, (ly + ry) / 2);
        float mid = (ly + ry) / 2;
        box(c, lx - r, mid - 1.6f * m, rx + r, mid - 0.7f * m, 0xFFB8BCC8);
        box(c, W / 3 - 1.8f * m, mid - 2.2f * m, W / 3 + 0.8f * m, mid - 1.6f * m, 0xFFC99A2E);
        image(c, "man", W / 3 - 0.4f * m, mid - 1.4f * m, 3.6f * m, false);
        box(c, W / 3 + 2.2f * m, mid - 4 * m, W / 3 + 2.4f * m, mid - 1.6f * m, Color.LTGRAY);
        paint.setColor(NEON); c.drawCircle(W / 3 + 2.3f * m, mid - 4.2f * m, 0.6f * m, paint);
        c.restore();
        for (float[] w : new float[][]{{lx, ly}, {rx, ry}}) {
            paint.setColor(0xFF23222B); c.drawCircle(w[0], w[1], r, paint);
            paint.setColor(0xFFC99A2E); c.drawCircle(w[0], w[1], r * 0.45f, paint);
            paint.setColor(Color.WHITE); paint.setStrokeWidth(4);
            double a = x / 1.1f;
            c.drawLine(w[0], w[1], w[0] + (float) Math.cos(a) * r, w[1] + (float) Math.sin(a) * r, paint);
        }
        paint.setColor(Color.WHITE);
        float next = 0;
        for (int i = 2; i >= 0; i--) if (!taken[i]) next = stations[i];
        write(c, String.format(t("الأكسجين %.0f   العينات %d/3   الضرر %d/3\nالمسافة %.0f م~OXYGEN %.0f   SAMPLES %d/3   DAMAGE %d/3\nDISTANCE %.0f m"), time, got, damage, Math.abs(next - x)), H * 0.02f, 0.045f, time < 20 ? 0xFFFF3355 : NEON);
    }

    void drawShip(Canvas c) {
        space(c, time * W * 0.1f);
        image(c, "mars", W * 0.9f, H * 0.5f + H * time / 300, H * (0.08f + time / 150), false);
        for (float[] o : rocks) {
            if (o[0] < -0.1f) continue;
            if (o[3] == 1) { paint.setColor(NEON); c.drawCircle(o[0] * W, o[1] * H, H * 0.03f, paint); paint.setColor(Color.WHITE); }
            else image(c, "rock", o[0] * W, (o[1] + o[2] / 2) * H, o[2] * H, false);
        }
        c.save();
        c.rotate(90, W * 0.2f, y * H);
        if (hit <= 0 || (int) (hit * 10) % 2 == 0) image(c, "ship", W * 0.2f, y * H + H * 0.13f, H * 0.26f, false);
        c.restore();
        if (up && power > 0) { paint.setColor(0x5500E5FF); c.drawCircle(W * 0.2f, y * H, H * 0.15f, paint); paint.setColor(Color.WHITE); }
        write(c, String.format(t("المسافة المتبقية %.0f   الطاقة %.0f   الهيكل %d/3~TIME TO MARS %.0f   POWER %.0f   HULL %d/3"), Math.max(0, 75 - time), power, hull), H * 0.02f, 0.045f, NEON);
        if (time % 15 > 8 && !flare()) write(c, t("توهج شمسي قادم!~SOLAR FLARE INCOMING!"), H * 0.14f, 0.07f, 0xFFFF8A30);
        if (flare()) box(c, 0, 0, W, H, 0x55FF6A00);
    }

    RectF button(int i) {
        float s = H * 0.2f, l = i == 0 ? s * 0.3f : i == 1 ? s * 1.5f : W - s * 1.3f;
        return new RectF(l, H - s * 1.1f, l + s, H - s * 0.1f);
    }

    void drawButtons(Canvas c) {
        String[] labels = {level >= 3 ? "▲" : "◀", level >= 3 ? "▼" : "▶", level == 1 ? "▲" : level == 2 ? "■" : "◆"};
        boolean[] on = {left, right, up};
        text.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) {
            RectF r = button(i);
            panel(c, r, on[i]);
            text.setTextSize(H * 0.09f);
            text.setColor(NEON);
            c.drawText(labels[i], r.centerX(), r.centerY() + H * 0.03f, text);
        }
        text.setTextAlign(Paint.Align.LEFT);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (mode != PLAY) {
            if (action != MotionEvent.ACTION_DOWN) return true;
            if (mode == STORY) {
                if (++page >= pages().length) start();
            } else if (mode == LOSE) start();
            else if (mode == WIN) {
                page = 0;
                if (level >= 4 && level < 13) { level++; mode = STORY; }
                else mode = OUTRO;
            }
            else if (++page >= pages().length) {
                if (level < 13) { level++; page = 0; mode = STORY; }
                else host.showMenu();
            }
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
