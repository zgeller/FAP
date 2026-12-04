/*   
 * Copyright 2024-2026 Zoltán Gellér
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

package fap.tuner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadPoolExecutor;

import fap.callback.Callback;
import fap.callback.Callbackable;
import fap.classifier.Classifier;
import fap.data.Dataset;
import fap.evaluator.Evaluator;
import fap.exception.EmptyDatasetException;
import fap.util.Copier;
import fap.util.Copyable;
import fap.util.Multithreaded;
import fap.util.Resumable;
import fap.util.ThreadUtils;

/**
 * Defines common methods and fields for callbackable, resumable, multithreaded
 * tuners that tune a single parameter of a classifier or distance measure
 * relying on a parameter modifier.
 * 
 * @param <T> the type of the parameter that is to be tuned, it should implement
 *            the {@link Comparable} interface
 * 
 * @author Zoltán Gellér
 * @version 2026.12.04.
 * @see AbstractTuner
 * @see ParameterTuner
 * @see Callbackable
 * @see Resumable
 * @see Multithreaded
 * @see Modifier
 */
public abstract class AbstractParameterTuner<T extends Comparable<T>> extends AbstractTuner
        implements ParameterTuner<T>, Callbackable, Resumable, Multithreaded, Copyable {

    private static final long serialVersionUID = 1L;
    
    /**
     * The default number of threads ({@value}).
     */
    public static final int DEFAULT_NUMBER_OF_THREADS = 1;
    
    /**
     * The executor service used for implementing multithreaded tuning.
     */
    protected transient ThreadPoolExecutor executor;
    
    /**
     * The parameter modifier used to set the value of the parameter tuned by this
     * tuner.
     */
    protected Modifier<T> modifier;

    /**
     * List of values to be ​​evaluated by this tuner.
     */
    protected List<T> values;

    /**
     * The parameter value that produced the smallest classification error.
     */
    protected T bestValue;

    /**
     * The list of the parameter values that produced the smallest classification
     * error.
     */
    protected List<Comparable<?>> parameters;

    /**
     * The evaluator that is used to evaluate the classifier.
     */
    protected Evaluator evaluator;

    /**
     * The subtuner that is used to tune another hyperparameter of the classifier.
     */
    protected ParameterTuner<?> subtuner;
    
    /**
     * Indicates whether the specified parameter value has already been used for tuning.
     */
    protected boolean tuned[];
    
    /**
     * List of copies of this tuner used by the parallel implementation.
     */
    protected ConcurrentLinkedQueue<Tuner> tuners;
    
    /**
     * List of classifier copies used by the parallel implementation.
     */
    protected ConcurrentLinkedQueue<Classifier> classifiers;
    
    /**
     * During the parallel tuning, there will be a list of best parameters provided
     * by the subtuner for each value of the parameter of this tuner.
     */
    protected List<List<Comparable<?>>> tunedParameters;

    protected double stepSize = 0;
    protected double progress = 0;
    protected int steps = 1;
    
    /**
     * The Callback object.
     */
    protected transient Callback callback;

    /**
     * The number of threads. The default value is {@value #DEFAULT_NUMBER_OF_THREADS}.
     */
    protected int numberOfThreads = DEFAULT_NUMBER_OF_THREADS;

    /**
     * Indicates whether the tuning has done. Default value is {@code false}.
     */
    protected boolean done = false;

    /**
     * Indicates whether the tuning has started. Default value is {@code false}.
     */
    protected boolean insideLoop = false;

    /**
     * Empty constructor.
     */
    protected AbstractParameterTuner() {
    }

    /**
     * Constructor with single-threaded execution and parameter modifier.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     */
    protected AbstractParameterTuner(Modifier<T> modifier) {
        this.setModifier(modifier);
    }

    /**
     * Constructor with the number of threads.
     * 
     * @param tnumber number of threads.
     */
    protected AbstractParameterTuner(int tnumber) {
        this((Modifier<T>) null, tnumber);
    }

    /**
     * Constructor with the parameter modifier and number of threads.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param tnumber  number of threads.
     */
    protected AbstractParameterTuner(Modifier<T> modifier, int tnumber) {
        this.setNumberOfThreads(tnumber);
        this.setModifier(modifier);
    }

    /**
     * Constructor with single-threaded execution, and the first and last parameter
     * values.
     * 
     * @param first the first value to be evaluated, must be {@code first <= last}
     * @param last  the first value to be evaluated, must be {@code first <= last}
     */
    protected AbstractParameterTuner(T first, T last) {
        this(null, first, last, null, 1);
    }

    /**
     * Constructor with single-threaded execution, the parameter modifier, and the
     * first and last parameter values.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param first    the first value to be evaluated, must be
     *                 {@code first <= last}
     * @param last     the first value to be evaluated, must be
     *                 {@code first <= last}
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T first, T last) {
        this(modifier, first, last, null, 1);
    }

    /**
     * Constructor with the first and last parameter values, and number of threads.
     * 
     * @param first   the first value to be evaluated, must be {@code first <= last}
     * @param last    the first value to be evaluated, must be {@code first <= last}
     * @param tnumber number of threads.
     */
    protected AbstractParameterTuner(T first, T last, int tnumber) {
        this(null, first, last, null, tnumber);
    }

    /**
     * Constructor with the parameter modifier, the first and last parameter values,
     * and number of threads.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param first    the first value to be evaluated, must be
     *                 {@code first <= last}
     * @param last     the first value to be evaluated, must be
     *                 {@code first <= last}
     * @param tnumber  number of threads.
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T first, T last, int tnumber) {
        this(modifier, first, last, null, tnumber);
    }

    /**
     * Constructor with single-threaded execution, the first and last parameter
     * values, and the increment.
     * 
     * @param first     the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param last      the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param increment the increment
     */
    protected AbstractParameterTuner(T first, T last, T increment) {
        this(null, first, last, increment, 1);
    }

    /**
     * Constructor with single-threaded execution, the parameter modifier, the first
     * and last parameter values, and the increment.
     * 
     * @param modifier  the parameter modifier, which is to be used to set the value
     *                  of the parameter tuned by the tuner
     * @param first     the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param last      the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param increment the increment
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T first, T last, T increment) {
        this(modifier, first, last, increment, 1);
    }

    /**
     * Constructor with the first and last parameter values, the increment, and the
     * number of threads.
     * 
     * @param first     the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param last      the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param increment the increment
     * @param tnumber   number of threads.
     */
    protected AbstractParameterTuner(T first, T last, T increment, int tnumber) {
        this(null, first, last, increment, tnumber);
    }

    /**
     * Constructor with the parameter modifier, the first and last parameter values,
     * the increment, and number of threads.
     * 
     * @param modifier  the parameter modifier, which is to be used to set the value
     *                  of the parameter tuned by the tuner
     * @param first     the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param last      the first value to be evaluated, must be
     *                  {@code first <= last}
     * @param increment the increment
     * @param tnumber   number of threads.
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T first, T last, T increment, int tnumber) {
        this.setValues(first, last, increment);
        this.setNumberOfThreads(tnumber);
        this.setModifier(modifier);
    }

    /**
     * Constructor with single-threaded execution, and the list of values to be
     * evaluated.
     * 
     * @param values the list of values to be evaluated
     */
    protected AbstractParameterTuner(List<T> values) {
        this(null, values, 1);
    }

    /**
     * Constructor with single-threaded execution, the parameter modifier and the
     * list of values to be evaluated.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param values   the list of values to be evaluated
     */
    protected AbstractParameterTuner(Modifier<T> modifier, List<T> values) {
        this(modifier, values, 1);
    }

    /**
     * Constructor with the list of values to be evaluated, and the number of
     * threads.
     * 
     * @param values  the list of values to be evaluated
     * @param tnumber number of threads.
     */
    protected AbstractParameterTuner(List<T> values, int tnumber) {
        this(null, values, tnumber);
    }

    /**
     * Constructor with the parameter modifier, the list of values to be evaluated,
     * and number of threads.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param values   the list of values to be evaluated
     * @param tnumber  number of threads.
     */
    protected AbstractParameterTuner(Modifier<T> modifier, List<T> values, int tnumber) {
        this.setValues(values);
        this.setNumberOfThreads(tnumber);
        this.setModifier(modifier);
    }

    /**
     * Constructor with single-threaded execution, and the array of values to be
     * evaluated.
     * 
     * @param values the array of values to be evaluated
     */
    protected AbstractParameterTuner(T[] values) {
        this(null, values, 1);
    }

    /**
     * Constructor with single-threaded execution, the parameter modifier, and the
     * array of values to be evaluated.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param values   the array of values to be evaluated
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T[] values) {
        this(modifier, values, 1);
    }

    /**
     * Constructor with the array of values to be evaluated, and the number of
     * threads.
     * 
     * @param values  the array of values to be evaluated
     * @param tnumber number of threads
     */
    protected AbstractParameterTuner(T[] values, int tnumber) {
        this(null, values, tnumber);
    }

    /**
     * Constructor with the parameter modifier, the array of values to be evaluated,
     * and number of threads.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     * @param values   the array of values to be evaluated
     * @param tnumber  number of threads
     */
    protected AbstractParameterTuner(Modifier<T> modifier, T[] values, int tnumber) {
        this.setValues(values);
        this.setNumberOfThreads(tnumber);
        this.setModifier(modifier);
    }
    
    /**
     * Initializes the executor service.
     * 
     * @param tnumber the number of threads
     * @see ThreadUtils#init
     */
    protected void initExecutor(int tnumber) {
        executor = ThreadUtils.init(executor, tnumber);
    }
    
    @Override
    public void setValues(List<T> values) {
        this.values = values;
    }

    @Override
    public void setValues(T[] values) {
        this.values = Arrays.asList(values);
    }

    /**
     * @param first the first value to be evaluated, must be {@code first <= last}
     * @param last  the first value to be evaluated, must be {@code first <= last}
     * @throws IllegalArgumentException if {@code first > last}
     */
    @Override
    public void setValues(T first, T last) throws IllegalArgumentException {
        if (first.compareTo(last) > 0)
            throw new IllegalArgumentException("Invalid range: first > last (first=" + first + ", last=" + last + ")");
    }

    /**
     * @param first the first value to be evaluated, must be {@code first <= last}
     * @param last  the first value to be evaluated, must be {@code first <= last}
     * @throws IllegalArgumentException if {@code first > last}
     */
    @Override
    public void setValues(T first, T last, T increment) throws IllegalArgumentException {
        if (first.compareTo(last) > 0)
            throw new IllegalArgumentException("Invalid range: first > last (first=" + first + ", last=" + last + ")");
    }

    @Override
    public List<T> getValues() {
        return this.values;
    }

    @Override
    public T getBestValue() {
        return this.bestValue;
    }

    @Override
    public List<Comparable<?>> getParameters() {
        return parameters;
    }

    @Override
    public void setEvaluator(Evaluator evaluator) {
        this.evaluator = evaluator;
    }

    @Override
    public Evaluator getEvaluator() {
        return evaluator;
    }

    @Override
    public void setSubtuner(ParameterTuner<?> subtuner) {
        this.subtuner = subtuner;
    }

    @Override
    public ParameterTuner<?> getSubtuner() {
        return this.subtuner;
    }

    // initialization
    protected void initLoop() {
        expectedError = DEFAULT_EXPECTED_ERROR;
        progress = -1;
        steps = 0;
        if (callback != null)
            callback.setCallbackCount(0);
        insideLoop = true;
        bestValue = null;
        int len = values.size();
        tuned = new boolean[len];
        parameters = new LinkedList<>();
        tunedParameters = new ArrayList<>();
        for (int i = 0; i < len; i++)
            tunedParameters.add(null);
    }
    
    /**
     * Checks if all conditions are met for tuning:
     * <ul>
     *  <li>{@code classifier} is not {@code null}
     *  <li>{@code dataset} is neither {@code null} nor empty
     *  <li>either the {@link #subtuner} or the {@link #evaluator} is not {@code null}
     * </ul>
     * 
     * @param classifier the classifier whose hyperparameters are to be tuned
     * @param dataset    the dataset
     * @throws NullPointerException  if the classifier or dataset is {@code null}
     * @throws EmptyDatasetException if the dataset is empty
     * @throws IllegalStateException if both the {@code subtuner} and {@code evaluator} are
     *                               {@code null}
     */
    protected void checkConditions(Classifier classifier, Dataset dataset) {
        checkConditions(classifier, dataset, true);
    }

    /**
     * Checks if the conditions are met for tuning:
     * <ul>
     *  <li>{@code classifier} is not {@code null}
     *  <li>{@code dataset} is neither {@code null} nor empty
     *  <li>if {@code checkState} is {@code true}, either the {@link #subtuner} or
     *      the {@link #evaluator} is not {@code null}
     * </ul>
     * 
     * @param classifier the classifier whose hyperparameters are to be tuned
     * @param dataset    the dataset
     * @param checkState indicates whether to check if either the {@code subtuner}
     *                   or the {@code evaluator} is not {@code null}
     * @throws NullPointerException  if the classifier or dataset is {@code null}
     * @throws EmptyDatasetException if the dataset is empty
     * @throws IllegalStateException if {@code checkState} is {@code true} and both
     *                               the {@code subtuner} and {@code evaluator} are
     *                               {@code null}
     */
    protected void checkConditions(Classifier classifier, Dataset dataset, boolean checkState) {
        
        Objects.requireNonNull(classifier, "The classifier cannot be null.");
        Objects.requireNonNull(dataset, "The dataset cannot be null.");

        EmptyDatasetException.check(dataset);
        
        if (checkState && (subtuner == null) && (evaluator == null))
            throw new IllegalStateException("Both subtuner and evaluator cannot be null at the same time.");
        
    }
    
    @Override
    public double tune(Classifier classifier, Dataset dataset) throws Exception {

        checkConditions(classifier, dataset);
        
        done = false;

        final int len = values.size();
        
        // callback initialization
        if (callback != null) {
            stepSize = (double) callback.getDesiredCallbackNumber() / len;
            if (stepSize >= 1 || stepSize == 0) {
                callback.setPossibleCallbackNumber(len + 1);
                stepSize = 1;
            }
        }

        // initialization
        if (!insideLoop)
            initLoop();
        else if (callback != null)
            callback.setCallbackCount(steps);
        
        int tnumber = ThreadUtils.getThreadLimit(this.getNumberOfThreads());

        boolean parallelTuning = (tnumber > 1) && 
                                 ((subtuner == null) || (subtuner instanceof Copyable)) && 
                                 (classifier instanceof Copyable);

        if (parallelTuning)
            tuneParallel(classifier, dataset, tnumber);
        else
            tuneSequential(classifier, dataset);

        // setting the best values of the parameters
        if (bestValue != null)
            this.setParameters(classifier, parameters);

        insideLoop = false;
        done = true;
        if (callback != null) {
            callback.callback(this);
            callback.setCallbackCount(-1);
        }
        
        return expectedError;
        
    }
    
    /**
     * Sequentially tunes the classifier using the specified dataset.
     * 
     * @param classifier the classifier to be tuned
     * @param dataset    the dataset
     * @throws Exception if an error occurs
     */
    protected void tuneSequential(Classifier classifier, Dataset dataset) throws Exception {

        // finding the best value
        for (int index = 0; index < tuned.length; index++) {
            
            if (Thread.interrupted())
                throw new InterruptedException();
            
            // if the value has already been used
            if (tuned[index])
                continue;

            final T value = values.get(index);

            // setting the value of the parameter
            modifier.set(classifier, value);

            double error = Double.POSITIVE_INFINITY;

            if (subtuner != null) {

                error = subtuner.tune(classifier, dataset);
                
                if (subtuner instanceof Resumable rst)
                    rst.reset();

            } else {

                error = evaluator.evaluate(null, classifier, dataset);
                
                if (evaluator instanceof Resumable re)
                    re.reset();

            }

            if (error < expectedError) {

                expectedError = error;
                bestValue = value;

                parameters = new LinkedList<>();

                parameters.add(bestValue);

                if (subtuner != null)
                    parameters.addAll(subtuner.getParameters());

            }
            
            tuned[index] = true;

            // reseting the classifier
            if (classifier instanceof Resumable rc)
                rc.reset();

            // calling back
            if (callback != null) {
                progress += stepSize;
                if (progress >= steps) {
                    steps++;
                    callback.callback(this);
                }
            }

        }
        
    }

    /**
     * Tuning task.
     */
    protected class TuneTask implements Callable<Double> {
        
        /**
         * The dataset.
         */
        Dataset dataset;

        /**
         * The value of the parameter.
         */
        T value;
        
        /**
         * The index of the value.
         */
        int index;
        
        /**
         * Constructs a new tuning task for the specified {@code value}.
         * 
         * @param value the value of the parameter to be evaluated
         * @param index the index of the value
         */
        public TuneTask(T value, int index, Dataset dataset) {
            this.value = value;
            this.index = index;
            this.dataset = dataset;
        }
        
        @SuppressWarnings("unchecked")
        @Override
        public Double call() throws Exception {
            
            // getting a tuner and a classifier
            AbstractParameterTuner<T> tunerCopy = (AbstractParameterTuner<T>) tuners.poll();
            Classifier classifierCopy = classifiers.poll();
            
            ParameterTuner<?> subtuner = tunerCopy.getSubtuner();
            Evaluator evaluator = tunerCopy.getEvaluator();
            Modifier<T> modifier = tunerCopy.getModifier();

            // setting the value of the parameter
            modifier.set(classifierCopy, value);
            
            double error = Double.POSITIVE_INFINITY;

            if (subtuner != null) {

                error = subtuner.tune(classifierCopy, dataset);

                if (subtuner instanceof Resumable rst)
                    rst.reset();

            } else {

                error = evaluator.evaluate(null, classifierCopy, dataset);

                if (evaluator instanceof Resumable re)
                    re.reset();

            }
            
            // memorizing parameter values
            List<Comparable<?>> params = new LinkedList<>();
            params.add(value);
            if (subtuner != null)
                params.addAll(subtuner.getParameters());
            
            tunedParameters.set(index, params);

            tuned[index] = true;

            if (classifierCopy instanceof Resumable rc)
                rc.reset();
            
            tuners.add(tunerCopy);
            classifiers.add(classifierCopy);
            
            if (callback != null)
                synchronized(callback) {
                    progress += stepSize;
                    if (progress >= steps) {
                        steps++;
                        callback.callback(AbstractParameterTuner.this);
                    }
                }
            
            return error;
            
        }
        
    }

    /**
     * Tunes the classifier in parallel using the specified dataset.
     * 
     * @param classifier the classifier to be tuned
     * @param dataset    the dataset
     * @param tnumber    the number of threads
     * @throws Exception if an error occurs
     */
    protected void tuneParallel(Classifier classifier, Dataset dataset, int tnumber) throws Exception {

        // making copies of this tuner
        // TODO: consider making copies only the subtuner and the evaluator
        tuners = new ConcurrentLinkedQueue<>();
        Copier.makeCopies(this, tuners, tnumber);
        
        // making copies of the classifier
        classifiers = new ConcurrentLinkedQueue<>();
        Copier.makeCopies(classifier, classifiers, this.affectsDistance(), tnumber);
        
        this.initExecutor(tnumber);
        
        // initializing tasks
        List<TuneTask> tasks = new ArrayList<>();
        
        for (int index = 0; index < tuned.length; index++)
            if (!tuned[index])
                tasks.add(new TuneTask(values.get(index), index, dataset));
        
        if (Thread.interrupted())
            throw new InterruptedException();
        
        List<Double> expectedErrors = ThreadUtils.startCallables(executor, tasks);
        
        // finding the lowest expected error
        double error = Double.POSITIVE_INFINITY;
        
        int bestIndex = -1;
        for (int i = 0; i < expectedErrors.size(); i++)
            if (expectedErrors.get(i) < error) {
                bestIndex = i;
                error = expectedErrors.get(i);
            }
        
        expectedError = expectedErrors.get(bestIndex);
        
        bestValue = tasks.get(bestIndex).value;
        
        parameters = new LinkedList<>(tunedParameters.get(bestIndex));
        
        // shut down the copies of the classifier and this tuner if they are multi-threaded
        
        if (classifier instanceof Multithreaded)
            for (Classifier classifierCopy : classifiers)
                ((Multithreaded) classifierCopy).shutdown();                
        
        for (Tuner tunerCopy : tuners)
            ((Multithreaded) tunerCopy).shutdown();
        
        tuners = null;
        classifiers = null;
        tunedParameters = null;
        tuned = null;
        
    }

    /**
     * {@inheritDoc}
     * The default value is {@value #DEFAULT_NUMBER_OF_THREADS}.
     */
    @Override
    public void setNumberOfThreads(int tnumber) {
        this.numberOfThreads = tnumber;
    }

    /**
     * {@inheritDoc}
     * The default value is {@value #DEFAULT_NUMBER_OF_THREADS}.
     */
    @Override
    public int getNumberOfThreads() {
        return this.numberOfThreads;
    }

    @Override
    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    @Override
    public Callback getCallback() {
        return this.callback;
    }

    @Override
    public void reset() {
        this.done = false;
        this.insideLoop = false;
    }

    @Override
    public boolean isDone() {
        return this.done;
    }

    @Override
    public boolean isInProgress() {
        return this.insideLoop;
    }

    @Override
    public void shutdown() {
        
        if (executor != null)
            executor.shutdown();

        if (evaluator instanceof Multithreaded me)
            me.shutdown();

        if (subtuner instanceof Multithreaded mst)
            mst.shutdown();

    }

    /**
     * Sets the parameter modifier, which is to be used to set the value of the
     * parameter tuned by the tuner.
     * 
     * @param modifier the parameter modifier, which is to be used to set the value
     *                 of the parameter tuned by the tuner
     */
    public void setModifier(Modifier<T> modifier) {
        this.modifier = modifier;
    }

    /**
     * Returns the parameter modifier used to set the value of the parameter tuned
     * by this tuner.
     * 
     * @return the parameter modifier used to set the value of the parameter tuned
     *         by this tuner
     */
    public Modifier<T> getModifier() {
        return modifier;
    }

    /**
     * Delegates the first value to the parameter modifier and a new list containing
     * the rest of the values to the sub-tuner.
     */
    @SuppressWarnings("unchecked")
    @Override
    public void setParameters(Classifier classifier, List<Comparable<?>> bvalues) {
        this.parameters = bvalues;
        this.bestValue = (T) bvalues.get(0);
        modifier.set(classifier, this.bestValue);
        List<Comparable<?>> sublist = new LinkedList<>(parameters);
        sublist.removeFirst();
        if (subtuner != null)
            subtuner.setParameters(classifier, sublist);
    }

    /**
     * Initializes the specified tuner with the common data structures of this
     * tuner.
     * 
     * @param copy the classifier whose data structures is to be initialized
     * @param deep indicates whether a deep copy should be made
     * @throws ClassCastException if the sub-tuner or the evaluator do not
     *                            implement the {@link Copyable} interface (when
     *                            making a deep copy)
     */
    protected void init(AbstractParameterTuner<T> copy, boolean deep) {
        
        super.init(copy, deep);
        
        copy.setNumberOfThreads(this.getNumberOfThreads());
        
        ParameterTuner<?> subtunerCopy = subtuner;
        Evaluator evaluatorCopy = evaluator;

        if (deep) {
            if (subtuner != null)
                subtunerCopy = (ParameterTuner<?>) ((Copyable) subtuner).makeACopy();
            if (evaluator != null)
                evaluatorCopy = (Evaluator) ((Copyable) evaluator).makeACopy();
        }

        copy.setSubtuner(subtunerCopy);
        copy.setEvaluator(evaluatorCopy);
        copy.setModifier(this.getModifier()); // consider making a deep copy
        copy.setValues(this.getValues()); // consider making a deep copy
        
    }
    
    @Override
    public boolean affectsDistance() {
        return super.affectsDistance() || 
               (modifier != null && modifier.affectsDistance()) ||
               (subtuner != null && subtuner.affectsDistance());
    }
    
    @Override
    public String toString() {
        return super.toString() + ", values=" + getValues();
    }
    
}
