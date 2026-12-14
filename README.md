# Grimdescent

**Grimdescent** is an original, open-source **Dark Gothic / Eldritch Fantasy** turn-based roguelike for Android and Desktop, built upon the GPLv3 Shattered Pixel Dungeon v4.0.3 engine.

## Highlights

- **Corruption & Sanity Engine (0–100):** Four tactical tiers (*Lucid*, *Tainted*, *Afflicted*, *Abyss-Touched*) trading vision, incoming damage, hallucinations, and *Abyss Stalker* ambushes for escalating melee/eldritch power and life-leech. Manage Corruption with *Dark Altars*, *Sanctified Shrines*, and *Tonics of Clarity*.
- **The Sanctuary Hub:** Between-run persistent meta-progression (`sanctuary.dat`) awarding deterministic **Soul Shards** to unlock 8 Gothic Relics, 4 balanced side-grade *Altar Blessings*, 4 *Dark Contracts* (+25% to +100% Soul Shard multiplier), and a *Cosmetic Shrine*.
- **8 Gothic Hero Classes:** All 6 core archetypes reimagined in gothic lore plus two original classes:
  - **The Plaguebearer** (free unlock on Depth 5 boss kill) — *Censer Flail*, *Blight Vial*, *Miasmist* & *Flagellant* subclasses, 3 armor abilities.
  - **The Bloodbinder** (expansion pack via Google Play Billing) — *Ritual Athame*, *Sanguine Grimoire*, *Hemomancer* & *Reaper* subclasses, 3 armor abilities.
- **Modular Ethical Billing (`:services:billing`):** Clean Apache-2.0 Google Play Billing Library v7.1.1 integration for Android release builds + deterministic `debugBilling` mock for Desktop/debug iteration. Zero ad SDKs, zero pay-to-win.
- **Dark Gothic Art, UI Themes & Audio:** Original adaptive icons, "GRIMDESCENT" title banner, 4 gothic UI chrome themes (*Cathedral Stone*, *Bloodmoon*, *Ossuary*, *Abyssal*), gothic hero/boss reskins, biome palettes, and original CC0 dark-cathedral music.

## Building & Testing

```bash
# Run unit tests (CorruptionState, SanctuaryProfile, Billing/EntitlementCache, HeroClasses)
./gradlew :core:test

# Run Desktop build (with debugBilling stub)
./gradlew :desktop:debug

# Build Android debug APK
./gradlew :android:assembleDebug

# Build Android release App Bundle (.aab)
./gradlew :android:bundleRelease
```

To sign release `.aab` builds, create a gitignored `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

## License & Attribution

Grimdescent is free software licensed under the **GNU General Public License v3.0 (GPLv3)** — see [LICENSE.txt](LICENSE.txt) and [CREDITS_ASSETS.md](CREDITS_ASSETS.md).

Based on **Shattered Pixel Dungeon** by Evan Debenham and **Pixel Dungeon** by Oleg Dolya (Watabou), both licensed under GNU GPLv3.
