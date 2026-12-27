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

import com.ancientprogramming.fixedformat4j.format.data.FixedFormatNumberData;
import com.ancientprogramming.fixedformat4j.annotation.Sign;
import com.ancientprogramming.fixedformat4j.format.FormatInstructions;
import com.ancientprogramming.fixedformat4j.format.data.FixedFormatDecimalData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Base class for formatting decimal data
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.0.0
 */
public abstract class AbstractDecimalFormatter<T extends Number> extends AbstractNumberFormatter<T> {

  private static final Logger LOG = LoggerFactory.getLogger(AbstractDecimalFormatter.class);

  /** {@inheritDoc} */
  public String asString(T obj, FormatInstructions instructions) {
    FixedFormatDecimalData decimalData = instructions.getFixedFormatDecimalData();
    int decimals = decimalData.getDecimals();
    BigDecimal value = obj == null ? BigDecimal.ZERO
        : obj instanceof BigDecimal ? (BigDecimal) obj : BigDecimal.valueOf(obj.doubleValue());
    RoundingMode roundingMode = decimalData.getRoundingMode();
    BigDecimal roundedValue = value.setScale(decimals, roundingMode);
    if (LOG.isDebugEnabled()) {
      LOG.debug("Value before rounding = '{}', value after rounding = '{}', decimals = {}, rounding mode = {}", value, roundedValue, decimals, roundingMode);
    }

    // toPlainString is locale-independent: '.' separator, no grouping, no exponent.
    // After setScale the fraction part is exactly 'decimals' digits (absent when decimals == 0).
    String rawString = roundedValue.toPlainString();
    int separatorIdx = rawString.indexOf('.');
    String beforeDelimiter = separatorIdx < 0 ? rawString : rawString.substring(0, separatorIdx);
    String afterDelimiter = separatorIdx < 0 ? "" : rawString.substring(separatorIdx + 1);

    String result = decimalData.isUseDecimalDelimiter() && separatorIdx >= 0
        ? beforeDelimiter + decimalData.getDecimalDelimiter() + afterDelimiter
        : beforeDelimiter + afterDelimiter;
    if (LOG.isDebugEnabled()) {
      LOG.debug("result[{}]", result);
    }
    return result;
  }

  protected final String resolveDecimalString(String string, FormatInstructions instructions) {
    String toConvert = getStringToConvert(string, instructions);
    return "".equals(toConvert) ? "0" : toConvert;
  }

  protected String getStringToConvert(String string, FormatInstructions instructions) {
    String number = string;
    boolean applyNegativeSign = false;
    final Character negativeSignChar = negativeSign(instructions);
    if (negativeSignChar != null && number.startsWith(negativeSignChar.toString())) {
      number = number.substring(1);
      applyNegativeSign = true;
    }
    String converted = placeDecimalPoint(number, instructions.getFixedFormatDecimalData());
    return applyNegativeSign ? "-".concat(converted) : converted;
  }

  /** {@link Sign} hands a negative number over with a leading '-', whatever sign character the data uses. */
  private static Character negativeSign(FormatInstructions instructions) {
    FixedFormatNumberData numberData = instructions.getFixedFormatNumberData();
    return numberData.getSigning() == Sign.NOSIGN ? numberData.getNegativeSign() : Character.valueOf('-');
  }

  private static String placeDecimalPoint(String number, FixedFormatDecimalData decimalData) {
    char delimiter = decimalData.getDecimalDelimiter();
    boolean hasDelimiter = decimalData.isUseDecimalDelimiter() && number.indexOf(delimiter) >= 0;
    String digits = hasDelimiter ? removeChar(number, delimiter) : number;
    int decimals = decimalData.getDecimals();
    if (digits.isEmpty() && hasDelimiter || isAllZeros(digits)) {
      return digits;
    }
    if (hasDelimiter) {
      return number.replace(delimiter, '.');
    }
    if (decimals <= 0) {
      return digits;
    }
    String padded = digits.length() < decimals ? "0".repeat(decimals - digits.length()) + digits : digits;
    int pivot = padded.length() - decimals;
    return padded.substring(0, pivot) + '.' + padded.substring(pivot);
  }

  private static boolean isAllZeros(String s) {
    if (s.isEmpty()) {
      return false;
    }
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) != '0') {
        return false;
      }
    }
    return true;
  }

  private static String removeChar(String s, char ch) {
    if (s.indexOf(ch) < 0) return s;
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) != ch) sb.append(s.charAt(i));
    }
    return sb.toString();
  }
}
