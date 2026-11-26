package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class Album(
    override val id: String,
    override val title: String,
    val artist: String,
    val songCount: Int,
    val year: Int,
    val duration: String,
    @param:DrawableRes override val artwork: Int
) : DetailContent {
    override val subtitle: String
        get() = artist

    override val metadata: List<DetailMetadata>
        get() = listOf(
            DetailMetadata(key = "year", text = "$year"),
            DetailMetadata(key = "song_count", text = "$songCount songs"),
            DetailMetadata(key = "duration", text = duration)
        )
}