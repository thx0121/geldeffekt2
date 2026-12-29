package de.geldeffekt;

import java.awt.Color;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Zeichnet alle Animationen, Stufe 1 bis 9. */
final class Effects {
    private static final String[] TITLES = {"", "Nice!", "Stark!", "FETT!", "KRASS!", "MILLIONÄR!", "WAHNSINN!", "LEGENDÄR!", "MILLIARDÄR!"};
    private static final int[] COLORS = {0xFFFFFF, 0x7CFC7C, 0x55FFFF, 0x6FA8FF, 0xFFD23F, 0xFF8C2E, 0xFF55FF, 0xFF4060, 0xFFE070};

    /** Pro Stufe 10 Muster, damit nicht immer dasselbe kommt. */
    private static final String[] MIX = {"0123456789", "0123456789", "0123456789", "0123456789", "0123456789", "0123456789", "0123456789", "0123456789", "0123456789"};
    private static final String[] FORMS = {"gerade", "versetzt", "diagonal", "kreuz", "welle"};

    private GuiGraphics g;
    private Font font;

    void setVariant(int variant) {
        forcedVariant = variant;
    }

    void draw(GuiGraphics graphics, double time, int level, double money, String sender, double random) {
        g = graphics;
        font = Minecraft.getInstance().font;
        paint(graphics.guiWidth(), graphics.guiHeight(), time, level, money, sender, random);
    }

    static double duration(int level) {
        return level <= 4 ? 1.8 + level * 0.7 : 5.5 + (level - 5) * 1.8;
    }

    /** Aufladezeit vor der Explosion. */
    static double charge(int level) {
        return level < 6 ? 0 : 0.7 + (level - 6) * 0.5;
    }

    private double w;
    private double h;
    private double cx;
    private double cy;
    private double t;
    private double b;
    private double fade;
    private double seed;
    private double sc;
    private int tier;
    private int color;
    private int variant;
    private String form;
    private int forcedVariant = -1;

    private double rnd(int i, int k) {
        double v = Math.sin(i * 127.1 + k * 311.7 + seed) * 43758.5453;
        return v - Math.floor(v);
    }

    private void paint(double width, double height, double time, int level, double money, String sender, double random) {
        w = width;
        h = height;
        cx = w / 2;
        cy = h * 0.36;
        t = time;
        tier = level;
        seed = random;
        sc = level <= 5 ? 1 : 1 + (level - 5) * 0.6;
        variant = forcedVariant >= 0 ? forcedVariant : MIX[level - 1].charAt(((int) Math.abs(seed * 7.3)) % 10) - '0';
        form = FORMS[(level + variant) % FORMS.length];
        b = t - charge(tier);
        fade = Math.max(0, Math.min(1, Math.min(t / 0.15, (duration(tier) - t) / 0.8)));
        color = tier >= 7 ? hsv(t * 0.3, 0.6) : tierColor(tier);
        if (b < 0) {
            chargeUp();
            return;
        }
        if (tier >= 6) camera();
        if (tier >= 6) {
            box(cx, h / 2, w / 2, h / 2, 0, argb(fade * (0.25 + 0.3 * Math.exp(-b)), 0x080018));
            if ((t / 0.75) % 1 < 0.24) box(cx, h / 2, w / 2, h / 2, 0, argb(fade * 0.09, 0xFFFFFF));
        }
        if (tier >= 7) vortex();
        if (tier >= 5) rays();
        layer();
        if (tier >= 4) border();
        if (tier >= 8) flames();
        layer();
        if (tier >= 4) shockwaves();
        if (tier >= 7) meteors();
        layer();
        if (tier >= 2) coinRain();
        layer();
        if (tier >= 4) coinBlast();
        layer();
        if (tier >= 4) fireworks();
        layer();
        if (tier >= 6) lightning();
        if (tier >= 8) orbit();
        layer();
        if (tier >= 9) crown();
        text(money, sender);
        layer();
        if (tier >= 4 && b < 0.5) box(cx, h / 2, w / 2, h / 2, 0, argb((0.3 + tier * 0.05) * (1 - b / 0.5), 0xFFFFFF));
        if (tier >= 6) {
            g.pose().popMatrix();
            if (b < 0.6) box(cx, h / 2, w / 2, h / 2, 0, argb((0.75 + (tier - 6) * 0.1) * (1 - b / 0.6), 0xFFFFFF));
            if ((t / 0.55) % 1 < 0.16) box(cx, h / 2, w / 2, h / 2, 0, argb(fade * 0.12, hue(t * 0.8)));
            if (((t + 0.27) / 0.55) % 1 < 0.16) box(cx, h / 2, w / 2, h / 2, 0, argb(fade * 0.12, 0xFFFFFF));
        }
    }

