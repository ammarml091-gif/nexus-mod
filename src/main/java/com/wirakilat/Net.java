package com.wirakilat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class Net {
    record SkillPacket(int skill) {}

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NexusMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    static void register() {
        CHANNEL.registerMessage(0, SkillPacket.class,
                (packet, buffer) -> buffer.writeByte(packet.skill()),
                buffer -> new SkillPacket(buffer.readByte()),
                (packet, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer player = context.get().getSender();
                        if (player != null) Skills.use(player, packet.skill());
                    });
                    context.get().setPacketHandled(true);
                });
    }

    static void send(int skill) {
        CHANNEL.sendToServer(new SkillPacket(skill));
    }
}
