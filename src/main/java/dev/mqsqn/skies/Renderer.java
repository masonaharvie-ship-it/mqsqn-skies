package dev.mqsqn.skies;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class Renderer {
    private static final RenderType SKY = type("sky", BlendFunction.TRANSLUCENT);
    private static final RenderType PARTICLE = type("particle", BlendFunction.LIGHTNING);
    private static final int MAX_PER_EFFECT = 250, MAX_TOTAL = 3000;
    private static final float BOX = 32f;

    private static RenderType type(String name, BlendFunction blend) {
        RenderPipeline p = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("mqsqnskies", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/" + name))
            .withFragmentShader(Identifier.fromNamespaceAndPath("mqsqnskies", "core/" + name))
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withBlend(blend).withDepthWrite(false).withCull(false).build());
        return RenderType.create("mqsqnskies_" + name, RenderSetup.builder(p).createRenderSetup());
    }

    static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(ctx.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
        BlockOverlay.render(ctx.matrices().last(), buffers, ctx.worldState().cameraRenderState.pos); // every dimension
        Fx.render(ctx.matrices().last(), buffers, ctx.worldState().cameraRenderState.pos);
        if (mc.level.dimension() == Level.NETHER) return;
        Config c = Config.get;
        float time = (float) ((System.nanoTime() / 1.0e9) % 3600.0);
        if (c.skies && c.sky != 0) {
            sky(ctx.matrices().last(), buffers.getBuffer(SKY), c, time);
            buffers.endBatch(SKY);
        }
        if (c.stars) {
            stars(ctx.matrices().last(), buffers.getBuffer(PARTICLE), time);
            buffers.endBatch(PARTICLE);
        }
        LyricsSky.render(ctx.matrices().last().pose(), buffers);
        if (c.particles && c.master > 0 && !c.active.isEmpty()) {
            particles(ctx.matrices().last(), buffers.getBuffer(PARTICLE), c, ctx.worldState().cameraRenderState.pos, time);
            buffers.endBatch(PARTICLE);
        }
    }

    // A cube around the camera; the fragment shader only uses the view direction.
    private static final float[][] CUBE = {
        {-1,1,-1, 1,1,-1, 1,1,1, -1,1,1}, {-1,-1,-1, -1,-1,1, 1,-1,1, 1,-1,-1},
        {-1,-1,-1, 1,-1,-1, 1,1,-1, -1,1,-1}, {-1,-1,1, -1,1,1, 1,1,1, 1,-1,1},
        {-1,-1,-1, -1,1,-1, -1,1,1, -1,-1,1}, {1,-1,-1, 1,-1,1, 1,1,1, 1,1,-1}
    };

    private static void sky(PoseStack.Pose pose, VertexConsumer out, Config c, float time) {
        Config.SkyOpts o = c.opts();
        float t = time * o.speed * (o.reverse ? -1 : 1);
        float v = c.sky + Math.min(o.opacity, 1f) * 0.9f;
        int col = argb(o.thickness, o.brightness / 2f, o.glow, o.count);
        for (float[] f : CUBE)
            for (int i = 0; i < 12; i += 3)
                out.addVertex(pose, f[i] * 50, f[i+1] * 50, f[i+2] * 50).setUv(t, v).setColor(col);
    }

    private static int argb(float a, float r, float g, float b) {
        return byt(a) << 24 | byt(r) << 16 | byt(g) << 8 | byt(b);
    }
    private static int byt(float f) { return Math.round(Math.max(0, Math.min(1, f)) * 255); }

    private static float wrap(double x) { return (float) (x - Math.floor(x / BOX) * BOX - BOX / 2); }

    /** A fixed field of softly twinkling stars above the horizon. */
    private static void stars(PoseStack.Pose pose, VertexConsumer out, float time) {
        Random rnd = new Random(42);
        Vector3f pos = new Vector3f(), right = new Vector3f(), up = new Vector3f();
        for (int i = 0; i < 450; i++) {
            float angle = rnd.nextFloat() * 6.2832f, h = .08f + rnd.nextFloat() * .92f, k = rnd.nextFloat();
            float flat = (float) Math.sqrt(1 - h * h);
            pos.set((float) Math.cos(angle) * flat, h, (float) Math.sin(angle) * flat).mul(45);
            pos.cross(0, 1, 0, right);
            if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0);
            right.normalize();
            right.cross(pos, up).normalize();
            float size = .1f + .22f * k * k;
            right.mul(size); up.mul(size);
            int col = byt(.65f + .35f * (float) Math.sin(time * (1 + k) + i)) << 24 | 0xF2F4FF;
            vert(pose, out, pos, right, up, -1, -1, 0, col);
            vert(pose, out, pos, right, up, 1, -1, 0, col);
            vert(pose, out, pos, right, up, 1, 1, 0, col);
            vert(pose, out, pos, right, up, -1, 1, 0, col);
        }
    }

    // Stateless simulation: each particle is a pure function of (effect, index, time), so nothing to clean up.
    private static void particles(PoseStack.Pose pose, VertexConsumer out, Config c, Vec3 cam, float time) {
        int total = 0;
        Random rnd = new Random();
        Vector3f pos = new Vector3f(), right = new Vector3f(), up = new Vector3f();
        for (int e = 0; e < Catalog.PARTICLES.length; e++) {
            Catalog.Particle p = Catalog.PARTICLES[e];
            Config.PartOpts o = c.active.get(p.name());
            if (o == null) continue;
            int n = Math.round(MAX_PER_EFFECT * c.master * o.intensity);
            if (p.shape() == 6 || p.shape() == 9) n /= 8; // streaks and planets stay sparse
            for (int i = 0; i < n && total < MAX_TOTAL; i++, total++) {
                rnd.setSeed(e * 100_003L + i * 7919L);
                rnd.nextFloat();
                float a = rnd.nextFloat(), b = rnd.nextFloat(), d = rnd.nextFloat(), k = rnd.nextFloat();
                double t = time * o.speed * (0.6 + k * 0.8), ph = k * 6.283;
                double x = a * BOX, y = b * BOX, z = d * BOX;
                switch (p.motion()) {
                    case 0 -> { x += t * .35; y += Math.sin(t * .5 + ph) * .6; z += t * .15; }
                    case 1 -> { y -= t * 1.6; x += Math.sin(t + ph) * .7; z += Math.cos(t * .8 + ph) * .5; }
                    case 2 -> { y += t * .9; x += Math.sin(t * 1.3 + ph) * .35; }
                    case 3 -> { x += t * 11; y -= t * 5; }
                    case 4 -> { x += Math.cos(t * .7 + ph) * 2; z += Math.sin(t * .7 + ph) * 2; y += Math.sin(t + ph); }
                    default -> { x += Math.sin(t * 1.7 + ph) + Math.sin(t * 3.1) * .3; y += Math.cos(t * 1.3 + ph); z += Math.sin(t * 2.3 + ph * 2); }
                }
                pos.set(wrap(x - cam.x), wrap(y - cam.y), wrap(z - cam.z));
                float dist = pos.length();
                if (dist < 1.2f || dist > BOX / 2) continue;
                float alpha = o.opacity * Math.min(1, (BOX / 2 - dist) / 5f);
                float twinkle = .75f + .25f * (float) Math.sin(t * 3 + ph * 3);
                float size = p.size() * o.size * (.7f + k * .6f);

                pos.cross(0, 1, 0, right);
                if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0);
                right.normalize();
                right.cross(pos, up).normalize();
                if (p.shape() == 6) { // tilt streaks along their travel
                    float ang = p.motion() == 3 ? -.43f : -1.2f;
                    Vector3f r0 = new Vector3f(right);
                    right.mul((float) Math.cos(ang)).add(new Vector3f(up).mul((float) Math.sin(ang)));
                    up.mul((float) Math.cos(ang)).sub(r0.mul((float) Math.sin(ang)));
                }
                right.mul(size); up.mul(size);

                int rgb = p.color();
                if (p.rainbow() || o.rainbow) rgb = java.awt.Color.HSBtoRGB(k + time * .1f, .7f, 1f);
                int col = byt(alpha * twinkle) << 24 | (rgb & 0xFFFFFF);
                float u = p.shape() * 2f;
                vert(pose, out, pos, right, up, -1, -1, u, col);
                vert(pose, out, pos, right, up, 1, -1, u, col);
                vert(pose, out, pos, right, up, 1, 1, u, col);
                vert(pose, out, pos, right, up, -1, 1, u, col);
            }
        }
    }

    private static void vert(PoseStack.Pose pose, VertexConsumer out, Vector3f p, Vector3f r, Vector3f u, int sx, int sy, float shape, int col) {
        out.addVertex(pose, p.x + r.x * sx + u.x * sy, p.y + r.y * sx + u.y * sy, p.z + r.z * sx + u.z * sy)
           .setUv(shape + (sx + 1) / 2f, (sy + 1) / 2f).setColor(col);
    }
}
