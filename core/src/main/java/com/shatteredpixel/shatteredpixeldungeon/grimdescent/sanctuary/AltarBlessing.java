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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary;

/**
 * 4 balanced side-grade Altar Blessings (each pairs a clear upside with a clear drawback)
 * so Sanctuary meta-progression adds build variety without making the game pay-to-win.
 */
public enum AltarBlessing {

	PACT_OF_ASH(
			"blessing_pact_of_ash",
			"Pact of Ash",
			50,
			"Start with +1 Strength",
			"Start with -15% Max HP"
	),
	VEIL_OF_DUSK(
			"blessing_veil_of_dusk",
			"Veil of Dusk",
			65,
			"Start with a Tonic of Clarity & Potion of Invisibility",
			"Begin the run at +15 Corruption"
	),
	GILDED_TITHE(
			"blessing_gilded_tithe",
			"Gilded Tithe",
			70,
			"Start with +150 Gold & Scroll of Magic Mapping",
			"Start with -10% Max HP"
	),
	ELDRITCH_FOCUS(
			"blessing_eldritch_focus",
			"Eldritch Focus",
			85,
			"Start with a bonus Scroll of Upgrade",
			"Start with -1 Strength"
	);

	public final String id;
	public final String title;
	public final int shardCost;
	public final String upside;
	public final String downside;

	AltarBlessing(String id, String title, int shardCost, String upside, String downside) {
		this.id = id;
		this.title = title;
		this.shardCost = shardCost;
		this.upside = upside;
		this.downside = downside;
	}

	public String summary() {
		return "+ " + upside + "\n- " + downside;
	}

	public static AltarBlessing fromId(String id) {
		if (id == null) return null;
		for (AltarBlessing b : values()) {
			if (b.id.equals(id)) return b;
		}
		return null;
	}
}
