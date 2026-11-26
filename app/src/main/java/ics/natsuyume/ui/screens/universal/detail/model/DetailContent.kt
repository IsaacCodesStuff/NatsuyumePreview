package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class DetailMetadata(
    val key: String,
    val text: String
)

sealed interface DetailContent {
    val id: String
    val title: String
    val subtitle: String?
    @get:DrawableRes
    val artwork: Int
    val metadata: List<DetailMetadata>
}
