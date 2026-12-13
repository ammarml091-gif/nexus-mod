package com.wirakilat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Map;

@Mod(NexusMod.ID)
public class NexusMod {
    public static final String ID = "wirakilat";
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    static final ArmorMaterial MATERIAL = new ArmorMaterial(33,
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3),
            15, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0F, 0.1F, ItemTags.REPAIRS_DIAMOND_ARMOR,
            ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath(ID, "wira")));

    // Helmet tanpa asset id supaya model 3D bertanduk dipaparkan atas kepala
    static final RegistryObject<Item> HELM = ITEMS.register("helm", () -> new Item(
            MATERIAL.humanoidProperties(new Item.Properties().setId(ITEMS.key("helm")), ArmorType.HELMET)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build())));
    static final RegistryObject<Item> CHEST = armor("baju", ArmorType.CHESTPLATE);
    static final RegistryObject<Item> LEGS = armor("seluar", ArmorType.LEGGINGS);
    static final RegistryObject<Item> BOOTS = armor("but", ArmorType.BOOTS);
    static final RegistryObject<Item> BLADE = ITEMS.register("blade", () ->
            new SwordItem(ToolMaterial.NETHERITE, 5.0F, -2.2F, new Item.Properties().setId(ITEMS.key("blade"))));

    public NexusMod(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::addCreative);
        Net.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientKeys.register(bus);
        }
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(HELM.get());
            event.accept(CHEST.get());
            event.accept(LEGS.get());
            event.accept(BOOTS.get());
            event.accept(BLADE.get());
        }
    }

    static boolean fullSet(Player p) {
        return p.getItemBySlot(EquipmentSlot.HEAD).getItem() == HELM.get()
                && p.getItemBySlot(EquipmentSlot.CHEST).getItem() == CHEST.get()
                && p.getItemBySlot(EquipmentSlot.LEGS).getItem() == LEGS.get()
                && p.getItemBySlot(EquipmentSlot.FEET).getItem() == BOOTS.get();
    }

    private static RegistryObject<Item> armor(String name, ArmorType type) {
        return ITEMS.register(name, () -> {
            Item.Properties props = new Item.Properties().setId(ITEMS.key(name));
            if (type == ArmorType.CHESTPLATE) props.component(DataComponents.GLIDER, Unit.INSTANCE);
            return new SuitItem(type, props);
        });
    }

    static class SuitItem extends ArmorItem {
        SuitItem(ArmorType type, Item.Properties properties) {
            super(MATERIAL, type, properties);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            if (level.isClientSide || !(entity instanceof Player p) || entity.tickCount % 20 != 0) return;
            if (p.getItemBySlot(EquipmentSlot.CHEST) != stack || !fullSet(p)) return;
            if (!p.hasEffect(MobEffects.NIGHT_VISION)) {
                p.displayClientMessage(Component.literal("I will protect what remains..."), true);
            }
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, true, false));
        }
    }
}
