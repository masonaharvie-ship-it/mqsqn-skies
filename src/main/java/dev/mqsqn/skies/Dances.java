package dev.mqsqn.skies;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Choreography library and pose maths. Pure Java.
 *
 * A pose is a list of key=a,b,c entries (degrees, or model pixels); anything left out is neutral.
 *   head=down,turn,tilt   lean=forward,twist,toLeft
 *   ra / la=raise,out,in  (raise 90 = straight ahead, 180 = overhead; out = away from the side; in = across the body)
 *   rl / ll=forward,out   lift=right,left (knee lift)   hip=toLeft,crouch   up=hop   spin=turn
 * A dance is "pose:beats pose:beats ...". "~pose" is the mirror image.
 */
final class Dances {
    static final int HX = 0, HY = 1, HZ = 2, LX = 3, LY = 4, LZ = 5, RAR = 6, RAO = 7, RAI = 8, LAR = 9, LAO = 10, LAI = 11,
        RLF = 12, RLO = 13, LLF = 14, LLO = 15, RLIFT = 16, LLIFT = 17, HIPX = 18, CROUCH = 19, UP = 20, SPIN = 21, N = 22;
    static final String[] CATEGORIES = {"Trending", "Classic", "K-pop style", "Hip-hop", "Meme"};

    record Dance(String name, String category, float bpm, float bounce, float[][] keys, float[] beats, float length) {}

    private static final Map<String, float[]> POSES = new HashMap<>();
    static final List<Dance> ALL = new ArrayList<>();

    static float[] parse(String text) {
        float[] p = new float[N];
        for (String token : text.trim().split("\\s+")) {
            if (token.isEmpty()) continue;
            String[] kv = token.split("=", 2);
            if (kv.length != 2) throw new IllegalArgumentException("bad pose entry " + token);
            int at = switch (kv[0]) {
                case "head" -> HX; case "lean" -> LX; case "ra" -> RAR; case "la" -> LAR; case "rl" -> RLF; case "ll" -> LLF;
                case "lift" -> RLIFT; case "hip" -> HIPX; case "up" -> UP; case "spin" -> SPIN;
                default -> throw new IllegalArgumentException("unknown pose key " + kv[0]);
            };
            String[] v = kv[1].split(",");
            int room = switch (kv[0]) { case "head", "lean", "ra", "la" -> 3; case "rl", "ll", "lift", "hip" -> 2; default -> 1; };
            if (v.length > room) throw new IllegalArgumentException("too many values in " + token);
            for (int i = 0; i < v.length; i++) p[at + i] = Float.parseFloat(v[i]);
        }
        return p;
    }

    static float[] mirror(float[] p) {
        float[] m = p.clone();
        swap(m, RAR, LAR); swap(m, RAO, LAO); swap(m, RAI, LAI); swap(m, RLF, LLF); swap(m, RLO, LLO); swap(m, RLIFT, LLIFT);
        for (int i : new int[] {HY, HZ, LY, LZ, HIPX, SPIN}) m[i] = -m[i];
        return m;
    }
    private static void swap(float[] a, int i, int j) { float t = a[i]; a[i] = a[j]; a[j] = t; }

    /** Builds a dance; extra poses (from a custom file) take priority over the built-in ones. */
    static Dance make(String name, String category, float bpm, float bounce, String steps, Map<String, float[]> extra) {
        if (name == null || name.isBlank() || steps == null || steps.isBlank() || !(bpm >= 30 && bpm <= 300))
            throw new IllegalArgumentException("a dance needs a name, steps and a bpm from 30 to 300");
        String[] parts = steps.trim().split("\\s+");
        float[][] keys = new float[parts.length][];
        float[] beats = new float[parts.length];
        float length = 0;
        for (int i = 0; i < parts.length; i++) {
            String[] s = parts[i].split(":", 2);
            boolean flip = s[0].startsWith("~");
            String id = flip ? s[0].substring(1) : s[0];
            float[] p = extra != null && extra.containsKey(id) ? extra.get(id) : POSES.get(id);
            if (p == null) throw new IllegalArgumentException("unknown pose " + id);
            keys[i] = flip ? mirror(p) : p;
            beats[i] = s.length == 2 ? Float.parseFloat(s[1]) : 1;
            if (!(beats[i] > 0)) throw new IllegalArgumentException("bad beat count in " + parts[i]);
            length += beats[i];
        }
        return new Dance(name, category, bpm, bounce, keys, beats, length);
    }

