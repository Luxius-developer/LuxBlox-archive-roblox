# LuxBlox standalone client — Pekora APK audit

Date: 2026-12-01  
Source: user-provided `pekora-luxblock.apk` (98 MB)

## Verified APK facts

- The APK contains `assets/main.1.com.roblox.client.obb` (about 62.5 MB).
- The OBB is a ZIP archive. Its entries are dated 2021-01-22.
- The APK's DEX contains version string `2.463.417004`.
- The APK bundles `SourceSansPro` font files (Black, Bold, Light, Regular, Semibold).
- Native resources include icon variants for Home, Game, Avatar, Catalog, Chat, Friends and More, plus top-bar icons for back, search, compose, gear, info, notifications and currency.
- DEX string resources include localized navigation labels for Home, Avatar, Catalog, Friends, Messages and More. A Games/Game icon is also present.
- The OBB contains Roblox Lua application support code, including friend, presence, chat, game-thumbnail and URL request modules, plus CoreScripts and settings modules.
- The OBB contains light and dark theme definitions. The extracted palette defines, among others, Alabaster (242,244,245), Ash (234,237,239), Chalk (216,219,222), Carbon (31,33,35), Flint (57,59,61), Slate (35,37,39), Green (0,176,111), and Red (247,75,82).

## What this proves — and what it does not

This APK gives us a strong source of reference data for the 2021-era mobile navigation, typography, theme palette and icon categories. It does **not** give us editable source code for the entire Pekora client UI: much of the interface is implemented in the compiled application/native client. The OBB's Lua modules are useful for understanding API contracts and behavior, but they are not a complete screen-by-screen UI project.

The archive timestamp and DEX version are observations about this exact APK; they do not prove that every screen matches every Pekora release or the screenshots the user remembers.

## Standalone-client direction

Build a separate LuxBlox Android app with:
- Kotlin Android shell and WebView;
- HTML/CSS/JavaScript UI, with navigation and screen state owned by the web layer;
- LuxBlox API as the only account/social/catalog backend;
- a clearly separated future game-launch/runtime integration.

The first milestone is a faithful layout prototype of the mobile shell: top bar, bottom navigation, Home, Games, Avatar, Catalog, Friends, Messages and More/Settings. Match spacing, hierarchy, typography, icon scale and transitions from visual references. Use original LuxBlox artwork and newly authored icons rather than extracting and shipping Pekora/Roblox proprietary assets.

## Important implementation constraint

Static APK inspection alone cannot establish exact screen geometry or all interactive states. Before claiming pixel-level fidelity, compare the prototype against screenshots captured from the actual APK on the target phone. Record screen dimensions, Android display scaling and status/navigation bar behavior during that comparison.

## Next milestones

1. Collect reference screenshots of the APK's Home screen and each main tab on the target phone.
2. Build the first responsive WebView shell and compare it against those references.
3. Connect login/session handling to the existing LuxBlox API.
4. Implement social, avatar and catalog screens against existing endpoints.
5. Treat game launching as a separate milestone; a UI shell is not a game engine or matchmaking service.
