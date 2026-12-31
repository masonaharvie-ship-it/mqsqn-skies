package dev.mqsqn.skies;

import java.util.Set;

/** Which block ids belong to which category. Pure Java. */
final class BlockSets {
    static final String[] SPECIFIC = {"spawner", "obsidian", "beacon", "enchanting_table", "end_portal_frame",
        "nether_portal", "crafting_table", "anvil", "tnt", "budding_amethyst"};
    private static final Set<String> VALUABLE = Set.of("diamond_block", "emerald_block", "gold_block", "iron_block",
        "netherite_block", "lapis_block", "ancient_debris", "spawner", "trial_spawner", "vault", "beacon",
        "enchanting_table", "dragon_egg", "budding_amethyst", "raw_gold_block", "raw_iron_block", "raw_copper_block");
    private static final Set<String> CONTAINERS = Set.of("chest", "trapped_chest", "ender_chest", "barrel", "furnace",
        "blast_furnace", "smoker", "hopper", "dropper", "dispenser", "brewing_stand", "crafter", "decorated_pot");

    static boolean ore(String id) { return id.endsWith("_ore") || id.equals("ancient_debris"); }
    static boolean valuable(String id) { return VALUABLE.contains(id); }
    static boolean container(String id) {
        return CONTAINERS.contains(id) || id.endsWith("shulker_box") || id.endsWith("copper_chest");
    }

    /** "Diamond Ore" or "minecraft:diamond_ore" to "diamond_ore". */
    static String id(String typed) {
        return typed.strip().toLowerCase(java.util.Locale.ROOT).replaceFirst("^minecraft:", "").replace(' ', '_');
    }

    /** Colour used by the Automatic mode, or -1 if the block has no signature colour. */
    static int signature(String id) {
        if (id.contains("diamond")) return 0x4DEBFF;
        if (id.contains("emerald")) return 0x3DF07A;
        if (id.contains("redstone")) return 0xFF3B3B;
        if (id.contains("lapis")) return 0x3F6CFF;
        if (id.contains("gold")) return 0xFFD23F;
        if (id.contains("copper")) return 0xFF8A4C;
        if (id.contains("iron")) return 0xF0C8B0;
        if (id.contains("coal")) return 0x9AA0B0;
        if (id.contains("debris") || id.contains("netherite")) return 0xC0705A;
        if (id.contains("amethyst")) return 0xC07AFF;
        if (id.contains("quartz")) return 0xF4EFE8;
        return -1;
    }
}