    /** The pose at a moment, in beats. Curves run through the keys so movements flow into each other. */
    static float[] sample(Dance d, float beat, boolean loop) {
        int n = d.keys().length;
        beat = loop ? beat % d.length() : Math.min(beat, d.length() - 1e-3f);
        int i = 0;
        while (i < n - 1 && beat >= d.beats()[i]) beat -= d.beats()[i++];
        float t = Math.min(1, beat / d.beats()[i]);
        float[] p1 = d.keys()[i], p2 = d.keys()[at(i + 1, n, loop)];
        float[] p0 = d.keys()[at(i - 1, n, loop)], p3 = d.keys()[at(i + 2, n, loop)];
        float ease = t * t * (3 - 2 * t), t2 = t * t, t3 = t2 * t;
        float[] out = new float[N];
        for (int c = 0; c < N; c++) {
            float a = p0[c], b = p1[c], e = p2[c], f = p3[c];
            if (c == SPIN) { a = near(a, b); e = near(e, b); out[c] = b + (e - b) * ease; }
            else if (b == e) out[c] = b;
            else {
                float curve = .5f * (2 * b + (e - a) * t + (2 * a - 5 * b + 4 * e - f) * t2 + (3 * b - a - 3 * e + f) * t3);
                out[c] = (curve + b + (e - b) * ease) / 2;
            }
        }
        out[CROUCH] += d.bounce() * (.5f - .5f * (float) Math.cos(beat * Math.PI * 2));
        return out;
    }
    private static int at(int i, int n, boolean loop) { return loop ? Math.floorMod(i, n) : Math.max(0, Math.min(n - 1, i)); }
    private static float near(float angle, float to) { return angle - 360 * Math.round((angle - to) / 360); }

    /** Order: head, body, right arm, left arm, right leg, left leg. Each: x, y, z, xRot, yRot, zRot (model units, radians). */
    static float[][] parts(float[] p) {
        float[][] torso = rot(rad(p[LX]), rad(p[LY]), rad(p[LZ]));
        float crouch = Math.max(0, Math.min(3, p[CROUCH]));
        float[] hip = {p[HIPX], 12 + crouch - p[UP], 0};
        float[][] out = new float[6][];
        out[0] = upper(torso, hip, 0, -12, rot(rad(p[HX]), rad(p[HY]), rad(p[HZ])));
        out[1] = upper(torso, hip, 0, -12, rot(0, 0, 0));
        // right arm and leg are at -x, so "out" turns one way and the other side is mirrored
        out[2] = upper(torso, hip, -5, -10, arm(p[RAR], p[RAI], p[RAO], 1));
        out[3] = upper(torso, hip, 5, -10, arm(p[LAR], p[LAI], p[LAO], -1));
        out[4] = new float[] {-1.9f + p[HIPX], hip[1] - p[RLIFT], -p[RLIFT] * .5f, -rad(p[RLF]), 0, rad(p[RLO])};
        out[5] = new float[] {1.9f + p[HIPX], hip[1] - p[LLIFT], -p[LLIFT] * .5f, -rad(p[LLF]), 0, -rad(p[LLO])};
        return out;
    }

    /** Splay first, then raise, then swing across: arms held overhead still open outwards. */
    private static float[][] arm(float raise, float in, float out, int side) {
        return mul(rot(0, -side * rad(in), 0), mul(rot(-rad(raise), 0, 0), rot(0, 0, side * rad(out))));
    }

    private static float rad(float degrees) { return degrees * (float) Math.PI / 180; }

