package io.ntole.kvizic.room

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.max
import io.ntole.kvizic.analytics.tapped
import io.ntole.kvizic.analytics.tappedAt
import io.ntole.kvizic.core.domain.lobby.Deadline
import io.ntole.kvizic.core.domain.lobby.FinalStanding
import io.ntole.kvizic.core.domain.lobby.GamePhase
import io.ntole.kvizic.core.domain.lobby.GameResults
import io.ntole.kvizic.core.domain.lobby.Lobby
import io.ntole.kvizic.core.domain.lobby.LobbyDifficulty
import io.ntole.kvizic.core.domain.lobby.LobbyKind
import io.ntole.kvizic.core.domain.lobby.LobbyMember
import io.ntole.kvizic.core.domain.lobby.LobbyRules
import io.ntole.kvizic.core.domain.lobby.LobbySessionState
import io.ntole.kvizic.core.domain.lobby.RecapQuestion
import io.ntole.kvizic.core.domain.player.PlayerStats
import io.ntole.kvizic.core.domain.report.QuestionReportReason
import io.ntole.kvizic.core.domain.topic.Topic
import io.ntole.kvizic.design.component.ButtonKind
import io.ntole.kvizic.design.component.ButtonSize
import io.ntole.kvizic.design.component.Chip
import io.ntole.kvizic.design.component.ChipTone
import io.ntole.kvizic.design.component.CodeDisplay
import io.ntole.kvizic.design.component.ExplainerBox
import io.ntole.kvizic.design.component.Explanation
import io.ntole.kvizic.design.component.FlapSize
import io.ntole.kvizic.design.component.FlipNumber
import io.ntole.kvizic.design.component.KvizicIcon
import io.ntole.kvizic.design.component.KvizicText
import io.ntole.kvizic.design.component.Panel
import io.ntole.kvizic.design.component.Podium
import io.ntole.kvizic.design.component.PodiumPlace
import io.ntole.kvizic.design.component.ReactionBurst
import io.ntole.kvizic.design.component.RightCount
import io.ntole.kvizic.design.component.ScoreRow
import io.ntole.kvizic.design.component.Scoreboard
import io.ntole.kvizic.design.component.Seat
import io.ntole.kvizic.design.component.SeatOccupant
import io.ntole.kvizic.design.component.Snack
import io.ntole.kvizic.design.component.StageButton
import io.ntole.kvizic.design.component.StageDialog
import io.ntole.kvizic.design.component.StageIconButton
import io.ntole.kvizic.design.component.WinnerBanner
import io.ntole.kvizic.design.component.rememberExplainer
import io.ntole.kvizic.design.component.rememberTilePlaces
import io.ntole.kvizic.design.component.signed
import io.ntole.kvizic.design.icon.KvizicIcons
import io.ntole.kvizic.design.skin.KvizicTheme
import io.ntole.kvizic.design.skin.SkinMotion
import io.ntole.kvizic.design.sound.Cue
import io.ntole.kvizic.design.sound.LocalCues
import io.ntole.kvizic.design.sound.cued
import io.ntole.kvizic.howtoplay.Spot
import io.ntole.kvizic.howtoplay.spot
import io.ntole.kvizic.language.LocalLanguage
import io.ntole.kvizic.language.LocalStrings
import io.ntole.kvizic.language.fill
import io.ntole.kvizic.navigation.BackTopBar
import io.ntole.kvizic.navigation.SystemBack
import io.ntole.kvizic.share.InviteLink
import io.ntole.kvizic.shop.CoinChip
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.time.Duration.Companion.milliseconds

/** What a member can do in the room, each a command to it, or a screen of the app's. */
@Immutable
class RoomActions(
    val answer: (Int) -> Unit = {},
    /** Passes the question asked now: the player does not know. */
    val pass: () -> Unit = {},
    val start: () -> Unit = {},
    val openSettings: () -> Unit = {},
    val chooseDifficulty: (LobbyDifficulty) -> Unit = {},
    val kick: (String) -> Unit = {},
    /** A member's vote to put a player out, or, for none, their vote taken back. */
    val voteKick: (String?) -> Unit = {},
    val transferHost: (String) -> Unit = {},
    val backToLobby: () -> Unit = {},
    val react: (String) -> Unit = {},
    /** Answers a snack that asks if the player still waits: the host's time and the room's start over. */
    val stay: () -> Unit = {},
    val leave: () -> Unit = {},
    val share: (String) -> Unit = {},
    /** Copies the room's code, given, to the clipboard. */
    val copyCode: (String) -> Unit = {},
    val report: (questionId: String, reason: QuestionReportReason) -> Unit = { _, _ -> },
)

/**
 * The room the player is in, whatever it does: the lobby while it waits, its countdown, a question read,
 * answered and revealed, and the results, which the player leaves for the lobby by hand. [topics] name the
 * questions' topics; [note] is a line the room shows a moment; [bursts] each member's last reaction.
 */
