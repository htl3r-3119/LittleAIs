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
import net.little.ais.network.redstonesecurity.RedstoneSecurityModuleDestroyPayload;
import net.little.ais.network.redstonefunctionconverter.RedstoneFunctionConverterDestroyPayload;
import net.little.ais.network.redstonesecurity.RedstoneSecurityModulePredictionResultPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class ModEvents {

    public static void initialize() {
        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            ItemStack itemInHand = player.getItemInHand(hand);
            BlockState blockState = level.getBlockState(hitResult.getBlockPos());
            if (blockState.is(ModBlocks.REDSTONE_FUNCTION_CONVERTER_BLOCK)) {
                boolean isCopying = player.getMainHandItem().is(ModItems.REDSTONE_SIGNAL_CONVERTER_DATA_SHEET) || player.getOffhandItem().is(ModItems.REDSTONE_SIGNAL_CONVERTER_DATA_SHEET);
                boolean shiftKeyDown = player.isShiftKeyDown();
                if (isCopying) {
                    return InteractionResult.PASS;
                }
                else if (shiftKeyDown) {
                    if (!level.isClientSide()) return InteractionResult.CONSUME;
                    Minecraft.getInstance().gui.setScreen(
                            new RedstoneFunctionConverterScreen(Component.empty(), (RedstoneFunctionConverterBlockEntity) level.getBlockEntity(hitResult.getBlockPos()))
                    );
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }
            else if (blockState.is(ModBlocks.REDSTONE_SECURITY_MODULE_BLOCK) && level.isClientSide()) {
                Direction direction = hitResult.getDirection();
                Direction value = blockState.getValue(RedstoneSecurityModuleBlock.FACING);
                if (!itemInHand.isEmpty() || direction != value || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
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

        ClientPlayNetworking.registerGlobalReceiver(
                RedstoneSecurityModuleDestroyPayload.TYPE,
                (redstoneSecurityModuleDestroyPayload, context) -> {
                    Screen screen = Minecraft.getInstance().gui.screen();
                    if (screen instanceof RedstoneSecurityModuleScreen rsms) {
                        rsms.close(redstoneSecurityModuleDestroyPayload.pos());
                    }
                }
        );

        ClientPlayNetworking.registerGlobalReceiver(
                RedstoneFunctionConverterDestroyPayload.TYPE,
                (redstoneFunctionConverterDestroyPayload, context) -> {
                    Screen screen = Minecraft.getInstance().gui.screen();
                    if (screen instanceof RedstoneFunctionConverterScreen rcs) {
                        rcs.close(redstoneFunctionConverterDestroyPayload.pos());
                    }
                }
        );

    }

}
