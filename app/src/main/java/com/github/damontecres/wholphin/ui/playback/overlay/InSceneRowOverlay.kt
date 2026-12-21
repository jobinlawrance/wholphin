package com.github.damontecres.wholphin.ui.playback.overlay

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.XRayTimeline
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.PersonCard
import com.github.damontecres.wholphin.ui.cards.personRowCardWidth
import com.github.damontecres.wholphin.ui.components.HiddenFocusBox
import com.github.damontecres.wholphin.ui.ifElse
import com.github.damontecres.wholphin.ui.playback.ControllerViewState
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

/**
 * Shows the people in the current scene, from the X-Ray server plugin
 */
@Composable
fun InSceneRowOverlay(
    player: Player,
    xray: XRayTimeline,
    controllerViewState: ControllerViewState,
    nextState: OverlayViewState?,
    onChangeState: (OverlayViewState) -> Unit,
    modifier: Modifier = Modifier,
) {
    var position by remember(player) { mutableLongStateOf(player.currentPosition) }
    LaunchedEffect(player) {
        while (isActive) {
            position = player.currentPosition
            delay(1000L)
        }
    }
    val imageUrlService = LocalImageUrlService.current
    val cast = remember(xray, position) { xray.peopleAt(position.milliseconds) }
    val people = remember(cast) { cast.map { it.toPerson(imageUrlService) } }

    val focusRequester = remember { FocusRequester() }
    val hiddenFocusRequester = remember { FocusRequester() }
    var focusedId by remember { mutableStateOf<UUID?>(null) }
    LaunchedEffect(people) {
        // When the scene changes and the focused person has left it, start again from the first one
        if (people.none { it.id == focusedId }) focusRequester.tryRequestFocus()
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        HiddenFocusBox(hiddenFocusRequester) {
            onChangeState.invoke(OverlayViewState.CONTROLLER)
        }
        Text(
            text = stringResource(R.string.in_scene),
            style = MaterialTheme.typography.titleLarge,
        )
        if (people.isEmpty()) {
            Text(
                text = stringResource(R.string.no_one_in_scene),
                style = MaterialTheme.typography.bodyLarge,
                modifier =
                    Modifier
                        .padding(16.dp)
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            if (it.isFocused) {
                                focusedId = null
                                controllerViewState.pulseControls()
                            }
                        }.focusProperties {
                            up = hiddenFocusRequester
                        }.focusable(),
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRestorer(focusRequester)
                        .onFocusChanged {
                            if (it.hasFocus) controllerViewState.pulseControls()
                        }.focusProperties {
                            up = hiddenFocusRequester
                        },
            ) {
                itemsIndexed(people, key = { _, person -> person.id }) { index, person ->
                    PersonCard(
                        person = person,
                        onClick = { controllerViewState.pulseControls() },
                        onLongClick = {},
                        modifier =
                            Modifier
                                .width(personRowCardWidth)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        focusedId = person.id
                                        controllerViewState.pulseControls()
                                    }
                                }.ifElse(index == 0, Modifier.focusRequester(focusRequester)),
                    )
                }
            }
        }
        nextState?.let { state ->
            Text(
                text = stringResource(if (state == OverlayViewState.CHAPTERS) R.string.chapters else R.string.queue),
                style = MaterialTheme.typography.titleLarge,
                modifier =
                    Modifier
                        .padding(bottom = 8.dp)
                        .onFocusChanged {
                            if (it.isFocused) onChangeState.invoke(state)
                        }.focusable(),
            )
        }
    }
}

private fun XRayTimeline.CastMember.toPerson(imageUrlService: ImageUrlService): Person {
    val itemId = id?.toUUIDOrNull()
    return Person(
        id = itemId ?: UUID.nameUUIDFromBytes(name.toByteArray()),
        name = name,
        role = role,
        type = PersonKind.ACTOR,
        imageUrl = itemId?.let { imageUrlService.getItemImageUrl(it, ImageType.PRIMARY) },
        favorite = false,
    )
}
