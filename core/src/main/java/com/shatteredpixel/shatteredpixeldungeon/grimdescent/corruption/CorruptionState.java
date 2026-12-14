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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption;

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/**
 * Pure, unit-testable data model for Grimdescent's 0-100 Corruption & Sanity system.
 * Serialized inside Hero's save Bundle under "corruption".
 */
public class CorruptionState implements Bundlable {

	public static final int SCHEMA_VERSION = 1;
	public static final int MIN_VALUE = 0;
	public static final int MAX_VALUE = 100;
	public static final int DEFAULT_STALKER_COOLDOWN = 45;

	public enum Tier {
		LUCID(0, 24, "Lucid", 1.00f, 1.00f, 0.00f, 0, 0xFF7A9E7E),
		TAINTED(25, 49, "Tainted", 1.12f, 1.00f, 0.00f, 1, 0xFFC8A96A),
		AFFLICTED(50, 74, "Afflicted", 1.25f, 1.12f, 0.10f, 1, 0xFFB84A8E),
		ABYSS_TOUCHED(75, 100, "Abyss-Touched", 1.40f, 1.25f, 0.18f, 2, 0xFFD9383A);

		public final int min;
		public final int max;
		public final String title;
		public final float outgoingDamageMult;
		public final float incomingDamageMult;
		public final float lifeLeechChance;
		public final int visionPenalty;
		public final int color;

		Tier(int min, int max, String title, float outgoingDamageMult, float incomingDamageMult,
		     float lifeLeechChance, int visionPenalty, int color) {
			this.min = min;
			this.max = max;
			this.title = title;
			this.outgoingDamageMult = outgoingDamageMult;
			this.incomingDamageMult = incomingDamageMult;
			this.lifeLeechChance = lifeLeechChance;
			this.visionPenalty = visionPenalty;
			this.color = color;
		}

		public static Tier forValue(int value) {
			int clamped = Math.max(MIN_VALUE, Math.min(MAX_VALUE, value));
			if (clamped >= 75) return ABYSS_TOUCHED;
			if (clamped >= 50) return AFFLICTED;
			if (clamped >= 25) return TAINTED;
			return LUCID;
		}
	}

	private static final String KEY_SCHEMA = "schemaVersion";
	private static final String KEY_VALUE = "value";
	private static final String KEY_IMMUNITY = "clarityImmunityTurns";
	private static final String KEY_HIGH_TURNS = "highCorruptionTurns";
	private static final String KEY_STALKER_CD = "stalkerCooldown";

	private int value = 0;
	private int clarityImmunityTurns = 0;
	private int highCorruptionTurns = 0;
	private int stalkerCooldown = DEFAULT_STALKER_COOLDOWN;

	public CorruptionState() {
	}

	public CorruptionState(int initialValue) {
		this.value = clamp(initialValue);
	}

	public int getValue() {
		return value;
	}

	public int getClarityImmunityTurns() {
		return clarityImmunityTurns;
	}

	public int getHighCorruptionTurns() {
		return highCorruptionTurns;
	}

	public int getStalkerCooldown() {
		return stalkerCooldown;
	}

	public boolean isClarityImmune() {
		return clarityImmunityTurns > 0;
	}

	/**
	 * Adds corruption (or subtracts if delta < 0). Positive additions are blocked while Clarity Immunity is active.
	 * Returns true if the Corruption Tier changed.
	 */
	public boolean add(int delta) {
		if (delta == 0) return false;
		if (delta > 0 && clarityImmunityTurns > 0) {
			return false;
		}
		Tier before = currentTier();
		value = clamp(value + delta);
		return currentTier() != before;
	}

	/**
	 * Purges corruption by a positive amount, clamped to 0.
	 * Returns true if the Corruption Tier changed.
	 */
	public boolean purge(int amount) {
		if (amount <= 0) return false;
		Tier before = currentTier();
		value = clamp(value - amount);
		return currentTier() != before;
	}

	public void grantClarityImmunity(int turns) {
		if (turns > 0) {
			clarityImmunityTurns = Math.max(clarityImmunityTurns, turns);
		}
	}

	public void reset(int startingValue) {
		value = clamp(startingValue);
		clarityImmunityTurns = 0;
		highCorruptionTurns = 0;
		stalkerCooldown = DEFAULT_STALKER_COOLDOWN;
	}

