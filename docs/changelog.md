---
title: Changelog
description: >-
  Release history and changelog for fixedformat4j, the Java fixed-width / flat-file library.
---

# Changelog

## 1.10.0 (unreleased)

### Read this before upgrading

**Wrong data now gives an error instead of a wrong value.** Numbers, dates and booleans are no longer cut to fit their
field, and dates that do not exist are no longer turned into other dates. You get a `FixedFormatException` instead. A
job that has always worked can therefore fail the first time it meets such data. Earlier versions continued with a
different value, without an error.

| Change | Who should check | What to do |
|---|---|---|
| A number that does not fit throws an exception | Everyone who exports numbers, especially if the cutting was intended | Widen the field, or reduce the number before exporting |
| A date or boolean that does not fit throws an exception | Date patterns, or true and false values, longer than the field | Widen the field |
| Dates that do not exist are rejected on load | Everyone who loads dates, especially files with `00000000` for "no date" | Set `nullChar = '0'` for "no date", or correct the data |
| The position of a decimal delimiter in the data is used | Files where the number of decimals differs from `decimals` | Remove any correction you made for wrongly read values |
| Custom sign characters are written | Fields that set `positiveSign` or `negativeSign` | Check that the receiving system expects them |
| Custom formatters and null sentinels on nested records are used on export | Nested record fields with `formatter`, `nullChar` or `nullValue` | Check that the formatter's `format` method is implemented |
| A nested record may not overwrite the next field | Nested records longer than their field | Correct `length` |
| Input that is not valid in the charset is rejected | `FixedFormatReader` with a `Path` or `InputStream`, especially when no charset is given (UTF-8) | Pass the charset the file was written in |
| Characters the charset cannot encode are rejected | `FixedFormatWriter` with an `OutputStream` | Use a charset that has the characters |
| No delimiter is written when `decimals = 0` | Fields that also set `useDecimalDelimiter = true` | Check that the receiving system accepts `00123` instead of `0123.` |
| Repeating fields are fully validated | Repeating enum fields, and date fields with a pattern | Widen the field or correct the pattern |
| A nested object without `@Record` on its class throws an exception | Code that exports subclasses or proxies | Annotate the subclass, or unwrap the proxy |

There are no API changes. Files written by earlier versions still load, except for dates that do not exist, records that
the stricter validation of repeating fields rejects, and files read with the wrong charset.

### Bug fixes with changed behaviour

