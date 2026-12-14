# Google Play Console — Launch Compliance Packet (Grimdescent v1.0.0)

## 1. Store Listing Metadata (Zero Trademark Impersonation)
- **App Name:** Grimdescent
- **Application ID:** `com.mechanicalmind.grimdescent`
- **Version Code / Name:** `1000` / `1.0.0`
- **Short Description (<=80 chars):**
  `Dark gothic turn-based roguelike with Corruption, Sanity, and Sanctuary pacts.`
- **Full Description:**
  Descend beneath the Black Cathedral in **Grimdescent**, an offline-first dark gothic turn-based roguelike with zero forced ads and zero pay-to-win mechanics.

  **KEY FEATURES**
  - **Corruption & Sanity System:** Manage a 0–100 Corruption gauge across four escalating tiers (*Lucid*, *Tainted*, *Afflicted*, *Abyss-Touched*). Embrace forbidden power and life-leech at the cost of shrinking vision, phantom hallucinations, and Abyss Stalker ambushes—or cleanse your spirit at Sanctified Shrines and with Tonics of Clarity.
  - **The Sanctuary Hub:** Earn Soul Shards from every descent to unlock 8 Gothic Relics for future loot pools, equip balanced side-grade Altar Blessings, bind Dark Contracts for up to +100% Soul Shard rewards, and customize your gothic cosmetics.
  - **8 Dark Gothic Hero Classes:** Play 6 reimagined gothic archetypes plus two original classes built natively around Corruption: **The Plaguebearer** (free unlock, wielding Censer Flail & Blight Vial) and **The Bloodbinder** (optional expansion pack, wielding Ritual Athame & Sanguine Grimoire).
  - **Five Atmospheric Regions:** Survive the Catacombs, Ossuary Prison, Fungal Depths, Obsidian Keep, and Abyssal Sanctum.
  - **100% Ethical Free-to-Play:** Zero video ads, zero energy timers, zero pay-to-win consumables. Optional Google Play in-app purchases cover gothic UI themes, hero skins, supporter crests, and The Bloodbinder expansion class—fully restorable across devices.

## 2. Google Play Billing Non-Consumable SKU Table
| SKU Product ID | Display Name | Suggested USD | Type |
|---|---|---|---|
| `supporter_acolyte` | Acolyte Supporter | $2.99 | Non-consumable |
| `supporter_inquisitor` | Inquisitor Supporter | $6.99 | Non-consumable |
| `supporter_archon` | Archon Supporter | $14.99 | Non-consumable |
| `theme_bloodmoon` | Bloodmoon UI Theme | $1.99 | Non-consumable |
| `theme_ossuary` | Ossuary UI Theme | $1.99 | Non-consumable |
| `theme_abyssal` | Abyssal UI Theme | $1.99 | Non-consumable |
| `theme_bundle_all` | All Gothic Themes Bundle | $4.49 | Non-consumable |
| `skins_cursed_order` | Cursed Order Skin Pack | $2.99 | Non-consumable |
| `class_bloodbinder` | The Bloodbinder Expansion | $3.99 | Non-consumable |

## 3. Data Safety Form Answers
- **Does your app collect or share any of the required user data types?** Yes — Purchase history (processed by Google Play Billing for IAP entitlement fulfillment & restore).
- **Is all user data encrypted in transit?** Yes (Google Play Billing IPC/TLS).
- **Third-party ad SDKs / Advertising ID (`AD_ID`)?** No.
- **Privacy Policy URL (GitHub Pages):** `https://mechanicalmindvonmisses.github.io/Grimdescent/privacy-policy.html`

## 4. Google Play Advance Notice (GPLv3 Rights Documentation)
Submit via Google Play Console Advance Notice before Production rollout:
- **Upstream Project:** Shattered Pixel Dungeon (Evan Debenham) and Pixel Dungeon (Oleg Dolya / Watabou), licensed under **GNU General Public License v3.0 (GPLv3)** allowing commercial derivative works provided full source code and copyright notices remain under GPLv3.
- **Public GPLv3 Source Repository:** `https://github.com/MechanicalMindVonMisses/Grimdescent` (contains intact `LICENSE.txt`, `CREDITS_ASSETS.md`, and complete source for `:core`, `:android`, and `:services:billing:playBilling`).
- **Original Substantive Differentiation:** Custom dark-gothic brand identity, icons, banner, UI chrome & themes, 0–100 Corruption & Sanity combat/vision/altar engine, The Sanctuary persistent meta-progression hub, and two original hero classes (Plaguebearer & Bloodbinder).
