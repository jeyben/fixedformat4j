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

import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.AbstractFixedFormatter;
import com.ancientprogramming.fixedformat4j.format.FormatInstructions;
import com.ancientprogramming.fixedformat4j.format.data.FixedFormatBooleanData;

/**
 * Formatter for {@link Boolean} data
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.0.0
 */
public class BooleanFormatter extends AbstractFixedFormatter<Boolean> {

  /**
   * {@inheritDoc}
   *
   * @throws com.ancientprogramming.fixedformat4j.exception.FixedFormatException if the formatted
   *         value is longer than the field (since 1.10.0)
   */
  @Override
  public String format(Boolean value, FormatInstructions instructions) {
    return ValueDoesNotFitException.alignOrThrow(value, asString(value, instructions), instructions);
  }

  /** {@inheritDoc} */
  public Boolean asObject(String string, FormatInstructions instructions) throws FixedFormatException {
    Boolean result = false;
    if (string != null && !string.isEmpty()) {
      FixedFormatBooleanData booleanData = instructions.getFixedFormatBooleanData();
      if (booleanData.getTrueValue().equals(string)) {
        result = true;
      } else if (booleanData.getFalseValue().equals(string)) {
        result = false;
      } else {
        throw new FixedFormatException(String.format("Could not convert string[%s] to boolean value according to booleanData[%s]", string, booleanData));
      }
    }
    return result;
  }

  /** {@inheritDoc} */
  public String asString(Boolean obj, FormatInstructions instructions) {
    FixedFormatBooleanData booleanData = instructions.getFixedFormatBooleanData();
    return Boolean.TRUE.equals(obj) ? booleanData.getTrueValue() : booleanData.getFalseValue();
  }

}