    /** Nach dem Einschlag wackelt das ganze Bild. */
    private void camera() {
        double age = b;
        if (age > 1.4) return;
        double amp = (1.4 - age) * (1.4 - age) * (tier - 5) * (tier - 5) * 0.3;
        double x = Math.sin(t * 61) * amp + (rnd(7, 3) - 0.5) * amp * 1.5;
        double y = Math.cos(t * 53) * amp + (rnd(7, 4) - 0.5) * amp * 1.5;
        double zoom = 1 + amp * 0.002;
        g.pose().pushMatrix();
        g.pose().translate((float) (w / 2), (float) (h / 2));
        g.pose().rotate((float) (Math.sin(t * 37) * amp * 0.01));
        g.pose().scale((float) zoom, (float) zoom);
        g.pose().translate((float) (x - w / 2), (float) (y - h / 2));
    }

    /** Bildschirm wird dunkel, Energie wird in die Mitte gesaugt. */
    private void chargeUp() {
        double p = t / charge(tier);
        box(cx, h / 2, w / 2, h / 2, 0, argb(0.6 * p, 0x05000F));
        layer();
        int count = 60 + (tier - 6) * 60;
        for (int i = 0; i < count; i++) {
            double q = (rnd(i, 1) + t * (0.8 + p)) % 1;
            double d = (1 - q) * (1 - q) * w * 0.6 + 4;
            double a = rnd(i, 2) * 6.283 + q * 2.5;
            box(cx + Math.cos(a) * d, cy + Math.sin(a) * d, 3 + (1 - q) * 14, 0.9, a + 0.5, argb(q * p, i % 3 == 0 ? 0xFFFFFF : hsv(rnd(i, 3), 0.6)));
        }
        layer();
        double shake = p * p * 4;
        orb(cx + Math.sin(t * 60) * shake, cy + Math.cos(t * 51) * shake, (8 + p * p * (18 + tier * 4)) * sc, color, 0.4 + 0.5 * p);
        for (int k = 0; k < 3; k++) ring(cx, cy, (1 - (p * 3 + k * 0.33) % 1) * h * 0.7, 2 * sc, argb(p * 0.8, k == 1 ? 0xFFFFFF : color), 36);
    }

    private void vortex() {
        int arms = (tier - 3) * 2;
        int steps = 22;
        double twist = form == "gerade" ? 2.1 : form == "kreuz" ? 4.4 : 3.4;
        for (int a = 0; a < arms; a++) {
            for (int i = 1; i <= steps; i++) {
                double q = i / 22.0;
                double angle = a * 6.283 / arms + q * twist - t * (form == "welle" ? 2.1 : 1.3);
                double d = q * h * 0.75 * Math.min(1, b * 2);
                double s = 2 + q * 9;
                box(cx + Math.cos(angle) * d * 1.5, cy + Math.sin(angle) * d, s, s * 0.5, angle + 1.2, argb(fade * 0.4 * (1 - q * 0.7), hsv(q * 0.4 + a / 9.0 + t * 0.1, 0.75)));
            }
        }
    }

