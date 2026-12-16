package ch.difty.kris.implementation

import ch.difty.kris.RisImportProblem
import ch.difty.kris.RisImportProblem.Kind
import ch.difty.kris.RisImportProblem.Kind.INVALID_VALUE
import ch.difty.kris.RisImportProblem.Kind.ORPHAN_LINE
import ch.difty.kris.RisImportProblem.Kind.TRUNCATED
import ch.difty.kris.RisImportProblem.Kind.UNKNOWN_TAG
import ch.difty.kris.RisImportProblem.Kind.UNTERMINATED_RECORD
import ch.difty.kris.RisImportProblem.Severity.ERROR
import ch.difty.kris.RisImportResult
import ch.difty.kris.TAG_SEPARATOR
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisTag
import ch.difty.kris.domain.RisType
import ch.difty.kris.truncatedTo

private val TAG_LENGTH = RisTag.ER.name.length
private val START_INDEX_VALUE = TAG_LENGTH + TAG_SEPARATOR.length
/** UTF-8 byte order mark (BOM), an invisible character some exporters put at the start of a file. */
private const val BYTE_ORDER_MARK = "\uFEFF"
private val END_OF_RECORD = Regex("ER  -( |$)")
private val TAG_LINE = Regex("[A-Z][A-Z0-9]  -( |$)")
private val TYPE_LINE = Regex("TY  -( |$)")

/**
 * Assembles [RisImportResult]s from RIS lines, accepted one by one.
 *
 * A line matching `XX  - ` (two character tag) is a tag line. Any other non-blank line continues the value
 * of the preceding tag and is appended to it with a new line.
 *
 * Every problem with severity [RisImportProblem.Severity.ERROR] is delegated to [handleError] (strategy).
 * If [handleError] returns normally, the error is collected and the offending line is skipped.
 * Warnings (e.g. truncated values) are collected without involving [handleError].
 */
internal class RisRecordAssembler(private val handleError: (RisImportProblem) -> Unit) {

    private var record = RisRecord()
    private var problems = mutableListOf<RisImportProblem>()
    private var previousTag: RisTag? = null
    private var lineNumber = 0
    private var firstLineNumber: Int? = null
    private var lastNonBlankLineNumber = 0
    private var hasTypeLine = false

    /**
     * Accepts the next line. Returns the completed [RisImportResult] if the line ends a record
     * (`ER`, or a `TY` line while the open record already has one), null otherwise.
     */
    fun accept(rawLine: String): RisImportResult? {
        lineNumber++
        val line = rawLine.removeSuffix("\r\n").removeSuffix("\n").removeSuffix("\r")
            .let { if (lineNumber == 1) it.removePrefix(BYTE_ORDER_MARK) else it }
        return if (line.isBlank()) null else acceptNonBlank(line)
    }

    /**
     * To be called at the end of the input. Returns the last record if it was not terminated by `ER`
     * (reporting [UNTERMINATED_RECORD]), null otherwise.
     */
    fun finish(): RisImportResult? = firstLineNumber?.let { completeUnterminatedRecord() }

    private fun acceptNonBlank(line: String): RisImportResult? {
        val unterminated = if (hasTypeLine && TYPE_LINE.matchesAt(line, 0)) completeUnterminatedRecord() else null
        if (firstLineNumber == null) firstLineNumber = lineNumber
        lastNonBlankLineNumber = lineNumber
        if (END_OF_RECORD.matchesAt(line, 0)) return completeRecord()
        previousTag = if (TAG_LINE.matchesAt(line, 0)) fillTagLine(line) else fillContinuationLine(line)
        if (previousTag == RisTag.TY) hasTypeLine = true
        return unterminated
    }

    private fun completeUnterminatedRecord(): RisImportResult {
        report(UNTERMINATED_RECORD, RisTag.ER.name, "", "Record not terminated by ER", lastNonBlankLineNumber)
        return completeRecord(lastNonBlankLineNumber)
    }

    private fun completeRecord(lastLineNumber: Int = lineNumber): RisImportResult =
        RisImportResult(record, problems, firstLineNumber ?: lastLineNumber, lastLineNumber).also {
            firstLineNumber = null
            hasTypeLine = false
            record = RisRecord()
            problems = mutableListOf()
            previousTag = null
        }

    private fun report(kind: Kind, tag: String, rawValue: String, reason: String, line: Int = lineNumber) {
        val problem = RisImportProblem(kind, line, tag, rawValue, "$reason in line $line")
        if (problem.severity == ERROR) handleError(problem)
        problems += problem
    }

    /** Sets the value of a tag line. Returns the tag as context for continuation lines, null if unknown. */
    private fun fillTagLine(line: String): RisTag? {
        val tagName = line.substring(0, TAG_LENGTH)
        val rawValue = line.substring(minOf(START_INDEX_VALUE, line.length)).trim()
        val tag = RisTag.fromName(tagName)
        when {
            tag == null -> report(UNKNOWN_TAG, tagName, rawValue, "Unable to parse tag '$tagName'")
            rawValue.isNotEmpty() -> setValue(tag, rawValue)
        }
        return tag
    }

    /** Appends a continuation line to the value of the preceding tag. Returns that tag as context. */
    private fun fillContinuationLine(line: String): RisTag? {
        val tag = previousTag
        when {
            tag == null -> report(ORPHAN_LINE, "", line, "Unable to assign line to a tag")
            tag.kClass == RisType::class -> report(INVALID_VALUE, tag.name, line, invalidValueReason(tag))
            else -> appendTo(tag, line)
        }
        return tag
    }

    @Suppress("UNCHECKED_CAST")
    private fun appendTo(tag: RisTag, line: String) {
        when (val current = tag.getFrom(record)) {
            is MutableList<*> -> (current as MutableList<String>).apply {
                if (isEmpty()) add(line) else set(lastIndex, last() + "\n" + line)
            }
            else -> setValue(tag, (current as String?)?.let { "$it\n$line" } ?: line)
        }
    }

    private fun setValue(tag: RisTag, rawValue: String) {
        tag.typeSafeValueFrom(rawValue)?.let { tag.setInto(record, it) }
            ?: report(INVALID_VALUE, tag.name, rawValue, invalidValueReason(tag))
        tag.maxLength?.takeIf { rawValue.length > it }?.let {
            report(TRUNCATED, tag.name, rawValue, "Value of tag '${tag.name}' truncated to $it characters")
        }
    }

}

private fun invalidValueReason(tag: RisTag) = "Unable to parse value of tag '${tag.name}'"

/** Returns the value converted to the type of the tag - or null if it cannot be converted. */
private fun RisTag.typeSafeValueFrom(rawValue: String): Any? = when (kClass) {
    RisType::class -> RisType.entries.firstOrNull { it.name == rawValue }
    else -> rawValue.truncatedTo(maxLength)
}
