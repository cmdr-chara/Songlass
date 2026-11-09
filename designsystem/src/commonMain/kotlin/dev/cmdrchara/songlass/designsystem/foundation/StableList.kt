package dev.cmdrchara.songlass.designsystem.foundation

import androidx.compose.runtime.Immutable

/**
 * A read-only snapshot list the Compose compiler can treat as stable.
 *
 * Kotlin's `List` is an interface, so the compiler marks every list parameter unstable even when
 * the caller passes `listOf`. A screen that takes such a snapshot then recomposes whenever an
 * ancestor recomposes, including when the bottom chrome changes state during a scroll, and its
 * visible list rows cannot skip. Equality is by content, so a snapshot rebuilt with the same
 * elements is the same input and the rows keep their composition.
 */
@Immutable
class StableList<T> private constructor(private val values: List<T>) : List<T> by values {
    override fun equals(other: Any?): Boolean = other is StableList<*> && values == other.values

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String = values.toString()

    companion object {
        fun <T> of(values: List<T>): StableList<T> = StableList(values)
    }
}

/** Wraps this snapshot for a stable Compose parameter. */
fun <T> List<T>.asStable(): StableList<T> = StableList.of(this)
