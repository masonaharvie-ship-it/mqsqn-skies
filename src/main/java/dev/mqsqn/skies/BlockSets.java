package dev.mqsqn.skies;

/** Signature colours for the overlay's Automatic mode. Pure Java. */
final class BlockSets {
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