    private void rays() {
        int count = 10 + (tier - 5) * 3;
        double length = (w + h) * 0.45 * Math.min(1, b * 4);
        double spin = form == "welle" ? 0.9 : form == "kreuz" ? 0.15 : 0.4;
        count = form == "kreuz" ? 4 : form == "diagonal" ? 3 : count;
        for (int i = 0; i < count; i++) {
            double a = 6.283 * i / count + t * spin + (form == "diagonal" ? 0.79 : 0);
            int c = tier >= 7 ? hsv(i / 8.0 + t * 0.2, 0.5) : color;
            for (int k = 0; k < 4; k++) {
                double d = length * (k + 0.5) / 4;
                box(cx + Math.cos(a) * d, cy + Math.sin(a) * d, length / 8, 3 + k * 5, a, argb(fade * (0.26 - k * 0.055), c));
            }
        }
    }

    private void border() {
        double pulse = 0.7 + 0.3 * Math.sin(t * 6);
        int size = 8 + tier * 5;
        for (int i = 0; i < size; i++) {
            double q = i / (double) size;
            int c = argb(fade * pulse * 0.75 * (1 - q) * (1 - q), tier >= 7 ? hsv(t * 0.3 + q * 0.3, 0.7) : color);
            box(cx, i + 0.5, w / 2 - i, 0.5 * sc, 0, c);
            box(cx, h - i - 0.5, w / 2 - i, 0.5 * sc, 0, c);
            box(i + 0.5, h / 2, 0.5 * sc, h / 2 - i, 0, c);
            box(w - i - 0.5, h / 2, 0.5 * sc, h / 2 - i, 0, c);
        }
    }

    private void flames() {
        int count = 64;
        for (int i = 0; i < count; i++) {
            double x = (i + 0.5) * w / count;
            double height = h * (0.2 + 0.12 * Math.sin(t * 5 + i * 1.7) + 0.08 * Math.sin(t * 9 + i * 0.6)) * sc;
            for (int k = 0; k < 4; k++) {
                double part = Math.max(1, height * (1 - k * 0.25));
                box(x, h - part / 2, w / count * (0.8 - k * 0.15), part / 2, 0, argb(fade * 0.45, tier >= 9 ? hsv(i / 64.0 + t * 0.2 + k * 0.08, 0.7) : (k == 0 ? 0xFF3010 : k == 1 ? 0xFF9020 : k == 2 ? 0xFFE060 : 0xFFF6C0)));
            }
        }
    }

    private void shockwaves() {
        int count = tier - 2;
        for (int i = 0; i < count; i++) {
            double age = b - (i < 3 ? i * 0.16 : 1.2 + (i - 3) * 0.9);
            if (age < 0 || age > 1.1) continue;
            double p = age / 1.1;
            double r = (1 - (1 - p) * (1 - p)) * w * 0.75;
            ring(cx, cy, r, (1 + 6 * (1 - p)) * sc, argb(fade * (1 - p) * 0.95, i % 2 == 0 ? 0xFFFFFF : color), 40);
            if (tier >= 6) ring(cx, cy, r * 0.5, 1.5 * (1 - p) * sc, argb(fade * (1 - p) * 0.7, hsv(i * 0.2 + t * 0.3, 0.6)), 28);
        }
    }

    private void meteors() {
        int count = (tier - 5) * 9;
        for (int i = 0; i < count; i++) {
            double age = b - 0.5 - rnd(i, 21) * (duration(tier) - charge(tier) - 2);
            if (age < 0 || age > 1.2) continue;
            double x = w * (0.2 + rnd(i, 22) * 1.1) - age * w * 0.55;
            double y = -20 + age * h * 1.2;
            double a = Math.atan2(h * 1.2, -w * 0.55);
            int c = hsv(rnd(i, 23), 0.55);
            for (int k = 0; k < 6 + (tier - 6); k++) {
                box(x - Math.cos(a) * k * 11, y - Math.sin(a) * k * 11, 7 + (tier - 6), 4.4 - k * 0.5, a, argb(fade * Math.max(0, 0.9 - k * 0.12), k == 0 ? 0xFFFFFF : c));
            }
        }
    }

    private void coin(double x, double y, double r, double turn, double rot) {
        double half = Math.max(0.6, r * Math.abs(Math.cos(turn)));
        box(x, y, half, r * 0.72, rot, argb(fade, 0xC98A10));
        box(x, y, half * 0.72, r, rot, argb(fade, 0xFFC928));
        if (half > 1.5) box(x, y, half * 0.25, r * 0.55, rot, argb(fade, 0xFFF3A8));
    }

