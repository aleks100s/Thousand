# Offline dice scene

From this directory run `npm ci && npm run build` to type-check, bundle and update
`composeApp/src/commonMain/composeResources/files/dice-scene/index.html`.
Commit the source, lockfile and generated HTML together. Mobile builds do not need Node.

`npm test` checks that each requested face ends on top. `npm run dev` opens the
browser-only preview; the native app uses exactly the same scene/JSON bridge.

`window.DiceScene.receive(JSON.stringify(configuration))` accepts an active flag,
CSS background color, normalized bounds, promptText and an optional request (presentationId,
values, animate, scoringIndices, scoreText). Kotlin supplies the formatted roll
score (for example, "15 очков") and zero-based scoringIndices: all
ones, fives and groups of at least three equal values. A bright turquoise glow
appears around these dice only after settling, and disappears on the next roll.
The score appears below the dice after settling. Dice, spacing and score form a
single block centered between the header and the bottom of the viewport. Rounded
mesh vertices determine its visible bounds; decorative glow does not shift it.
Resizing repositions the block without replaying the roll. Text uses textContent.
From a viewport width of 600 CSS pixels, the scene uses a single row for all dice,
with a larger size limit and a projected volume fit that reserves space for the
score and prompt. Narrower viewports use up to two rows. Both layouts size dice
using five slots (five columns or a three-by-two grid).
Rerolls remove slots and recenter the remaining dice without enlarging them.
In the wide layout the upper-left history height does not constrain the central row;
rerolls with fewer dice retain their size even as the history grows.
Kotlin supplies "ход противника" as promptText during another player's turn;
changing this label does not replay the roll.

The optional header contains immutable saved player scores, the active player ID,
the game goal and enabled barrel boundaries. The header starts below the native
top safe area and sits above the table (122px below 600px of viewport width,
100px from 600px). Native normalized overlay bounds are converted to table
coordinates. The native controls sit below the header on the right, and the
notification stack leaves space for them. The menu appears when the wood texture
has loaded and the scene sends `ready`. One player is shown at a time; swipe
the player row or use the arrows to browse players in order. The active player
is selected when the turn changes.
Player selection events retain native player actions, online state, bolts and reactions.
One score track shows each player's color and initial. Markers sharing a position
within one CSS pixel form a single count badge. Partially overlapping markers stay
at their score positions. Saved score changes move the markers in either direction.
When the outgoing player's saved score increases, the header animates for 850ms
before switching the active card and applying the latest table command. Commands
received during the animation replace the pending command.
Backgrounding or reduced-motion preference skips the animation. The native host
blocks actions during it and falls back after a bounded timeout.
An empty promptText hides the decision prompt during tutorials; the opponent
turn label is still shown. The wide layout reserves less text space then.
Events ready/rollStarted/rollFinished/error go to DiceNative on
Android and webkit.messageHandlers.diceScene on iOS. In a browser they are exposed
as `diceSceneEvent` CustomEvents. New IDs replace previous animations; resizing
and repeated configurations never replay a roll. Opposite die faces sum to seven.

The artifact is self-contained; no CDN, network access, external textures or local file URLs.
The full-screen canvas renders the bundled light wood texture behind the safe
area, the transparent header, and the playing area.
The score track is presented as a wooden ruler with player markers and barrel boundaries.
Rendering stops when a roll settles. WebGL context loss is reported to the native
fallback rather than silently recreating a scene with stale state.
