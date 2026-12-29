# CLAUDE.md — Квизић / Kvizić

The source of truth for this repository. Read it first every session; when a decision changes, change it
here in the same commit. It is lean on purpose: the code's KDoc holds the detail, this file the decisions.

## 1. What this is

A realtime multiplayer trivia game with Among Us-style rooms: a host sets a room up (questions, time,
topics, seats, private or public, the wrong-answer minus) and starts; everyone answers the same question
against the clock, sees the others' picks once locked in, then the reveal, then the next. Results at the
end; each player goes back to the room by hand, or with the next game's start. Solo is a side mode. For the
region's six countries in five
languages (§8a), Serbian first, Android first; the KMP targets (iOS, desktop, web) keep compiling. Built on
WYR's platform, copied and renamed.

## 2. Ground rules

- **WYR (`~/Projects/WYR`) is never modified**: it is live on Google Play.
- **Personal identity only**: git `user.name = Nikola`, `user.email = nikola.tokicg6@gmail.com`,
  `user.useConfigOnly = true`; GitHub `niktok1`, through the `github-kvizic` SSH host. Never a company account.
- The repo is public (`niktok1/kvizic`); pushing `main` is the normal flow, and CI gates the dev deploy.
  `main` must always be green: run `./gradlew ktlintCheck` and check its **exit status** before a commit.
- **No question is ever committed here.** The bank lives in the server's database; drafts live in the
  private, local, never-pushed repo `~/Projects/kvizic-content` (`STYLE.md`, `check.py`, `drafts/`,
  `dev-seed.questions.json`).
- No secrets, keystores or `local.properties` (sdk.dir only) in git.
- Commits: Conventional Commits, small, ending with the `Co-Authored-By` line the session gives.

## 3. Modules

```
:core               the wire: DTOs, routes, KvizicApi.Limits, the realtime protocol (ProtocolJson). explicitApi.
:core:domain        pure Kotlin: session, lobby (LobbySession, GamePhase, LobbyRules), errors, analytics port.
:core:network       Ktor client, token storage, PostHog sender, the realtime transport (KtorPlayTransport).
:core:data          repositories, DefaultLobbySession (one per app), the reducer, DI modules.
:app:designsystem   the skin engine and every component; no Material. Skins: Buzzers (default), Notebook.
:app:shared         screens, ViewModels, Strings, navigation, DI; Android's Google services in androidMain, Game Center in iosMain.
:app:androidApp / desktopApp / webApp, app/iosApp   entry points only.
:app:adminApp       the moderation app, desktop, web and Android: review, the bank, reports, overview, accounts.
:app:adminAndroidApp  its Android entry point, the owner's phone only, installed from the Mac, never published.
:server             Ktor: auth, lobby actors, realtime, question bank, results, reports, admin. Flyway.
:e2e                the real server in-process, real client sessions over CIO, through a fault proxy.
```

Dependencies point inward. `:core:domain` sees nothing of the project; UI never sees a DTO (a constant the
UI needs is copied into the domain and pinned by a test in `:core:data`, as `LobbyRules` is).

## 4. Libraries

Kotlin-first and multiplatform, JetBrains or the KMP standard; versions in `gradle/libs.versions.toml`. A new
dependency is recorded there and here. Server-only Java exceptions: HikariCP, the PostgreSQL driver,
`java-jwt`, Flyway; H2 for local development and tests. Android-only Google SDKs behind domain ports:
Play Games Services v2, and iOS's own GameKit behind the same port. **No Material**: the design system draws everything. **No sound library**: each
platform's own API behind `SoundDevice` (SoundPool, AVAudioPlayer, `javax.sound`, Web Audio).

## 5. Code rules that bite

- ktlint (`.editorconfig`, 120 columns), no `!!`, explicit visibility in `:core` and `:core:domain`.
- **Wire enums** that may grow have `UNKNOWN` as their default; the client `Json` coerces. **Protocol
  messages** decode an unknown type to `Unknown` (golden files pin shipped frames).
- **Transactions run at READ COMMITTED**: counters are SQL increments, read-then-write is a
  compare-and-set, uniqueness is a constraint, rows are locked in key order (`ResultWriter` locks players
  first).
- **Flyway**: `server/src/main/resources/db/migration`, one script set for H2 and PostgreSQL; a shipped
  script never changes; `SchemaDriftTest` holds the definitions to the scripts. Column widths may be wider
  than the rules' limits (`Questions.TEXT_COLUMN`), so a limit can rise without a migration.
- **The design system's single source**: no colour, dp or sp literal in a screen; every value is a skin
  token. **Motion is draw-only**: an animation's value is read in a draw or placement lambda, never in
  composition. What stands on a raised surface **turns with its face**: a word, an icon or a tile's mark
  whose colour follows a state takes it through `rememberSettlingColor`, never a colour that snaps while the
  face settles (light words on a face still light flicker; `SettleTogetherTest`).
- Text a skin sets in capitals is **read to a screen reader as written** (`KvizicText`).

## 6. Realtime

- REST takes a seat (create, join by code, Quick play, solo) and answers a one-time ticket (30 s). A room may be read first by its code (preview). The
  socket `wss://…/v1/play` takes `hello(ticket, protocol, platform, build, language)` as its first frame within 5 s;
  nothing secret is in the URL.
- The player's country goes in `X-Client-Country` on every REST call, which a seat-taking takes, and their UI
  language in `hello.language`, since a browser cannot set a socket's headers; a client that sends neither
  (1.0.x) is RS and sr-Cyrl (§8a).
- **The launch takes back a held seat** (the owner, 2026-10-03): the system ends an app in the background
  mid-game and the code dies with it, so a launch with a session stored asks `POST /v1/lobby-rejoins`, which
  answers a ticket for the seat the player holds wherever it is, never a fresh one (LOBBY_NOT_FOUND), and the
  room opens over Home; nothing is said when there is none (`AppServices`, `LobbySession.rejoin`).
- One coroutine actor per lobby owns its state; outgoing queues are bounded (a slow socket is closed 4429).
- One client address holds at most `MAX_SOCKETS_PER_ADDRESS` sockets (200): a mobile carrier's CGNAT puts
  many phones behind one address, and guest minting's per-address budget already bounds an abuser.
  Every state message carries `v`; a connect gets a snapshot; a gap resyncs. Times on the wire are relative.
- Close codes are a contract: 4400 protocol, 4401 ticket, 4403 kicked (by the host, or voted out, which the
  `closing` message tells apart), 4404 gone, 4408 silent, 4409 replaced, 4410 session ended, 4426 update,
  4429 slow, 4503 restarting.
- The server tells an idle public host and an idle waiting room before it acts on them (`notice`, `HOST_IDLE`,
  `ROOM_IDLE`), and a member's `stay` frame answers: it counts as activity and restarts the room's idle time.
- A disconnect is not a leave: grace 10 min in the lobby (2 before 2026-12-07: a host who went to a chat app to
  send the invite came back to no room), the rest of the game in a game. The client never gives a lost
  connection up while the app is in the background (`LobbySession.sleep`), and tries again once it is back. A
  player dropped less than `dropGrace` ago (3 s) is still waited for before an early reveal.
- Deploys drain: Render waits `maxShutdownDelaySeconds` (300, prod) and the server drains lobbies for
  `DRAIN_SECONDS` (280 prod, 25 dev), then waits for sockets to close.
- **A push when a player opens the app** (the owner, 2026-10-12): the server posts „Player opened the app“ to an
  ntfy.sh topic (`NOTIFY_NTFY_TOPIC`, 16 to 64 characters, the channel's only secret, so a Render variable and never
  in git) when a touch begins a session (`PlayerStore.touch` true: last seen never or over 30 min ago) at a guest's
  mint, a refresh or a Play Games or Game Center sign-in. Nothing of the player is sent, and the owner's own accounts
  (`NOTIFY_EXCLUDE_PLAYER_IDS`, comma-separated) never push. Off without the topic; set on prod alone
  (`OpenedNotifier`, fire-and-forget from the background scope, a failure only logged).
- The client: `DefaultLobbySession`, one per app, reconnects with backoff and jitter, re-tickets, resends
  a pending answer; the UI reads its `StateFlow` (`RoomViewModel`).
- **A tap in a room is not lost** (the owner, 2026-12-28: a player back in the app tapped a room's button 13 times
  and nothing happened). Back in the foreground the client asks an open socket at once (`resync`, which every server
  answers with a snapshot) and makes it again if none comes in 2 s (`ReconnectPolicy.wakeWait`), not after three
  silent pings. A command tapped with no connection, or never acknowledged before the socket went, is sent after the
  next connection's first snapshot: the last of each kind, under 10 s old (`tapKept`), and only with the room in the
  phase it was tapped in; a kick, a vote or a handover also only with the same host and members. The app going away
  lets them go (2026-12-29: a phone's clock stops as it sleeps, so ten seconds could be minutes), a turned screen's
  new activity does not. A reaction, `stay`
  and `leave` are never sent again. `PlayConnection.close()` ends the socket on this side at once: Ktor waits for the
  server's close, which on a dead network left OkHttp's open for over 25 s, the silence limit with it.

## 6a. Computer players

The owner, 2026-12-04. While the game is young a public room with nobody in it is a dead end, so the server keeps one
open now and then. Server code (`server/bot`), one migration (V22) and the moderation app's switch: no player's
client release, no change to what players' clients read.

- **A bot is a `LobbyConnection` inside the server** (`BotPlayer`) with a seat marked `Seat.bot`. The lobby treats it as
  any member: it hears what a socket hears and acts through the commands a client sends. The one thing a socket never
  gets, the right answer, reaches it just before the answers open (`InsiderConnection`, `QuestionInsight`).
- **Off by default**, Render variables, dev first: `BOTS` (0 to 4 rooms at once) and `BOTS_OFF_AT` (people online at which
  no new room opens and the bots leave a room once nobody is in it; 0 never). **The moderator's switch** (the owner,
  2026-12-04): the Overview tab of the moderation app turns them on or off (`POST /v1/admin/bots`, `AdminBotsDto`), and
  the choice is kept in `server_flags` (V22, `BotSwitch`), so a deploy leaves it as it was; on until turned off, and
  read again each director round. A server with `BOTS` 0 shows no switch (`available` false). Off acts as `BOTS_OFF_AT`
  does: no new room, and the bots leave once nobody is in theirs. The director (`BotDirector`) opens a public
  room only while no person waits in one, mostly by day (Europe/Belgrade), then stays away 8 to 35 min; a second bot joins
  a room one time in three. Rooms stay 15 to 25 min without company.