    private void coinRain() {
        int count = tier <= 3 ? (tier - 1) * 15 : (30 + tier * 6) * (tier >= 6 ? 2 : 1);
        for (int i = 0; i < count; i++) {
            double age = b - rnd(i, 1) * (duration(tier) - charge(tier)) * 0.65;
            if (age < 0) continue;
            double x = rnd(i, 3) * w;
            if (form == "diagonal") x = w * (rnd(i, 3) * 0.5 + 0.25) + age * w * 0.45;
            if (form == "welle") x = w * 0.5 + Math.sin(age * 6 + i * 0.7) * w * 0.35;
            if (form == "versetzt") x += (i % 2 == 0 ? 0 : 12);
            double y = -10 + (70 + rnd(i, 2) * 110) * age + 60 * age * age;
            if (y > h + 10 || x < -12 || x > w + 12) continue;
            coin(x, y, 3 + rnd(i, 4) * 3, age * (3 + rnd(i, 5) * 5), 0);
        }
    }

    /** Muenzen schiessen aus der Mitte, ab Stufe 6 in mehreren Wellen. */
    private void coinBlast() {
        int waves = tier >= 6 ? (tier - 4) * 3 : 1;
        int count = 40 + tier * 12;
        for (int v = 0; v < waves; v++) {
            double age = b - v * 1.1;
            if (age < 0 || age > 2.4) continue;
            for (int i = 0; i < count; i++) {
                int n = i + v * 100;
                double a = rnd(n, 11) * 6.283;
                double speed = h * (0.35 + rnd(n, 12) * 0.95);
                double x = cx + Math.cos(a) * speed * age * 1.4;
                double y = cy + (Math.sin(a) - 0.5) * speed * age + h * 0.75 * age * age;
                if (y > h + 10 || x < -10 || x > w + 10) continue;
                coin(x, y, (3 + rnd(n, 13) * 4) * (1 + (tier - 4) * 0.25), age * 9 + i, age * 3 + i);
            }
        }
    }

    private void fireworks() {
        int bursts = 4 + (tier - 4) * 3;
        double span = duration(tier) - charge(tier) - 1.5;
        for (int k = 0; k < bursts; k++) {
            double age = b - 0.2 - k * span / bursts;
            if (age < 0 || age > 1.4) continue;
            double x = w * (0.08 + 0.84 * rnd(k, 31));
            double y = h * (0.1 + 0.5 * rnd(k, 32));
            double p = age / 1.4;
            double dist = (40 + rnd(k, 33) * 45) * (1 - (1 - p) * (1 - p) * (1 - p));
            double hue = rnd(k, 34);
            int parts = 32 + (tier - 4) * 14;
            for (int i = 0; i < parts; i++) {
                double a = 6.283 * i / parts + k;
                double d = dist * (i % 2 == 0 ? 1 : 0.6);
                box(x + Math.cos(a) * d, y + Math.sin(a) * d + 30 * p * p, (1 + 6 * (1 - p)) * (1 + (tier - 4) * 0.12), 1.1 * sc, a, argb(fade * (1 - p * p), i % 4 == 0 ? 0xFFFFFF : hsv(hue + (i % 2) * 0.12, 0.7)));
            }
        }
    }

    private void lightning() {
        int bolts = (tier - 4) * (tier - 4);
        double cycle = 0.95;
        for (int k = 0; k < bolts; k++) {
            double local = b + k * cycle / bolts;
            int round = fl(local / cycle);
            double p = local / cycle - round;
            if (p > 0.5) continue;
            int id = round * 17 + k * 5;
            double x = w * rnd(id, 41);
            double y = 0;
            double alpha = fade * (1 - p * 2);
            for (int i = 0; i < 12; i++) {
                double nx = x + (rnd(id, 50 + i) - 0.5) * w * 0.12;
                double ny = y + h / 12;
                line(x, y, nx, ny, 7 * sc, argb(alpha * 0.35, 0x80A0FF));
                line(x, y, nx, ny, 1.6 * sc, argb(alpha, 0xFFFFFF));
                if (i % 3 == 1) line(x, y, x + (rnd(id, 70 + i) - 0.5) * w * 0.2, y + h * 0.14, 1, argb(alpha * 0.8, 0xB0C8FF));
                x = nx;
                y = ny;
            }
        }
    }

