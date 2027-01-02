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
    static final String[] STYLES = {"Soft Glow", "Neon", "Electric", "Rainbow", "Pulse", "Crystal", "Galaxy", "Minimal", "Corners"};
    static final String[] COLOR_MODES = {"Custom", "Rainbow", "Theme Matching", "Automatic", "Static"};
    private static final int SOFT = 0, ELECTRIC = 2, RAINBOW = 3, PULSE = 4, CRYSTAL = 5, GALAXY = 6, CORNERS = 8;

    static final class Settings {
        public boolean enabled, showName, showDistance, onlyHolding;
        public String item = "";
        public int style = SOFT, colorMode = 3, color = 0xB06CFF, color2 = 0x4DD8FF;
        public float thickness = 1.2f, glow = .7f, glowRadius = .07f, opacity = .9f, animSpeed = 1, pulse = .5f, rainbowSpeed = .5f;
        /** Can only shorten the game's own reach, never extend it. */
        public float maxDistance = 6, fade = .12f;
    }

    /** A glossy water layer on the targeted block. Independent of the outline above. */
    static final class Puddle {
        public boolean enabled, topOnly;
        public boolean nearby = true, ripple = true;
        public float radius = 4;
        public int color = 0xCFEAFF;
        public float shine = 1, opacity = .7f, speed = 1, movement = 1, distortion = .5f;
    }

    static void style(Settings o, int s) {
        o.style = s;
        o.thickness = new float[] {1.2f, 1.8f, 1, 1.4f, 1.4f, 1.2f, 1.3f, .7f, 1.6f}[s];
        o.glow = new float[] {.7f, 1, .8f, .7f, .7f, .6f, .8f, 0, .6f}[s];
        o.glowRadius = new float[] {.07f, .1f, .08f, .07f, .08f, .06f, .09f, 0, .06f}[s];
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
        if (mc.level == null || mc.player == null || mc.player.isSpectator()) return null;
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
        Puddle water = Config.get.puddle;
        Settings o = Config.get.overlay;
        if (!o.enabled && !water.enabled) { last = null; return; }
        if (water.enabled) around(pose, buffers, cam, water);
        Target t = target();
        if (t == null) { last = null; return; }
        long now = System.nanoTime();
        if (!t.pos().equals(last)) { last = t.pos(); since = now; }
        float in = o.fade <= 0 ? 1 : Math.min(1, (now - since) / 1.0e9f / o.fade);
        double time = (now / 1.0e9) % 3600.0;
        if (water.enabled) {
            VertexConsumer wet = buffers.getBuffer(WATER);
            puddle(pose, wet, cam, t.pos(), t.state(), water, time, in, water.topOnly, false);
            buffers.endBatch(WATER);
        }
        if (!o.enabled) return;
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
            if (o.style == CORNERS) { // a short stub at each end of every edge
                float k = .25f, dx = (x1 - x0) * k, dy = (y1 - y0) * k, dz = (z1 - z0) * k;
                edge(out, pose, o, x0, y0, z0, x0 + dx, y0 + dy, z0 + dz, color, alpha);
                edge(out, pose, o, x1 - dx, y1 - dy, z1 - dz, x1, y1, z1, color, alpha);
                return;
            }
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

    private static final RenderType WATER = waterType();

    private static RenderType waterType() {
        RenderPipeline p = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("mqsqnskies", "pipeline/puddle"))
            .withVertexShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/outline"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/puddle"))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).build());
        return RenderType.create("mqsqnskies_puddle", RenderSetup.builder(p).createRenderSetup());
    }

    private record Ripple(double x, double y, double z, long start) {}
    private static final java.util.List<Ripple> RIPPLES = new java.util.ArrayList<>();
    private static boolean grounded = true;
    private static double groundY;
    private static Object world;

    /** Water on the ground around the player, and rings when they jump or land. */
    private static void around(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam, Puddle w) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.isSpectator()) return;
        long now = System.nanoTime();
        if (world != mc.level) { world = mc.level; RIPPLES.clear(); grounded = mc.player.onGround(); }
        Vec3 feet = mc.player.position();
        boolean ground = mc.player.onGround();
        // a jump leaves the ring where the feet were; a landing starts one where they arrive
        if (w.ripple && ground != grounded && !mc.player.getAbilities().flying && (ground || mc.player.getDeltaMovement().y > 0)) {
            double y = ground ? feet.y : groundY; // on take-off the feet have already left the floor
            RIPPLES.add(new Ripple(feet.x, y, feet.z, now));
        }
        grounded = ground;
        if (ground) groundY = feet.y;

        if (w.nearby) {
            VertexConsumer out = buffers.getBuffer(WATER);
            double time = (now / 1.0e9) % 3600.0;
            int r = (int) Math.ceil(w.radius);
            BlockPos center = BlockPos.containing(feet.x, feet.y - .01, feet.z);
            for (BlockPos b : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 1, r))) {
                double dx = b.getX() + .5 - feet.x, dz = b.getZ() + .5 - feet.z;
                float fade = (float) Math.min(1, w.radius + .5 - Math.sqrt(dx * dx + dz * dz));
                if (fade <= 0) continue;
                BlockState state = mc.level.getBlockState(b);
                if (state.isAir() || state.getShape(mc.level, b).isEmpty()) continue;
                // only surfaces with open space above them
                if (!mc.level.getBlockState(b.above()).getCollisionShape(mc.level, b.above()).isEmpty()) continue;
                puddle(pose, out, cam, b.immutable(), state, w, time, fade * .7f, true, true);
            }
            buffers.endBatch(WATER);
        }

        RIPPLES.removeIf(p -> now - p.start() > 1_200_000_000L);
        if (!w.ripple || RIPPLES.isEmpty()) return;
        VertexConsumer out = buffers.getBuffer(TYPE);
        Settings line = new Settings();
        line.thickness = 2;
        line.glow = .9f;
        line.glowRadius = .09f;
        for (Ripple p : RIPPLES) {
            for (int ring = 0; ring < 3; ring++) {
                float age = (now - p.start()) / 1.0e9f - ring * .15f;
                if (age < 0 || age > .9f) continue;
                float k = age / .9f, radius = .25f + 2.6f * (1 - (1 - k) * (1 - k));
                float alpha = w.opacity * (1 - k) * (1 - ring * .25f);
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24, c = (i + 1) * Math.PI / 24;
                    double ax = p.x() + Math.cos(a) * radius, az = p.z() + Math.sin(a) * radius;
                    // no ring hanging in the air past a ledge
                    BlockPos under = BlockPos.containing(ax, p.y() - .05, az);
                    if (mc.level.getBlockState(under).getCollisionShape(mc.level, under).isEmpty()) continue;
                    edge(out, pose, line, (float) (ax - cam.x), (float) (p.y() + .03 - cam.y), (float) (az - cam.z),
                         (float) (p.x() + Math.cos(c) * radius - cam.x), (float) (p.y() + .03 - cam.y),
                         (float) (p.z() + Math.sin(c) * radius - cam.z), w.color, alpha);
                }
            }
        }
        buffers.endBatch(TYPE);
    }

    /** Water on the faces of one block's shape that are turned towards the camera. */
    private static void puddle(PoseStack.Pose pose, VertexConsumer out, Vec3 cam, BlockPos b, BlockState state,
                               Puddle w, double time, float in, boolean topOnly, boolean open) {
        Minecraft mc = Minecraft.getInstance();
        // neighbouring blocks get mirrored patterns so the ground does not look stamped
        int flip = open ? Math.floorMod(b.getX() * 31 + b.getZ() * 17, 4) : 0;
        // the shader has no uniforms: phase and settings travel in the texture coordinate
        float phase = (float) Math.floor((time * w.speed * .12 % 1.0) * 1024);
        float packed = Math.round(w.shine * 10) + 21 * Math.round(w.movement * 10) + 441 * Math.round(w.distortion * 10);
        state.getShape(mc.level, b, CollisionContext.of(mc.player)).forAllBoxes((ax, ay, az, bx, by, bz) -> {
            double[] lo = {ax, ay, az}, hi = {bx, by, bz};
            double[] origin = {b.getX() - cam.x, b.getY() - cam.y, b.getZ() - cam.z};
            for (int axis = 0; axis < 3; axis++) {
                for (int side = 0; side < 2; side++) {
                    if (topOnly && (axis != 1 || side != 1)) continue;
                    double plane = origin[axis] + (side == 0 ? lo[axis] - .002 : hi[axis] + .002);
                    if (side == 0 ? plane <= 0 : plane >= 0) continue; // facing away
                    int ua = axis == 0 ? 2 : 0, va = axis == 1 ? 2 : 1;
                    for (int c = 0; c < 4; c++) {
                        double u = c == 1 || c == 2 ? hi[ua] : lo[ua];
                        double v = c >= 2 ? hi[va] : lo[va];
                        double[] p = new double[3];
                        p[axis] = plane;
                        p[ua] = origin[ua] + u;
                        p[va] = origin[va] + v;
                        double dist = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
                        // water reflects more when seen at a low angle
                        double grazing = 1 - Math.min(1, Math.abs(p[axis]) / Math.max(1e-4, dist));
                        double alpha = w.opacity * in * (.65 + .35 * grazing);
                        int argb = (int) Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | (w.color & 0xFFFFFF);
                        out.addVertex(pose, (float) p[0], (float) p[1], (float) p[2])
                           .setUv((phase + (axis == 1 && side == 1 ? 1024 : 0) + (open ? 2048 : 0)) * 4 + (float) ((flip & 1) == 0 ? u : 1 - u),
                                  packed * 4 + (float) ((flip & 2) == 0 ? v : 1 - v)).setColor(argb);
                    }
                }
            }
        });
    }

    /** Optional block name and distance under the crosshair. */
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Settings o = Config.get.overlay;
        if (!o.enabled || !o.showName && !o.showDistance || mc.screen != null || mc.options.hideGui) return;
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
