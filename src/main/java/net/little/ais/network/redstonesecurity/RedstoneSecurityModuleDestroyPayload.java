package net.little.ais.network.redstonesecurity;

import net.little.ais.LittleAIs;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RedstoneSecurityModuleDestroyPayload(BlockPos pos) implements CustomPacketPayload {

    public static final Type<RedstoneSecurityModuleDestroyPayload> TYPE = new Type<>(LittleAIs.id("redstonesecuritydestroy"));

    public static final StreamCodec<FriendlyByteBuf, RedstoneSecurityModuleDestroyPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RedstoneSecurityModuleDestroyPayload::pos,
            RedstoneSecurityModuleDestroyPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

}
