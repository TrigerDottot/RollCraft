<div align="center">

# ROLLCRAFT

**Tactile Tabletop Polyhedral Dice Roller for Android**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Room](https://img.shields.io/badge/Room-2.7-3DDC84?style=for-the-badge&logo=android&logoColor=101318)](https://developer.android.com/training/data-storage/room)
[![Min SDK](https://img.shields.io/badge/Min_SDK-24-1E293B?style=for-the-badge)](https://developer.android.com/about/versions/nougat)
[![Target SDK](https://img.shields.io/badge/Target_SDK-36-F59E0B?style=for-the-badge)](https://developer.android.com/about/versions/16)

Velocity-driven 2D and pseudo-3D rigid-body dice physics, shake-to-cook visual effects, customizable polyhedral skins, bundled face typography, per-die weight profiles, procedural PCM audio, and statistical luck narration.

</div>

---

## Core Capabilities

### Velocity-Driven Tabletop Physics
* **True Drag-Velocity Scaling** — Grabbing and flinging dice translates your actual drag speed and vector into linear momentum, vertical bounce arc, spin rate, and multi-die scatter. Gentle drops settle softly where you release them while fast flicks send dice rocket-bouncing across the felt.
* **Multi-Die Cluster Control** — Switch between **Single** quick-cast mode and **Stack** mode (up to 8 dice on the tray at once). Dragging any single die sweeps the entire active group together in an orbiting cluster so every die launches simultaneously.
* **Elastic Collisions and True Settle Locking** — Dice collide with arena walls and each other using mass-weighted impulse resolution. Each die commits its final face value strictly after all motion stops, eliminating last-second value jumps.
* **Outer-Corner Cancel Zone** — Dragging the dice cluster out past the felt frame into your configured screen corner (`Top Left`, `Top Right`, `Bottom Left`, or `Bottom Right`) snaps every die back to its prior position and value.

### Hold-Shake Rattle and Cooked Casts
* **Hold and Shake** — Rapidly shaking held dice produces lively jitter effects and procedural rattling audio.
* **Accelerometer Cooking** — Shaking your phone while dragging dice ignites **Cooked** mode with molten orbital arc rings, boosted wall and die ricochet restitution, and dramatic floating slang callouts hovering above the board (`-999 AURA` and skull drops on a `1`, `+1000 AURA` and `SHEESH` on a `20`) without ever altering the underlying probability distribution.

### Dice Workshop Customization

| Category | Included Options |
| :--- | :--- |
| **Polyhedral Dice** | `d4`, `d6`, `d8`, `d10`, `d12`, `d20`, `d100` rendered with custom faceted Canvas geometry |
| **Material Skins** | `Obsidian Brass`, `Mineral Bone`, `Crimson Resin`, `Cobalt Steel`, `Carved Jade`, `Forged Copper` |
| **Face Typography** | `Cinzel`, `Space Grotesk`, `JetBrains Mono`, `Orbitron`, `Bebas Neue` bundled locally as `.ttf` assets |
| **Tabletop Surfaces** | `Slate Felt`, `Dark Mahogany`, `Emerald Baize`, `Cobalt Foundry` |
| **Weight Profiles** | Per-die physical mass (`0.5x` Feather to `2.0x` Heavy Lead) and balance modes (`Balanced`, `High Tilt`, `Low Tilt`, `Edge Extremes`, `Center Heavy`) |

### Living Dice Narrator and Session Ledger
* **Statistical Persona Commentary** — Computes each cast's z-score deviation against expected probability and tracks running session streaks so emerging personas (`The Cynical Trickster`, `The Rallying Tactician`, `The Gilded Herald`, `The Forge Spirit`, `The Dry Actuary`, `The Doom Watcher`) react to your luck in motion.
* **Session Ledger** — Persists rolls per session in Room with total casts, mean deviation, high/low totals, a custom Canvas deviation bar chart, and individual face breakdowns.
* **Top Result Display** — Displays the latest total prominently at the top of the screen alongside individual die badges whenever multiple dice are rolled.

### Procedural Sound and Haptic Engine
* **Synthesized PCM Audio** — Generates low-latency wooden clacks, felt thuds, hollow shake rattles, cook ignition sweeps, and critical max chimes via `SoundPool`, dynamically pitched by each die's configured physical mass.
* **Tactile Haptics** — Triggers distinct `VibrationEffect` patterns for pickup, hold-shake ticks, collisions, cancel-corner snapping, landings, and critical rolls.
* **Full Control** — Independently toggle physics simulation, sound cues, haptic feedback, narrator commentary, and cancel corner placement in Settings.

---

## Architecture

```text
app/src/main/java/com/example/
├── MainActivity.kt                        Adaptive NavigationBar / NavigationRail shell
├── domain/
│   ├── DiceNarrator.kt                    Deviation & session-luck persona commentary engine
│   └── model/DiceModels.kt                Dice types, skins, fonts, themes, weights, and stats
├── data/local/
│   ├── RollcraftDatabase.kt               Room database singleton
│   ├── RollDao.kt                         Reactive Flow DAO for rolls and weight profiles
│   ├── RollEntities.kt                    Room entity definitions
│   ├── RollRepository.kt                  Weighted face sampling and session analytics
│   └── UserPreferencesRepository.kt       DataStore preferences for active settings and session ID
├── hardware/
│   ├── DiceSoundEngine.kt                 Procedural WAV synthesis and mass-pitched SoundPool playback
│   ├── DiceHapticEngine.kt                Tactile Vibrator / VibratorManager feedback patterns
│   └── ShakeSensorMonitor.kt              SensorManager accelerometer flow for cooked rolls
├── physics/
│   └── DicePhysicsEngine.kt               Rigid-body collision world, drag cluster, and settle locking
└── ui/
    ├── RollcraftViewModel.kt              Unidirectional state orchestration
    ├── components/
    │   ├── DiceCanvasRenderer.kt          Custom Canvas polyhedral geometry & cooked orbital FX
    │   └── CookedFloatingEffect.kt        Kinetic floating slang overlay above the tabletop board
    ├── screens/
    │   ├── TabletopScreen.kt              Interactive felt arena, top result header, and quick roll bar
    │   ├── WorkshopScreen.kt              Live preview, skins, fonts, themes, and weight curve editor
    │   ├── HistoryScreen.kt               Session ledger, deviation bar chart, and roll breakdown
    │   └── SettingsScreen.kt              Tactile toggles, narrator switch, and corner selector
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt                        Bundled local Google Font families
```

---

## Build and Run

```bash
# Assemble debug APK
gradle assembleDebug

# Run local JVM unit tests
gradle :app:testDebugUnitTest
```

### Requirements
* **Android Studio** with JDK 11+ and Android SDK 36
* **Permissions**: `android.permission.VIBRATE` (normal install-time permission for tactile dice haptics)
* **Hardware**: Accelerometer sensor for device-shake roll cooking (all other tabletop gestures and quick-cast controls work across phones, tablets, and emulators)
