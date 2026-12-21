package com.github.damontecres.wholphin.data.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class XRayTimelineTest {
    private val json = Json { ignoreUnknownKeys = true }

    private val timeline =
        json.decodeFromString<XRayTimeline>(
            """
            {
              "Preview": false,
              "People": [
                { "Id": "a3eb27c01b3efd7685f6f2f17e20bc2c", "Name": "Cary Grant", "Role": "Peter Joshua" },
                { "Name": "Audrey Hepburn" }
              ],
              "Scenes": [
                { "Start": 10.0, "End": 20.5, "People": [1, 0] },
                { "Start": 30.0, "End": 40.0, "People": [0, 7] }
              ]
            }
            """.trimIndent(),
        )

    @Test
    fun decodesTheServersJson() {
        assertEquals("a3eb27c01b3efd7685f6f2f17e20bc2c", timeline.people[0].id)
        assertEquals("Peter Joshua", timeline.people[0].role)
        assertEquals(null, timeline.people[1].id)
        assertEquals(2, timeline.scenes.size)
    }

    @Test
    fun listsPeopleInTheSceneInOrder() {
        assertEquals(listOf("Audrey Hepburn", "Cary Grant"), timeline.peopleAt(10.seconds).map { it.name })
        assertEquals(listOf("Audrey Hepburn", "Cary Grant"), timeline.peopleAt(20.seconds).map { it.name })
    }

    @Test
    fun sceneEndIsNotPartOfIt() {
        assertTrue(timeline.peopleAt(40.seconds).isEmpty())
    }

    @Test
    fun nobodyBetweenScenes() {
        assertTrue(timeline.peopleAt(25.seconds).isEmpty())
        assertTrue(timeline.peopleAt(0.seconds).isEmpty())
    }

    @Test
    fun skipsIndexesOutsideTheCast() {
        assertEquals(listOf("Cary Grant"), timeline.peopleAt(35.seconds).map { it.name })
    }
}
