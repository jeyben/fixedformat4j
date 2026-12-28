package com.ancientprogramming.fixedformat4j.issues;

import com.ancientprogramming.fixedformat4j.annotation.Field;
import com.ancientprogramming.fixedformat4j.annotation.Record;
import com.ancientprogramming.fixedformat4j.exception.FixedFormatIOException;
import com.ancientprogramming.fixedformat4j.io.read.FixedFormatReader;
import com.ancientprogramming.fixedformat4j.io.read.HandlerRegistry;
import com.ancientprogramming.fixedformat4j.io.read.LinePattern;
import com.ancientprogramming.fixedformat4j.io.read.ParseErrorStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Input that is not valid in the charset used to read it was loaded with replacement characters.
 *
 * @since 1.10.0
 */
public class TestUndecodableInputOnRead {

  private static final String NAMES = "Anna  \nJ\u00f8rgen\n";

  private final FixedFormatReader reader = FixedFormatReader.builder()
      .addMapping(Person.class, LinePattern.matchAll())
      .parseErrorStrategy(ParseErrorStrategy.skipAndLog())
      .build();

  @TempDir
  Path folder;

  @Test
  public void testReadRejectsInputInAnotherCharset() throws IOException {
    Path file = file(NAMES, ISO_8859_1);

    assertThrows(FixedFormatIOException.class, () -> reader.read(input(NAMES, ISO_8859_1)));
    assertThrows(FixedFormatIOException.class, () -> reader.read(file));
    assertThrows(FixedFormatIOException.class, () -> reader.read(input(NAMES, UTF_8), StandardCharsets.US_ASCII));
  }

  @Test
  public void testProcessRejectsInputInAnotherCharset() throws IOException {
    Path file = file(NAMES, ISO_8859_1);
    HandlerRegistry registry = new HandlerRegistry().on(Person.class, person -> { });

    assertThrows(FixedFormatIOException.class, () -> reader.process(input(NAMES, ISO_8859_1), registry));
    assertThrows(FixedFormatIOException.class, () -> reader.process(file, registry));
  }

  @Test
  public void testOpenStreamRejectsInputInAnotherCharset() throws IOException {
    Path file = file(NAMES, ISO_8859_1);

    assertThrows(FixedFormatIOException.class, () -> names(reader.openStream(input(NAMES, ISO_8859_1))));
    assertThrows(FixedFormatIOException.class, () -> names(reader.openStream(file)));
    assertThrows(FixedFormatIOException.class, () -> names(reader.openStream(file, Person.class).map(p -> p)));
  }

  @Test
  public void testMessageSaysWhatToDoAndDoesNotNameAWrongLine() {
    FixedFormatIOException read = assertThrows(FixedFormatIOException.class,
        () -> reader.read(input(NAMES, ISO_8859_1)));
    FixedFormatIOException stream = assertThrows(FixedFormatIOException.class,
        () -> names(reader.openStream(input(NAMES, ISO_8859_1))));

    assertTrue(read.getMessage().contains("line 1 or later"), read.getMessage());
    assertTrue(read.getMessage().contains("charset"), read.getMessage());
    assertEquals(read.getMessage(), stream.getMessage());
  }

  @Test
  public void testInputInTheRightCharsetStillLoads() throws IOException {
    List<String> expected = List.of("Anna", "J\u00f8rgen");

    assertEquals(expected, names(reader.read(input(NAMES, UTF_8)).getAll().stream()));
    assertEquals(expected, names(reader.read(file(NAMES, ISO_8859_1), ISO_8859_1).getAll().stream()));
    assertEquals(expected, names(reader.openStream(input(NAMES, ISO_8859_1), ISO_8859_1)));
  }

  @Test
  public void testOwnReaderCanStillReplaceInvalidInput() {
    InputStreamReader replacing = new InputStreamReader(input(NAMES, ISO_8859_1), UTF_8);

    assertEquals(List.of("Anna", "J\ufffdrgen"), names(reader.read(replacing).getAll().stream()));
  }

  private Path file(String text, Charset charset) throws IOException {
    return Files.write(Files.createTempFile(folder, "names", ".txt"), text.getBytes(charset));
  }

  private static InputStream input(String text, Charset charset) {
    return new ByteArrayInputStream(text.getBytes(charset));
  }

  private static List<String> names(Stream<?> people) {
    try (people) {
      return people.map(person -> ((Person) person).getName()).collect(Collectors.toList());
    }
  }

  @Record
  public static class Person {
    private String name;

    @Field(offset = 1, length = 6)
    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }
  }
}
