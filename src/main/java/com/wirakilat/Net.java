package com.wirakilat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class Net {
    record SkillPacket(int skill) {}

    // Kesan visual: jenis, titik mula, titik akhir, entiti yang diikuti, tempoh (tick)
    record FxPacket(int type, Vec3 from, Vec3 to, int entity, int life) {}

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

    static void registerFx() {
        CHANNEL.registerMessage(1, FxPacket.class,
                (fx, buffer) -> {
                    buffer.writeByte(fx.type());
                    for (Vec3 v : new Vec3[] {fx.from(), fx.to()}) {
                        buffer.writeDouble(v.x);
                        buffer.writeDouble(v.y);
                        buffer.writeDouble(v.z);
                    }
                    buffer.writeInt(fx.entity());
                    buffer.writeShort(fx.life());
                },
                buffer -> new FxPacket(buffer.readByte(),
                        new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                        new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                        buffer.readInt(), buffer.readShort()),
                (fx, context) -> {
                    context.get().enqueueWork(() ->
                            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.add(fx)));
                    context.get().setPacketHandled(true);
                });
    }

    static void fx(ServerPlayer player, FxPacket packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet);
    }

    static void send(int skill) {
        CHANNEL.sendToServer(new SkillPacket(skill));
    }
}
