@file:Suppress("unused", "SpellCheckingInspection", "UNUSED_VARIABLE", "RedundantExplicitType")

package ch.difty.kris.guide

import ch.difty.kris.KRisException
import ch.difty.kris.RisImportProblem
import ch.difty.kris.RisImportResult
import ch.difty.kris.accept
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisTag
import ch.difty.kris.domain.RisType
import ch.difty.kris.process
import ch.difty.kris.processToLazyStream
import ch.difty.kris.processToLazyStreamWithProblems
import ch.difty.kris.processWithProblems
import ch.difty.kris.risTagNames
import ch.difty.kris.toRisImportResults
import ch.difty.kris.toRisLines
import ch.difty.kris.toRisRecords
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.stream.Stream

//region records-file

// tag::risRecords[]
val record1 = RisRecord(
    type = RisType.JOUR,
    authors = mutableListOf("Shannon, Claude E."),
    publicationYear = "1948/07//",
    title = "A Mathematical Theory of Communication",
    secondaryTitle = "Bell System Technical Journal",
    startPage = "379",
    endPage = "423",
    volumeNumber = "27"
)
val record2 = RisRecord(
    type = RisType.JOUR,
    authors = mutableListOf("Turing, Alan Mathison"),
    publicationYear = "1948/07//",
    periodicalNameFullFormatJO = "Proc. of London Mathematical Society",
    title = "On computable numbers, with an application to the Entscheidungsproblem",
    secondaryTitle = "Bell System Technical Journal",
    startPage = "230",
    endPage = "265",
    volumeNumber = "47",
    issue = "1",
    primaryDate = "1937"
)
// end::risRecords[]

fun listToRisLines() {
    // tag::listToRisLines[]
    val lines: List<String> = listOf(record1, record2).toRisLines()
    // end::listToRisLines[]
}

@Suppress("UNUSED_VARIABLE")
fun listToRisLinesWithSort() {
    // tag::listToRisLinesWithSort[]
    val sort: List<String> = listOf("SP", "EP", "T1")
    val lines: List<String> = listOf(record1, record2).toRisLines(sort)
    // end::listToRisLinesWithSort[]
}

fun getListOfRisTagsAsString() {
    // tag::getListOfRisTagsAsString[]
    // import ch.difty.kris.risTags
    val namesOfAllRisTags = risTagNames
    // end::getListOfRisTagsAsString[]
}

fun writingToFileManually() {
    // tag::writingToFileManually[]
    val lines: List<String> = listOf(record1, record2).toRisLines()

    // writing the lines to file, one of many possibilities
    val content: String = lines.joinToString(separator = "")
    File("export.ris").writeText(content)
    // end::writingToFileManually[]
}

fun writerAccept() {
    // tag::writerAccept[]
    val writer = File.createTempFile("export.ris", null, null).bufferedWriter()

    writer.accept(listOf(record1, record2))
    // end::writerAccept[]
}

fun fileAccept() {
    // tag::fileAccept[]
    val file = File.createTempFile("export.ris", null, null)

    file.accept(listOf(record1, record2))
    // end::fileAccept[]
}

fun streamAccept() {
    // tag::streamAccept[]
    val outputStream = File.createTempFile("export.ris", null, null).outputStream()

    outputStream.accept(listOf(record1, record2))
    // end::streamAccept[]
}

fun pathAccept() {
    // tag::pathAccept[]
    "export.ris".accept(listOf(record1, record2))
    // end::pathAccept[]
}

@Suppress("UNUSED_VARIABLE")
fun flowToRisLines() {
    // tag::flowToRisLines[]
    val flow = flowOf(record1, record2)

    val risLines: Flow<String> = flow.toRisLines()
    // end::flowToRisLines[]
}

@Suppress("UNUSED_VARIABLE")
fun sequenceToRisLines() {
    // tag::sequenceToRisLines[]
    val records: Sequence<RisRecord> = sequenceOf(record1, record2)

    val risLines: Sequence<String> = records.toRisLines() // lazy, in the calling thread
    // end::sequenceToRisLines[]
}

