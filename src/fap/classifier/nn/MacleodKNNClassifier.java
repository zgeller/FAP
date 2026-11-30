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

package fap.classifier.nn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fap.classifier.nn.util.LinkedDistanceNode;
import fap.classifier.nn.util.SortedList;
import fap.data.Dataset;
import fap.data.TimeSeries;
import fap.distance.Distance;
import fap.exception.EmptyDatasetException;
import fap.exception.IncomparableTimeSeriesException;
import fap.util.ThreadUtils;

/**
 * Weighted kNN classifier utilizing Macleod's weighting function. The class of a
 * time series is determined by weighted voting of its k-nearest neighbors in
 * the training set. Weights are calculated as defined by Macleod:
 * 
 * <blockquote> <img src="doc-files/MacleodKNNClassifier-1.png">, </blockquote>
 * 
 * where {@code s >= k} and {@code α >= 0}.
 * 
 * <p>
 * <ul>
 *  <li> when {@code s = k} and {@code α = 0}, it reverts to Dudani's weighting
 *       function
 *  <li> {@code s} is lower bounded by the number of nearest neighbor to consider 
 *       ({@code k})
 *  <li> a non-positive value of the parameter {@code s} is interpreted as a
 *       difference in relation to the number of nearest neighbors considered 
 *       (i.e. {@code s = k + |s|}).
 *  <li> the default value of {@code s} is {@code 0} (i.e. {@code s = k}) 
 *  <li> the default value of {@code α} is {@code 1} 
 * </ul>
 * 
 * <p>
 * References:
 * <ol>
 *  <li> J. Macleod, A. Luk, D. Titterington, A Re-Examination of the
 *       Distance-Weighted k-Nearest Neighbor Classification Rule, IEEE Trans. Syst.
 *       Man. Cybern. 17 (1987) 689–696. 
 *       <a href="https://doi.org/10.1109/TSMC.1987.289362">
 *          https://doi.org/10.1109/TSMC.1987.289362</a>.
 *  <li> J. Xu, An Empirical Comparison of Weighting Functions for Multi-Label
 *       Distance Weighted K - Nearest Neighbour Method, in: 2011: pp. 13–20. 
 *       <a href="https://doi.org/10.5121/csit.2011.1302">
 *          https://doi.org/10.5121/csit.2011.1302</a>.
 * </ol>
 * 
 * @author Zoltán Gellér
 * @version 2026.11.30.
 * @see KNNClassifier
 */
public class MacleodKNNClassifier extends KNNClassifier {

    private static final long serialVersionUID = 1L;
    
    /**
     * The default value of parameter {@code s} ({@value}).
     */
    public static final int DEFAULT_S = 0;
    
    /**
     * The default value of parameter {@code alpha} ({@value}).
     */
    public static final double DEFAULT_ALPHA = 1;

    /**
     * The value of {@code s} is lower bounded by the number of nearest neighbors
     * ({@code k}). The default value is {@value #DEFAULT_S}.
     * 
     * <p>
     * A non-positive value of the parameter {@code s} is interpreted as a
     * difference in relation to the number of nearest neighbors considered (i.e.
     * {@code s = k + |s|}).
     */
    private int s = DEFAULT_S;

    /**
     * Parameter {@code alpha}. The default value is {@value #DEFAULT_ALPHA}.
     */
    private double alpha = DEFAULT_ALPHA;

    /**
     * Constructs a new single-threaded weighted kNN classifier utilizing Macleod's
     * weighting function, with the default number of nearest neighbors
     * ({@link KNNClassifier#k k}) and default values of parameters
     * ({@code s = 0, alpha = 1}).
     */
    public MacleodKNNClassifier() {
    }

    /**
     * Constructs a new single-threaded weighted kNN classifier that uses Macleod's
     * weighting function, with the specified number of nearest neighbors
     * ({@link KNNClassifier#k k}) and default values of parameters
     * ({@code s = k, alpha = 1}).
     * 
     * @param k number of nearest neighbors, must be {@code >= 1}
     */
    public MacleodKNNClassifier(int k) {
        super(k);
    }

