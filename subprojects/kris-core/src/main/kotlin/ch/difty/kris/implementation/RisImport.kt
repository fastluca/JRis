package ch.difty.kris.implementation

import ch.difty.kris.KRisException
import ch.difty.kris.RisImportProblem
import ch.difty.kris.RisImportResult
import ch.difty.kris.abbreviatedTo
import ch.difty.kris.domain.RisRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

private const val MAX_RAW_VALUE_LENGTH_IN_MESSAGE = 100

internal object RisImport {

    /**
     * Converts a flow of [String]s, conforming to the RIS format into a flow of [RisRecord]s.
     * Throws a [KRisException] on the first problem encountered.
     */
    internal fun process(lineFlow: Flow<String>): Flow<RisRecord> = parse(lineFlow, ::throwKRisException).map { it.record }

    /**
     * Converts a sequence of [String]s, conforming to the RIS format into a sequence of [RisRecord]s.
     * Throws a [KRisException] on the first problem encountered. The lines are consumed lazily.
     */
    internal fun process(lines: Sequence<String>): Sequence<RisRecord> = parse(lines, ::throwKRisException).map { it.record }

    /**
     * Converts a flow of [String]s, conforming to the RIS format into a flow of [RisImportResult]s,
     * reporting the problems encountered instead of throwing.
     */
    internal fun processWithProblems(lineFlow: Flow<String>): Flow<RisImportResult> = parse(lineFlow) {}

    /**
     * Converts a sequence of [String]s, conforming to the RIS format into a sequence of [RisImportResult]s,
     * reporting the problems encountered instead of throwing. The lines are consumed lazily.
     */
    internal fun processWithProblems(lines: Sequence<String>): Sequence<RisImportResult> = parse(lines) {}

    /**
     * Parses the lines into [RisImportResult]s, delegating every error encountered to [handleError] (strategy).
     */
    private fun parse(lineFlow: Flow<String>, handleError: (RisImportProblem) -> Unit): Flow<RisImportResult> = flow {
        val assembler = RisRecordAssembler(handleError)
        lineFlow.collect { line -> assembler.accept(line)?.let { emit(it) } }
        assembler.finish()?.let { emit(it) }
    }

    /**
     * Parses the lines lazily into [RisImportResult]s, delegating every error encountered to [handleError] (strategy).
     */
    private fun parse(lines: Sequence<String>, handleError: (RisImportProblem) -> Unit): Sequence<RisImportResult> = sequence {
        val assembler = RisRecordAssembler(handleError)
        lines.forEach { line -> assembler.accept(line)?.let { yield(it) } }
        assembler.finish()?.let { yield(it) }
    }

    private fun throwKRisException(problem: RisImportProblem): Nothing =
        throw KRisException("${problem.message}: '${problem.rawValue.abbreviatedTo(MAX_RAW_VALUE_LENGTH_IN_MESSAGE)}'", problem)
}
