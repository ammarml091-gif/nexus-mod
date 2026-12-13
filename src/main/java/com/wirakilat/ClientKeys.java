package com.wirakilat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import org.lwjgl.glfw.GLFW;

final class ClientKeys {
    // Urutan sama dengan nombor skill dalam Skills.java
    private static final KeyMapping[] KEYS = {
            key("cannon", GLFW.GLFW_KEY_R),
            key("slash", GLFW.GLFW_KEY_G),
            key("vortex", GLFW.GLFW_KEY_V),
            key("blink", GLFW.GLFW_KEY_B),
            key("thunder", GLFW.GLFW_KEY_Z),
            key("guard", GLFW.GLFW_KEY_H),
            key("gravity", GLFW.GLFW_KEY_J)
    };

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.wirakilat." + name, InputConstants.Type.KEYSYM, code, "key.categories.wirakilat");
    }

    private static final KeyMapping FPS_KEY = key("fps", GLFW.GLFW_KEY_K);

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            for (KeyMapping key : KEYS) event.register(key);
            event.register(FPS_KEY);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            while (FPS_KEY.consumeClick()) FpsMode.toggle();
            for (int i = 0; i < KEYS.length; i++) {
                while (KEYS[i].consumeClick()) Net.send(i);
            }
        });
    }
}