- **Company for a person alone** (the owner, 2026-12-04): a bot also sits down as a guest in a public room where one person
  waits alone (Quick play's rooms too, never a private one, nor since 2026-12-28 one of 2 seats, made for a
  friend), 8 to 12 s after they sit down and never sooner, looked
  for every 2 s (a minute or two before 2026-12-07, when people alone started a game by themselves in seconds), in two
  rooms of three by day and few at night, never with the same person twice in 20 min. It takes the person's country, since every member's country picks
  the questions. A guest leaves the hosting to the person, plays 1 to 3 games and goes a few seconds after the last
  person; hosting that passes to it with people there it uses as a host would. All kinds share `BOTS`.
- **Company for a person who starts alone** (the owner, 2026-12-28: people press Start some 3 s after Quick play seats
  them, so 14 of 14 such games had no company): one person alone in a room Quick play opened (`LobbySummary.quickPlay`)
  who presses Start gets a bot 1 to 3 s into the 5 s countdown (`startsAt`), every time: neither the two in three nor
  the 20 min holds here. No kind of company is ever a persona the person sat with in the last 20 min (`met`).
- **Human on purpose** (the owner: as human as possible): 40 fixed personas (`BotPersonas`) named as real players are
  (the owner, 2026-12-04, from prod's names: most players are on Play Games, and most of those keep the name Google
  makes): about half Google's kind, two English words and a number („WittyBadger504“), some a tag of their own
  („JocaPro“, „Pera1997“), some a guest's nickname, no word used twice; a guest's kind of id, and a level that climbs with the days since
  2026-12-04, so a regular meets the same player again. A bot plays a little under the average player (the difficulty's
  typical share times 0.78 to 0.95, better or worse by topic), answers after a spread of think times, sometimes lets a
  question run out or passes, reacts to a reveal now and then (never twice in three questions), changes a setting while it
  waits alone, starts the game or nudges, goes back to the room after a game, and leaves after 2 to 4
  games or when 3 people are in. Its own rooms are on Лако 65 times in 100, Средње 30, Тешко 5 (2026-12-28).
- **A bot host starts when asked** (the owner, 2026-12-28: it waited 10 to 40 s and ignored the bell, and 6 of 15 left
  their first such room with no game): 2 to 4 s after a person rings, else 3 to 8 s after one comes or comes back. It
  changes no setting and never hands the room over while a person waits. After a game it waits for someone to be back
  in the lobby, or to ring, and only then uses those times; with nobody back it starts after 90 to 240 s. While anyone
  is still on the results it starts no sooner than 15 to 25 s after the game, unless a person rings (2026-12-29). One that
  has played its games goes 6 to 20 s after the last, unless a game starts or a person rings before that.
- **A bot is in no record kept.** It has no `players` row, and `Lobby` leaves it out of the `GameRecord` (its line, its
  answers, the silences and passes it made, the spectators) but for how many played (`matches.bots`, V23, 2026-12-28,
  null before; the overview's `gamesWithBots` is the last 30 days' games that had one, no screen), so it adds
  nothing to question stats, `match_players`,
  Друштво or any achievement; a game only bots played is never recorded. The people it played with keep the game's
  experience, coins and win (the standings hold the bot), but a room with one person is no podium and no hosted game.
  A bot's cheer does not count for „Фер-плеј“.
- **Left out of analytics**: the moderator's live counts leave out bots and rooms only they sit in (`LobbySummary.bots`,
  `LobbyRegistry.live`), `humansOnline` is what `BOTS_OFF_AT` reads, and a bot has no account to push for. The players'
  own counts (`presence`) include them, so Home and the list agree. The client's `game_finished` event counts a bot
  among `players`: a bot looks like a player on the wire, so the client cannot tell.
- A host that waits alone sends `stay` now and then, as any member may: otherwise, idle past `afkHost`, it handed the
  room to the first person in at once (`handOverAbsentHost`), every time.
- The terms page says a public room may get a computer player. Before prod, check Play's deceptive behaviour policy.

## 7. Game rules (defaults; server config, `GameTimings`, `ScoringRules`)

- Flow: lobby → countdown 5 s (7 s when someone is still on results) → **read** → **answer** → reveal 5 s
  (7 with an explanation) → … → results → back to the lobby by hand, or with the next start.
- **A start takes the results along** (the owner, 2026-12-28; before, whoever was still there left the room): as the
  countdown begins, every connected member still on the last game's results is back in the lobby (`onResults` false,
  which moves any client from 1.0 on) and in the game, and so is one who reconnects during the countdown. Still away
  at the first question, they leave (`NOT_BACK`, a normal close; not banned, they may join again).
  **Nobody absent holds a seat for long**: one taken along who then neither answers nor passes in that game is not
  taken along again (`broughtBack`), and leaves with `NOT_BACK` unless they go back by hand, so an AFK player is out
  after at most two games. The countdown shows in the lobby alone; the results give no last call (2026-11-27).
- **Host and vote-kick** (the owner, 2026-10-01; no ready state, no vote to start): the host starts, kicks and
  hands over as before, and a public room's idle host still hands over after 3 min. A public host who never came to their seat (no socket) hands over at once to the first to arrive, and the public list shows only rooms with someone connected (2026-10-05). The rest may **vote a
  member out**, the host included, from the member's seat, while the room waits (never mid-game or in the
  countdown). It takes more than half of the other members in the room (connected and back from the
  results), and at least two (`kickVotesNeeded`), so of two players neither can; the tally moves with who is
  in. Voted out is a kick: 4403, banned for the room's life, hosting passing on as when a host leaves; one
  voted out while away hears it from the rejoin's 403 `LOBBY_BANNED`, whose `ErrorDto.reason` (`VOTED_OUT`)
  tells it from the host's kick (a code of its own would read UNKNOWN on 1.0.0, which retries). No
  spam: one vote each at a time, a new one at most every 30 s (`kickVoteEvery`; `TOO_SOON`), taking one back
  never held up, a vote that worked freeing its voters at once; votes are anonymous, the seat showing only the
  count („2/3“) to everyone, the one voted on too; a game's countdown wipes them. `LobbyVoteKickTest`.
- **Read time**: 1.5 s + 45 ms a character, at most 7 s (the longest question reads in 6.9 s).
- Answers: 2 to 4 per question, never hard-coded to 4. One locked answer each; a player sees the others'
  picks once locked in. The question ends early once everyone it waits for has answered.
- **A pass, „Не знам“** (the owner, 2026-11-27): a player who does not know passes the question, final as a
  lock-in, 0 points as silence, and the question waits for them no more; they see the picks as a lock-in does.
  Solo has it, and it shows with the minus on or off. On the wire it is an answer whose option is
  `Answer.PASS` (-1): a server from before refuses it (`INVALID_OPTION`), and a client from before draws a
  passer's `PickView` on no tile. It counts as a silence for `MeasuredDifficulty`, never as an answer in the
  tallies, and the reveal shows it as no answer.
- **Scoring**, max 100: right `50 + 40·f` plus +10/+5/+2 for the first three right; wrong `−(18 + 35·f²)`
  (−18 to −53), scaled for fewer answers; none 0; the minus can be turned off per room. `f` is the time
  left when the answer lands, less min(RTT, 300 ms). **The floor is set so a blind guess never pays on
  average, at any speed** (the owner, 2026-10-14): waiting out the clock to guess at the last instant used
  to be close to free, `wrongMin` (5 → 18) closes that, at the cost of a bot-speed answer that narrows a
  question to 3 options sometimes showing a loss where it used to always pay (`ScoringBalanceTest`).
- **Levels** (the owner, 2026-10-02): a player's level is worked out on the server from `profiles.xp` (V8), earned
  by a finished game in a room, **never in a solo run**, and only by those who stayed to its end: 20 for the game,
  1 for each right answer, 20 for a win (`Levels`). A win is first place alone among two or more who stayed to the
  end (`won()`; the owner, 2026-12-02: a tie at the top is no win, as the results show no winner; past wins stay
  counted). Level `n` begins at `10·(n−1)²` experience, so the first levels
  come with the first games (the second after one, the fifth after five) and each later one takes more than the
  one before (the tenth about 25 games, the twentieth about 120, the fiftieth about 800). The client never works
  it out: the profile carries `PlayerLevelDto` (the number, the experience in it, what it takes), a room's
  `MemberView` and `FinalStandingView` the number alone, 0 from a server that says none. The lobby counts a game's
  experience into its members as it ends, so a seat's level moves at once; sitting down again reads it afresh.
  Levels are for nothing yet but to show: Home's badge and bar, the account's, a seat's and the podium's badge.
  Games and wins stay in the account's statistics only.
- Settings: questions 5/10/15/20, time 10/15/20/30 s, topics (none = Све), difficulty Врло лако/Лако/Средње/Тешко,
  seats 2–8, private or public, minus on/off. Codes are 6 digits, not reused for 30 min; a per-address guard
  stops guessing. The host changes them in the lobby alone, from its chips: never during a game, nor from
  the results (the owner, 2026-10-01).
- **Quick play opens on Лако** (the owner, 2026-12-28: on Средње players get 43 in 100 right), `QUICK_PLAY`, on the
  server alone; a room made by hand still starts on Средње.
- **A new room starts public** (the owner, 2026-11-27): the New room screen starts from `LobbyVisibility.PUBLIC`,
  so a room made by someone with nobody to invite shows on the public list; the host can still make it private.
  The client alone: `LobbySettings`' and the wire's defaults stay PRIVATE, since `KvizicJson` leaves defaults out
  and an older client's private room would otherwise reach the server as public.
