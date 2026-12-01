package net.little.ais.client.event;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.little.ais.block.ModBlocks;
import net.little.ais.block.RedstoneSecurityModuleBlock;
import net.little.ais.block.entity.RedstoneFunctionConverterBlockEntity;
import net.little.ais.block.entity.RedstoneSecurityBlockEntity;
import net.little.ais.client.gui.screen.RedstoneFunctionConverterScreen;
import net.little.ais.client.gui.screen.RedstoneSecurityModuleScreen;
import net.little.ais.items.ModItems;
import net.little.ais.items.RedstoneSignalConverterDataSheetItem;
import net.little.ais.network.redstonesecurity.RedstoneSecurityModulePredictionResultPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ModEvents {

    public static void initialize() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            ItemStack itemInHand = player.getItemInHand(hand);
            BlockState blockState = level.getBlockState(hitResult.getBlockPos());
            if (blockState.is(ModBlocks.REDSTONE_FUNCTION_CONVERTER_BLOCK)) {
                boolean isCopying = itemInHand.is(ModItems.REDSTONE_SIGNAL_CONVERTER_DATA_SHEET);
                boolean shiftKeyDown = player.isShiftKeyDown();
                if (!level.isClientSide()) {
                    if (isCopying) {
                        BlockEntity entity = level.getBlockEntity(hitResult.getBlockPos());
                        if (!(entity instanceof RedstoneFunctionConverterBlockEntity rE)) return InteractionResult.PASS;
                        if (shiftKeyDown) {
                            player.sendOverlayMessage(Component.literal("Copying data to sheet ..."));
                            RedstoneSignalConverterDataSheetItem.copyDataFrom(itemInHand, rE);
                        }
                        else {
                            player.sendOverlayMessage(Component.literal("Replacing with data from sheet ..."));
                            rE.replaceWith(itemInHand.get(DataComponents.CUSTOM_DATA));
                        }
                        return InteractionResult.SUCCESS;
                    }
                    return InteractionResult.PASS;
                }
                else if (!isCopying && shiftKeyDown) {
                    Minecraft.getInstance().gui.setScreen(
                            new RedstoneFunctionConverterScreen(Component.empty(), (RedstoneFunctionConverterBlockEntity) level.getBlockEntity(hitResult.getBlockPos()))
                    );
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.SUCCESS;
            }
            else if (blockState.is(ModBlocks.REDSTONE_SECURITY_MODULE_BLOCK) && level.isClientSide()) {
                Direction direction = hitResult.getDirection();
                Direction value = blockState.getValue(RedstoneSecurityModuleBlock.FACING);
                if (!itemInHand.isEmpty() || direction != value) return InteractionResult.PASS;
                Minecraft.getInstance().gui.setScreen(
                        new RedstoneSecurityModuleScreen(
                                Component.empty(),
                                (RedstoneSecurityBlockEntity) level.getBlockEntity(hitResult.getBlockPos()),
                                player.getUUID()
                        )
                );
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        ClientPlayNetworking.registerGlobalReceiver(
                RedstoneSecurityModulePredictionResultPayload.TYPE,
                (payload, context) -> {
                    Screen screen = Minecraft.getInstance().gui.screen();
                    if (screen instanceof RedstoneSecurityModuleScreen rsms) {
                        rsms.showPrediction(payload.res());
                    }
                }
        );

    }

}
