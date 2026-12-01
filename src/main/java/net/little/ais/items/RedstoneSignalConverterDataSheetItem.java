package net.little.ais.items;

import net.little.ais.block.entity.RedstoneFunctionConverterBlockEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class RedstoneSignalConverterDataSheetItem extends Item {

    public RedstoneSignalConverterDataSheetItem(Properties properties) {
        super(properties);
    }

    public static void copyDataFrom(ItemStack itemStack, RedstoneFunctionConverterBlockEntity entity) {
        CompoundTag compoundTag = new CompoundTag();
        entity.copyDataForSheet(compoundTag);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(
                compoundTag
        ));
    }

    @Override
    public int getDefaultMaxStackSize() {
        return 1;
    }

}
