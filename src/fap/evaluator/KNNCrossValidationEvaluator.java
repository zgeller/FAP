/*   
 * Copyright 2026 Zoltán Gellér
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     http://www.apache.org/licenses/LICENSE-2.0
 *     
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package fap.evaluator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import fap.classifier.nn.KNNClassifier;
import fap.data.Dataset;
import fap.util.Copyable;

/**
 * Cross-validation evaluator of kNN classifiers leveraging their ability to
 * classify the given time series for each neighbor count from {@code 1} to
 * {@code k}, where {@code k} denotes the number of nearest neighbors.
 * 
 * <p>
 * References:
 * <ol>
 *  <li> M. Mohri, A. Rostamizadeh, A. Talwalkar, Foundations of Machine Learning,
 *       The MIT Press, 2012.
 *  <li> J. Abonyi, Adatbányászat a hatékonyság eszköze, 1st ed., ComputerBooks,
 *       Budapest, 2006.
 *  <li> P.-N. Tan, M. Steinbach, V. Kumar, A. Karpatne, Introduction to Data
 *       Mining, 2nd ed., Pearson Education, 2019.
 *  <li> J. Han, J. Pei, H. Tong, Data Mining: Concepts and Techniques, 4th ed.,
 *       Morgan Kaufmann, 2022.
 *  <li> T.M. Mitchell, Machine Learning, McGraw-Hill, Inc., New York, NY, USA,
 *       1997.
 *  <li> E. Alpaydin, Introduction to Machine Learning, MIT Press, 2004.
 * </ol>
 * 
 * @author Zoltán Gellér
 * @version 2026.12.01.
 * @see AbstractKNNSeedsEvaluator
 * @see Copyable
 */
public class KNNCrossValidationEvaluator extends AbstractKNNSeedsEvaluator implements Copyable {

    private static final long serialVersionUID = 1L;

    /**
     * The default number of folds ({@value}).
     */
    public static final int DEFAULT_NUMBER_OF_FOLDS = 10;

    /**
     * The number of folds. The default value is {@value #DEFAULT_NUMBER_OF_FOLDS}.
     */
    private int fnumber = DEFAULT_NUMBER_OF_FOLDS;
    
    /**
     * The list containing folds for every seed.
     */
    private transient List<List<Dataset>> listOfFolds;

    /**
     * Constructs a new single-threaded stratified
     * {@value #DEFAULT_NUMBER_OF_FOLDS}-fold {@code KNNCrossValidation} evaluator.
     */
    public KNNCrossValidationEvaluator() {
    }
    
