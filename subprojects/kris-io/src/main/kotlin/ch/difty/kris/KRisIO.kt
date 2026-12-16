@file:Suppress("TooManyFunctions")

package ch.difty.kris

import ch.difty.kris.domain.RisRecord
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.FileWriter
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.Reader
import java.io.Writer
import java.util.stream.Stream
import kotlin.streams.asStream

/**
 * Convenience methods offering to directly work with IO methods.
 */
public object KRisIO {

    //region:process -> RISFile lines -> RisRecords

    /**
     * Converts the RISFile lines provided by the reader into a list of [RisRecord]s.
     * May throw an [IOException] if the reader fails to deliver lines
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun process(reader: Reader, dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisRecord> =
        runBlocking(dispatchers.io) {
            val lineFlow = BufferedReader(reader).lineSequence().asFlow()
            KRis.process(lineFlow).toList()
        }

    /**
     * Converts the RISFile lines in the provided [File] into a list of [RisRecord]s.
     * May throw an [IOException] if the file cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun process(file: File, dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisRecord> =
        process(file.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines from the file with the provided path into a list of [RisRecord]s.
     * May throw an [IOException] if the file cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun process(filePath: String, dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisRecord> =
        process(File(filePath).bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the [InputStream] into a list of [RisRecord]s.
     * May throw an [IOException] if the stream cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun process(inputStream: InputStream, dispatchers: DispatcherProvider = DefaultDispatcherProvider): List<RisRecord> =
        process(inputStream.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the reader into a list of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the reader fails to deliver lines.
     * The reader is closed after all lines have been read.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processWithProblems(
        reader: Reader,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ): List<RisImportResult> =
        BufferedReader(reader).use { bufferedReader ->
            runBlocking(dispatchers.io) {
                KRis.processWithProblems(bufferedReader.lineSequence().asFlow()).toList()
            }
        }

    /**
     * Converts the RISFile lines in the provided [File] into a list of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the file cannot be read successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processWithProblems(
        file: File,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ): List<RisImportResult> = processWithProblems(file.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines from the file with the provided path into a list of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the file cannot be read successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processWithProblems(
        filePath: String,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ): List<RisImportResult> = processWithProblems(File(filePath).bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the [InputStream] into a list of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the stream cannot be read successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processWithProblems(
        inputStream: InputStream,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ): List<RisImportResult> = processWithProblems(inputStream.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the reader into a stream of [RisRecord]s.
     * May throw an [IOException] if the reader fails to deliver lines
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processToStream(reader: Reader, dispatchers: DispatcherProvider = DefaultDispatcherProvider): Stream<RisRecord> =
        runBlocking(dispatchers.io) {
            val lineFlow = BufferedReader(reader).lineSequence().asFlow()
            Stream.builder<RisRecord>().apply {
                KRis.process(lineFlow).onEach { add(it) }.lastOrNull()
            }.build()
        }

    /**
     * Converts the RISFile lines in the provided [File] into a stream of [RisRecord]s.
     * May throw an [IOException] if the file cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processToStream(file: File, dispatchers: DispatcherProvider = DefaultDispatcherProvider): Stream<RisRecord> =
        processToStream(file.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines from the file with the provided path into a stream of [RisRecord]s.
     * May throw an [IOException] if the file cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processToStream(filePath: String, dispatchers: DispatcherProvider = DefaultDispatcherProvider): Stream<RisRecord> =
        processToStream(File(filePath).bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the [InputStream] into a stream of [RisRecord]s.
     * May throw an [IOException] if the stream cannot be read successfully.
     * or a [KRisException] if the lines cannot be parsed successfully.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    public fun processToStream(inputStream: InputStream, dispatchers: DispatcherProvider = DefaultDispatcherProvider): Stream<RisRecord> =
        processToStream(inputStream.bufferedReader(), dispatchers)

    /**
     * Converts the RISFile lines provided by the reader into a stream of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     *
     * The stream is lazy: lines are read only as far as needed for the next result.
     * Failures of the reader surface as [java.io.UncheckedIOException] while consuming the stream.
     * Closing the stream closes the reader - consider using try-with-resources (Java) or `use` (Kotlin).
     */
    @JvmStatic
    public fun processToStreamWithProblems(reader: Reader): Stream<RisImportResult> {
        val bufferedReader = reader.buffered()
        return bufferedReader.lines().iterator().asSequence()
            .toRisImportResults()
            .asStream()
            .onClose { bufferedReader.close() }
    }

