package dev.mqsqn.skies;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The six Visual FX. Particles are pure functions of time, so nothing piles up in memory. */
final class Fx {
    static final class Opt {
        public boolean on;
        public int color = 0xA855F7, mode, target, quality = 1;
        public float density = .5f, size = 1, speed = 1, intensity = .8f, range = 8, strength = .6f, smooth = .6f, variation = .7f;
        static Opt of(int color, float density, float size, float range) {
            Opt o = new Opt();
            o.color = color; o.density = density; o.size = size; o.range = range;
            return o;
        }
    }
    static final class Settings {
        public Opt reflect = Opt.of(0x9B5CFF, .55f, 4, 10), crystals = Opt.of(0xB06CFF, .4f, 1, 12), glow = Opt.of(0xA855F7, .5f, 1, 8),
            magic = Opt.of(0xB565FF, .5f, 1, 2), shader = Opt.of(0x6A3FB5, .5f, 1, 40), ender = Opt.of(0xC04DFF, .5f, 1, 12);
    }

    private static final RenderType GLOW = type("fx_glow", "particle", "particle", DefaultVertexFormat.POSITION_TEX_COLOR, BlendFunction.LIGHTNING);
    private static final RenderType HAZE = type("fx_haze", "outline", "haze", DefaultVertexFormat.POSITION_TEX_COLOR, BlendFunction.TRANSLUCENT);
    private static final RenderType POOL = type("fx_pool", "pool", "pool", DefaultVertexFormat.NEW_ENTITY, BlendFunction.TRANSLUCENT);

    private static RenderType type(String name, String vsh, String fsh, VertexFormat format, BlendFunction blend) {
        RenderPipeline p = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("mqsqnskies", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/" + vsh))
            .withFragmentShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/" + fsh))
            .withVertexFormat(format, VertexFormat.Mode.QUADS)
            .withBlend(blend).withDepthWrite(false).withCull(false).build());
        return RenderType.create("mqsqnskies_" + name, RenderSetup.builder(p).createRenderSetup());
    }

    // ---- nearby blocks, rescanned twice a second ----
    private record Surface(BlockPos pos, AABB box) {}
    private static final List<Surface> SURFACES = new ArrayList<>();
    private static final List<BlockPos> LIGHTS = new ArrayList<>(), OUTLINED = new ArrayList<>();
    private static final Set<BlockPos> FLOOR = new HashSet<>();
    private static long scanned;
    private static Object world;
    private static float fogNow;

    private static void scan(Minecraft mc, Settings s, long now) {
        if (world == mc.level && now - scanned < 500_000_000L) return;
        world = mc.level;
        scanned = now;
        SURFACES.clear(); LIGHTS.clear(); OUTLINED.clear(); FLOOR.clear();
        int r = (int) Math.max(s.reflect.on ? s.reflect.range : 0, Math.max(s.glow.on ? s.glow.range : 0, s.shader.on ? 16 : 0));
        if (r == 0) return;
        BlockPos feet = BlockPos.containing(mc.player.position());
        for (BlockPos m : BlockPos.betweenClosed(feet.offset(-r, -4, -r), feet.offset(r, 5, r))) {
            double d = Math.hypot(m.getX() - feet.getX(), m.getZ() - feet.getZ());
            if (d > r) continue;
            BlockState state = mc.level.getBlockState(m);
            if (state.isAir()) continue;
            BlockPos b = m.immutable();
            boolean light = state.getLightEmission() >= 10;
            if (light) LIGHTS.add(b);
            VoxelShape shape = state.getShape(mc.level, b);
            if (shape.isEmpty()) continue;
            boolean open = m.getY() <= feet.getY() && mc.level.getBlockState(b.above()).getCollisionShape(mc.level, b.above()).isEmpty();
            if (open && s.reflect.on && d <= s.reflect.range) { SURFACES.add(new Surface(b, shape.bounds())); FLOOR.add(b); }
            if (s.glow.on && d <= s.glow.range && (s.glow.target != 1 && light || s.glow.target != 0 && open && m.getY() >= feet.getY() - 2))
                OUTLINED.add(b);
        }
        Comparator<BlockPos> near = Comparator.comparingDouble(p -> p.distSqr(feet));
        LIGHTS.sort(near); OUTLINED.sort(near);
        if (LIGHTS.size() > 48) LIGHTS.subList(48, LIGHTS.size()).clear();
        if (OUTLINED.size() > 140) OUTLINED.subList(140, OUTLINED.size()).clear();
    }

