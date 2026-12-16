package net.little.ais.network.redstonefunctionconverter;

import net.little.ais.LittleAIs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RedstoneFunctionConverterDestroyPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<RedstoneFunctionConverterDestroyPayload> TYPE = new Type<>(LittleAIs.id("redstoneconverterdestroy"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RedstoneFunctionConverterDestroyPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RedstoneFunctionConverterDestroyPayload::pos,
            RedstoneFunctionConverterDestroyPayload::new
    );

    @Override
    public Type<RedstoneFunctionConverterDestroyPayload> type() {
        return TYPE;
    }

}