@Composable
fun RoomScreen(
    state: LobbySessionState.InLobby,
    topics: List<Topic>,
    note: RoomNote?,
    bursts: Map<String, Burst>,
    actions: RoomActions,
    modifier: Modifier = Modifier,
    soloStats: PlayerStats? = null,
) {
    // What the room sounds like, however it is shown.
    RoomSounds(state, note, bursts)
    var leaving by rememberSaveable { mutableStateOf(false) }
    // Held here, not on the reveal, so the dialog stays as the next question comes.
    var reporting by rememberSaveable { mutableStateOf<String?>(null) }
    // The system's back asks before it leaves the room, wherever in it the player is.
    SystemBack(enabled = true) { leaving = true }
    val motion = KvizicTheme.skin.motion
    // Where a question's tiles stand, so its answers' tiles glide into their reveal rather than fade into it.
    val places = rememberTilePlaces()
    Box(modifier.fillMaxSize()) {
        // Each step of the game gives way to the next, never a cut: the stage changes by its key, and within
        // one step the screen only takes the new state.
        AnimatedContent(
            targetState = state,
            modifier = Modifier.fillMaxSize(),
            contentKey = ::stageOf,
            transitionSpec = { stageChange(stageOf(initialState), stageOf(targetState), motion) },
            label = "stage",
        ) { shown ->
            val shownMe = shown.lobby.member(shown.you)
            when (val phase = shown.phase) {
                is GamePhase.Waiting -> {
                    val results = phase.lastResults
                    if (shownMe?.onResults == true && results != null) {
                        Results(results, shown.lobby, shown.you, actions, bursts, onLeave = { leaving = true })
                    } else {
                        Waiting(
                            shown,
                            countdown = null,
                            bursts,
                            actions,
                            onLeave = { leaving = true },
                            topics = topics,
                            soloStats = soloStats,
                        )
                    }
                }

                is GamePhase.Countdown -> {
                    val results = phase.lastResults
                    if (shownMe?.onResults == true && results != null) {
                        Results(results, shown.lobby, shown.you, actions, bursts, onLeave = { leaving = true })
                    } else {
                        Waiting(
                            shown,
                            countdown = phase.deadline,
                            bursts,
                            actions,
                            onLeave = { leaving = true },
                            topics = topics,
                            soloStats = soloStats,
                        )
                    }
                }

                // One screen while a question is read and answered, so its tiles stay where they stood.
                is GamePhase.Reading, is GamePhase.Answering -> {
                    QuestionScreen(shown, phase, topics, actions, onLeave = { leaving = true }, places = places)
                }

                is GamePhase.Revealing -> {
                    RevealScreen(
                        shown,
                        phase,
                        topics,
                        onReport = { reporting = it },
                        onLeave = { leaving = true },
                        places = places,
                        stage = this,
                        bursts = bursts,
                        onReact = actions.react.takeIf { shown.lobby.kind != LobbyKind.SOLO },
                    )
                }
            }
        }
        // Over the room, so a snack coming down moves nothing under it.
        RoomBanner(
            reconnecting = state.reconnecting,
            note = note,
            topics = topics,
            onStay = actions.stay,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
    if (leaving) LeaveDialog(onStay = { leaving = false }, onLeave = actions.leave)
    reporting?.let { questionId ->
        ReportDialog(
            onDismiss = { reporting = null },
            onReport = { reason ->
                reporting = null
                actions.report(questionId, reason)
            },
        )
    }
}

/** Why the question is reported: each reason one tap, which sends it. */
@Composable
private fun ReportDialog(
    onDismiss: () -> Unit,
    onReport: (QuestionReportReason) -> Unit,
) {
    val strings = LocalStrings.current
    val words = strings.game
    val pick = tappedAt("report.reason") { index -> onReport(QuestionReportReason.entries[index]) }
    StageDialog(onDismiss = onDismiss, title = words.reportWhy) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KvizicTheme.space.xs)) {
            QuestionReportReason.entries.forEachIndexed { index, reason ->
                StageButton(
                    words.reasonText(reason),
                    onClick = { pick(index) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = ButtonKind.SECONDARY,
                    size = ButtonSize.SMALL,
                    // A reason is read whole before it is sent: it wraps rather than being cut.
                    maxLines = REASON_LINES,
                )
            }
            StageButton(
                strings.cancel,
                onClick = tapped("report.cancel", onClick = onDismiss),
                modifier = Modifier.align(Alignment.End),
                kind = ButtonKind.QUIET,
                size = ButtonSize.SMALL,
            )
        }
    }
}

/**
 * Over the room, while it is so: that the connection is being made again, and a note the room shows, as a
 * snack, with the word that answers it when it asks something.
 */
@Composable
private fun RoomBanner(
    reconnecting: Boolean,
    note: RoomNote?,
    topics: List<Topic>,
    onStay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val snack =
        Modifier
            .widthIn(max = space.contentWidth)
            .fillMaxWidth()
            .padding(horizontal = space.screen, vertical = space.xs)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        when {
            reconnecting -> {
                Snack(words.reconnecting, snack, icon = KvizicIcons.Hourglass)
            }

            note != null -> {
                // A new note comes down anew, and a name is shown in the script the player reads.
                val named = if (note is RoomNote.HostChanged) note.copy(name = shown(note.name)) else note
                val changed = (note as? RoomNote.SettingsChanged)?.let { changedChips(it, topics) }.orEmpty()
                key(named) {
                    Snack(
                        words.noteText(named, changed),
                        snack,
                        icon = note.icon(),
                        action = words.actionText(note),
                        onAction = tapped("room.stay", onClick = onStay),
                    )
                }
            }
        }
    }
}

