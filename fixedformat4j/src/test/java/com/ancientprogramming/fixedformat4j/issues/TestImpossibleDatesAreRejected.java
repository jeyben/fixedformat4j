package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatPattern;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import org.junit.jupiter.api.Test;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A date that does not exist must be rejected instead of being loaded as another date.
 *
 * @since 1.10.0
 */
public class TestImpossibleDatesAreRejected {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testImpossibleLocalDateIsRejected() {
    assertThrows(FixedFormatException.class, () -> manager.load(LocalDateValue.class, "20240231"));
    assertThrows(FixedFormatException.class, () -> manager.load(LocalDateValue.class, "20230229"));
    assertThrows(FixedFormatException.class, () -> manager.load(LocalDateValue.class, "20240431"));
  }

  @Test
  public void testLastDaysOfTheMonthStillLoad() {
    assertEquals(LocalDate.of(2024, 2, 29), manager.load(LocalDateValue.class, "20240229").getValue());
    assertEquals(LocalDate.of(2024, 4, 30), manager.load(LocalDateValue.class, "20240430").getValue());
    assertEquals(LocalDate.of(2024, 5, 1), manager.load(LocalDateValue.class, "20240501").getValue());
  }

  @Test
  public void testImpossibleLocalDateTimeIsRejected() {
    assertThrows(FixedFormatException.class, () -> manager.load(LocalDateTimeValue.class, "202402311200"));
    assertThrows(FixedFormatException.class, () -> manager.load(LocalDateTimeValue.class, "202402312400"));
  }

  @Test
  public void testMidnightAtTheEndOfTheDayStillLoads() {
    assertEquals(LocalDateTime.of(2024, 2, 1, 0, 0), manager.load(LocalDateTimeValue.class, "202401312400").getValue());
  }

  @Test
  public void testImpossibleDateIsRejected() throws Exception {
    assertThrows(FixedFormatException.class, () -> manager.load(DateValue.class, "202413451200"));
    assertThrows(FixedFormatException.class, () -> manager.load(DateValue.class, "202402311200"));
    assertEquals(new SimpleDateFormat("yyyyMMddHHmm").parse("202402291200"), manager.load(DateValue.class, "202402291200").getValue());
  }

  @Test
  public void testMidnightAtTheEndOfTheDayStillLoadsAsDate() throws Exception {
    Date expected = new SimpleDateFormat("yyyyMMddHHmm").parse("202402010000");

    assertEquals(expected, manager.load(DateValue.class, "202401312400").getValue());
    assertThrows(FixedFormatException.class, () -> manager.load(DateValue.class, "202402312400"));
    assertThrows(FixedFormatException.class, () -> manager.load(DateValue.class, "202401312430"));
  }

  @Test
  public void testTimeSkippedByDaylightSavingStillLoads() {
    TimeZone original = TimeZone.getDefault();
    TimeZone.setDefault(TimeZone.getTimeZone("Europe/Copenhagen"));
    try {
      assertEquals(1711848600000L, manager.load(DaylightSavingValue.class, "310320240230").getValue().getTime());
    } finally {
      TimeZone.setDefault(original);
    }
  }

  @Record
  public static class LocalDateValue {
    private LocalDate value;

    @Field(offset = 1, length = 8)
    @FixedFormatPattern("yyyyMMdd")
    public LocalDate getValue() {
      return value;
    }

    public void setValue(LocalDate value) {
      this.value = value;
    }
  }

  @Record
  public static class LocalDateTimeValue {
    private LocalDateTime value;

    @Field(offset = 1, length = 12)
    @FixedFormatPattern("yyyyMMddHHmm")
    public LocalDateTime getValue() {
      return value;
    }

    public void setValue(LocalDateTime value) {
      this.value = value;
    }
  }

  @Record
  public static class DateValue {
    private Date value;

    @Field(offset = 1, length = 12)
    @FixedFormatPattern("yyyyMMddHHmm")
    public Date getValue() {
      return value;
    }

    public void setValue(Date value) {
      this.value = value;
    }
  }

  @Record
  public static class DaylightSavingValue {
    private Date value;

    @Field(offset = 1, length = 12)
    @FixedFormatPattern("ddMMyyyyHHmm")
    public Date getValue() {
      return value;
    }

    public void setValue(Date value) {
      this.value = value;
    }
  }
}
