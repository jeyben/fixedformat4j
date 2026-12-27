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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A decimal delimiter that is present in the data decides where the fraction starts, also when the data has
 * another number of decimals than the field declares.
 *
 * @since 1.10.0
 */
public class TestDecimalDelimiterPosition {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testDelimiterPositionInTheDataIsUsed() {
    assertEquals(new BigDecimal("12.5"), load("  12.5"));
    assertEquals(new BigDecimal("12.50"), load(" 12.50"));
    assertEquals(new BigDecimal("1.234"), load(" 1.234"));
    assertEquals(new BigDecimal("0.5"), load("    .5"));
    assertEquals(new BigDecimal("-12.5"), load(" -12.5"));
  }

  @Test
  public void testFractionIsKeptWhenNoDecimalsAreDeclared() {
    assertEquals(new BigDecimal("12.5"), manager.load(NoDecimals.class, "  12.5").getValue());
    assertEquals(new BigDecimal("1234"), manager.load(NoDecimals.class, " 1234.").getValue());
  }

  @Test
  public void testDoubleAndSignedCommaValues() {
    assertEquals(12.5d, manager.load(DoubleValue.class, "  12.5").getValue());
    assertEquals(new BigDecimal("-12.5"), manager.load(SignedComma.class, "-012,5").getValue());
  }

  @Test
  public void testDataWithoutDelimiterStillUsesTheDeclaredDecimals() {
    assertEquals(new BigDecimal("12.34"), load("  1234"));
    assertEquals(new BigDecimal("0"), load("  0.00"));
  }

  @Test
  public void testTwoDelimitersAreRejected() {
    assertThrows(FixedFormatException.class, () -> load("1.2.34"));
  }

  private BigDecimal load(String data) {
    return manager.load(TwoDecimals.class, data).getValue();
  }

  @Record
  public static class TwoDecimals {
    private BigDecimal value;

    @Field(offset = 1, length = 6, align = Align.RIGHT)
    @FixedFormatDecimal(useDecimalDelimiter = true)
    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal value) {
      this.value = value;
    }
  }

  @Record
  public static class NoDecimals {
    private BigDecimal value;

    @Field(offset = 1, length = 6, align = Align.RIGHT)
    @FixedFormatDecimal(decimals = 0, useDecimalDelimiter = true)
    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal value) {
      this.value = value;
    }
  }

  @Record
  public static class DoubleValue {
    private Double value;

    @Field(offset = 1, length = 6, align = Align.RIGHT)
    @FixedFormatDecimal(useDecimalDelimiter = true)
    public Double getValue() {
      return value;
    }

    public void setValue(Double value) {
      this.value = value;
    }
  }

  @Record
  public static class SignedComma {
    private BigDecimal value;

    @Field(offset = 1, length = 6, align = Align.RIGHT, paddingChar = '0')
    @FixedFormatNumber(sign = Sign.PREPEND)
    @FixedFormatDecimal(useDecimalDelimiter = true, decimalDelimiter = ',')
    public BigDecimal getValue() {
      return value;
    }

    public void setValue(BigDecimal value) {
      this.value = value;
    }
  }
}
