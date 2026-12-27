package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Align;
import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import com.ancientprogramming.fixedformat4j.io.read.FixedFormatReader;
import com.ancientprogramming.fixedformat4j.io.read.LinePattern;
import com.ancientprogramming.fixedformat4j.io.read.ParseErrorStrategy;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.util.List;
import java.util.SortedSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A line that ends before all elements of a repeating field fails with a FixedFormatException when the
 * collection cannot hold null, so that the reader can skip the line.
 *
 * @since 1.10.0
 */
public class TestShortLineInRepeatingField {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testPrimitiveArray() {
    FixedFormatException thrown = assertThrows(FixedFormatException.class, () -> manager.load(Numbers.class, "0102"));

    assertTrue(thrown.getMessage().contains("getValue"), thrown.getMessage());
    assertArrayEquals(new int[]{1, 2, 3}, manager.load(Numbers.class, "010203").getValue());
  }

  @Test
  public void testSortedSet() {
    assertThrows(FixedFormatException.class, () -> manager.load(Sorted.class, "0102"));
  }

  @Test
  public void testReaderSkipsTheLine() {
    List<Object> records = FixedFormatReader.builder()
        .addMapping(Numbers.class, LinePattern.matchAll())
        .parseErrorStrategy(ParseErrorStrategy.skipAndLog())
        .build()
        .read(new StringReader("0102\n010203"))
        .getAll();

    assertEquals(1, records.size());
  }

  @Record
  public static class Numbers {
    private int[] value;

    @Field(offset = 1, length = 2, count = 3, align = Align.RIGHT, paddingChar = '0')
    public int[] getValue() {
      return value;
    }

    public void setValue(int[] value) {
      this.value = value;
    }
  }

  @Record
  public static class Sorted {
    private SortedSet<Integer> value;

    @Field(offset = 1, length = 2, count = 3, align = Align.RIGHT, paddingChar = '0')
    public SortedSet<Integer> getValue() {
      return value;
    }

    public void setValue(SortedSet<Integer> value) {
      this.value = value;
    }
  }
}
