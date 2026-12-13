package com.wirakilat;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

// Turunkan tetapan grafik yang berat, dan pulihkan bila dimatikan
final class FpsMode {
    private static final List<Runnable> RESTORE = new ArrayList<>();

    static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        boolean turnOn = RESTORE.isEmpty();
        if (turnOn) {
            Options o = mc.options;
            change(o.renderDistance(), 4);
            change(o.simulationDistance(), 5);
            change(o.graphicsMode(), GraphicsStatus.FAST);
            change(o.particles(), ParticleStatus.MINIMAL);
            change(o.cloudStatus(), CloudStatus.OFF);
            change(o.entityShadows(), false);
            change(o.ambientOcclusion(), false);
            change(o.biomeBlendRadius(), 0);
            change(o.entityDistanceScaling(), 0.5);
            change(o.enableVsync(), false);
        } else {
            RESTORE.forEach(Runnable::run);
            RESTORE.clear();
        }
        mc.options.save();
        mc.levelRenderer.allChanged();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(turnOn ? "FPS Mode ON" : "FPS Mode OFF"), true);
        }
    }

    private static <T> void change(OptionInstance<T> option, T value) {
        T old = option.get();
        RESTORE.add(() -> option.set(old));
        option.set(value);
    }
}
