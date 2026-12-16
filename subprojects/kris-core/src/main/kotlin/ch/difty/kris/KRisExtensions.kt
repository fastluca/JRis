@file:Suppress("SpellCheckingInspection", "TooManyFunctions")

package ch.difty.kris

import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisTag
import ch.difty.kris.implementation.RisExport
import ch.difty.kris.implementation.RisImport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

//region:import - RISFile lines -> RisRecords

/**
 * Converts a flow of Strings (representing lines in a RIS file) (as receiver) into a flow of [RisRecord]s.
 * May throw a [KRisException] if the line flow cannot be parsed successfully.
 */
public fun Flow<String>.toRisRecords(): Flow<RisRecord> = KRis.process(this)

/**
 * Converts a flow of Strings (representing lines in a RIS file) (as receiver) into a flow of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 */
public fun Flow<String>.toRisImportResults(): Flow<RisImportResult> = KRis.processWithProblems(this)

/**
 * Converts a list of Strings (representing lines in a RIS file) (as receiver) itno a list of [RisRecord]s.
 * May throw a [KRisException] if the line list of Strings cannot be parsed successfully.
 */
public fun List<String>.toRisRecords(): List<RisRecord> = KRis.processList(this)

/**
 * Converts a list of Strings (representing lines in a RIS file) (as receiver) into a list of [RisImportResult]s.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 */
public fun List<String>.toRisImportResults(): List<RisImportResult> = KRis.processListWithProblems(this)

/**
 * Converts a sequence of Strings (representing lines in a RIS file) (as receiver) into a sequence of [RisRecord]s.
 * The lines are consumed lazily in the calling thread, i.e. only as far as needed for the next record.
 * May throw a [KRisException] while consuming the sequence if the lines cannot be parsed successfully.
 */
public fun Sequence<String>.toRisRecords(): Sequence<RisRecord> = RisImport.process(this)

/**
 * Converts a sequence of Strings (representing lines in a RIS file) (as receiver) into a sequence of [RisRecord]s
 * lazily in the calling thread. May throw a [KRisException] if the lines cannot be parsed successfully.
 * The [scope] is no longer used.
 */
@Deprecated(
    message = "The scope is no longer used. Use toRisRecords() without scope instead. Will be removed in 0.7.0.",
    replaceWith = ReplaceWith("this.toRisRecords()"),
)
@OptIn(DelicateCoroutinesApi::class)
@Suppress("UnusedParameter", "UNUSED_PARAMETER")
public fun Sequence<String>.toRisRecords(scope: CoroutineScope = GlobalScope): Sequence<RisRecord> = toRisRecords()

/**
 * Converts a sequence of Strings (representing lines in a RIS file) (as receiver) into a sequence of
 * [RisImportResult]s. The lines are consumed lazily, i.e. only as far as needed for the next result.
 * Does not throw on unknown tags or unparsable values but reports them as [RisImportProblem]s.
 */
public fun Sequence<String>.toRisImportResults(): Sequence<RisImportResult> = RisImport.processWithProblems(this)
//endregion

//region:export - RisRecords -> RISFile lines

/**
 * Converts a flow of [RisRecord]s into a flow of [String]s in RIS file format.
 * Optionally accepts a list of names of RisTags defining a sort order for the RisTags in the file.
 */
@JvmOverloads
public fun Flow<RisRecord>.toRisLines(sort: List<String> = emptyList()): Flow<String> = KRis.build(this, sort)

/**
 * Converts a list of [RisRecord]s into a list of [String]s in RIS file format.
 * Optionally accepts a list of names of RisTags defining a sort order for the RisTags in the file.
 */
@JvmOverloads
public fun List<RisRecord>.toRisLines(sort: List<String> = emptyList()): List<String> =
    runBlocking { asFlow().toRisLines(sort).toList() }

/**
 * Converts a sequence of [RisRecord]s (as receiver) into a sequence of Strings representing lines in RIS file format.
 * The records are consumed lazily in the calling thread, i.e. only as far as needed for the next lines.
 */
public fun Sequence<RisRecord>.toRisLines(): Sequence<String> = RisExport.build(this)

/**
 * Processes a sequence of [RisRecord]s lazily in the calling thread into a sequence of Strings representing lines
 * in RIS file format. The [scope] is no longer used.
 */
@Deprecated(
    message = "The scope is no longer used. Use toRisLines() without scope instead. Will be removed in 0.7.0.",
    replaceWith = ReplaceWith("this.toRisLines()"),
)
@OptIn(DelicateCoroutinesApi::class)
@Suppress("UnusedParameter", "UNUSED_PARAMETER")
public fun Sequence<RisRecord>.toRisLines(scope: CoroutineScope = GlobalScope): Sequence<String> = toRisLines()
//endregion

/**
 * List of the names of all [RisTag]s.
 */
public val risTagNames: List<String> get() = RisTag.entries.map { it.name }
