package net.little.ais.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class StreamCodecs {

    public static final StreamCodec<FriendlyByteBuf, float[]> DATA_CODEC = StreamCodec.of(
            (output, value) -> {
                int[] converted = new int[value.length];
                for (int i = 0; i < value.length; i++) {
                    converted[i] = Float.floatToIntBits(value[i]);
                }
                output.writeVarIntArray(converted);
            },
            input -> {
                int[] ints = input.readVarIntArray();
                float[] arr = new float[ints.length];
                for (int i = 0; i < ints.length; i++) {
                    arr[i] = Float.intBitsToFloat(ints[i]);
                }
                return arr;
            }
    );

}
