package dev.mqsqn.skies;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Glowing outline around the one block under the crosshair. */
final class BlockOverlay {
    static final String[] STYLES = {"Soft Glow", "Neon", "Electric", "Rainbow", "Pulse", "Crystal", "Galaxy", "Minimal"};
    static final String[] COLOR_MODES = {"Custom", "Rainbow", "Theme Matching", "Automatic", "Static"};
    private static final int SOFT = 0, ELECTRIC = 2, RAINBOW = 3, PULSE = 4, CRYSTAL = 5, GALAXY = 6;

    static final class Settings {
        public boolean enabled, showName, showDistance, onlyHolding;
        public String item = "";
        public int style = SOFT, colorMode = 3, color = 0xB06CFF, color2 = 0x4DD8FF;
        public float thickness = 1.2f, glow = .7f, glowRadius = .07f, opacity = .9f, animSpeed = 1, pulse = .5f, rainbowSpeed = .5f;
        /** Can only shorten the game's own reach, never extend it. */
        public float maxDistance = 6, fade = .12f;
    }

    static void style(Settings o, int s) {
        o.style = s;
        o.thickness = new float[] {1.2f, 1.8f, 1, 1.4f, 1.4f, 1.2f, 1.3f, .7f}[s];
        o.glow = new float[] {.7f, 1, .8f, .7f, .7f, .6f, .8f, 0}[s];
        o.glowRadius = new float[] {.07f, .1f, .08f, .07f, .08f, .06f, .09f, 0}[s];
    }

    private record Target(BlockPos pos, BlockState state, double distance) {}
    private static BlockPos last;
    private static long since;

    private static String name(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }

