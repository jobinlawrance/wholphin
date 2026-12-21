package com.github.damontecres.wholphin.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration
import kotlin.time.DurationUnit

/**
 * Who is on screen and when, from the X-Ray server plugin (https://github.com/jobinlawrance/jellyfin-xray)
 *
 * Served at `/XRay/Items/{mediaSourceId}` when the plugin has analysed the video
 */
@Serializable
data class XRayTimeline(
    @SerialName("People") val people: List<CastMember> = emptyList(),
    @SerialName("Scenes") val scenes: List<Scene> = emptyList(),
) {
    /**
     * @param id the person's Jellyfin item ID, without dashes, if the server knows it
     */
    @Serializable
    data class CastMember(
        @SerialName("Id") val id: String? = null,
        @SerialName("Name") val name: String,
        @SerialName("Role") val role: String? = null,
    )

    /**
     * A stretch of the video, from [start] up to [end] in seconds, during which the same [people] are listed
     *
     * @param people indexes into [XRayTimeline.people], leading roles first
     */
    @Serializable
    data class Scene(
        @SerialName("Start") val start: Double,
        @SerialName("End") val end: Double,
        @SerialName("People") val people: List<Int>,
    )

    /**
     * The people listed at the given playback position, leading roles first
     */
    fun peopleAt(position: Duration): List<CastMember> {
        val seconds = position.toDouble(DurationUnit.SECONDS)
        val scene = scenes.firstOrNull { seconds >= it.start && seconds < it.end } ?: return emptyList()
        return scene.people.mapNotNull { people.getOrNull(it) }
    }
}
