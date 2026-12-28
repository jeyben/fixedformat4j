/*
 * Copyright 2004 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.ancientprogramming.fixedformat4j.io.read;

import com.ancientprogramming.fixedformat4j.exception.FixedFormatIOException;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.lang.String.format;

/**
 * Reads a fixed-format file or stream line by line, routes each line to one or more
 * {@link com.ancientprogramming.fixedformat4j.annotation.Record}-annotated classes via
 * {@link LinePattern} discriminators, and produces parsed record objects.
 *
 * <p>Each physical line is treated as exactly one record (or unmatched). If a file contains
 * multiple records packed within a single line, split the line before passing it to this reader.</p>
 *
 * <p>Records are collected eagerly via {@link #read} or dispatched via
 * {@link #process(Reader, HandlerRegistry)}. All input-source overloads default to
 * {@link java.nio.charset.StandardCharsets#UTF_8}; explicit {@link Charset} overloads are
 * provided for every source type.</p>
 *
 * <p>Quick start — single record type:</p>
 * <pre>{@code
 * FixedFormatReader reader = FixedFormatReader.builder()
 *     .addMapping(MyRecord.class, LinePattern.matchAll())
 *     .build();
 *
 * List<MyRecord> records = reader.read(Path.of("data.txt")).get(MyRecord.class);
 * }</pre>
 *
 * <p>Quick start — heterogeneous file:</p>
 * <pre>{@code
 * FixedFormatReader reader = FixedFormatReader.builder()
 *     .addMapping(HeaderRecord.class, LinePattern.prefix("HDR"))
 *     .addMapping(DetailRecord.class, LinePattern.prefix("DTL"))
 *     .build();
 *
 * ReadResult result = reader.read(Path.of("data.txt"));
 * List<HeaderRecord> headers = result.get(HeaderRecord.class);
 * List<DetailRecord> details = result.get(DetailRecord.class);
 * }</pre>
 *
 * <p>Quick start — typed handlers (no casts anywhere):</p>
 * <pre>{@code
 * FixedFormatReader reader = FixedFormatReader.builder()
 *     .addMapping(HeaderRecord.class, LinePattern.prefix("HDR"))
 *     .addMapping(DetailRecord.class, LinePattern.prefix("DTL"))
 *     .build();
 *
 * reader.process(Path.of("data.txt"), new HandlerRegistry()
 *     .on(HeaderRecord.class, this::onHeader)
 *     .on(DetailRecord.class, this::onDetail));
 * }</pre>
 *
 * <p>Since 1.10.0, input that is not valid in the charset causes a {@link FixedFormatIOException}
 * instead of being loaded with replacement characters. No {@code ParseErrorStrategy} applies, because
 * the whole input is affected. To replace invalid input, pass your own {@code InputStreamReader}.</p>
 *
 * @author Jacob von Eyben - <a href="https://eybenconsult.com">https://eybenconsult.com</a>
 * @since 1.8.0
 */
public final class FixedFormatReader {

  private final List<RecordMapping<?>> mappings;
  private final FixedFormatLineProcessor processor;

  FixedFormatReader(FixedFormatReaderBuilder builder) {
    this.mappings = List.copyOf(builder.mappings);
    this.processor = new FixedFormatLineProcessor(
        builder.buildIndex(),
        builder.multiMatchStrategy,
        builder.unmatchStrategy,
        builder.parseErrorStrategy,
        builder.exclusionFilter,
        builder.manager);
  }

  // --- read ---

