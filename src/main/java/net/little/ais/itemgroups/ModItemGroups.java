package net.little.ais.itemgroups;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.little.ais.LittleAIs;
import net.little.ais.block.ModBlocks;
import net.little.ais.items.ModItems;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ModItemGroups {

    public static ResourceKey<CreativeModeTab> CREATIVE_TAB_KEY = create("little-ais");

    public static ResourceKey<CreativeModeTab> create(String name) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, LittleAIs.id(name));
    }

    public static final CreativeModeTab CREATIVE_TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.REDSTONE_SIGNAL_CONVERTER_DATA_SHEET))
            .title(Component.translatable("creativeTab.little.ais"))
            .displayItems((parameters, output) -> {
                output.accept(ModBlocks.REDSTONE_FUNCTION_CONVERTER_BLOCK.asItem());
                output.accept(ModBlocks.REDSTONE_SECURITY_MODULE_BLOCK.asItem());
                output.accept(ModItems.REDSTONE_SIGNAL_CONVERTER_DATA_SHEET);
            })
            .build();

    public static void initialize() {
        LittleAIs.LOGGER.info("Initializing Item Groups");

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB_KEY, CREATIVE_TAB);
    }

}
