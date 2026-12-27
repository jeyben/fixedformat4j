package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatBoolean;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatPattern;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dates and booleans that do not fit in their field are rejected instead of being cut.
 *
 * @since 1.10.0
 */
public class TestDateAndBooleanTooLongForField {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testLocalDateIsNotCut() {
    LocalDateValue record = new LocalDateValue();
    record.setValue(LocalDate.of(2024, 5, 6));

    FixedFormatException thrown = assertThrows(FixedFormatException.class, () -> manager.export(record));

    assertTrue(thrown.getMessage().contains("2024-05-06 does not fit: 8 characters needed, but the field length is 6"), thrown.getMessage());
    assertTrue(thrown.getMessage().contains("getValue"), thrown.getMessage());
  }

  @Test
  public void testDateIsNotCut() {
    DateValue record = new DateValue();
    record.setValue(new Date());

    assertThrows(FixedFormatException.class, () -> manager.export(record));
  }

  @Test
  public void testBooleanIsNotCut() {
    BooleanValue record = new BooleanValue();
    record.setValue(true);
    assertThrows(FixedFormatException.class, () -> manager.export(record));

    record.setValue(false);
    assertEquals("NO", manager.export(record));
  }

  @Test
  public void testNullDateIsStillBlank() {
    assertEquals("      ", manager.export(new LocalDateValue()));
  }

  @Record
  public static class LocalDateValue {
    private LocalDate value;

    @Field(offset = 1, length = 6)
    @FixedFormatPattern("yyyyMMdd")
    public LocalDate getValue() {
      return value;
    }

    public void setValue(LocalDate value) {
      this.value = value;
    }
  }

  @Record
  public static class DateValue {
    private Date value;

    @Field(offset = 1, length = 6)
    @FixedFormatPattern("yyyyMMdd")
    public Date getValue() {
      return value;
    }

    public void setValue(Date value) {
      this.value = value;
    }
  }

  @Record
  public static class BooleanValue {
    private Boolean value;

    @Field(offset = 1, length = 2)
    @FixedFormatBoolean(trueValue = "YES", falseValue = "NO")
    public Boolean getValue() {
      return value;
    }

    public void setValue(Boolean value) {
      this.value = value;
    }
  }
}