  /**
   * Eagerly reads all records from {@code reader} and returns a {@link ReadResult} that
   * provides type-safe, class-keyed access without casts.
   *
   * <p>This method is safe to call concurrently from multiple threads on the same
   * {@link FixedFormatReader} instance, provided that all configured strategies and the
   * {@link com.ancientprogramming.fixedformat4j.format.FixedFormatManager} are also thread-safe.
   * The built-in strategies and
   * {@link com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl} are thread-safe
   * and satisfy this requirement. Each call builds its own independent local state; the shared
   * line processor carries no mutable per-call state.</p>
   *
   * <pre>{@code
   * ReadResult result = reader.read(source);
   * List<HeaderRecord> headers = result.get(HeaderRecord.class); // no cast
   * }</pre>
   *
   * @param reader the source of lines; closed when this method returns
   * @return a {@link ReadResult} grouping records by their matched class; never {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public ReadResult read(Reader reader) {
    Objects.requireNonNull(reader, "reader must not be null");
    // Seed in registration order so result.classes() iterates by registration, not encounter,
    // order. Empty entries are stripped before returning.
    Map<Class<?>, List<Object>> data = new LinkedHashMap<>();
    for (RecordMapping<?> mapping : mappings) {
      data.put(mapping.getRecordClass(), new ArrayList<>());
    }
    List<Object> all = new ArrayList<>();
    readWithMappingCallback(reader, (clazz, record) -> {
      data.get(clazz).add(record);
      all.add(record);
    });
    data.entrySet().removeIf(e -> e.getValue().isEmpty());
    return new ReadResult(data, all);
  }

  /**
   * Eagerly reads all records from {@code inputStream} using UTF-8 encoding and returns
   * a {@link ReadResult}.
   *
   * @param inputStream the source stream; closed when this method returns
   * @return a {@link ReadResult} grouping records by their matched class; never {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public ReadResult read(InputStream inputStream) {
    return read(inputStream, StandardCharsets.UTF_8);
  }

  /**
   * Eagerly reads all records from {@code inputStream} using the given charset and returns
   * a {@link ReadResult}.
   *
   * @param inputStream the source stream; closed when this method returns
   * @param charset     the character encoding to apply
   * @return a {@link ReadResult} grouping records by their matched class; never {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public ReadResult read(InputStream inputStream, Charset charset) {
    return withReader(inputStream, charset, this::read);
  }

  /**
   * Eagerly reads all records from {@code path} using UTF-8 encoding and returns
   * a {@link ReadResult}.
   *
   * @param path the path to read
   * @return a {@link ReadResult} grouping records by their matched class; never {@code null}
   * @throws FixedFormatIOException if the path cannot be opened or an IO error occurs
   */
  public ReadResult read(Path path) {
    return read(path, StandardCharsets.UTF_8);
  }

  /**
   * Eagerly reads all records from {@code path} using the given charset and returns
   * a {@link ReadResult}.
   *
   * @param path    the path to read
   * @param charset the character encoding to apply
   * @return a {@link ReadResult} grouping records by their matched class; never {@code null}
   * @throws FixedFormatIOException if the path cannot be opened or an IO error occurs
   */
  public ReadResult read(Path path, Charset charset) {
    return withReader(path, charset, this::read);
  }

  private void readWithMappingCallback(Reader reader,
                                       BiConsumer<Class<?>, Object> callback) {
    BufferedReader buffered = toBuffered(reader);
    long[] lineCounter = {0L};
    try (buffered) {
      String line;
      while ((line = buffered.readLine()) != null) {
        processor.processLine(line, ++lineCounter[0], callback);
      }
    } catch (IOException e) {
      throw readFailure(e, lineCounter[0] + 1);
    }
  }

  // --- process ---

