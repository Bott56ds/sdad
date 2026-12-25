package com.bottmc.client;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.function.BiConsumer;

public final class Huds {
    private static DeltaTracker currentDelta;
    public static void render(HudElement element, GuiGraphicsExtractor g) {
        if (currentDelta != null) element.extractRenderState(g, currentDelta);
    }
    public static HudElement wrap(HudElement vanilla, BiConsumer<GuiGraphicsExtractor, HudElement> draw) {
        return (g, delta) -> { currentDelta = delta; try { draw.accept(g, vanilla); } finally { currentDelta = null; } };
    }
}
