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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persistent meta-progression profile stored independently in sanctuary.dat with automatic
 * backup recovery (sanctuary.dat.bak) so active run wipes or crashes never erase Sanctuary unlocks.
 */
public class SanctuaryProfile implements Bundlable {

	public static final String PROFILE_FILE = "sanctuary.dat";
	public static final String BACKUP_FILE = "sanctuary.dat.bak";
	public static final int SCHEMA_VERSION = 1;

	private static final String KEY_SCHEMA = "schemaVersion";
	private static final String KEY_SHARDS = "soulShards";
	private static final String KEY_LIFETIME_SHARDS = "lifetimeSoulShards";
	private static final String KEY_RUNS = "totalRunsCompleted";
	private static final String KEY_RELICS = "unlockedRelics";
	private static final String KEY_BLESSINGS = "unlockedBlessings";
	private static final String KEY_ACTIVE_BLESSING = "activeBlessing";
	private static final String KEY_ACTIVE_CONTRACTS = "activeContracts";
	private static final String KEY_EQUIPPED_THEME = "equippedTheme";
	private static final String KEY_EQUIPPED_FRAME = "equippedFrame";
	private static final String KEY_SKIN_KEYS = "equippedSkinClasses";
	private static final String KEY_SKIN_VALS = "equippedSkinIds";
	// Forward-compatible v1.1 Endless Mode hooks (REQ-009)
	private static final String KEY_ENDLESS_UNLOCKED = "endlessUnlocked";
	private static final String KEY_ENDLESS_BEST = "bestEndlessDepth";

	private static SanctuaryProfile instance;

	public int soulShards = 0;
	public int lifetimeSoulShards = 0;
	public int totalRunsCompleted = 0;
	public final Set<String> unlockedRelicIds = new LinkedHashSet<>();
	public final Set<String> unlockedBlessingIds = new LinkedHashSet<>();
	public String activeBlessingId = "";
	public final Set<String> activeContractIds = new LinkedHashSet<>();
	public String equippedThemeId = "default";
	public String equippedFrameId = "none";
	public final Map<String, String> equippedSkins = new HashMap<>();

	public boolean endlessUnlocked = false;
	public int bestEndlessDepth = 0;

	public static synchronized SanctuaryProfile get() {
		if (instance == null) {
			instance = new SanctuaryProfile();
			instance.loadFromDisk();
		}
		return instance;
	}

	public static synchronized void setForTesting(SanctuaryProfile profile) {
		instance = profile;
	}

	/**
	 * Deterministic Soul Shard formula per REQ-004:
	 * ((maxDepth * 5) + (bossesDefeated * 40) + (highCorruptionTurns / 20)) * contractMultiplier
	 */
	public int calculateRunSoulShards(int maxDepth, int bossesDefeated, int highCorruptionTurns) {
		int safeDepth = Math.max(0, maxDepth);
		int safeBosses = Math.max(0, bossesDefeated);
		int safeHighTurns = Math.max(0, highCorruptionTurns);
		int base = (safeDepth * 5) + (safeBosses * 40) + (safeHighTurns / 20);
		return Math.round(base * getContractShardMultiplier());
	}

	public float getContractShardMultiplier() {
		int count = 0;
		for (String id : activeContractIds) {
			if (DarkContract.fromId(id) != null) {
				count++;
			}
		}
		return 1.0f + Math.min(4, count) * 0.25f;
	}

	public void addSoulShards(int amount) {
		if (amount <= 0) return;
		soulShards += amount;
		lifetimeSoulShards += amount;
	}

	public boolean spendSoulShards(int cost) {
		if (cost < 0 || soulShards < cost) return false;
		soulShards -= cost;
		return true;
	}

	public boolean unlockRelic(GothicRelic relic) {
		if (relic == null || unlockedRelicIds.contains(relic.id)) return false;
		if (!spendSoulShards(relic.shardCost)) return false;
		unlockedRelicIds.add(relic.id);
		return true;
	}

	public boolean isRelicUnlocked(GothicRelic relic) {
		return relic != null && unlockedRelicIds.contains(relic.id);
	}

	public boolean unlockBlessing(AltarBlessing blessing) {
		if (blessing == null || unlockedBlessingIds.contains(blessing.id)) return false;
		if (!spendSoulShards(blessing.shardCost)) return false;
		unlockedBlessingIds.add(blessing.id);
		activeBlessingId = blessing.id;
		return true;
	}

	public boolean isBlessingUnlocked(AltarBlessing blessing) {
		return blessing != null && unlockedBlessingIds.contains(blessing.id);
	}

	public void setActiveBlessing(AltarBlessing blessing) {
		if (blessing == null) {
			activeBlessingId = "";
		} else if (unlockedBlessingIds.contains(blessing.id)) {
			activeBlessingId = blessing.id.equals(activeBlessingId) ? "" : blessing.id;
		}
	}

	public AltarBlessing getActiveBlessing() {
		return AltarBlessing.fromId(activeBlessingId);
	}

	public boolean toggleContract(DarkContract contract) {
		if (contract == null) return false;
		if (activeContractIds.contains(contract.id)) {
			activeContractIds.remove(contract.id);
			return false;
		} else {
			activeContractIds.add(contract.id);
			return true;
		}
	}

	public boolean isContractActive(DarkContract contract) {
		return contract != null && activeContractIds.contains(contract.id);
	}

	public String getEquippedSkin(HeroClass heroClass) {
		if (heroClass == null) return "default";
		String skin = equippedSkins.get(heroClass.name());
		return (skin != null && !skin.isEmpty()) ? skin : "default";
	}

