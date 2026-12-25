package com.bottmc.client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.*;

public class Hub extends Screen {
    private static final String[] SIDE = {"Edit HUD", "Global Search", "Mods", "Profiles", "Keybinds", "Themes", "Preferences", "Changelog", "Feedback", "Credits", "Anti-Leak"};
    private static final String[] TABS = {"All Mods", "HUD", "Combat", "Quality of Life", "Donut SMP", "Other"};
    public static int accent = 0xFF10B981, theme;
    public static int game; // theme for hotbar, inventory and pause menu
    public static boolean menuOn = true, hotbarOn, invOn;
    private boolean pickingGame;
    private static final String[] THEMES = {"Dark", "Midnight", "Clear", "Ocean", "Forest", "Crimson", "Grape", "Slate", "Black", "Frost"};
    private static final int[][] BG = {{0xFA08090A, 0xFF101312, 0xFF141817}, {0xF80B1026, 0xFF121A3A, 0xFF1C2650}, {0x50101014, 0x40000000, 0x70202028},
            {0xF8062029, 0xFF0A2E3B, 0xFF104252}, {0xF80C1C12, 0xFF122A1B, 0xFF1A3D27}, {0xF8220A0E, 0xFF321016, 0xFF47171F}, {0xF8190C26, 0xFF261239, 0xFF361B50},
            {0xF82A2F38, 0xFF353C47, 0xFF434B58}, {0xFC000000, 0xFF08080A, 0xFF141418}, {0x60C8E8FF, 0x50204060, 0x80304A66},
            {0xFA06140F, 0xFF0C241B, 0xFF123326}}; // last row is Emerald
    private static final int EMERALD = 33;
    private static boolean flat(int which) { return which < 10 || which == EMERALD; }
    private static int[] shades(int which) { return BG[which == EMERALD ? 10 : which]; }
    private static final int[] ACCENTS = {0xFF10B981, 0xFF1FB8A8, 0xFF2F7BFF, 0xFF18A8E8, 0xFF22B455, 0xFF7CB518, 0xFFC9A000, 0xFFE8761F,
            0xFFE5383B, 0xFFE0457B, 0xFFD63AF9, 0xFF9D4EDD, 0xFF5A67D8, 0xFF0F9D8A, 0xFF8D6E63, 0xFF6B7280};
    private static final java.nio.file.Path THEME = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("botttheme.txt");
    static {
        try {
            String[] p = java.nio.file.Files.readString(THEME).trim().split(" ");
            accent = Integer.parseInt(p[0]); theme = Math.floorMod(Integer.parseInt(p[1]), 34);
            game = Math.floorMod(Integer.parseInt(p[2]), 34);
            menuOn = Boolean.parseBoolean(p[3]); hotbarOn = Boolean.parseBoolean(p[4]); invOn = Boolean.parseBoolean(p[5]);
        } catch (Exception ignored) {}
    }
    private int page = 2, tab, scroll;
    private String query = "";
    private final long opened = System.currentTimeMillis();
    private record Area(int x, int y, int w, int h, Runnable run) {}
    private final List<Area> areas = new ArrayList<>();
    public Hub() { super(Component.literal("BOTT CLIENT")); }

    // draws any theme into a rectangle: plain colors or clipped scenery
    public static void paint(GuiGraphicsExtractor g, int x, int y, int w, int h, int which) {
        if (flat(which)) { g.fill(x, y, x + w, y + h, shades(which)[0]); return; }
        g.enableScissor(x, y, x + w, y + h);
        Scenery.draw(g, x, y, w, h, which - 10);
        g.disableScissor();
    }

    // same as paint, but with rounded corners for the menus
    public static void paintRound(GuiGraphicsExtractor g, int x, int y, int w, int h, int which, int radius) {
        if (flat(which)) { Ui.round(g, x, y, w, h, radius, shades(which)[0]); return; }
        Scenery.clipX = x; Scenery.clipY = y; Scenery.clipW = w; Scenery.clipH = h; Scenery.radius = radius;
        paint(g, x, y, w, h, which);
        Scenery.radius = 0;
    }

    // draws a theme laid out for one rectangle but only inside another, to leave holes
    public static void part(GuiGraphicsExtractor g, int x, int y, int w, int h, int which, int cx, int cy, int cw, int ch) {
        if (cw <= 0 || ch <= 0) return;
        g.enableScissor(cx, cy, cx + cw, cy + ch);
        paint(g, x, y, w, h, which);
        g.disableScissor();
    }

