package dev.mqsqn.skies;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Draws the images in textures/gui at any size, tint and angle. */
final class Art {
    private static void blit(GuiGraphics g, String name, int tw, int th, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("mqsqnskies", "textures/gui/" + name + ".png"),
            0, 0, 0f, 0f, tw, th, tw, th, Ui.faded(color));
    }
    static void draw(GuiGraphics g, String name, int tw, int th, float x, float y, float w, float h, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(w / tw, h / th);
        blit(g, name, tw, th, color);
        g.pose().popMatrix();
    }
    /** Square sprite centred on a point. */
    static void sprite(GuiGraphics g, String name, int tex, float cx, float cy, float size, float angle, float squash, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(angle);
        g.pose().scale(size * squash / tex, size / tex);
        g.pose().translate(-tex / 2f, -tex / 2f);
        blit(g, name, tex, tex, color);
        g.pose().popMatrix();
    }
    static void icon(GuiGraphics g, String name, float cx, float cy, float size, int color) {
        sprite(g, "i_" + name, 48, cx, cy, size, 0, 1, color);
    }
}
