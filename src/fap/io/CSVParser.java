/*   
 * Copyright 2013-2026 Aleksa Todorović, Zoltán Gellér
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

package fap.io;

/**
 * Parses comma (or any other character)-separated values and produces values.
 * Has interface similar to Iterator.
 * 
 * @author Aleksa Todorović, Zoltán Gellér
 * @version 2026.12.02.
 */
public class CSVParser {

    /**
     * The default separator.
     */
    public static final char DEFAULT_SEPARATOR = ',';
    
    /**
     * The string with contains {@code separator}-separated values.
     */
    private String values;

    /**
     * The character used to separate values. The default value is "{@value #DEFAULT_SEPARATOR}".
     */
    private char separator = DEFAULT_SEPARATOR;

    /**
     * The current parsing position.
     */
    private int position = 0;

    /**
     * The last parsed value.
     */
    private String lastValue;

    /**
     * Constructs a new {@code CSVParser} for the given string ({@code values}) that contains 
     * "{@value #DEFAULT_SEPARATOR}"-separated values.
     * 
     * @param values the string of "{@value #DEFAULT_SEPARATOR}"-separated values
     */
    public CSVParser(String values) {
        this.values = values;
    }

    /**
     * Constructs a new {@code CSVParser} for the given string ({@code values}) that
     * contains {@code separator}-separated values.
     * 
     * @param values    the string of {@code separator}-separated values
     * @param separator the separator character
     */
    public CSVParser(String values, char separator) {
        this.values = values;
        this.separator = separator;
    }

    /**
     * Checks if there is another value available to read from the string.
     * 
     * @return {#code true} if there is another value available, {@code false} otherwise
     */
    public boolean hasNextValue() {
        
        while ((position < values.length()) && (values.charAt(position) == separator)) {
            ++position;
        }

        int firstPosition = position;
        while ((position < values.length()) && (values.charAt(position) != separator)) {
            ++position;
        }

        if (position == firstPosition) {
            return false;
        } else {
            lastValue = values.substring(firstPosition, position);
            return true;
        }
        
    }

    /**
     * Returns the last value successfully parsed from the string.
     * 
     * @return the last value successfully parsed
     */
    public String nextValue() {
        return lastValue;
    }

    /**
     * Returns the current parsing position.
     * 
     * @return the current parsing position
     */
    public int getPosition() {
        return position;
    }

}
