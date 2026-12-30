package dev.mqsqn.skies;

import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

/** Built-in sounds plus any .ogg in config/mqsqnskies-sounds. */
final class Sounds {
    static final String[] BUILT_IN = {"cash_register", "coin_drop", "xp", "level_up", "digital_chime", "magical_bell",
        "piano", "anime", "retro_arcade", "jackpot", "diamond", "glass_ping", "deep_bass", "soft_pop", "epic", "legendary"};
    static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("mqsqnskies-sounds");
    private static final List<String> all = new ArrayList<>();
    private static int source, buffer;

    static List<String> list() {
        if (all.isEmpty()) refresh();
        return all;
    }

    static void refresh() {
        all.clear();
        all.addAll(List.of(BUILT_IN));
        try {
            Files.createDirectories(FOLDER);
            try (var files = Files.list(FOLDER)) {
                files.map(p -> p.getFileName().toString()).filter(n -> n.toLowerCase().endsWith(".ogg")).sorted().forEach(all::add);
            }
        } catch (Exception e) { System.err.println("[mqsqnskies] sounds: " + e); }
    }

    static String next(String current, int step) {
        List<String> l = list();
        return l.get(Math.floorMod(l.indexOf(current) + step, l.size()));
    }

    static void play(String name, float volume, float pitch) {
        if (name.toLowerCase().endsWith(".ogg")) { custom(name, volume, pitch); return; }
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("mqsqnskies", name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }

    private static void custom(String name, float volume, float pitch) {
        if (source != 0) { AL10.alSourceStop(source); AL10.alDeleteSources(source); AL10.alDeleteBuffers(buffer); source = 0; }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
            ShortBuffer pcm = STBVorbis.stb_vorbis_decode_filename(FOLDER.resolve(name).toString(), channels, rate);
            if (pcm == null) { System.err.println("[mqsqnskies] cannot read " + name); return; }
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, channels.get(0) == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pcm, rate.get(0));
            LibCStdlib.free(pcm);
            source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcef(source, AL10.AL_GAIN, volume);
            AL10.alSourcef(source, AL10.AL_PITCH, pitch);
            AL10.alSourcePlay(source);
        }
    }
}