    static String heldItem() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getMainHandItem().isEmpty()) return "";
        return BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).getPath();
    }

    /** The game's own crosshair raycast, so walls, entities and reach behave exactly as in vanilla. */
    private static Target target() {
        Minecraft mc = Minecraft.getInstance();
        Settings o = Config.get.overlay;
        if (!o.enabled || mc.level == null || mc.player == null || mc.player.isSpectator()) return null;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        if (o.onlyHolding && (o.item.isEmpty() || !o.item.equals(heldItem())
                && !o.item.equals(BuiltInRegistries.ITEM.getKey(mc.player.getOffhandItem().getItem()).getPath()))) return null;
        double distance = mc.player.getEyePosition().distanceTo(hit.getLocation());
        if (distance > Math.min(mc.player.blockInteractionRange(), o.maxDistance) + 1e-3) return null;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        return state.isAir() ? null : new Target(hit.getBlockPos().immutable(), state, distance);
    }

    private static final RenderType TYPE = type();

    private static RenderType type() {
        RenderPipeline p = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("mqsqnskies", "pipeline/outline"))
            .withVertexShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/outline"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/outline"))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).build());
        return RenderType.create("mqsqnskies_outline", RenderSetup.builder(p).createRenderSetup());
    }

    static void render(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        Target t = target();
        if (t == null) { last = null; return; }
        long now = System.nanoTime();
        if (!t.pos().equals(last)) { last = t.pos(); since = now; }
        Settings o = Config.get.overlay;
        float in = o.fade <= 0 ? 1 : Math.min(1, (now - since) / 1.0e9f / o.fade);
        double time = (now / 1.0e9) % 3600.0;
        int base = BlockSets.signature(name(t.state()));
        VertexConsumer out = buffers.getBuffer(TYPE);
        BlockPos b = t.pos();
        t.state().getShape(mc.level, b, CollisionContext.of(mc.player)).forAllEdges((ax, ay, az, bx, by, bz) -> {
            double px = b.getX() + ax, py = b.getY() + ay, pz = b.getZ() + az;
            double qx = b.getX() + bx, qy = b.getY() + by, qz = b.getZ() + bz;
            float x0 = (float) (px - cam.x), y0 = (float) (py - cam.y), z0 = (float) (pz - cam.z);
            float x1 = (float) (qx - cam.x), y1 = (float) (qy - cam.y), z1 = (float) (qz - cam.z);
            float where = (float) ((px + py + pz) % 64);
            int color = color(o, base, where, time);
            float alpha = o.opacity * in;
            if (o.style == PULSE) alpha *= 1 - o.pulse * (.5f + .5f * (float) Math.sin(time * 3 * o.animSpeed));
            if (o.style != ELECTRIC) { edge(out, pose, o, x0, y0, z0, x1, y1, z1, color, alpha); return; }
            // electric: a jagged path that changes several times a second
            long beat = (long) (time * 12 * o.animSpeed);
            float lx = x0, ly = y0, lz = z0;
            for (int i = 1; i <= 4; i++) {
                float k = i / 4f, nx = x0 + (x1 - x0) * k, ny = y0 + (y1 - y0) * k, nz = z0 + (z1 - z0) * k;
                if (i < 4) {
                    long h = beat * 31 + Math.round((px * 7 + py * 13 + pz * 29 + qx * 3 + qy * 5 + qz) * 16) + i * 101L;
                    nx += jitter(h); ny += jitter(h + 1); nz += jitter(h + 2);
                }
                edge(out, pose, o, lx, ly, lz, nx, ny, nz, color, alpha * (.75f + .25f * (float) Math.sin(beat * 2.3 + i)));
                lx = nx; ly = ny; lz = nz;
            }
        });
        buffers.endBatch(TYPE);
    }

    /** Optional block name and distance under the crosshair. */
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Settings o = Config.get.overlay;
        if (!o.showName && !o.showDistance || mc.screen != null || mc.options.hideGui) return;
        Target t = target();
        if (t == null) return;
        String text = o.showName ? t.state().getBlock().getName().getString() : "";
        if (o.showDistance) text += (text.isEmpty() ? "" : "  ") + String.format("%.1f m", t.distance());
        g.drawString(mc.font, text, (g.guiWidth() - mc.font.width(text)) / 2, g.guiHeight() / 2 + 12, 0xFFFFFFFF, true);
    }

    private static float jitter(long n) {
        n = (n ^ (n << 13)) * 0x5DEECE66DL;
        return ((n >>> 24) & 255) / 255f * .06f - .03f;
    }

    private static int mix(int a, int b, double k) { return Themes.mix(a, b, (float) Math.max(0, Math.min(1, k))); }

    private static int color(Settings o, int blockColor, float where, double time) {
        double wave = .5 + .5 * Math.sin(where * 2.5 + time * 2 * o.animSpeed);
        int rainbow = java.awt.Color.HSBtoRGB((float) (time * o.rainbowSpeed * .2 + where * .12), .75f, 1) & 0xFFFFFF;
        switch (o.colorMode) {
            case 0: return mix(o.color, o.color2, wave);
            case 1: return rainbow;
            case 2: {
                Themes.Theme th = Themes.ALL[SkiesScreen.current()];
                return th.name().equals("Holographic") ? rainbow : mix(th.accent(), th.tint(), wave * .6);
            }
            case 4: return o.color;
            default: // Automatic: the style's own palette, then the block's signature colour
                if (o.style == RAINBOW) return rainbow;
                if (o.style == CRYSTAL) return mix(0x7FD8FF, 0xE8FBFF, wave);
                if (o.style == GALAXY) return mix(0x8A3CFF, 0x3C7BFF, wave);
                if (o.style == ELECTRIC) return mix(0x5CC8FF, 0xE8F8FF, wave);
                return blockColor >= 0 ? blockColor : 0xC080FF;
        }
    }

    /** One edge as a ribbon turned towards the camera; the shader draws the line and its glow. */
    private static void edge(VertexConsumer out, PoseStack.Pose pose, Settings o, float x0, float y0, float z0,
                             float x1, float y1, float z1, int color, float alpha) {
        float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
        float dist = (float) Math.sqrt(mx * mx + my * my + mz * mz);
        float core = Math.max(o.thickness * .006f, dist * .0008f); // never thinner than about a pixel
        float half = core + o.glowRadius;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) return;
        dx /= len; dy /= len; dz /= len;
        x0 -= dx * core; y0 -= dy * core; z0 -= dz * core; // close the corners
        x1 += dx * core; y1 += dy * core; z1 += dz * core;
        float sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx;
        float s = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (s < 1e-5f) return;
        sx *= half / s; sy *= half / s; sz *= half / s;
        // the shader reads core width and glow strength from the texture coordinate
        float code = Math.max(1, Math.round(core / half * 99)) + 100 * Math.round(o.glow * 10);
        float base = code * 4;
        int argb = Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | (color & 0xFFFFFF);
        // pull towards the camera so the faces it borders do not cut the ribbon in half
        float pull = 1 - Math.min(.2f, (Math.min(half, .05f) + .006f) / Math.max(.3f, dist));
        out.addVertex(pose, (x0 - sx) * pull, (y0 - sy) * pull, (z0 - sz) * pull).setUv(base - 1, 0).setColor(argb);
        out.addVertex(pose, (x1 - sx) * pull, (y1 - sy) * pull, (z1 - sz) * pull).setUv(base - 1, 1).setColor(argb);
        out.addVertex(pose, (x1 + sx) * pull, (y1 + sy) * pull, (z1 + sz) * pull).setUv(base + 1, 1).setColor(argb);
        out.addVertex(pose, (x0 + sx) * pull, (y0 + sy) * pull, (z0 + sz) * pull).setUv(base + 1, 0).setColor(argb);
    }
}