fun pathAcceptFlow() {
    // tag::pathAcceptFlow[]
    val risLines: Flow<String> = flowOf(record1, record2).toRisLines()

    runBlocking {
        val content: String = risLines.toList().joinToString(separator = "")
        File("export.ris").writeText(content)
    }
    // end::pathAcceptFlow[]
}

//endregion

//region file-records

@Suppress("UNUSED_VARIABLE")
fun process() {
    // tag::process[]
    val fromFile: List<RisRecord> = File("import.ris").process()
    val fromPath: List<RisRecord> = "import.ris".process()
    // reader and input stream belong to the caller, KRis does not close them
    val fromReader: List<RisRecord> = File("import.ris").bufferedReader().use { it.process() }
    val fromInputStream: List<RisRecord> = File("import.ris").inputStream().use { it.process() }
    // end::process[]
}

fun processCatchingKRisException() {
    // tag::processCatchingKRisException[]
    try {
        File("import.ris").process()
    } catch (e: KRisException) {
        val problem: RisImportProblem? = e.problem
        println("${problem?.kind} in line ${problem?.lineNumber}: ${problem?.rawValue}")
    }
    // end::processCatchingKRisException[]
}

fun processWithProblems() {
    // tag::processWithProblems[]
    val results: List<RisImportResult> = File("import.ris").processWithProblems()

    results.forEach { (record, problems, firstLineNumber, lastLineNumber) ->
        println("${record.title} (lines $firstLineNumber-$lastLineNumber)")
        problems.forEach { problem ->
            println("  ${problem.severity} ${problem.kind} in line ${problem.lineNumber}: ${problem.rawValue}")
        }
    }
    // end::processWithProblems[]
}

fun processToLazyStream() {
    // tag::processToLazyStream[]
    File("import.ris").processToLazyStream().use { records: Stream<RisRecord> ->
        records.forEach { record -> println(record.title) }
    }
    // end::processToLazyStream[]
}

fun processToLazyStreamWithProblems() {
    // tag::processToLazyStreamWithProblems[]
    File("import.ris").processToLazyStreamWithProblems().use { results: Stream<RisImportResult> ->
        results.filter { it.problems.isNotEmpty() }.forEach { println(it.problems) }
    }
    // end::processToLazyStreamWithProblems[]
}

@Suppress("UNUSED_VARIABLE", "UNREACHABLE_CODE")
fun processLinesInMemory() {
    // tag::processLinesInMemory[]
    val lines: List<String> = TODO()
    val lineSequence: Sequence<String> = TODO()
    val lineFlow: Flow<String> = TODO()

    val records: List<RisRecord> = lines.toRisRecords()
    val recordSequence: Sequence<RisRecord> = lineSequence.toRisRecords() // lazy, in the calling thread
    val recordFlow: Flow<RisRecord> = lineFlow.toRisRecords() // non-blocking
    // end::processLinesInMemory[]
}

@Suppress("UNUSED_VARIABLE", "UNREACHABLE_CODE")
fun processLinesInMemoryWithProblems() {
    // tag::processLinesInMemoryWithProblems[]
    val lines: List<String> = TODO()
    val lineSequence: Sequence<String> = TODO()
    val lineFlow: Flow<String> = TODO()

    val results: List<RisImportResult> = lines.toRisImportResults()
    val resultSequence: Sequence<RisImportResult> = lineSequence.toRisImportResults()
    val resultFlow: Flow<RisImportResult> = lineFlow.toRisImportResults()
    // end::processLinesInMemoryWithProblems[]
}

fun tagValues() {
    // tag::tagValues[]
    val record: RisRecord = File("import.ris").process().first()

    record.tagValues().forEach { (tag: RisTag, value: Any) -> println("$tag: $value") }
    // end::tagValues[]
}
//endregion
