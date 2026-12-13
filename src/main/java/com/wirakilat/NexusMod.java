package com.wirakilat;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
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

import java.util.UUID;

@Mod(NexusMod.ID)
public class NexusMod {
    public static final String ID = "wirakilat";
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 500; }
        @Override public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 3;
                case CHESTPLATE -> 8;
                case LEGGINGS -> 6;
                case BOOTS -> 3;
            };
        }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.DIAMOND); }
        @Override public String getName() { return ID + ":wira"; }
        @Override public float getToughness() { return 2.0F; }
        @Override public float getKnockbackResistance() { return 0.1F; }
    };

    static final RegistryObject<Item> HELM = ITEMS.register("helm", () -> new HelmItem(new Item.Properties().stacksTo(1)));
    static final RegistryObject<Item> CHEST = ITEMS.register("baju", () -> new SuitItem(ArmorItem.Type.CHESTPLATE));
    static final RegistryObject<Item> LEGS = ITEMS.register("seluar", () -> new SuitItem(ArmorItem.Type.LEGGINGS));
    static final RegistryObject<Item> BOOTS = ITEMS.register("but", () -> new SuitItem(ArmorItem.Type.BOOTS));
    static final RegistryObject<Item> BLADE = ITEMS.register("blade",
            () -> new SwordItem(Tiers.NETHERITE, 5, -2.2F, new Item.Properties()));

    public NexusMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::addCreative);
        Net.register();
        Net.registerFx();
        Skills.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientKeys.register(bus);
            ClientCape.register(bus);
            ClientFx.register();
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

    // Bukan ArmorItem supaya model 3D bertanduk dipaparkan atas kepala
    static class HelmItem extends Item implements Equipable {
        private final Multimap<Attribute, AttributeModifier> attributes = ImmutableMultimap.of(
                Attributes.ARMOR, new AttributeModifier(
                        UUID.fromString("7f1d2c4a-9b3e-4f6a-8c21-5d0a3e9b1c77"),
                        "Nexus helmet armor", 3, AttributeModifier.Operation.ADDITION));

        HelmItem(Item.Properties properties) {
            super(properties);
        }

        @Override
        public EquipmentSlot getEquipmentSlot() {
            return EquipmentSlot.HEAD;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.HEAD ? attributes : super.getDefaultAttributeModifiers(slot);
        }
    }

    static class SuitItem extends ArmorItem {
        SuitItem(ArmorItem.Type type) {
            super(MATERIAL, type, new Item.Properties());
        }

        @Override
        public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
            return getType() == ArmorItem.Type.CHESTPLATE;
        }

        @Override
        public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
            return getType() == ArmorItem.Type.CHESTPLATE;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
            if (getType() != ArmorItem.Type.BOOTS || slot != EquipmentSlot.FEET) return base;
            return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(base)
                    .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(
                            UUID.fromString("2b8e6d10-4c57-4a39-9f0e-6a1d7c3b5e42"),
                            "Nexus boots speed", 0.25, AttributeModifier.Operation.MULTIPLY_TOTAL))
                    .build();
        }
    }
}
