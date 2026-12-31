package dev.mqsqn.skies;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Glowing outlines around chosen blocks. */
final class BlockOverlay {
    static final String[] STYLES = {"Soft Glow", "Neon", "Electric", "Rainbow", "Pulse", "Crystal", "Galaxy", "Minimal"};
    static final String[] COLOR_MODES = {"Custom", "Rainbow", "Theme Matching", "Automatic", "Static"};
    private static final int SOFT = 0, NEON = 1, ELECTRIC = 2, RAINBOW = 3, PULSE = 4, CRYSTAL = 5, GALAXY = 6, MINIMAL = 7;

    static final class Settings {
        public boolean enabled, all, ores = true, valuable, containers, useSpecific, useCustom, throughWalls;
        public Set<String> specific = new LinkedHashSet<>(), custom = new LinkedHashSet<>();
        public int style = SOFT, colorMode = 3, color = 0xB06CFF, color2 = 0x4DD8FF, distance = 24, limit = 800;
        public float thickness = 1.2f, glow = .7f, glowRadius = .07f, opacity = .9f, animSpeed = 1, pulse = .5f, rainbowSpeed = .5f;
    }

    static void style(Settings o, int s) {
        o.style = s;
        o.thickness = new float[] {1.2f, 1.8f, 1, 1.4f, 1.4f, 1.2f, 1.3f, .7f}[s];
        o.glow = new float[] {.7f, 1, .8f, .7f, .7f, .6f, .8f, 0}[s];
        o.glowRadius = new float[] {.07f, .1f, .08f, .07f, .08f, .06f, .09f, 0}[s];
    }

    private record Found(int x, int y, int z, AABB box, int open, int color, double distance) {}
    private static List<Found> shown = List.of();
    private static final List<Found> scanning = new ArrayList<>();
    private static int cursor, range, centerX, centerY, centerZ;
    private static Object level;
    // faces: 0 down, 1 up, 2 north, 3 south, 4 west, 5 east
    private static final int[][] SIDES = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    // corners: bit 0 = x, bit 1 = y, bit 2 = z. Each edge: two corners and the two faces that share it.
    private static final int[][] EDGES = {
        {0, 1, 0, 2}, {2, 3, 1, 2}, {4, 5, 0, 3}, {6, 7, 1, 3},
        {0, 2, 4, 2}, {1, 3, 5, 2}, {4, 6, 4, 3}, {5, 7, 5, 3},
        {0, 4, 0, 4}, {1, 5, 0, 5}, {2, 6, 1, 4}, {3, 7, 1, 5}};

    static int count() { return shown.size(); }
    static void rescan() { cursor = 0; scanning.clear(); shown = List.of(); }