/** What a host's change moved among the settings' chips, each in the few words the chip has. */
@Composable
private fun changedChips(
    note: RoomNote.SettingsChanged,
    topics: List<Topic>,
): List<String> {
    val before = settingsChips(note.before, topics, whole = true).map { it.text }
    return settingsChips(note.after, topics, whole = true).map { it.text }.filter { it !in before }
}

@Composable
private fun LeaveDialog(
    onStay: () -> Unit,
    onLeave: () -> Unit,
) {
    val strings = LocalStrings.current
    StageDialog(onDismiss = onStay, title = strings.game.leaveRoom) {
        StageButton(
            strings.cancel,
            onClick = tapped("room.leave_cancel", onClick = onStay),
            kind = ButtonKind.QUIET,
            size = ButtonSize.SMALL,
        )
        StageButton(
            strings.game.leave,
            onClick = tapped("room.leave_confirm", onClick = onLeave),
            kind = ButtonKind.DARK,
            size = ButtonSize.SMALL,
        )
    }
}

/**
 * The lobby waiting: its code, small in the top bar, the seats, the settings, the reactions, and the host's
 * start; or, once the host started, the [countdown] in the start's place. The seats say who is in and how
 * many more fit, so no words count them.
 */
@Composable
internal fun Waiting(
    state: LobbySessionState.InLobby,
    countdown: Deadline?,
    bursts: Map<String, Burst>,
    actions: RoomActions,
    onLeave: () -> Unit,
    topics: List<Topic> = emptyList(),
    soloStats: PlayerStats? = null,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val lobby = state.lobby
    val hosting = lobby.host == state.you
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    // A room with a seat free asks for players, from its button and from the free seats, until the game starts.
    val inviting =
        lobby.kind != LobbyKind.SOLO && countdown == null && lobby.members.size < lobby.settings.maxPlayers
    val invite = { actions.share(words.shareText.fill(lobby.code, InviteLink.of(lobby.code))) }
    val editing = hosting && countdown == null
    val press = remember { MutableInteractionSource() }
    val chips = settingsChips(lobby.settings, topics, whole = true)
    val explaining = lobby.kind != LobbyKind.SOLO && !hosting && countdown == null
    val explainer = rememberExplainer()

    ExplainerBox(
        explainer,
        explanationOf = { key ->
            chips.firstOrNull { it.id == key && explaining }?.let { Explanation(it.said, it.name) }
        },
        modifier = Modifier.fillMaxSize(),
        onBubbleTap = tapped("room.explain", mapOf("setting" to explainer.open)) { explainer.close() },
    ) {
        // One column: the stage lays its content out as a box, where the bar would sit over the page.
        Column(Modifier.fillMaxSize()) {
            if (lobby.kind == LobbyKind.SOLO) {
                BackTopBar(onBack = onLeave, title = words.soloRun)
            } else {
                BackTopBar(
                    onBack = onLeave,
                    titleContent = {
                        Box(Modifier.spot(Spot.ROOM_CODE)) {
                            RoomCode(lobby, onCopy = { actions.copyCode(lobby.code) })
                        }
                    },
                    actions =
                        if (editing) {
                            {
                                StageIconButton(
                                    KvizicIcons.Sliders,
                                    contentDescription = words.settings,
                                    onClick = tapped("room.settings", onClick = actions.openSettings),
                                    small = true,
                                    interactionSource = press,
                                )
                            }
                        } else {
                            null
                        },
                )
            }
            Page {
                if (lobby.kind == LobbyKind.SOLO) {
                    SoloDesk(
                        lobby.settings.difficulty,
                        soloStats,
                        actions.chooseDifficulty.takeIf { countdown == null },
                    )
                } else {
                    // The host chooses what to do with a member at any time; the rest may vote one out while the room
                    // waits.
                    val choosing = hosting || countdown == null
                    lobby.settings.name?.let { name ->
                        val type = KvizicTheme.type
                        KvizicText(
                            shown(name),
                            Modifier.fillMaxWidth(),
                            style = type.headline,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            // As large as the width lets it be, and never cut: the longest a name may be fits, at a
                            // large font too, down to a chip's size.
                            autoSize =
                                TextAutoSize.StepBased(
                                    minFontSize = type.chip.style.fontSize,
                                    maxFontSize = type.headline.style.fontSize,
                                ),
                        )
                        Spacer(Modifier.height(space.md))
                    }
                    Seats(
                        lobby,
                        state.you,
                        bursts,
                        onChoose = if (choosing) ({ chosen = it }) else null,
                        onInvite = if (inviting) invite else null,
                    )
                    Spacer(Modifier.height(space.md))
                    // The host's chips open the settings as one button, so its rows stand as close as a member's: a
                    // touch target's height for each chip would take a row's worth off a small phone. The chips wrap
                    // onto another line rather than squeeze one another to nothing.
                    val openSettings = cued(Cue.TAP_SOFT, tapped("room.settings", onClick = actions.openSettings))
                    LobbyChips(
                        chips,
                        press,
                        onSettings = openSettings.takeIf { editing },
                        explainer = explainer.takeIf { explaining },
                    )
                    Spacer(Modifier.weight(1f))
                    Emotes("room.reaction", Modifier.fillMaxWidth(), onReact = actions.react)
                    Spacer(Modifier.height(space.md))
                }
                if (inviting) {
                    StageButton(
                        words.invite,
                        onClick = tapped("room.share", onClick = invite),
                        modifier = Modifier.fillMaxWidth().spot(Spot.INVITE),
                        kind = ButtonKind.SECONDARY,
                        // Smaller than Start, which stays the one thing the lobby is for.
                        size = ButtonSize.SMALL,
                        icon = KvizicIcons.Share,
                    )
                    Spacer(Modifier.height(space.sm))
                }
                when {
                    countdown != null -> {
                        Countdown(countdown)
                    }

                    hosting -> {
                        StageButton(
                            words.start,
                            onClick = tapped("room.start", onClick = actions.start),
                            modifier = Modifier.fillMaxWidth().spot(Spot.START),
                        )
                    }

                    lobby.kind != LobbyKind.SOLO -> {
                        // A member's way to tell the host the room is ready: the nudge bursts as a bell over their
                        // seat.
                        StageButton(
                            words.reactionNudge,
                            onClick =
                                tapped("room.reaction", mapOf("reaction" to LobbyRules.NUDGE)) {
                                    actions.react(LobbyRules.NUDGE)
                                },
                            modifier = Modifier.fillMaxWidth(),
                            kind = ButtonKind.SECONDARY,
                            icon = KvizicIcons.Bell,
                        )
                    }

                    else -> {
                        Unit
                    }
                }
            }
        }
    }
    val target = chosen?.let { lobby.member(it) }
    when {
        target == null -> {
            Unit
        }

        hosting -> {
            MemberDialog(
                target,
                onDismiss = { chosen = null },
                onKick = {
                    chosen = null
                    actions.kick(target.playerId)
                },
                onMakeHost = {
                    chosen = null
                    actions.transferHost(target.playerId)
                },
            )
        }

        countdown == null -> {
            VoteDialog(
                target,
                onDismiss = { chosen = null },
                onVote = {
                    chosen = null
                    actions.voteKick(target.playerId)
                },
                onWithdraw = {
                    chosen = null
                    actions.voteKick(null)
                },
            )
        }
    }
}

