package com.bottmc.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;

// the payment celebration: flash, light rays, shockwaves, fireworks, spinning coins and a shaking total
public final class Fx {
    private static long played;

    private static int rainbow(float hue, int alpha) { return alpha << 24 | (java.awt.Color.HSBtoRGB(hue, 0.85f, 1f) & 0xFFFFFF); }

    private static void dot(GuiGraphicsExtractor g, double x, double y, int s, int color) {
        g.fill((int) x - s / 2, (int) y - s / 2, (int) x - s / 2 + s, (int) y - s / 2 + s, color);
    }

    // a galaxy spins inward for 2 seconds, then explodes
    private static void galaxy(GuiGraphicsExtractor g, int w, int h, int cx, int cy, long age, float fade) {
        g.fill(0, 0, w, h, (int) (190 * fade * Math.min(1f, age / 600f)) << 24 | 0x05010F);
        for (int i = 0; i < 160; i++)
            dot(g, i * 137 % w, i * 71 % h, i % 11 == 0 ? 2 : 1, (int) ((120 + 120 * Math.sin(age / 150.0 + i)) * fade) << 24 | 0xFFFFFF);
        boolean boom = age >= 2000;
        float after = boom ? (age - 2000) / 1000f : 0;
        float shrink = boom ? 0 : 1 - age / 2000f * 0.85f;
        for (int arm = 0; arm < 4; arm++) for (int i = 0; i < 70; i++) {
            double a = arm * Math.PI / 2 + i * 0.11 + age / (boom ? 1400.0 : 500.0 - age / 6.0);
            double d = boom ? (i * 2.2 + 8) * (1 + after * (1.2 + i % 5 * 0.35)) : i * 2.6 * shrink;
            dot(g, cx + Math.cos(a) * d, cy + Math.sin(a) * d * 0.6, i % 9 == 0 ? 5 : 3,
                    rainbow(0.6f + i / 220f + arm * 0.04f, (int) (255 * fade * Math.max(0, 1 - after / 6f))));
        }
        if (!boom) {
            int core = 4 + (int) (age / 140);
            for (int r = core; r > 0; r -= 3) dot(g, cx, cy, r * 2, 0x40FFF0C0);
            return;
        }
        if (age < 2600) g.fill(0, 0, w, h, (int) (255 * (1 - (age - 2000) / 600f)) << 24 | 0xFFFFFF);
        for (int ring = 0; ring < 4; ring++) {
            double r = (after - ring * 0.25) * w * 0.45;
            if (r <= 0 || r > w) continue;
            for (int i = 0; i < 120; i++)
                dot(g, cx + Math.cos(i * Math.PI / 60) * r, cy + Math.sin(i * Math.PI / 60) * r * 0.6, 3,
                        rainbow(ring * 0.2f + after / 4, (int) (230 * fade * Math.max(0, 1 - r / w))));
        }
        for (int i = 0; i < 90; i++) { // flying planet chunks
            double a = i * 2.39996, d = after * (40 + i * 37 % 220);
            dot(g, cx + Math.cos(a) * d, cy + Math.sin(a) * d, 2 + i % 4 * 2, rainbow(0.02f + i % 7 * 0.02f, (int) (255 * fade)));
        }
    }

    public static void draw(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - Bott.fxStart;
        // bigger payments get a bigger show: 1M+, 10M+, 100M+ and 1B+
        long amount = Bott.fxAmount;
        int tier = amount >= 1_000_000_000L ? 4 : amount >= 100_000_000L ? 3 : amount >= 10_000_000L ? 2 : 1;
        int life = tier == 4 ? 9000 : tier == 3 ? 6500 : tier == 2 ? 5000 : 3500;
        if (!Bott.fx || age > life) return;
        Minecraft c = Minecraft.getInstance();
        if (played != Bott.fxStart) {
            played = Bott.fxStart;
            var sound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_LEVELUP);
            c.getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 0.9f, 1f));
        }
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 3;
        float fade = Math.min(1f, (life - age) / 1000f);
        if (tier == 4) galaxy(g, w, h, cx, cy, age, fade);
        if (tier == 3 && age < 400) g.fill(0, 0, w, h, (int) (200 * (1 - age / 400f)) << 24 | 0xFFE680);
        for (int ray = 0; tier == 3 && ray < 16; ray++) {
            double a = ray * Math.PI / 8 + age / 900.0;
            for (int d = 30; d < w / 2; d += 8) {
                int x = cx + (int) (Math.cos(a) * d), y = cy + (int) (Math.sin(a) * d), s = 2 + d / 30;
                g.fill(x - s / 2, y - s / 2, x + s / 2, y + s / 2, rainbow(ray / 16f, (int) (70 * fade)));
            }
        }
        for (int ring = 0; ring < (tier == 4 ? 0 : tier); ring++) {
            long p = (age + ring * 300) % 900;
            for (int i = 0; i < 72; i++) {
                int x = cx + (int) (Math.cos(i * Math.PI / 36) * p / 3), y = cy + (int) (Math.sin(i * Math.PI / 36) * p / 3);
                g.fill(x - 1, y - 1, x + 2, y + 2, (int) ((900 - p) / 4 * fade) << 24 | 0xFFFFFF);
            }
        }
        for (int burst = 0; burst < (tier == 1 ? 0 : tier == 2 ? 6 : 14); burst++) {
            long p = age - burst * 450;
            if (p < 0 || p > 1100) continue;
            int bx = 40 + burst * 137 % Math.max(1, w - 80), by = 30 + burst * 91 % Math.max(1, h / 2);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20, reach = (30 + i % 3 * 22) * Math.sin(p / 1100.0 * Math.PI / 2);
                int x = bx + (int) (Math.cos(a) * reach), y = by + (int) (Math.sin(a) * reach + p * p / 26000.0);
                g.fill(x, y, x + 3, y + 3, rainbow(burst * 0.17f + i % 3 * 0.05f, (int) (255 * (1 - p / 1100.0))));
            }
        }
        for (int i = 0; i < (tier == 4 ? 60 : tier * 35); i++) {
            int x = i * 97 % w, y = (int) ((age * (80 + i % 6 * 30) / 1000 + i * 61) % (h + 20)) - 10;
            int half = 1 + (int) (Math.abs(Math.sin(age / 120.0 + i)) * 4);
            g.fill(x - half, y - 4, x + half, y + 4, (int) (255 * fade) << 24 | 0xC88A00);
            g.fill(x - Math.max(1, half - 1), y - 3, x + Math.max(1, half - 1), y + 3, (int) (255 * fade) << 24 | 0xFFD830);
        }
        String big = "+" + Bott.money(Bott.fxAmount);
        float pop = age < 300 ? age / 300f * 6 : 5 + (float) Math.sin(age / 110.0) * 0.4f;
        int shake = age < 1500 ? (int) (Math.sin(age / 18.0) * 4) : 0;
        g.pose().pushMatrix();
        g.pose().translate(cx + shake, cy - 12);
        g.pose().scale(pop, pop);
        g.centeredText(c.font, big, 0, 0, rainbow(age / 900f % 1, 255));
        g.pose().popMatrix();
        g.pose().pushMatrix();
        g.pose().translate(cx, cy + 36);
        g.pose().scale(2, 2);
        g.centeredText(c.font, (tier == 4 ? "GALACTIC PAYDAY from " : tier == 3 ? "JACKPOT from " : tier == 2 ? "BIG MONEY from " : "PAID by ") + Bott.fxName, 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
    }
}
