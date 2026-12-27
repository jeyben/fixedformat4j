/*
 * Copyright 2004 the original author or authors.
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
package com.ancientprogramming.fixedformat4j.format.impl;

import com.ancientprogramming.fixedformat4j.annotation.Align;
import com.ancientprogramming.fixedformat4j.annotation.Sign;
import com.ancientprogramming.fixedformat4j.format.AbstractFixedFormatter;
import com.ancientprogramming.fixedformat4j.format.FormatInstructions;

/**
 * Apply signing to values
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.1.0
 */
public abstract class AbstractNumberFormatter<T> extends AbstractFixedFormatter<T> {

  /**
   * Override and applies signing instead of align.
   *
   * @param value the value
   * @param instructions the instructions
   * @return the parsed object
   */
  public T parse(String value, FormatInstructions instructions) {
    T result = null;
    if (value != null) {
      Sign signing = instructions.getFixedFormatNumberData().getSigning();
      String rawString = signing.remove(value, instructions);
      result = asObject(rawString, instructions);
    }
    return result;
  }

  /**
     * Override and applies signing instead of align.
     *
     * @param obj the object to format
     * @param instructions the instructions
     * @return the raw value
     * @throws com.ancientprogramming.fixedformat4j.exception.FixedFormatException if the number does
     *         not fit in the field, so that cutting it would write a different number (since 1.10.0)
     */
    public String format(T obj, FormatInstructions instructions) {
      String number = asString(obj, instructions);
      assertFits(obj, number, instructions);
      return instructions.getFixedFormatNumberData().getSigning().apply(number, instructions);
    }

  private static void assertFits(Object obj, String number, FormatInstructions instructions) {
    if (number == null) {
      return;
    }
    boolean signed = instructions.getFixedFormatNumberData().getSigning() != Sign.NOSIGN;
    String unsigned = signed && number.startsWith("-") ? number.substring(1) : number;
    int needed = unsigned.length() + (signed ? 1 : 0);
    int excess = needed - instructions.getLength();
    if (excess <= 0 || isZero(unsigned) || onlyLeadingZerosAreCut(unsigned, excess, instructions)) {
      return;
    }
    throw new NumberDoesNotFitException(obj, needed, instructions.getLength());
  }

  private static boolean isZero(String number) {
    return number.chars().noneMatch(c -> Character.isLetterOrDigit(c) && c != '0');
  }

  private static boolean onlyLeadingZerosAreCut(String number, int excess, FormatInstructions instructions) {
    return instructions.getAlignment() == Align.RIGHT
        && number.chars().limit(excess).allMatch(c -> c == '0');
  }

  protected final String valueOrNull(T obj) {
    return obj != null ? String.valueOf(obj) : null;
  }
}
