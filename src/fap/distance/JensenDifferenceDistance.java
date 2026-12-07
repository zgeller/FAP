/*   
 * Copyright 2025-2026 Zoltán Gellér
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
 * Jensen difference (information radius, Jensen-Shanon divergence) distance measure. 
 * Time series must be the same length (n) and non-negative:
 *
 * <blockquote> <img src="doc-files/JensenDifferenceDistance-1.png">
 * </blockquote>
 * 
 * <ul>
 *  <li> {@code 0*ln(0)} is treated as 0 (see [2]).
 * </ul>
 * 
 * <p>
 * References:
 * <ol>
 *  <li> I.J. Taneja, On Generalized Information Measures and Their Applications,
 *       in: Adv. Electron. Electron Phys., 1989: pp. 327–413.
 *       <a href="https://doi.org/10.1016/S0065-2539(08)60580-6">
 *          https://doi.org/10.1016/S0065-2539(08)60580-6</a>.
 *  <li> S.-H. Cha, Comprehensive Survey on Distance/Similarity Measures between
 *       Probability Density Functions, Int. J. Math. Model. Methods Appl. Sci. 1
 *       (2007) 300–307. 
 *       <a href="http://www.gly.fsu.edu/~parker/geostats/Cha.pdf">
 *          http://www.gly.fsu.edu/~parker/geostats/Cha.pdf</a>.
 *  <li> H.A. Abu Alfeilat, A.B.A. Hassanat, O. Lasassmeh, A.S. Tarawneh, M.B.
 *       Alhasanat, H.S. Eyal Salman, V.B.S. Prasath, Effects of Distance Measure
 *       Choice on K-Nearest Neighbor Classifier Performance: A Review, Big Data. 7
 *       (2019) 221–248. 
 *       <a href="https://doi.org/10.1089/big.2018.0175">
 *          https://doi.org/10.1089/big.2018.0175</a>.
 *  <li> A. Levy, B.R. Shalom, M. Chalamish, A guide to similarity measures
 *       and their data science applications, J. Big Data. 12 (2025) 188. 
 *       <a href="https://doi.org/10.1186/s40537-025-01227-1">
 *          https://doi.org/10.1186/s40537-025-01227-1</a>.
 * </ol>
 * 
 * @author Zoltán Gellér
 * @version 2026.07.06.
 * @see AbstractCopyableDistance
 */
public class JensenDifferenceDistance extends AbstractCopyableDistance {

    private static final long serialVersionUID = 1L;
    
    /**
     * Constructs a new Jensen difference (information radius) distance measure.
     */
    public JensenDifferenceDistance() {
    }

    /**
     * Constructs a new Jensen difference (information radius) distance measure,
     * specifying whether calculated distances should be stored in memory for reuse.
     * 
     * @param storing {@code true} if calculated distances should be stored in
     *                memory for reuse
     */
    public JensenDifferenceDistance(boolean storing) {
        super(storing);
    }

    /**
     * @throws IncomparableTimeSeriesException if the time series are not the same
     *                                         length
     */
    @Override
    public double distance(TimeSeries series1, TimeSeries series2) {
        
        // try to recall the distance
        Double recall = this.recall(series1, series2);
        if (recall != null)
            return recall;
        
        int len = IncomparableTimeSeriesException.checkLength(series1, series2);
        
        double distance = 0;
        
        for (int i = 0; i < len; i++) {

            double y1 = series1.getY(i);
            double y2 = series2.getY(i);

            double tmp = 0;
            
            if (y1 != 0)
                tmp = y1 * Math.log(y1);
            
            if (y2 != 0)
                tmp += y2 * Math.log(y2);
            
            tmp /= 2;

            double mean = (y1 + y2) / 2;
            
            if (mean != 0)
                tmp -= mean * Math.log(mean);
            
            distance += tmp;

        }
        
        // save the distance into the memory
        this.store(series1, series2, distance);
        
        return distance;
        
    }

    @Override
    public Object makeACopy(boolean deep) {
        JensenDifferenceDistance copy = new JensenDifferenceDistance();
        init(copy, deep);
        return copy;
    }
    
}