	public void tickTurn() {
		if (clarityImmunityTurns > 0) {
			clarityImmunityTurns--;
		}
		if (value >= 50) {
			highCorruptionTurns++;
		}
		if (currentTier() == Tier.ABYSS_TOUCHED && stalkerCooldown > 0) {
			stalkerCooldown--;
		}
	}

	public boolean canTriggerStalker() {
		return currentTier() == Tier.ABYSS_TOUCHED && stalkerCooldown <= 0;
	}

	public void resetStalkerCooldown() {
		stalkerCooldown = DEFAULT_STALKER_COOLDOWN;
	}

	public Tier currentTier() {
		return Tier.forValue(value);
	}

	public float outgoingDamageMultiplier() {
		return currentTier().outgoingDamageMult;
	}

	public float incomingDamageMultiplier() {
		return currentTier().incomingDamageMult;
	}

	public float lifeLeechChance() {
		return currentTier().lifeLeechChance;
	}

	public int visionPenalty() {
		return currentTier().visionPenalty;
	}

	public boolean isAtMaxCorruption() {
		return value >= MAX_VALUE;
	}

	public String summaryLine() {
		return "Corruption: " + value + "/" + MAX_VALUE + " — " + currentTier().title;
	}

	public String detailedDescription() {
		Tier t = currentTier();
		StringBuilder sb = new StringBuilder();
		sb.append("_").append(summaryLine()).append("_\n");
		if (clarityImmunityTurns > 0) {
			sb.append("Clarity Ward active: ").append(clarityImmunityTurns).append(" turns of Corruption immunity.\n");
		}
		sb.append("\n_Current Effects (").append(t.title).append("):_\n");
		int outPct = Math.round((t.outgoingDamageMult - 1f) * 100f);
		int inPct = Math.round((t.incomingDamageMult - 1f) * 100f);
		int leechPct = Math.round(t.lifeLeechChance * 100f);
		if (outPct > 0) sb.append("_-_ +").append(outPct).append("% melee & eldritch damage\n");
		else sb.append("_-_ Baseline combat damage\n");
		if (leechPct > 0) sb.append("_-_ ").append(leechPct).append("% life-leech proc on hits\n");
		if (inPct > 0) sb.append("_-_ +").append(inPct).append("% incoming damage taken\n");
		if (t.visionPenalty > 0) sb.append("_-_ Vision radius reduced by ").append(t.visionPenalty).append(" tile(s)\n");
		if (t == Tier.AFFLICTED) sb.append("_-_ Phantom hallucinations haunt the periphery\n");
		if (t == Tier.ABYSS_TOUCHED) sb.append("_-_ Abyss Stalkers periodically hunt you\n");

		sb.append("\n_Corruption Tiers:_\n")
				.append("_-_ 0-24 Lucid: Steady mind, standard vision\n")
				.append("_-_ 25-49 Tainted: +12% dmg, -1 vision\n")
				.append("_-_ 50-74 Afflicted: +25% dmg, 10% leech, +12% dmg taken, -1 vision\n")
				.append("_-_ 75-100 Abyss-Touched: +40% dmg, 18% leech, +25% dmg taken, -2 vision, Stalkers");
		return sb.toString();
	}

	private static int clamp(int v) {
		return Math.max(MIN_VALUE, Math.min(MAX_VALUE, v));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put(KEY_SCHEMA, SCHEMA_VERSION);
		bundle.put(KEY_VALUE, value);
		bundle.put(KEY_IMMUNITY, clarityImmunityTurns);
		bundle.put(KEY_HIGH_TURNS, highCorruptionTurns);
		bundle.put(KEY_STALKER_CD, stalkerCooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		if (bundle == null || bundle.isNull()) {
			reset(0);
			return;
		}
		value = clamp(bundle.getInt(KEY_VALUE));
		clarityImmunityTurns = Math.max(0, bundle.getInt(KEY_IMMUNITY));
		highCorruptionTurns = Math.max(0, bundle.getInt(KEY_HIGH_TURNS));
		stalkerCooldown = bundle.contains(KEY_STALKER_CD)
				? Math.max(0, bundle.getInt(KEY_STALKER_CD))
				: DEFAULT_STALKER_COOLDOWN;
	}
}