	public void setEquippedSkin(HeroClass heroClass, String skinId) {
		if (heroClass == null) return;
		equippedSkins.put(heroClass.name(), (skinId == null || skinId.isEmpty()) ? "default" : skinId);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(KEY_SCHEMA, SCHEMA_VERSION);
		bundle.put(KEY_SHARDS, soulShards);
		bundle.put(KEY_LIFETIME_SHARDS, lifetimeSoulShards);
		bundle.put(KEY_RUNS, totalRunsCompleted);
		bundle.put(KEY_RELICS, unlockedRelicIds.toArray(new String[0]));
		bundle.put(KEY_BLESSINGS, unlockedBlessingIds.toArray(new String[0]));
		bundle.put(KEY_ACTIVE_BLESSING, activeBlessingId != null ? activeBlessingId : "");
		bundle.put(KEY_ACTIVE_CONTRACTS, activeContractIds.toArray(new String[0]));
		bundle.put(KEY_EQUIPPED_THEME, equippedThemeId != null ? equippedThemeId : "default");
		bundle.put(KEY_EQUIPPED_FRAME, equippedFrameId != null ? equippedFrameId : "none");

		List<String> keys = new ArrayList<>(equippedSkins.keySet());
		Collections.sort(keys);
		String[] vals = new String[keys.size()];
		for (int i = 0; i < keys.size(); i++) {
			vals[i] = equippedSkins.get(keys.get(i));
		}
		bundle.put(KEY_SKIN_KEYS, keys.toArray(new String[0]));
		bundle.put(KEY_SKIN_VALS, vals);

		bundle.put(KEY_ENDLESS_UNLOCKED, endlessUnlocked);
		bundle.put(KEY_ENDLESS_BEST, bestEndlessDepth);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		resetToDefaults();
		if (bundle == null || bundle.isNull()) return;

		soulShards = Math.max(0, bundle.getInt(KEY_SHARDS));
		lifetimeSoulShards = Math.max(soulShards, bundle.getInt(KEY_LIFETIME_SHARDS));
		totalRunsCompleted = Math.max(0, bundle.getInt(KEY_RUNS));

		String[] relics = bundle.getStringArray(KEY_RELICS);
		if (relics != null) {
			for (String r : relics) {
				if (r != null && !r.isEmpty()) unlockedRelicIds.add(r);
			}
		}

		String[] blessings = bundle.getStringArray(KEY_BLESSINGS);
		if (blessings != null) {
			for (String b : blessings) {
				if (b != null && !b.isEmpty()) unlockedBlessingIds.add(b);
			}
		}

		activeBlessingId = bundle.getString(KEY_ACTIVE_BLESSING);
		if (activeBlessingId == null || !unlockedBlessingIds.contains(activeBlessingId)) {
			activeBlessingId = "";
		}

		String[] contracts = bundle.getStringArray(KEY_ACTIVE_CONTRACTS);
		if (contracts != null) {
			for (String c : contracts) {
				if (DarkContract.fromId(c) != null) activeContractIds.add(c);
			}
		}

		String theme = bundle.getString(KEY_EQUIPPED_THEME);
		equippedThemeId = (theme != null && !theme.isEmpty()) ? theme : "default";

		String frame = bundle.getString(KEY_EQUIPPED_FRAME);
		equippedFrameId = (frame != null && !frame.isEmpty()) ? frame : "none";

		String[] skinKeys = bundle.getStringArray(KEY_SKIN_KEYS);
		String[] skinVals = bundle.getStringArray(KEY_SKIN_VALS);
		if (skinKeys != null && skinVals != null) {
			int len = Math.min(skinKeys.length, skinVals.length);
			for (int i = 0; i < len; i++) {
				if (skinKeys[i] != null && skinVals[i] != null) {
					equippedSkins.put(skinKeys[i], skinVals[i]);
				}
			}
		}

		endlessUnlocked = bundle.getBoolean(KEY_ENDLESS_UNLOCKED);
		bestEndlessDepth = Math.max(0, bundle.getInt(KEY_ENDLESS_BEST));
	}

	public void resetToDefaults() {
		soulShards = 0;
		lifetimeSoulShards = 0;
		totalRunsCompleted = 0;
		unlockedRelicIds.clear();
		unlockedBlessingIds.clear();
		activeBlessingId = "";
		activeContractIds.clear();
		equippedThemeId = "default";
		equippedFrameId = "none";
		equippedSkins.clear();
		endlessUnlocked = false;
		bestEndlessDepth = 0;
	}

	public synchronized void saveToDisk() {
		try {
			Bundle bundle = new Bundle();
			storeInBundle(bundle);
			// Write primary and redundant backup to survive sudden process kills
			FileUtils.bundleToFile(PROFILE_FILE, bundle);
			FileUtils.bundleToFile(BACKUP_FILE, bundle);
		} catch (Exception ignored) {
			// Non-fatal in headless tests or read-only environments
		}
	}

	public synchronized boolean loadFromDisk() {
		try {
			if (FileUtils.fileExists(PROFILE_FILE)) {
				Bundle b = FileUtils.bundleFromFile(PROFILE_FILE);
				if (b != null && !b.isNull() && b.getInt(KEY_SCHEMA) > 0) {
					restoreFromBundle(b);
					return true;
				}
			}
		} catch (IOException | RuntimeException ignored) {
			// Fall through to backup recovery
		}

		try {
			if (FileUtils.fileExists(BACKUP_FILE)) {
				Bundle b = FileUtils.bundleFromFile(BACKUP_FILE);
				if (b != null && !b.isNull() && b.getInt(KEY_SCHEMA) > 0) {
					restoreFromBundle(b);
					// Repair primary file from healthy backup
					FileUtils.bundleToFile(PROFILE_FILE, b);
					return true;
				}
			}
		} catch (IOException | RuntimeException ignored) {
			// Fall through to clean defaults
		}

		resetToDefaults();
		return false;
	}
}
