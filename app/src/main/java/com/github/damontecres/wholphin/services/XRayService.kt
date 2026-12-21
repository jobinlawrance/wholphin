package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.data.model.XRayTimeline
import com.github.damontecres.wholphin.services.hilt.AuthOkHttpClient
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jellyfin.sdk.api.client.ApiClient
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches who is on screen and when from the X-Ray server plugin, if the server has it
 */
@Singleton
class XRayService
    @Inject
    constructor(
        @param:AuthOkHttpClient private val okHttpClient: OkHttpClient,
        private val api: ApiClient,
    ) {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Get the timeline for a media source
         *
         * @return the timeline, or null if the plugin is not installed, the video has not been analysed, or the request failed
         */
        @OptIn(ExperimentalSerializationApi::class)
        suspend fun getTimeline(mediaSourceId: String): XRayTimeline? =
            withContext(WholphinDispatchers.IO) {
                val url =
                    api.baseUrl
                        ?.toHttpUrlOrNull()
                        ?.newBuilder()
                        ?.addPathSegments("XRay/Items")
                        ?.addPathSegment(mediaSourceId)
                        ?.build() ?: return@withContext null
                try {
                    okHttpClient.newCall(Request(url)).execute().use { res ->
                        if (res.isSuccessful) {
                            json.decodeFromStream<XRayTimeline>(res.body.byteStream())
                        } else {
                            if (res.code != 404) Timber.w("X-Ray timeline: HTTP %s", res.code)
                            null
                        }
                    }
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.w(ex, "Could not get the X-Ray timeline")
                    null
                }
            }
    }