/**
 * The room's code in the top bar, small: a lock or a globe for a private room or a public one, the word, and
 * the code on small flaps. A long press copies it, as [onCopy] does, with the phone's tick.
 */
@Composable
private fun RoomCode(
    lobby: Lobby,
    onCopy: () -> Unit,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val colors = KvizicTheme.colors
    val haptics = LocalHapticFeedback.current
    val copy = cued(Cue.COPIED, tapped("room.copy_code", onClick = onCopy))
    val public = lobby.kind == LobbyKind.PUBLIC
    val said =
        (if (public) words.publicRoom else words.privateRoom) + ", " + words.roomCode + ": " +
            lobby.code.toList().joinToString(" ")
    Row(
        Modifier
            .clearAndSetSemantics {
                contentDescription = said
                onLongClick(label = words.copyCode) {
                    copy()
                    true
                }
            }.pointerInput(copy) {
                detectTapGestures(
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        copy()
                    },
                )
            },
        horizontalArrangement = Arrangement.spacedBy(space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KvizicIcon(
            if (public) KvizicIcons.Globe else KvizicIcons.Lock,
            contentDescription = null,
            tint = colors.onPageMuted,
            size = space.icon.small,
        )
        KvizicText(words.code, style = KvizicTheme.type.label, color = colors.onPageMuted, maxLines = 1)
        CodeDisplay(lobby.code, size = FlapSize.SMALL, framed = false)
    }
}

/**
 * A room's seats, as many as it holds, the members in their seats' order, each one's last reaction bursting over
 * it; a free seat tapped shares the room, while [onInvite] is given.
 */
