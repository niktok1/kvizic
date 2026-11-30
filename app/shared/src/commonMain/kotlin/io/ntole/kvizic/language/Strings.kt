package io.ntole.kvizic.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import io.ntole.kvizic.core.domain.language.SerbianScript

/**
 * Every word of the game's own, one value per [Language]: a screen reads them from [LocalStrings] and
 * writes none of its own.
 *
 * Plain Kotlin values rather than compose resources: Serbian Latin is made from Serbian Cyrillic by a
 * function, which string resources cannot express, and every text is checked by the compiler, a missing one
 * being a constructor that does not compile rather than a key that fails at run time. Each language's words
 * are a file of their own (`CroatianStrings.kt` and the rest), each of its parts a value.
 */
data class Strings(
    /** The game's name. */
    val gameName: String,
    /** The button back to the screen before. */
    val back: String,
    /** The button under a failure, on every screen that has one. One text, so the game says it one way. */
    val tryAgain: String,
    /** The button that closes without doing anything, as a confirm dialog's. */
    val cancel: String,
    /** A spinner's name, for a screen reader. */
    val loading: String,
    /**
     * The one line under a spinner that has turned for a while: a sleeping server's first request takes up
     * to a minute to wake it, so the player knows nothing is stuck.
     */
    val stillLoading: String,
    /** A failure: the device is offline. */
    val offline: String,
    /** A failure: too many tries, and the server said to wait `{0}` seconds, less than a minute. */
    val tooManyTries: String,
    /** A failure: too many tries, and the server said to wait a minute or more, `{0}` minutes rounded up. */
    val tooManyTriesMinutes: String,
    /** A failure: too many tries, and the server named no wait. */
    val tooManyTriesNoWait: String,
    /** Any other failure, which asks in [tryAgain]'s own words. */
    val somethingWrong: String,
    /** The About screen's words. */
    val aboutScreen: AboutStrings,
    /** The Settings screen's words. */
    val settingsScreen: SettingsScreenStrings,
    /** The words of the screen shown once the server serves this build nothing more. */
    val updateScreen: UpdateStrings,
    /** The words of the reactions sent from a question's reveal. */
    val reactions: ReactionStrings,
    /** The words of the How to play cards. */
    val howToPlay: HowToPlayStrings,
    /** The words of the button that passes a question. */
    val pass: PassStrings,
    /** The words of a room's settings tiles. */
    val roomSettings: RoomSettingsStrings,
    /** The words of the packs of questions. */
    val packs: PackStrings,
    /** The words of a game's results. */
    val results: ResultsStrings,
    /** The game's own words, from Home to the results. */
    val game: GameStrings,
    /** The words of the coins and the shop. */
    val economy: EconomyStrings,
    /** The words of the titles earned by achievements. */
    val titles: TitleStrings,
    /** The profile's words. */
    val profile: ProfileStrings,
) {
    /**
     * These strings with [transform] applied to every one of them, which is how Serbian Latin is made. A
     * text added to [Strings] goes through here too, or [SerbianLatinStrings] would leave it in Cyrillic,
     * which `StringsTest` catches.
     */
    internal fun map(transform: (String) -> String): Strings =
        Strings(
            gameName = transform(gameName),
            back = transform(back),
            tryAgain = transform(tryAgain),
            cancel = transform(cancel),
            loading = transform(loading),
            stillLoading = transform(stillLoading),
            offline = transform(offline),
            tooManyTries = transform(tooManyTries),
            tooManyTriesMinutes = transform(tooManyTriesMinutes),
            tooManyTriesNoWait = transform(tooManyTriesNoWait),
            somethingWrong = transform(somethingWrong),
            aboutScreen = aboutScreen.map(transform),
            settingsScreen = settingsScreen.map(transform),
            updateScreen = updateScreen.map(transform),
            reactions = reactions.map(transform),
            howToPlay = howToPlay.map(transform),
            pass = pass.map(transform),
            roomSettings = roomSettings.map(transform),
            packs = packs.map(transform),
            results = results.map(transform),
            game = game.map(transform),
            economy = economy.map(transform),
            titles = titles.map(transform),
            profile = profile.map(transform),
        )
}

