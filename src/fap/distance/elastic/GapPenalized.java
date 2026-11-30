/*   
 * Copyright 2024 Zoltán Gellér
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

package fap.distance.elastic;

/**
 * Declares getters and setters for the parameters of ERP-based distance
 * measures.
 * 
 * @author Zoltán Gellér
 * @version 2026.11.30.
 */
public interface GapPenalized {

    /**
     * The default value of the parameter {@code g}, used to calculate the penalty
     * for gaps ({@value}).
     */
    public static final double DEFAULT_G = 0;
    
    /**
     * Returns the value used to calculate the penalty for gaps.
     * 
     * @return the value used to calculate the penalty for gaps
     */
    public double getG();
    
    /**
     * Sets the value that is to be used to calculate the penalty for gaps.
     * 
     * @param g the value that is to be used to calculate the penalty for gaps
     */
    public void setG(double g);
    
}
