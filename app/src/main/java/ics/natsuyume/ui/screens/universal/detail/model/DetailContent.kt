package ics.natsuyume.ui.screens.universal.detail.model

data class DetailMetadata(
    val key: String,
    val text: String
)

sealed interface DetailContent {
    val id: String
    val title: String
    val subtitle: String?
    val artwork: Any?
    val metadata: List<DetailMetadata>
}