    private float zoom() { return Math.min(1f, Math.min(width / 430f, height / 250f)); }
    private int left() { return (int) (width / zoom()) / 2 - 210; }
    private int top() { return (int) (height / zoom()) / 2 - 120; }

    @Override protected void init() {
        // search box sits outside the scaled drawing so typing and clicking stay vanilla
        EditBox box = addRenderableWidget(new EditBox(font, (int) ((left() + 312) * zoom()), (int) ((top() + 9) * zoom()), (int) (92 * zoom()), 16, Component.literal("Search")));
        box.setBordered(false);
        box.setTextColor(0x00FFFFFF); // typed text is drawn in the menu font instead
        box.setTextShadow(false);
        box.setValue(query);
        box.setResponder(s -> { query = s; scroll = 0; if (!s.isEmpty()) page = 2; });
    }

    private static String category(String n) {
        return switch (n) {
            case "CPS", "FPS", "Ping", "Keystrokes", "Coordinates", "Armor status", "Armor durability", "Totem counter", "Crystal counter", "Potion effects", "Inventory HUD", "Direction" -> "HUD";
            case "Hit indicator", "Toggle sprint", "Toggle sneak", "Zoom", "Low fire", "Sword position", "Shield position", "Crystal position" -> "Combat";
            case "Dark mode", "Fullbright", "FPS optimizer", "Chat timestamps", "No view bobbing", "No damage tilt", "No pumpkin overlay" -> "Quality of Life";
            case "Server info", "Armor warnings", "OG Donut scoreboard" -> "Donut SMP";
            default -> "Other";
        };
    }
    private static Item icon(String n) {
        return switch (category(n)) {
            case "HUD" -> Items.CLOCK; case "Combat" -> Items.DIAMOND_SWORD; case "Quality of Life" -> Items.SPYGLASS;
            case "Donut SMP" -> Items.EMERALD; default -> Items.COMPASS;
        };
    }

