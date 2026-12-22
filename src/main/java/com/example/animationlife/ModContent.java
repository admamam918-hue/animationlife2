package com.example.animationlife;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.Map;
import java.util.function.Function;

public class ModContent {
    public static final TagKey<Item> CAN_BREAK_CRYSTAL = TagKey.create(
        Registries.ITEM, id("can_break_crystal")
    );
    public static final TagKey<Item> REPAIRS_CRYSTAL = TagKey.create(
        Registries.ITEM, id("repairs_crystal_armor")
    );
    public static final ResourceKey<EquipmentAsset> CRYSTAL_ASSET = ResourceKey.create(
        EquipmentAssets.ROOT_ID, id("crystal")
    );

    public static final ArmorMaterial CRYSTAL_ARMOR_MATERIAL = new ArmorMaterial(
        38,
        Map.of(
            ArmorType.HELMET, 4,
            ArmorType.CHESTPLATE, 9,
            ArmorType.LEGGINGS, 7,
            ArmorType.BOOTS, 4
        ),
        18,
        SoundEvents.ARMOR_EQUIP_DIAMOND,
        3.0f,
        0.1f,
        REPAIRS_CRYSTAL,
        CRYSTAL_ASSET
    );

    public static final Block CRYSTAL_BLOCK = block(
        "crystal_block",
        Block::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIAMOND)
            .strength(25.0f, 1200.0f)
            .requiresCorrectToolForDrops()
            .lightLevel(s -> 12)
            .sound(SoundType.AMETHYST)
    );

    public static final Item CRYSTAL_SHARD = item("crystal_shard", new Item.Properties());
    public static final Item CRYSTAL_HELMET = armor("crystal_helmet", ArmorType.HELMET);
    public static final Item CRYSTAL_CHESTPLATE = armor("crystal_chestplate", ArmorType.CHESTPLATE);
    public static final Item CRYSTAL_LEGGINGS = armor("crystal_leggings", ArmorType.LEGGINGS);
    public static final Item CRYSTAL_BOOTS = armor("crystal_boots", ArmorType.BOOTS);

    // أسلحة الكريستال المتنوعة لقتل المساعدين و Entity 303
    public static final Item CRYSTAL_SWORD = item("crystal_sword",
        new Item.Properties().sword(ToolMaterial.DIAMOND, 4.0f, -2.2f).fireResistant());
    public static final Item CRYSTAL_AXE = item("crystal_axe",
        new Item.Properties().axe(ToolMaterial.DIAMOND, 6.5f, -3.0f).fireResistant());
    public static final Item CRYSTAL_DAGGER = item("crystal_dagger",
        new Item.Properties().sword(ToolMaterial.DIAMOND, 2.0f, -1.6f).fireResistant());
    public static final Item CRYSTAL_HAMMER = item("crystal_hammer",
        new Item.Properties().axe(ToolMaterial.DIAMOND, 8.5f, -3.3f).fireResistant());

    public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("main"));
    public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
        .icon(() -> new ItemStack(CRYSTAL_SHARD))
        .title(Component.translatable("creativeTab.animationlife"))
        .displayItems((params, output) -> {
            output.accept(CRYSTAL_BLOCK);
            output.accept(CRYSTAL_SHARD);
            output.accept(CRYSTAL_HELMET);
            output.accept(CRYSTAL_CHESTPLATE);
            output.accept(CRYSTAL_LEGGINGS);
            output.accept(CRYSTAL_BOOTS);
            output.accept(CRYSTAL_SWORD);
            output.accept(CRYSTAL_AXE);
            output.accept(CRYSTAL_DAGGER);
            output.accept(CRYSTAL_HAMMER);
        })
        .build();

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(AnimationLife.MOD_ID, name);
    }

    private static Item item(String name, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
    }

    private static Item armor(String name, ArmorType type) {
        return item(name, new Item.Properties().humanoidArmor(CRYSTAL_ARMOR_MATERIAL, type).fireResistant());
    }

    private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(props.setId(blockKey)));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, TAB);
    }
}