    /**
     * Constructs a new weighted kNN classifier that uses Macleod's weighting
     * function, with the specified number of nearest neighbors
     * ({@link KNNClassifier#k k}), default values of parameters
     * ({@code s = k, alpha = 1}), and number of threads ({@code tnumber}).
     * 
     * @param k       the number of nearest neighbors, must be {@code >= 1}
     * @param tnumber the number of threads
     */
    public MacleodKNNClassifier(int k, int tnumber) {
        super(k, tnumber);
    }

    /**
     * Constructs a new single-threaded weighted kNN classifier that uses Macleod's
     * weighting function, with the specified number of nearest neighbors
     * ({@code k}) and parameter values ({@code s, alpha}).
     * 
     * @param k     the number of nearest neighbors, must be {@code >= 1}
     * @param s     the value of the parameter {@code s}
     * @param alpha the value of the parameter {@code alpha}, must be {@code >= 0}
     */
    public MacleodKNNClassifier(int k, int s, double alpha) {
        super(k);
        this.setS(s);
        this.setAlpha(alpha);
    }
    
    /**
     * Constructs a new weighted kNN classifier that uses Macleod's weighting
     * function, with the specified number of nearest neighbors ({@code k}),
     * parameter values ({@code s, alpha}), and number of threads ({@code tnumber}).
     * 
     * @param k       the number of nearest neighbors, must be {@code >= 1}
     * @param s       the value of the parameter {@code s}
     * @param alpha   the value of the parameter {@code alpha}, must be {@code >= 0}
     * @param tnumber the number of threads
     */
    public MacleodKNNClassifier(int k, int s, double alpha, int tnumber) {
        super(k, tnumber);
        this.setS(s);
        this.setAlpha(alpha);
    }

    /**
     * Constructs a new single-threaded weighted kNN classifier that uses Macleod's
     * weighting function, with the given distance measure ({@code distance}) and
     * with the default number of nearest neighbors ({@link KNNClassifier#k k}), and
     * default values of parameters ({@code s = 0, alpha = 1}).
     * 
     * @param distance the distance measure
     */
    public MacleodKNNClassifier(Distance distance) {
        super(distance);
    }
    
    /**
     * Constructs a new single-threaded weighted kNN classifier that uses Macleod's
     * weighting function, with the specified distance measure ({@code distance}),
     * number of nearest neighbors ({@code k}), and default values of parameters
     * ({@code s = k, alpha = 1}).
     * 
     * @param distance the distance measure
     * @param k        the number of nearest neighbors, must be {@code >= 1}
     */
    public MacleodKNNClassifier(Distance distance, int k) {
        super(distance, k);
    }

    /**
     * Constructs a new weighted kNN classifier that uses Macleod's weighting
     * function, with the specified distance measure ({@code distance}), number of
     * nearest neighbors ({@code k}), default values of parameters
     * ({@code s = k, alpha = 1}), and number of threads ({@code tnumber}).
     * 
     * @param distance the distance measure
     * @param k        the number of nearest neighbors, must be {@code >= 1}
     * @param tnumber  the number of threads
     */
    public MacleodKNNClassifier(Distance distance, int k, int tnumber) {
        super(distance, k, tnumber);
    }
    
    /**
     * Constructs a new single-threaded weighted kNN classifier that uses Macleod's
     * weighting function, with the specified distance measure ({@code distance}),
     * number of nearest neighbors ({@code k}), and parameter values
     * ({@code s, alpha}).
     * 
     * @param distance distance measure
     * @param k        number of nearest neighbors, must be {@code >= 1}
     * @param s        the value of the parameter {@code s}
     * @param alpha    the value of the parameter {@code alpha}, must be
     *                 {@code >= 0}
     */
    public MacleodKNNClassifier(Distance distance, int k, int s, double alpha) {
        super(distance, k);
        this.setS(s);
        this.setAlpha(alpha);
    }

    /**
     * Constructs a new weighted kNN classifier that uses Macleod's weighting
     * function, with the specified distance measure ({@code distance}), number of
     * nearest neighbors ({@code k}), parameter values ({@code s, alpha}), and
     * number of threads ({@code tnumber}).
     * 
     * @param distance the distance measure
     * @param k        the number of nearest neighbors, must be {@code >= 1}
     * @param s        the value of the parameter {@code s}
     * @param alpha    the value of the parameter {@code alpha}, must be
     *                 {@code >= 0}
     * @param tnumber  the number of threads
     */
    public MacleodKNNClassifier(Distance distance, int k, int s, double alpha, int tnumber) {
        super(distance, k, tnumber);
        this.setS(s);
        this.setAlpha(alpha);
    }

