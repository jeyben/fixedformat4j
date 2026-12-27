package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatIOException;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import com.ancientprogramming.fixedformat4j.io.write.FixedFormatWriter;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A character that the charset cannot encode is rejected instead of being replaced by a question mark.
 *
 * @since 1.10.0
 */
public class TestUnmappableCharacterOnWrite {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  private final FixedFormatWriter writer = FixedFormatWriter.builder().lineSeparator("").build();

  @Test
  public void testUnmappableCharacterIsRejected() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    assertThrows(FixedFormatIOException.class,
        () -> writer.write(out, StandardCharsets.ISO_8859_1, List.of(text("5 \u20ac"))));
  }

  @Test
  public void testMappableCharacterIsWritten() {
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    writer.write(out, StandardCharsets.ISO_8859_1, List.of(text("J\u00f8rg")));

    assertEquals("J\u00f8rg", out.toString(StandardCharsets.ISO_8859_1));
  }

  private static Text text(String value) {
    Text record = new Text();
    record.setValue(value);
    return record;
  }

  @Record
  public static class Text {
    private String value;

    @Field(offset = 1, length = 4)
    public String getValue() {
      return value;
    }

    public void setValue(String value) {
      this.value = value;
    }
  }
}
