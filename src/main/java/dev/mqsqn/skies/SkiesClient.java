package dev.mqsqn.skies;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SkiesClient implements ClientModInitializer {
    // unbound by default, set them under Controls
    private static KeyMapping media(String name, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mqsqnskies." + name,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
    }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mqsqnskies", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mqsqnskies.open",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        KeyMapping play = media("play", cat), next = media("next", cat), prev = media("previous", cat);
        Emotes.init(cat);
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("mqsqnskies", "shader_depth"), (g, delta) -> Fx.hud(g));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mqsqnskies", "target_block"), (g, delta) -> BlockOverlay.hud(g));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mqsqnskies", "now_playing"), (g, delta) -> NowPlaying.hud(g));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Media.setRunning(Config.get.card.enabled || Config.get.lyrics.enabled && !Config.get.lyrics.sample);
            Emotes.tick();
            while (play.consumeClick()) Media.command("play");
            while (next.consumeClick()) Media.command("next");
            while (prev.consumeClick()) Media.command("prev");
            while (open.consumeClick()) if (mc.screen == null) mc.setScreen(new SkiesScreen());
        });
        Ui.init();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) Alerts.chat(message.getString()); });
        WorldRenderEvents.BEFORE_ENTITIES.register(Renderer::render);
    }
}