    /**
     * Returns the value of parameter {@code s}.
     * 
     * @return the value of parameter {@code s}
     */
    public int getS() {
        return s;
    }

    /**
     * Sets the value of parameter {@code s}. When classifying, it is lower bounded
     * by the number of nearest neighbors to consider ({@code k}).
     * 
     * <p>
     * A non-positive value of the parameter {@code s} is interpreted as a
     * difference in relation to the number of nearest neighbors considered (i.e.
     * {@code s = k + |s|}).
     * 
     * @param s the new value
     */
    public void setS(int s) {
        this.s = s;
    }

    /**
     * Returns the value of parameter {@code alpha}.
     * 
     * @return the value of parameter {@code alpha}
     */
    public double getAlpha() {
        return alpha;
    }

    /**
     * Sets the value of parameter {@code alpha}. It must be {@code >= 0}.
     * 
     * @param alpha the new value, must be {@code >= 0}
     * 
     * @throws IllegalArgumentException if {@code alpha < 0}
     */
    public void setAlpha(double alpha) {
        if (alpha < 0)
            throw new IllegalArgumentException("Invalid alpha: " + alpha + " (must be >= 0)");
        this.alpha = alpha;
    }

    /**
     * Finds the best label among the nearest neighbors. Weights are calculated as
     * defined by Macleod.
     * 
     * @param list sorted list of the nearest neighbors
     * @return the best label
     */
    @Override
    protected double getBestLabel(SortedList<TimeSeries> list) {

        LinkedDistanceNode<TimeSeries> firstNode = list.getFirst();
        LinkedDistanceNode<TimeSeries> sNode = list.getLast();

        double sDist = sNode.distance;
        double diff = sDist - firstNode.distance;

        double bestLabel;
        int index = 1;
        int k = Math.min(this.getK(), list.getCount());

        if (diff == 0) {

            LinkedDistanceNode<TimeSeries> node = firstNode;

            Map<Double, Integer> neighbors = new HashMap<>();

            bestLabel = node.obj.getLabel();
            int bestWeight = 1;

            neighbors.put(bestLabel, bestWeight);
            node = node.next;

            while (node != null && index < k) {

                double label = node.obj.getLabel();
                
                int weight = neighbors.merge(label, 1, Integer::sum);
                
                if (weight > bestWeight) {
                    bestLabel = label;
                    bestWeight = weight;
                }

                node = node.next;
                index++;
                
            }

        }

        else {

            LinkedDistanceNode<TimeSeries> node = firstNode;

            Map<Double, Double> neighbors = new HashMap<>();

            double alpha = this.getAlpha();

            double alfaDiff = alpha * diff;
            diff *= (1 + alpha);

            bestLabel = firstNode.obj.getLabel();
            double bestWeight = (sDist - node.distance + alfaDiff) / diff;

            neighbors.put(bestLabel, bestWeight);
            node = node.next;

            while (node != null && index < k) {

                double label = node.obj.getLabel();
                double weight = (sDist - node.distance + alfaDiff) / diff;

                weight = neighbors.merge(label, weight, Double::sum);

                if (weight > bestWeight) {
                    bestLabel = label;
                    bestWeight = weight;
                }

                node = node.next;
                index++;
                
            }
            
        }

        return bestLabel;
        
    }
    