  /**
   * Reads all records from {@code reader} and dispatches each to the handler registered
   * for its class in {@code registry}.
   *
   * <p>Classes not present in the registry are silently ignored — they are still parsed,
   * but no handler is invoked. Because the registry is supplied per call rather than stored
   * in the reader, the same {@link FixedFormatReader} instance is safe to use from multiple
   * threads with independent registries, provided that all configured strategies and the
   * {@link com.ancientprogramming.fixedformat4j.format.FixedFormatManager} are also thread-safe.
   * The built-in strategies and
   * {@link com.ancientprogramming.fixedformat4j.format.impl.FixedFormatManagerImpl} are thread-safe
   * and satisfy this requirement.</p>
   *
   * <pre>{@code
   * reader.process(source, new HandlerRegistry()
   *     .on(HeaderRecord.class, this::onHeader)
   *     .on(DetailRecord.class, this::onDetail));
   * }</pre>
   *
   * @param reader   the source of lines; closed when this method returns
   * @param registry the typed handlers to invoke per matched class; must not be {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public void process(Reader reader, HandlerRegistry registry) {
    Objects.requireNonNull(reader, "reader must not be null");
    requireNonNullOrClose(registry, "registry must not be null", reader);
    readWithMappingCallback(reader, registry::dispatch);
  }

  /**
   * Reads all records from {@code inputStream} using UTF-8 encoding and dispatches each to
   * its handler in {@code registry}.
   *
   * @param inputStream the source stream; closed when this method returns
   * @param registry    the typed handlers to invoke per matched class; must not be {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public void process(InputStream inputStream, HandlerRegistry registry) {
    process(inputStream, StandardCharsets.UTF_8, registry);
  }

  /**
   * Reads all records from {@code inputStream} using the given charset and dispatches each to
   * its handler in {@code registry}.
   *
   * @param inputStream the source stream; closed when this method returns
   * @param charset     the character encoding to apply
   * @param registry    the typed handlers to invoke per matched class; must not be {@code null}
   * @throws FixedFormatIOException if an IO error occurs while reading
   */
  public void process(InputStream inputStream, Charset charset, HandlerRegistry registry) {
    Objects.requireNonNull(inputStream, "inputStream must not be null");
    requireNonNullOrClose(registry, "registry must not be null", inputStream);
    withReader(inputStream, charset, r -> { process(r, registry); return null; });
  }

  /**
   * Reads all records from {@code path} using UTF-8 encoding and dispatches each to
   * its handler in {@code registry}.
   *
   * @param path     the path to read
   * @param registry the typed handlers to invoke per matched class; must not be {@code null}
   * @throws FixedFormatIOException if the path cannot be opened or an IO error occurs
   */
  public void process(Path path, HandlerRegistry registry) {
    process(path, StandardCharsets.UTF_8, registry);
  }

  /**
   * Reads all records from {@code path} using the given charset and dispatches each to
   * its handler in {@code registry}.
   *
   * @param path     the path to read
   * @param charset  the character encoding to apply
   * @param registry the typed handlers to invoke per matched class; must not be {@code null}
   * @throws FixedFormatIOException if the path cannot be opened or an IO error occurs
   */
  public void process(Path path, Charset charset, HandlerRegistry registry) {
    Objects.requireNonNull(registry, "registry must not be null");
    withReader(path, charset, r -> { process(r, registry); return null; });
  }

  // --- openStream ---

  /**
   * Returns a lazy {@link Stream} of parsed records backed by {@code reader}.
   *
   * <p>The caller is responsible for closing the stream. The underlying reader is closed
   * automatically when the stream is closed. Always use {@code try}-with-resources:</p>
   * <pre>{@code
   * try (Stream<Object> s = reader.openStream(source)) {
   *     s.forEach(this::handleRecord);
   * }
   * }</pre>
   *
   * @param reader the source of lines; closed when the returned stream is closed
   * @return a lazy, ordered, non-null stream of parsed record objects
   * @throws NullPointerException if {@code reader} is {@code null}
   */
  public Stream<Object> openStream(Reader reader) {
    Objects.requireNonNull(reader, "reader must not be null");
    BufferedReader buffered = toBuffered(reader);
    return StreamSupport.stream(new FixedFormatSpliterator(buffered, processor), false)
        .onClose(() -> {
          try {
            buffered.close();
          } catch (IOException e) {
            throw new FixedFormatIOException("IO error closing stream", e);
          }
        });
  }

