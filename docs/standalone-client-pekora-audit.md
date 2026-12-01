# LuxBlox standalone client — Pekora APK audit

Date: 2026-12-01  
Source: user-provided `/mnt/data/pekora-luxblock.apk` (98 MB), re-opened and inspected in the current workspace.

## Verified APK facts

- APK archive: 1,590 entries; includes `assets/main.1.com.roblox.client.obb` (62,508,453 bytes).
- The OBB is a ZIP archive. Its entries are dated 2021-01-22.
- The APK's DEX contains version string `2.463.417004`.
- The APK bundles SourceSansPro font files (Black, Bold, Light, Regular, Semibold).
- Native Android resources include density variants of Home, Game, Avatar, Catalog, Chat, Friends and More icons, plus top-bar back, search, compose, gear, info, notification and currency icons.
- DEX string resources include localized navigation labels for Home, Avatar, Catalog, Friends, Messages and More. DEX also contains app-shell strings and endpoint path templates for friend requests, push notifications, and other client services.
- The OBB contains Roblox Lua application/game support code, including CoreScripts, PlayerScripts, player controls, and game UI modules. It is not a complete editable source project for the Android app-shell screens.
- The APK includes native ARM64 libraries, including `libroblox.so`; this confirms that the package is not merely a web page wrapped in an APK.
- The OBB contains light and dark theme definitions. Previously extracted palette values include Alabaster (242,244,245), Ash (234,237,239), Chalk (216,219,222), Carbon (31,33,35), Flint (57,59,61), Slate (35,37,39), Green (0,176,111), and Red (247,75,82).

## External reference research

- The public `fomeinsaciavel/Pekora-Unofficial-Clients` GitHub repository contains separate 2017, 2018, 2020 and 2021 client folders. Its README identifies the collection as Korone APKs and says the revival is no longer operational.
- Its 2021 release page is titled “Korone 2021 Small Update - (Proximity Prompt)” and lists six release assets. The release page itself does not expose a complete source UI project.
- The public `RealThalesGit/Korone_Android_Clients` repository describes itself as unofficial clients for the former Pekora revival and contains only a README and MIT license in its visible repository root; it is not the full Android UI source.
- The archived `LittleBigDevs/Jonfield-Korone-Apks` README references 2017, 2020 and 2021 client downloads and a video tutorial, but does not provide editable app-shell source in that README.

These are useful reference leads, not proof that the supplied APK and every public screenshot/release are the exact same build.

## Architecture correction

The current goal is a **native Android APK first**, not a website. Do not treat the earlier WebView shell as the target implementation.

- Kotlin + Android SDK own the application shell, navigation, lifecycle, secure session storage, and network layer.
- Native Android views/components are the default for app screens. Reuse compatible, properly licensed components where rights are clear; otherwise reproduce layout behavior with original LuxBlox assets and code.
- LuxBlox API is the backend for account and social features.
- Game runtime/launching remains a separate milestone and must not be implied to work merely because the shell builds.

## Source and reuse boundary

Static inspection is appropriate for understanding the supplied package, its architecture, resource names, visual dimensions, navigation hierarchy, and endpoint contracts. Do not blindly transplant compiled Roblox/Korone binaries or repackage proprietary assets/code without clear redistribution rights. A public repository's MIT license applies only to the material actually covered by that repository/license, not automatically to assets embedded in a separate APK.

## Next milestones

1. Inventory the supplied APK's native resources and identify which screens are app-shell UI versus game/runtime content.
2. Use available public screenshots/videos as visual references and record screen dimensions, status/navigation bar behavior, spacing, typography, and states.
3. Build the LuxBlox shell natively in Kotlin; keep the existing working login/register API integration.
4. Replace placeholder Home/navigation screens with faithful native equivalents using assets/code that may lawfully be reused.
5. Verify login, registration, session persistence, logout, and navigation on the phone.
6. Treat social, avatar, catalog, and game launching as separate API/runtime milestones.