    /**
     * Returns the best labels evaluated across the first {@code i} nearest
     * neighbors in {@code list}, for each {@code i} in the range
     * {@code [1, k]}.
     *
     * @param list the sorted list of nearest neighbors
     * @return an array of best labels evaluated over the first {@code i} nearest
     *         neighbors, for each {@code i} in {@code [1, k]}
     */
    protected double[] getBestLabels(SortedList<TimeSeries> list) {
        
        LinkedDistanceNode<TimeSeries> node = list.getFirst();
        
        final int k = this.getK();          // the number of nearest neighbors that should be considered
        final int count = list.getCount();  // the actual number of nearest neighbors (up to s)

        final int s = this.getS();
        final int sdiff = s <= 0 ? - s : Math.max(k, s) - k;
        
        final double alpha = this.getAlpha();
        
        List<Map<Double, Double>> neighbors = new ArrayList<>(k);
        
        double[] bestLabels = new double[k];
        double[] bestWeights = new double[k];

        double label = node.obj.getLabel();
        
        for (int i = 0; i < k; i++) {
            
            Map<Double, Double> hmap = new HashMap<>();
            hmap.put(label, 1d);
            neighbors.add(hmap);
            
            bestLabels[i] = label;
            bestWeights[i] = 1;
            
        }

        double d1 = node.distance;
        
        node = node.next;
        int index = 1;

        while (node != null) {

            label = node.obj.getLabel();
            
            double di = node.distance;
            
            LinkedDistanceNode<TimeSeries> noden = node;
            
            for (int n = index; n < count; n++) {
                
                LinkedDistanceNode<TimeSeries> nodes = noden;
                int i = 1;
                while (i <= sdiff && n + i < count) {
                    nodes = nodes.next;
                    i++;
                }
                
                double ds = nodes.distance;
                double diff = ds - d1;
                
                double weight = diff == 0 ? 1 : ((ds - di) + alpha * diff) / ((1 + alpha) * diff);
                
                double weightSum = neighbors.get(n).merge(label, weight, Double::sum);
               
                if (weightSum > bestWeights[n]) {
                    bestLabels[n] = label;
                    bestWeights[n] = weightSum;
                }
                
                noden = noden.next;
                
            }

            node = node.next;
            index++;
            
        }

        // if there is less than k nearest neighbors
        // the best label is determined based on the available number of nearest neighbors
        if (count < k) {
            double bestLabel = bestLabels[count - 1];
            for (int i = count; i < k; i++)
                bestLabels[i] = bestLabel;
        }
        
        return bestLabels;
        
    }
    
    @Override
    public void fit(Dataset trainset) throws Exception {
        super.fit(trainset);
        int max = this.getS();
        int k = this.getK();
        if (max <= 0)
            max = k - max;
        else if (max < k)
            max = k;
        findKNeighbors(trainset, max);
    }

    /**
     * @throws EmptyDatasetException           if the training set is empty
     * @throws IncomparableTimeSeriesException if the series is incomparable with a
     *                                         series from the training set
     * @throws InterruptedException            if the current thread has been
     *                                         interrupted
     */
    @Override
    public double classify(TimeSeries series) throws Exception {

        EmptyDatasetException.check(trainset);

        int max = this.getS();
        int k = this.getK();
        if (max <= 0)
            max = k - max;
        else if (max < k)
            max = k;

        // sorted list of k nearest neighbors
        SortedList<TimeSeries> list;

        double label;

        // if the sorted list of nearest neighbors exists
        if (kNeighbors != null)
            list = kNeighbors.get(series.getIndex());

        // if the sorted list of nearest neighbors doesn't exist
        else {

            int tnumber = ThreadUtils.getThreadLimit(this.getNumberOfThreads());

            if (tnumber < 2) {
                list = new SortedList<TimeSeries>(max);
                double[] dists = findDistances(series, trainset);
                for (int i = 0; i < trainset.size(); i++)
                    list.add(trainset.get(i), dists[i]);
            }
            else
                list = findSortedDistancesMultithreaded(series, trainset, max, tnumber);

        }

        if (Thread.interrupted())
            throw new InterruptedException();
        
        if (max > 1)
            label = getBestLabel(list);
        else
            label = list.getFirst().obj.getLabel();

        return label;

    }

    /**
     * Sets the parameters of the specified classifier to be equal to the parameters
     * of this classifier.
     * 
     * @param copy the classifier whose parameters are to be set
     * @param deep indicates whether a deep copy should be made
     */
    protected void init(MacleodKNNClassifier copy, boolean deep) {
        super.init(copy, deep);
        copy.setS(this.getS());
        copy.setAlpha(this.getAlpha());
    }
    
    @Override
    public Object makeACopy(boolean deep) {
        MacleodKNNClassifier copy = new MacleodKNNClassifier();
        init(copy, deep);
        return copy;
    }
    
    @Override
    public String toString() {
        return super.toString() + ", s=" + getS() + ", alpha=" + getAlpha();
    }

}
