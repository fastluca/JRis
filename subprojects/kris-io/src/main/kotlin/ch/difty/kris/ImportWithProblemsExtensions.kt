package ch.difty.kris

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.Reader
import java.util.stream.Stream

/**
 * Converts the RISFile lines provided by the [Reader] as receiver into a list of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the reader fails to deliver lines.
 * The reader is closed after all lines have been read.
 */
@JvmOverloads
public fun Reader.processWithProblems(dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisImportResult> =
    KRisIO.processWithProblems(this, dispatchers)

/**
 * Converts the RISFile lines in the [File] provided as receiver into a list of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the file cannot be read successfully.
 */
@JvmOverloads
public fun File.processWithProblems(dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisImportResult> =
    KRisIO.processWithProblems(this, dispatchers)

/**
 * Converts the RISFile lines from the file with the path provided as receiver into a list of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the file cannot be read successfully.
 */
@JvmOverloads
public fun String.processWithProblems(dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisImportResult> =
    KRisIO.processWithProblems(this, dispatchers)

/**
 * Converts the RISFile lines provided by the [InputStream] as receiver into a list of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the stream cannot be read successfully.
 */
@JvmOverloads
public fun InputStream.processWithProblems(dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisImportResult> =
    KRisIO.processWithProblems(this, dispatchers)

/**
 * Converts the RISFile lines provided by the [Reader] as receiver into a stream of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * Failures of the reader surface as [java.io.UncheckedIOException] while consuming the stream.
 * The stream is lazy and closing it closes the underlying reader, see [KRisIO.processToStreamWithProblems].
 */
public fun Reader.processToStreamWithProblems(): Stream<RisImportResult> =
    KRisIO.processToStreamWithProblems(this)

/**
 * Converts the RISFile lines in the [File] provided as receiver into a stream of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the file cannot be read successfully.
 * The stream is lazy and closing it closes the underlying reader, see [KRisIO.processToStreamWithProblems].
 */
public fun File.processToStreamWithProblems(): Stream<RisImportResult> =
    KRisIO.processToStreamWithProblems(this)

/**
 * Converts the RISFile lines from the file with the path provided as receiver into a stream of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the file cannot be read successfully.
 * The stream is lazy and closing it closes the underlying reader, see [KRisIO.processToStreamWithProblems].
 */
public fun String.processToStreamWithProblems(): Stream<RisImportResult> =
    KRisIO.processToStreamWithProblems(this)

/**
 * Converts the RISFile lines provided by the [InputStream] as receiver into a stream of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 * May throw an [IOException] if the stream cannot be read successfully.
 * The stream is lazy and closing it closes the underlying reader, see [KRisIO.processToStreamWithProblems].
 */
public fun InputStream.processToStreamWithProblems(): Stream<RisImportResult> =
    KRisIO.processToStreamWithProblems(this)
