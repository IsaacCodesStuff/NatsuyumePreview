package ics.natsuyume.ui.transitions

object AlbumSharedKeys {

    fun artwork(albumId: String) =
        "album-$albumId"

    fun title(albumId: String) =
        "album-$albumId-title"

    fun artist(albumId: String) =
        "album-$albumId-artist"

    fun year(albumId: String) =
        "album-$albumId-year"

    fun songCount(albumId: String) =
        "album-$albumId-song_count"

    fun duration(albumId: String) =
        "album-$albumId-duration"
}