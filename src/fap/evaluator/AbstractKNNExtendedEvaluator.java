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

import java.util.concurrent.ThreadPoolExecutor;

import fap.callback.Callback;
import fap.callback.Callbackable;
import fap.util.Multithreaded;
import fap.util.Resumable;
import fap.util.ThreadUtils;

/**
 * Defines common methods and fields for callbackable, resumable, multithreaded
 * evaluators of kNN classifiers, leveraging the ability of kNN classifiers to
 * classify the given time series for each neighbor count from {@code 1} to
 * {@code k}, where {@code k} denotes the number of nearest neighbors.
 * 
 * @author Zoltán Gellér
 * @version 2026.12.01.
 * @see AbstractKNNEvaluator
 * @see KNNEvaluator
 * @see Callbackable
 * @see Resumable
 * @see Multithreaded
 */
public abstract class AbstractKNNExtendedEvaluator extends AbstractKNNEvaluator implements Callbackable, Resumable, Multithreaded {

    private static final long serialVersionUID = 1L;

    /**
     * The default number of threads ({@value}).
     */
    public static final int DEFAULT_NUMBER_OF_THREADS = 1;
    
    /**
     * The executor service used for implementing multithreaded classification.
     */
    protected transient ThreadPoolExecutor executor;

    /**
     * The Callback object.
     */
    protected transient Callback callback;
    
    /**
     * The number of threads. The default value is {@value #DEFAULT_NUMBER_OF_THREADS}.
     */
    protected int numberOfThreads = DEFAULT_NUMBER_OF_THREADS;
    
    /**
     * Indicates whether the testing is completed. The default value is {@code false}.
     */
    protected boolean done = false;

    /**
     * Indicates whether the testing has started. The default value is {@code false}.
     */
    protected boolean insideLoop = false;

    /**
     * Emptyt constructor (single-threaded).
     */
    public AbstractKNNExtendedEvaluator() {
    }

    /**
     * Constructor with the number of threads.
     * 
     * @param tnumber the number of threads.
     */
    public AbstractKNNExtendedEvaluator(int tnumber) {
        this.setNumberOfThreads(tnumber);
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
    
    /**
     * {@inheritDoc}
     * The default value is {@value #DEFAULT_NUMBER_OF_THREADS}.
     */
    @Override
    public void setNumberOfThreads(int tnumber) {
        this.numberOfThreads = tnumber;
        initExecutor(tnumber);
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
    public void shutdown() {
        if (executor != null)
            executor.shutdown();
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
    
    /**
     * Initializes the parameters of the specified evaluator ({@code copy}) to match
     * those of this evaluator.
     * 
     * @param copy the evaluator whose parameters are to be initialized
     * @param deep indicates whether a deep copy should be made
     */
    protected void init(AbstractKNNExtendedEvaluator copy, boolean deep) {
        copy.setNumberOfThreads(this.getNumberOfThreads());
    }

}
