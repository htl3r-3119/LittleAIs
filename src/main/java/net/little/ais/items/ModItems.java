package net.little.ais.items;

import net.little.ais.LittleAIs;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import java.util.function.Function;

public class ModItems {

    public static final Item REDSTONE_SIGNAL_CONVERTER_DATA_SHEET = register(create("redstone_signal_converter_data_sheet"), RedstoneSignalConverterDataSheetItem::new, new Item.Properties().stacksTo(1).useItemDescriptionPrefix());

    public static void initialize() {
        LittleAIs.LOGGER.info("Initializing Items");
    }

    public static ResourceKey<Item> create(String name) {
        // Create the item key.
        return ResourceKey.create(Registries.ITEM, LittleAIs.id(name));
    }

    public static Item register(ResourceKey<Item> itemKey, Function<Item.Properties, Item> itemFactory, Item.Properties settings) {
        // Create the item instance.
        Item item = itemFactory.apply(settings.setId(itemKey));

        // Register the item.
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);

        return item;
    }

}
