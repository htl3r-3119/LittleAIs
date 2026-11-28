package net.little.ais.ai.model;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sun.jna.platform.win32.Variant;
import io.netty.buffer.ByteBuf;
import net.little.ais.ai.math.BatchMatrix;
import net.little.ais.ai.math.Matrix;
import net.little.ais.ai.tensor.Tensor;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DataSet implements Iterable<Map.Entry<DataSet.Input, Integer>> {

    public static final Codec<Input> INPUT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("a").forGetter(Input::a),
            Codec.INT.fieldOf("b").forGetter(Input::b),
            Codec.INT.fieldOf("c").forGetter(Input::c)
            ).apply(instance, Input::new)
    );

    public static final Codec<Pair<Input, Integer>> ENTRY_CODEC = Codec.pair(
            INPUT_CODEC.fieldOf("key").codec(),
            Codec.INT.fieldOf("value").codec()
    );

    public static final Codec<DataSet> CODEC = RecordCodecBuilder.create(
            dataSetInstance -> dataSetInstance.group(
                    ENTRY_CODEC.listOf().fieldOf("data").forGetter(entries -> entries.entries().stream().map(inputIntegerEntry -> Pair.of(inputIntegerEntry.getKey(), inputIntegerEntry.getValue())).toList())
            ).apply(dataSetInstance, pairs -> {
                Map<Input, Integer> collect = pairs.stream().collect(Collectors.toMap(
                        Pair::getFirst,
                        Pair::getSecond
                ));
                return new DataSet(collect);
            })
    );

    private Map<Input, Integer> table() {
        return this.TABLE;
    }

    private static StreamCodec<ByteBuf, List<Integer>> LIST_CODEC = ByteBufCodecs.VAR_INT.apply(
            ByteBufCodecs.list()
    );

    public static StreamCodec<ByteBuf, DataSet> STREAM_CODEC = StreamCodec.of(
            (output, value) -> {
                List<Integer> list = value.TABLE.entrySet().stream().map(e -> List.of(e.getKey().a, e.getKey().b, e.getKey().c, e.getValue())).flatMap(List::stream).toList();
                LIST_CODEC.encode(output, list);
            },
            input -> {
                List<Integer> decode = LIST_CODEC.decode(input);
                int keys = decode.size()/4;
                List<int[]> groups = new ArrayList<>();
                for (int i = 0; i < keys; i++) {
                    int[] arr = new int[4];
                    int off = i*4;
                    arr[0] = decode.get(off);
                    arr[1] = decode.get(off+1);
                    arr[2] = decode.get(off+2);
                    arr[3] = decode.get(off+3);
                    groups.add(arr);
                }
                Map<Input, Integer> entries = groups.stream().collect(Collectors.toMap(
                        ints -> new Input(ints[0], ints[1], ints[2]),
                        ints -> ints[3]
                ));
                return new DataSet(entries);
            }
    );

    @Override
    public Iterator<Map.Entry<Input, Integer>> iterator() {
        return DataSet.this.TABLE.entrySet().iterator();
    }

    public Set<Map.Entry<Input, Integer>> entries() {
        return this.TABLE.entrySet();
    }

    public void clear() {
        this.TABLE.clear();
    }

    public void fill(DataSet entries) {
        this.TABLE.putAll(entries.TABLE);
    }

    public static record Input(int a, int b, int c) {}

    HashMap<Input, Integer> TABLE;

    public DataSet() {
        this.TABLE = new HashMap<>();
    }

    private DataSet(Map<Input, Integer> entries) {
        this.TABLE = new HashMap<>(entries);
    }

    public Set<Input> keys() {
        return this.TABLE.keySet();
    }

    public void add(int a, int b, int c, int t) {
        TABLE.put(new Input(a,b,c), t);
    }

    public void remove(int a, int b, int c) {
        this.TABLE.remove(new Input(a,b,c));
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
            Integer value = entry.getValue();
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