    /**
     * Converts the RISFile lines in the provided [File] into a stream of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the file cannot be opened. See [processToStreamWithProblems] (Reader)
     * regarding laziness and closing.
     */
    @JvmStatic
    @Throws(IOException::class)
    public fun processToStreamWithProblems(file: File): Stream<RisImportResult> =
        processToStreamWithProblems(file.bufferedReader())

    /**
     * Converts the RISFile lines from the file with the provided path into a stream of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * May throw an [IOException] if the file cannot be opened. See [processToStreamWithProblems] (Reader)
     * regarding laziness and closing.
     */
    @JvmStatic
    @Throws(IOException::class)
    public fun processToStreamWithProblems(filePath: String): Stream<RisImportResult> =
        processToStreamWithProblems(File(filePath).bufferedReader())

    /**
     * Converts the RISFile lines provided by the [InputStream] into a stream of [RisImportResult]s.
     * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
     * See [processToStreamWithProblems] (Reader) regarding laziness and closing.
     */
    @JvmStatic
    public fun processToStreamWithProblems(inputStream: InputStream): Stream<RisImportResult> =
        processToStreamWithProblems(inputStream.bufferedReader())

    //endregion

    //region: build -> RisRecords -> RISFile lines

    /**
     * Converts a list of [RisRecord]s into a list of [String]s in RIS file format, dumping them into the
     * provided [Writer]. Optionally accepts a list of names of RisTags defining a sort order for
     * the RisTags in the file.
     */
    @JvmStatic
    @JvmOverloads
    public fun export(
        records: List<RisRecord>,
        sort: List<String> = emptyList(),
        writer: Writer,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ) {
        writer.use { w ->
            runBlocking(dispatchers.io) {
                KRis.build(records.asFlow(), sort)
                    .buffer(onBufferOverflow = BufferOverflow.SUSPEND)
                    .collect { line ->
                        withContext(dispatchers.io) {
                            w.write(line)
                        }
                    }
            }
        }
    }

    /**
     * Converts a list of [RisRecord]s into a list of [String]s in RIS file format,
     * writing them into the provided [File]. Optionally accepts a list of names of RisTags defining
     * a sort order for the RisTags in the file.
     */
    @JvmStatic
    @JvmOverloads
    public fun export(
        records: List<RisRecord>,
        sort: List<String> = emptyList(),
        file: File,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ) {
        FileWriter(file).use { fileWriter ->
            export(records, sort, fileWriter, dispatchers)
        }
    }

    /**
     * Converts a list of [RisRecord]s into a list of [String]s in RIS file format, writing them into
     * the provided [OutputStream]. Optionally accepts a list of names of RisTags defining a sort order
     * for the RisTags in the file.
     */
    @JvmStatic
    @JvmOverloads
    public fun export(
        records: List<RisRecord>,
        sort: List<String> = emptyList(),
        out: OutputStream,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ) {
        OutputStreamWriter(out).use { writer ->
            export(records, sort, writer, dispatchers)
        }
    }

    /**
     * Converts a list of [RisRecord]s into a list of [String]s in RIS file format, writing them into file with
     * the specified path if possible.
     * Optionally accepts a list of names of RisTags defining a sort order for the RisTags in the file.
     */
    @JvmStatic
    @JvmOverloads
    public fun export(
        records: List<RisRecord>,
        sort: List<String> = emptyList(),
        filePath: String,
        dispatchers: DispatcherProvider = DefaultDispatcherProvider,
    ) {
        FileOutputStream(filePath).use {
            export(records, sort, it, dispatchers)
        }
    }

    //endregion
}