@Composable
private fun Seats(
    lobby: Lobby,
    you: String,
    bursts: Map<String, Burst>,
    onChoose: ((String) -> Unit)?,
    onInvite: (() -> Unit)? = null,
) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val columns = space.seat.columns
    val members = lobby.members.sortedBy { it.seat }
    val seats: List<LobbyMember?> = members + List((lobby.settings.maxPlayers - members.size).coerceAtLeast(0)) { null }
    Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
        seats.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(space.sm)) {
                row.forEach { member ->
                    Box(Modifier.weight(1f)) {
                        Seat(
                            member?.let { occupantOf(it, lobby, you) },
                            emptyDescription = if (onInvite != null) words.freeSeatInvite else words.freeSeat,
                            onClick =
                                when {
                                    member == null -> {
                                        onInvite?.let { tapped("room.invite_seat", onClick = it) }
                                    }

                                    member.playerId != you && onChoose != null -> {
                                        tapped("room.seat") { onChoose(member.playerId) }
                                    }

                                    else -> {
                                        null
                                    }
                                },
                        )
                        member?.let {
                            BurstOf(
                                bursts,
                                it.playerId,
                                Modifier.align(Alignment.TopEnd).offset(x = space.sm, y = -space.xl),
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun occupantOf(
    member: LobbyMember,
    lobby: Lobby,
    you: String,
): SeatOccupant {
    val words = LocalStrings.current.game
    val host = member.playerId == lobby.host
    val own = member.playerId == you
    return SeatOccupant(
        name = shown(member.name),
        avatarId = member.avatar,
        seat = member.seat,
        level = member.level.takeIf { it > 0 },
        // Shown otherwise, so said only: the host's microphone, the player's own seat lit, an hourglass.
        badge =
            listOfNotNull(
                words.level.fill(member.level).takeIf { member.level > 0 },
                words.host.takeIf { host },
                words.you.takeIf { own },
                words.onResults.takeIf { member.onResults },
            ).joinToString(", ").ifEmpty { null },
        host = host,
        own = own,
        status = KvizicIcons.Hourglass.takeIf { member.onResults },
        away = !member.connected || member.onResults,
        // A count is the same in every language, so it is no string of theirs.
        votes = if (member.kickVotes > 0) "${member.kickVotes}/${member.kickVotesNeeded}" else null,
        votesDescription = votesLine(member),
        frame = member.frame.ifEmpty { null },
        title = member.title.ifEmpty { null }?.let { shown(it) },
        crown = member.crown.ifEmpty { null },
    )
}

/** How many vote [member] out, of how many it takes, in words; none while nobody does. */
@Composable
private fun votesLine(member: LobbyMember): String? =
    if (member.kickVotes > 0) {
        LocalStrings.current.game.kickVotes
            .fill(member.kickVotes, member.kickVotesNeeded)
    } else {
        null
    }

/** The host's choice about another member: hand them the hosting, or remove them for good. */
@Composable
private fun MemberDialog(
    member: LobbyMember,
    onDismiss: () -> Unit,
    onKick: () -> Unit,
    onMakeHost: () -> Unit,
) {
    val strings = LocalStrings.current
    StageDialog(onDismiss = onDismiss, title = shown(member.name), text = votesLine(member)) {
        StageButton(
            strings.cancel,
            onClick = tapped("room.member_cancel", onClick = onDismiss),
            kind = ButtonKind.QUIET,
            size = ButtonSize.SMALL,
            maxLines = DIALOG_LINES,
        )
        StageButton(
            strings.game.makeHost,
            onClick = tapped("room.make_host", onClick = onMakeHost),
            kind = ButtonKind.SECONDARY,
            size = ButtonSize.SMALL,
            maxLines = DIALOG_LINES,
        )
        StageButton(
            strings.game.removePlayer,
            onClick = tapped("room.kick", onClick = onKick),
            kind = ButtonKind.DARK,
            size = ButtonSize.SMALL,
            maxLines = DIALOG_LINES,
            icon = KvizicIcons.Boot,
        )
    }
}

/**
 * A member's choice about another: vote them out of the room, which takes more than half of it, or take the
 * vote back; how many vote them out already, and how many it takes, when anyone does.
 */
@Composable
private fun VoteDialog(
    member: LobbyMember,
    onDismiss: () -> Unit,
    onVote: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val strings = LocalStrings.current
    StageDialog(onDismiss = onDismiss, title = shown(member.name), text = votesLine(member)) {
        StageButton(
            strings.cancel,
            onClick = tapped("room.vote_cancel", onClick = onDismiss),
            kind = ButtonKind.QUIET,
            size = ButtonSize.SMALL,
            maxLines = DIALOG_LINES,
        )
        if (member.kickVotedByYou) {
            StageButton(
                strings.game.withdrawVote,
                onClick = tapped("room.withdraw_vote", onClick = onWithdraw),
                kind = ButtonKind.SECONDARY,
                size = ButtonSize.SMALL,
                maxLines = DIALOG_LINES,
            )
        } else {
            StageButton(
                strings.game.voteKick,
                onClick = tapped("room.vote_kick", onClick = onVote),
                kind = ButtonKind.DARK,
                size = ButtonSize.SMALL,
                maxLines = DIALOG_LINES,
                icon = KvizicIcons.Boot,
            )
        }
    }
}

/** The seconds to the first question, on flaps. */
@Composable
private fun Countdown(deadline: Deadline) {
    val words = LocalStrings.current.game
    val space = KvizicTheme.space
    val seconds by secondsLeft(deadline)
    val cues = LocalCues.current
    // A tick for each of the last seconds; the go is the first question's, as it comes.
    LaunchedEffect(seconds) { if (seconds in 1..TICKS_FROM) cues.play(Cue.COUNT) }
    Row(
        Modifier.fillMaxWidth().height(space.button.regular),
        horizontalArrangement = Arrangement.spacedBy(space.md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KvizicText(words.gameStarting, style = KvizicTheme.type.label)
        FlipNumber(seconds, size = FlapSize.MEDIUM)
    }
}

/** The whole seconds left to [deadline], counted down a second at a time. */
@Composable
internal fun secondsLeft(deadline: Deadline) =
    produceState(initialValue = secondsOf(deadline), deadline) {
        while (value > 0) {
            delay(TICK)
            value = secondsOf(deadline)
        }
    }

private fun secondsOf(deadline: Deadline): Int =
    ceil(deadline.remaining().inWholeMilliseconds / MILLIS_PER_SECOND).toInt()

private const val MILLIS_PER_SECOND = 1_000.0

/** The countdown ticks from this many seconds, whatever longer it lasts. */
private const val TICKS_FROM = 5
private val TICK = 200.milliseconds

/**
 * A game's end: the way out in its corner; the standings, who won and the podium, or the player's own answers,
 * a question at a time, from a server that sends them; and the way back to the room, where the host starts the
 * next game.
 */
@Composable
private fun Results(
    results: GameResults,
    lobby: Lobby,
    you: String,
    actions: RoomActions,
    bursts: Map<String, Burst>,
    onLeave: () -> Unit,
) {
    val words = LocalStrings.current.game
    val said = LocalStrings.current.results
    val language = LocalLanguage.current
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val solo = lobby.kind == LobbyKind.SOLO
    var answers by rememberSaveable(results.gameId) { mutableStateOf(false) }
    var reacting by rememberSaveable(results.gameId) { mutableStateOf(false) }
    val burst: @Composable (String) -> Unit = { id -> BurstOf(bursts, id) }
    Page {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StageIconButton(
                KvizicIcons.Leave,
                contentDescription = words.leave,
                onClick = tapped("results.leave", onClick = onLeave),
                kind = ButtonKind.QUIET,
                small = true,
            )
            KvizicText(
                words.gameOver.fill(words.questionCount.of(results.questionCount, language)),
                Modifier.weight(1f),
                style = type.label,
                color = colors.onPageMuted,
                textAlign = TextAlign.Center,
            )
            // As wide as the way out, so the caption stands in the middle.
            Spacer(Modifier.width(max(space.button.roundSmall, space.touchTarget)))
        }
        if (results.recap.isNotEmpty()) {
            Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(space.xs)) {
                Chip(said.standings, selected = !answers, onClick = tapped("results.standings") { answers = false })
                Chip(said.answers, selected = answers, onClick = tapped("results.answers") { answers = true })
            }
        }
        // What the tab shows stands in what the button leaves; with no room it scrolls, the button at the foot.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (answers) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = space.sm)) {
                    Recap(results.recap, results.questionCount, solo)
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Standings(results, lobby, you, burst)
                }
            }
            if (reacting) {
                OpenReactions("results", Modifier.align(Alignment.BottomCenter), { reacting = false }, actions.react)
            }
        }
        Spacer(Modifier.height(space.md))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(space.md)) {
            StageButton(
                said.playAgain,
                onClick = tapped("results.play_again", onClick = actions.backToLobby),
                modifier = Modifier.weight(1f),
            )
            // A solo run has nobody to react to.
            if (!solo) ReactButton("results", reacting, onOpen = { reacting = it })
        }
    }
}

