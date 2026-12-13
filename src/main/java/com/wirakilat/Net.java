package com.wirakilat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class Net {
    record SkillPacket(int skill) {}

    private static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(NexusMod.ID, "main"))
            .simpleChannel();

    static void register() {
        CHANNEL.messageBuilder(SkillPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet, buffer) -> buffer.writeByte(packet.skill()))
                .decoder(buffer -> new SkillPacket(buffer.readByte()))
                .consumerMainThread((packet, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) Skills.use(player, packet.skill());
                })
                .add();
    }

    static void send(int skill) {
        CHANNEL.send(new SkillPacket(skill), PacketDistributor.SERVER.noArg());
    }
}