- **Difficulty is a mix, never a filter** (`DifficultyMix`): easy, medium and hard in 60/30/10, 20/60/20 or
  10/30/60 percent, as whole counts, a share that does not come out whole falling at random. Who has seen
  what comes first: a game asks an unseen question off its level before a seen one on it, and a level the
  bank is short of takes the nearest. A public list's card names it in a word, unless medium; the lobby always does. A solo run keeps its
  format but its level, picked in its room, and each level keeps its own best (V5; medium in V1's columns).
- **Врло лако** (the owner, 2026-11-27, after players of 13 found Лако hard): a fourth level below Лако, 70%
  very easy and 30% easy, the other three unchanged. Its questions are what a 13-year-old there knows
  (`STYLE.md`), never named or marketed as for children: Play's audience stays 13+. An older build shows it as
  Средње, and its host's edit of any chip sets the room to Средње, so `MIN_CLIENT_VERSION_ANDROID` goes up once
  the build that knows it is on every track. Its solo best is V14's.

## 7a. Coins and the shop

The owner, 2026-11-27. Players earn coins, **дукати** (cekini in Slovenian), in a room's games and spend them in
the shop, **Дућан** (Dućan; Trgovina in Slovenian, Дуќан in Macedonian). Not „поени“, which is a game's score.

- **No real money now** (maybe in the far future): no Play Billing, no store product ids, and never a sale on iOS
  without Apple's in-app purchase. Nothing random is sold, no loot boxes. Coins have no money value and cannot be
  traded between players.
- **Earning is the server's alone** (`CoinRules`), so a change is never a client release. `COIN_PAY` (a Render
  variable, `ServerConfig.parseCoinPay`) is what each place earns for each other finisher, first place first:
  unset is `10,6,4,3,2,2,2,2` (the owner, 2026-12-02: every place earns), so in a room of two the winner earns 10
  and the other 6, and in one of eight the winner 70 and the last 14; `10` would pay the winner alone; `0` pays
  nothing. Only those who stayed to the end earn, never in solo. **Tied players split** what their places pay,
  rounded down. No anti-farming yet (the owner: maybe later): two idle phones that tie 0:0 split 16.
  `Lobby.finishGame` works it out beside the experience, `FinalStandingView.coinsEarned` shows it to the room,
  and `ResultWriter` adds it in the game's transaction (`profiles.coins`, and `match_players.coins` beside the
  standing, so every coin earned is kept with its game).
- **The shop** (`Shop`, server code; the owner's set, 2026-12-02): eleven host crowns and twelve frames, things
  friends know, most in pairs that go together (Венчић and Пролеће, Шешир and Шлауф, Печурка and Јесен, Капа and Шал,
  Журка and Лампице, Џезва and Крофна, Карте and Миље, Гнездо and Локвањ, Новине and Бојице, Кувар and Паприке,
  Мед and Саће; Плоча alone, since headphones read as a padlock on a seat), and ten wild animals (eagle, panther,
  crocodile, shark, tiger, lion, elephant, rhino, gorilla, polar bear), drawn in `avatar/wild`: the predators stern,
  never a smile, small teeth where the animal has them, never gore nor scary to a child (the eagle the sternest), and
  the elephant, the rhino and the gorilla calm, with no frown and no teeth. **One price per kind**, so nothing worn shows who played more: a crown 150, a
  frame 200, an animal 400. Never metal, gems, laurels or stars, nothing that reads as a rank, and no club's or
  flag's colours (no red and white scarf, no blue with white or yellow). Everybody starts the same: a plain gray
  ring and the plain crown, free; the seat's colour fills the disc behind the animal, so two players with the same
  one are still told apart. The sixteen free avatars stay free. The art is `CrownArt` and `FrameArt`, a file for
  each pair in `avatar/wear`, in the skin's `AvatarPalette`: a crown sits on the head, so the host still reads as
  host; a frame covers the plain ring's band (some, as the doughnut and the record, grow in over the animal's
  edge), keeps off the crown's top and the level badge's corner, and while one is worn the skin draws
  no plain ring over the animal. **Prices change with no code change**: `SHOP_PRICES` (a Render variable,
  `id=price` comma-separated, `ServerConfig.parseShopPrices`) overrides any item's price, and an id the shop does
  not sell fails at boot (`Shop.priced`). A client hides an item it has no drawing for, so a new one goes on sale
  after a release draws it. **Titles are no longer sold** (the owner: earned through achievements, §7b), and the
  room sends each reader a title's words in their language (`MemberView.title`). V15 paid back what the first
  catalogue sold (the titles, six older frames, boar, beaver and jackal; dev alone had them) and took it off; V21
  took off the second, a ladder of metal frames and crowns, with no refund (dev alone had coins), and a worn one
  with it.
- **Buying** (`ShopStore`, V13): the player's row is locked first, as the writer locks it, then one
  compare-and-set takes the price (`coins >= price`), and `player_items`' key refuses a second row, so an item is
  never paid twice; one owned already costs nothing. `player_items` keeps what it cost. Wearing (`/v1/me/worn`)
  takes a frame and a crown the player owns (V15, `profiles.crown_id`) and a title they earned (§7b); a bought animal is worn as any
  avatar (`/v1/me/avatar` takes it once owned). The room shows the frame on a seat's avatar, the crown over a
  host's head and the title under the name, a small tag in the skin's `tag` style (`MemberView.frame`, `crown`,
  `title`), never on the podium (the owner chose "just the coins earned" for the results). Only the lobby shows who
  hosts: no crown on the reveal's board, the podium or anywhere else in a game (the owner, 2026-12-02).