    private static float[] upper(float[][] torso, float[] hip, float x, float y, float[][] local) {
        float[][] m = mul(torso, local);
        return new float[] {
            hip[0] + torso[0][0] * x + torso[0][1] * y, hip[1] + torso[1][0] * x + torso[1][1] * y,
            hip[2] + torso[2][0] * x + torso[2][1] * y,
            (float) Math.atan2(m[2][1], m[2][2]), (float) Math.asin(Math.max(-1, Math.min(1, -m[2][0]))),
            (float) Math.atan2(m[1][0], m[0][0])};
    }

    /** Rz * Ry * Rx, the order Minecraft uses for model parts. */
    private static float[][] rot(float x, float y, float z) {
        float cx = (float) Math.cos(x), sx = (float) Math.sin(x), cy = (float) Math.cos(y), sy = (float) Math.sin(y),
            cz = (float) Math.cos(z), sz = (float) Math.sin(z);
        return new float[][] {
            {cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx},
            {sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx},
            {-sy, cy * sx, cy * cx}};
    }
    private static float[][] mul(float[][] a, float[][] b) {
        float[][] r = new float[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) r[i][j] += a[i][k] * b[k][j];
        return r;
    }

    private static void pose(String name, String text) { POSES.put(name, parse(text)); }
    private static void add(String name, String category, int bpm, float bounce, String steps) {
        ALL.add(make(name, category, bpm, bounce, steps, null));
    }

