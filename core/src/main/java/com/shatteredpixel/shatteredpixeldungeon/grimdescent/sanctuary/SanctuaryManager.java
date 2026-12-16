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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.TonicOfClarity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates applying Sanctuary Blessings/Contracts at Dungeon.init(), rolling unlocked Gothic Relics
 * into dungeon floors, and awarding deterministic Soul Shards when a run ends.
 */
public class SanctuaryManager {

	public static class RunRewardSummary {
		public final int maxDepth;
		public final int bossesDefeated;
		public final int highCorruptionTurns;
		public final float contractMultiplier;
		public final int shardsEarned;
		public final int totalShardsNow;

		public RunRewardSummary(int maxDepth, int bossesDefeated, int highCorruptionTurns,
		                        float contractMultiplier, int shardsEarned, int totalShardsNow) {
			this.maxDepth = maxDepth;
			this.bossesDefeated = bossesDefeated;
			this.highCorruptionTurns = highCorruptionTurns;
			this.contractMultiplier = contractMultiplier;
			this.shardsEarned = shardsEarned;
			this.totalShardsNow = totalShardsNow;
		}
	}

	private static RunRewardSummary lastRunReward;

	public static RunRewardSummary getLastRunReward() {
		return lastRunReward;
	}

	public static void clearLastRunReward() {
		lastRunReward = null;
	}

	/**
	 * Applies the active Altar Blessing and active Dark Contracts to a fresh run in Dungeon.init().
	 */
	public static void applyToNewRun(Hero hero) {
		if (hero == null) return;
		SanctuaryProfile profile = SanctuaryProfile.get();

		int startingCorruption = 0;

		AltarBlessing blessing = profile.getActiveBlessing();
		if (blessing != null) {
			switch (blessing) {
				case PACT_OF_ASH:
					hero.STR += 1;
					hero.sanctuaryHTMult *= 0.85f;
					hero.updateHT(false);
					hero.HP = hero.HT;
					break;
				case VEIL_OF_DUSK:
					new TonicOfClarity().collect();
					new PotionOfInvisibility().identify().collect();
					startingCorruption += 15;
					break;
				case GILDED_TITHE:
					Dungeon.gold += 150;
					new ScrollOfMagicMapping().identify().collect();
					hero.sanctuaryHTMult *= 0.90f;
					hero.updateHT(false);
					hero.HP = hero.HT;
					break;
				case ELDRITCH_FOCUS:
					new ScrollOfUpgrade().identify().collect();
					hero.STR = Math.max(8, hero.STR - 1);
					break;
			}
		}

		if (profile.isContractActive(DarkContract.CREEPING_DREAD)) {
			startingCorruption += 30;
		}
		if (profile.isContractActive(DarkContract.BLOOD_TAX)) {
			hero.sanctuaryHTMult *= 0.80f;
			hero.updateHT(false);
			hero.HP = hero.HT;
		}
		if (profile.isContractActive(DarkContract.RELENTLESS_ABYSS)) {
			startingCorruption += 10;
		}

		hero.corruptionState.reset(startingCorruption);
		Corruption.attach(hero);
	}

	public static int extraVisionPenalty() {
		return SanctuaryProfile.get().isContractActive(DarkContract.STARLESS_VAULT) ? 1 : 0;
	}

	/**
	 * Rolls a random unlocked GothicRelicItem for dungeon loot pools, or null if none are unlocked yet.
	 */
	public static GothicRelicItem rollUnlockedRelicDrop() {
		SanctuaryProfile profile = SanctuaryProfile.get();
		if (profile.unlockedRelicIds.isEmpty()) return null;

		List<GothicRelic> pool = new ArrayList<>();
		for (String id : profile.unlockedRelicIds) {
			GothicRelic r = GothicRelic.fromId(id);
			if (r != null) pool.add(r);
		}
		if (pool.isEmpty()) return null;
		return new GothicRelicItem(Random.element(pool));
	}

	/**
	 * Awards Soul Shards at run end (victory or death) and persists sanctuary.dat.
	 */
	public static RunRewardSummary awardRunEndShards(Hero hero, boolean won) {
		SanctuaryProfile profile = SanctuaryProfile.get();
		int maxDepth = Math.max(1, Statistics.deepestFloor);
		int bosses = 0;
		if (Statistics.bossScores != null) {
			for (int s : Statistics.bossScores) {
				if (s > 0) bosses++;
			}
		}
		int highCorTurns = (hero != null && hero.corruptionState != null)
				? hero.corruptionState.getHighCorruptionTurns()
				: 0;

		int earned = profile.calculateRunSoulShards(maxDepth, bosses, highCorTurns);
		if (won) {
			profile.endlessUnlocked = true;
		}
		profile.totalRunsCompleted++;
		profile.addSoulShards(earned);
		profile.saveToDisk();

		lastRunReward = new RunRewardSummary(
				maxDepth,
				bosses,
				highCorTurns,
				profile.getContractShardMultiplier(),
				earned,
				profile.soulShards
		);
		return lastRunReward;
	}
}