    /** Diamanten kreisen um den Betrag. */
    private void orbit() {
        int count = (tier >= 9 ? 20 : 12) * 2;
        double grow = Math.min(1, b * 1.5);
        for (int i = 0; i < count; i++) {
            double a = 6.283 * i / count + t * 1.4;
            double x = cx + Math.cos(a) * w * 0.45 * grow;
            double y = cy + Math.sin(a) * h * 0.3 * grow;
            double s = (5 + 2 * Math.sin(a)) * sc;
            box(x, y, s, s, 0.785, argb(fade, 0x1BB5B0));
            box(x, y, s * 0.7, s * 0.7, 0.785, argb(fade, 0x5DF2E8));
            box(x - s * 0.2, y - s * 0.3, s * 0.25, s * 0.25, 0.785, argb(fade, 0xFFFFFF));
        }
    }

    private void crown() {
        String art = "10001000110101011111111111111112131211111111";
        double drop = Math.max(0, 1 - b * 1.6);
        double s = Math.min(5, w / 110);
        for (int i = 0; i < 44; i++) {
            char c = art.charAt(i);
            if (c == '0') continue;
            int row = fl(i / 11.0);
            int col = i % 11;
            box(cx + (col - 5) * s * 2, h * 0.08 - drop * drop * h * 0.4 + row * s * 2 + Math.sin(t * 3) * 2, s, s, 0, argb(fade, c == '2' ? 0xFF3050 : c == '3' ? 0x40E0FF : (row == 3 ? 0xD99A10 : 0xFFD030)));
        }
    }

    /** Der Betrag erscheint in wechselnder Anordnung. */
    private void place(String s, double x, double y, double scale, int c, int i) {
        if (form == "welle") {
            label(s, x, y + Math.sin(t * 6 - i * 0.7) * scale * 1.6, scale, c);
        } else if (form == "diagonal") {
            label(s, x + i * scale * 1.2, y + i * scale * 0.6, scale, c);
        } else if (form == "kreuz") {
            label(s, x + (i % 2 == 0 ? -2 : 2) * scale * 1.5, y, scale, c);
        } else if (form == "versetzt") {
            label(s, x, y + (i % 2 == 0 ? 0 : scale * 1.1), scale, c);
        } else {
            label(s, x, y, scale, c);
        }
    }

    private void text(double money, String sender) {
        double count = Math.min(1, b / (0.3 + tier * 0.2));
        double left = 1 - count;
        String value = format(count >= 1 ? money : money * (1 - left * left * left), money);
        double p = Math.min(1, b / 0.35) - 1;
        double pop = Math.max(0.05, 1 + 2.7 * p * p * p + 1.7 * p * p);
        double beat = tier >= 6 ? 1 + 0.05 * Math.sin(t * 7) : 1;
        double scale = Math.min((1.3 + tier * 0.45) * sc, w * 0.7 / textWidth(format(money, money))) * pop * beat;
        double shake = tier >= 4 ? Math.max(0, 1.2 - b) * (tier - 2) * sc : 0;
        double x = cx + Math.sin(t * 45) * shake;
        double y = cy + Math.cos(t * 38) * shake;
        if (fade < 0.05) return;
        if (tier >= 5) {
            double split = 1 + shake * 0.8;
            label(value, x - split, y, scale, argb(fade * 0.55, 0xFF2050));
            label(value, x + split, y, scale, argb(fade * 0.55, 0x20E0FF));
            layer();
        }
        if (tier >= 6) {
            double pen = x - textWidth(value) * scale / 2;
            for (int i = 0; i < len(value); i++) {
                String c = value.substring(i, i + 1);
                double cw = textWidth(c) * scale;
                double lx = pen + cw / 2;
                double ly = y;
                double k = Math.max(0, 1 - b * 1.6);
                if (k > 0) {
                    lx += (rnd(i, 60) - 0.5) * w * 0.5 * k;
                    ly += (rnd(i, 61) - 0.5) * h * 0.5 * k;
                } else if (tier >= 8) {
                    ly += Math.sin(t * 5 - i * 0.5) * scale * 1.4;
                }
                place(c, lx, ly, scale, argb(fade, tier >= 7 ? hsv(t * 0.5 - i * 0.07, 0.45) : (i % 2 == 0 ? 0xFFD23F : 0xFFB02E)), i);
                pen += cw;
            }
        } else {
            label(value, x, y, scale, argb(fade, color));
        }
        String title = title(tier);
        if (tier >= 2) {
            double slam = tier >= 4 ? 1 + 3 * Math.max(0, 1 - b * 3) : 1;
            label(title, x, y - 9 * scale, Math.max(0.1, scale * 0.6 * slam), argb(fade, 0xFFFFFF));
        }
        if (sender != null) label("von " + sender, x, y + 6 * scale + 8, tier >= 6 ? 1.6 : 1, argb(fade, 0xEEEEEE));
    }

