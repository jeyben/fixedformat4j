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

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Formatter for {@link java.util.Date} data.
 * The formatting and parsing is perfomed by using an instance of the {@link SimpleDateFormat} class.
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.0.0
 */
public class DateFormatter extends AbstractPatternFormatter<Date> {

  private static final ThreadLocal<Map<String, SimpleDateFormat>> FORMATTER_CACHE =
      ThreadLocal.withInitial(HashMap::new);

  private static final ThreadLocal<Map<String, SimpleDateFormat>> STRICT_FORMATTER_CACHE =
      ThreadLocal.withInitial(HashMap::new);

  @Override
  protected int computeFormattedLengthForPattern(String pattern) {
    return getFormatter(pattern).format(new Date(0)).length();
  }

  /** {@inheritDoc} */
  public Date asObject(String string, FormatInstructions instructions) throws FixedFormatException {
    Date result = null;

    if (string != null && !string.isEmpty()) {
      try {
        result = parseExisting(string, instructions.getFixedFormatPatternData().getPattern());
      } catch (ParseException e) {
        throw new FixedFormatException(String.format("Could not parse value[%s] by pattern[%s] to %s", string, instructions.getFixedFormatPatternData().getPattern(), Date.class.getName()), e);
      }
    }
    return result;
  }

  /** {@inheritDoc} */
  public String asString(Date date, FormatInstructions instructions) {
    String result = null;
    if (date != null) {
      result = getFormatter(instructions.getFixedFormatPatternData().getPattern()).format(date);
    }
    return result;
  }

  private Date parseExisting(String string, String pattern) throws ParseException {
    try {
      return STRICT_FORMATTER_CACHE.get().computeIfAbsent(pattern, DateFormatter::strictFormatter).parse(string);
    } catch (ParseException e) {
      if (DateExistence.existsInSomeTimeZone(string, pattern)) {
        return getFormatter(pattern).parse(string);
      }
      throw e;
    }
  }

  private static SimpleDateFormat strictFormatter(String pattern) {
    SimpleDateFormat formatter = new SimpleDateFormat(pattern);
    formatter.setLenient(false);
    return formatter;
  }

  DateFormat getFormatter(String pattern) {
    return FORMATTER_CACHE.get().computeIfAbsent(pattern, SimpleDateFormat::new);
  }
}
