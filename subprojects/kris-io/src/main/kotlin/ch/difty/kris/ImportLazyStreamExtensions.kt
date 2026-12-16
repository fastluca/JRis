package ch.difty.kris

import ch.difty.kris.domain.RisRecord
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.Reader
import java.util.stream.Stream

/**
 * Converts the RISFile lines provided by the [Reader] as receiver into a lazy stream of [RisRecord]s.
 * The reader is not closed, it belongs to the caller, see [KRisIO.processToLazyStream].
 */
public fun Reader.processToLazyStream(): Stream<RisRecord> = KRisIO.processToLazyStream(this)

/**
 * Converts the RISFile lines in the [File] provided as receiver into a lazy stream of [RisRecord]s.
 * May throw an [IOException] if the file cannot be opened. Closing the stream closes the file,
 * see [KRisIO.processToLazyStream].
 */
public fun File.processToLazyStream(): Stream<RisRecord> = KRisIO.processToLazyStream(this)

/**
 * Converts the RISFile lines from the file with the path provided as receiver into a lazy stream of [RisRecord]s.
 * May throw an [IOException] if the file cannot be opened. Closing the stream closes the file,
 * see [KRisIO.processToLazyStream].
 */
public fun String.processToLazyStream(): Stream<RisRecord> = KRisIO.processToLazyStream(this)

/**
 * Converts the RISFile lines provided by the [InputStream] as receiver into a lazy stream of [RisRecord]s.
 * The input stream is not closed, it belongs to the caller, see [KRisIO.processToLazyStream].
 */
public fun InputStream.processToLazyStream(): Stream<RisRecord> = KRisIO.processToLazyStream(this)