/** The source text, written by hand. */
val SerbianCyrillicStrings: Strings =
    Strings(
        gameName = "Квизић",
        back = "Назад",
        tryAgain = "Покушај поново",
        cancel = "Откажи",
        loading = "Учитавање",
        stillLoading = "Још мало…",
        offline = "Нема интернет везе.",
        tooManyTries = "Превише покушаја. Сачекај {0} сек.",
        tooManyTriesMinutes = "Превише покушаја. Сачекај {0} мин.",
        tooManyTriesNoWait = "Превише покушаја. Сачекај мало.",
        somethingWrong = "Нешто није у реду. Покушај поново.",
        aboutScreen = SerbianCyrillicAboutStrings,
        settingsScreen = SerbianCyrillicSettingsScreenStrings,
        updateScreen = SerbianCyrillicUpdateStrings,
        reactions = SerbianCyrillicReactionStrings,
        howToPlay = SerbianCyrillicHowToPlayStrings,
        pass = SerbianCyrillicPassStrings,
        roomSettings = SerbianCyrillicRoomSettingsStrings,
        packs = SerbianCyrillicPackStrings,
        results = SerbianCyrillicResultsStrings,
        game = SerbianCyrillicGameStrings,
        economy = SerbianCyrillicEconomyStrings,
        titles = SerbianCyrillicTitleStrings,
        profile = SerbianCyrillicProfileStrings,
    )

/** Made from [SerbianCyrillicStrings], never written by hand, so the two cannot say different things. */
val SerbianLatinStrings: Strings = SerbianCyrillicStrings.map(SerbianScript::toLatin)

val EnglishStrings: Strings =
    Strings(
        gameName = "Kvizić",
        back = "Back",
        tryAgain = "Try again",
        cancel = "Cancel",
        loading = "Loading",
        stillLoading = "Just a moment…",
        offline = "No connection. Check your internet.",
        tooManyTries = "Too many tries. Wait {0} s.",
        tooManyTriesMinutes = "Too many tries. Wait {0} min.",
        tooManyTriesNoWait = "Too many tries. Wait a moment.",
        somethingWrong = "Something went wrong. Try again.",
        aboutScreen = EnglishAboutStrings,
        settingsScreen = EnglishSettingsScreenStrings,
        updateScreen = EnglishUpdateStrings,
        reactions = EnglishReactionStrings,
        howToPlay = EnglishHowToPlayStrings,
        pass = EnglishPassStrings,
        roomSettings = EnglishRoomSettingsStrings,
        packs = EnglishPackStrings,
        results = EnglishResultsStrings,
        game = EnglishGameStrings,
        economy = EnglishEconomyStrings,
        titles = EnglishTitleStrings,
        profile = EnglishProfileStrings,
    )

/** The strings [language] is written in. */
fun stringsOf(language: Language): Strings =
    when (language) {
        Language.SERBIAN_CYRILLIC -> SerbianCyrillicStrings
        Language.SERBIAN_LATIN -> SerbianLatinStrings
        Language.CROATIAN -> CroatianStrings
        Language.BOSNIAN -> BosnianStrings
        Language.SLOVENIAN -> SlovenianStrings
        Language.MACEDONIAN -> MacedonianStrings
        Language.ENGLISH -> EnglishStrings
    }

/**
 * The languages whose words are not written yet: each is a placeholder of another's, Serbian Latin's, or
 * Serbian Cyrillic's for Macedonian, so the game shows something whole in it. Once a language's own file
 * is written, its line goes, and `StringsTest` holds it to words of its own, in its own letters.
 */
internal val PENDING_LANGUAGES: Set<Language> = setOf()

/** The strings of the language the game is shown in; Serbian Cyrillic, the default, until one is provided. */
val LocalStrings = staticCompositionLocalOf { stringsOf(Language.DEFAULT) }

/**
 * The language the game is shown in, for the words that are not [Strings] but the server's: a topic's
 * name, a player's name in Latin. Serbian Cyrillic, the default, until one is provided.
 */
val LocalLanguage = staticCompositionLocalOf { Language.DEFAULT }

/** Shows [content] in [language]: everything under it reads [LocalStrings] in that language, and [LocalLanguage] names it. */
@Composable
fun KvizicStrings(
    language: Language,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStrings provides stringsOf(language),
        LocalLanguage provides language,
        content = content,
    )
}
