package com.ancientprogramming.fixedformat4j.io;

import com.ancientprogramming.fixedformat4j.io.write.FixedFormatWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Issue 182 - {@link FixedFormatWriter} documents that the output is closed when {@code write}
 * returns, even if an exception is thrown. That must also hold when the records fail to supply an
 * iterator, before the first record is written.
 *
 * @since 1.9.3
 */
class TestIssue182WriterClosedWhenIteratorFails {

  private static final FixedFormatWriter WRITER = FixedFormatWriter.builder().build();
  private static final Iterable<Object> UNAVAILABLE = () -> {
    throw new IllegalStateException("source unavailable");
  };

  @Test
  void writerIsClosedWhenIterableFailsToSupplyAnIterator() {
    TrackingWriter writer = new TrackingWriter();

    IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> WRITER.write(writer, UNAVAILABLE));

    assertEquals("source unavailable", thrown.getMessage());
    assertTrue(writer.closed);
  }

  @Test
  void writerIsClosedWhenStreamIsAlreadyConsumed() {
    TrackingWriter writer = new TrackingWriter();

    assertThrows(IllegalStateException.class, () -> WRITER.write(writer, consumedStream()));

    assertTrue(writer.closed);
  }

  @Test
  void outputStreamIsClosedWhenIterableFailsToSupplyAnIterator() {
    TrackingOutputStream out = new TrackingOutputStream();

    assertThrows(IllegalStateException.class, () -> WRITER.write(out, StandardCharsets.UTF_8, UNAVAILABLE));

    assertTrue(out.closed);
  }

  @Test
  void outputStreamIsClosedWhenStreamIsAlreadyConsumed() {
    TrackingOutputStream out = new TrackingOutputStream();

    assertThrows(IllegalStateException.class, () -> WRITER.write(out, StandardCharsets.UTF_8, consumedStream()));

    assertTrue(out.closed);
  }

  /** A zip file system only lists a new entry once the stream writing it has been closed. */
  @Test
  void fileOpenedFromPathIsClosedWhenIteratorFails(@TempDir Path directory) throws IOException {
    URI zip = URI.create("jar:" + directory.resolve("out.zip").toUri());
    try (FileSystem fileSystem = FileSystems.newFileSystem(zip, Map.of("create", "true"))) {
      Path fromIterable = fileSystem.getPath("/iterable.txt");
      Path fromStream = fileSystem.getPath("/stream.txt");

      assertThrows(IllegalStateException.class, () -> WRITER.write(fromIterable, UNAVAILABLE));
      assertThrows(IllegalStateException.class, () -> WRITER.write(fromStream, consumedStream()));

      assertTrue(Files.exists(fromIterable));
      assertTrue(Files.exists(fromStream));
    }
  }

  @Test
  void originalFailureIsKeptWhenClosingFailsToo() {
    IOException closeFailure = new IOException("close failed");
    StringWriter writer = new StringWriter() {
      @Override
      public void close() throws IOException {
        throw closeFailure;
      }
    };

    IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> WRITER.write(writer, UNAVAILABLE));

    assertEquals("source unavailable", thrown.getMessage());
    assertEquals(closeFailure, thrown.getSuppressed()[0]);
  }

  private static Stream<Object> consumedStream() {
    Stream<Object> stream = Stream.empty();
    stream.forEach(ignored -> { });
    return stream;
  }

  private static final class TrackingWriter extends StringWriter {
    private boolean closed;

    @Override
    public void close() {
      closed = true;
    }
  }

  private static final class TrackingOutputStream extends ByteArrayOutputStream {
    private boolean closed;

    @Override
    public void close() {
      closed = true;
    }
  }
}
