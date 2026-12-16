/*
 * Grimdescent
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui.changelist;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

import java.util.ArrayList;

public class Grimdescent_Changes {

	public static void addAllChanges(ArrayList<ChangeInfo> changeInfos) {
		add_v1_0_0_Changes(changeInfos);
	}

	public static void add_v1_0_0_Changes(ArrayList<ChangeInfo> changeInfos) {

		ChangeInfo changes = new ChangeInfo("Grimdescent v1.0.0", true, "");
		changes.hardlight(Window.TITLE_COLOR);
		changeInfos.add(changes);

		changes = new ChangeInfo("Launch Highlights", false, null);
		changes.hardlight(Window.TITLE_COLOR);
		changeInfos.add(changes);

		changes.addButton(new ChangeButton(new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE), "Battle Skills & Mana",
				"Every hero class has **3 active battle skills** that cost mana and go on cooldown:\n\n" +
				"_-_ Tap a skill on the skill bar to use it on the nearest enemy in range. Long-press (or right-click) a skill to read what it does.\n" +
				"_-_ Keyboard: **V / B / N** (or **7 / 8 / 9**), rebindable in Key Bindings.\n" +
				"_-_ The blue **Mana** bar refills a little every turn and with each melee hit, and finishing an enemy with a skill refunds some mana.\n" +
				"_-_ **Vials of Aether** restore mana and grant a short Mana Surge."));

		changes.addButton(new ChangeButton(new ItemSprite(ItemSpriteSheet.RING_GARNET), "Leveling & Gear Attributes",
				"_-_ Every level-up grants **2 attribute points** to spend in the Hero window: **Vitality** (Max HP, healing), **Arcana** (Max Mana, mana regen, skill power), **Might** (physical damage, accuracy) and **Haste** (shorter skill cooldowns, crit, evasion).\n" +
				"_-_ Weapons, armor, rings and artifacts can roll bonus **Max HP, Max Mana, Mana Regen, Skill Power, Crit** or **Cooldown Reduction**, and these bonuses grow with every upgrade."));

		changes.addButton(new ChangeButton(Icons.get(Icons.TALENT), "The Sanctuary Hub",
				"A persistent between-run gothic meta-progression hub accessible from the Title screen and Game Over:\n\n" +
				"_-_ Earn **Soul Shards** from every descent.\n" +
				"_-_ Unlock **8 Gothic Relics** to add to future dungeon drop tables.\n" +
				"_-_ Equip balanced side-grade **Altar Blessings** with clear upsides and drawbacks.\n" +
				"_-_ Bind **Dark Contracts** to raise difficulty for up to +100% bonus Soul Shards.\n" +
				"_-_ Switch **4 Live Gothic UI Themes** (Cathedral Stone, Bloodmoon, Ossuary, Abyssal), Cursed Order Hero Skins, and Portrait Frames freely."));

		changes.addButton(new ChangeButton(Icons.get(Icons.WARNING), "Corruption & Sanity",
				"An original 0-100 risk-reward Corruption system woven through every floor:\n\n" +
				"_-_ **0-24 Lucid:** Steady mind, standard vision.\n" +
				"_-_ **25-49 Tainted:** +12% melee & eldritch damage, -1 vision.\n" +
				"_-_ **50-74 Afflicted:** +25% damage, 10% life-leech, +12% damage taken, -1 vision.\n" +
				"_-_ **75-100 Abyss-Touched:** +40% damage, 18% life-leech, +25% damage taken, -2 vision, and **Abyss Stalker** ambushes.\n\n" +
				"Purify your mind with **Tonics of Clarity** and **Sanctified Shrines**, or embrace forbidden power at **Dark Altars**."));

		changes.addButton(new ChangeButton(HeroSprite.avatar(HeroClass.PLAGUEBEARER, 1), "The Plaguebearer",
				"An original gothic apothecary class unlocked free by defeating the Chapter 1 Boss on Depth 5:\n\n" +
				"_-_ Starts with the **Censer Flail** and rechargeable **Blight Vial**.\n" +
				"_-_ Subclasses: **Miasmist** and **Flagellant**.\n" +
				"_-_ Armor abilities: **Pestilence Cloud**, **Sanctuary Censer**, and **Scourge Lash**."));

		changes.addButton(new ChangeButton(HeroSprite.avatar(HeroClass.BLOODBINDER, 1), "The Bloodbinder",
				"An original crimson ritualist class unlocked free from the start in v1.0.0:\n\n" +
				"_-_ Starts with the **Ritual Athame** (bleed & execute siphon) and **Sanguine Grimoire** (**Blood Bolt** & **Crimson Ward**).\n" +
				"_-_ Subclasses: **Hemomancer** and **Reaper**.\n" +
				"_-_ Armor abilities: **Crimson Nova**, **Sanguine Veil**, and **Soul Reap**."));

		changes = new ChangeInfo("Edition & Polish", false, null);
		changes.hardlight(0xCCCCCC);
		changeInfos.add(changes);

		changes.addButton(new ChangeButton(new ItemSprite(ItemSpriteSheet.ARTIFACT_SPELLBOOK), "Dark-Gothic Overhaul",
				"_-_ Original gothic title banner, cathedral UI chrome, live theme switching, and darkened biome palettes.\n" +
				"_-_ Original D-Phrygian gothic soundtrack tracks.\n" +
				"_-_ Full **Portrait** and **Landscape** support with automatic tilt rotation plus **Settings -> Display -> Force landscape**."));

		changes.addButton(new ChangeButton(Icons.get(Icons.CONTROLLER), "Controls for Every Screen",
				"_-_ **Phones:** an on-screen **D-Pad** and **Action Pad**, with the skill bar right above them, in portrait and landscape.\n" +
				"_-_ **Tablets & desktop** (Mixed or Full interface): the skill bar sits in the toolbar, and the skill keys work there too.\n" +
				"_-_ Every dungeon floor is checked so the way down can always be reached with 4-way (D-Pad) movement."));

		changes.addButton(new ChangeButton(Icons.get(Icons.INFO), "100% Free & GPLv3 Open Source",
				"Grimdescent v1.0.0 Free Edition contains:\n\n" +
				"_-_ **Zero ads**, zero tracking, zero analytics, and zero in-app purchases.\n" +
				"_-_ Fully playable offline with local backup & restore.\n" +
				"_-_ Built under GNU GPLv3 upon the open-source Shattered Pixel Dungeon engine (see About for full credits and source repository)."));
	}
}