- **The client**: Home's balance, a coin pill (`Balance` with a tap), opens Дућан, with no plus (2026-11-30)
  (`ShopScreen`, redone on the owner's word, 2026-12-02): a stage, the item picked alone and large on a pedestal,
  its name under it, the player in a seat in its corner wearing it; the tabs as raised keys (Аватари, Оквири, Круне,
  the locker's order; `StageButton`s shrinking alike to stay on one row, wrapping only past the least size); the
  open tab's items in a grid of four across the width, with no names, each with its price; and one button at the
  foot, „Купи · 150“ and a ducat. **The shop sells, the locker dresses** (the owner, 2026-12-02, after the shop
  worked as a closet too): nothing is put on or taken off in the shop, and **what the player has leaves it**, so the
  grid holds only what they can still buy (the plain frame and crown are the locker's), and a tab opens on its
  first item for sale. Купи asks first (`StageDialog`): the item large, its name, „Стави одмах“ (the game's
  `Toggle`, on by default), and Купи · the price or Одустани. A buy flies six ducats from the pill to the item while
  the pill counts down, in the draw alone (`CoinFlight`, `Chip`'s `textInDraw`; the skin's `stage` and
  `tileStagger`, the `BONUS` cue as they land, never again after a rotation); then a line over the stage says it is
  theirs and that what they wear is picked in Ормар on the profile, and the item stays on the stage with „Иди у
  Ормар“ where the button was until another is picked. A tab they have all of says so on the stage („Све ово већ
  имаш!“), with the same way. With „Стави одмах“ on, the client puts the item on after the buy by the locker's own call
  (`/v1/me/worn`, `/v1/me/avatar`): the server's buy puts nothing on, and a pack is never put on. The stage and the
  tabs stay put whatever the tab or the button; only the grid scrolls. Short of coins the button shows the price but
  looks off (`StageButton`'s `unlit`), and a tap on it opens a bubble: how many they still need and how coins are
  earned; a tap on the coins in the shop's bar opens the same one (`Explainer`). Nothing is explained unasked.
  Another screen may open the shop on a tab (`ShopViewModel.selectTab`). The coin is a **ducat** (`Ducat`): gold
  in its own tones, a beaded rim and the game's К, never tinted. The profile's picker shows the free avatars and
  those bought. Words are `EconomyStrings`, in all six languages, as a friend would say them (the owner,
  2026-12-02): short, to the player, everyday words, a room's games „игре са пријатељима“. Analytics: `item_bought` (`item`, `price`) and `item_equipped`
  (`item`), a buy put on at once sending both.
- **Guests can lose coins**: a reinstall, cleared data or 90 days away loses a guest's account (the refresh token's life,
  30 days until 2026-12-28; V23 gave the sessions open then the other 60); the web has no sign-in. „Сачувај
  напредак“ is the nudge. The terms and the privacy page say nothing of coins yet: the
  production session writes them before this ships to production.
- **Later** (the owner's list): a win celebration on the results, the Notebook skin once there is a skin picker,
  extra reactions (with the chat work); never jokers or anything that buys a win.

## 7b. Achievements and titles

The owner, 2026-11-27: titles are earned by achievements, never bought. The set redone 2026-12-02, approved as
designed: moments with friends and curiosity, never effort or rank.

- **24 achievements in four groups** (`Achievements`, server code), 14 giving a title, a nickname anyone can wear
  under their name, the other 10 badges alone (`titled`):
  - Почетак: Прва партија (a room game finished), **Срећна рука** (a first win), Отворена врата (a room game hosted
    with another player, finished), Радозналица (a right answer in each of 8 topics).
  - Тренуци: На таласу (5 right in a row in a game), **Мозак** (every answer right in a game of 10 or more), Само ја
    (the only right answer, in a game 3 or more started), Ћутање је злато („Не знам“ with the minus on, where two
    or more others answered and all got it wrong), Бива и то („Упс“ on the reveal of one's own wrong answer),
    **Феникс** (a win in a game 3 or more finished, after trailing the leader at a reveal by 10 points a question
    and 50 more: 100 in a game of 5, 250 in one of 20, `Moments.comebackLeast`, whose two examples its words quote;
    20 a question made it 30 times rarer in a game of 20 than of 5, since a gap grows with the root of the questions).
  - Друштво: Фер-плеј (браво or аплауз on the reveal of a question another got right and the sender did not), Пуна
    кућа (a room game 6 or more started, finished), Још само једна (5 games in a row in one room without leaving
    it), **Стара екипа** (15 room games with one player, both to the end), **Магнет** (room games with 10 different
    players), **Душа друштва** (10 room games hosted with another player).
  - Временом: **Брзи прст** (the fastest right answer 25 times), **Вук самотњак** (the only right answer 5 times),
    **Профа** (50 right in one topic, its picture that topic's), **Свезналица** (5 right in each of 12 topics),
    **Тврд орах** (25 right in games set to Тешко), **Звезда** (10 wins), **Енциклопедија** (300 right), **Стална
    муштерија** (games finished on 10 different days, in total, never in a row).
  - Књишки мољац and Легенда are `retired`: earned no more, shown to and worn by those who have them.

  The list, the goals, the groups, the pictures and the words (a name and what earns it, in every content language
  and English) are the server's, so a change is a server deploy and never a client release; a goal and the words
  that name it change together (`AchievementStoreTest` checks every language names the goal). **What earns it reads
  like a friend talking** (the owner, 2026-12-02): short, to „ти“, everyday words („Погоди 50 питања из исте
  теме.“), a room's games „игре са пријатељима“, and an edge named only where a player would be surprised
  („Нерешено се не рачуна.“). The hr, bs, sl and mk words reached dev before review (§8a). A new kind of count needs
  server code (`Count`).
- **What counts**, from three sources:
  - the profile's totals: wins in a room (`games_won`), right answers, perfect games and the fastest right answers
    (V16), and right answers by topic (`player_topic_stats`), where every topic a question is filed under counts
    since 2026-12-02 (its oldest alone before). A pack counts toward no achievement and is never the best topic
    (`isPack`).
  - the moments of a game (`Moments`, worked out from the `GameRecord` alone and kept in `player_counts` by count
    id, V20, so a new count needs no migration): hosted, a run of 5, the only right answer, the smart pass, the
    laughed-off miss, the cheer, the comeback, the fifth game in a row (the lobby's `Member.inARow`) and right
    answers on Тешко. They count from V20's deploy on. **Nothing pays for spam**: a reaction counts once a game, on
    a reveal alone and under its rule (`Lobby.note`), and passing a lot earns nothing.
  - the games kept (`matches`, `match_players`): room games and full houses finished, the days played by
    Europe/Belgrade's clock, and the players finished with (a self-join), so past games count. They are read only
    while an achievement over them is still to earn, since `keep` runs for every player after every game.
- **When**: an achievement is earned as soon as the totals reach its goal, and kept in `player_titles` (V16, by the
  achievement's id, badges too) by the transaction that writes the game (`ResultWriter`, the player's row locked),
  so a goal that rises, or an achievement `retired`, takes nothing from anyone who has played since earning it. A
  profile read and the wearing check count both what is kept and what the totals reach now (`AchievementStore`).
- **The wire**: `ProfileDto.achievements`, each with its words, progress, goal, whether earned, its `group` (an id
  of `ProfileDto.achievementGroups`, which carry the headings' words in order), whether it is `titled`, and its
  `icon`: a `KvizicIcons` name in snake case, `topic.<id>` or `avatar.<id>`, a key this build does not know falling
  back. Wearing (`ShopStore.wear`) takes only an earned achievement that gives a title, and the room shows only a
  title's words (`Achievements.titleIn`).
- **The client**: the profile shows the achievements in a grid under their groups (`AchievementGrid`), each with
  its picture, and a tap tells what earns it, how far the player is, on a bar too, and whether it gives a title. The
  Locker's title slot offers only the titles earned, and the worn one stands under the name. Home tells of each
  achievement once, the first time it reads it earned, in a notice taken down by its OK (`HomeState.newAchievement`,
  „Нова титула“ for a title, „Ново достигнуће“ for a badge); this device keeps what it told under
  `kvizic.titles_told`. Words are `TitleStrings`. Analytics: putting a title on stays `item_equipped`.
- **The profile's Друштво and Теме** (the owner's B, 2026-12-02): `PlayerStatsDto.partners`, the three players the
  most room games were finished with, both to the end (a name, an avatar and the count, ties to the latest game),
  and `topTopics`, the three best topics by share right, packs left out, of those with 20 answers or more
  (`ProfileStore.MIN_ANSWERS_FOR_BEST_TOPIC`, 10 before), the first being `bestTopicId`. One query each, on
  `match_players` (`SharedGames`, which the achievements' partner counts share) and `player_topic_stats`.

## 7c. Packs of questions

The owner, 2026-11-30: paid fan packs only for now, none opened by a level, the 24 topics and Све free for everyone.

- **A pack** is a topic of its own, `PACK_` and a name, deep on one book, film, series or league, 300 questions or
  more, filed under the pack alone. V17 adds the first, `PACK_FRIENDS` („Пријатељи“). The list and the prices are
  the server's (`Shop.PACKS`, about 1.5 coins for each question a pack is written to hold; `SHOP_PRICES` sets any):
  a pack is a shop item of the kind `PACK`, bought into `player_items` as any item.
- **The host's packs are the room's**: a host picks a pack they own, everyone in the room plays it, and anyone may
  join. A room keeps a pack it plays when its host leaves, until the new host takes it out (`lockedPacks`). The
  server checks every pick (`settingsProblem`'s `locked`): a seat carries the packs its player owns, and a buy
  made while seated reaches the room (`LobbyCommand.PackBought`).
- **A pack's questions are asked only in a game that picked it** (`DbQuestionSource`'s `packs`): never in Све, in
  another topic one is filed under, or as a top-up. Quick play's own rooms and solo never play one, though Quick
  play may seat a player in a public room that does.
- **The list**: `GET /v1/topics` sends the packs apart (`TopicListDto.packs`, each with its `price` and, by tag,
  `descriptions`: what it holds, a sentence in every content language and English, server code in
  `Shop.PACK_WORDS`, so a new pack needs no release but its icon), and only those
  with 100 approved questions or more (`PACK_LEAST`), so an older picker never offers one and none is sold before it
  is written. Дућан shows no pack; an older build reads the kind as unknown and hides it too, and in a room playing a
  pack shows the pack's id on its chip.
- **The client**: the topic picker's last tile, Пакети, opens the packs. One the player owns is a topic like any
  other; one they do not shows its questions and price under a lock and opens a card that sells it: what it holds,
  how many questions, and the price (the owner, 2026-11-30), the pack picked once bought (`PackCard`, the shop's
  `ShopViewModel` buying). Under the packs, „Ускоро још пакета.“ Words are `PackStrings`. Analytics: buying stays
  `item_bought`.
- **Content**: topics that hold 300 accurate common questions are Пријатељи, Шерлок Холмс и Агата Кристи, НБА
  (history only) and Хари Потер (once each edition's names are settled per language); Мајнкрафт and Алан Форд hold
  about 150. Nothing rated for adults, no live game whose facts change each season. A pack's name is plain text,
  never a logo or a picture from the work, and the production session checks Play's intellectual-property policy
  before a pack named after a franchise ships.

## 8. Questions

- **Limits** (`KvizicApi.Limits`, decided 2026-10-01): a question at most **120** characters, an answer
  **60**, an explanation **160** (300 at first: on a small phone with eight players it left the reveal's
  answers no room). The content repo's house style is stricter for answers (40).
- Topics: Географија, Историја, Спорт (Остали спортови since V19), Музика, Филм и серије, Наука и
  технологија, Језик и књижевност, Храна и пиће, and since V7 (the owner, 2026-10-01, after what the big quiz games ask) Природа и животиње,
  Уметност, Митологија, Тело и здравље, Возила, Игре, Стрипови и цртани, and since V9 (the owner, 2026-10-03)
  Технологија и интернет, Свемир, Математика и логика, Престонице, Знаменитости, Празници и обичаји (the
  region's, as customs, never faith), Познате личности, Фудбал and Кошарка; all feed Све. **A question takes
  every topic a player would look for it under**, 1 to 3 (the owner, 2026-10-03; Престонице with Географија,
  Свемир and Математика with Наука), so a narrow topic is no split: its questions stay in the broad one too.
  The content repo's `STYLE.md` holds the rule. **Sport is the one split** (the owner, 2026-11-30, V19): a
  sport question takes its sport's topic, Фудбал, Кошарка or Остали спортови (the `SPORT` id, renamed from
  Спорт, which the group alone is called now), never two of them, and may keep another subject (Историја,
  Познате личности, Игре for chess). No other sport had 35 questions, so none has a topic yet; one gets its
  own once it holds about 100 in every country, its questions moved off `SPORT`. A topic is a subject,
  never a place: Наши простори went (the owner, 2026-10-01, V6), its questions to their subjects and its
  dishes to Храна и пиће, the one migration that deletes a topic. A common question is written in ekavian
  Serbian Cyrillic and translated, a scoped one in what its countries read (§8a); Latin is made by
  transliteration.
- **Topic groups** (the owner's B, 2026-10-01): server data (`topic_groups`, V3), each topic in one or none:
  Знање (with V7's nature, art, mythology, body and vehicles, and V9's technology, space, maths, capitals and
  landmarks), Забава (with Храна и пиће, Игре, Стрипови и цртани, and V9's customs and famous people), Спорт
  (Остали спортови, Фудбал and Кошарка). Written by migrations for now; moderator routes come with a topics tab.
  The settings show the topics picked in a few words („Спорт, Музика +3“), which open the picker (the owner,
  2026-11-30, after a page of lines read as plain text): Све теме and a tile for each group, its picture and a bulb
  for each of its topics, lit as they are picked; a group opened lists its topics as tiles to pick under „Цела
  група“; no question counts, a thin topic greyed. The bar's magnifier searches any part of a name in either script
  with no accents needed. Each topic and group has a picture (`TopicIcons`, by its id), and an id this build does
  not know shows a question mark until a release draws it.
- **Difficulty** (2026-10-01): three levels, four since 2026-11-27. The author's is a prior worth 40 players; a question plays at
  the level its players measure (`MeasuredDifficulty`): the share right of those it waited for, a silence
  counted as not knowing, above what a guess among its answers gets. Read when a game is picked and by the
  moderation app ("plays hard"), never stored; a game runs from easy to hard by it. Only its author makes a
  question very easy: the adults' answers say nothing of a 13-year-old's, so they can only make one harder.
- The admin routes import, edit, approve, retire and export; three wrong-answer reports suspend a question.
  **Dev keeps its bank in a database of its own** (the owner, 2026-10-14): `kvizic_dev`, with a role of its own, on
  the `kvizic-postgres` instance, so what is published there outlasts deploys and spin-downs. A seed
  (`QUESTION_SEED_FILE`: JSON, or the JSON gzipped in base64 in parts, `QuestionSeed`, from the content repo's
  `pack_seed.py`) seeds only an in-memory H2, a local run's, and the server refuses one beside `DATABASE_URL`.
- **Publishing drafts**: `KVIZIC_ADMIN_TOKEN=… ./publish.py dev drafts/*.json` in the content repo checks them,
  imports them (25 a request, a known key a duplicate) and approves the drafts it brought; `--import-only`
  leaves them to review in the moderation app. **A round is one run, with no review** (the owner, 2026-11-27):
  the content repo's `plan.py` and `round.workflow.js` plan from the bank's gaps, write, dedup, translate, check
  and publish to dev and prod. A review is for questions sent in from outside, which none are yet.
- **The moderation app** (`:app:adminApp`, `KVIZIC_ENV=dev ./gradlew :app:adminApp:run`, or the web page
  built with `-Pkvizic.env`): the token is typed and held in memory only, a wrong one forgotten at once (ten
  a minute lock the address out). Review shows one draft at a time, A approves, R rejects with a reason
  (ready ones a tap away), E edits, J/K move; the bank filters and pages, retires and restores; reports are
  marked fixed, dismissed or retired; Overview counts the bank and the live games; Accounts lists every player
  (`GET /v1/admin/accounts`, by offset, searched by a name's part or an id's start, ordered by last seen, newest,
  level or games, and kept by two chips to players who **have answered** or are on **Play Games** (Game Center players
  count and show as Play Games there), which leaves out
  the guests a smoke test or a first launch makes: nothing else marks them; the screen reads on as the end nears) and opens one with its topics and last games (`/accounts/{id}`), and deletes one by its id,
  opened or typed from an email (the owner, 2026-10-04). `POST /v1/admin/accounts/{id}/coins` with `{"amount": N}`
  gives a player N coins to test the shop, a negative N taking them away but never below 0, in one SQL increment,
  and answers the balance (`AccountAdmin.giveCoins`; no screen yet, curl it). A player's **last seen** is `players.last_seen_at` (V10),
  noted at a guest's mint, a refresh, a Play Games or Game Center sign-in and a seat taken, at most once in five minutes
  (`PlayerStore.touch`, one compare-and-set `UPDATE`); null before V10, so the list shows the creation, said so.
  English words, the questions as written. It binds `moderationDataModule` alone: no player session.
  **On the phone** (the owner, 2026-10-07): `./gradlew :app:adminAndroidApp:installDebug` installs `io.ntole.kvizic.admin`;
  the debug build compiles in `kvizic.adminToken` (and `kvizic.adminEnv`, dev when unset) from `local.properties`
  and unlocks by itself, so **that APK never leaves the phone**; release builds carry no token and ask for it.
  The desktop run unlocks the same way from `KVIZIC_ADMIN_TOKEN`; the web page never gets a token.
  Overview also holds the switch for the computer players (§6a).

## 8a. Regions and languages

The owner, 2026-10-13. The wire's `Country` and `ContentLanguages` hold the rules (`:core`'s `region`), the
domain a pinned copy of `Country`.

- **Six countries, five languages**: RS, HR, BA, SI, MK and ME, no Kosovo option; sr-Cyrl (sr-Latn made from it
  on the client, as ever), hr, bs, sl and mk, the four new ones shipping at once, each only once its native
  reviewer has been through it. English stays hidden. A UI language reads the content language `of` gives it.
- **The country decides which questions, the language how they read**, two values on the wire (§6), and **one
  picker** (the owner, 2026-10-14, after two settings): a country's flag picks both, Serbia and Montenegro
  Serbian in either script (Montenegro Latin first), Bosnia Bosnian in Latin or Serbian in Cyrillic, Croatia,
  Slovenia and North Macedonia their own (`RegionLanguages`), so a Serb in Croatia reads Croatian. A question with no countries is common and
  goes to everyone; one scoped to some is asked only when every player's country is among them, so a mixed
  room gets common questions alone, and solo the player's own country's. A room of one country takes about 20%
  local questions when its topics hold enough (`LOCAL_SHARE`, 0 off): a country's set is otherwise some 10% of
  its pool and rarely shows. `UNKNOWN`, a newer client's country, is scoped to by nothing.
- **Each player reads in their own language**: the same question, its answers in the same order on every
  screen, in the first text `chain` finds, the source last (`GameQuestion.textIn`). A question carries what its
  countries read (`required`): a common one all five, a BA-only one bs, hr and sr-Cyrl; ME-only ones are written
  in Serbian Cyrillic, ijekavian. A translation keeps the source's slots and the revision it was made from (V11),
  which an edit leaves behind, stale. Topic and group names come in every language (`names`), beside the
  Serbian and English ones: V12 holds S5's draft, shipped before review (the owner, 2026-10-14), so a
  reviewer's fix comes as a later migration's UPDATE.
- **The server hears them** as §6 says, and keeps a player's last country (`players.country`, null for never,
  which counts as RS).
- **The client**: Settings shows a globe and the six flags with no word (`FlagChip`; `FlagArt`, which
  `tools/flags/convert.py` draws from Wikimedia Commons' public-domain SVGs in the flags' own colours, never a
  skin's), the picked one ringed in `primary`, a screen reader hearing each as its country; under them, only
  where the country reads two, Ћирилица and Latinica, each in itself. A flag keeps the script the game is in
  where it can (Srpski from Hrvatski). A first launch takes the detected country's language, the device's
  only choosing the script of two (`FirstLaunch`); an install from before keeps its own. All six are offered
  (2026-10-14), to be played on dev before the reviewers sign off: a prod release before then puts the gate
  back (R). No flags or country chips in rooms yet. In Macedonian the game is „Квизиќ“.
- **No moderation-app work this round**: `publish.py` approves what it imports; countries and translations go
  live through `localize.py` (`/v1/admin/question-localizations`) with no review status, and since 2026-11-27
  with no review at all (§8).

## 9. The client

- Screens (`Screen`): Home (multiplayer first), Join (keypad), PublicRooms (polled every 5 s; Home's
  counts every 10 s), NewRoom and RoomSettings (one `SettingsScreen`), Room (the lobby and the whole game,
  by `GamePhase`), Settings (the app's: the Sound switch, the region, a globe and six flags with Ћирилица or Latinica under those that read
  both (§8a), and ways to How to play and About; `AppSettingsScreen`, apart from a room's), HowToPlay, About
  (version, legal pages, licences and the fonts' OFL, each text a tap away, and last what is kept of the player, under „Подаци“: Statistics, the account's
  id and its deletion), Update. Home's
  gear opens Settings. The navigator follows the room: in one, the room over Home; out, Home,
  which says why (`Navigator.followRoom`).
- Words: `Strings` (Serbian Cyrillic written by hand, Latin made from it, English), `GameStrings` for the
  game, `Plural` for Serbian's three forms. Server text (questions, names, topics) is shown through
  `shown()`/`topicName()`. The noun кôд keeps its length mark (о and a combining U+0302; every bundled face
  places it), which tells it from код (at).
- Analytics: PostHog over HTTP, never a name, a code or a question's text; every tap through `tapped`
  (`TapsTest` taps every screen). Game events: `room_entered`, `room_exited`, `game_started`, `game_left`,
  `game_finished`; settings: `language_changed`, `sound_changed`. A name once sent never changes. **Started is
  finished plus left** (the owner, 2026-12-28), by game id, kept on the device (`kvizic.game_started`,
  `kvizic.game_ended`, the last ten each), so a reconnect, a launch that takes the seat back or a room gone back to after
  another game reports nothing twice. `game_left` says
  the question, 1 for the first, and why, a `LobbyExit`'s name (`exit`), `CONNECTION_LOST` too for a game that ended
  while the player was away; one gone back to after that reports nothing more. An app killed mid-game that never
  comes back to it leaves a start alone.
- **Play Games** (signed in on a phone against dev, 2026-10-01): a launch signs in by itself, with no button
  yet (`LinkPlayGames`), and so does coming back to the foreground, for a session replaced in the background,
  where Play Games cannot be asked; a sign-in that links the guest playing keeps their id and gives them
  their Play Games name, which Home hears through `LinkPlayGames.signedIn`. The ids are the developer's, in
  `local.properties` (`kvizic.playgames.appId`, `kvizic.playgames.serverClientId`; none is Play Games off);
  the server's `PLAY_GAMES_CLIENT_ID` and `PLAY_GAMES_CLIENT_SECRET` are on Render. The Play Console takes
  Android credentials for `io.ntole.kvizic` (Play's signing key and the debug key) and `io.ntole.kvizic.dev`
  (the debug key). Its consent screen and configuration are published (2026-10-03): every player signs in. A
  prod build signed with the debug key got DEVELOPER_ERROR on 2026-10-03, so that key is no longer, or never was,
  on `io.ntole.kvizic`'s credential: sign in with a Play-installed build, or add it again.
- **Game Center** (the owner, 2026-12-07: Game Center alone, nothing across platforms yet; Google ended Play Games
  for iOS): the iPhone's Play Games, behind the same port (`PlayGames`, `IosGameCenter`) and the same rules, so a
  launch signs in by itself and a sign-in that links the guest keeps their id. GameKit's own sign-in screen shows once
  by itself; backing out leaves a guest, and then only the phone's Settings sign them in, which the tap's failure
  says. The app sends what `fetchItemsForIdentityVerificationSignature` gives and the Game Center nickname to
  `/v1/auth/game-center`; the server (`AppleGameCenter`) takes the key's URL only over https from an apple.com host,
  the certificate there only while it names Apple Inc. and is in date (no chain check: the https download is the
  proof, and a CA change at Apple cannot stop sign-ins), a timestamp within 10 min, the bundle ids
  `io.ntole.kvizic` and `.dev`, and SHA256withRSA over the team player id, the bundle id, the timestamp and the salt.
  The team player id is the `identities` subject (`GAME_CENTER`); the nickname, which Apple does not sign, is cleaned
  as any name. On every server, with no setting. The wire reuses Play Games' error codes, the analytics events and
  `ProfileDto.playGamesLinked`, which means linked to either; Home's link and the profile's card name Game Center
  on iPhone (`HomeState.gameService`), in Latin in every language as the phone's Settings show it (the owner,
  2026-12-07; `StringsTest` lets the name stand in Cyrillic text). Game Center is on in App Store Connect (Game Center under Growth &
  Marketing): without it GameKit greets the player but refuses the signature (error 15, "not recognised by Game
  Center"). The Debug build `.dev` has no App Store Connect record, so it gets no Game Center; a phone test builds
  Debug with `PRODUCT_BUNDLE_IDENTIFIER=io.ntole.kvizic` (signed in on the owner's iPhone against a local server,
  2026-12-07).
- **Phones play upright** (the owner, 2026-10-02): Android's activity is portrait and the iPhone takes
  portrait alone; the game is laid out for a phone's height. iPads run the iPhone app, desktop and the web take any shape, and
  Android 16 lets a large screen turn the app anyway, where the content keeps its width (`contentWidth`).
- **The system bars are the game's** (the owner, 2026-11-30): on Android both are see-through with light icons
  (`SystemBarStyle.dark`), the stage drawn under them, whatever the phone's light or dark setting. The three-button
  bar stays: a room is left by back, and a quiz has no use for full screen.
- **A start nudges the frames** (the owner, 2026-10-12): a POCO X3 Pro (MIUI, Android 12) came back from the
  background with Compose's frame callback queued and no vsync to run it, so taps were heard and drew nothing
  for up to half a minute; one more frame callback ran it. For 5 s after every start the activity asks for an
  empty frame each 100 ms (`FrameNudge`), on every device: it is unknown which others do this, and it costs a tick.
- **How to play** (the owner, 2026-11-27; the game's own screens, 2026-12-02): five cards, swiped or stepped through
  (`HowToPlayScreen`): getting into a game (Quick play, a friend's code or link), playing with friends (inviting,
  starting, alone too), a question read in time, the others' picks, and the points with the minus and the board. Each
  is the game's real screen drawn whole from a sample room in the player's language (`SceneScreen`: Home, the lobby,
  a question, its picks, the reveal; silent, offline, no tap counted, a clock starting over as it runs out), under the
  skin's `veil`, the part it tells of left clear and ringed (`Modifier.spot`, which does nothing outside the cards),
  with a pinned bubble over it (`Explainer` with no `onBubbleTap`) holding the words, the dots, Skip and Next. A new
  install opens on them over Home (`HowToPlayViewModel.due`: no `kvizic.how_to_play` kept and no session stored, so a
  player from before never sees them unasked), so the guest is made, and Play Games asked, only once Home shows; a
  held seat or a room's link opens the room over them, as from any screen. Kept as seen once shown; Settings' „Како
  се игра“ opens them again. Skip goes back, Play goes Home. The words are drafts in a friend's voice; hr, bs, sl and
  mk await their native reviewers. No name step, no analytics question, no country check, no tips in the room.
- **iOS** (the owner, 2026-12-03; first run on a simulator against dev the same day): Release is `io.ntole.kvizic` on
  prod, Debug `io.ntole.kvizic.dev` „Kvizic Dev“ on dev, so both sit on one phone as Android's flavors do
  (`Config.xcconfig`; a git-ignored `Local.xcconfig` may set `KVIZIC_ENV[config=Debug]=local`). The home screen says
  Квизић, Квизиќ in Macedonian (`mk.lproj`), and `CFBundleLocalizations` names the game's languages for the store.
  iPhone only, from iOS 17. The session and settings are kept in the Keychain (`IosTokenStorage`), so a guest outlives
  a reinstall. `PrivacyInfo.xcprivacy` declares what `privacy.html` says is collected and the one reason the Release
  binary needs, file timestamps (`stat`, C617.1). The app is always dark (`UIUserInterfaceStyle`), so the keyboard
  and the share sheet match the stage. A swipe in from the left edge is the system back. Game Center signs a player
  in (above, `iosApp.entitlements`); no Sign in with Apple yet. The update screen's button opens the App Store page once
  `KVIZIC_APP_STORE_ID` in `Config.xcconfig` holds the app's id, and none shows while it is blank.

## 10. Design system decisions

- Skins swap colours, type, shapes, depth, motion, parts, backdrop and avatar palette; every test runs
  every skin (`Skins.ALL`). Fonts are bundled (OFL); each face declares its figures' height from its
  outlines (measured unhinted, alike on macOS and Linux).
- **The face is Nunito** (the owner's pick, 2026-10-01), display and body, one variable file drawn at each
  weight on its `wght` axis; Android before 8.0 draws its regular instance only. It has no Serbian forms:
  б is drawn as in Russian. Fira stays for the notebook skin's body and the comparisons.
- **Long text** (`LongTextFitTest`): the longest question and four longest answers fit whole on 375×667
  and 360×640 in every skin while answering and locked in. A question is at most 4 lines over its answers'
  tiles, read or answered; all answers of a question share one size, the largest the one that needs the most
  room is whole at, no word broken between two lines.
- **Answers stand by the window, never by the question** (the owner, 2026-10-02: a question in another shape
  than the last confuses): on a phone held upright every question's answers stand in a column, a tile across
  the width each; on a wide window (`LocalWideWindow`: on its side, or `wideWindow`, 600 dp, across) four
  stand in a 2×2 grid. A row kept short, as the reveal's, shrinks its letter's mark to `letterMarkLeast`.
- **The bar over a question** (the owner, 2026-10-01): the way out and the round in numbers alone („3 / 10“,
  said „Питање 3 од 10“), the clock in the middle of the screen (on a room's reveal, the reactions' button), the
  points on MEDIUM flaps, the two sides alike, so 1 210 stands whole at 360 dp; the topic is no part of it but a
  tab on the question card's top edge, where the longest fits (`RoomScreenDrawTest`).
- **The reveal** is one standings board under the answers (the owner's, 2026-10-01): every player, scrolling
  when there is no room, the player's line lit and kept in sight, ▲/▼ for places moved, the lines sliding
  from their places before the question, and a line draining along its foot to the next question. The
  question is recalled small, in two lines beside an explanation; the report flag stands in its corner. The
  answers keep the least room that sets them whole and 45% of the rest; at the content style's limits the
  player's line stays on the board (`RevealFitTest`), at the wire's it may give way. The board's least is its
  own line, measured, and a reveal with less room leaves the board out whole, never half off the screen; the
  explanation takes 4 lines at most, giving back at a large font what it must of its size (2026-10-03).
- **Words are never cut on a button or in a dialog** (2026-10-03, after a test at 130% font): a `StageButton`
  keeps its label on one line, smaller where it must, and only past its least size wraps onto `maxLines` (two
  for a tile with its icon above), no word broken (`OneLineFirst`). A `StageDialog`'s buttons stand in a row
  while they fit at their own width, else stacked across it, the main action on top. The lobby's chips wrap
  (`FlowRow`). `WrapFitTest`, `RoomFitDrawTest`.
- **Picks stand on the card, or on its edge** (the owner, 2026-10-02): those who picked an answer stand on
  its tile's face, past the answer's longest line in a column or beside the letter in the grid, where a crowd
  of the question's players fits so on every tile, the answers laid out as without them; otherwise on every
  tile's top edge, about half over it, in front of it (`pickersPeek`), in the row gap and the room a screen
  leaves over the grid (`rowGap`). The question decides, never the picks so far, so no one moves as more pick
  (`CrowdTest`). A crowd closes up to fit (`crowdOverlap`).
- **A game's steps give way to each other**, never a cut (`RoomStagesTest`): a question is read over its
  answers' tiles, dark, the clock's lights coming up in the bar, and its answers come onto those tiles one
  after another as they light, nothing else moving (the owner, 2026-10-02: the read's own screen put its
  places for the answers elsewhere than the answers came); the answers' tiles glide into the reveal's places
  and light up from how they stood (`TilePlaces`, `TileGlideTest`), the question and its strip fading out
  before the recalled question and the board fade in, so no part is ever drawn twice (the owner, 2026-10-02:
  the two layouts crossfading read as a flicker); each new question comes in from the side like the next
  card. Times are skin motion tokens (`stage`, `tileAppear`, `tileStagger`); nothing replays after a rotation.
- **Waiting strip**: an hourglass and the avatars of those the question still waits for; no words, no count.
  The player is not among them: until they answer, a square button as tall as the strip, with the skip icon and no
  word, stands beside it, which gives it room, and passes (§7, the owner's pick of square over round,
  2026-11-27); once they are done the strip takes the width again.
- **The lobby counts in no words** (the owner, 2026-10-01): the seats show who is in and how many more fit,
  an empty seat a person's outline, the host by a crown above the avatar's head, the player's own seat lit in
  the accent (`PanelKind.OWN`), one still on the results greyed with an hourglass; what a seat shows so, a
  screen reader is told. The code stands small in the top bar, a lock or a globe for private or public, and a
  long press copies it. The lobby shows **every setting** on its chips (the owner, 2026-10-12): questions, time,
  topics, difficulty, the minus, seats and private or public, an icon where one says it (the clock, a person,
  the lock or globe); the room's name is no chip but a headline over the seats, shrinking to a chip's size
  before it is cut. The host's chips are one button to the settings, so their rows stand as close as a member's
  (a touch target each pushed Start off 360×640 under a long name); a change to any of them is said in a snack.
  The host also has a sliders key at the bar's end (the owner, 2026-12-02), which sinks with the chips as one
  press and goes in the countdown; a bar's empty end is as wide as its back button, so the code never moves.
  While the room waits, a member's tap on a chip opens a bubble with the setting's name and what it means, the
  topics named up to six, and any tap closes it (`LobbyChips`). Every such bubble talks like a friend: short,
  second person, everyday words.
- **A room's settings are six tiles** (the owner, 2026-11-27, after chips read as a page of text): New room and a
  room's settings (`SettingsScreen`) show the topics on a fan of question cards (`TopicsButton`) over two rows of
  three tiles (`SettingTile`), each its name across its top (shrinking to stay on one line), a picture and its
  control across its foot. Questions are a stack of cards, one for each 5; time is the question's own clock, its
  lights coming up again as it changes; difficulty is a gauge whose last step is in the loss colour; seats are
  chairs round a table. Each moves a step at a time on a key split into − and + (`StepKey`), off at its ends. Who
  may come in („Улаз“, the lock or the globe) and the minus are switches across the tile (`TileSwitch`). A tap on a
  tile's name or picture says what it is in a bubble over it (`Explainer`, every screen's one bubble), put away
  by a change or a tap on it. The room's name field shows the host's name while it has none, since an unnamed room
  is listed by its host's. Every picture moves in the draw alone; the words are `RoomSettingsStrings`. At 360×640
  the tiles fit over the done button at the font's own size and the name scrolls. The lobby's chips stay as they
  were.
- **The solo room** (the owner, 2026-11-30): no seat; the level on a large gauge between ‹ and › (`SoloDesk`), its
  name under it, the player's best at that level on flaps, a dash before their first run there, and at the foot their
  solo runs and share of answers right, from the profile, read again while the room waits so a new best shows.
- **Inviting** (the owner, 2026-10-07): while a seat is free and no countdown runs, „Позови играче“ (a small
  secondary button, the one label the lobby has, over Start) and a tap on a free seat share the room: the link
  `kvizic.ntole.com/j/<code>` and the code (`InviteLink`). On Android the link opens the game (an App Link,
  `singleTask`), which joins at once with no preview, after the launch's rejoin (`AppServices.launched`); a
  player in a room or taking a seat stays where they are (`RoomViewModel.joinByLink`), and a room that cannot be
  joined is said on Home (`EntryWay.LINK`). Without the game the site's `j/index.html` shows the code and
  one button, Android's `intent:` to the game or Google Play. No install referrer: a fresh install types the code.
- **The profile** (the owner, 2026-11-30, redone 2026-12-02): a strip with the player's animal wearing its frame and
  crown, the level on it, the name, the title worn on a chip, and the level's bar; their games with friends as five
  tiles on flaps (games, the share right, wins, podium finishes, then the best score across), a tap on one opening a
  bubble that says what it counts the way a friend would („Колико пута си био први. Нерешено се не рачуна.“), never
  like a rule book, and a room's games called игре са пријатељима; Друштво, the three players they finished the most
  games with, and Теме, their three best topics with the share right (`Profile.mates`, `PlayerStats.bestTopics`);
  the Locker („Ормар“), four slots (avatar, frame, crown, title) each showing its own thing alone, the frame round an
  empty disc, each opening a panel of what the player has of it under the player wearing all of it, a tap putting it
  on, with a way to the Shop, and the title slot with no title yet saying where titles come from; the achievements in
  a grid by group, a tap on one telling what earns it, how far the player is and whether it gives a title, the only
  ones the Locker offers. No sections that collapse. **The Shop sells, the Locker dresses**: every kind is put on from the profile, and a buy is put on at once
  unless the player turns „Стави одмах“ off (§7a). A podium (Постоље) is a place from 1 to 3 in a game with friends, never solo, that the player
  and at least one other stayed to the end of (`ResultWriter`; the owner, 2026-12-02: it counted from four players
  before, and a podium counted then stays as it was); the counters by mode are V18's, worked out from the games kept.
- **Home** (the owner, 2026-10-02; its top a game's top bar since 2026-11-30, the owner's pick of three mockups):
  the avatar in its frame with the level on its badge, as a seat shows it (said „Ниво 7“), the name over a bar of
  how far through the level they are (`LevelBar`) across the column, the coins in a pill as tall as the gear, which opens Дућан, and a
  gear for Settings. Play Games signs a player in by itself (`LinkPlayGames.automatically`); for a guest it did not, in
  a build with Play Games (`HomeState.offersPlayGames`), the fallback (the owner, 2026-10-03, after a full-width
  button that did not fit): „Сачувај напредак“, a link in the accent on a line of its own under the bar, wrapping
  rather than cut at 130% (a banner under the top bar pushed Solo off a 360×640 screen), and on the profile a card,
  „Играш као гост“, what Play Games keeps and Повежи (`LinkPlayGames.manually`), since Play Games offers its own
  sign-in once for an account and a player who backed out of it would stay a guest for good. A tap Play Games
  signs nobody in for says so (`PLAY_GAMES_NOT_SIGNED_IN`): a refused key looks just like backing out. Clearing the app's data never changes the account
  Play Games hands it; the game's sign stands in the middle of the room the buttons leave, its name shrinking to stay inside the
  sign's panel where the sign is narrow (`LogoSizes.wordInset`; Nunito is wide), with no art (the owner chose
  it over the icon's bulb ring, an animal cast and a question card). Where a level is shown on an avatar it is a
  badge at the bottom end in the skin's secondary colours (never the accent), the host's crown standing above the head; a line of a board is too small for it.
- **Presence on Home and the public list** (the owner, 2026-10-02): no sentence but a small sign sunk into the page
  (`PresenceStrip`): a person and the players online, a magnifier and those searching, each count on
  flaps; it stays line-sized, being only nice to know, and a screen reader is told the sentence. On Home it stands
  on Quick play's foot, inside the button (`StageButton.footer`, over the face so the words stay in its middle), bare
  and in plain figures of the button's text colour, its place held before the first read. The counts
  are the poll's alone (`GET /v1/lobbies`, every 10 s): the socket's `presence` frames are not kept, since a count
  kept from the last room showed a phone one number and a tablet another. Online is everyone with the app open:
  a socket in a room, or a read of the list in the last 30 s (`LobbyRegistry.LOOKING_ON`, 2026-10-03).
- **The results** (the owner, 2026-10-02): the winner stands on a plate of the first step's colour (`WinnerBanner`,
  "Твоја победа!" for the player's own win) right over the podium, not pinned to the top, popping in once; the
  podium, the board and the chips stand centred in a region that scrolls when eight players leave no room, the
  way back fixed at the foot (`RoomRevealDrawTest`). Those who stayed to the end rank ahead of those who left,
  and the plate goes only to the one of two or more who stayed standing alone at the top (`GameResults.winner`,
  as the server's `won()`): no plate on a tie, for a player left alone, or in solo (2026-10-03). A solo run shows
  its score on flaps with no podium, and a first run sets a best („Рекорд: X“) but beats none
  (`PersonalBest.beaten`), so never „Нови рекорд!“. **Redone** (the owner, 2026-11-27): a door in the top corner
  leaves, asking first as over a question, and the foot is one button, „Играј поново“: back to the room, solo
  too, where a game starts only when the host taps Start. No Home, no share, no word of a game starting. In a
  room a round button beside it opens the six reactions over the content, the lobby's and the reveal's row
  (`Emotes`), put away by its ✕ or a tap anywhere else; each bursts over its sender's podium place or board line. Two tabs, Табела and Одговори: the second is
  the player's own game, a card for each question (their answer, the right one when theirs was not, its points,
  how many of the room had it right), from `ResultsView.recap`, which the server makes for each reader in their
  language, at the end and in a snapshot. Only those who stayed stand on the podium; each place and line shows its
  right answers, and one who left is greyed with a door on the board. The player's chips add the average time of
  a right answer and the longest run of right answers (`averageRightMs`, `bestStreak`), hidden when the server
  says 0; `coinsEarned` is the shop's to show. No experience or level-up on the results.
- **A room is seen before it is joined** (the owner, 2026-10-02): the public list's card (`RoomCard`) shows the room's
  name, or its host's when it has none, and every setting on its chips; the join screen reads the room a code names
  once its six digits are in (`GET /v1/lobbies/{code}`, `RoomPreviewViewModel`) and shows the same card over the
  keypad, a code with no room saying so at once, a read that failed saying nothing and joining going on. The host
  names the room in the settings (optional, 24 characters, `LobbySettingsDto.name`), and the lobby calls it by that
  over the seats. The server cleans a name as a player's (`DisplayNames`, its slur list too) and keeps none of what
  is left blank; the preview shares the list's rate budget and spends the code-guess guard on a miss, as a join does.
- **Snacks** (the owner, 2026-10-02): a line said over the room, never moving it (`Snack`, `RoomNote`): who the host
  is now, what the host changed on the chips (the others only), and two the server warns with, both answered by a
  button: a public host who does nothing is told their hosting passes on (`HOST_IDLE`, `afkHostWarning` 30 s before
  the 3 min), and a waiting room nobody does anything in that it closes (`ROOM_IDLE`, `idleWarning` 1 min before
  the 30). **`Stay`** ("Још чекам" / "Остани": maybe they wait for someone) starts both times over; a snack that
  asks stays for the time the server counted, and no lesser line takes it down.
- **Kick is a boot** (`KvizicIcons.Boot`: the host's remove, a vote to put out, the votes on a seat); the door
  stays for leaving. The lobby's emotes are the regular round buttons, not the small ones.
- Reactions are the server's seven: bravo, applause, fire, wow, laugh, oops on the room's bar, and the nudge,
  a bell a member sends with its own button, „Ајде, почни!“, where the host has Start.
- **Reactions on the reveal and the results** (the owner, 2026-11-27): a round button (`ReactButton`) opens the
  six on a panel over the screen, moving nothing (`OpenReactions`). Its face turns to a cross while they are open.
  Sending one puts them away, and so does the cross or a tap anywhere else. On the reveal of a room the button
  stands in the bar's middle, where the clock stood stopped, and the six open under the bar, over the recalled
  question; the next question closes them too (the owner, 2026-11-27: a small one in the recalled question's
  corner was hard to see, touched the text and did not look like a button). On the results the button stands
  beside the main one and the six open over the foot. A reaction bursts over its sender's avatar on the board
  (`StandingsBoard`'s `burst`), rising past the board's edge, while that line is in sight. None while a question
  is read or answered, since a reaction could tell a pick: the server drops them then, and the nudge once a game
  is on. None in solo. Free text chat comes later, as a release of its own (§13).
- **Sound** (the owner, 2026-10-02): a skin part like motion, never a library. `SkinSound` names the bank a skin
  plays from (`files/sound/<bank>/<cue>.wav`, one WAV for each `Cue`), so wearing another skin is playing from
  another bank and nothing else knows: `SoundEngine` is one object that follows `KvizicTheme.skin.sound`
  (`ProvideCues`, inside the theme). A screen asks for a `Cue` (a moment, never a sound) through `LocalCues`,
  silent by default, so no draw test makes a noise; a control plays its cue on a tap that counts (`cued`), a
  button by its kind. The room is heard through `RoomCueTracker`, a pure policy over its state (its first state
  is silent: a rotation or a reconnect replays nothing), the last seconds tick under `sounding`, the reveal
  sits with the haptic (`Feedback`), the standings board sounds the player's place moving as its lines slide.
  Reactions burst over their seat every time but are heard rarely (`ReactionVoices`, the owner, 2026-10-02): a
  player once in 30 s, the room one reaction at a time (400 ms), the player's own from the server's echo, so a
  reaction the server dropped is never heard; the buttons themselves only click.
  The engine drops a cue while sound is off or the app is away, before its bank is loaded, or sooner than its
  `minGapMillis`, and moves a `varied` cue a few percent off pitch. Android plays as a game, takes no audio focus
  and is silent in silent mode; iOS is on the ambient session; a browser lets sound start after the first
  touch, so a session's first press is silent. The samples are synthesized (`python3 tools/sound/render.py`,
  repeatable byte for byte, no licence to carry; 45 cues, a bank under 1 MB); a recorded file may replace any
  one. `SoundBankTest` holds each bank whole, `TapsTest` fails a tap that makes no sound. The mix has been
  measured, never heard on a device.
- Avatars: the server's sixteen Balkan animals, each drawn by hand (`AvatarArt`); an id this build does not
  know shows a silhouette.
- **The icon** (2026-10-01): the sign's lights in a ring, sixteen lit marquee bulbs round Nunito Black's К in
  amber, on the stage; Android's adaptive layers (the themed one the ring and the К in one colour), iOS's
  1024 tile and the web's `icon.svg` drawn from one geometry. The desktop packages have none yet.

## 11. Hosting

`render.yaml`: `kvizic-server-dev` (free, on its own `kvizic_dev` database, deploys every green `main`), `kvizic-server` (Starter, on
`kvizic-postgres`), API at `kvizic-api.ntole.com`. Secrets are Render environment variables, never committed.
**Prod deploys only on the owner's approval** (2026-10-03): `deploy-prod.yml`, after a green CI run of a push
to `main` that changes what the server is built from (or "Run workflow" with a commit, an older one being the
rollback), checks the commit is green and dev runs it or a later one, waits in the GitHub environment
`production` for the owner's tap in GitHub Mobile, calls Render's deploy hook with `ref=<sha>`, waits for
`/health` to name the commit (Render's `RENDER_GIT_COMMIT`), and runs `:e2e:smokeTest` there: two guests in a
private room, a game started, the same first question on both, both leaving before an answer, so no check
ever counts towards a question's difficulty. Manual Deploy still works.
`kvizic-site` (free, static) is the legal pages the app and Play link to (`Site`), at `kvizic.ntole.com`,
Serbian at the root and English under `en/`: its own subdomain (2026-10-02), since `ntole.com` itself is
published from WYR's repository. A page states only what the code does. `deploy-site.yml` deploys it through
its hook after a green push whose `site/` differs from the live `commit.txt`'s commit (its build writes it):
Render's build filter once left a site change behind (2026-10-02). A room's link `/j/<code>` is rewritten to
`j/index.html` (`render.yaml`'s `routes`, a Blueprint setting); `.well-known/assetlinks.json` verifies the App
Link for `io.ntole.kvizic` (Play's app signing key, `97:C8:…:E1:81`, the upload key and the debug key) and
`.dev` (the debug key).
**Android releases** (2026-10-03): `release-android.yml` ("Run workflow", from a phone) bumps the version on
`main` (`tools/release/bump.py`, both files), tags it, and on the owner's approval builds the signed bundle,
checks it is the upload key's, and uploads it to Play's internal track; a tag `v1.2.3` pushed by hand releases
that commit. `promote-android.yml` takes it to open testing (Play's `beta`) or production, staged, raised,
halted or resumed; the console's **Early access** track is not in Play's API (2026-10-04), so a build goes there
by the console's Promote release; with "when ready", a promotion Play refuses because its track is not live yet (the
first release still in review) is queued as an issue labelled `play-queue`, which `play-queue.yml` retries every
3 hours from the environment `play-queue` (no reviewers, `main` only, a key of its own) and closes once Play
takes it (the owner, 2026-10-04: only what is queued, never every build). All run `tools/play/play.py`, Google's own API client, never a third party with
the service account's key. Store listing, data safety, content rating and Google's review stay in the Play
Console. The secrets are the `production` environment's (`tools/release/set-github-secrets.sh` sets them from
the Mac); LAUNCH.md §10 has the owner's one-time steps.
**Dev builds on the owner's phone** (2026-10-03): `dev-build.yml`, after every green push to `main`, builds
`assembleDevRelease` (`io.ntole.kvizic.dev`, against dev) signed with the owner's own debug keystore (a secret;
its SHA-1 `88:5F:…:A3:4A` is on the Play Games credential for `.dev`, so Play Games signs in), and sends it
through Firebase App Distribution to the group `owner`; off until `FIREBASE_APP_ID_DEV` is set.
**iOS releases** (the owner, 2026-12-03): by hand from the Mac, the shared `iosApp` scheme archived in Xcode and
distributed to App Store Connect; a TestFlight build is that Release build, so it plays on prod. The Apple Developer
Program is the owner's, as an individual; its Team ID, A9WCDKGK9P, and the App Store ID, 6844240070, are in
`Config.xcconfig`. App Store Connect offers no Serbian for the listing. The 6.9 inch screenshots are `StoreShotsTest`'s `app-store-shot-*`. No workflow yet.

## 12. Verifying

CI (`.github/workflows/ci.yml`) is the definition of green, its jobs side by side: `verify` (lint, every JVM
test but the draw tests, `:e2e:test` among them), `design-tests` and `screen-tests` (`:app:designsystem` and
`:app:shared`'s JVM tests, the slowest, bound by the processor: a still is drawn at 60 frames a second for its
first half second and at 10 after, which every animation, run on frame time, settles the same from;
the classes share out among up to four test JVMs, so a class that grows long is split (`DesignShots*`,
`Room*DrawTest`); `screen-tests` runs in two jobs side by side, the room's classes and the rest
(`-Pkvizic.testsSkipped`), since the whole of them outgrew one runner's 15 min (2026-12-02), and the room's
skips `StoreShotsTest`, whose 70 full-size stills took it past 15 min alone (2026-12-07); on CI each test is logged as it starts and ends, a task stops after 15 min, a job past
ten writes its test JVMs' threads, and the reports are kept every run; a scene's work runs on the test
thread alone (`OnTheTestThread`, its `coroutineContext`), and what a timer wakes on another thread waits
for the next `renderAt` or `settle`: run at once there, the sign's flicker deadlocked a frame being drawn,
the hang `design-tests` showed now and then, 2026-11-28),
`clients` (the desktop and web targets), `android` (a debug flavor, the release build through R8, release
signing), `server-postgres`, `docker-smoke`, `ios`. Locally:
`./gradlew ktlintCheck` and the module tests; the Mac has Xcode 27.2 (2026-12-03), so iOS builds and runs here
too: the `iosApp` scheme for a simulator (Debug, dev) or `generic/platform=iOS` (Release, prod); Kotlin/Native refuses a comma in a common
test's name, so compile `compileTestKotlinIosSimulatorArm64` before pushing one. `KVIZIC_DESIGN_DIR=<dir>`
makes the draw tests write PNGs to look at. The draw tests also draw at a phone's large font, 130%
(`Density(1f, 1.3f)`): Home, the lobby, the room's dialogs, the reveal and the results (in every language); `cutTexts()` finds a text past its
box, its lines or an ellipsis, capitals included.
- **A smoke test of the real UI**: run `:server:run` with `QUESTION_SEED_FILE` (the content repo's dev seed)
  and `ALLOWED_WEB_ORIGINS=localhost:8081,127.0.0.1:8081`, serve `:app:webApp:wasmJsBrowserDistribution`'s
  output on 8081, and open both origins (each its own player). The Browser pane stops painting while hidden,
  so read state from the server's log, not from a screenshot alone.
- **The load test**, `./gradlew :e2e:loadTest` (not in CI): 480 real clients in 60 rooms of eight play a game
  at once against the in-process server, with production pings. 2026-10-01 on the development Mac: every
  game done, a room's players saw the answers open within 13 ms of each other at p99 and the reveal within
  1 ms, heap 120 MB and 1.9 cores for server and clients together. The share the server alone would take of
  Render's 0.5 CPU is unmeasured: it needs the server in a process of its own.
- **Realtime engines differ**: the socket client sets no frame limit, which Ktor's browser and OkHttp engines
  refuse; `:e2e` plays a player over OkHttp beside one over CIO to hold that. OkHttp also fails a socket's
  `closeReason` when the network drops with no close frame (CIO ends it quietly), which killed the app on a
  tablet (2026-10-02): `closed()` answers null for it, and `DefaultLobbySession` takes any throw from a socket
  as a lost connection; a test of each holds it.

## 13. Open

- The design gate: the font, the tile scheme, the host badge, the timer, the Latin letters, the spotlight;
  the clap icon's drawing.
- A room's link on iOS (Universal Links) and the web app; an install referrer so a fresh install opens the room.
  Sound's mix on a
  phone's speaker (the levels, the cues' character), a skin picker in Settings, and a way for a skin to be
  chosen at all.
- The moderation app's web page loses the first key after unlocking until the page is clicked.
- **Phones on their side**: phones are portrait-locked (§9) until the game has a landscape layout: the
  question screen in two panes, the bar and the question beside the answers' grid (a phone on its side is
  wide, so its answers already stand two by two), the reveal's board beside them; the lobby's seats, the join
  keypad, the settings and the results checked at a phone's height of ~360 dp. Then the lock comes off.
- **The reveal's board at 130% font on 360×640**: it does not fit there with a usual question in Buzzers
  (about 26 px short) and is left out whole; it shows on 375×667 and 360×760. To show it: the tiles' letter
  mark and least answer size stop growing with the font, or the recap gives some back, or the explanation
  drops to 3 lines at a large font. Answers at the wire's 60 characters are not whole at 130% either.
- **Free text chat** (the owner, 2026-11-27: later), in the lobby, a release of its own. It needs a filter in five
  languages, reporting and blocking a player, a moderation-app tab, terms accepted before the first message and
  someone who reads the reports. Before it ships, Play's Data safety (Messages), the content rating, the listing's
  „No chat“ line in five languages and the privacy and terms pages are redone; on iOS, Apple's guideline 1.2.
