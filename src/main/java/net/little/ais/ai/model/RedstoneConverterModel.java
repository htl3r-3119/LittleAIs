package net.little.ais.ai.model;

import net.little.ais.ai.layer.*;
import net.little.ais.ai.loss.CrossEntropy;
import net.little.ais.ai.loss.Loss;
import net.little.ais.ai.math.Functions;
import net.little.ais.ai.math.Matrix;
import net.little.ais.ai.opt.Optimizer;
import net.little.ais.ai.opt.SGD;
import net.little.ais.ai.tensor.Tensor;

import java.util.List;

public class RedstoneConverterModel {

    public static final int BATCH_SIZE = 16;

    Layer model;
    Loss loss;
    Optimizer opt;
    public int EPOCHS;
    public float LR;
    public final DataSet dataSet;

    public RedstoneConverterModel() {
        this.model = new Sequential(List.of(
                new Linear(48,64),
                new Relu(),
                new Linear(64,16)
        ));
        this.loss = new CrossEntropy();
        this.opt = new SGD(this.model.getParams());
        this.EPOCHS = 100;
        this.LR = 0.1f;
        this.dataSet = new DataSet();
    }

    public int predict(int a, int b, int c) {
        Matrix i = new Matrix(1,48);
        i.set(0,a,1);
        i.set(0,b+16,1);
        i.set(0,c+32,1);
        return Functions.softmax(this.model.forward(new Tensor(i)).MATRIX).argMax();
    }

    public double train() {
        if (this.dataSet.isEmpty()) return Double.NaN;
        Tensor[][] dataBatches = this.dataSet.getTrainingData();
        double totalLoss = 0;
        for (int i = 0; i < dataBatches.length; i++) {
            Tensor[] trainingData = dataBatches[i];
            for (int j = 0; j < this.EPOCHS; j++) {
                Tensor logits = this.model.forward(trainingData[0]);
                Tensor loss = this.loss.forward(logits, trainingData[1]);
                totalLoss += loss.MATRIX.sum();
                loss.backward();

                this.opt.step(this.LR);
                this.opt.zeroGrad();
            }
        }
        return totalLoss/EPOCHS;
    }

    public List<Tensor> parameters() {
        return this.model.getParams();
    }

}
