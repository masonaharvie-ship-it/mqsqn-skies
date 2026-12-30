package dev.mqsqn.skies;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class SkiesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mqsqnskies", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mqsqnskies.open",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) if (mc.screen == null) mc.setScreen(new SkiesScreen());
        });
        Ui.init();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) Alerts.chat(message.getString()); });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mqsqnskies", "payment"), (g, delta) -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (!(mc.screen instanceof SkiesScreen)) Alerts.draw(g, g.guiWidth(), g.guiHeight());
        });
        WorldRenderEvents.BEFORE_ENTITIES.register(Renderer::render);
    }
}
