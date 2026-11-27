package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class Playlist(
    override val id: String,
    val name: String,
    val songCount: Int,
    val duration: String,
    @param:DrawableRes override val artwork: Int
) : DetailContent {
    override val title: String
        get() = name

    override val subtitle: String?
        get() = null

    override val metadata: List<DetailMetadata>
        get() = listOf(
            DetailMetadata(key = "song_count", text = "$songCount songs"),
            DetailMetadata(key = "duration", text = duration)
        )
}
