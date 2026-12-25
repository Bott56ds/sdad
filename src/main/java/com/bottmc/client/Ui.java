package com.bottmc.client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

// smooth font and line icons, so the menu does not look like vanilla Minecraft
public final class Ui {
    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("bottclient", "ui"));

    public static Component t(String s) { return Component.literal(s).withStyle(st -> st.withFont(FONT)); }

    public static void icon(GuiGraphicsExtractor g, String name, int x, int y, int size) {
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("bottclient", "textures/ui/" + name + ".png"), x, y, 0, 0, size, size, size, size);
    }

    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        round(g, x, y, w, h, Math.min(6, Math.min(w, h) / 2), color);
    }

    // drawn in real screen pixels with soft edges, so corners are not blocky at high GUI scale
    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
        int alpha = color >>> 24;
        if (w <= 0 || h <= 0 || alpha == 0) return;
        int s = Math.max(1, (int) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
        int pw = w * s, ph = h * s, r = Math.min(radius * s, Math.min(pw, ph) / 2);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / s, 1f / s);
        g.fill(0, r, pw, ph - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5, cut = r - Math.sqrt(r * r - d * d);
            int full = (int) Math.ceil(cut);
            g.fill(full, i, pw - full, i + 1, color);
            g.fill(full, ph - i - 1, pw - full, ph - i, color);
            int soft = (int) (alpha * (full - cut));
            if (soft > 0) {
                int edge = (color & 0xFFFFFF) | (soft << 24);
                for (int row : new int[]{i, ph - i - 1}) {
                    g.fill(full - 1, row, full, row + 1, edge);
                    g.fill(pw - full, row, pw - full + 1, row + 1, edge);
                }
            }
        }
        g.pose().popMatrix();
    }

    // rounded box with a left to right gradient, drawn column by column in real pixels
    public static void grad(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int from, int to) {
        int s = Math.max(1, (int) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
        int pw = w * s, ph = h * s, r = Math.min(radius * s, Math.min(pw, ph) / 2);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / s, 1f / s);
        for (int i = 0; i < pw; i++) {
            double d = Math.max(0, r - Math.min(i, pw - 1 - i) - 0.5);
            int cut = (int) Math.round(r - Math.sqrt(r * r - d * d));
            g.fill(i, cut, i + 1, ph - cut, mix(from, to, i / (float) Math.max(1, pw - 1)));
        }
        g.pose().popMatrix();
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int p = (a >>> shift) & 255, q = (b >>> shift) & 255;
            out |= (int) (p + (q - p) * t) << shift;
        }
        return out;
    }

    public static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
        for (int i = 4; i > 0; i--) round(g, x - i, y - i, w + i * 2, h + i * 2, radius + i, (color & 0xFFFFFF) | 0x0E000000);
    }

    public static void text(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, String s, int x, int y, int color) { g.text(font, t(s), x, y, color); }

    public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
        round(g, x, y, 18, 10, 5, on ? Hub.accent : 0xFF3A3C48);
        round(g, x + (on ? 9 : 1), y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    // hides the vanilla look; the widgets still handle clicks and typing
    public static void prepare(java.util.List<?> widgets) {
        for (Object o : widgets) {
            if (o instanceof net.minecraft.client.gui.components.AbstractButton b) b.setAlpha(0f);
            if (o instanceof net.minecraft.client.gui.components.AbstractSliderButton s) s.setAlpha(0f);
        }
    }

    public static void skin(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, java.util.List<?> widgets) {
        for (Object o : widgets) {
            if (o instanceof net.minecraft.client.gui.components.AbstractSliderButton s) {
                int x = s.getX(), y = s.getY(), w = s.getWidth();
                double value = 0;
                try {
                    var f = net.minecraft.client.gui.components.AbstractSliderButton.class.getDeclaredField("value");
                    f.setAccessible(true);
                    value = f.getDouble(s);
                } catch (Exception ignored) {}
                round(g, x, y, w, 20, 0xF01B1C24);
                round(g, x + 6, y + 15, w - 12, 3, 0xFF3A3C48);
                round(g, x + 6, y + 15, Math.max(3, (int) ((w - 12) * value)), 3, Hub.accent);
                round(g, x + 3 + (int) ((w - 12) * value), y + 13, 7, 7, 0xFFFFFFFF);
                text(g, font, s.getMessage().getString(), x + 7, y + 3, 0xFFF2F2F7);
            } else if (o instanceof net.minecraft.client.gui.components.Button b) {
                String label = b.getMessage().getString();
                int x = b.getX(), y = b.getY(), w = b.getWidth();
                boolean side = w == 78, selected = label.startsWith("> "), on = label.endsWith(": ON"), sw = on || label.endsWith(": OFF");
                if (selected) label = label.substring(2);
                if (sw) label = label.substring(0, label.lastIndexOf(':'));
                if (!side || selected || b.isHovered()) round(g, x, y, w, 20, selected ? Hub.accent : b.isHovered() ? 0xF02C2E3A : 0xF01B1C24);
                if (side) {
                    String icon = switch (label) {
                        case "Sizes" -> "sliders"; case "Auction" -> "coin"; case "HUD" -> "monitor"; case "Settings" -> "key";
                        case "Crosshair" -> "eye"; default -> "grid";
                    };
                    icon(g, icon, x + 6, y + 5, 10);
                }
                text(g, font, label, x + (side ? 20 : 7), y + 5, 0xFFF2F2F7);
                if (sw) toggle(g, x + w - 23, y + 5, on);
            }
        }
    }
}