  /**
   * Returns a lazy {@link Stream} of parsed records from {@code inputStream} using UTF-8 encoding.
   *
   * <p>The caller must close the returned stream (via {@code try}-with-resources).
   * Closing the stream closes the underlying input stream.</p>
   *
   * @param inputStream the source stream; closed when the returned stream is closed
   * @return a lazy, ordered, non-null stream of parsed record objects
   * @throws NullPointerException if {@code inputStream} is {@code null}
   */
  public Stream<Object> openStream(InputStream inputStream) {
    return openStream(inputStream, StandardCharsets.UTF_8);
  }

  /**
   * Returns a lazy {@link Stream} of parsed records from {@code inputStream} using the given charset.
   *
   * <p>The caller must close the returned stream (via {@code try}-with-resources).
   * Closing the stream closes the underlying input stream.</p>
   *
   * @param inputStream the source stream; closed when the returned stream is closed
   * @param charset     the character encoding to apply
   * @return a lazy, ordered, non-null stream of parsed record objects
   * @throws NullPointerException if {@code inputStream} or {@code charset} is {@code null}
   */
  public Stream<Object> openStream(InputStream inputStream, Charset charset) {
    Objects.requireNonNull(inputStream, "inputStream must not be null");
    requireNonNullOrClose(charset, "charset must not be null", inputStream);
    return openStream(decode(inputStream, charset));
  }

  /**
   * Returns a lazy {@link Stream} of parsed records from {@code path} using UTF-8 encoding.
   *
   * <p>The caller must close the returned stream (via {@code try}-with-resources).
   * Closing the stream closes the underlying file.</p>
   *
   * @param path the path to read
   * @return a lazy, ordered, non-null stream of parsed record objects
   * @throws NullPointerException   if {@code path} is {@code null}
   * @throws FixedFormatIOException if the path cannot be opened
   */
  public Stream<Object> openStream(Path path) {
    return openStream(path, StandardCharsets.UTF_8);
  }

  /**
   * Returns a lazy {@link Stream} of parsed records from {@code path} using the given charset.
   *
   * <p>The caller must close the returned stream (via {@code try}-with-resources).
   * Closing the stream closes the underlying file.</p>
   *
   * @param path    the path to read
   * @param charset the character encoding to apply
   * @return a lazy, ordered, non-null stream of parsed record objects
   * @throws NullPointerException   if {@code path} or {@code charset} is {@code null}
   * @throws FixedFormatIOException if the path cannot be opened
   */
  public Stream<Object> openStream(Path path, Charset charset) {
    Objects.requireNonNull(path, "path must not be null");
    Objects.requireNonNull(charset, "charset must not be null");
    try {
      return openStream(decode(Files.newInputStream(path), charset));
    } catch (IOException e) {
      throw new FixedFormatIOException(format("Cannot open path: %s", path), e);
    }
  }

  /**
   * Returns a lazy {@link Stream} of parsed records of type {@code clazz} from {@code reader}.
   *
   * <p>Lines that produce a record of a different type are silently filtered out.
   * The caller must close the returned stream (via {@code try}-with-resources).</p>
   *
   * @param <T>    the record type
   * @param reader the source of lines; closed when the returned stream is closed
   * @param clazz  the type to retain; records of other types are discarded
   * @return a lazy, ordered, non-null stream of {@code T} records
   * @throws NullPointerException if {@code reader} or {@code clazz} is {@code null}
   */
  @SuppressWarnings("unchecked")
  public <T> Stream<T> openStream(Reader reader, Class<T> clazz) {
    Objects.requireNonNull(reader, "reader must not be null");
    requireNonNullOrClose(clazz, "clazz must not be null", reader);
    return openStream(reader).filter(clazz::isInstance).map(r -> (T) r);
  }

