package dev.cmdrchara.songlass.core.tags

import dev.cmdrchara.songlass.core.model.EditableTags

/** Only explicitly selected fields are changed; an empty selected value removes an optional tag. */
enum class BulkTagField {
    Title, Artist, Album, AlbumArtist, TrackNumber, DiscNumber, Date;

    fun valueOf(tags: EditableTags): String = when (this) {
        Title -> tags.title
        Artist -> tags.artist
        Album -> tags.album
        AlbumArtist -> tags.albumArtist
        TrackNumber -> tags.trackNumber
        DiscNumber -> tags.discNumber
        Date -> tags.date
    }

    internal fun set(tags: EditableTags, value: String): EditableTags = when (this) {
        Title -> tags.copy(title = value)
        Artist -> tags.copy(artist = value)
        Album -> tags.copy(album = value)
        AlbumArtist -> tags.copy(albumArtist = value)
        TrackNumber -> tags.copy(trackNumber = value)
        DiscNumber -> tags.copy(discNumber = value)
        Date -> tags.copy(date = value)
    }
}

class BulkTagPatch(values: Map<BulkTagField, String>) {
    // Do not retain a mutable UI map in a reviewed operation.
    val values: Map<BulkTagField, String> = values.toMap()
    val isEmpty: Boolean get() = values.isEmpty()

    fun applyTo(original: EditableTags): EditableTags = values.entries.fold(original) { tags, (field, value) ->
        field.set(tags, value.trim())
    }
}