    /**
     * Constructs a new single-threaded stratified
     * {@value #DEFAULT_NUMBER_OF_FOLDS}-fold {@code KNNCrossValidation} evaluator
     * with the specified random {@code seeds}.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param seeds the random seeds used to shuffle the dataset
     */
    public KNNCrossValidationEvaluator(long[] seeds) {
        super(seeds);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of threads ({@code tnumber}), the specified random
     * {@code seeds}, and parallel tuning.
     * 
     * @param seeds   the random seeds used to shuffle the dataset
     * @param tnumber the number of threads
     */
    public KNNCrossValidationEvaluator(long[] seeds, int tnumber) {
        super(seeds, tnumber);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of threads ({@code tnumber}) and the specified random
     * {@code seeds}.
     * 
     * @param seeds        the random seeds used to shuffle the dataset
     * @param tnumber      the number of threads
     * @param fullParallel indicates whether to apply full parallel tuning
     *                     ({@code true})
     */
    public KNNCrossValidationEvaluator(long[] seeds, int tnumber, boolean fullParallel) {
        super(seeds, tnumber, fullParallel);
    }
    
    /**
     * Constructs a new single-threaded stratified {@code KNNCrossValidation}
     * evaluator with the specified number of folds ({@code fnumber}).
     * 
     * @param fnumber the number of folds, must be {@code > 1}
     */
    public KNNCrossValidationEvaluator(int fnumber) {
        this(fnumber, null);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of folds ({@code fnumber}) and threads ({@code tnumber}),
     * and parallel tuning.
     * 
     * @param fnumber the number of folds, must be {@code > 1}
     * @param tnumber the number of threads
     */
    public KNNCrossValidationEvaluator(int fnumber, int tnumber) {
        super(tnumber);
        this.setNumberOfFolds(fnumber);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of folds ({@code fnumber}) and threads ({@code tnumber}).
     * 
     * @param fnumber      the number of folds, must be {@code > 1}
     * @param tnumber      the number of threads
     * @param fullParallel indicates whether to apply full parallel tuning
     *                     ({@code true})
     */
    public KNNCrossValidationEvaluator(int fnumber, int tnumber, boolean fullParallel) {
        super(tnumber, fullParallel);
        this.setNumberOfFolds(fnumber);
    }
    
    /**
     * Constructs a new single-threaded stratified {@code KNNCrossValidation}
     * evaluator with the specified number of folds ({@code fnumber}) and the
     * specified random {@code seeds}.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber the number of folds, must be {@code > 1}
     * @param seeds   the random seeds used to shuffle the dataset
     */
    public KNNCrossValidationEvaluator(int fnumber, long[] seeds) {
        super(seeds);
        this.setNumberOfFolds(fnumber);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of folds ({@code fnumber}) and threads ({@code tnumber}),
     * the specified random {@code seeds}, and parallel tuning.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber the number of folds, must be {@code > 1}
     * @param seeds   the random seeds used to shuffle the dataset
     * @param tnumber the number of threads
     */
    public KNNCrossValidationEvaluator(int fnumber, long[] seeds, int tnumber) {
        super(seeds, tnumber);
        this.setNumberOfFolds(fnumber);
    }

    /**
     * Constructs a new stratified {@code KNNCrossValidation} evaluator with the
     * specified number of folds ({@code fnumber}) and threads ({@code tnumber}),
     * the specified random {@code seeds}.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber      the number of folds, must be {@code > 1}
     * @param seeds        the random seeds used to shuffle the dataset
     * @param tnumber      the number of threads
     * @param fullParallel indicates whether to apply full parallel tuning
     *                     ({@code true})
     */
    public KNNCrossValidationEvaluator(int fnumber, long[] seeds, int tnumber, boolean fullParallel) {
        super(seeds, tnumber, fullParallel);
        this.setNumberOfFolds(fnumber);
    }
    
    /**
     * Constructs a new single-threaded {@code KNNCrossValidation} evaluator with
     * the specified number of folds ({@code fnumber}).
     * 
     * @param fnumber    the number of folds, must be {@code > 1}
     * @param stratified indicates whether the folds should be stratified
     *                   {@code true}
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified) {
        this(fnumber, stratified, null);
    }

    /**
     * Constructs a new single-threaded {@code KNNCrossValidation} evaluator with
     * the specified number of folds ({@code fnumber}) and the specified random
     * {@code seeds}.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber    the number of folds, must be {@code > 1}
     * @param stratified indicates whether the folds should be stratified
     *                   {@code true}
     * @param seeds      the random seeds used to shuffle the dataset
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified, long[] seeds) {
        super(stratified, seeds);
        this.setNumberOfFolds(fnumber);
    }

    /**
     * Constructs a new {@code KNNCrossValidation} evaluator with the specified
     * number of folds ({@code fnumber}) and threads ({@code tnumber}), and parallel
     * tuning.
     * 
     * @param fnumber    the number of folds, must be {@code > 1}
     * @param stratified indicates whether the folds should be stratified
     *                   {@code true}
     * @param tnumber    the number of threads
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified, int tnumber) {
        this(fnumber, stratified, null, tnumber);
    }

    /**
     * Constructs a new {@code KNNCrossValidation} evaluator with the specified
     * number of folds ({@code fnumber}) and threads ({@code tnumber}).
     * 
     * @param fnumber      the number of folds, must be {@code > 1}
     * @param stratified   indicates whether the folds should be stratified
     *                     {@code true}
     * @param tnumber      the number of threads
     * @param fullParallel indicates whether to apply full parallel tuning
     *                     ({@code true})
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified, int tnumber, boolean fullParallel) {
        this(fnumber, stratified, null, tnumber, fullParallel);
    }
    
    /**
     * Constructs a new {@code KNNCrossValidation} evaluator with the specified
     * number of folds ({@code fnumber}) and threads ({@code tnumber}), and the
     * specified random {@code seeds}, and parallel tuning.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber    the number of folds, must be {@code > 1}
     * @param stratified indicates whether the folds should be stratified
     *                   {@code true}
     * @param seeds      the random seeds used to shuffle the dataset
     * @param tnumber    the number of threads
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified, long[] seeds, int tnumber) {
        super(stratified, seeds, tnumber);
        this.setNumberOfFolds(fnumber);
    }

    /**
     * Constructs a new {@code KNNCrossValidation} evaluator with the specified
     * number of folds ({@code fnumber}) and threads ({@code tnumber}), and the
     * specified random {@code seeds}.
     * 
     * <p>
     * The number of seeds determines how many times the evaluation should be
     * repeated.
     * 
     * @param fnumber      the number of folds, must be {@code > 1}
     * @param stratified   indicates whether the folds should be stratified
     *                     {@code true}
     * @param seeds        the random seeds used to shuffle the dataset
     * @param tnumber      the number of threads
     * @param fullParallel indicates whether to apply full parallel tuning
     *                     ({@code true})
     */
    public KNNCrossValidationEvaluator(int fnumber, boolean stratified, long[] seeds, int tnumber, boolean fullParallel) {
        super(stratified, seeds, tnumber, fullParallel);
        this.setNumberOfFolds(fnumber);
    }
    
    /**
     * Sets the number of folds. Must be {@code fnumber > 1}.
     * The default number of folds is {@value #DEFAULT_NUMBER_OF_FOLDS}.
     * 
     * @param fnumber the number of folds; must be {@code > 1}
     * @throws IllegalArgumentException if {@code fnumber <= 1}
     */
    public void setNumberOfFolds(int fnumber) {
        if (fnumber < 2)
            throw new IllegalArgumentException("Invalid fnumber: " + fnumber + " (must be > 1)");
        this.fnumber = fnumber;
    }

    /**
     * Returns the number of folds.
     * 
     * @return the number of folds
     */
    public int getNumberOfFolds() {
        return this.fnumber;
    }

    /***
     * @throws InterruptedException if the current thread has been interrupted
     */
    @Override
    public double[] evaluate(KNNClassifier classifier, Dataset dataset) throws Exception {

        checkConditions(classifier, dataset);
        
        done = false;
        
        int fnumber = this.getNumberOfFolds();

        int runs = seeds == null ? 1 : seeds.length;

        int iterations = runs * fnumber;
        
        int cbCount = runs * dataset.size();
        
        // create folds
        listOfFolds = new ArrayList<List<Dataset>>(runs);
        if (seeds == null) {
            List<Dataset> folds = dataset.split(fnumber, stratified);
            for (int run = 0; run < runs; run++)
                listOfFolds.add(folds);
        }
        else
            for (int run = 0; run < runs; run++) {
                Dataset ds = new Dataset(dataset);
                Collections.shuffle(ds, new Random(seeds[run]));
                listOfFolds.add(ds.split(fnumber, stratified));
            }

        try {
            return super.evaluate(classifier, dataset, iterations, cbCount);
        }
        catch (Exception e) {
            listOfFolds = null;
            throw e;
        }

    }

    @Override
    protected List<Dataset> splitDataset(Dataset dataset, int iteration) {
        
        int fnumber = this.getNumberOfFolds();
        
        int run = iteration / fnumber;

        int fold = iteration % fnumber;
        
        List<Dataset> list = new ArrayList<>();
        
        // prepare the test and training sets
        List<Dataset> folds = listOfFolds.get(run);
        list.add(new Dataset(folds, fold));      // training set
        list.add(folds.get(fold));               // test set
        
        return list;
        
    }

    /**
     * Sets the parameters of the specified evaluator to be equal to the parameters
     * of this evaluator.
     * 
     * @param copy the evaluator whose parameters are to be set
     * @param deep indicates whether a deep copy should be made
     */
    protected void init(KNNCrossValidationEvaluator copy, boolean deep) {
        super.init(copy, deep);
        copy.setNumberOfFolds(this.getNumberOfFolds());
    }
    
    @Override
    public Object makeACopy(boolean deep) {
        KNNCrossValidationEvaluator copy = new KNNCrossValidationEvaluator();
        init(copy, deep);
        return copy;
    }
    
    @Override
    public String toString() {
        return super.toString() + ", fnumber=" + getNumberOfFolds() 
                                + ", stratified=" + isStratified()
                                + ", seeds=" + Arrays.toString(getSeeds());
    }
    
}