  /**
   * Returns a lazy {@link Stream} of parsed records of type {@code clazz} from {@code inputStream}
   * using UTF-8 encoding.
   *
   * @param <T>         the record type
   * @param inputStream the source stream; closed when the returned stream is closed
   * @param clazz       the type to retain; records of other types are discarded
   * @return a lazy, ordered, non-null stream of {@code T} records
   * @throws NullPointerException if {@code inputStream} or {@code clazz} is {@code null}
   */
  @SuppressWarnings("unchecked")
  public <T> Stream<T> openStream(InputStream inputStream, Class<T> clazz) {
    Objects.requireNonNull(inputStream, "inputStream must not be null");
    requireNonNullOrClose(clazz, "clazz must not be null", inputStream);
    return openStream(inputStream).filter(clazz::isInstance).map(r -> (T) r);
  }

  /**
   * Returns a lazy {@link Stream} of parsed records of type {@code clazz} from {@code path}
   * using UTF-8 encoding.
   *
   * @param <T>   the record type
   * @param path  the path to read
   * @param clazz the type to retain; records of other types are discarded
   * @return a lazy, ordered, non-null stream of {@code T} records
   * @throws NullPointerException   if {@code path} or {@code clazz} is {@code null}
   * @throws FixedFormatIOException if the path cannot be opened
   */
  @SuppressWarnings("unchecked")
  public <T> Stream<T> openStream(Path path, Class<T> clazz) {
    Objects.requireNonNull(clazz, "clazz must not be null");
    return openStream(path).filter(clazz::isInstance).map(r -> (T) r);
  }

  // --- factory ---

  /**
   * Returns a new builder for constructing a {@link FixedFormatReader}.
   *
   * @return a fresh builder instance
   */
  public static FixedFormatReaderBuilder builder() {
    return new FixedFormatReaderBuilder();
  }

  /** Unlike {@code InputStreamReader(InputStream, Charset)}, reports invalid input instead of replacing it. */
  private static InputStreamReader decode(InputStream inputStream, Charset charset) {
    return new InputStreamReader(inputStream, charset.newDecoder());
  }

  /** Input is decoded in blocks, so invalid input can be found before the line that contains it is reached. */
  static FixedFormatIOException readFailure(IOException cause, long lineNumber) {
    if (cause instanceof CharacterCodingException) {
      return new FixedFormatIOException(format("Cannot decode line %d or later: the input is not valid in the charset "
          + "used to read it. Pass the charset the input was written in", lineNumber), cause);
    }
    return new FixedFormatIOException(format("IO error reading line %d", lineNumber), cause);
  }

  private static BufferedReader toBuffered(Reader reader) {
    return reader instanceof BufferedReader ? (BufferedReader) reader : new BufferedReader(reader);
  }

  private static <R> R withReader(InputStream inputStream, Charset charset, Function<Reader, R> body) {
    Objects.requireNonNull(inputStream, "inputStream must not be null");
    requireNonNullOrClose(charset, "charset must not be null", inputStream);
    try (InputStreamReader r = decode(inputStream, charset)) {
      return body.apply(r);
    } catch (IOException e) {
      throw new FixedFormatIOException("IO error reading input stream", e);
    }
  }

  private static <R> R withReader(Path path, Charset charset, Function<Reader, R> body) {
    Objects.requireNonNull(path, "path must not be null");
    Objects.requireNonNull(charset, "charset must not be null");
    try (InputStreamReader r = decode(Files.newInputStream(path), charset)) {
      return body.apply(r);
    } catch (IOException e) {
      throw new FixedFormatIOException(format("Cannot open path: %s", path), e);
    }
  }

  /**
   * Returns {@code value} if non-null; otherwise closes {@code resource} (an already-open,
   * caller-supplied stream this method has taken ownership of) and throws
   * {@link NullPointerException}. Used so that validating a later parameter never leaks an
   * earlier, already-open resource.
   */
  private static <T> T requireNonNullOrClose(T value, String message, Closeable resource) {
    if (value == null) {
      closeQuietly(resource);
      throw new NullPointerException(message);
    }
    return value;
  }

  private static void closeQuietly(Closeable closeable) {
    try {
      closeable.close();
    } catch (IOException suppressed) {
      // best-effort close after a validation failure; the validation exception is what matters
    }
  }
}
