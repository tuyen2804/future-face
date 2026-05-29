package com.hlt.facelab.ui.home

data class FeedItemsRemote(
    val baseUrl: String = "",
    val sections: List<FeedSection> = emptyList()
)

data class FeedSection(
    val type: String = "",
    val id: String = "",
    val title: String = "",
    val localizationId: String = "",
    val items: List<FeedItemCard> = emptyList()
)

data class FeedItemCard(
    val title: String = "",
    val localizationId: String = "",
    val subTitle: String? = null,
    val subLocalizationId: String? = null,
    val sample: String = "",
    val isPro: Boolean = false,
    val deeplink: FeedDeeplink? = null
)

data class FeedDeeplink(
    val path: String = "",
    val id: String = "",
    val facelab: FeedDeeplinkFacelab? = null
)

data class FeedDeeplinkFacelab(
    val category: String = "",
    val subCategory: String = "",
    val item: String = ""
)
