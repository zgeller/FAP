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

package fap.distance;

import fap.data.TimeSeries;
import fap.exception.IncomparableTimeSeriesException;

/**
 * Minkowski (Lp) distance measure. Time series must be of the same length (n):
 * 
 * <blockquote> <img src="doc-files/MinkowskiDistance-1.png"> </blockquote>
 * 
 * <p>
 * <b>Note:</b>
 * <ul>
 *  <li> The defaul value of {@code p} is {@value #DEFAULT_P}.
 * </ul>
 * 
 * @author Zoltán Gellér
 * @version 2026.11.30.
 * @see AbstractCopyableDistance
 */
public class MinkowskiDistance extends AbstractCopyableDistance {

    private static final long serialVersionUID = 1L;
    
    /**
     * The default value of the parameter {@code p} ({@value}).
     */
    public static final double DEFAULT_P = 2;

    /**
     * The {@code p} parameter. The default value is {@value #DEFAULT_P}.
     */
    private double p = DEFAULT_P;

    /**
     * Constructs a default Minkowski (Lp) distance measure.
     */
    public MinkowskiDistance() {
    }

    /**
     * Constructs a default Minkowski (Lp) distance measure, specifying whether
     * calculated distances should be stored in memory for reuse.
     * 
     * @param storing {@code true} if calculated distances should be stored in
     *                memory for reuse
     */
    public MinkowskiDistance(boolean storing) {
        super(storing);
    }
    
    /**
     * Constructs a new Minkowski (Lp) distance measure with the specified value of
     * {@code p}.
     * 
     * @param p the value of p
     */
    public MinkowskiDistance(double p) {
        this.setP(p);
    }
    
    /**
     * Constructs a new Minkowski (Lp) distance measure with the specified value of
     * {@code p}, and sets whether to store distances.
     * 
     * @param p       the value of p
     * @param storing {@code true} if storing distances should be enabled
     */
    public MinkowskiDistance(double p, boolean storing) {
        super(storing);
        this.setP(p);
    }

    /**
     * Sets the value of the parameter {@code p}.
     * 
     * @param p the value of {@code p}
     */
    public void setP(double p) {
        
        if (this.p != p) {
            this.clearStorage();
            this.p = p;
        }
        
    }

    /**
     * Returns the value of the parameter {@code p}.
     * 
     * @return the value of {@code p}
     */
    public double getP() {
        return this.p;
    }

    /**
     * @throws IncomparableTimeSeriesException if the time series are not the same
     *                                         length
     */
    @Override
    public double distance(TimeSeries series1, TimeSeries series2) throws IncomparableTimeSeriesException {

        // try to recall the distance
        Double recall = this.recall(series1, series2);
        if (recall != null)
            return recall;
        
        int len = IncomparableTimeSeriesException.checkLength(series1, series2);

        double distance = 0;
        
        double p = this.getP();

        for (int i = 0; i < len; i++) {
            
            double y1 = series1.getY(i);
            double y2 = series2.getY(i);

            double tmp = Math.abs(y1 - y2);

            if (p == Double.POSITIVE_INFINITY)
                distance = Math.max(distance, tmp);
            else
                distance += Math.pow(tmp, p);
            
        }

        if (p < Double.POSITIVE_INFINITY)
            distance = Math.pow(distance, 1 / p);

        // save the distance into the memory
        this.store(series1, series2, distance);
        
        return distance;

    }

    /**
     * Initializes the specified distance measure with the common data structures of this
     * distance.
     * 
     * @param copy the distance measure whose data structures is to be initialized
     */
    protected void init(MinkowskiDistance copy, boolean deep) {
        super.init(copy, deep);
        copy.setP(this.getP());
    }
    
    @Override
    public Object makeACopy(boolean deep) {
        MinkowskiDistance copy = new MinkowskiDistance();
        init(copy, deep);
        return copy;
    }
    
    @Override
    public String toString() {
        return super.toString() + ", p=" + getP();
    }

}
