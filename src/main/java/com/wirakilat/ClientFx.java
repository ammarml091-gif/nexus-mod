package com.wirakilat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

// Kesan skill buatan sendiri: hanya beberapa jalur cahaya, tiada particle
final class ClientFx {
    private record Active(Net.FxPacket fx, long start) {}

    private static final List<Active> ACTIVE = new ArrayList<>();
    private static long ticks;

    static void add(Net.FxPacket fx) {
        if (ACTIVE.size() >= 12) ACTIVE.remove(0);
        ACTIVE.add(new Active(fx, ticks));
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
            ticks++;
            if (Minecraft.getInstance().level == null) ACTIVE.clear();
            ACTIVE.removeIf(a -> ticks - a.start() >= a.fx().life());
        });
        MinecraftForge.EVENT_BUS.addListener(ClientFx::render);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());

        event.getPoseStack().pushPose();
        event.getPoseStack().translate(-cam.x, -cam.y, -cam.z);
        Pen pen = new Pen(out, event.getPoseStack().last().pose(), cam);
        for (Active a : ACTIVE) {
            float age = ticks - a.start() + event.getPartialTick();
            float fade = Math.max(0.0F, 1.0F - age / a.fx().life());
            draw(pen, a, age, fade, event.getPartialTick());
        }
        event.getPoseStack().popPose();
        buffers.endBatch(RenderType.lightning());
    }

    private static void draw(Pen pen, Active a, float age, float fade, float partial) {
        Net.FxPacket fx = a.fx();
        Vec3 from = fx.from();
        Vec3 to = fx.to();
        switch (fx.type()) {
            case 0 -> pen.glow(from, to, 0.14, fade);
            case 1 -> {
                // "to" ialah arah pandangan
                Vec3 side = new Vec3(-to.z, 0, to.x).normalize();
                double reach = 2 + age * 0.9;
                Vec3 last = null;
                for (int i = -5; i <= 5; i++) {
                    double w = i * 0.5;
                    Vec3 at = from.add(to.scale(reach - w * w * 0.2)).add(side.scale(w));
                    if (last != null) pen.glow(last, at, 0.12, fade);
                    last = at;
                }
            }
            case 2 -> {
                for (int ring = 0; ring < 3; ring++) {
                    double radius = (3.5 - ring) * Math.max(0.15, fade);
                    pen.ring(from.add(0, (ring - 1) * 0.5, 0), radius, age * 0.3 * (ring + 1), 0.07, fade);
                }
            }
            case 3 -> {
                pen.glow(from, from.add(0, 2, 0), 0.4 * fade, fade);
                pen.glow(to, to.add(0, 2, 0), 0.4 * fade, fade);
                pen.glow(from.add(0, 1, 0), to.add(0, 1, 0), 0.05, fade);
            }
            case 4 -> {
                // benih tetap supaya bentuk petir tidak berubah setiap frame
                RandomSource random = RandomSource.create(a.start() * 31 + (long) to.x);
                Vec3 last = from;
                for (int i = 1; i <= 10; i++) {
                    double jitter = i == 10 ? 0 : 1.2;
                    Vec3 next = from.lerp(to, i / 10.0).add(
                            (random.nextDouble() - 0.5) * jitter, 0, (random.nextDouble() - 0.5) * jitter);
                    pen.glow(last, next, 0.18, fade);
                    last = next;
                }
                pen.ring(to.add(0, 0.1, 0), 0.5 + age * 0.3, 0, 0.08, fade);
            }
            case 5, 6 -> {
                Entity entity = Minecraft.getInstance().level.getEntity(fx.entity());
                Vec3 base = entity == null ? from : entity.getPosition(partial);
                if (fx.type() == 5) {
                    for (int i = 0; i < 3; i++) {
                        pen.ring(base.add(0, 0.3 + i * 0.7, 0), 1.1, age * 0.15 * (i % 2 == 0 ? 1 : -1), 0.05, 0.8F);
                    }
                } else {
                    pen.ring(base.add(0, 0.1, 0), age * 0.5, 0, 0.15, fade);
                }
            }
            default -> {
            }
        }
    }

    private record Pen(VertexConsumer out, Matrix4f matrix, Vec3 cam) {
        // Lapisan luar ungu dan teras putih keunguan
        void glow(Vec3 a, Vec3 b, double width, float alpha) {
            strip(a, b, width, 0.55F, 0.18F, 1.0F, 0.6F * alpha);
            strip(a, b, width * 0.35, 0.92F, 0.82F, 1.0F, alpha);
        }

        void ring(Vec3 centre, double radius, double turn, double width, float alpha) {
            Vec3 last = null;
            for (int i = 0; i <= 14; i++) {
                double angle = turn + i * Math.PI / 8;
                Vec3 at = centre.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
                if (last != null) glow(last, at, width, alpha);
                last = at;
            }
        }

        private void strip(Vec3 a, Vec3 b, double width, float r, float g, float bl, float alpha) {
            Vec3 side = b.subtract(a).cross(cam.subtract(a)).normalize().scale(width);
            Vec3 p1 = a.add(side);
            Vec3 p2 = a.subtract(side);
            Vec3 p3 = b.subtract(side);
            Vec3 p4 = b.add(side);
            // dua arah supaya nampak dari mana-mana sudut
            for (Vec3 v : new Vec3[] {p1, p2, p3, p4, p4, p3, p2, p1}) {
                out.vertex(matrix, (float) v.x, (float) v.y, (float) v.z).color(r, g, bl, alpha).endVertex();
            }
        }
    }
}