/**
 * The round button that opens the six reactions, a cross once they are open, which puts them away; its taps are
 * named `[screen].reactions` and `[screen].reactions_close`.
 */
@Composable
internal fun ReactButton(
    screen: String,
    open: Boolean,
    onOpen: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.DARK,
    small: Boolean = false,
) {
    val words = LocalStrings.current.reactions
    StageIconButton(
        if (open) KvizicIcons.Cross else KvizicIcons.Laugh,
        contentDescription = if (open) words.close else words.react,
        onClick =
            if (open) {
                tapped("$screen.reactions_close") { onOpen(false) }
            } else {
                tapped("$screen.reactions") { onOpen(true) }
            },
        modifier = modifier,
        kind = kind,
        small = small,
    )
}

/**
 * The six reactions open over this box, moving none of it, on a panel [placed] where the screen wants it; a tap
 * anywhere but on the six puts them away, as sending one does. Its taps are named `[screen].reaction` and
 * `[screen].reactions_close`.
 */
@Composable
internal fun BoxScope.OpenReactions(
    screen: String,
    placed: Modifier,
    onClose: () -> Unit,
    onReact: (String) -> Unit,
) {
    val words = LocalStrings.current.reactions
    Box(
        Modifier
            .matchParentSize()
            .semantics { contentDescription = words.close }
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = cued(Cue.TAP_SOFT, tapped("$screen.reactions_close", onClick = onClose)),
            ),
    )
    Panel(placed.fillMaxWidth(), padding = KvizicTheme.space.sm) {
        Emotes("$screen.reaction", Modifier.fillMaxWidth(), small = true) { reaction ->
            onClose()
            onReact(reaction)
        }
    }
}

/** The six reactions in a row, each a round button that sends its own, its taps named [tap]. */
@Composable
internal fun Emotes(
    tap: String,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    onReact: (String) -> Unit,
) {
    val words = LocalStrings.current.game
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        EMOTES.forEach { reaction ->
            StageIconButton(
                reaction.icon,
                contentDescription = reaction.name(words),
                onClick = tapped(tap, mapOf("reaction" to reaction.id)) { onReact(reaction.id) },
                small = small,
            )
        }
    }
}

/** Player [id]'s last reaction in [bursts], bursting where it is drawn, or nothing for none. */
@Composable
internal fun BurstOf(
    bursts: Map<String, Burst>,
    id: String,
    modifier: Modifier = Modifier,
) {
    val burst = bursts[id] ?: return
    val icon = reactionIcon(burst.reaction) ?: return
    ReactionBurst(icon, burstKey = burst.key, modifier = modifier, startedAt = burst.at)
}

/**
 * Who won and the podium of those who stayed to the end, or a solo run's score; the rest of the standings,
 * those who left last and greyed; and how the player did.
 */
