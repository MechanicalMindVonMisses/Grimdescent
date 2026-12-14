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
 * 4 toggleable Dark Contracts that raise run difficulty in exchange for +25% Soul Shards each
 * (up to +100% / 2.0x Soul Shard multiplier).
 */
public enum DarkContract {

	CREEPING_DREAD(
			"contract_creeping_dread",
			"Creeping Dread",
			25,
			"Begin every descent at 30 Corruption (Tainted)."
	),
	STARLESS_VAULT(
			"contract_starless_vault",
			"Starless Vault",
			25,
			"Permanent -1 tile vision radius across all dungeon floors."
	),
	BLOOD_TAX(
			"contract_blood_tax",
			"Blood Tax",
			25,
			"Begin the run with -20% maximum health."
	),
	RELENTLESS_ABYSS(
			"contract_relentless_abyss",
			"Relentless Abyss",
			25,
			"Abyss Stalkers hunt more aggressively and every descent starts with +10 extra Corruption."
	);

	public final String id;
	public final String title;
	public final int bonusPercent;
	public final String desc;

	DarkContract(String id, String title, int bonusPercent, String desc) {
		this.id = id;
		this.title = title;
		this.bonusPercent = bonusPercent;
		this.desc = desc;
	}

	public static DarkContract fromId(String id) {
		if (id == null) return null;
		for (DarkContract c : values()) {
			if (c.id.equals(id)) return c;
		}
		return null;
	}
}
