package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Align;
import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatDecimal;
import com.ancientprogramming.fixedformat4j.annotation.FixedFormatNumber;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.annotation.Sign;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Issue 225 - export must fail when a number does not fit in its field, instead of cutting it and
 * writing a different number. Cutting that leaves the number unchanged is still allowed.
 *
 * @since 1.10.0
 */
public class TestIssue225NumberTooBigForField {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testMessageNamesTheFieldTheValueAndTheLengths() {
    FixedFormatException thrown = assertDoesNotFit(new RightAligned(), 123456);

    assertTrue(thrown.getMessage().contains("getNumber"), thrown.getMessage());
    assertTrue(thrown.getMessage().contains("123456 does not fit"), thrown.getMessage());
    assertTrue(thrown.getMessage().contains("6 characters needed, but the field length is 5"), thrown.getMessage());
  }

  @Test
  public void testLeftAlignedNumberThatIsTooBigFails() {
    assertDoesNotFit(new LeftAligned(), 123456);
  }

  @Test
  public void testLeftAlignedNumberEndingInZeroFails() {
    assertDoesNotFit(new LeftAligned(), 123450);
  }

  @Test
  public void testMinusSignIsNotDroppedFromUnsignedField() {
    assertDoesNotFit(new RightAligned(), -12345);
    assertEquals("-1234", manager.export(with(new RightAligned(), -1234)));
  }

  @Test
  public void testSignTakesOnePositionOfTheField() {
    FixedFormatException thrown = assertDoesNotFit(new LeadingSign(), -12345);

    assertTrue(thrown.getMessage().contains("6 characters needed"), thrown.getMessage());
    assertDoesNotFit(new LeadingSign(), 12345);
    assertDoesNotFit(new TrailingSign(), 12345);
    assertEquals("-1234", manager.export(with(new LeadingSign(), -1234)));
    assertEquals("1234-", manager.export(with(new TrailingSign(), -1234)));
  }

  @Test
  public void testDecimalNumberThatIsTooBigFails() {
    assertDoesNotFit(new TwoDecimals(), new BigDecimal("1234.56"));
    assertEquals("12345", manager.export(with(new TwoDecimals(), new BigDecimal("123.45"))));
  }

  @Test
  public void testNumberThatOnlyFitsBeforeRoundingFails() {
    assertDoesNotFit(new TwoDecimals(), new BigDecimal("999.999"));
  }

  @Test
  public void testReadingAndWritingBackFailsWhenTheDelimiterDoesNotFit() {
    TwoDecimalsWithDelimiter loaded = manager.load(TwoDecimalsWithDelimiter.class, "12345");

    assertEquals(new BigDecimal("123.45"), loaded.getNumber());
    assertThrows(FixedFormatException.class, () -> manager.export(loaded));
  }

  @Test
  public void testDelimiterIsNotDropped() {
    assertDoesNotFit(new NarrowWithDelimiter(), new BigDecimal("0.99"));
  }

  @Test
  public void testLeadingZeroMayBeDropped() {
    NarrowDecimal record = with(new NarrowDecimal(), new BigDecimal("0.99"));

    assertEquals("99", manager.export(record));
    assertEquals(new BigDecimal("0.99"), manager.load(NarrowDecimal.class, "99").getNumber());
  }

  @Test
  public void testZeroAndNullStillExportInNarrowFields() {
    assertEquals("00", manager.export(with(new NarrowDecimal(), BigDecimal.ZERO)));
    assertEquals("00", manager.export(with(new NarrowDecimal(), null)));
    assertEquals("00", manager.export(with(new NarrowLeftAligned(), null)));
    assertEquals("00", manager.export(with(new NarrowWithDelimiter(), null)));
  }

  @Test
  public void testRepeatingFieldNamesTheField() {
    FixedFormatException thrown = assertThrows(FixedFormatException.class, () -> manager.export(new Repeating()));

    assertTrue(thrown.getMessage().contains("getNumbers"), thrown.getMessage());
    assertTrue(thrown.getMessage().contains("1234 does not fit"), thrown.getMessage());
  }

  @Test
  public void testTextIsStillCut() {
    assertEquals("Chris", manager.export(new Text()));
  }

  private <T> FixedFormatException assertDoesNotFit(Holder<T> record, T value) {
    return assertThrows(FixedFormatException.class, () -> manager.export(with(record, value)));
  }

  private static <T, R extends Holder<T>> R with(R record, T value) {
    record.setNumber(value);
    return record;
  }

  public abstract static class Holder<T> {
    T number;

    public abstract void setNumber(T number);
  }

  public abstract static class IntegerHolder extends Holder<Integer> {
    @Override
    public void setNumber(Integer number) {
      this.number = number;
    }
  }

  public abstract static class DecimalHolder extends Holder<BigDecimal> {
    @Override
    public void setNumber(BigDecimal number) {
      this.number = number;
    }
  }

  @Record
  public static class RightAligned extends IntegerHolder {
    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    public Integer getNumber() {
      return number;
    }
  }

  @Record
  public static class LeftAligned extends IntegerHolder {
    @Field(offset = 1, length = 5)
    public Integer getNumber() {
      return number;
    }
  }

  @Record
  public static class LeadingSign extends IntegerHolder {
    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.PREPEND)
    public Integer getNumber() {
      return number;
    }
  }

  @Record
  public static class TrailingSign extends IntegerHolder {
    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.APPEND)
    public Integer getNumber() {
      return number;
    }
  }

  @Record
  public static class TwoDecimals extends DecimalHolder {
    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    public BigDecimal getNumber() {
      return number;
    }
  }

  @Record
  public static class TwoDecimalsWithDelimiter extends DecimalHolder {
    @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatDecimal(useDecimalDelimiter = true)
    public BigDecimal getNumber() {
      return number;
    }
  }

  @Record
  public static class NarrowDecimal extends DecimalHolder {
    @Field(offset = 1, length = 2, align = Align.RIGHT, paddingChar = '0')
    public BigDecimal getNumber() {
      return number;
    }
  }

  @Record
  public static class NarrowLeftAligned extends DecimalHolder {
    @Field(offset = 1, length = 2)
    public BigDecimal getNumber() {
      return number;
    }
  }

  @Record
  public static class NarrowWithDelimiter extends DecimalHolder {
    @Field(offset = 1, length = 2, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatDecimal(useDecimalDelimiter = true)
    public BigDecimal getNumber() {
      return number;
    }
  }

  @Record
  public static class Repeating {
    @Field(offset = 1, length = 3, count = 2, align = Align.RIGHT, paddingChar = '0')
    public List<Integer> getNumbers() {
      return List.of(12, 1234);
    }

    public void setNumbers(List<Integer> numbers) {
    }
  }

  @Record
  public static class Text {
    @Field(offset = 1, length = 5)
    public String getName() {
      return "Christopher";
    }

    public void setName(String name) {
    }
  }
}
