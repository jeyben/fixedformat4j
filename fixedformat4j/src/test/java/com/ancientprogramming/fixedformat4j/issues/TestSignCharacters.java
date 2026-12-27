package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Align;
import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatNumber;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.annotation.Sign;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Configured sign characters are used in both directions, and a number without a sign keeps its digits in order.
 *
 * @since 1.10.0
 */
public class TestSignCharacters {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testCustomSignIsWritten() {
    assertEquals("N0012", manager.export(with(-12)));
    assertEquals("P0012", manager.export(with(12)));
    CustomAppended record = new CustomAppended();
    record.setValue(new BigDecimal("-1.23"));
    assertEquals("0123D", manager.export(record));
  }

  @Test
  public void testCustomSignIsRead() {
    assertEquals(-12, manager.load(CustomPrepended.class, "N0012").getValue());
    assertEquals(12, manager.load(CustomPrepended.class, "P0012").getValue());
    assertEquals(new BigDecimal("-1.23"), manager.load(CustomAppended.class, "0123D").getValue());
    assertEquals(new BigDecimal("1.23"), manager.load(CustomAppended.class, "0123C").getValue());
  }

  @Test
  public void testDigitsMayBeUsedAsSigns() {
    DigitSigns record = new DigitSigns();
    record.setValue(new BigDecimal("1.23"));
    assertEquals("00123", manager.export(record));
    assertEquals(new BigDecimal("1.23"), manager.load(DigitSigns.class, "00123").getValue());
    assertEquals(new BigDecimal("-1.23"), manager.load(DigitSigns.class, "10123").getValue());
  }

  @Test
  public void testMissingLeadingSignKeepsTheNumber() {
    assertEquals(10345, manager.load(Prepended.class, "10345").getValue());
    assertEquals(10000, manager.load(Prepended.class, "10000").getValue());
    assertEquals(123, manager.load(Prepended.class, "00123").getValue());
    assertEquals(0, manager.load(Prepended.class, "00000").getValue());
  }

  @Test
  public void testMissingTrailingSignKeepsTheNumber() {
    assertEquals(12345, manager.load(Appended.class, "12345").getValue());
    assertEquals(120, manager.load(Appended.class, "00120").getValue());
    assertEquals(1, manager.load(Appended.class, "00001").getValue());
    assertEquals(0, manager.load(Appended.class, "00000").getValue());
  }

  @Test
  public void testNumberWithoutSignIsReadButOnlyWrittenBackWhenTheSignFits() {
    Prepended full = manager.load(Prepended.class, "12345");
    Appended fullAppended = manager.load(Appended.class, "12345");

    assertEquals(12345, full.getValue());
    assertThrows(FixedFormatException.class, () -> manager.export(full));
    assertThrows(FixedFormatException.class, () -> manager.export(fullAppended));
    assertEquals("+0123", manager.export(manager.load(Prepended.class, "00123")));
    assertEquals("0123+", manager.export(manager.load(Appended.class, "00123")));
  }

  @Test
  public void testDefaultSignsAndBlankFieldsAreUnchanged() {
    assertEquals(-12, manager.load(Prepended.class, "-0012").getValue());
    assertEquals(-12, manager.load(Appended.class, "0012-").getValue());
    assertEquals(0, manager.load(Appended.class, "0000 ").getValue());
    assertEquals(0, manager.load(Prepended.class, "-0000").getValue());
  }

  private static CustomPrepended with(int value) {
    CustomPrepended record = new CustomPrepended();
    record.setValue(value);
    return record;
  }

  @Record
  public static class CustomPrepended {
    private Integer value;

    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.PREPEND, positiveSign = 'P', negativeSign = 'N')
    public Integer getValue() {
      return value;
    }

    public void setValue(Integer value) {
      this.value = value;
    }
  }

  @Record
  public static class CustomAppended {
    private BigDecimal value;

    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.APPEND, positiveSign = 'C', negativeSign = 'D')
    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal value) {
      this.value = value;
    }
  }

  @Record
  public static class DigitSigns {
    private BigDecimal value;

    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.PREPEND, positiveSign = '0', negativeSign = '1')
    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal value) {
      this.value = value;
    }
  }

  @Record
  public static class Prepended {
    private Integer value;

    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.PREPEND)
    public Integer getValue() {
      return value;
    }

    public void setValue(Integer value) {
      this.value = value;
    }
  }

  @Record
  public static class Appended {
    private Integer value;

    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.APPEND)
    public Integer getValue() {
      return value;
    }

    public void setValue(Integer value) {
      this.value = value;
    }
  }
}
