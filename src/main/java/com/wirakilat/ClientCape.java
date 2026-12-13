package com.wirakilat;

import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

// Jubah: guna bentuk elytra dengan tekstur Nexus sendiri
final class ClientCape {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(NexusMod.ID, "textures/entity/nexus_wings.png");

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (String skin : event.getSkins()) {
                LivingEntityRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new Cape(renderer, event.getEntityModels()));
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final class Cape extends ElytraLayer {
        Cape(RenderLayerParent parent, EntityModelSet models) {
            super(parent, models);
        }

        @Override
        public boolean shouldRender(ItemStack stack, LivingEntity entity) {
            return stack.getItem() == NexusMod.CHEST.get();
        }

        @Override
        public ResourceLocation getElytraTexture(ItemStack stack, LivingEntity entity) {
            return TEXTURE;
        }
    }
}
