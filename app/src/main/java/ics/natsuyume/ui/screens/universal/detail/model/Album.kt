package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class Album(
    override val id: String,
    override val title: String,
    val artist: String,
    val songCount: Int,
    val year: Int = 0,
    val duration: String,
    @param:DrawableRes override val artwork: Int
) : DetailContent {
    override val subtitle: String
        get() = artist

    override val metadata: List<DetailMetadata>
        get() = buildList {
            if (year > 0) {
                add(DetailMetadata(key = "year", text = "$year"))
            }
            add(DetailMetadata(key = "song_count", text = "$songCount songs"))
            add(DetailMetadata(key = "duration", text = duration))
        }
}