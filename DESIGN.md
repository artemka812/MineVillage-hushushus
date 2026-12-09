# Design

## Source of truth

Status: Active. Date: 2026-12-09. Surface: Android phone, Kotlin and Jetpack Compose. Evidence: supplied `design/2d/` boards, running Android screenshots in `docs/screenshots/`, the game rules in `Game.kt`, and the user's request for transparent graphics, a better interface and meaningful progression.

## Brand

Warm, approachable village management. Voxel illustrations are 2D assets. Dark forest panels, warm gold details, green actions. Keep the supplied art direction and Russian interface. Avoid raw concept-board labels, white image rectangles, purple default component colors and fake numeric counters.

## Product goals

Give the player a clear next goal, a useful reward and a visible improvement. The core loop is build, assign, advance the day, react, trade and invest. Building upgrades, research and a 12-quest campaign add lasting choices. Preserve existing saves and offline play. No timers, real payments, 3D runtime or multiplayer.

## Personas and jobs

A casual strategy player wants short sessions and understandable choices: food security, efficient workers, room for new residents and protection. A returning player sees saved progress and their actual buildings immediately. They can tap buildings to help a worker, assign an idle resident or upgrade.

## Information architecture

Five bottom destinations: Деревня, Жители, Рынок, Развитие, Обзор. Village: compact resource HUD, a tappable grid of actual buildings, active quest and concise economy/defense metrics. Each building opens an interaction sheet. Development: settlement level, campaign progress and six research choices. Residents and market retain their established flows. Construction and confirmation use sheets/dialogs; settings and confirmed reset remain accessible.

## Design principles

Show a reason to act before a long list. Show current and next building effect beside its upgrade cost. Show locked research and its village-level requirement. Rewards are real resources, not decorative XP. Risks are readable and recoverable: the market also sells wood and stone. The first village goals remain achievable with one farmer, one lumberjack and one miner.

## Visual language

Use existing `Theme.kt` tokens: Forest, Panel, Lime, Sand, Border, Parchment, Ink. Add only coherent variants there. Main village HUD is compact; full stock/production grids remain on detail screens. Use bundled Nunito for every text style, including numbers and buttons. No monospace typography. Spacing follows 8/12/16/20 dp. Controls have at least 48 dp touch height. Transparent building sprites preserve original positions and detail; source boards in `design/2d/` stay intact. No flashes or mandatory decorative animation.

## Components

Reuse ResourceIcon, Cost, GoalRow, AtlasImage and BuildingArt. Components: compact ResourceHud, QuestCard, BuildingProgressCard, research cards, DevelopmentScreen, VillagePlayground and BuildingInteractionSheet. A short resource-tapping interaction pays a small bonus once per staffed building per game day; the daily limit is saved. Each built instance has level 1–3; its picture follows its own level. Construction always creates a level-1 building. Active quests expose progress, exact rewards and one claim action.

## Accessibility

Maintain readable contrast, native text, resource names in semantics, descriptive buttons and keyboard/back support. Graphics are decorative when equivalent text is present. Do not use color alone for unlocked/completed/affordable state. Content scrolls at larger font sizes; game actions remain above the bottom navigation.

## Responsive behavior

Phone first, portrait as the primary target. Use flexible rows, compact HUD and scrollable lists; avoid fixed screen-size coordinates. Five navigation labels remain short. Dialog content scrolls when needed; bottom sheets support small screens. Tablet/rotation behavior remains functional through scrolling rather than a separate layout system.

## Interaction states

Preserve loading and recoverable save/load errors. Every action is disabled while its transaction saves. Unaffordable upgrades show cost and reason. Repeated research and quest claims are rejected in the domain model. Trader decisions still block the next day. Completed campaign shows concrete remaining goals: research, defense and max-level buildings. Existing progress is never reset by installing an update.

## Content voice

Short, friendly Russian instructions. Explain results, costs and unlock requirements. The defense indicator always includes the next raid requirement. Do not call defense 2 permanently safe. Avoid technical storage details in ordinary game flows.

## Implementation constraints

Keep the current Kotlin/Compose architecture and AtomicFile snapshot. Add optional fields to schema 1 for building levels, research and quest claims; missing fields load as level 1 and empty sets. No new runtime dependencies. The older unit and Android tests remain valid, with regression coverage for upgrades, repeat claims, recovery from poor spending and save migration. Run destructive UI fixtures only on a separate QA emulator; preserve the player's running emulator data.

## Open questions

No blocking questions. Balance values are initial design choices and should be tuned after playtesting. The campaign is finite; the interface states completion and offers existing optional goals instead of promising endless new content.

## December 9 interaction update

Nunito replaces the terminal-like type. Real buildings are the primary tappable surface. Workers offer three resource targets, animated feedback and a collectible bonus. Houses invite residents. Quest cards have a direct action button. No new runtime dependencies; the font is bundled with its OFL license.
