package dev.mqsqn.skies;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/** Anti-aliased shapes, live shader previews and TTF text for the menu. */
final class Ui {
    private static final RenderPipeline RECT = pipeline("rect", "rect", "rect", BlendFunction.TRANSLUCENT, false);
    private static final RenderPipeline SKY = pipeline("gui_sky", "preview", "sky", BlendFunction.TRANSLUCENT, true);
    private static final RenderPipeline PARTICLE = pipeline("gui_particle", "particle", "particle", BlendFunction.LIGHTNING, false);
    private static final Style TEXT = Style.EMPTY.withFont(new FontDescription.Resource(id("ui")));
    private static final Style LOGO = Style.EMPTY.withFont(new FontDescription.Resource(id("logo")));
    static float fade = 1; // below 1 while the menu closes
    static int faded(int c) { return fade >= 1 ? c : c & 0xFFFFFF | Math.round((c >>> 24) * fade) << 24; }
    static float pixelScale = 2; // physical pixels per menu unit

    static void init() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mqsqnskies", path); }

    private static RenderPipeline pipeline(String name, String vsh, String fsh, BlendFunction blend, boolean preview) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(id("pipeline/" + name))
            .withVertexShader(id("core/" + vsh)).withFragmentShader(id("core/" + fsh))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withBlend(blend).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false);
        if (preview) b.withShaderDefine("PREVIEW");
        return RenderPipelines.register(b.build());
    }

    private record Quad(RenderPipeline pipeline, Matrix3x2f pose, ScreenRectangle bounds, float x0, float y0, float x1, float y1,
                        float u0, float v0, float u1, float v1, int color) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer out) {
            out.addVertexWith2DPose(pose, x0, y0).setUv(u0, v0).setColor(color);
            out.addVertexWith2DPose(pose, x0, y1).setUv(u0, v1).setColor(color);
            out.addVertexWith2DPose(pose, x1, y1).setUv(u1, v1).setColor(color);
            out.addVertexWith2DPose(pose, x1, y0).setUv(u1, v0).setColor(color);
        }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public ScreenRectangle scissorArea() { return null; }
    }

    private static void quad(GuiGraphics g, RenderPipeline p, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int color) {
        Matrix3x2f pose = new Matrix3x2f(g.pose());
        ScreenRectangle bounds = new ScreenRectangle((int) x, (int) y, (int) Math.ceil(w) + 1, (int) Math.ceil(h) + 1).transformMaxBounds(pose);
        g.guiRenderState.submitGuiElement(new Quad(p, pose, bounds, x, y, x + w, y + h, u0, v0, u1, v1, color));
    }

    private static void shape(GuiGraphics g, float x, float y, float w, float h, float radius, float mode, int color) {
        float r = radius * pixelScale, m = mode * pixelScale;
        quad(g, RECT, x, y, w, h, r, m, r, m, faded(color));
    }
    static void fill(GuiGraphics g, float x, float y, float w, float h, float radius, int color) { shape(g, x, y, w, h, radius, 0, color); }
    static void outline(GuiGraphics g, float x, float y, float w, float h, float radius, int color) { shape(g, x, y, w, h, radius, .8f, color); }
    static void glow(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
        float s = 5;
        shape(g, x - s, y - s, w + 2 * s, h + 2 * s, radius, -s, color);
    }

    /** Glow of a chosen width around a rounded rectangle, computed per screen pixel. */
    static void halo(GuiGraphics g, float x, float y, float w, float h, float radius, float spread, int color) {
        if (spread > 0) shape(g, x - spread, y - spread, w + 2 * spread, h + 2 * spread, radius, -spread, color);
    }

    static void sky(GuiGraphics g, float x, float y, float w, float h, int sky, Config.SkyOpts o, float brightness) {
        float time = (float) ((System.nanoTime() / 1.0e9) % 3600.0) * o.speed * (o.reverse ? -1 : 1);
        float v = sky + Math.min(o.opacity, 1f) * .9f;
        int color = byt(o.thickness) << 24 | byt(brightness * o.brightness / 2) << 16 | byt(o.glow) << 8 | byt(o.count);
        quad(g, SKY, x, y, w, h, time, v, time, v, color);
    }

    static void particle(GuiGraphics g, float cx, float cy, float r, int shape, int argb) {
        float u = shape * 2;
        quad(g, PARTICLE, cx - r, cy - r, r * 2, r * 2, u, 1, u + 1, 0, faded(argb));
    }

    private static int byt(float f) { return Math.round(Math.max(0, Math.min(1, f)) * 255); }

    private static Font font() { return Minecraft.getInstance().font; }
    private static Component ui(String s) { return Component.literal(s).withStyle(TEXT); }
    static int width(String s) { return Text.ready() ? (int) Math.ceil(Text.width(s)) : font().width(ui(s)); }
    /** Set while something is zooming, so text textures are not rebuilt for every in-between size. */
    static boolean moving;
    /** Set while the card floats: text then follows the exact position and tilt instead of snapping. */
    static boolean gliding;
    static void text(GuiGraphics g, String s, float x, float y, int color) {
        if (!moving && Text.ready()) { Text.draw(g, s, x, y, color); return; }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.drawString(font(), ui(s), 0, 0, faded(color), false);
        g.pose().popMatrix();
    }
    static void centered(GuiGraphics g, String s, float cx, float y, int color) { text(g, s, cx - width(s) / 2f, y, color); }

    static void logo(GuiGraphics g, String s, float cx, float y, int color, int glow) {
        Component c = Component.literal(s).withStyle(LOGO);
        int x = (int) (cx - font().width(c) / 2f), iy = (int) y;
        int halo = 0x30000000 | (glow & 0xFFFFFF);
        for (int[] d : new int[][] {{-2,0},{2,0},{0,-2},{0,2},{-1,-1},{1,1},{-1,1},{1,-1}})
            g.drawString(font(), c, x + d[0], iy + d[1], halo, false);
        g.drawString(font(), c, x, iy, color, false);
    }
}