    private void ring(double x, double y, double r, double thick, int c, int parts) {
        for (int i = 0; i < parts; i++) {
            double a = 6.283 * i / parts;
            box(x + Math.cos(a) * r, y + Math.sin(a) * r, r * 3.3 / parts, thick, a + 1.571, c);
        }
    }

    private void orb(double x, double y, double r, int c, double alpha) {
        for (int k = 0; k < 6; k++) {
            double s = r * (1.6 - k * 0.24);
            box(x, y, s, s, k * 0.5 + t * 2, argb(alpha * 0.4, k >= 4 ? 0xFFFFFF : c));
            box(x, y, s, s, k * 0.5 + t * 2 + 0.785, argb(alpha * 0.4, k >= 4 ? 0xFFFFFF : c));
        }
    }

    private void line(double x0, double y0, double x1, double y1, double thick, int c) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        box((x0 + x1) / 2, (y0 + y1) / 2, Math.sqrt(dx * dx + dy * dy) / 2, thick, Math.atan2(dy, dx), c);
    }

    private void layer() { g.nextStratum(); }
    private static int fl(double v) { return (int) Math.floor(v); }
    private static int len(String s) { return s.length(); }
    private static int tierColor(int level) { return COLORS[level - 1]; }
    private static String title(int level) { return TITLES[level - 1]; }
    private double textWidth(String s) { return Math.max(1, font.width(s)); }
    private static int hsv(double hue, double sat) { return Color.HSBtoRGB((float) (hue - Math.floor(hue)), (float) sat, 1f) & 0xFFFFFF; }
    private static int hue(double h) { return Color.HSBtoRGB((float) (h - Math.floor(h)), 0.5f, 1f) & 0xFFFFFF; }

    private static int argb(double alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static String format(double value, double total) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.GERMANY);
        nf.setMaximumFractionDigits(total < 100 ? 2 : 0);
        return "+$" + nf.format(value);
    }

    /** Rechteck um seinen Mittelpunkt, mit halber Breite/Hoehe und Drehung. */
    private void box(double x, double y, double hw, double hh, double rot, int c) {
        if ((c >>> 24) == 0 || hw <= 0 || hh <= 0) return;
        g.pose().pushPose();
        g.pose().translate((float) x, (float) y, 0f);
        if (rot != 0) g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float) rot));
        g.pose().scale((float) hw, (float) hh, 1f);
        g.fill(-1, -1, 1, 1, c);
        g.pose().popPose();
    }

    private void label(String s, double x, double y, double scale, int c) {
        g.pose().pushPose();
        g.pose().translate((float) x, (float) y, 0f);
        g.pose().scale((float) scale, (float) scale, 1f);
        g.pose().translate(-font.width(s) / 2f, -4f, 0f);
        g.text(font, s, 0, 0, c, true);
        g.pose().popPose();
    }
}
