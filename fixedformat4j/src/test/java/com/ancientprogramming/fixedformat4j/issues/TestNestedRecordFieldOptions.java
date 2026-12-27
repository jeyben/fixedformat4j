package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatException;
import com.ancientprogramming.fixedformat4j.format.AbstractFixedFormatter;
import com.ancientprogramming.fixedformat4j.format.FixedFormatManager;
import com.ancientprogramming.fixedformat4j.format.FormatInstructions;
import com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A nested record respects the length, the custom formatter and the null sentinel of its field.
 *
 * @since 1.10.0
 */
public class TestNestedRecordFieldOptions {

  private final FixedFormatManager manager = FixedFormatManagerImpl.create();

  @Test
  public void testNestedRecordLongerThanItsFieldIsRejected() {
    FixedFormatException thrown = assertThrows(FixedFormatException.class, () -> manager.export(new TooShort()));

    assertTrue(thrown.getMessage().contains("getInner"), thrown.getMessage());
    assertTrue(thrown.getMessage().contains("6 characters"), thrown.getMessage());
  }

  @Test
  public void testNestedRecordMayBeLongerWhenNoFieldFollows() {
    assertEquals("abcdef", manager.export(new LastField()));
  }

  @Test
  public void testCustomFormatterIsUsedInBothDirections() {
    assertEquals("<abcdef>", manager.export(new CustomFormatted()));
    assertEquals("ghijkl", manager.load(CustomFormatted.class, "<ghijkl>").getInner().getText());
  }

  @Test
  public void testNullSentinelsAreUsedInBothDirections() {
    assertEquals("******", manager.export(new NullCharacter()));
    assertNull(manager.load(NullCharacter.class, "******").getInner());
    assertEquals("NONE  ", manager.export(new NullText()));
    assertNull(manager.load(NullText.class, "NONE  ").getInner());
    assertEquals("abcdef", manager.load(NullText.class, "abcdef").getInner().getText());
  }

  @Record
  public static class Inner {
    private String text = "abcdef";

    @Field(offset = 1, length = 6)
    public String getText() {
      return text;
    }

    public void setText(String text) {
      this.text = text;
    }
  }

  public static class InnerFormatter extends AbstractFixedFormatter<Inner> {
    @Override
    public Inner asObject(String string, FormatInstructions instructions) {
      Inner inner = new Inner();
      inner.setText(string.substring(1, 7));
      return inner;
    }

    @Override
    public String asString(Inner inner, FormatInstructions instructions) {
      return "<" + inner.getText() + ">";
    }
  }

  public abstract static class Outer {
    private Inner inner;

    Outer(Inner inner) {
      this.inner = inner;
    }

    public Inner getInner() {
      return inner;
    }

    public void setInner(Inner inner) {
      this.inner = inner;
    }
  }

  @Record
  public static class TooShort extends Outer {
    public TooShort() {
      super(new Inner());
    }

    @Override
    @Field(offset = 1, length = 3)
    public Inner getInner() {
      return super.getInner();
    }

    @Field(offset = 4, length = 3)
    public String getNext() {
      return "XYZ";
    }

    public void setNext(String next) {
    }
  }

  @Record
  public static class LastField extends Outer {
    public LastField() {
      super(new Inner());
    }

    @Override
    @Field(offset = 1, length = 3)
    public Inner getInner() {
      return super.getInner();
    }
  }

  @Record
  public static class CustomFormatted extends Outer {
    public CustomFormatted() {
      super(new Inner());
    }

    @Override
    @Field(offset = 1, length = 8, formatter = InnerFormatter.class)
    public Inner getInner() {
      return super.getInner();
    }
  }

  @Record
  public static class NullCharacter extends Outer {
    public NullCharacter() {
      super(null);
    }

    @Override
    @Field(offset = 1, length = 6, nullChar = '*')
    public Inner getInner() {
      return super.getInner();
    }
  }

  @Record
  public static class NullText extends Outer {
    public NullText() {
      super(null);
    }

    @Override
    @Field(offset = 1, length = 6, nullValue = "NONE  ")
    public Inner getInner() {
      return super.getInner();
    }
  }
}
