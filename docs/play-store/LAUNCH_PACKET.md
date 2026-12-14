# Google Play Console — Launch Compliance Packet (Grimdescent v1.0.0 Free Edition)

## 1. Store Listing Metadata (Zero Trademark Impersonation)
- **App Name:** Grimdescent
- **Application ID:** `com.mechanicalmind.grimdescent`
- **Version Code / Name:** `1000` / `1.0.0`
- **Monetization (v1.0.0):** **100% Free** (Zero ads, zero in-app purchases, zero `BILLING` permission, no Play Merchant account required)
- **Short Description (<=80 chars):**
  `Dark gothic turn-based roguelike with Corruption, Sanity, and Sanctuary pacts.`
- **Full Description:**
  Descend beneath the Black Cathedral in **Grimdescent**, a 100% free, offline-first dark gothic turn-based roguelike with zero ads and zero in-app purchases.

  **KEY FEATURES**
  - **Corruption & Sanity System:** Manage a 0–100 Corruption gauge across four escalating tiers (*Lucid*, *Tainted*, *Afflicted*, *Abyss-Touched*). Embrace forbidden power and life-leech at the cost of shrinking vision, phantom hallucinations, and Abyss Stalker ambushes—or cleanse your spirit at Sanctified Shrines and with Tonics of Clarity.
  - **The Sanctuary Hub:** Earn Soul Shards from every descent to unlock 8 Gothic Relics for future loot pools, equip balanced side-grade Altar Blessings, bind Dark Contracts for up to +100% Soul Shard rewards, and customize your gothic UI themes, hero skins, and portrait crests for free.
  - **8 Dark Gothic Hero Classes:** Play 6 reimagined gothic archetypes plus two original classes built natively around Corruption: **The Plaguebearer** (wielding Censer Flail & Blight Vial) and **The Bloodbinder** (wielding Ritual Athame & Sanguine Grimoire).
  - **Five Atmospheric Regions:** Survive the Catacombs, Ossuary Prison, Fungal Depths, Obsidian Keep, and Abyssal Sanctum.
  - **100% Free & Offline-First:** Zero ads, zero in-app purchases, zero energy timers, zero tracking. Play anywhere in Portrait or Landscape mode.

  *Grimdescent is an independent open-source game licensed under GNU GPLv3, built on the open-source Shattered Pixel Dungeon engine (not affiliated with or endorsed by Evan Debenham / Shattered Pixel).*

## 2. Data Safety Form Answers (v1.0.0 Free Edition)
- **Does your app collect or share any of the required user data types?** **No** (Zero data collected, zero data shared).
- **Third-party ad SDKs / Advertising ID (`AD_ID`)?** **No.**
- **In-App Purchases (`com.android.vending.BILLING`)?** **No** (Not bundled in v1.0.0).
- **Privacy Policy URL (GitHub Pages):** `https://mechanicalmindvonmisses.github.io/Grimdescent/privacy-policy.html`

## 3. Google Play Advance Notice (GPLv3 Rights Documentation)
Submit via Google Play Console Advance Notice before Production rollout:
- **Upstream Project:** Shattered Pixel Dungeon (Evan Debenham) and Pixel Dungeon (Oleg Dolya / Watabou), licensed under **GNU General Public License v3.0 (GPLv3)** allowing derivative works provided full source code and copyright notices remain under GPLv3.
- **Public GPLv3 Source Repository:** `https://github.com/MechanicalMindVonMisses/Grimdescent` (contains intact `LICENSE.txt`, `CREDITS_ASSETS.md`, and complete source).
- **Original Substantive Differentiation:** Custom dark-gothic brand identity, icons, banner, UI chrome & live themes, 0–100 Corruption & Sanity combat/vision/altar engine, The Sanctuary persistent meta-progression hub, and two original hero classes (Plaguebearer & Bloodbinder).

---

## Appendix — Dormant Future Monetization Reference (Disabled in v1.0.0)
Real-money billing is disabled in v1.0.0 via `:services:billing:noBilling`. When ready to enable optional Google Play Billing in a future release, switch `releaseImplementation project(':services:billing:noBilling')` → `releaseImplementation project(':services:billing:playBilling')` in `android/build.gradle`, update Privacy Policy & Data Safety, and create these 9 non-consumable SKUs in Play Console:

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
