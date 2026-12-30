package dev.mqsqn.skies;

public final class Catalog {
    /** id = branch in sky.fsh. waves = shows count/thickness sliders. */
    public record Sky(int id, String name, String category, int swatch, boolean waves) {}
    public static final Sky[] SKIES = {
        s(0,"Default Minecraft","Normal",0xFF78A7FF,false), s(1,"Beautiful Sunset","Normal",0xFFFF7A3D,false),
        s(2,"Starry Night","Normal",0xFF152A66,false), s(3,"Cloudy","Normal",0xFF9BB4D4,false),
        s(4,"Thunderstorm","Normal",0xFF3A3F58,false), s(5,"Aurora Borealis","Normal",0xFF2FE6A0,false),
        s(6,"Blood Moon","Normal",0xFF9E1420,false), s(7,"Neon Waves","Neon",0xFF9B30FF,true),
        s(8,"Neon Serpents","Neon",0xFFFF2FB3,true), s(9,"Liquid Neon","Neon",0xFF6A3CFF,true),
        s(10,"Plasma Streams","Neon",0xFFD04BFF,true), s(11,"RGB Waves","Neon",0xFF35D0C0,true),
        s(12,"Fiber Optic","Neon",0xFF2FA8FF,true), s(13,"Electric Flow","Neon",0xFF45C8FF,true),
        s(14,"Synthwave","Neon",0xFFFF4F9A,false), s(15,"Hyperspace","Neon",0xFFB9C8FF,false),
        s(16,"Purple Galaxy","Galaxy",0xFF7B36D9,false), s(17,"Black Hole","Galaxy",0xFFFF9A2E,false),
        s(18,"Cosmic Nebula","Galaxy",0xFFB04AA8,false), s(19,"Meteor Shower","Galaxy",0xFFE08A70,false),
        s(20,"Matrix","Special",0xFF22C455,false), s(21,"Underwater","Special",0xFF0E7896,false),
        s(22,"Neon Waterfall","Neon",0xFF9B30FF,false),
        s(23,"Rainbow Serpents","Neon",0xFF9B30FF,false),
        s(24,"Electric Rainbow","Neon",0xFF9B30FF,false),
        s(25,"Neon Aurora","Neon",0xFF9B30FF,false),
        s(26,"Plasma Tunnel","Neon",0xFF9B30FF,false),
        s(27,"Liquid Chrome","Neon",0xFF9B30FF,false),
        s(28,"Laser Dimension","Neon",0xFF9B30FF,false),
        s(29,"Glowing Infinity","Neon",0xFF9B30FF,false),
        s(30,"RGB Serpents","Neon",0xFF9B30FF,false),
        s(31,"Neon Rain","Neon",0xFF9B30FF,false),
        s(32,"Cyberpunk City","Neon",0xFF9B30FF,false),
        s(33,"Electric Horizon","Neon",0xFF9B30FF,false),
        s(34,"Rainbow Plasma","Neon",0xFF9B30FF,false),
        s(35,"Ultraviolet Waves","Neon",0xFF9B30FF,false),
        s(36,"Neon Lightning","Neon",0xFF9B30FF,false),
        s(37,"Galaxy Collision","Galaxy",0xFF7B36D9,false),
        s(38,"Planetary Rings","Galaxy",0xFF7B36D9,false),
        s(39,"Cosmic Rainbow","Galaxy",0xFF7B36D9,false),
        s(40,"Red Nebula","Galaxy",0xFF7B36D9,false),
        s(41,"Green Nebula","Galaxy",0xFF7B36D9,false),
        s(42,"Blue Supernova","Galaxy",0xFF7B36D9,false),
        s(43,"Purple Supernova","Galaxy",0xFF7B36D9,false),
        s(44,"Starfield Dimension","Galaxy",0xFF7B36D9,false),
        s(45,"Astral Projection","Galaxy",0xFF7B36D9,false),
        s(46,"Cosmic Horizon","Galaxy",0xFF7B36D9,false),
        s(47,"Infinite Universe","Galaxy",0xFF7B36D9,false),
        s(48,"Celestial Explosion","Galaxy",0xFF7B36D9,false),
        s(49,"Angelic Heaven","Special",0xFF0E7896,false),
        s(50,"Dark Heaven","Special",0xFF0E7896,false),
        s(51,"Divine Light","Special",0xFF0E7896,false),
        s(52,"Magical Aurora","Special",0xFF0E7896,false),
        s(53,"Crystal Dimension","Special",0xFF0E7896,false),
        s(54,"Enchanted Night","Special",0xFF0E7896,false),
        s(55,"Rainbow Paradise","Special",0xFF0E7896,false),
        s(56,"Floating Islands","Special",0xFF0E7896,false),
        s(57,"Dragon Galaxy","Special",0xFF0E7896,false),
        s(58,"Eternal Sunset","Special",0xFF0E7896,false),
        s(59,"Mystic Clouds","Special",0xFF0E7896,false),
        s(60,"Fantasy Kingdom","Special",0xFF0E7896,false),
        s(61,"Arctic Lights","Special",0xFF0E7896,false),
        s(62,"Pink Thunderstorm","Special",0xFF0E7896,false),
        s(63,"Ocean Horizon","Special",0xFF0E7896,false)
    };
    private static Sky s(int i, String n, String c, int col, boolean w) { return new Sky(i, n, c, col, w); }