- **Exporting a number that does not fit in its field now throws `FixedFormatException`**
  ([#225](https://github.com/jeyben/fixedformat4j/issues/225)) — the number was cut, so a different number was
  written without an error. In a 5-wide field, `123456` was exported as `23456` and `1234.56` (2 decimals) as
  `23456`. The message names the getter, the value and the length.

  **An export that ran before can now fail when it meets such a number.** With `FixedFormatWriter`,
  the records before it have then already been written. Widen the field, or reduce the number yourself if only part
  of it should be written. Numbers that fit are exported exactly as before. Leading zeros may
  still be dropped (`0.99` as `99` in a 2-wide field), and text is still cut to the field length. The check is a
  length comparison per exported number.
- **A decimal delimiter in the data now decides where the fraction starts** — with 2 decimals, `12.5` was loaded as
  `1.25`, and with `decimals = 0` as `125`. It is now loaded as `12.5`. Data without a delimiter is still read with the
  declared number of decimals.
- **Dates that do not exist are rejected** — `20240231` was loaded as 29 February, and `20241345` in a `java.util.Date`
  field as 14 February 2025. Midnight written as 24:00 and times skipped by daylight saving still load. A valid date
  costs at most one extra check; only text that is rejected is parsed again.
- **A missing sign no longer mixes up the digits** — with `sign = APPEND`, `12345` was loaded as `51234`, and with
  `sign = PREPEND`, `10345` as `1345`. The number is now read as it stands.
- **`positiveSign` and `negativeSign` are now used on export**, and by the whole-number types on load. Export always
  wrote `+` and `-`. `Sign.remove` now returns a leading `-` for every negative number, whichever character the data
  uses; this only matters for custom number formatters that look for another character.
- **Dates and booleans that do not fit in their field throw `FixedFormatException`** — they were cut, like numbers.
- **A nested record that is longer than its field no longer overwrites the next field** — the export fails instead. A
  nested record that no other field follows may still be longer.
- **A custom `formatter` on a field with a `@Record` type is now used on export** — it was only used on load.
- **`nullChar` and `nullValue` now work on nested records**, on load and on export.
- **A line that ends inside a repeating field now fails with `FixedFormatException`** when the collection cannot hold
  `null` (primitive arrays and `SortedSet`). A raw Java exception stopped the whole file, even with
  `ParseErrorStrategy.skipAndLog()`.
- **`FixedFormatReader` rejects input that is not valid in the charset** — an ISO-8859-1 file read as UTF-8 was loaded
  with `J�rgen` instead of `Jørgen`. The whole read now fails with a `FixedFormatIOException`, also with
  `ParseErrorStrategy.skipAndLog()`. To replace invalid input as before, pass your own `InputStreamReader`. Reading
  works the same way otherwise, with no extra pass over the data.
- **`FixedFormatWriter` rejects characters that the charset cannot encode** when writing to an `OutputStream`, as it
  already did for a `Path`. They were replaced by `?`.
- **`decimals = 0` with `useDecimalDelimiter = true` no longer loses the first digit**
  ([#182](https://github.com/jeyben/fixedformat4j/issues/182)) — a delimiter was written
  even though there were no decimals. In a 5-wide field, `12345` was exported as `2345.` and is now exported as
  `12345`.

  **The exported text also changes for values that did fit:** `123` was exported as `0123.` and is now `00123`.
  The number is the same, and data written with the old trailing delimiter still loads. Only fields that combine
  these two settings are affected. Check any receiving system that expects the trailing delimiter.
- **Repeating fields (`@Field(count > 1)`) now get the same enum-length and date/time-pattern validation as single
  fields**, at runtime and in `fixedformat4j-processor`. An enum constant wider than its slot was cut without an
  error: `ONE` with `length = 2` was exported as `ON`.

  **Stricter:** a record with such a field now fails on the first `load` or `export`, even if the constant that is
  too long is never used. Widen the field or correct the pattern.
- **Exporting a nested `@Record` field whose value is a subclass without its own `@Record` now throws
  `FixedFormatException`** — padding was written in place of the data, without an error. Annotate the subclass, or
  unwrap the value if it is a proxy.

## 1.9.3 (2026-12-27)

### Bug fixes

- **`FixedFormatWriter` now closes its output when the records fail to supply an iterator**
  ([#182](https://github.com/jeyben/fixedformat4j/issues/182)) — for example when a `Stream` has already been
  consumed. The writer, output stream or file was left open; it is now closed before the exception reaches the
  caller, as documented. Exported output is unchanged. Reported by
  [xujiantop-crypto](https://github.com/xujiantop-crypto).

## 1.9.2 (2026-12-27)

### Bug fixes

Found in the bug hunt in [#182](https://github.com/jeyben/fixedformat4j/issues/182). Exported output is unchanged.

- **Loading a line too short to reach a nested `@Record` field no longer throws `NullPointerException`** —
  the nested field is now `null`, like every other field type in that situation.
- **`FixedFormatWriter`/`FixedFormatReader` now close a caller-supplied stream when a later argument
  (`records`, `charset`, `registry`, `clazz`) is `null`**, honouring their "closed when this method returns"
  contract; previously the `NullPointerException` left it open.

## 1.9.1 (2026-06-17)

### Bug fixes

- **Custom `formatter=` on enum fields no longer triggers the enum length check** ([#161](https://github.com/jeyben/fixedformat4j/issues/161)) —
  The enum field-length validation measured the longest enum `name()` (LITERAL) or the ordinal
  digit count (NUMERIC) and rejected the field when that exceeded `@Field(length)`. That premise
  only holds for the built-in `EnumFormatter`. When a field declares its own `formatter=`, the
  enum's name/ordinal is irrelevant — the custom formatter emits its own representation (e.g. a
  single-character code) — yet the check still fired and blocked `load`/`export`.

  The check is now skipped whenever a non-default formatter is declared, in both validation layers
  in lock-step: the runtime (`FieldValidator.doValidateEnumFieldLength`) no longer throws, and the
  compile-time annotation processor (`FieldChecker.checkEnumLength`) no longer reports a `javac`
  error. This loosens an activation gate but only ever *removes* a hard error — strictly more
  permissive, round-trip-safe, no migration.

## 1.9.0 (2026-06-12)

### New features

- **Micrometer instrumentation — new optional `fixedformat4j-micrometer` artifact**
  ([#120](https://github.com/jeyben/fixedformat4j/issues/120)) —
  decorator-based metrics for any Micrometer registry (Spring Boot Actuator, Quarkus,
  Micronaut, plain Java). `FixedFormatMetrics.of(registry).instrument(manager)` publishes
  `fixedformat.load` / `fixedformat.export` timers tagged by record class, a
  `fixedformat.parse.errors` counter tagged by record class and field, and a
  `fixedformat.metadata.cache.classes` gauge; wrapper factories (`countLines`,
  `countUnmatched`, `countParseErrors`) plug into the existing `FixedFormatReaderBuilder`
  strategy seams for `fixedformat.reader.lines.processed` / `.unmatched` / `.errors`. See
  [Metrics](usage/metrics).

  The core `fixedformat4j` artifact is unchanged and gains no dependencies. Performance
  ([#140](https://github.com/jeyben/fixedformat4j/issues/140)): timers are cached per record
  class in a GC-safe `ClassValue` and reader counters are resolved once per wrapper, so the
  steady-state cost is just the timer sample (two `System.nanoTime()` calls) per operation or
  one counter increment per line — tens of nanoseconds, only on instrumented managers/readers;
  applications without the module are completely unaffected.

- **Schema introspection API — `FixedFormatIntrospector`** ([#117](https://github.com/jeyben/fixedformat4j/issues/117)) —
  query the field layout of a `@Record` class at runtime. `FixedFormatManagerImpl` now also
  implements the new narrow `FixedFormatIntrospector` interface, whose `introspect(Class<?>)`
  returns one immutable `FieldInfo` per effective `@Field` (ordered by offset): property name,
  offset, length, data type, resolved alignment, padding char, `nullChar`/`nullValue` sentinels,
  formatter class, repeat count, and nested-record flag. Intended for documentation generators,
  UI form builders, format-drift detection, and layout assertions in tests — see
  [Schema introspection](usage/introspection).

  Delivered as a separate interface rather than an addition to `FixedFormatManager`, so existing
  third-party manager implementations remain source and binary compatible.

  Performance: `introspect()` reuses the same cached per-class metadata as `load()`/`export()`
  (scan and validation run once per class); each call performs only an O(fields) mapping with no
  I/O. It triggers the same validation as `load()`, so it doubles as a startup preflight check.

- **Compile-time annotation validation — new optional `fixedformat4j-processor` artifact**
  ([#118](https://github.com/jeyben/fixedformat4j/issues/118)) —
  an annotation processor that validates `@Field` / `@Record` configuration during `javac`, so
  misconfigurations surface as compile errors instead of a `FixedFormatException` on the first
  runtime use of the class. Checked at compile time: invalid `@FixedFormatPattern` values, enum
  values wider than `@Field(length)`, `nullChar` / `nullValue` on primitive types and their
  mutual exclusion, all `@Field(length = -1)` rest-of-line rules, fields running past a fixed
  `@Record(length)`, and overlapping field offsets. Enable it via Maven
  `annotationProcessorPaths` or Gradle `annotationProcessor` — see
  [Compile-time validation](usage/compile-time-validation).

  Strictly opt-in: projects that do not add the processor compile and run exactly as on 1.8.x,
  and the runtime validation remains in place as the safety net. Note that the two layout
  checks (record-length overflow, overlapping offsets) are **stricter than the runtime**, which
  tolerates both silently — enabling the processor can turn latent configuration bugs in
  existing code into compile errors.

  Performance: the processor runs inside `javac` only. It is never on the runtime classpath
  and adds zero runtime cost — no classloading, no reflection, no memory at application
  runtime.

- **Java `record` support — constructor-based field binding** ([#119](https://github.com/jeyben/fixedformat4j/issues/119)) —
  `@Record` classes can now be Java `record` types (JDK 16+). Annotate the record components
  directly; `load()` binds all parsed values through the canonical constructor in one call, and
  `export()` reads through the component accessors. Every annotation — `@Field`, `@Fields`,
  `@FixedFormatPattern`, `@FixedFormatDecimal`, `@FixedFormatNumber`, `@FixedFormatBoolean`,
  `@FixedFormatEnum` — applies to record components exactly as to getter methods, including
  nested `@Record` components, repeating fields (`count > 1`), and `nullChar` / `nullValue`.

  ```java
  @Record
  public record CustomerRecord(
      @Field(offset = 1,  length = 10) String customerId,
      @Field(offset = 11, length = 20) String customerName) {}
  ```

  Strictly opt-in by class shape: conventional setter-based classes are processed exactly as
  before, and the artifact still runs on Java 11 — record binding activates only when a record
  class is encountered, which by definition requires a JDK 16+ runtime.

  Performance: reflective access to the record API (component discovery, canonical-constructor
  lookup) happens **once per class** inside the cached metadata build — the same one-time cost
  the setter path already pays. The per-`load()` hot path performs a single cached
  `MethodHandle` constructor invoke instead of one invoke per setter; there is no
  `Method.invoke`-style reflection per record loaded.

- **`@Field.nullValue` — literal null sentinel string** ([#130](https://github.com/jeyben/fixedformat4j/issues/130)) —
  Complement to `nullChar` for feeds where the null marker is a specific **mixed-character**
  string rather than a uniform pad of one character. A slice equal to `nullValue` loads as
  `null`; a `null` value exports as `nullValue` verbatim, bypassing the formatter.

  ```java
  // 4-char implied-decimal column: "0000" → 0, "9998" → null, "0501" → 50.1
  @Field(offset = 1, length = 4, align = Align.RIGHT, paddingChar = '0', nullValue = "9998")
  @FixedFormatDecimal(decimals = 1)
  public BigDecimal getRate() { return rate; }
  ```

  Strictly opt-in (active only when non-empty; default `""`), so existing records are
  unaffected. Applies per element on repeating fields (`count > 1`), exactly like `nullChar`.
  Validation rejects a `nullValue` whose length differs from `length`, use on rest-of-line
  (`length = -1`) or primitive-typed fields, and combining `nullChar` with `nullValue` on
  the same field — the two attributes are mutually exclusive.

- **Pluggable type registry on `FixedFormatManagerImpl`** ([#116](https://github.com/jeyben/fixedformat4j/issues/116)) —
  Adds a builder API to `FixedFormatManagerImpl` that lets callers register a custom
  type-to-formatter mapping once at startup instead of repeating `formatter=` on every `@Field`
  getter for unsupported types (e.g. `UUID`, `BigInteger`, `Instant`).

  ```java
  FixedFormatManager manager = FixedFormatManagerImpl.builder()
      .registerType(UUID.class, UUIDFormatter.class)
      .build();
  ```

  Custom registrations shadow built-in formatters; last-registration wins on duplicates and no
  exception is thrown. This means fixedformat4j can add new built-in types in future releases
  without breaking any consumer who already registered a formatter for that type.

  The `FixedFormatManager` interface is unchanged; the builder is accessed via the concrete
  implementation's static `builder()` method. The existing `create()` factory and the
  `new FixedFormatManagerImpl()` constructor continue to work identically to before.

- **`FixedFormatWriter` — write-side IO symmetry** ([#114](https://github.com/jeyben/fixedformat4j/issues/114)) —
  Adds `FixedFormatWriter`, a new type in `com.ancientprogramming.fixedformat4j.io.write` that
  provides the same ergonomic, fluent API for writing fixed-format files that `FixedFormatReader`
  provides for reading. The writer owns resource management (opening, flushing, closing) and line
  delimiting; formatting of each record is still delegated to `FixedFormatManager.export()`.

  Obtain an instance via the builder:

  ```java
  FixedFormatWriter writer = FixedFormatWriter.builder()
      .charset(StandardCharsets.ISO_8859_1)   // optional; default UTF-8
      .lineSeparator("\r\n")                   // optional; default System.lineSeparator()
      .build();
  ```

  Three target types are supported; `OutputStream` and `Path` additionally accept an explicit
  `Charset` argument (default is UTF-8):

  - **`Writer`** — `write(Writer, Iterable<?>)` / `write(Writer, Stream<?>)`
  - **`OutputStream`** — `write(OutputStream, Iterable<?>)` / `write(OutputStream, Stream<?>)` + explicit-charset overloads
  - **`Path`** — `write(Path, Iterable<?>)` / `write(Path, Stream<?>)` + explicit-charset overloads

  Both `Iterable<?>` (covers any `List`, `Set`, or custom collection) and `Stream<?>` (lazy, avoids
  materialising all records in memory) are accepted as record sources. For `Stream<?>` inputs the
  writer consumes but does **not** close the stream — the caller retains ownership.

  Heterogeneous mixed-type lists are supported out of the box: each element's runtime type is used
  to locate the `@Record` annotation, so `List.of(header, detail1, footer)` works without extra
  configuration.

  Instances are thread-safe; all fields are `final` and each `write` call is independent.

- **`FixedFormatReader.openStream()` — lazy stream processing** ([#115](https://github.com/jeyben/fixedformat4j/issues/115)) —
  Adds `openStream()` methods to `FixedFormatReader` that return a lazy `Stream` backed by a
  `Spliterator`, so callers can process arbitrarily large files with bounded memory. Records are
  read and parsed one at a time on demand rather than loading the entire file into a `List` upfront.

  The `open` prefix signals that the caller owns the stream lifecycle and must close it via
  `try`-with-resources — closing the stream automatically closes the underlying reader or file.

  Two overload families are provided:

  - **Untyped** — `openStream(Reader)`, `openStream(InputStream)`, `openStream(InputStream, Charset)`,
    `openStream(Path)`, `openStream(Path, Charset)` — return `Stream<Object>`
  - **Typed** — `openStream(Reader, Class<T>)`, `openStream(InputStream, Class<T>)`,
    `openStream(Path, Class<T>)` — filter to records of the requested type and return `Stream<T>`
    without requiring a cast at the call site

  All configured strategies (`MultiMatchStrategy`, `UnmatchStrategy`, `ParseErrorStrategy`) and the
  `excludeLines` filter apply identically to the streaming path.

  ```java
  // Process a large file record by record — only one line in memory at a time
  try (Stream<DetailRecord> s = reader.openStream(Path.of("data.txt"), DetailRecord.class)) {
      s.filter(r -> r.getAmount() > 0)
       .forEach(this::process);
  }
  ```

### Performance improvements

Repeating fields (`@Field(count > 1)`) are significantly faster to load and export:

- **Repeating-field metadata is cached per class** — element type resolution, format instructions, formatter lookup, and per-element contexts were previously rebuilt with reflection on every `load()`/`export()` call; they are now computed once and reused, the same design non-repeating fields have used since 1.7.0. In the bundled JMH benchmark, loading a record with a 10-element repeating field got ~1.9× faster and exporting ~1.25× faster.
- **`ByTypeFormatter` resolves its delegate once** — `parse()` and `format()` no longer instantiate the type-specific formatter reflectively on every call.
- **Enum fields are cheaper** — the enum constants array is cached instead of being cloned on every `NUMERIC` parse.
- **Fewer per-call allocations** — a compiled regex in decimal parsing replaced with a simple character scan, and redundant padding loops removed from export.
- **Decimal export skips `DecimalFormat`** — decimal values are already exactly-scaled `BigDecimal`s when serialized, so the locale-sensitive `DecimalFormat` round trip (plus grouping-character stripping) was replaced with `toPlainString()`. Identical output on Latin-digit-locale JVMs, ~15% faster small-record export, and the thread-local `DecimalFormat` cache is gone. Output is now guaranteed locale-independent: previously, a JVM defaulting to a locale with non-Latin digits (e.g. some Arabic configurations) could export localized digit characters that the ASCII-only parser was unable to round-trip. Null values now flow through `BigDecimal.ZERO` and the common path, producing the same bytes as the previous pre-computed zero string (pinned by tests, including a new locale-independence test).

A new `RepeatingBenchmark` was added to the `benchmarks/` module to track the repeating-field path.

### Bug fixes

- **LEFT-aligned signed numbers no longer lose their leading digit** — `Sign.PREPEND` and `Sign.APPEND` made room for the sign by always dropping the *first* character of the aligned value. Correct for RIGHT alignment (where that character is padding), but with LEFT alignment it was the value's leading digit: exporting `5` into a 5-wide PREPEND field produced `"+    "` and round-tripped as `0`. The sign slot is now freed from the padded side. **Behaviour change:** export output for `@FixedFormatNumber(sign=PREPEND|APPEND)` fields with LEFT alignment changes from corrupt to correct; RIGHT-aligned output is byte-for-byte unchanged.
- **NUMERIC enum ordinal 0 survives a round trip with `paddingChar='0'`** — ordinal 0 exports as an all-zeros field (e.g. `"000"`), which padding-stripping reduced to an empty string that loaded as `null`. In NUMERIC mode with `'0'` padding, a stripped-empty field now parses as ordinal 0. **Behaviour change:** `load()` of such a field returns the ordinal-0 constant instead of `null`; blank space-padded fields still load as `null`, and LITERAL mode is unchanged.
- **Parse failures keep their root cause** — `DateFormatter`, `LocalDateFormatter`, and `LocalDateTimeFormatter` rethrew `FixedFormatException` without chaining the underlying `ParseException`/`DateTimeParseException`, discarding error-index diagnostics. The cause is now chained; exception type and message are unchanged.

### Dependency changes

- **commons-lang3 removed** — the library's last 17 `StringUtils` calls were replaced with
  Java 11 natives (`String.repeat`, plain `substring`, explicit null/empty checks), so the
  Apache Commons Lang dependency is gone. `fixedformat4j` now has a single compile-scope
  dependency: `slf4j-api`. **Action required only if** your project relied on fixedformat4j
  transitively providing commons-lang3 — declare it directly in that case.

### Build

- The library, samples, and benchmarks modules now compile with `--release 11` instead of
  `source`/`target`, so builds on newer JDKs are validated against the Java 11 API signature.
- Internal code modernized to Java 9–11 idioms: diamond on anonymous `ClassValue` subclasses,
  `Map.ofEntries` for the built-in formatter registry, `List.copyOf` for cached field metadata,
  and primitive parameters in the export padding path.

### Known limitations (documented, unchanged)

- `DateFormatter` (legacy `java.util.Date`) uses lenient `SimpleDateFormat` parsing: an invalid date like `20269999` rolls over instead of failing. The `java.time` formatters reject such input. Prefer `LocalDate`/`LocalDateTime` for strict validation.
- Signed fields (`PREPEND`/`APPEND`) reserve one character for the sign: a value that exactly fills the field width loses a digit.
- A blank `Boolean` field loads as `false` (not `null`), and a `null` value exports as the configured falseValue.
- Pattern-based formatters assume the pattern produces fixed-length output; variable-length patterns (e.g. `MMMM`) may interact badly with padding restoration.

### Refactoring

- **`FieldValidator` extracted** — six validation methods moved out of `FixedFormatManagerImpl` into a dedicated package-private class; the manager now has a single responsibility (load/export orchestration).
- **`DecimalFormatCache` extracted** — `DecimalFormat` thread-local caching infrastructure separated from `AbstractDecimalFormatter`, keeping formatting logic and caching concerns in separate classes.
- **Reduced boilerplate in number formatters** — duplicate `asString()` bodies in `IntegerFormatter`, `ShortFormatter`, and `LongFormatter` collapsed via a shared `valueOrNull()` helper on `AbstractNumberFormatter`.
- **Reduced boilerplate in decimal formatters** — duplicate `asObject()` pattern in `DoubleFormatter`, `FloatFormatter`, and `BigDecimalFormatter` collapsed via a shared `resolveDecimalString()` helper on `AbstractDecimalFormatter`.

No behaviour change for existing annotated record classes, custom formatters, or serialized fixed-width data.

---

## 1.8.2 (2026-06-17)

### Bug fixes

- **Custom `formatter=` on enum fields no longer triggers the enum length check** ([#161](https://github.com/jeyben/fixedformat4j/issues/161)) —
  The enum field-length validation measured the longest enum `name()` (LITERAL) or the ordinal
  digit count (NUMERIC) and rejected the field when that exceeded `@Field(length)`. When a field
  declares its own `formatter=`, the enum's name/ordinal is irrelevant — the custom formatter
  emits its own representation (e.g. a single-character code) — yet the check still fired and
  blocked `load`/`export`. The runtime check is now skipped whenever a non-default formatter is
  declared. This loosens an activation gate but only ever *removes* a hard error — strictly more
  permissive, round-trip-safe, no migration. Forward-ported from the 1.7.4 maintenance release.

---

## 1.8.1 (2026-05-05)

### Performance improvements

`load()` and `export()` are measurably faster, especially for workloads that process many records or hit the same record class repeatedly:

- **Less reflection per call** — formatter instances are resolved once at cache-warm time instead of being created fresh on every field operation.
- **Date and time fields are cheaper** — `DateTimeFormatter` and `SimpleDateFormat` instances are cached and reused, eliminating the most expensive allocation in date parsing and formatting.
- **Tighter memory use** — internal maps are pre-sized and constant string values are pre-computed at startup rather than rebuilt on every operation.

**No API or behaviour change.** Existing annotated record classes, custom formatters, and serialized fixed-width data are unaffected. Upgrade by bumping the version number.

---

## 1.8.0 (2026-05-01)

### Breaking changes

- **Removed deprecated `protected FixedFormatManagerImpl#readDataAccordingFieldAnnotation`** ([#109](https://github.com/jeyben/fixedformat4j/issues/109)) —
  The method was deprecated since #77 (1.7.0) and was never on the live `load()` path, which has used
  `ClassMetadataCache` exclusively since that release. Only consumers that `extend FixedFormatManagerImpl`
  and override or call this method are affected; consumers using the `FixedFormatManager` interface are
  unaffected.

  **Migration:** subclassers should drive parsing through `FixedFormatManager#load(Class, String)` instead.

- **`@Record(align)` now uses `RecordAlign` instead of `Align`** ([#81](https://github.com/jeyben/fixedformat4j/issues/81)) —
  A new two-value enum `RecordAlign { LEFT, RIGHT }` replaces `Align` as the type of `@Record#align()`.
  Because `Align` includes the `INHERIT` sentinel, which has no meaning at the record level, the old
  type admitted a combination that was only detectable at runtime (and was rejected with a
  `FixedFormatException` since 1.7.1). `RecordAlign` makes that mistake impossible at compile time
  and removes the runtime check.

  **Migration:** replace `Align.LEFT` / `Align.RIGHT` with `RecordAlign.LEFT` / `RecordAlign.RIGHT`
  on every `@Record` annotation that specifies the `align` attribute:

  ```java
  // Before (1.7.x)
  @Record(length = 20, align = Align.RIGHT)
  public class MyRecord { … }

  // After (1.8.0+)
  @Record(length = 20, align = RecordAlign.RIGHT)
  public class MyRecord { … }
  ```

  Records that do not specify `align` are **unaffected** — the default (`RecordAlign.LEFT`)
  preserves the existing behaviour. The `Align` enum itself is unchanged and continues to be
  used for `@Field(align = …)`.

### New features

- **`FixedFormatReader` — file and stream processing** ([#82](https://github.com/jeyben/fixedformat4j/issues/82),
  [#95](https://github.com/jeyben/fixedformat4j/issues/95)) —
  Reads fixed-format records from files, streams, or `Reader`s line-by-line, routing each line
  to one or more `@Record`-annotated classes via `LinePattern` discriminators. Three factories cover
  the common cases: `LinePattern.prefix("HDR")`, `LinePattern.positional(int[], String)` for
  multi-position checks (e.g. type code at offset 0..2 plus a sub-type at offset 7..8), and
  `LinePattern.matchAll()` for catch-all routing. Patterns are bucketed into hash tables at build
  time, so per-line routing is near O(1) regardless of how many record types are registered.
  `FixedFormatReader` is unparameterized.

  Two output shapes:
  - `read()` — returns `ReadResult`, a type-safe class-keyed container; `get(Class<R>)` returns `List<R>` with no cast required. Also provides `getAll()`, `contains(Class<?>)`, and `classes()`.
  - `process(source, HandlerRegistry)` — push-style; dispatches each parsed record to the typed `Consumer<R>` registered in a per-call `HandlerRegistry`. Classes absent from the registry are silently ignored. Because the registry is supplied at call time, the same reader is safe to use from multiple threads.

  Every shape accepts `Reader`, `InputStream`, or `Path`; stream overloads default to UTF-8.

  Three configurable strategies: `MultiMatchStrategy` (`firstMatch` / `throwOnAmbiguity` /
  `allMatches`), `UnmatchStrategy` (`skip` / `throwException`), and `ParseErrorStrategy`
  (`throwException` / `skipAndLog`). An `excludeLines(Predicate<String>)` pre-filter runs
  before pattern matching and bypasses `UnmatchStrategy`.

  `RecordMapping<T>` is the public value type carrying the class and pattern for each registered
  mapping; it is surfaced as the parameter and return type of `MultiMatchStrategy.resolve()`.
  Consumers implementing a custom `MultiMatchStrategy` must reference it directly.

  `FixedFormatIOException` (extends `FixedFormatException`) is thrown on underlying `IOException`.

  ```java
  import com.ancientprogramming.fixedformat4j.io.read.LinePattern;

  FixedFormatReader reader = FixedFormatReader.builder()
      .addMapping(HeaderRecord.class, LinePattern.prefix("HDR"))
      .addMapping(DetailRecord.class, LinePattern.prefix("DTL"))
      .build();

  ReadResult result = reader.read(Path.of("data.txt"));
  List<HeaderRecord> headers = result.get(HeaderRecord.class); // no cast
  List<DetailRecord> details = result.get(DetailRecord.class); // no cast
  ```

  See [File processing](usage/file-processing) for a complete guide.

- **`@Field(length = -1)` — rest-of-line field** ([#97](https://github.com/jeyben/fixedformat4j/issues/97)) —
  A `String` field may now declare `length = -1` to capture everything from its `offset` to the
  end of the line, regardless of how long that line is. This is useful for free-text trailers,
  comments, or variable-length payloads appended after a fixed-width prefix.

  Constraints validated at startup: only `String` return type, `count = 1`, no `align`, no
  `paddingChar` override, no `nullChar`. The `@Field(length = -1)` field must be the last field
  (highest `offset`) in the record. Combining `@Record(length = …)` with a rest-of-line field is
  rejected because record-level padding would corrupt the verbatim round-trip.

  ```java
  @Record
  public class LogRecord {
      @Field(offset = 1, length = 3)
      public String getLevel() { … }          // e.g. "INF", "ERR"

      @Field(offset = 4, length = -1)
      public String getMessage() { … }        // captures remainder of each line
  }
  ```

### Bug fixes

- **Classloader leak prevention via `ClassValue`** ([#89](https://github.com/jeyben/fixedformat4j/issues/89)) —
  The three JVM-level caches (`ClassMetadataCache`, `FixedFormatManagerImpl.VALIDATED_CLASSES`, and
  `AbstractPatternFormatter.PATTERN_LENGTH_CACHE`) were backed by static
  `ConcurrentHashMap<Class<?>, …>` instances. A `ConcurrentHashMap` holds **strong references** to
  its keys, so a `Class` used as a key can never be garbage-collected — even after all application
  references to it are gone. In multi-classloader environments (OSGi, servlet containers, Spring
  Boot DevTools, Jakarta EE) this causes the child `ClassLoader` that defined the record class to
  be retained indefinitely, leaking all classes it loaded.

  All three caches are now backed by `ClassValue<T>`. Computed values are stored inside the
  `Class` object itself; when the record class's defining `ClassLoader` becomes unreachable the
  cached metadata is collected with it — no external map, no leak.

  **No API or behaviour change.** Existing annotated record classes, custom formatters, and
  serialized fixed-width data are unaffected.

---

## 1.7.4 (2026-06-17)

### Bug fixes

- **Custom `formatter=` on enum fields no longer triggers the enum length check** ([#161](https://github.com/jeyben/fixedformat4j/issues/161)) —
  The enum field-length validation measured the longest enum `name()` (LITERAL) or the ordinal
  digit count (NUMERIC) and rejected the field when that exceeded `@Field(length)`. When a field
  declares its own `formatter=`, the enum's name/ordinal is irrelevant — the custom formatter
  emits its own representation (e.g. a single-character code) — yet the check still fired and
  blocked `load`/`export`. The runtime check is now skipped whenever a non-default formatter is
  declared. This loosens an activation gate but only ever *removes* a hard error — strictly more
  permissive, round-trip-safe, no migration.

  1.7.4 is the corrected republish of 1.7.3, whose Maven Central artifact was built from the wrong
  sources by a release-tooling bug; use 1.7.4.

---

## 1.7.2 (2026-04-20)

### Behaviour changes

- **`@Field(nullChar = …)` now activates when `nullChar == paddingChar`** ([#84](https://github.com/jeyben/fixedformat4j/issues/84)) —
  The activation gate for null-aware handling is relaxed so that setting `nullChar` equal to
  `paddingChar` is a supported, idiomatic configuration — the "blank-is-null" convention.
  Previously this combination was documented as a no-op; it now enables the same load and
  export semantics as the distinct-sentinel configuration.

  Typical uses:

  ```java
  // All spaces means null (e.g. optional date)
  @Field(offset = 1, length = 8, paddingChar = ' ', nullChar = ' ')
  public Date getInvoiceDate() { … }

  // All zeros means null (e.g. optional numeric with zero-padding)
  @Field(offset = 9, length = 5, align = Align.RIGHT, paddingChar = '0', nullChar = '0')
  public Integer getQuantity() { … }
  ```

  **Migration:** the prior `nullChar != paddingChar` activation rule is removed from the
  javadoc. Records that intentionally set `nullChar == paddingChar` to get no-op behaviour
  (none known) should omit `nullChar` instead.

## 1.7.1 (2026-04-18)

### Breaking changes

- **`@Field.align()` default changed from `Align.LEFT` to `Align.INHERIT`** —
  The raw annotation value returned by `fieldAnnotation.align()` is now `Align.INHERIT` for
  any field that does not set `align` explicitly. The *effective runtime behaviour* is
  unchanged — the framework resolves `INHERIT` to `LEFT` via the enclosing `@Record`'s
  `align` default — but code that reads the annotation directly (annotation processors,
  reflection tools, custom bootstrap code) and passes the result to `Align.apply()` or
  `Align.remove()` will now receive an `UnsupportedOperationException`.

  **Migration:** read `FormatInstructions.getAlignment()` instead of the raw annotation
  (it is already resolved), or guard against `Align.INHERIT` before calling `apply`/`remove`.

- **`Align.INHERIT` new enum constant** — The `Align` enum gains a third value. `switch`
  statements over `Align` without an explicit `default` arm now have an unhandled case.
  Add a `default:` branch (or an explicit `case INHERIT:`) that throws or delegates
  appropriately.

### New features

- **Opt-in `nullChar` attribute on `@Field` to represent null values** ([#29](https://github.com/jeyben/fixedformat4j/issues/29)) —
  Adds a `nullChar` attribute to the `@Field` annotation that lets callers distinguish a
  genuinely-absent field from a zero or empty value.

  **Activation rule:** null-aware handling is enabled only when `nullChar` differs from
  `paddingChar`. The default value (`'\0'`) is a sentinel that can never appear in a regular
  fixed-width payload, so all existing records retain their pre-1.7.1 behaviour unchanged.

  - **On load** — if every character in the field slice equals `nullChar`, the setter is not
    invoked and the field stays `null`. Configuring `nullChar` on a primitive-typed field
    throws `FixedFormatException` at validation time.
  - **On export** — if the getter returns `null`, the field is emitted as `length` copies of
    `nullChar`, bypassing the formatter entirely.

  For repeating fields (`count > 1`) the check is applied **per element**: each slot is evaluated independently. Primitive array element types (e.g. `int[]`) cannot hold `null` and are unaffected.

  ```java
  // Null and zero are now distinguishable:
  // "     " (spaces) → null   "00042" → 42
  @Field(offset = 1, length = 5, align = Align.RIGHT, paddingChar = '0', nullChar = ' ')
  public Integer getAmount() { … }
  ```

- **Record-level default alignment via `@Record(align = …)`** ([#30](https://github.com/jeyben/fixedformat4j/issues/30)) —
  Adds an `align` attribute to the `@Record` annotation that sets a default alignment for all
  fields in the record. Individual fields may still override it with an explicit `@Field(align = …)`.
  The effective runtime behaviour for existing records is unchanged: `@Record.align()` defaults to
  `Align.LEFT`, and fields that inherit that default continue to behave as they did before.
  See the breaking-change note above regarding the raw `@Field.align()` annotation value.

  ```java
  // Before — alignment repeated on every field
  @Record(length = 20)
  public class MyRecord {
    @Field(offset = 1, length = 10, align = Align.RIGHT, paddingChar = '0')
    public Integer getField1() { … }

    @Field(offset = 11, length = 10, align = Align.RIGHT, paddingChar = '0')
    public Integer getField2() { … }
  }

  // After — alignment declared once at record level
  @Record(length = 20, align = Align.RIGHT)
  public class MyRecord {
    @Field(offset = 1, length = 10, paddingChar = '0')
    public Integer getField1() { … }

    @Field(offset = 11, length = 10, paddingChar = '0')
    public Integer getField2() { … }
  }
  ```

### Bug fixes

- **Null nested `@Record` field now exports as padding instead of throwing** ([#45](https://github.com/jeyben/fixedformat4j/issues/45)) —
  Exporting a parent record whose nested `@Record` field is `null` previously threw a
  `FixedFormatException`. It now outputs the field's `paddingChar` repeated for the declared
  `@Field` length, consistent with how all other formatters handle `null` values.

---

## 1.7.0 (2026-04-18)

### Breaking changes

- **`AbstractFixedFormatter.getRemovePadding` removed** — deprecated in 1.6.1 and now deleted.
  Rename any override to `stripPadding`; the signature is identical. The call chain is now
  `parse()` → `stripPadding()` directly.

  ```java
  // Before (1.6.x)
  @Override
  protected String getRemovePadding(String value, FormatInstructions instructions) { … }

  // After (1.7.0+)
  @Override
  protected String stripPadding(String value, FormatInstructions instructions) { … }
  ```

---

### New features

- **Enum support via `@FixedFormatEnum`** ([#67](https://github.com/jeyben/fixedformat4j/issues/67)) —
  Annotate any getter that returns an `enum` type with `@FixedFormatEnum` to control how the value
  is serialised in the fixed-width record. Two modes are available through the `EnumFormat` enum:

  - `LITERAL` (default) — stores and reads the enum constant name (`Enum.name()` / `valueOf()`).
  - `NUMERIC` — stores and reads the ordinal as a zero-padded integer (`Enum.ordinal()` / index lookup).

  ```java
  public enum Status { ACTIVE, INACTIVE }

  // LITERAL (default): stores "ACTIVE" / "INACTIVE"
  @Field(offset = 1, length = 8)
  @FixedFormatEnum
  public Status getStatus() { … }

  // NUMERIC: stores "0" / "1"
  @Field(offset = 1, length = 1)
  @FixedFormatEnum(EnumFormat.NUMERIC)
  public Status getStatus() { … }
  ```

---

### Performance improvements

- **Field metadata caching** ([#77](https://github.com/jeyben/fixedformat4j/issues/77)) —
  `ClassMetadataCache` precomputes and caches all field descriptors per annotated class on first
  use, eliminating repeated annotation scanning on every `load()` / `export()` call. The cache is
  process-wide and thread-safe.

- **MethodHandle dispatch** ([#75](https://github.com/jeyben/fixedformat4j/issues/75)) —
  Getter and setter invocation now uses `MethodHandle` instead of `Method.invoke()`, reducing
  per-call overhead after JIT warmup.

- **Reduced string allocations** ([#76](https://github.com/jeyben/fixedformat4j/issues/76)) —
  Padding and sign handling rewritten to minimise intermediate `String` object creation per field.

---

## 1.6.1 (2026-04-10)

### Bug fixes

- **`DateFormatter` (and `LocalDateFormatter` / `LocalDateTimeFormatter`) no longer over-strips
  padding characters** ([#33](https://github.com/jeyben/fixedformat4j/issues/33)) — When the
  configured `paddingChar` happened to be a character that also appears in the formatted date
  string (e.g. `paddingChar = '0'` with a time value whose seconds component is `00`), the
  previous `stripPadding` implementation removed those characters from the parsed string, leaving
  it too short and causing a `ParseException`. The fix introduces `AbstractPatternFormatter`,
  which overrides `stripPadding` to remove only leading/trailing padding characters rather than
  all occurrences of the character.

---

### Deprecations

- **`AbstractFixedFormatter.getRemovePadding` deprecated** — The method has been renamed to
  `stripPadding`, which better reflects its behaviour (it transforms a string, not returns a value).
  The old name carried a misleading `get` prefix that implied a zero-argument accessor.

  `getRemovePadding` remains callable and fully functional in 1.6.1; it now delegates to
  `stripPadding`. **It will be removed in 1.7.0.**

  **Migration:** rename any override of `getRemovePadding` to `stripPadding` — the signature is
  identical:

  ```java
  // Before (1.6.0 and earlier)
  @Override
  protected String getRemovePadding(String value, FormatInstructions instructions) { … }

  // After (1.6.1+)
  @Override
  protected String stripPadding(String value, FormatInstructions instructions) { … }
  ```

  **Call chain in 1.6.1:** `parse()` → `getRemovePadding()` → `stripPadding()`

  **Call chain in 1.7.0:** `parse()` → `stripPadding()` (direct; `getRemovePadding` removed)

---

## 1.6.0 (2026-04-09)

### New features

- **Repeating fields** — A single `@Field` annotation can now map consecutive same-format slots
  in a record to a Java array or ordered `Collection` via the new `count` attribute.
  Set `count` to the number of repetitions; the getter/setter must return `T[]`, `List<T>`,
  `LinkedList<T>`, `Set<T>`, `SortedSet<T>`, or `Collection<T>`. Each slot occupies `length`
  characters, starting at `offset + length * index`.

  ```java
  // Three 5-character product codes packed consecutively from position 1
  @Field(offset = 1, length = 5, count = 3)
  public String[] getProductCodes() { return productCodes; }

  // Same field mapped to a List
  @Field(offset = 1, length = 5, count = 3)
  public List<String> getProductCodes() { return productCodes; }
  ```

  The new `strictCount` attribute (default `true`) controls what happens when the
  collection size does not match `count` at export time: `true` throws a
  `FixedFormatException`; `false` logs a warning and exports `min(count, actualSize)` elements.

  ```java
  // Lenient: export however many elements are present, up to count
  @Field(offset = 1, length = 5, count = 3, strictCount = false)
  public List<String> getProductCodes() { return productCodes; }
  ```

  See [Repeating fields](usage/annotations#repeating-fields) in the annotation reference and
  [Example 7](examples#example-7--repeating-fields) for a full walkthrough.

- **`LocalDateTime` support** — `java.time.LocalDateTime` is now a first-class field type handled
  automatically by `ByTypeFormatter`. No custom formatter needed. `@FixedFormatPattern` is optional
  — only specify it when your format differs from the default (`yyyy-MM-dd'T'HH:mm:ss`).

  ```java
  // Default pattern — no @FixedFormatPattern needed
  @Field(offset = 1, length = 19)
  public LocalDateTime getCreatedAt() { return createdAt; }

  // Custom pattern — only required when overriding the default
  @Field(offset = 1, length = 14)
  @FixedFormatPattern("yyyyMMddHHmmss")
  public LocalDateTime getCreatedAt() { return createdAt; }
  ```

  String `"2026-04-09T14:30:00"` parses to `LocalDateTime.of(2026, 4, 9, 14, 30, 0)`; exporting
  writes `"2026-04-09T14:30:00"` back.

---

## 1.5.0 (2026-04-08)

### New features

- **Field-level `@Field` and `@Fields` annotations** — `@Field` and `@Fields` can now be placed
  directly on Java fields in addition to getter methods. The manager discovers them at runtime
  and derives the getter/setter by the `get`/`is` naming convention. This enables clean usage
  with Lombok (`@Getter`/`@Setter`) and reduces boilerplate in plain POJOs.

  ```java
  // Plain POJO — annotate the field instead of the getter
  @Record
  public class EmployeeRecord {
      @Field(offset = 1, length = 10)
      private String name;

      @Field(offset = 11, length = 8)
      @FixedFormatPattern("yyyyMMdd")
      private LocalDate hireDate;

      public String getName() { return name; }
      public void setName(String name) { this.name = name; }
      public LocalDate getHireDate() { return hireDate; }
      public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
  }

  // With Lombok — no getter/setter boilerplate needed
  @Getter @Setter @NoArgsConstructor
  @Record
  public class EmployeeRecord {
      @Field(offset = 1, length = 10)
      private String name;

      @Field(offset = 11, length = 8)
      @FixedFormatPattern("yyyyMMdd")
      private LocalDate hireDate;
  }
  ```

  If both the field and its getter carry `@Field`, an error is logged (configuration mismatch)
  and the field annotation is used.

---

## 1.4.0 (2026-04-05)

### New features

- **`LocalDate` support** — `java.time.LocalDate` is now a first-class field type handled automatically by `ByTypeFormatter`. No custom formatter needed. Configure the date pattern with `@FixedFormatPattern` (default: `yyyyMMdd`).

  ```java
  @Field(offset = 1, length = 8)
  @FixedFormatPattern("yyyyMMdd")
  public LocalDate getEventDate() { return eventDate; }
  ```

  String `"20260405"` parses to `LocalDate.of(2026, 4, 5)`; exporting writes `"20260405"` back.

### Breaking changes

- **Java 11 minimum** — Java 8 is no longer supported. The minimum required runtime is Java 11.
- **Logging: SLF4J replaces Commons Logging** — The library no longer depends on Apache Commons Logging. Logging is now done via [SLF4J](https://www.slf4j.org/). If your project relied on the transitive `commons-logging` dependency, you will need to add an SLF4J binding instead (e.g. `logback-classic` or `slf4j-simple`). See [Get It](get-it) for details.

### Documentation

- Added Quick Start guide, Examples page, and an enriched Annotations reference.

---

## 1.3.8 (2026-12-27)

Maintenance release on the 1.3.x line, for projects that still need Java 8. The 1.3.x line is not
actively maintained; on Java 11 or later, use the latest release.

### Security

- **`commons-lang` 2.3 replaced with `commons-lang3` 3.22.0** ([#206](https://github.com/jeyben/fixedformat4j/pull/206)) —
  all `commons-lang` 2.x versions are affected by CVE-2025-48924, with no fix in that line.
  fixedformat4j only uses `StringUtils`. There are no changes to the fixedformat4j API or to how
  records are parsed and exported.

### Upgrade note

- **`commons-lang` 2.x is no longer provided transitively** — if your code uses
  `org.apache.commons.lang.*`, declare that dependency directly or move to `commons-lang3`.

---

## 1.3.4 (2010-12-14)

### Bug fixes

- **Issue #23** — Removed unnecessary restriction of generic type `T` to `java.lang.Number` in `AbstractNumberFormatter`.
- **Issue #24** — Reverted the `paddingChar` honouring change introduced in 1.3.3 (issue #22).

---

## 1.3.3 (2010-12-14)

### New features

- **Issue #20** — `AbstractDecimalFormatter` now supports explicit rounding.

### Bug fixes

- **Issue #16** — `@FixedFormatDecimal` with more than 3 decimal places truncated the fractional digits.
- **Issue #21** — `AbstractDecimalFormatter` `DecimalFormat` usage was not thread-safe.
- **Issue #22** — `AbstractDecimalFormatter` hard-coded `'0'` as the padding character instead of honouring the `paddingChar` annotation setting.

---

## 1.3.2 (2010-12-03)

### Bug fixes

- **Issue #18** — `Sign.APPEND.apply` failed to detect the minus symbol correctly.

---

## 1.3.1

### Bug fixes

- **Issue #14** — Fixed `NullPointerException` during export.

---

## 1.3.0

### New features

- **Issue #7** — Nested `@Record` support: a class annotated with `@Record` can now contain fields whose type is itself a `@Record`-annotated class. Useful for grouping logically related domain objects (e.g. card details inside a larger record).
- **Issue #10** — `ParseException` now exposes getter methods so callers can retrieve structured failure details and build localised error messages rather than relying on the English exception message.
- **Issue #13** — Support for skipping unparseable fields within records.
- Added built-in `Short`/`short` formatter; registered in `ByTypeFormatter`.

---

## 1.2.2 (2008-10-17)

### Bug fixes

- **Issue #9** — Fixed a loading failure when the input string was slightly shorter than the offset of the last field in the record.

---

## 1.2.1 (2008-10-15)

### New features

- **Issue #8** — Added support for annotated static nested classes and inner classes.
- **Issue #6** — Added support for primitive types (`int`, `boolean`, `float`, etc.) in addition to their boxed counterparts. *(contributed by Marcos Lois Bermúdez)*

### Bug fixes

- Fixed a runtime failure when a getter or setter declared an interface or abstract class as its type and the format manager could not determine the concrete data type. *(contributed by Marcos Lois Bermúdez)*

---

## 1.2.0 (2008-06-12)

### New features

- **Issue #5** — Getters starting with `is` (in addition to `get`) can now carry `@Field` annotations.
- Improved error reporting on parse failures: error messages now include the full format context (class name, method name, and all relevant annotation settings).

---

## 1.1.1 (2008-05-29)

### New features

- Added the ability to leave numbers unsigned; unsigned is now the default.

### Changes

- **Issue #4** — `FixedFormatter` interface generified. Custom formatters must be updated to specify the type parameter.

### Bug fixes

- Fixed a bug when parsing numbers from strings with prepended signs.
- Fixed various smaller bugs in the built-in formatters.

---

## 1.1.0 (2008-05-26)

### New features

- Introduced the ability to parse and format signed numbers (`Sign.PREPEND`, `Sign.APPEND`).

---

## 1.0.0 (2008-05-25)

Initial release of fixedformat4j.

