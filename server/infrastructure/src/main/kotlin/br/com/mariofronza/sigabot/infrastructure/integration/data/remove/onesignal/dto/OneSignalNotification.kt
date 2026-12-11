package br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.dto

import kotlinx.serialization.Serializable

@Serializable
data class OneSignalNotification(
    val app_id: String,
    val included_segments: List<String> = listOf("Subscribed Users"),
    val include_external_user_ids: List<String> = emptyList(),
    val data: OneSignalData,
    val contents: OneSignalContent
)

@Serializable
data class OneSignalData(
    val foo: String = "bar"
)

@Serializable
data class OneSignalContent(
    val en: String
)
