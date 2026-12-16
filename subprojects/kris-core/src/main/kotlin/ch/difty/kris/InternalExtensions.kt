package ch.difty.kris

internal fun String.truncatedTo(maxLength: Int?): String = when {
    maxLength != null -> substring(0, kotlin.math.min(maxLength, length))
    else -> this
}

/** Returns the string cut to [maxLength] characters, followed by an ellipsis if it was longer. */
internal fun String.abbreviatedTo(maxLength: Int): String = if (length > maxLength) take(maxLength) + "…" else this
