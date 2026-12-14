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
 * 8 unlockable Gothic Relics in The Sanctuary's Relic Archive.
 * Once unlocked with Soul Shards, they enter future dungeon loot pools.
 */
public enum GothicRelic {

	PLAGUE_CENSER(
			"relic_plague_censer",
			"Plague Censer",
			60,
			"Evoke to unleash a noxious cloud of blight around you (+8 Corruption)."
	),
	BONE_CHALICE(
			"relic_bone_chalice",
			"Bone Chalice",
			75,
			"Evoke to convert 15 Corruption into a burst of healing vitality."
	),
	ASHEN_LANTERN(
			"relic_ashen_lantern",
			"Ashen Lantern",
			80,
			"Evoke to illuminate the floor briefly and grant 10 turns of Clarity Ward."
	),
	THORNED_ROSARY(
			"relic_thorned_rosary",
			"Thorned Rosary",
			90,
			"Evoke to wrap yourself in a protective barrier forged from dark penance (+10 Corruption)."
	),
	CRIMSON_SIGNET(
			"relic_crimson_signet",
			"Crimson Signet",
			100,
			"Evoke to drink strength from nearby foes, restoring HP while sharpening your next strike."
	),
	VELLUM_CODEX(
			"relic_vellum_codex",
			"Vellum Codex",
			110,
			"Evoke to rapidly recharge wands and artifacts at the cost of +10 Corruption."
	),
	WEEPING_IDOL(
			"relic_weeping_idol",
			"Weeping Idol",
			120,
			"Evoke to purge 25 Corruption and calm nearby spectral horrors."
	),
	ABYSSAL_BELL(
			"relic_abyssal_bell",
			"Abyssal Bell",
			150,
			"Evoke to toll a dread chime that weakens visible enemies and awards bonus gold (+12 Corruption)."
	);

	public final String id;
	public final String title;
	public final int shardCost;
	public final String desc;

	GothicRelic(String id, String title, int shardCost, String desc) {
		this.id = id;
		this.title = title;
		this.shardCost = shardCost;
		this.desc = desc;
	}

	public static GothicRelic fromId(String id) {
		if (id == null) return null;
		for (GothicRelic r : values()) {
			if (r.id.equals(id)) return r;
		}
		return null;
	}
}
