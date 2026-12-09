# Main-menu hero artwork

The scene uses the user-provided `table.png` and `main_die_1.png`–`main_die_5.png` from `composeApp/src/commonMain/composeResources/drawable/`. The table was replaced by the user with a transparent version; the generated `_transparent` variant is no longer used and was removed.

`MenuHero` uses five different image sizes, vertical amplitudes, phases, and animation durations. Dice render above the table and their travel ranges reach over the felt. Animation values are read in `graphicsLayer`; the infinite transition exists only while the screen lifecycle is resumed.

The illustration is centered behind the bottom-aligned menu. The artwork is dimmed and blurred, and the menu scrolls when the available height is limited. The logo header is hidden from 600 dp of available width.
