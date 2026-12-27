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

import java.text.ParseException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.TimeZone;

/**
 * Detects dates that do not exist, such as 31 February. The JDK parsers used by the date formatters
 * turn those into another date instead of failing.
 *
 * @since 1.10.0
 */
final class DateExistence {

  private static final long HOUR_IN_MILLIS = 3_600_000L;

  private DateExistence() {
  }

  /**
   * {@code DateTimeFormatter} moves a day that is too high to the last day of the month. Only results
   * on such a day, or on the day after it for the time 24:00, need a closer look.
   */
  static void assertDayExists(String text, DateTimeFormatter formatter, LocalDate parsed) {
    int day = parsed.getDayOfMonth();
    if (day > 1 && day < 28) {
      return;
    }
    TemporalAccessor written = formatter.parseUnresolved(text, new ParsePosition(0));
    if (written == null || !written.isSupported(ChronoField.DAY_OF_MONTH)) {
      return;
    }
    long writtenDay = written.getLong(ChronoField.DAY_OF_MONTH);
    if (writtenDay != day && writtenDay != parsed.minusDays(1).getDayOfMonth()) {
      throw new DateTimeParseException("Day " + writtenDay + " does not exist in that month", text, 0);
    }
  }

  /**
   * Whether the text is a real date and time regardless of time zone. Used for text that is rejected
   * in the default time zone, where daylight saving may have skipped the time.
   */
  static boolean existsInSomeTimeZone(String text, String pattern) {
    if (parsesInUtc(text, pattern)) {
      return true;
    }
    int hour = pattern.indexOf("HH");
    boolean isHour24 = hour >= 0 && text.length() == pattern.length() && text.startsWith("24", hour);
    return isHour24 && parsesInUtc(text.substring(0, hour) + "00" + text.substring(hour + 2), pattern)
        && isWholeHourInUtc(text, pattern);
  }

  private static boolean parsesInUtc(String text, String pattern) {
    SimpleDateFormat strict = utc(pattern);
    strict.setLenient(false);
    return strict.parse(text, new ParsePosition(0)) != null;
  }

  private static boolean isWholeHourInUtc(String text, String pattern) {
    try {
      return utc(pattern).parse(text).getTime() % HOUR_IN_MILLIS == 0;
    } catch (ParseException e) {
      return false;
    }
  }

  private static SimpleDateFormat utc(String pattern) {
    SimpleDateFormat format = new SimpleDateFormat(pattern);
    format.setTimeZone(TimeZone.getTimeZone("UTC"));
    return format;
  }
}