@Composable
private fun ColumnScope.Standings(
    results: GameResults,
    lobby: Lobby,
    you: String,
    burst: @Composable (String) -> Unit,
) {
    val words = LocalStrings.current.game
    val said = LocalStrings.current.results
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    val solo = lobby.kind == LobbyKind.SOLO
    // Those who stayed first, whatever an older server ranked them; only they stand on the podium.
    val stayed = results.standings.filter { it.finished }.sortedBy { it.rank }
    val podium = if (solo) emptyList() else stayed.take(PODIUM)
    val rest =
        if (solo) {
            emptyList()
        } else {
            stayed.drop(PODIUM) +
                results.standings.filterNot { it.finished }.sortedBy { it.rank }
        }
    val seatOf = { playerId: String, fallback: Int -> lobby.member(playerId)?.seat ?: fallback }
    val rightOf = { standing: FinalStanding -> RightCount(standing.correct, said.rightCount.fill(standing.correct)) }
    val mine = results.standings.firstOrNull { it.playerId == you }
    results.winner?.let { winner ->
        WinnerBanner(
            caption = if (winner.playerId == you) words.youWon else words.winner,
            name = shown(winner.name),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(space.md))
    }
    // A solo run has nobody to stand beside: its score, with no podium.
    if (solo) {
        mine?.let { FlipNumber(it.score, Modifier.align(Alignment.CenterHorizontally), size = FlapSize.LARGE) }
    } else if (podium.isNotEmpty()) {
        Podium(
            podium.mapIndexed { i, standing ->
                PodiumPlace(
                    shown(standing.name),
                    standing.avatar,
                    seatOf(standing.playerId, i),
                    standing.score,
                    standing.level.takeIf { it > 0 },
                    right = rightOf(standing),
                    id = standing.playerId,
                )
            },
            Modifier.fillMaxWidth(),
            burst = burst,
        )
    }
    if (rest.isNotEmpty()) {
        Spacer(Modifier.height(space.lg))
        Scoreboard(
            rest.mapIndexed { i, standing ->
                ScoreRow(
                    place = standing.rank,
                    name = shown(standing.name),
                    avatarId = standing.avatar,
                    seat = seatOf(standing.playerId, podium.size + i),
                    total = standing.score,
                    own = standing.playerId == you,
                    id = standing.playerId,
                    right = rightOf(standing),
                    left = said.outOfGame.takeUnless { standing.finished },
                )
            },
            Modifier.fillMaxWidth(),
            burst = burst,
        )
    }
    Spacer(Modifier.height(space.md))
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(space.xs, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(space.xs),
    ) {
        mine?.let { own -> Chip(words.rightOf.fill(own.correct, results.questionCount), tone = ChipTone.GAIN) }
        mine?.averageRightMs?.takeIf { it > 0 }?.let { ms ->
            val seconds = tenths(ms, said.decimalSign)
            Chip(
                words.seconds.fill(seconds),
                Modifier.clearAndSetSemantics { contentDescription = said.averageTime.fill(seconds) },
                icon = KvizicIcons.Bolt,
            )
        }
        // One right answer is no run.
        mine?.bestStreak?.takeIf { it > 1 }?.let { streak ->
            Chip(
                said.streak.fill(streak),
                Modifier.clearAndSetSemantics { contentDescription = said.streakSaid.fill(streak) },
                icon = KvizicIcons.Flame,
            )
        }
        mine?.coinsEarned?.takeIf { it > 0 }?.let { coins ->
            CoinChip(
                "+" +
                    LocalStrings.current.economy.coins
                        .of(coins, LocalLanguage.current),
            )
        }
        results.personalBest?.let { best ->
            when {
                best.beaten -> Chip(words.newBest, icon = KvizicIcons.Crown, tone = ChipTone.ACCENT)
                best.isNew -> Chip(words.best.fill(best.score), icon = KvizicIcons.Crown)
                else -> Chip(words.best.fill(best.previous ?: best.score), icon = KvizicIcons.Crown)
            }
        }
    }
    if (results.endedEarly) {
        Spacer(Modifier.height(space.sm))
        KvizicText(
            words.endedEarly,
            Modifier.fillMaxWidth(),
            style = type.caption,
            color = colors.onPageMuted,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The player's own game, a card for each question: the question, their answer, right or wrong or none, the
 * right one when theirs was not, what it made them, and, in a room, how many of its players had it right.
 */
@Composable
private fun Recap(
    recap: List<RecapQuestion>,
    questionCount: Int,
    solo: Boolean,
) {
    val words = LocalStrings.current.game
    val said = LocalStrings.current.results
    val space = KvizicTheme.space
    val type = KvizicTheme.type
    val colors = KvizicTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(space.sm)) {
        recap.forEachIndexed { index, question ->
            Panel(Modifier.fillMaxWidth(), padding = space.md) {
                Row(horizontalArrangement = Arrangement.spacedBy(space.sm)) {
                    KvizicText(
                        "${index + 1}",
                        Modifier.clearAndSetSemantics {
                            contentDescription =
                                words.questionOf.fill(index + 1, questionCount)
                        },
                        style = type.label,
                        color = colors.onRaisedMuted,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.xxs)) {
                        KvizicText(shown(question.text), style = type.body, color = colors.onRaised)
                        val picked = question.picked
                        if (picked == null) {
                            KvizicText(said.noAnswer, style = type.caption, color = colors.onRaisedMuted)
                        } else {
                            val tint = if (question.correct) colors.gain else colors.loss
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space.xs),
                            ) {
                                KvizicIcon(
                                    if (question.correct) KvizicIcons.Check else KvizicIcons.Cross,
                                    contentDescription = if (question.correct) words.rightAnswer else words.wrongAnswer,
                                    tint = tint,
                                    size = space.icon.small,
                                )
                                KvizicText(shown(picked), Modifier.weight(1f), style = type.name, color = tint)
                            }
                        }
                        if (!question.correct) {
                            KvizicText(
                                said.answerWas.fill(shown(question.right)),
                                style = type.caption,
                                color = colors.onRaisedMuted,
                            )
                        }
                        if (!solo) {
                            KvizicText(
                                said.roomRight.fill(question.rightCount, question.playerCount),
                                style = type.caption,
                                color = colors.onRaisedMuted,
                            )
                        }
                    }
                    Chip(
                        signed(question.points),
                        tone =
                            when {
                                question.points > 0 -> ChipTone.GAIN
                                question.points < 0 -> ChipTone.LOSS
                                else -> ChipTone.NEUTRAL
                            },
                    )
                }
            }
        }
    }
}