    static void render(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Settings s = Config.get.fx;
        long now = System.nanoTime();
        double time = (now / 1.0e9) % 3600.0;
        scan(mc, s, now);
        if (s.reflect.on) pools(pose, buffers, cam, s.reflect, time);
        if (s.glow.on) outlines(pose, buffers, cam, s.glow, time);
        fog(pose, buffers, s.shader);
        VertexConsumer out = buffers.getBuffer(GLOW);
        if (s.reflect.on) streaks(pose, out, mc, cam, s.reflect, time);
        if (s.shader.on) for (BlockPos b : LIGHTS)
            bill(pose, out, cam, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 1.4f * s.shader.size, 0, 0, argb(s.shader.density * .45f, 0xFFD9A8));
        if (s.crystals.on) crystals(pose, out, cam, s.crystals, time);
        if (s.ender.on) ender(pose, out, cam, s.ender, time);
        if (s.magic.on) magic(pose, out, mc, cam, s.magic, time);
        buffers.endBatch(GLOW);
    }

    private static int argb(float a, int rgb) { return Math.round(Math.max(0, Math.min(1, a)) * 255) << 24 | (rgb & 0xFFFFFF); }

    /** A camera-facing sprite at a world position, turned by angle. */
    private static void bill(PoseStack.Pose pose, VertexConsumer out, Vec3 cam, double wx, double wy, double wz,
                             float size, float angle, int shape, int color) {
        float x = (float) (wx - cam.x), y = (float) (wy - cam.y), z = (float) (wz - cam.z);
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < .8f) return; // never in the player's face
        float rx = -z, rz = x, h = (float) Math.sqrt(rx * rx + rz * rz);
        if (h < 1e-4f) { rx = 1; rz = 0; h = 1; }
        rx /= h; rz /= h;
        float ux = -rz * y / len, uy = (rz * x - rx * z) / len, uz = rx * y / len;
        float c = (float) Math.cos(angle) * size, n = (float) Math.sin(angle) * size;
        float ax = rx * c + ux * n, ay = uy * n, az = rz * c + uz * n;
        float bx = ux * c - rx * n, by = uy * c, bz = uz * c - rz * n;
        float u = shape * 2;
        out.addVertex(pose, x - ax - bx, y - ay - by, z - az - bz).setUv(u, 0).setColor(color);
        out.addVertex(pose, x + ax - bx, y + ay - by, z + az - bz).setUv(u + 1, 0).setColor(color);
        out.addVertex(pose, x + ax + bx, y + ay + by, z + az + bz).setUv(u + 1, 1).setColor(color);
        out.addVertex(pose, x - ax + bx, y - ay + by, z - az + bz).setUv(u, 1).setColor(color);
    }

    private static double wrap(double v, double around, double width) { return v - Math.floor((v - around) / width + .5) * width; }

    private static void crystals(PoseStack.Pose pose, VertexConsumer out, Vec3 cam, Opt o, double time) {
        Random r = new Random();
        int n = Math.round(160 * o.density);
        double w = o.range * 2;
        for (int i = 0; i < n; i++) {
            r.setSeed(i * 9127L + 5);
            r.nextFloat();
            double speed = (.08 + r.nextFloat() * .25) * o.speed, dir = r.nextFloat() * 6.283, phase = r.nextFloat() * 6.283;
            double x = wrap(r.nextFloat() * w + Math.cos(dir) * speed * time, cam.x, w);
            double z = wrap(r.nextFloat() * w + Math.sin(dir) * speed * time, cam.z, w);
            double y = wrap(r.nextFloat() * 14 + Math.sin(time * speed * 4 + phase) * .45, cam.y + 1, 14);
            float size = (.05f + r.nextFloat() * .13f) * o.size;
            float spin = (r.nextFloat() - .5f) * 1.4f, tilt = r.nextFloat() * 6.283f;
            if (r.nextInt(3) != 0) spin *= .15f; // only some rotate much
            float edge = (float) Math.max(0, Math.min(1, (o.range - Math.hypot(x - cam.x, z - cam.z)) / 3));
            float a = o.intensity * edge * (.55f + .45f * (float) Math.sin(time * (.5 + r.nextFloat()) + phase));
            float angle = tilt + (float) (time * spin * o.speed);
            bill(pose, out, cam, x, y, z, size * 2.6f, 0, 0, argb(a * .25f, o.color));
            bill(pose, out, cam, x, y, z, size * 1.5f, angle, 17, argb(a, o.color));
        }
    }

    private static void ender(PoseStack.Pose pose, VertexConsumer out, Vec3 cam, Opt o, double time) {
        Random r = new Random();
        int n = Math.round(140 * o.density);
        for (int i = 0; i < n; i++) {
            r.setSeed(i * 7331L);
            r.nextFloat();
            double life = 2 + r.nextFloat() * 4, t = time * o.speed / life + r.nextFloat();
            long turn = (long) Math.floor(t);
            float age = (float) (t - turn);
            r.setSeed(i * 7331L + turn * 104729L);
            r.nextFloat();
            double bx = wrap(r.nextFloat() * o.range * 2, cam.x, o.range * 2), bz = wrap(r.nextFloat() * o.range * 2, cam.z, o.range * 2);
            double by = cam.y - 3 + r.nextFloat() * 7, f1 = 2 + r.nextFloat() * 7, f2 = 3 + r.nextFloat() * 9, p = r.nextFloat() * 6.283;
            boolean jumps = r.nextFloat() < .2f;
            float size = (.025f + r.nextFloat() * .06f) * o.size, a = o.intensity * (float) Math.sin(age * Math.PI);
            for (int k = 0; k < 4; k++) { // short glowing trail
                double g = Math.max(0, age - k * .025);
                double hop = jumps && g > .55 ? 1.3 : 0;
                bill(pose, out, cam, bx + Math.sin(g * f1 + p) * .6 + hop, by + g * 1.2 + Math.sin(g * f2) * .25 - hop * .4,
                    bz + Math.cos(g * f2 + p) * .6 - hop, size * (1 - k * .18f), (float) p, k == 0 ? 1 : 0, argb(a * (1 - k * .24f), o.color));
            }
        }
        for (int j = 0; j < 3; j++) { // occasional bursts
            double t = time * o.speed / (3.1 + j * 1.7) + j * .37;
            long turn = (long) Math.floor(t);
            float age = (float) (t - turn) * 3.5f;
            if (age > 1) continue;
            r.setSeed(turn * 31337L + j);
            r.nextFloat();
            double x = cam.x + (r.nextFloat() - .5) * o.range, y = cam.y + (r.nextFloat() - .3) * 4, z = cam.z + (r.nextFloat() - .5) * o.range;
            for (int i = 0; i < 18; i++) {
                double yaw = r.nextFloat() * 6.283, up = r.nextFloat() * 2 - 1, flat = Math.sqrt(1 - up * up), d = (1 - (1 - age) * (1 - age)) * (.5 + r.nextFloat());
                bill(pose, out, cam, x + Math.cos(yaw) * flat * d, y + up * d, z + Math.sin(yaw) * flat * d, .05f * o.size, 0, 0, argb(o.intensity * (1 - age), o.color));
            }
        }
    }

    private static void magic(PoseStack.Pose pose, VertexConsumer out, Minecraft mc, Vec3 cam, Opt o, double time) {
        Vec3 p = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        Random r = new Random();
        int strands = 3 + Math.round(11 * o.density);
        for (int i = 0; i < strands; i++) {
            r.setSeed(i * 1009L + 77);
            r.nextFloat();
            double turn = (.5 + r.nextFloat() * 1.7) * (r.nextBoolean() ? 1 : -1), radius = (.6 + r.nextFloat()) * o.range / 2;
            double climb = .12 + r.nextFloat() * .3, phase = r.nextFloat() * 6.283, start = r.nextFloat();
            float size = (.035f + r.nextFloat() * .06f) * o.size;
            for (int k = 0; k < 26; k++) {
                double t = time * o.speed - k * .035;
                double height = t * climb + start;
                height -= Math.floor(height);
                double angle = t * turn + phase + Math.sin(t * .9 + i) * .6, rad = radius * (.8 + .25 * Math.sin(t * 1.7 + phase));
                float a = o.intensity * (float) Math.sin(height * Math.PI) * (1 - k / 26f);
                bill(pose, out, cam, p.x + Math.cos(angle) * rad, p.y + height * 2.3 + Math.sin(angle * 2) * .08, p.z + Math.sin(angle) * rad,
                    size * (1 - k / 40f), 0, 0, argb(a, o.color));
            }
            double a = time * o.speed * turn * .4 + phase * 2;
            bill(pose, out, cam, p.x + Math.cos(a) * radius * 1.3, p.y + 1 + Math.sin(time * climb * 6 + phase) * .8, p.z + Math.sin(a) * radius * 1.3,
                size * 2, (float) (time * turn), 1, argb(o.intensity * .8f, o.color));
        }
    }

    private static void outlines(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam, Opt o, double time) {
        Minecraft mc = Minecraft.getInstance();
        VertexConsumer out = buffers.getBuffer(BlockOverlay.TYPE);
        BlockOverlay.Settings line = new BlockOverlay.Settings();
        line.thickness = o.size * 1.3f;
        line.glow = o.intensity;
        line.glowRadius = .03f + .08f * o.intensity;
        for (BlockPos b : OUTLINED) {
            VoxelShape shape = mc.level.getBlockState(b).getShape(mc.level, b);
            double offset = Math.floorMod(b.getX() * 73 + b.getY() * 19 + b.getZ() * 41, 100) / 100.0;
            shape.forAllEdges((ax, ay, az, bx, by, bz) -> {
                for (int i = 0; i < 4; i++) {
                    double k = i / 4.0, n = (i + 1) / 4.0, mid = (k + n) / 2;
                    double along = (ax + ay + az) + (bx - ax + by - ay + bz - az) * mid;
                    double wave = switch (o.mode) {
                        case 1 -> .5 + .5 * Math.sin(time * o.speed * 2 + offset * 6.283);
                        case 2 -> Math.pow(.5 + .5 * Math.sin(time * o.speed * 5 + along * 19 + offset * 40), 8);
                        default -> Math.pow(.5 + .5 * Math.cos((along * .8 - time * o.speed * .6 + offset) * 6.283), 5);
                    };
                    float alpha = (float) (.25 + .75 * wave);
                    int color = Themes.mix(o.color, 0xFFFFFF, (float) (wave * .45));
                    BlockOverlay.edge(out, pose, line,
                        (float) (b.getX() + ax + (bx - ax) * k - cam.x), (float) (b.getY() + ay + (by - ay) * k - cam.y), (float) (b.getZ() + az + (bz - az) * k - cam.z),
                        (float) (b.getX() + ax + (bx - ax) * n - cam.x), (float) (b.getY() + ay + (by - ay) * n - cam.y), (float) (b.getZ() + az + (bz - az) * n - cam.z),
                        color, alpha);
                }
            });
        }
        buffers.endBatch(BlockOverlay.TYPE);
    }

    private static void pools(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam, Opt o, double time) {
        VertexConsumer out = buffers.getBuffer(POOL);
        double loop = time * o.speed / 240;
        int clock = (int) ((loop - Math.floor(loop)) * 32000);
        Vec3 feet = Minecraft.getInstance().player.position();
        for (Surface s : SURFACES) {
            BlockPos b = s.pos();
            float fade = (float) Math.min(1, (o.range - Math.hypot(b.getX() + .5 - feet.x, b.getZ() + .5 - feet.z)) / 3);
            if (fade <= 0) continue;
            AABB box = s.box();
            int color = argb(o.intensity * fade, o.color);
            float u = Math.floorMod(b.getX(), 32), v = Math.floorMod(b.getZ(), 32);
            double[][] corners = {{box.minX, box.minZ}, {box.maxX, box.minZ}, {box.maxX, box.maxZ}, {box.minX, box.maxZ}};
            for (double[] c : corners) {
                float x = (float) (b.getX() + c[0] - cam.x), y = (float) (b.getY() + box.maxY + .004 - cam.y), z = (float) (b.getZ() + c[1] - cam.z);
                out.addVertex(pose, x * .999f, y * .999f, z * .999f).setColor(color).setUv(u + (float) c[0], v + (float) c[1])
                   .setUv1(clock, o.quality).setUv2(Math.round(o.density * 1000), Math.round(o.size * 100))
                   .setNormal(o.strength, o.smooth, o.variation);
            }
        }
        buffers.endBatch(POOL);
    }

    /** Glossy streaks on the floor beneath nearby light sources, stretched towards the viewer. */
    private static void streaks(PoseStack.Pose pose, VertexConsumer out, Minecraft mc, Vec3 cam, Opt o, double time) {
        int floor = (int) Math.floor(mc.player.getY() - .5);
        for (BlockPos l : LIGHTS) {
            if (l.getY() <= floor) continue;
            double x = l.getX() + .5, z = l.getZ() + .5, dx = cam.x - x, dz = cam.z - z, d = Math.hypot(dx, dz);
            if (d < 1 || d > o.range) continue;
            dx /= d; dz /= d;
            for (int i = 0; i < 6; i++) {
                double along = .3 + i * .55;
                if (along > d || !FLOOR.contains(BlockPos.containing(x + dx * along, floor + .5, z + dz * along))) continue;
                double wobble = Math.sin(time * o.speed * 2.3 + i * 1.9 + l.getX()) * .06 * o.strength;
                float cx = (float) (x + dx * along - dz * wobble - cam.x), cy = (float) (floor + 1.012 - cam.y), cz = (float) (z + dz * along + dx * wobble - cam.z);
                float lx = (float) dx * .5f, lz = (float) dz * .5f, wx = (float) -dz * .16f, wz = (float) dx * .16f;
                int color = argb(o.intensity * .55f * (1 - i / 6f), Themes.mix(o.color, 0xFFE2B0, .35f));
                out.addVertex(pose, cx - lx - wx, cy, cz - lz - wz).setUv(0, 0).setColor(color);
                out.addVertex(pose, cx + lx - wx, cy, cz + lz - wz).setUv(1, 0).setColor(color);
                out.addVertex(pose, cx + lx + wx, cy, cz + lz + wz).setUv(1, 1).setColor(color);
                out.addVertex(pose, cx - lx + wx, cy, cz - lz + wz).setUv(0, 1).setColor(color);
            }
        }
    }

    /** Distance haze: faint shells that only show where the terrain is farther away than they are. */
    private static void fog(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Opt o) {
        fogNow += ((o.on ? o.intensity : 0) - fogNow) * .03f;
        if (fogNow < .01f) return;
        VertexConsumer out = buffers.getBuffer(HAZE);
        for (int shell = 2; shell >= 0; shell--) {
            float radius = o.range * (1 + shell * .45f);
            int color = argb(fogNow * .22f, o.color);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, c = (i + 1) * Math.PI / 16;
                float x0 = (float) Math.cos(a) * radius, z0 = (float) Math.sin(a) * radius;
                float x1 = (float) Math.cos(c) * radius, z1 = (float) Math.sin(c) * radius;
                float[][] bands = {{-40, 0, -2, 1}, {-2, 1, radius * .35f, 0}};
                for (float[] h : bands) {
                    out.addVertex(pose, x0, h[0], z0).setUv(0, h[1]).setColor(color);
                    out.addVertex(pose, x1, h[0], z1).setUv(0, h[1]).setColor(color);
                    out.addVertex(pose, x1, h[2], z1).setUv(0, h[3]).setColor(color);
                    out.addVertex(pose, x0, h[2], z0).setUv(0, h[3]).setColor(color);
                }
            }
        }
        buffers.endBatch(HAZE);
    }

    /** Shader Depth's lighting grade: cool from above, warm from below. Drawn under the HUD. */
    static void hud(GuiGraphics g) {
        Opt o = Config.get.fx.shader;
        if (!o.on) return;
        int w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h / 2, argb(o.intensity * .22f, o.color), argb(0, o.color));
        g.fillGradient(0, h / 2, w, h, argb(0, 0xFF9A5C), argb(o.intensity * .1f, 0xFF9A5C));
    }
}
