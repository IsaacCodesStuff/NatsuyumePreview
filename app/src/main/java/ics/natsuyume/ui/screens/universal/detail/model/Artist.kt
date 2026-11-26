package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class Artist(
    override val id: String,
    val name: String,
    val albumCount: Int,
    @param:DrawableRes override val artwork: Int
) : DetailContent {
    override val title: String
        get() = name

    override val subtitle: String?
        get() = null

    override val metadata: List<DetailMetadata>
        get() = listOf(
            DetailMetadata(key = "album_count", text = "$albumCount albums")
        )
}