    /** shape: see particle.fsh. motion: 0 drift, 1 fall, 2 rise, 3 streak, 4 orbit, 5 jitter. */
    public record Particle(String name, String category, int shape, int motion, int color, float size, boolean rainbow) {}
    public static final Particle[] PARTICLES = {
        p("Cosmic Dust","Cosmic",0,0,0xB58CFF,.05f), p("Shooting Stars","Cosmic",6,3,0xFFFFFF,.5f),
        p("Falling Stars","Cosmic",1,1,0xFFF2B0,.14f), p("Star Clusters","Cosmic",7,0,0xCFE0FF,.35f),
        p("Mini Galaxies","Cosmic",8,0,0xD19BFF,.4f), p("Supernova Sparks","Cosmic",1,5,0xFFB36B,.18f),
        p("Meteor Trails","Cosmic",6,1,0xFF7A3D,.45f), p("Floating Planets","Cosmic",9,4,0x78C8FF,.3f),
        p("Galaxy Fragments","Cosmic",3,4,0x8F6BFF,.12f), p("Stardust","Cosmic",1,0,0xFFE9C4,.07f),
        p("Magic Sparkles","Magical",1,2,0xFF9BF5,.12f), p("Rainbow Orbs","Magical",0,4,-1,.16f),
        p("Floating Hearts","Magical",4,2,0xFF4F8B,.14f), p("Shimmering Diamonds","Magical",3,0,0x9EF6FF,.12f),
        p("Glowing Runes","Magical",10,2,0xB07CFF,.2f), p("Magical Dust","Magical",0,5,0xE0A8FF,.05f),
        p("Fairy Lights","Magical",0,5,0xFFD27A,.11f), p("Crystal Shards","Magical",11,1,0xA8D8FF,.18f),
        p("Floating Stars","Magical",1,4,0xFFE66B,.17f), p("Magical Rings","Magical",2,2,0x7CFFE0,.2f),
        p("Fireflies","Nature",0,5,0xD8FF4A,.09f), p("Snowfall","Nature",12,1,0xF4FAFF,.07f),
        p("Cherry Blossom Petals","Nature",5,1,0xFFB7D5,.1f), p("Floating Leaves","Nature",5,0,0x6FCF5A,.12f),
        p("Golden Dust","Nature",0,0,0xFFC94A,.05f), p("Floating Embers","Nature",0,2,0xFF6A1F,.06f),
        p("Bubbles","Nature",2,2,0xBDEBFF,.13f), p("Falling Sakura","Nature",13,1,0xFF8FC0,.15f),
        p("Glowing Mushrooms","Nature",14,4,0x55F0C8,.18f), p("Autumn Leaves","Nature",5,1,0xE0762A,.15f),
        p("Digital Particles","Neon",15,2,0x37FF9A,.09f), p("Plasma Sparks","Neon",1,3,0xD04BFF,.2f),
        p("RGB Fragments","Neon",11,5,-1,.12f), p("Neon Dust","Neon",0,0,0xFF2FD0,.06f),
        p("Electric Sparks","Neon",16,5,0x66D9FF,.22f), p("Glitch Particles","Neon",15,5,0xFF3D6E,.16f),
        p("Holographic Shards","Neon",3,4,-1,.17f), p("Laser Fragments","Neon",6,3,0xFF2A4A,.3f),
        p("Energy Orbs","Neon",2,4,0x8A5CFF,.25f), p("Cyber Sparks","Neon",16,2,0x2FFFE6,.15f)
    };
    private static Particle p(String n, String c, int sh, int m, int col, float size) {
        return new Particle(n, c, sh, m, col < 0 ? 0xFFFFFF : col, size, col < 0);
    }
}
