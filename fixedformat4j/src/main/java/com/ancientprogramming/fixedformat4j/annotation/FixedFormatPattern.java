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

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.annotation.ElementType;

/**
 * Used together with FixedFormatField annotations to provide a pattern for the data.
 * This annotation is required for {@link java.util.Date} datatype.
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.0.0
 */

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.FIELD})
public @interface FixedFormatPattern {

  public static final String DATE_PATTERN = "yyyyMMdd";

  public static final String LOCALDATE_PATTERN = "yyyy-MM-dd";

  public static final String DATETIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";

  /**
   * The pattern used in formatting and parsing a fixed format field.
   * Date: yyyyMMdd
   * Other: ####-######.##
   * Currency: ???
   *
   * <p>Since 1.10.0, a date that does not exist (such as 31 February) is rejected when parsing, and a
   * formatted date that is longer than the field is rejected on export.</p>
   *
   * @return the pattern
   */
  String value();
}
