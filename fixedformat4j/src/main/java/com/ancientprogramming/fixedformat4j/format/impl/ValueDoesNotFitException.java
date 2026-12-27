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
import com.ancientprogramming.fixedformat4j.format.FormatInstructions;

import java.lang.reflect.Method;

import static java.lang.String.format;

/**
 * Signals that a value has more characters than its field can hold. Formatters do not know which
 * field they write, so the export code adds the getter with {@link #on(Method)}.
 *
 * @since 1.10.0
 */
class ValueDoesNotFitException extends FixedFormatException {

  ValueDoesNotFitException(Object value, int needed, int length) {
    super(format("%s does not fit: %d characters needed, but the field length is %d", value, needed, length));
  }

  /**
   * Aligns {@code text} in its field, or throws when it is longer than the field.
   */
  static String alignOrThrow(Object value, String text, FormatInstructions instructions) {
    if (text != null && text.length() > instructions.getLength()) {
      throw new ValueDoesNotFitException(value, text.length(), instructions.getLength());
    }
    return instructions.getAlignment().apply(text, instructions.getLength(), instructions.getPaddingChar());
  }

  FixedFormatException on(Method getter) {
    return new FixedFormatException(
        format("could not export %s: %s", RepeatingFieldSupport.fieldLabel(getter), getMessage()), this);
  }
}
