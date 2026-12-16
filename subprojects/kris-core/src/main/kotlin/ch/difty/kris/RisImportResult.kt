package ch.difty.kris

import ch.difty.kris.domain.RisRecord

/**
 * The imported [record] together with the [problems] encountered while importing it.
 * Fields with an unparsable value are left unset in the [record], truncated values are kept truncated.
 *
 * [firstLineNumber] and [lastLineNumber] give the range of lines of the record in the input, counted like
 * [RisImportProblem.lineNumber] (1-based, empty lines included): from the first non-empty line after the
 * preceding record (or the start of the input) to the end of record line (`ER`).
 * Empty lines between records belong to no record. The line numbers of all [problems] lie within this range.
 */
public data class RisImportResult(
    val record: RisRecord,
    val problems: List<RisImportProblem>,
    val firstLineNumber: Int,
    val lastLineNumber: Int,
)