/** [ms] in seconds to a tenth, [sign] before the tenth: 3240 is 3,2. */
private fun tenths(
    ms: Int,
    sign: String,
): String {
    val tenths = (ms + TENTH / 2) / TENTH
    return "${tenths / 10}$sign${tenths % 10}"
}

private const val TENTH = 100

/** A room's page: the screen's padding, and its content held to a readable column on a wide window. */
@Composable
internal fun Page(content: @Composable ColumnScope.() -> Unit) {
    val space = KvizicTheme.space
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = space.contentWidth)
                    .fillMaxSize()
                    .padding(horizontal = space.screen, vertical = space.md),
            content = content,
        )
    }
}

/** The most lines a dialog's button wraps onto, stacked across a narrow phone at a large font. */
private const val DIALOG_LINES = 2

/** The most lines a reason to report a question wraps onto, at the largest font a phone sets. */
private const val REASON_LINES = 3

/** How many of a game's best stand on its podium. */
private const val PODIUM = 3

/** Which step of the room a state shows: a change of it is a change of the stage, and the screen moves. */
private data class Stage(
    val kind: StageKind,
    val game: String? = null,
    val question: Int = -1,
)

private enum class StageKind { LOBBY, RESULTS, QUESTION, REVEAL }

private fun stageOf(state: LobbySessionState.InLobby): Stage {
    val onResults = state.lobby.member(state.you)?.onResults == true
    return when (val phase = state.phase) {
        is GamePhase.Waiting -> {
            Stage(
                if (onResults &&
                    phase.lastResults != null
                ) {
                    StageKind.RESULTS
                } else {
                    StageKind.LOBBY
                },
            )
        }

        is GamePhase.Countdown -> {
            Stage(
                if (onResults &&
                    phase.lastResults != null
                ) {
                    StageKind.RESULTS
                } else {
                    StageKind.LOBBY
                },
            )
        }

        // A question read and then answered is one stage: its answers come onto the tiles it was read over.
        is GamePhase.Reading -> {
            Stage(StageKind.QUESTION, phase.gameId, phase.question.index)
        }

        is GamePhase.Answering -> {
            Stage(StageKind.QUESTION, phase.gameId, phase.question.index)
        }

        is GamePhase.Revealing -> {
            Stage(StageKind.REVEAL, phase.gameId, phase.reveal.index)
        }
    }
}

/**
 * How one stage gives way to the next, over the skin's [SkinMotion.stage]: a question's answers fade into their
 * reveal, and every new question comes in from the side like the next card, the last one going out the other
 * way; the rest fade. A question's read gives way to its answers within its own stage ([QuestionScreen]).
 */
private fun stageChange(
    from: Stage,
    to: Stage,
    motion: SkinMotion,
): ContentTransform {
    val time = motion.stage.coerceAtLeast(1)
    val sameQuestion = from.game == to.game && from.question == to.question
    val transform =
        when {
            // The tiles glide from the answers into the reveal on their own (TilePlaces), so only the rest
            // gives way: the question and its strip fade out, and the reveal's own parts in after them.
            sameQuestion && from.kind == StageKind.QUESTION && to.kind == StageKind.REVEAL -> {
                EnterTransition.None togetherWith fadeOut(tween(time / 2))
            }

            to.kind == StageKind.QUESTION -> {
                (
                    slideInHorizontally(
                        tween(time, easing = FastOutSlowInEasing),
                    ) { it } + fadeIn(tween(time))
                ) togetherWith
                    (
                        slideOutHorizontally(tween(time, easing = FastOutSlowInEasing)) { -it / AWAY } +
                            fadeOut(tween(time / 2))
                    )
            }

            else -> {
                fadeIn(tween(time)) togetherWith fadeOut(tween(time))
            }
        }
    // No size to animate: the stage fills the room either way.
    return ContentTransform(transform.targetContentEnter, transform.initialContentExit, sizeTransform = null)
}

/** How far the last question goes as the next comes, a share of the width. */
private const val AWAY = 3
