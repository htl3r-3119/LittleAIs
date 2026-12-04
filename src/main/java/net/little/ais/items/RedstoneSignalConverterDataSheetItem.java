package net.little.ais.items;

import net.little.ais.block.ModBlocks;
import net.little.ais.block.entity.RedstoneFunctionConverterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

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
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return level.getBlockState(context.getClickedPos()).is(ModBlocks.REDSTONE_FUNCTION_CONVERTER_BLOCK) ? InteractionResult.SUCCESS : super.useOn(context);
        }
        BlockPos clickedPos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockEntity entity = level.getBlockEntity(clickedPos);
        if (!(entity instanceof RedstoneFunctionConverterBlockEntity rE)) return InteractionResult.PASS;
        ItemStack itemInHand = context.getItemInHand();
        if (player == null) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) {
            player.sendOverlayMessage(Component.literal("Copying data to sheet ..."));
            RedstoneSignalConverterDataSheetItem.copyDataFrom(itemInHand, rE);
        }
        else {
            player.sendOverlayMessage(Component.literal("Replacing with data from sheet ..."));
            rE.replaceWith(itemInHand.get(DataComponents.CUSTOM_DATA));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public int getDefaultMaxStackSize() {
        return 1;
    }

}
