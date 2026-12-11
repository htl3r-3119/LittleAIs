package net.little.ais.block.entity;

import net.little.ais.LittleAIs;
import net.little.ais.ai.math.Matrix;
import net.little.ais.ai.model.DataSet;
import net.little.ais.ai.model.RedstoneConverterModel;
import net.little.ais.ai.tensor.Tensor;
import net.little.ais.block.ModBlocks;
import net.little.ais.block.RedstoneFunctionConverterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class RedstoneFunctionConverterBlockEntity extends BlockEntity {

    private static final int MAX_TRAINING_TIME = 20*30; // 20 ticks * 30 => 30 seconds of training

    private byte signal = 0;
    private final RedstoneConverterModel MODEL;
    private byte left = -1, down = -1, right = -1;
    private int ticksTraining = 0;
    private int delay = 0;
    private static int DELAY = 4;

    public RedstoneFunctionConverterBlockEntity(BlockPos worldPosition, BlockState blockState) {
        super(ModBlockEntities.REDSTONE_FUNCTION_CONVERTER_BLOCK_ENTITY_BLOCK_ENTITY_TYPE, worldPosition, blockState);
        this.MODEL = new RedstoneConverterModel();
        this.MODEL.dataSet.add(0,0,0,0);
    }

    public DataSet getData() {
        return this.MODEL.dataSet;
    }

    public static void tick(Level level, BlockPos blockPos, BlockState blockState, RedstoneFunctionConverterBlockEntity eR) {
        if (level.isClientSide()) return;
        if (blockState.getValue(RedstoneFunctionConverterBlock.IS_TRAINING)) {
            double train = eR.MODEL.train();
            eR.ticksTraining = eR.ticksTraining + 1;
            if (eR.ticksTraining >= MAX_TRAINING_TIME) {
                eR.ticksTraining = 0;
                level.setBlock(blockPos, blockState.setValue(RedstoneFunctionConverterBlock.IS_TRAINING, false), Block.UPDATE_ALL);
            }
        }
        if (eR.delay++ >= DELAY) {
            RedstoneFunctionConverterBlock block = (RedstoneFunctionConverterBlock) ModBlocks.REDSTONE_FUNCTION_CONVERTER_BLOCK;
            eR.updateInputs(
                    block.readSignalFromLeft(level, blockPos, blockState),
                    block.readSignalFromDown(level, blockPos, blockState),
                    block.readSignalFromRight(level, blockPos, blockState),
                    false
            );
            eR.delay = 0;
        } else LittleAIs.LOGGER.info("TICK " + eR.delay);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public int signal() {
        return this.signal;
    }

    @Override
    public void setChanged() {
        super.setChanged();

        if (level == null) return;

        BlockState blockState = getBlockState();
        level.sendBlockUpdated(worldPosition, blockState, blockState, Block.UPDATE_ALL);
        level.updateNeighborsAt(worldPosition, blockState.getBlock());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        output.putByte("signal", this.signal);
        saveDataSet(output);
        List<Tensor> parameters = this.MODEL.parameters();
        int i=0;
        for (Tensor t : parameters) {
            saveMatrix((i++%2==0 ? "w_" : "b_") + i, t.MATRIX, output);
        }
        super.saveAdditional(output);
    }

    private void saveDataSet(ValueOutput output) {
        output.store("dataset", DataSet.CODEC, this.MODEL.dataSet);
    }

    private void saveMatrix(String name, Matrix m, ValueOutput output) {
        output.store(name, Matrix.CODEC, m);
    }

    private void saveMatrix(String name, Matrix m, CompoundTag output) {
        output.store(name, Matrix.CODEC, m);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loadDataSet(input);
        List<Tensor> parameters = this.MODEL.parameters();
        int i=0;
        for (Tensor t : parameters) {
            loadMatrix((i++%2==0 ? "w_" : "b_") + i, t.MATRIX, input);
        }
        this.signal = input.getByteOr("signal", (byte) 0);
    }

    private void loadDataSet(ValueInput input) {
        input.read("dataset", DataSet.CODEC).ifPresent(entries -> {
            this.MODEL.dataSet.clear();
            this.MODEL.dataSet.fill(entries);
        });
    }

    private void loadMatrix(String name, Matrix m, ValueInput input) {
        input.read(name, Matrix.CODEC).ifPresent(matrix -> m.fill(matrix.values()));
    }

    private void loadMatrix(String name, Matrix m, CompoundTag input) {
        input.read(name, Matrix.CODEC).ifPresent(matrix -> m.fill(matrix.values()));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithFullMetadata(registries);
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        if (t instanceof RedstoneFunctionConverterBlockEntity rE) {
            tick(level,blockPos,blockState,rE);
        }
    }

    private BlockState predictBlockstate(BlockState state, int left, int down, int right) {
        this.left = (byte) left;
        this.right = (byte) right;
        this.down = (byte) down;
        this.signal = this.predict(left, down, right);
        return state.setValue(RedstoneFunctionConverterBlock.POWERED_LEFT, this.left() > 0)
                .setValue(RedstoneFunctionConverterBlock.POWERED_DOWN, this.down() > 0)
                .setValue(RedstoneFunctionConverterBlock.POWERED_RIGHT, this.right() > 0)
                .setValue(RedstoneFunctionConverterBlock.POWERED_UP, this.signal() > 0);
    }

    public void updateInputs(int left, int down, int right, boolean force) {
        updateInputs(getBlockState(), left, down, right, force);
    }

    public void updateInputs(BlockState state, int left, int down, int right, boolean force) {
        if (this.level == null || this.level.isClientSide()) return;
        if (!force && (this.left == left && this.down == down && this.right == right)) return;
        BlockState blockState = predictBlockstate(state, left, down, right);
        level.setBlock(getBlockPos(), blockState, Block.UPDATE_ALL);
        this.setChanged();
    }

    public int left() {
        return Math.clamp(this.left,0,15);
    }

    public int down() {
        return Math.clamp(this.down,0,15);
    }

    public int right() {
        return Math.clamp(this.right,0,15);
    }

    public void copyDataForSheet(CompoundTag output) {
        output.store("dataset", DataSet.CODEC, this.MODEL.dataSet);
        List<Tensor> parameters = this.MODEL.parameters();
        int i=0;
        for (Tensor t : parameters) {
            saveMatrix((i++%2==0 ? "w_" : "b_") + i, t.MATRIX, output);
        }
    }

    public void replaceWith(@Nullable CustomData customData) {
        if (customData == null || customData.isEmpty()) return;
        CompoundTag compoundTag = customData.copyTag();
        Optional<DataSet> dataset = compoundTag.read("dataset", DataSet.CODEC);
        dataset.ifPresent(entries -> {
            this.getData().clear();
            this.getData().fill(entries);
        });
        List<Tensor> parameters = this.MODEL.parameters();
        int i=0;
        for (Tensor t : parameters) {
            loadMatrix((i++%2==0 ? "w_" : "b_") + i, t.MATRIX, compoundTag);
        }
        this.updateInputs(this.left(), this.down(), this.right(), true);
    }

    public byte predict(int left, int down, int right) {
        return  (byte) this.MODEL.predict(left, down, right);
    }

}