    private static String name(BlockState s) { return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); }

    static boolean exists(String id) {
        for (var block : BuiltInRegistries.BLOCK) if (BuiltInRegistries.BLOCK.getKey(block).getPath().equals(id)) return true;
        return false;
    }

    static String lookingAt() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return null;
        return name(mc.level.getBlockState(hit.getBlockPos()));
    }

    private static boolean wanted(Settings o, String id) {
        return o.all || o.ores && BlockSets.ore(id) || o.valuable && BlockSets.valuable(id) || o.containers && BlockSets.container(id)
            || o.useSpecific && o.specific.contains(id) || o.useCustom && o.custom.contains(id);
    }

    /** Looks at a slice of the surroundings each tick, so a large range never stalls a frame. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        Settings o = Config.get.overlay;
        if (!o.enabled || mc.level == null || mc.player == null) { if (cursor != 0 || !shown.isEmpty()) rescan(); return; }
        if (mc.level != level) { level = mc.level; rescan(); }
        if (cursor == 0) {
            scanning.clear();
            range = o.distance;
            centerX = mc.player.getBlockX(); centerY = mc.player.getBlockY(); centerZ = mc.player.getBlockZ();
        }
        int side = range * 2 + 1, total = side * side * side;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), near = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 24000 && cursor < total; n++, cursor++) {
            int dx = cursor % side - range, dy = cursor / side % side - range, dz = cursor / (side * side) - range;
            int d = dx * dx + dy * dy + dz * dz;
            if (d > range * range) continue;
            int x = centerX + dx, y = centerY + dy, z = centerZ + dz;
            BlockState state = mc.level.getBlockState(pos.set(x, y, z));
            if (state.isAir()) continue;
            String id = name(state);
            if (!wanted(o, id)) continue;
            int open = 0;
            for (int f = 0; f < 6; f++)
                if (!mc.level.getBlockState(near.set(x + SIDES[f][0], y + SIDES[f][1], z + SIDES[f][2])).canOcclude()) open |= 1 << f;
            if (open == 0) continue; // buried: nothing of it can be seen
            VoxelShape shape = state.getShape(mc.level, pos);
            if (shape.isEmpty()) continue;
            scanning.add(new Found(x, y, z, shape.bounds(), open, BlockSets.signature(id), d));
        }
        if (cursor >= total) {
            scanning.sort(Comparator.comparingDouble(Found::distance));
            shown = new ArrayList<>(scanning.subList(0, Math.min(o.limit, scanning.size())));
            cursor = 0;
        }
    }

    private static final RenderType SOLID = type("outline", false), THROUGH = type("outline_through", true);

    private static RenderType type(String name, boolean through) {
        RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("mqsqnskies", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/outline"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/outline"))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false);
        if (through) b.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST);
        return RenderType.create("mqsqnskies_" + name, RenderSetup.builder(RenderPipelines.register(b.build())).createRenderSetup());
    }

    static void render(PoseStack.Pose pose, MultiBufferSource.BufferSource buffers, Vec3 cam) {
        Settings o = Config.get.overlay;
        if (!o.enabled || shown.isEmpty()) return;
        // seeing through walls is an x-ray on a server, so it is limited to your own worlds
        boolean through = o.throughWalls && Minecraft.getInstance().hasSingleplayerServer();
        RenderType type = through ? THROUGH : SOLID;
        VertexConsumer out = buffers.getBuffer(type);
        double time = (System.nanoTime() / 1.0e9) % 3600.0;
        Set<String> done = new HashSet<>(); // neighbouring blocks share edges; draw each once
        double[][] c = new double[8][3];
        for (Found f : shown) {
            AABB box = f.box();
            for (int i = 0; i < 8; i++) {
                c[i][0] = f.x() + ((i & 1) == 0 ? box.minX : box.maxX);
                c[i][1] = f.y() + ((i & 2) == 0 ? box.minY : box.maxY);
                c[i][2] = f.z() + ((i & 4) == 0 ? box.minZ : box.maxZ);
            }
            int visible = 0;
            double[] eye = {cam.x, cam.y, cam.z};
            for (int face = 0; face < 6; face++) {
                int axis = face < 2 ? 1 : face < 4 ? 2 : 0;
                double plane = c[(face & 1) == 0 ? 0 : 7][axis];
                if ((f.open() >> face & 1) != 0 && (through || ((face & 1) == 0 ? eye[axis] < plane : eye[axis] > plane))) visible |= 1 << face;
            }
            for (int[] e : EDGES) {
                if ((visible & (1 << e[2] | 1 << e[3])) == 0) continue;
                double[] p = c[e[0]], q = c[e[1]];
                if (!done.add(Math.round(p[0] * 16) + "," + Math.round(p[1] * 16) + "," + Math.round(p[2] * 16) + ","
                        + Math.round(q[0] * 16) + "," + Math.round(q[1] * 16) + "," + Math.round(q[2] * 16))) continue;
                float x0 = (float) (p[0] - cam.x), y0 = (float) (p[1] - cam.y), z0 = (float) (p[2] - cam.z);
                float x1 = (float) (q[0] - cam.x), y1 = (float) (q[1] - cam.y), z1 = (float) (q[2] - cam.z);
                float where = (float) ((p[0] + p[1] + p[2]) % 64);
                int color = color(o, f, where, time);
                float alpha = o.opacity;
                if (o.style == PULSE) alpha *= 1 - o.pulse * (.5f + .5f * (float) Math.sin(time * 3 * o.animSpeed));
                if (o.style != ELECTRIC) { edge(out, pose, o, x0, y0, z0, x1, y1, z1, color, alpha); continue; }
                // electric: a jagged path that changes several times a second
                long beat = (long) (time * 12 * o.animSpeed);
                float lx = x0, ly = y0, lz = z0;
                for (int i = 1; i <= 4; i++) {
                    float k = i / 4f, nx = x0 + (x1 - x0) * k, ny = y0 + (y1 - y0) * k, nz = z0 + (z1 - z0) * k;
                    if (i < 4) {
                        long h = beat * 31 + Math.round((p[0] * 7 + p[1] * 13 + p[2] * 29 + q[0] * 3 + q[1] * 5 + q[2]) * 16) + i * 101L;
                        nx += jitter(h); ny += jitter(h + 1); nz += jitter(h + 2);
                    }
                    edge(out, pose, o, lx, ly, lz, nx, ny, nz, color, alpha * (.75f + .25f * (float) Math.sin(beat * 2.3 + i)));
                    lx = nx; ly = ny; lz = nz;
                }
            }
        }
        buffers.endBatch(type);
    }

    private static float jitter(long n) {
        n = (n ^ (n << 13)) * 0x5DEECE66DL;
        return ((n >>> 24) & 255) / 255f * .06f - .03f;
    }

    private static int mix(int a, int b, double k) { return Themes.mix(a, b, (float) Math.max(0, Math.min(1, k))); }

    private static int color(Settings o, Found f, float where, double time) {
        double wave = .5 + .5 * Math.sin(where * .9 + time * 2 * o.animSpeed);
        int rainbow = java.awt.Color.HSBtoRGB((float) (time * o.rainbowSpeed * .2 + where * .04), .75f, 1) & 0xFFFFFF;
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
                return f.color() >= 0 ? f.color() : 0xC080FF;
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
