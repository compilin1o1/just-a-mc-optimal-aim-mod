package com.optimalhit.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OptimalHitMod implements ClientModInitializer {

    public static final String MOD_ID = "optimalhit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static boolean isEnabled = true;

    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        LOGGER.info("OptimalHit Mod loaded!");

        // Register toggle keybind (default: H)
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.optimalhit.toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "category.optimalhit"
        ));

        // Listen for key press each tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                isEnabled = !isEnabled;
                if (client.player != null) {
                    client.player.sendMessage(
                        net.minecraft.text.Text.literal(
                            isEnabled ? "§cOptimal Hit §7» §aEnabled" : "§cOptimal Hit §7» §cDisabled"
                        ),
                        true // action bar
                    );
                }
            }
        });

        // Register world render event
        WorldRenderEvents.AFTER_ENTITIES.register(OptimalHitRenderer::onWorldRender);

        LOGGER.info("OptimalHit keybind registered (default: H)");
    }
}
