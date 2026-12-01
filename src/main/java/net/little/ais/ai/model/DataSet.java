package net.little.ais.ai.model;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.little.ais.ai.math.BatchMatrix;
import net.little.ais.ai.tensor.Tensor;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.*;
import java.util.stream.Collectors;

public class DataSet implements Iterable<Map.Entry<DataSet.Input, Byte>> {

    public static final Codec<Input> INPUT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BYTE.fieldOf("a").forGetter(Input::a),
            Codec.BYTE.fieldOf("b").forGetter(Input::b),
            Codec.BYTE.fieldOf("c").forGetter(Input::c)
            ).apply(instance, Input::new)
    );

    public static final Codec<Pair<Input, Byte>> ENTRY_CODEC = Codec.pair(
            INPUT_CODEC.fieldOf("key").codec(),
            Codec.BYTE.fieldOf("value").codec()
    );

    public static final Codec<DataSet> CODEC = RecordCodecBuilder.create(
            dataSetInstance -> dataSetInstance.group(
                    ENTRY_CODEC.listOf().fieldOf("data").forGetter(entries -> entries.entries().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList())
            ).apply(dataSetInstance, pairs -> {
                Map<Input, Byte> collect = pairs.stream().collect(Collectors.toMap(
                        Pair::getFirst,
                        Pair::getSecond
                ));
                return new DataSet(collect);
            })
    );

    private Map<Input, Byte> table() {
        return this.TABLE;
    }

    private static StreamCodec<ByteBuf, List<Byte>> LIST_CODEC = ByteBufCodecs.BYTE.apply(
            ByteBufCodecs.list()
    );

    public static StreamCodec<ByteBuf, DataSet> STREAM_CODEC = StreamCodec.of(
            (output, value) -> {
                List<Byte> list = value.TABLE.entrySet().stream().map(e -> List.of(e.getKey().a, e.getKey().b, e.getKey().c, e.getValue())).flatMap(List::stream).toList();
                LIST_CODEC.encode(output, list);
            },
            input -> {
                List<Byte> decode = LIST_CODEC.decode(input);
                int keys = decode.size()/4;
                List<byte[]> groups = new ArrayList<>();
                for (int i = 0; i < keys; i++) {
                    byte[] arr = new byte[4];
                    int off = i*4;
                    arr[0] = decode.get(off);
                    arr[1] = decode.get(off+1);
                    arr[2] = decode.get(off+2);
                    arr[3] = decode.get(off+3);
                    groups.add(arr);
                }
                Map<Input, Byte> entries = groups.stream().collect(Collectors.toMap(
                        bytes -> new Input(bytes[0], bytes[1], bytes[2]),
                        ints -> ints[3]
                ));
                return new DataSet(entries);
            }
    );

    @Override
    public Iterator<Map.Entry<Input, Byte>> iterator() {
        return DataSet.this.TABLE.entrySet().iterator();
    }

    public Set<Map.Entry<Input, Byte>> entries() {
        return this.TABLE.entrySet();
    }

    public void clear() {
        this.TABLE.clear();
    }

    public void fill(DataSet entries) {
        this.TABLE.putAll(entries.TABLE);
    }

    public static record Input(byte a, byte b, byte c) {}

    HashMap<Input, Byte> TABLE;

    public DataSet() {
        this.TABLE = new HashMap<>();
    }

    private DataSet(Map<Input, Byte> entries) {
        this.TABLE = new HashMap<>(entries);
    }

    public Set<Input> keys() {
        return this.TABLE.keySet();
    }

    public void add(int a, int b, int c, int t) {
        TABLE.put(new Input((byte) (a&255), (byte) (b&255), (byte) (c&255)), (byte) (t&255));
    }

    public void remove(int a, int b, int c) {
        this.TABLE.remove(new Input((byte) (a&255), (byte) (b&255), (byte) (c&255)));
    }

    public boolean isEmpty() {
        return this.TABLE.isEmpty();
    }

    public Tensor[][] getTrainingData() {
        int size = this.TABLE.size();
        int batches = (int) Math.ceil((double) size / RedstoneConverterModel.BATCH_SIZE);
        Tensor[][] data = new Tensor[batches][2];
        int batch = 0;
        int idx = 0;
        for (int i = 0; i < data.length; i++) {
            int batchSize = RedstoneConverterModel.BATCH_SIZE;
            if (data.length-1 == i) {
                int rest = size % batchSize;
                if (rest != 0) {
                    batchSize = rest;
                }
            }
            data[i][0] = new Tensor(new BatchMatrix(batchSize, 1, 48));
            data[i][1] = new Tensor(new BatchMatrix(batchSize, 1, 16));
        }
        for (var entry : this.TABLE.entrySet()) {
            Input key = entry.getKey();
            Byte value = entry.getValue();
            BatchMatrix input = (BatchMatrix) data[batch][0].MATRIX;
            BatchMatrix target = (BatchMatrix) data[batch][1].MATRIX;
            input.set(idx, 0, key.a(), 1);
            input.set(idx, 0, key.b()+16, 1);
            input.set(idx, 0, key.c()+32, 1);
            target.set(idx,0,value,1);
            if (++idx%input.b()==0) {
                batch++;
                idx = 0;
            }
        }
        return data;
    }

    @Override
    public String toString() {
        return this.TABLE.toString();
    }
}