    static {
        pose("rest", "");
        pose("hop", "up=3 ra=20,40 la=20,40 lift=1,1");
        pose("low", "hip=0,2 lean=8 ra=15,12 la=15,12 rl=0,7 ll=0,7");
        // knees, hops, steps
        pose("kneeR", "lift=4,0 rl=45,3 ra=165,25 la=150,15 head=-5,-8");
        pose("kneeL", "lift=0,4 ll=45,3 ra=150,15 la=165,25 head=-5,8");
        pose("armsUpOut", "ra=170,35 la=170,35 up=1 head=-12");
        pose("stare", "head=0,-55 ra=8,6 la=8,6 lean=0,-8");
        pose("heel", "rl=28,6 ll=-8,4 hip=1.5,1 lean=3,0,6 ra=55,15 la=-35,12 head=0,0,8");
        pose("in", "rl=0,-3 ll=0,-3 hip=0,0 ra=35,0,25 la=35,0,25 lean=6");
        pose("outLegs", "rl=0,16 ll=0,16 hip=0,1.5 ra=20,55 la=20,55 head=8");
        pose("shoulder", "lean=10,15,12 hip=-1.5,1 ra=20,30 la=45,10,20 head=5,-10,10 rl=0,10");
        pose("sideR", "hip=-2.5,1 rl=0,18 ll=0,2 lean=0,0,-6 ra=60,35 la=70,0,40 head=0,8,-8");
        pose("twoStep", "ll=22,4 hip=1,1.5 lean=4,-12 ra=90,10,20 la=60,40 head=0,12,6");
        pose("snap", "ra=40,85 la=40,85 head=-6,0,10 hip=1.5,.5 rl=0,8");
        pose("roll1", "ra=80,0,35 la=65,0,45 lean=8 hip=0,1");
        pose("roll2", "ra=65,0,45 la=80,0,35 lean=8 hip=0,2");
        // Jenny
        pose("wide", "ra=20,95 la=20,95 rl=0,9 ll=0,9 head=-4");
        pose("tapR", "ra=105,0,42 la=15,15 hip=1,2 rl=0,9 ll=0,9 head=4,8,8");
        pose("reach", "ra=0,145 la=25,10,20 lean=0,-25,14 spin=35 hip=1.5,1 rl=0,14 head=-14,-30");
        pose("handsLow", "ra=12,14 la=12,14 hip=0,1.5 rl=0,8 ll=0,8");
        pose("turn90", "spin=90 ra=40,40 la=40,40 hip=0,1");
        pose("turn180", "spin=180 ra=45,60 la=45,60 hip=0,1 up=1");
        pose("turn270", "spin=270 ra=40,40 la=40,40 hip=0,1");
        // Can I Ride
        pose("heart", "ra=75,0,45 la=8,10 head=8,0,10 hip=1,1");
        pose("fistA", "ra=75,0,30 la=60,0,40 hip=-1,1.5 lean=6");
        pose("fistB", "ra=95,0,20 la=60,0,40 hip=1,.5 lean=2");
        pose("cross", "ra=85,0,55 la=80,0,55 head=10 hip=0,2 lean=10");
        pose("clapOpen", "ra=80,45 la=80,45 hip=0,.5");
        pose("clap", "ra=85,0,32 la=85,0,32 hip=0,2 lean=8 head=8");
        pose("swingOut", "ra=10,70 la=10,70 hip=1.5,1 rl=0,8 lean=0,0,5");
        pose("hips", "ra=8,4,14 la=8,4,14 hip=-1.5,2 rl=0,8 ll=0,8 lean=6,0,-5");
        pose("flick", "ra=95,10 la=95,10 hip=0,1.5 head=10");
        pose("pumpUp", "ra=170,8 la=30,0,30 hip=1,0 up=1 head=-10");
        pose("waveL", "ra=165,40 la=165,0,15 lean=0,0,10 hip=1,1 head=0,0,8");
        pose("waist", "ra=-15,40,0 la=-15,40,0 hip=0,2 rl=0,8 ll=0,8");
        // Raindance
        pose("rainUp", "ra=165,25 la=165,25 head=-22 hip=1.5,.5 lean=-6,0,8");
        pose("rainFall", "ra=100,25,10 la=100,25,10 head=-6 hip=0,1.5 lean=4");
        pose("rainLow", "ra=45,20 la=45,20 head=10 hip=-1.5,2 lean=10,0,-8");
        pose("swayR", "ra=60,65 la=85,0,35 hip=-2.5,1 lean=0,10,-12 head=0,10,-12 rl=0,10");
        pose("halo", "ra=155,0,35 la=155,0,35 head=-8,0,10 hip=2,1 lean=0,0,9");
        // classics and hip-hop
        pose("flossFront", "ra=28,10,35 la=28,35 hip=-3,0 rl=0,6");
        pose("flossBack", "ra=-30,10,35 la=-30,35 hip=-3,0 rl=0,6");
        pose("dab", "ra=130,0,55 la=20,135 head=28,-20,-22 lean=10,0,8 rl=0,12 ll=0,6");
        pose("woahA", "ra=90,30 la=90,0,25 lean=-6,15 hip=1,1 rl=0,12 ll=0,10");
        pose("woahHit", "ra=80,0,40 la=80,30 lean=8,-20 hip=-2,2.5 rl=0,15 ll=0,12 head=10,15");
        pose("runR", "rl=55,0 ll=-30,0 lift=3,0 ra=30,8 la=90,8 lean=12");
        pose("shootA", "lift=3,0 rl=60,0 ra=85,0,10 la=20,25 lean=8");
        pose("shootB", "lift=0,0 rl=-15,0 ra=70,0,10 la=10,35 hip=0,1.5 lean=12");
        pose("naenae", "ra=165,25 la=20,45 hip=-2,2 rl=0,15 ll=0,8 lean=0,0,-8 head=0,0,-10");
        pose("naenae2", "ra=165,60 la=20,45 hip=2,2 rl=0,8 ll=0,15 lean=0,0,8 head=0,0,10");
        pose("milly", "ra=70,20,0 la=70,0,45 lean=12,15 hip=1,1.5 rl=12,6");
        pose("milly2", "ra=45,55 la=70,0,20 lean=12,-10 hip=-1,2 ll=12,6");
        pose("griddyA", "rl=30,4 ll=-12,0 ra=-40,15 la=-40,15 lean=14 up=1 head=-6");
        pose("griddyB", "rl=-12,0 ll=30,4 ra=55,15 la=55,15 lean=10 head=-6");
        pose("specs", "ra=120,0,30 la=120,0,30 lean=4 rl=20,4 head=-4");
        pose("justR", "ra=100,0,50 la=15,45 hip=-2.5,0 lean=0,15,-10 rl=0,14");
        pose("say1", "ra=115,35 la=20,15 hip=2,1 lean=0,0,8 head=0,-14,10 ll=0,4 rl=18,0");
        pose("point", "ra=95,25 la=8,30 hip=1,1 head=-4,-14 rl=0,12");
        pose("pointUp", "ra=170,45 la=10,35 hip=2,.5 head=-18,-18 lean=-4,0,8 rl=0,14");
        pose("sassy", "ra=-15,40 la=-15,40 hip=2.5,.5 lean=0,0,6 head=0,0,12 rl=14,4");
        pose("vSign", "ra=130,0,30 la=8,12 head=0,0,14 hip=1.5,0 ll=15,0 lift=0,1");
        pose("bigHeart", "ra=165,30,0 la=165,30,0 head=0,0,8 hip=1,1");
        pose("heartTip", "ra=170,0,35 la=170,0,35 head=4,0,8 hip=1,2");
        pose("cabbA", "ra=80,0,35 la=80,0,10 lean=8,20 hip=1.5,1.5 rl=0,8");
        pose("sprinkA", "ra=95,70 la=140,0,60 lean=0,25 head=0,25 rl=0,12 ll=0,8");
        pose("sprinkB", "ra=95,0,25 la=140,0,60 lean=0,-25 head=0,-25 rl=0,8 ll=0,12");
        // meme
        pose("robotA", "ra=90,0,0 la=0,0 head=0,45 lean=0,20");
        pose("robotB", "ra=90,0,0 la=90,0,0 head=0,0 lean=15");
        pose("robotC", "ra=0,0 la=90,0 head=0,-45 lean=0,-20");
        pose("chickA", "ra=0,65,35 la=0,65,35 lean=14 head=14 hip=0,2 rl=0,10 ll=0,10");
        pose("chickB", "ra=0,20,35 la=0,20,35 lean=4 head=-10 hip=0,.5 rl=0,10 ll=0,10");
        pose("pengR", "ra=0,28 la=0,28 lean=0,0,-14 hip=-1,0 lift=0,1.5");
        pose("tee", "ra=0,90 la=0,90");
        pose("tee90", "ra=0,90 la=0,90 spin=90");
        pose("tee180", "ra=0,90 la=0,90 spin=180");
        pose("tee270", "ra=0,90 la=0,90 spin=270");
        pose("disco", "ra=160,50 la=10,30 hip=2,0 head=-15,-20 rl=0,14");
        pose("disco2", "ra=45,0,50 la=10,30 hip=-2,1.5 head=10,15 ll=0,10");

        // Trending: built from written step descriptions, see README
        add("Twin Nem", "Trending", 140, .5f, "kneeR:1 kneeL:1 kneeR:1 kneeL:1 kneeR:1 kneeL:1 armsUpOut:1 low:1 "
            + "stare:2 stare:2 kneeR:1 kneeL:1 kneeR:1 kneeL:1 armsUpOut:2");
        add("Camden Bop", "Trending", 138, 1.6f, "heel:1 in:1 ~heel:1 in:1 outLegs:1 in:1 outLegs:1 in:1 "
            + "shoulder:1 low:1 ~shoulder:1 low:1 kneeR:1 heel:1 kneeL:1 ~heel:1");
        add("Babydoll", "Trending", 116, 1, "twoStep:1 rest:1 ~twoStep:1 rest:1 snap:1 sideR:1 snap:1 ~sideR:1 "
            + "roll1:.5 roll2:.5 roll1:.5 roll2:.5 twoStep:1 ~twoStep:1 snap:2");
        add("Jenny", "Trending", 128, .7f, "wide:2 wide:1 tapR:1 ~tapR:1 tapR:1 reach:2 reach:1 handsLow:1 tapR:1 ~tapR:1 "
            + "reach:2 reach:1 tapR:1 ~tapR:1 tapR:1 reach:2 reach:1 tapR:1 ~tapR:1 handsLow:1 turn90:1 turn180:1 turn270:1");
        add("Can I Ride", "Trending", 132, 1.2f, "heart:2 fistA:.5 fistB:.5 fistA:.5 fistB:.5 cross:1 clapOpen:.5 clap:.5 clapOpen:.5 clap:.5 "
            + "swingOut:1 hips:1 ~swingOut:1 hips:1 flick:1 kneeR:1 low:1 pumpUp:.5 low:.5 waveL:1 ~waveL:1 waist:1 hop:1");
        add("Raindance", "Trending", 107, .8f, "rainUp:1 rainFall:1 rainLow:1 swayR:1 rainUp:1 rainFall:1 rainLow:1 ~swayR:1 "
            + "halo:1 ~halo:1 halo:1 ~halo:1 swayR:2 ~swayR:2");

        add("Renegade", "Classic", 130, .8f, "woahHit:1 ~woahHit:1 clap:.5 clapOpen:.5 clap:1 roll1:.5 roll2:.5 dab:1 pointUp:1 woahA:1 woahHit:1");
        add("Say So", "Classic", 111, .8f, "say1:1 ~say1:1 say1:1 ~say1:1 clap:1 snap:1 halo:1 sassy:1");
        add("Savage", "Classic", 92, .6f, "sassy:1 heart:1 vSign:1 cross:.5 flick:.5 roll1:.5 roll2:.5 sideR:1 ~sideR:1 point:1");
        add("Griddy", "Classic", 150, .4f, "griddyA:1 griddyB:1 griddyA:1 griddyB:1 specs:1 ~specs:1 specs:1 ~specs:1");
        add("Floss", "Classic", 126, 0, "flossFront:1 ~flossFront:1 flossBack:1 ~flossFront:1 flossFront:1 ~flossBack:1");
        add("Dab", "Classic", 100, .5f, "roll1:.5 roll2:.5 dab:1.5 rest:.5 roll1:.5 roll2:.5 ~dab:1.5 rest:.5");
        add("The Woah", "Classic", 98, .5f, "woahA:.5 woahHit:.5 woahHit:1 ~woahA:.5 ~woahHit:.5 ~woahHit:1");

        add("Idol Point", "K-pop style", 122, .7f, "point:1 point:1 ~point:1 ~point:1 pointUp:1 cross:1 ~pointUp:1 cross:1");
        add("Heart Pop", "K-pop style", 118, 1, "heartTip:1 bigHeart:1 heartTip:1 bigHeart:1 vSign:2 ~vSign:2 heart:1 ~heart:1");
        add("Wave Line", "K-pop style", 108, .5f, "waveL:1 halo:1 ~waveL:1 ~halo:1 swingOut:1 cross:1 ~swingOut:1 bigHeart:1");
        add("Stage Strut", "K-pop style", 124, .8f, "sassy:1 heel:1 ~sassy:1 ~heel:1 snap:1 turn90:.5 turn180:.5 turn270:.5 rest:.5 point:2");

        add("Running Man", "Hip-hop", 145, .8f, "runR:1 ~runR:1");
        add("Shoot", "Hip-hop", 140, .7f, "shootA:.5 shootB:.5 shootA:.5 shootB:.5 shootA:.5 shootB:.5 point:1");
        add("Nae Nae", "Hip-hop", 96, .5f, "naenae:1 naenae2:1 naenae:1 naenae2:1 woahHit:1 ~woahHit:1");
        add("Milly Rock", "Hip-hop", 104, .8f, "milly:1 milly2:1 ~milly:1 ~milly2:1");
        add("Cabbage Patch", "Hip-hop", 108, .8f, "cabbA:1 flick:1 ~cabbA:1 roll1:1");

        add("Chicken", "Meme", 130, .6f, "chickA:.5 chickB:.5 chickA:.5 chickB:.5 chickA:.5 chickB:.5 flick:1 clap:1");
        add("Robot", "Meme", 100, 0, "robotA:.25 robotA:.75 robotB:.25 robotB:.75 robotC:.25 robotC:.75 robotB:.25 robotB:.75");
        add("Penguin", "Meme", 134, .3f, "pengR:1 ~pengR:1");
        add("T-Pose Spin", "Meme", 120, 0, "tee:1 tee90:1 tee180:1 tee270:1");
        add("Sprinkler", "Meme", 120, .6f, "sprinkA:.5 sprinkA:.5 sprinkB:2 sprinkA:.5");
        add("Disco Point", "Meme", 112, 1, "disco:1 disco2:1 disco:1 disco2:1 ~disco:1 ~disco2:1 ~disco:1 ~disco2:1");
    }
}