    private void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) { Ui.round(g, x, y, w, h, color); }
    private void txt(GuiGraphicsExtractor g, String s, int x, int y, int color) { g.text(font, Ui.t(s), x, y, color); }
    private int tw(String s) { return font.width(Ui.t(s)); }
    private void item(GuiGraphicsExtractor g, String label, int x, int y, int w, boolean selected, int mx, int my, Runnable run) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
        box(g, x, y, w, 16, selected ? (accent & 0xFFFFFF) | 0x40000000 : hover ? 0x18FFFFFF : 0x00000000);
        if (selected) Ui.round(g, x, y + 3, 2, 10, 1, accent);
        txt(g, label, x + 6, y + 4, 0xFFE8E8EE);
        areas.add(new Area(x, y, w, 16, run));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        
        areas.clear();
        float k = zoom();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k), x = left(), y = top();
        g.pose().pushMatrix();
        g.pose().scale(k, k);
        float p = Math.min(1f, (System.currentTimeMillis() - opened) / 380f), q = p - 1;
        float pop = 0.7f + 0.3f * (1 + 2.7f * q * q * q + 1.7f * q * q);
        g.pose().translate(x + 210, y + 120);
        g.pose().scale(pop, pop);
        g.pose().translate(-(x + 210), -(y + 120));
        if (p < 1) { // accent lines sweep out from the middle
            int reach = (int) (p * 230);
            g.fill(x + 210 - reach, y - 4, x + 210 + reach, y - 2, accent);
            g.fill(x + 210 - reach, y + 242, x + 210 + reach, y + 244, accent);
        }
        int look = menuOn ? theme : 0;
        Ui.glow(g, x, y, 420, 240, 14, accent);
        if (flat(look) && (shades(look)[0] >>> 24) > 0xF0) {
            Ui.grad(g, x - 1, y - 1, 422, 242, 15, accent, second());
            Ui.round(g, x, y, 420, 240, 14, shades(look)[0]);
        } else if (flat(look)) Ui.round(g, x, y, 420, 240, 14, shades(look)[0]);
        else paintRound(g, x, y, 420, 240, look, 14);
        Ui.round(g, x + 6, y + 6, 100, 228, 10, !menuOn ? BG[0][1] : flat(theme) ? shades(theme)[1] : 0xA0101014);
        if ((menuOn && theme == 20)) Scenery.lights(g, x + 14, y, 392);
        Ui.grad(g, x + 14, y + 14, 14, 14, 5, accent, second());
        txt(g, "B", x + 18, y + 17, 0xFF04110C);
        txt(g, "BOTT", x + 33, y + 17, 0xFFFFFFFF);
        small(g, "CLIENT", x + 33 + tw("BOTT") + 3, y + 18, 0.8f, second());
        String[] sideIcons = {"edit", "search", "grid", "user", "key", "brush", "sliders", "book", "chat", "star", "shield"};
        for (int i = 0; i < SIDE.length; i++) {
            int n = i, yy = y + 33 + i * 16;
            boolean hover = mx >= x + 12 && mx < x + 100 && my >= yy && my < yy + 14;
            if (page == i) {
                Ui.glow(g, x + 12, yy, 88, 14, 7, accent);
                Ui.grad(g, x + 12, yy, 88, 14, 7, accent, second());
            } else if (hover) Ui.round(g, x + 12, yy, 88, 14, 7, 0x18FFFFFF);
            Ui.icon(g, sideIcons[i], x + 18, yy + 2, 9);
            small(g, SIDE[i], x + 32, yy + 3, 0.8f, page == i || hover ? 0xFFFFFFFF : 0xFF8B96A0);
            areas.add(new Area(x + 12, yy, 88, 14, () -> {
                if (n == 0) minecraft.gui.setScreen(new ModScreen(true, null));
                else { page = n == 1 ? 2 : n; tab = 0; scroll = 0; }
            }));
        }
        // player card, with the owner tag only for the owner's account
        String user = minecraft.getUser().getName();
        String role = user.equalsIgnoreCase("BottMC_YT") ? "OWNER" : user.equalsIgnoreCase("DI34") ? "IDEA DEV" : "MEMBER";
        int roleColor = role.equals("OWNER") ? 0xFFE5383B : role.equals("IDEA DEV") ? 0xFF9D4EDD : 0xFF6B7280;
        g.fill(x + 14, y + 208, x + 98, y + 209, 0x22FFFFFF);
        Face.draw(g, x + 13, y + 213, 16);
        float size = Math.min(0.8f, 68f / Math.max(1, tw(user)));
        small(g, user, x + 33, y + 213, size, 0xFFFFFFFF);
        Ui.round(g, x + 33, y + 223, tw(role) * 3 / 5 + 8, 9, 4, roleColor);
        small(g, role, x + 37, y + 225, 0.6f, 0xFFFFFFFF);
        if (page == 2) {
            long active = Mods.ALL.stream().filter(m -> m.on).count();
            small(g, "Mods", x + 118, y + 12, 1.5f, 0xFFFFFFFF);
            small(g, active + " active", x + 119, y + 28, 0.65f, accent);
        } else txt(g, SIDE[page], x + 112, y + 12, 0xFFFFFFFF);
        if (page == 2) cards(g, x, y, mx, my);
        else if (page == 3) {
            item(g, "Profile: " + Mods.profile, x + 110, y + 40, 200, false, mx, my, () -> { Mods.save(); Mods.profile = Mods.profile.equals("pvp") ? "donut" : "pvp"; Mods.load(); });
            item(g, "Layout: " + Mods.layout, x + 110, y + 60, 200, false, mx, my, () -> { Mods.save(); Mods.layout = Mods.layout % 3 + 1; Mods.load(); });
        } else if (page == 4) {
            int row = 0;
            for (Mods.Mod m : Mods.ALL) if (m.key >= 0)
                txt(g, m.name + ": " + com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(m.key).getDisplayName().getString(), x + 112, y + 36 + row++ * 11, 0xFFCCCCCC);
            if (row == 0) txt(g, "Set a key inside any mod's settings", x + 112, y + 36, 0xFFAAAAAA);
        } else if (page == 5) {
            for (int n = 0; n < ACCENTS.length; n++) {
                int col = ACCENTS[n], sx = x + 110 + n * 18;
                if (accent == col) box(g, sx - 2, y + 26, 18, 18, 0xFFFFFFFF);
                box(g, sx, y + 28, 14, 14, col);
                areas.add(new Area(sx, y + 28, 14, 14, () -> accent = col));
            }
            item(g, "Menu: " + (menuOn ? "ON" : "OFF"), x + 108, y + 46, 66, menuOn, mx, my, () -> menuOn = !menuOn);
            item(g, "Hotbar: " + (hotbarOn ? "ON" : "OFF"), x + 176, y + 46, 70, hotbarOn, mx, my, () -> hotbarOn = !hotbarOn);
            item(g, "Inv: " + (invOn ? "ON" : "OFF"), x + 248, y + 46, 54, invOn, mx, my, () -> invOn = !invOn);
            item(g, pickingGame ? "For: Hotbar/Inv" : "For: BOTT menu", x + 304, y + 46, 108, true, mx, my, () -> pickingGame = !pickingGame);
            for (int i = 0; i <= EMERALD; i++) {
                int n = i;
                item(g, i == EMERALD ? "Emerald" : i < 10 ? THEMES[i] : Scenery.NAMES[i - 10], x + 108 + (i % 4) * 77, y + 66 + (i / 4) * 19, 75,
                        (pickingGame ? game : theme) == i, mx, my, () -> { if (pickingGame) game = n; else theme = n; if (n == EMERALD) accent = ACCENTS[0]; });
            }
        } else if (page == 10) {
            boolean active = AntiLeak.on();
            txt(g, "DonutSMP Anti-Leak pack by BottMC_YT", x + 112, y + 34, 0xFFFFFFFF);
            txt(g, "Makes terrain blocks look alike on stream", x + 112, y + 48, 0xFFCCCCCC);
            item(g, active ? "DEACTIVATE Anti-Leak" : "ACTIVATE Anti-Leak", x + 110, y + 66, 200, active, mx, my, AntiLeak::toggle);
            txt(g, active ? "Status: ON" : "Status: OFF", x + 112, y + 90, accent);
        } else if (page == 9) {
            txt(g, "DEV/OWNER: BOTTMC_YT / BOTT FN (ON YT)", x + 112, y + 40, accent);
            txt(g, "IDEA DEVELOPER: RAYANYTGT / DI34", x + 112, y + 58, accent);
            txt(g, "Scoreboard parsing: CodNotAFish (MIT)", x + 112, y + 76, 0xFFCCCCCC);
        } else if (page == 6) {
            item(g, "Auction, sizes, crosshair and more", x + 110, y + 40, 220, false, mx, my, () -> minecraft.gui.setScreen(new Menu()));
            item(g, "Crazy payment effects: " + (Bott.fx ? "ON" : "OFF"), x + 110, y + 80, 220, Bott.fx, mx, my, () -> { Bott.fx = !Bott.fx; Bott.save(); });
            long[] amounts = {5_000_000L, 50_000_000L, 500_000_000L, 2_000_000_000L};
            String[] names = {"Try 5M", "Try 50M", "Try 500M", "Try 2B"};
            for (int i = 0; i < 4; i++) {
                long value = amounts[i];
                item(g, names[i], x + 110 + i * 62, y + 100, 60, false, mx, my, () -> {
                    Bott.fxName = "Preview"; Bott.fxAmount = value; Bott.fxStart = System.currentTimeMillis();
                    minecraft.gui.setScreen(null);
                });
            }
            item(g, "Item sizes (any item)", x + 110, y + 60, 220, false, mx, my, () -> minecraft.gui.setScreen(new Picker(true)));
        }
        else txt(g, page == 7 ? "26.4 port with a new mod menu" : "Comment on a BottMC_YT video", x + 112, y + 40, 0xFFCCCCCC);
        Ui.round(g, x + 292, y + 8, 116, 18, 9, 0xFF141A20);
        Ui.icon(g, "search", x + 300, y + 13, 8);
        small(g, query.isEmpty() ? "Search" : query + "_", x + 312, y + 13, 0.8f, query.isEmpty() ? 0xFF6B7680 : 0xFFFFFFFF);
        g.pose().popMatrix();
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    private int second() { // gradient partner of the accent colour
        if (accent == 0xFF10B981) return 0xFF22D3EE;
        int r = (accent >> 16) & 255, gr = (accent >> 8) & 255, b = accent & 255;
        return 0xFF000000 | (r + (255 - r) / 3) << 16 | (gr + (255 - gr) / 3) << 8 | (b + (255 - b) / 3);
    }

    private static String about(String n) {
        return switch (n) {
            case "CPS" -> "Clicks per second"; case "Keystrokes" -> "Keys you press"; case "FPS" -> "Frames per second";
            case "Ping" -> "Server delay"; case "Coordinates" -> "Your position"; case "Zoom" -> "Hold to zoom";
            case "Fullbright" -> "See in the dark"; case "Toggle sprint" -> "Keep sprinting"; case "Toggle sneak" -> "Keep sneaking";
            case "Clock" -> "Current time"; case "Direction" -> "Where you face"; case "Biome" -> "Current biome";
            case "Speed" -> "Blocks per second"; default -> category(n);
        };
    }

    private void cards(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        String[] labels = TABS.clone();
        labels[3] = "Utility";
        int used = 0;
        for (String label : labels) used += tw(label) * 3 / 4 + 18;
        int gap = Math.max(2, (290 - used) / (labels.length - 1)), tx = x + 118;
        for (int i = 0; i < labels.length; i++) {
            int n = i, w = tw(labels[i]) * 3 / 4 + 18;
            boolean sel = tab == i;
            if (sel) {
                Ui.glow(g, tx, y + 42, w, 16, 8, second());
                Ui.grad(g, tx, y + 42, w, 16, 8, accent, second());
            } else Ui.round(g, tx, y + 42, w, 16, 8, 0xFF141A20);
            small(g, labels[i], tx + 9, y + 46, 0.75f, sel ? 0xFFFFFFFF : 0xFF8B96A0);
            areas.add(new Area(tx, y + 42, w, 16, () -> { tab = n; scroll = 0; }));
            tx += w + gap;
        }
        List<Mods.Mod> list = new ArrayList<>();
        for (Mods.Mod m : Mods.ALL)
            if ((tab == 0 || category(m.name).equals(TABS[tab])) && m.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) list.add(m);
        scroll = Math.max(0, Math.min(scroll, (list.size() + 1) / 2 - 4));
        for (int i = scroll * 2; i < Math.min(list.size(), scroll * 2 + 8); i++) {
            Mods.Mod m = list.get(i);
            int cx = x + 118 + (i % 2) * 147, cy = y + 68 + (i / 2 - scroll) * 41;
            boolean hover = mx >= cx && mx < cx + 143 && my >= cy && my < cy + 36;
            if (m.on) {
                Ui.glow(g, cx, cy, 143, 36, 9, accent);
                Ui.grad(g, cx - 1, cy - 1, 145, 38, 10, accent, second());
            }
            Ui.round(g, cx, cy, 143, 36, 9, hover ? 0xFF1A2329 : m.on ? 0xFF0F1A1A : 0xFF12171C);
            if (m.on) Ui.grad(g, cx + 7, cy + 8, 20, 20, 7, accent, second());
            else Ui.round(g, cx + 7, cy + 8, 20, 20, 7, 0xFF1C232A);
            Ui.icon(g, switch (category(m.name)) {
                case "HUD" -> "monitor"; case "Combat" -> "sword"; case "Quality of Life" -> "eye"; case "Donut SMP" -> "coin"; default -> "grid";
            }, cx + 12, cy + 13, 10);
            small(g, m.name, cx + 33, cy + 8, 0.8f, 0xFFFFFFFF);
            small(g, about(m.name), cx + 33, cy + 22, 0.6f, 0xFF75818C);
            if (m.on) Ui.grad(g, cx + 119, cy + 13, 18, 10, 5, accent, second());
            else Ui.round(g, cx + 119, cy + 13, 18, 10, 5, 0xFF2A323A);
            Ui.round(g, cx + 119 + (m.on ? 9 : 1), cy + 14, 8, 8, 4, 0xFFFFFFFF);
            // the switch toggles, the rest of the card opens settings
            areas.add(new Area(cx + 114, cy, 29, 36, () -> m.on = !m.on));
            areas.add(new Area(cx, cy, 114, 36, () -> minecraft.gui.setScreen(m.name.equals("Dark mode") ? new Dark() : new ModScreen(false, m))));
        }
    }

    private void small(GuiGraphicsExtractor g, String s, int x, int y, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        txt(g, s, 0, 0, color);
        g.pose().popMatrix();
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        double mx = e.x() / zoom(), my = e.y() / zoom();
        for (Area a : areas) if (mx >= a.x && mx < a.x + a.w && my >= a.y && my < a.y + a.h) {
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.5f));
            a.run.run();
            return true;
        }
        return super.mouseClicked(e, doubled);
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { scroll += v > 0 ? -1 : 1; return true; }
    @Override public void removed() {
        Mods.save();
        try { java.nio.file.Files.writeString(THEME, accent + " " + theme + " " + game + " " + menuOn + " " + hotbarOn + " " + invOn); } catch (Exception ignored) {}
    }
    @Override public boolean isPauseScreen() { return false; }
}
