package ch.difty.kris.implementation

import ch.difty.kris.TAG_SEPARATOR
import ch.difty.kris.domain.RisRecord
import ch.difty.kris.domain.RisTag
import ch.difty.kris.truncatedTo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val INT_INTERMEDIATE = 1000

private val LINE_SEPARATOR = System.lineSeparator()

internal object RisExport {

    /**
     * Converts a flow of [RisRecord]s into a flow of [String]s in RIS file format.
     * Optionally accepts a list of names of [RisTag]s defining a sort order for the [RisTag]s in the file.
     */
    internal fun build(recordFlow: Flow<RisRecord>, sort: List<String> = emptyList()): Flow<String> = flow {
        val tagOrder = tagOrder(sort)
        var firstRecord = true
        recordFlow.collect { risRecord ->
            if (!firstRecord) emit(LINE_SEPARATOR)
            firstRecord = false
            risRecord.linesIn(tagOrder).forEach { emit(it) }
        }
    }

    /**
     * Converts a sequence of [RisRecord]s lazily into a sequence of [String]s in RIS file format.
     */
    internal fun build(records: Sequence<RisRecord>): Sequence<String> = sequence {
        val tagOrder = tagOrder(emptyList())
        var firstRecord = true
        records.forEach { risRecord ->
            if (!firstRecord) yield(LINE_SEPARATOR)
            firstRecord = false
            yieldAll(risRecord.linesIn(tagOrder))
        }
    }

    /** The tags in the order they are written: by required order, then by [sort] (names of [RisTag]s), then by name. */
    private fun tagOrder(sort: List<String>): List<RisTag> {
        val sortMap = sort.withIndex().associate { RisTag.valueOf(it.value) to it.index }.toMap()
        return RisTag.entries.sortedWith(sortMap.toComparator())
    }

    /** The lines in RIS file format of the [RisRecord] (receiver), with the tags in [tagOrder]. */
    private fun RisRecord.linesIn(tagOrder: List<RisTag>): List<String> = tagOrder.flatMap { tag ->
        when (val recordValue = tag.getFrom(this)) {
            null -> emptyList()
            is List<*> -> recordValue.map { listValue -> tag.withValue(listValue as String) }
            is String -> listOf(tag.withValue(recordValue.truncatedTo(tag.maxLength)))
            else -> listOf(tag.withValue(recordValue))
        }
    }

    private fun RisTag.withValue(value: Any): String = "$this$TAG_SEPARATOR$value$LINE_SEPARATOR"

    /**
     * Sorting
     *
     * * first by fixOrder (where specified), guaranteeing e.g. TY is first and ER is last
     * * then by explicit order as provided to the build call
     * * lastly by tag name
     */
    private fun Map<RisTag, Int>.toComparator(): Comparator<RisTag> =
        compareBy({ it.requiredOrder }, { this[it] ?: INT_INTERMEDIATE }, { it.name })
}
