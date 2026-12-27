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
package com.ancientprogramming.fixedformat4j.annotation;

import com.ancientprogramming.fixedformat4j.format.FormatInstructions;

/**
 * Sign defines where to place a sign defining a positive or negative number.
 * Is to be used in formatters operating numbers.
 * 
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.1.0
 */
public enum Sign {

  /**
   * Doesn't do anything with signs.
   * This just delegate to the {@link Align} defined in {@link FormatInstructions}.
   */
  NOSIGN {
    /** {@inheritDoc} */
    public String apply(String value, FormatInstructions instructions) {
      return instructions.getAlignment().apply(value, instructions.getLength(), instructions.getPaddingChar());
    }

    /** {@inheritDoc} */
    public String remove(String value, FormatInstructions instructions) {
      String result =  instructions.getAlignment().remove(value, instructions.getPaddingChar());
      if (result.isEmpty()) {
        result = "0";
      }
      return result;

    }
  },

  /**
   * Prepend the sign to the string
   */
  PREPEND {
    /** {@inheritDoc} */
    public String apply(String value, FormatInstructions instructions) {
      String sign;
      if (value != null && !value.isEmpty() && value.charAt(0) == '-') {
        sign = signOf(instructions.getFixedFormatNumberData().getNegativeSign());
        value = value.substring(1);
      } else {
        sign = signOf(instructions.getFixedFormatNumberData().getPositiveSign());
      }
      String result = instructions.getAlignment().apply(value, instructions.getLength(), instructions.getPaddingChar());
      return sign + makeRoomForSign(result, instructions);
    }

    /** {@inheritDoc} */
    public String remove(String value, FormatInstructions instructions) {
      if (value == null || value.isEmpty()) {
        return "0";
      }
      return withoutSign(value, value.charAt(0), value.substring(1), instructions);
    }
  },

  /**
   * Append the sign to the string
   */
  APPEND {
    /** {@inheritDoc} */
    public String apply(String value, FormatInstructions instructions) {
      String sign;
      if (value != null && !value.isEmpty() && value.charAt(0) == '-') {
        sign = signOf(instructions.getFixedFormatNumberData().getNegativeSign());
        value = value.substring(1);
      } else {
        sign = signOf(instructions.getFixedFormatNumberData().getPositiveSign());
      }
      String result = instructions.getAlignment().apply(value, instructions.getLength(), instructions.getPaddingChar());
      return makeRoomForSign(result, instructions) + sign;

    }
    /** {@inheritDoc} */
    public String remove(String value, FormatInstructions instructions) {
      if (value == null || value.isEmpty()) {
        return "0";
      }
      int last = value.length() - 1;
      return withoutSign(value, value.charAt(last), value.substring(0, last), instructions);
    }
  };

  /**
   * Frees one slot in the aligned string for the sign character by removing a single character
   * from the padded side: the first character for {@link Align#RIGHT} (padding sits on the left),
   * the last character for {@link Align#LEFT} (padding sits on the right). When the value fills
   * the entire field width, a value character is sacrificed — the sign always wins the slot.
   */
  private static String makeRoomForSign(String aligned, FormatInstructions instructions) {
    if (instructions.getAlignment() == Align.LEFT) {
      return aligned.substring(0, aligned.length() - 1);
    }
    return aligned.substring(1);
  }

  private static String signOf(char sign) {
    return String.valueOf(sign);
  }

  /**
   * Returns the number with a leading '-' when it is negative, whatever sign character the data uses.
   * A digit in the sign position that is not a configured sign means that the sign is missing; the
   * whole value is then the number. Zero never keeps a sign, and any other unknown character is kept
   * in front of the number so that parsing it fails.
   */
  private static String withoutSign(String value, char sign, String unsigned, FormatInstructions instructions) {
    boolean positive = instructions.getFixedFormatNumberData().getPositiveSign().equals(sign);
    boolean negative = instructions.getFixedFormatNumberData().getNegativeSign().equals(sign);
    boolean signIsMissing = !positive && !negative && Character.isDigit(sign);
    String number = instructions.getAlignment().remove(signIsMissing ? value : unsigned, instructions.getPaddingChar());
    if (number.isEmpty() || "0".equals(number)) {
      return "0";
    }
    if (positive || signIsMissing) {
      return number;
    }
    return (negative ? '-' : sign) + number;
  }


  /**
   * Applies the sign to {@code value} according to this strategy, padding the result to the
   * length specified in {@code instructions}.
   *
   * @param value        the raw numeric string (may include a leading {@code -})
   * @param instructions the formatting instructions for the field
   * @return the sign-formatted string padded to the required length
   */
  public abstract String apply(String value, FormatInstructions instructions);

  /**
   * Strips the sign character from {@code value} and returns the bare numeric string.
   *
   * @param value        the field value as read from the fixed-width record
   * @param instructions the formatting instructions for the field
   * @return the numeric string with the sign and padding removed
   */
  public abstract String remove(String value, FormatInstructions instructions);
}
