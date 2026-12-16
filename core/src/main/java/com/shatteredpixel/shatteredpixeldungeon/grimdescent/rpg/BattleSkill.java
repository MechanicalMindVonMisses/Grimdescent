/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 24 unique class-specific active battle skills (3 per HeroClass across all 8 classes).
 * Each skill depletes Mana, enters a turn-based Cooldown, and scales with Hero Level,
 * Arcana, Haste, and equipped Item Affixes.
 */
public enum BattleSkill {

	// ---- OATHBREAKER (WARRIOR) ----
	SHIELD_BASH(HeroClass.WARRIOR, 0, "Shield Bash", "BSH", 8, 3, 2,
			TargetMode.ENEMY_TARGET, 0xCC7A38, ItemSpriteSheet.ROUND_SHIELD,
			"Slam a nearby enemy for heavy impact damage, briefly stunning them and granting a protective Barrier."),
	WAR_CRY(HeroClass.WARRIOR, 1, "War Cry", "CRY", 10, 5, 3,
			TargetMode.SELF_BUFF, 0xD4A838, ItemSpriteSheet.SCROLL_BERKANAN,
			"Unleash a dread war cry granting Bless and Barrier while weakening enemies within 3 tiles."),
	EXECUTION_CLEAVE(HeroClass.WARRIOR, 2, "Execution Cleave", "CLV", 14, 6, 2,
			TargetMode.AOE_AROUND_HERO, 0xC83838, ItemSpriteSheet.GREATAXE,
			"Sweep all enemies within 2 tiles for massive steel damage (+50% vs wounded foes below half HP)."),

	// ---- OCCULTIST (MAGE) ----
	ARCANE_BOLT(HeroClass.MAGE, 0, "Arcane Bolt", "BLT", 8, 2, 6,
			TargetMode.ENEMY_TARGET, 0x5888E8, ItemSpriteSheet.WAND_MAGIC_MISSILE,
			"Fire a focused eldritch bolt at the nearest visible enemy in sight for reliable arcane damage."),
	FROST_NOVA(HeroClass.MAGE, 1, "Frost Nova", "FRZ", 12, 5, 3,
			TargetMode.AOE_AROUND_HERO, 0x4EC4E8, ItemSpriteSheet.WAND_FROST,
			"Detonate freezing rime around you, chilling and damaging all visible foes within 3 tiles."),
	ABYSSAL_METEOR(HeroClass.MAGE, 2, "Abyssal Meteor", "MTR", 16, 7, 6,
			TargetMode.ENEMY_TARGET, 0xE05828, ItemSpriteSheet.BOMB,
			"Call down eldritch fire on a visible enemy and adjacent tiles for devastating scorch damage and Burning."),

	// ---- NIGHTSTALKER (ROGUE) ----
	SHADOW_STRIKE(HeroClass.ROGUE, 0, "Shadow Strike", "SHD", 8, 3, 4,
			TargetMode.ENEMY_TARGET, 0x7A4EC4, ItemSpriteSheet.ASSASSINS_BLADE,
			"Lash out with lethal shadow steel at an enemy up to 4 tiles away, inflicting deep Bleeding."),
	SMOKE_VEIL(HeroClass.ROGUE, 1, "Smoke Veil", "VEL", 10, 5, 0,
			TargetMode.SELF_BUFF, 0x5E687A, ItemSpriteSheet.ARTIFACT_CLOAK,
			"Vanish into gothic mist, gaining 4 turns of Invisibility and 3 turns of Haste."),
	FAN_OF_BLADES(HeroClass.ROGUE, 2, "Fan of Blades", "FAN", 14, 6, 4,
			TargetMode.AOE_AROUND_HERO, 0x9C54B8, ItemSpriteSheet.THROWING_KNIFE,
			"Hurl blackened knives at all visible enemies within 4 tiles, damaging and Crippling them."),

	// ---- WICKED WARDEN (HUNTRESS) ----
	PIERCING_SHOT(HeroClass.HUNTRESS, 0, "Piercing Shot", "PRC", 8, 2, 7,
			TargetMode.ENEMY_TARGET, 0x4EA858, ItemSpriteSheet.SPIRIT_BOW,
			"Loose a spirit-forged arrow that never misses, piercing a visible enemy from afar."),
	BRIAR_SNARE(HeroClass.HUNTRESS, 1, "Briar Snare", "SNR", 10, 5, 5,
			TargetMode.ENEMY_TARGET, 0x3A8E48, ItemSpriteSheet.WAND_REGROWTH,
			"Bind a visible foe in thorny roots for 4 turns, dealing damage and inflicting Poison."),
	VOLLEY_OF_THORNS(HeroClass.HUNTRESS, 2, "Volley of Thorns", "VLY", 15, 6, 5,
			TargetMode.AOE_AROUND_HERO, 0x62B848, ItemSpriteSheet.WAND_LIGHTNING,
			"Rain spectral thorns across every visible enemy within 5 tiles."),

	// ---- GRAVE DUELIST (DUELIST) ----
	RIPOSTE_LUNGE(HeroClass.DUELIST, 0, "Riposte Lunge", "RNG", 8, 3, 2,
			TargetMode.ENEMY_TARGET, 0xC45888, ItemSpriteSheet.RAPIER,
			"Execute a precision thrust at a nearby enemy while raising a defensive Barrier."),
	BLADE_DANCE(HeroClass.DUELIST, 1, "Blade Dance", "DNC", 11, 5, 0,
			TargetMode.SELF_BUFF, 0xD87A9A, ItemSpriteSheet.SCIMITAR,
			"Enter a razor focus granting 4 turns of Haste and 5 turns of Bless."),
	CRIMSON_TEMPEST(HeroClass.DUELIST, 2, "Crimson Tempest", "TMP", 15, 6, 2,
			TargetMode.AOE_AROUND_HERO, 0xD0385A, ItemSpriteSheet.LONGSWORD,
			"Whirl steel in a deadly arc, striking and Bleeding all enemies within 2 tiles."),

	// ---- INQUISITOR (CLERIC) ----
	SACRED_SMITE(HeroClass.CLERIC, 0, "Sacred Smite", "SMT", 8, 2, 6,
			TargetMode.ENEMY_TARGET, 0xE0C448, ItemSpriteSheet.CUDGEL,
			"Call radiant judgment upon a visible enemy (+40% bonus damage vs Undead & Demonic foes)."),
	SANCTUARY_WARD(HeroClass.CLERIC, 1, "Sanctuary Ward", "WRD", 12, 5, 0,
			TargetMode.SELF_BUFF, 0xE8D868, ItemSpriteSheet.ARTIFACT_TOME,
			"Invoke sanctuary light to heal HP, raise a Barrier, and purge -6 Corruption."),
	RADIANT_NOVA(HeroClass.CLERIC, 2, "Radiant Nova", "NVA", 16, 7, 4,
			TargetMode.AOE_AROUND_HERO, 0xF0C840, ItemSpriteSheet.WAND_PRISMATIC_LIGHT,
			"Unleash blinding cathedral light that sears and Blinds all visible foes within 4 tiles."),

	// ---- PLAGUEBEARER ----
	NOXIOUS_BURST(HeroClass.PLAGUEBEARER, 0, "Noxious Burst", "BRS", 8, 3, 5,
			TargetMode.ENEMY_TARGET, 0x3AB868, ItemSpriteSheet.POTION_JADE,
			"Splatter caustic blight on a visible enemy, dealing venom damage and inflicting heavy Poison (+2 Corruption)."),
	MIASMA_SHROUD(HeroClass.PLAGUEBEARER, 1, "Miasma Shroud", "SHR", 11, 5, 0,
			TargetMode.SELF_BUFF, 0x389A78, ItemSpriteSheet.POTION_CHARCOAL,
			"Distill apothecary vapors into Barrier and Haste while purging -8 Corruption."),
	PANDEMIC_WAVE(HeroClass.PLAGUEBEARER, 2, "Pandemic Wave", "WAV", 15, 6, 4,
			TargetMode.AOE_AROUND_HERO, 0x2EA048, ItemSpriteSheet.FLAIL,
			"Sweep a virulent plague wave across all visible foes within 4 tiles, damaging and Poisoning them (+4 Corruption)."),

	// ---- BLOODBINDER ----
	CRIMSON_SLASH(HeroClass.BLOODBINDER, 0, "Crimson Slash", "SLH", 8, 2, 4,
			TargetMode.ENEMY_TARGET, 0xD82838, ItemSpriteSheet.DAGGER,
			"Reap a visible foe within 4 tiles with crimson steel, leeching 30% of damage dealt as HP (+3 Corruption)."),
	SANGUINE_PACT(HeroClass.BLOODBINDER, 1, "Sanguine Pact", "PCT", 11, 5, 0,
			TargetMode.SELF_BUFF, 0xB82858, ItemSpriteSheet.ARTIFACT_CHALICE1,
			"Weave blood-runes into a sturdy Barrier and Bless while calming -6 Corruption."),
	HEMOCLYSM(HeroClass.BLOODBINDER, 2, "Hemoclysm", "HEM", 16, 7, 4,
			TargetMode.AOE_AROUND_HERO, 0xE81C30, ItemSpriteSheet.EXOTIC_CRIMSON,
			"Erupt jagged blood spikes beneath all visible enemies within 4 tiles for heavy damage and Bleeding (+5 Corruption).");

	public enum TargetMode {
		ENEMY_TARGET,
		SELF_BUFF,
		AOE_AROUND_HERO
	}

	public final HeroClass heroClass;
	public final int slotIndex;
	public final String title;
	public final String shortTag;
	public final int manaCost;
	public final int baseCooldown;
	public final int range;
	public final TargetMode targetMode;
	public final int accentColor;
	public final int iconSprite;
	public final String description;

	BattleSkill(HeroClass heroClass, int slotIndex, String title, String shortTag,
				int manaCost, int baseCooldown, int range, TargetMode targetMode,
				int accentColor, int iconSprite, String description) {
		this.heroClass = heroClass;
		this.slotIndex = slotIndex;
		this.title = title;
		this.shortTag = shortTag;
		this.manaCost = manaCost;
		this.baseCooldown = baseCooldown;
		this.range = range;
		this.targetMode = targetMode;
		this.accentColor = accentColor;
		this.iconSprite = iconSprite;
		this.description = description;
	}

	public static BattleSkill[] skillsFor(HeroClass cls) {
		BattleSkill[] out = new BattleSkill[HeroRpgState.SKILL_SLOTS];
		HeroClass resolved = cls != null ? cls : HeroClass.WARRIOR;
		for (BattleSkill s : values()) {
			if (s.heroClass == resolved && s.slotIndex >= 0 && s.slotIndex < out.length) {
				out[s.slotIndex] = s;
			}
		}
		return out;
	}

	public static BattleSkill skillForSlot(HeroClass cls, int slotIndex) {
		BattleSkill[] list = skillsFor(cls);
		if (slotIndex < 0 || slotIndex >= list.length) return null;
		return list[slotIndex];
	}

	public boolean canCast(Hero hero) {
		if (hero == null || !hero.isAlive() || hero.rpgState == null) return false;
		return hero.rpgState.canSpendMana(manaCost) && !hero.rpgState.isOnCooldown(slotIndex);
	}

	public String tooltipInfo(Hero hero) {
		int lvl = hero != null ? hero.lvl : 1;
		int rank = hero != null && hero.rpgState != null ? hero.rpgState.getSkillRank(lvl) : 1;
		int effCd = hero != null && hero.rpgState != null ? hero.rpgState.effectiveCooldown(hero, baseCooldown) : baseCooldown;
		int remCd = hero != null && hero.rpgState != null ? hero.rpgState.getCooldown(slotIndex) : 0;
		int pwrPct = hero != null && hero.rpgState != null ? Math.round(hero.rpgState.skillPowerMultiplier(hero) * 100f) : 100;

		StringBuilder sb = new StringBuilder();
		sb.append("_Rank ").append(rank).append("_  |  _Mana:_ ").append(manaCost)
				.append(" MP  |  _Cooldown:_ ").append(effCd).append("t");
		if (remCd > 0) {
			sb.append(" (").append(remCd).append("t left)");
		}
		sb.append("\n_Skill Power:_ ").append(pwrPct).append("%");
		if (range > 0) {
			sb.append("  |  _Range:_ ").append(range).append(" tiles");
		}
		sb.append("\n\n").append(description);
		return sb.toString();
	}

	/** "1 foe" / "3 foes", for the AoE skill log lines. */
	static String foes(int count) {
		return count + (count == 1 ? " foe" : " foes");
	}

	/**
	 * Attempts to cast this skill in battle. Validates mana, cooldown, and target availability
	 * BEFORE consuming resources so the player never wastes Mana or Cooldown on an empty cast.
	 */
	public boolean cast(Hero hero) {
		if (hero == null || !hero.isAlive() || !hero.ready || hero.rpgState == null) {
			return false;
		}
		HeroRpgState rpg = hero.rpgState;
		if (rpg.isOnCooldown(slotIndex)) {
			GLog.w(title + " is cooling down (" + rpg.getCooldown(slotIndex) + "t left).");
			return false;
		}
		if (!rpg.canSpendMana(manaCost)) {
			GLog.w("Not enough Mana for " + title + " (need " + manaCost + " MP).");
			return false;
		}

		Mob singleTarget = null;
		ArrayList<Mob> aoeTargets = null;

		if (targetMode == TargetMode.ENEMY_TARGET) {
			singleTarget = findBestEnemyTarget(hero, range);
			if (singleTarget == null) {
				if (!findEnemiesInRange(hero, range).isEmpty()) {
					GLog.w("No clear line of fire for " + title + ". Step around the obstacle.");
				} else {
					GLog.w("No enemy within " + range + " tiles for " + title + ".");
				}
				return false;
			}
		} else if (targetMode == TargetMode.AOE_AROUND_HERO) {
			aoeTargets = findEnemiesInRange(hero, range);
			if (aoeTargets.isEmpty()) {
				GLog.w("No enemy within " + range + " tiles for " + title + ".");
				return false;
			}
		}

		// Commit Mana now that cast is valid; start this skill's cooldown after spend(1f)
		// so the cast turn ticks other cooldowns without immediately decrementing this skill's own CD.
		rpg.spendMana(manaCost);
		int cd = rpg.effectiveCooldown(hero, baseCooldown);

		float power = rpg.skillPowerMultiplier(hero);
		int lvl = hero.lvl;
		boolean crit = Random.Float() < rpg.critChance(hero);
		float critMult = crit ? 1.5f : 1f;

		// Offensive skills reveal the caster, just like melee attacks and wand zaps
		if (targetMode != TargetMode.SELF_BUFF) {
			Invisibility.dispel(hero);
		}

		applyEffect(hero, singleTarget, aoeTargets, lvl, power, crit, critMult);

		hero.busy();
		hero.spend(1f);
		rpg.startCooldown(slotIndex, cd);
		hero.next();
		return true;
	}

	private void applyEffect(Hero hero, Mob target, ArrayList<Mob> aoeTargets,
							 int lvl, float power, boolean crit, float critMult) {
		if (hero.sprite != null) {
			if (target != null) {
				hero.sprite.zap(target.pos);
			} else {
				hero.sprite.operate(hero.pos);
			}
		}

		switch (this) {
			case SHIELD_BASH: {
				int dmg = scaleDamage(6 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				if (target.isAlive()) Buff.prolong(target, Paralysis.class, 2f);
				grantBarrier(hero, Math.round((5 + lvl * 2) * power));
				playImpact(target.pos, Assets.Sounds.HIT_CRUSH, Speck.STAR);
				GLog.p("Shield Bash slams " + target.name() + " for " + dmg + "!");
				break;
			}
			case WAR_CRY: {
				Buff.prolong(hero, Bless.class, 5f);
				grantBarrier(hero, Math.round((6 + lvl * 2) * power));
				for (Mob m : findEnemiesInRange(hero, range)) {
					Buff.prolong(m, Weakness.class, 5f);
				}
				playSelfBurst(hero, Assets.Sounds.CHALLENGE, Speck.SCREAM);
				GLog.p("War Cry empowers you and weakens nearby foes!");
				break;
			}
			case EXECUTION_CLEAVE: {
				int hits = 0;
				for (Mob m : aoeTargets) {
					float execBonus = (m.HP * 2 <= m.HT) ? 1.5f : 1f;
					int dmg = scaleDamage(8 + lvl * 3, power * critMult * execBonus);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.sprite != null) CellEmitter.center(m.pos).burst(BloodParticle.BURST, 5);
					hits++;
				}
				Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH);
				GLog.p("Execution Cleave carves through " + foes(hits) + "!");
				break;
			}
			case ARCANE_BOLT: {
				int dmg = scaleDamage(7 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				playImpact(target.pos, Assets.Sounds.ZAP, Speck.STAR);
				GLog.p("Arcane Bolt strikes " + target.name() + " for " + dmg + "!");
				break;
			}
			case FROST_NOVA: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(5 + lvl * 2, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.prolong(m, Chill.class, 5f);
					CellEmitter.center(m.pos).burst(SnowParticle.FACTORY, 6);
				}
				Sample.INSTANCE.play(Assets.Sounds.SHATTER);
				GLog.p("Frost Nova freezes " + foes(aoeTargets.size()) + "!");
				break;
			}
			case ABYSSAL_METEOR: {
				int mainDmg = scaleDamage(11 + lvl * 4, power * critMult);
				dealSkillDamage(hero, target, mainDmg, crit);
				if (target.isAlive()) Buff.affect(target, Burning.class).reignite(target, 4f);
				CellEmitter.center(target.pos).burst(FlameParticle.FACTORY, 10);
				// Splash damage to enemies adjacent to target
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (m != target && m.isAlive() && m.alignment == Char.Alignment.ENEMY
							&& Dungeon.level.distance(m.pos, target.pos) <= 1) {
						int splash = Math.max(2, Math.round(mainDmg * 0.6f));
						dealSkillDamage(hero, m, splash, false);
						if (m.isAlive()) Buff.affect(m, Burning.class).reignite(m, 3f);
						CellEmitter.center(m.pos).burst(FlameParticle.FACTORY, 5);
					}
				}
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				GLog.p("Abyssal Meteor scorches " + target.name() + " for " + mainDmg + "!");
				break;
			}
			case SHADOW_STRIKE: {
				int dmg = scaleDamage(7 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				if (target.isAlive()) Buff.affect(target, Bleeding.class).set(Math.max(3, 2 + lvl));
				CellEmitter.center(target.pos).burst(ShadowParticle.UP, 7);
				Sample.INSTANCE.play(Assets.Sounds.HIT_STAB);
				GLog.p("Shadow Strike pierces " + target.name() + " for " + dmg + "!");
				break;
			}
			case SMOKE_VEIL: {
				Buff.prolong(hero, Invisibility.class, 4f);
				Buff.prolong(hero, Haste.class, 3f);
				CellEmitter.center(hero.pos).burst(Speck.factory(Speck.WOOL), 8);
				Sample.INSTANCE.play(Assets.Sounds.PUFF);
				GLog.p("Smoke Veil conceals you in shadows!");
				break;
			}
			case FAN_OF_BLADES: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(6 + lvl * 2, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.prolong(m, Cripple.class, 4f);
					CellEmitter.center(m.pos).burst(ShadowParticle.CURSE, 4);
				}
				Sample.INSTANCE.play(Assets.Sounds.MISS);
				GLog.p("Fan of Blades slices " + foes(aoeTargets.size()) + "!");
				break;
			}
			case PIERCING_SHOT: {
				int dmg = scaleDamage(7 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				playImpact(target.pos, Assets.Sounds.HIT_ARROW, Speck.STAR);
				GLog.p("Piercing Shot impales " + target.name() + " for " + dmg + "!");
				break;
			}
			case BRIAR_SNARE: {
				int dmg = scaleDamage(5 + lvl * 2, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				if (target.isAlive()) {
					Buff.prolong(target, Roots.class, 4f);
					Buff.affect(target, Poison.class).set(3 + lvl);
				}
				playImpact(target.pos, Assets.Sounds.PLANT, Speck.TOXIC);
				GLog.p("Briar Snare traps and poisons " + target.name() + "!");
				break;
			}
			case VOLLEY_OF_THORNS: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(7 + lvl * 2, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					CellEmitter.center(m.pos).burst(Speck.factory(Speck.STAR), 4);
				}
				Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW);
				GLog.p("Volley of Thorns rains down on " + foes(aoeTargets.size()) + "!");
				break;
			}
			case RIPOSTE_LUNGE: {
				int dmg = scaleDamage(7 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				grantBarrier(hero, Math.round((5 + lvl) * power));
				playImpact(target.pos, Assets.Sounds.HIT_STAB, Speck.STAR);
				GLog.p("Riposte Lunge strikes " + target.name() + " for " + dmg + "!");
				break;
			}
			case BLADE_DANCE: {
				Buff.prolong(hero, Haste.class, 4f);
				Buff.prolong(hero, Bless.class, 5f);
				playSelfBurst(hero, Assets.Sounds.CHARGEUP, Speck.LIGHT);
				GLog.p("Blade Dance sharpens your speed and precision!");
				break;
			}
			case CRIMSON_TEMPEST: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(8 + lvl * 3, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.affect(m, Bleeding.class).set(Math.max(3, 2 + lvl));
					CellEmitter.center(m.pos).burst(BloodParticle.BURST, 5);
				}
				Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH);
				GLog.p("Crimson Tempest tears through " + foes(aoeTargets.size()) + "!");
				break;
			}
			case SACRED_SMITE: {
				boolean unholy = Char.hasProp(target, Char.Property.UNDEAD) || Char.hasProp(target, Char.Property.DEMONIC);
				int dmg = scaleDamage(7 + lvl * 3, power * critMult * (unholy ? 1.4f : 1f));
				dealSkillDamage(hero, target, dmg, crit);
				playImpact(target.pos, Assets.Sounds.RAY, Speck.LIGHT);
				GLog.p("Sacred Smite sears " + target.name() + " for " + dmg + "!");
				break;
			}
			case SANCTUARY_WARD: {
				int heal = Math.round((6 + lvl * 2) * power * hero.rpgState.healingMultiplier());
				healHero(hero, heal);
				grantBarrier(hero, Math.round((5 + lvl) * power));
				Corruption.purge(hero, 6);
				playSelfBurst(hero, Assets.Sounds.READ, Speck.HEALING);
				GLog.p("Sanctuary Ward restores " + heal + " HP and purges Corruption!");
				break;
			}
			case RADIANT_NOVA: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(8 + lvl * 3, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.prolong(m, Blindness.class, 4f);
					CellEmitter.center(m.pos).burst(Speck.factory(Speck.LIGHT), 6);
				}
				Sample.INSTANCE.play(Assets.Sounds.RAY);
				GLog.p("Radiant Nova blinds and sears " + foes(aoeTargets.size()) + "!");
				break;
			}
			case NOXIOUS_BURST: {
				int dmg = scaleDamage(6 + lvl * 2, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				if (target.isAlive()) Buff.affect(target, Poison.class).set(4 + lvl);
				Corruption.add(hero, 2);
				playImpact(target.pos, Assets.Sounds.GAS, Speck.TOXIC);
				GLog.p("Noxious Burst corrodes " + target.name() + " for " + dmg + "!");
				break;
			}
			case MIASMA_SHROUD: {
				grantBarrier(hero, Math.round((6 + lvl * 2) * power));
				Buff.prolong(hero, Haste.class, 3f);
				Corruption.purge(hero, 8);
				playSelfBurst(hero, Assets.Sounds.PUFF, Speck.HEALING);
				GLog.p("Miasma Shroud shields you and distills -8 Corruption!");
				break;
			}
			case PANDEMIC_WAVE: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(7 + lvl * 3, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.affect(m, Poison.class).set(4 + lvl);
					CellEmitter.center(m.pos).burst(Speck.factory(Speck.TOXIC), 6);
				}
				Corruption.add(hero, 4);
				Sample.INSTANCE.play(Assets.Sounds.GAS);
				GLog.p("Pandemic Wave infects " + foes(aoeTargets.size()) + "!");
				break;
			}
			case CRIMSON_SLASH: {
				int dmg = scaleDamage(7 + lvl * 3, power * critMult);
				dealSkillDamage(hero, target, dmg, crit);
				int leech = Math.max(1, Math.round(dmg * 0.30f * hero.rpgState.healingMultiplier()));
				healHero(hero, leech);
				Corruption.add(hero, 3);
				CellEmitter.center(target.pos).burst(BloodParticle.BURST, 7);
				Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH);
				GLog.p("Crimson Slash deals " + dmg + " and leeches " + leech + " HP!");
				break;
			}
			case SANGUINE_PACT: {
				grantBarrier(hero, Math.round((8 + lvl * 2) * power));
				Buff.prolong(hero, Bless.class, 5f);
				Corruption.purge(hero, 6);
				playSelfBurst(hero, Assets.Sounds.CURSED, Speck.LIGHT);
				GLog.p("Sanguine Pact fortifies you with crimson shielding!");
				break;
			}
			case HEMOCLYSM: {
				for (Mob m : aoeTargets) {
					int dmg = scaleDamage(9 + lvl * 3, power * critMult);
					dealSkillDamage(hero, m, dmg, crit);
					if (m.isAlive()) Buff.affect(m, Bleeding.class).set(Math.max(4, 3 + lvl));
					CellEmitter.center(m.pos).burst(BloodParticle.BURST, 8);
				}
				Corruption.add(hero, 5);
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				GLog.p("Hemoclysm erupts beneath " + foes(aoeTargets.size()) + "!");
				break;
			}
		}
	}

	private static int scaleDamage(int base, float mult) {
		int min = Math.max(1, Math.round(base * 0.85f * mult));
		int max = Math.max(min, Math.round(base * 1.15f * mult));
		return Random.NormalIntRange(min, max);
	}

	private static void dealSkillDamage(Hero hero, Mob enemy, int damage, boolean crit) {
		if (enemy == null || !enemy.isAlive()) return;
		if (hero.corruptionState != null) {
			float cMult = hero.corruptionState.outgoingDamageMultiplier();
			if (cMult > 1f) damage = Math.round(damage * cMult);
		}
		enemy.damage(damage, hero);
		if (crit && enemy.sprite != null) {
			enemy.sprite.showStatus(CharSprite.WARNING, "CRIT!");
		}
		if (!enemy.isAlive() && hero.rpgState != null) {
			hero.rpgState.onEnemyKilled();
		}
	}

	private static void healHero(Hero hero, int amount) {
		if (amount <= 0 || hero.HP >= hero.HT) return;
		int gained = Math.min(hero.HT - hero.HP, amount);
		hero.HP += gained;
		if (gained > 0 && hero.sprite != null) {
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(gained), FloatingText.HEALING);
		}
	}

	private static void grantBarrier(Hero hero, int shieldAmt) {
		if (shieldAmt <= 0) return;
		Buff.affect(hero, Barrier.class).incShield(shieldAmt);
		if (hero.sprite != null) {
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shieldAmt), FloatingText.SHIELDING);
		}
	}

	private static void playImpact(int cell, String sound, int speckType) {
		Sample.INSTANCE.play(sound);
		CellEmitter.center(cell).burst(Speck.factory(speckType), 6);
	}

	private static void playSelfBurst(Hero hero, String sound, int speckType) {
		Sample.INSTANCE.play(sound);
		CellEmitter.center(hero.pos).burst(Speck.factory(speckType), 8);
	}

	public static Mob findBestEnemyTarget(Hero hero, int maxRange) {
		if (hero == null || Dungeon.level == null) return null;
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : hero.getVisibleEnemies()) {
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			int d = Dungeon.level.distance(hero.pos, m.pos);
			if (d > maxRange) continue;
			if (d > 1) {
				Ballistica ray = new Ballistica(hero.pos, m.pos, Ballistica.PROJECTILE);
				if (ray.collisionPos != m.pos) continue;
			}
			if (best == null || d < bestDist) {
				best = m;
				bestDist = d;
			}
		}
		return best;
	}

	public static ArrayList<Mob> findEnemiesInRange(Hero hero, int maxRange) {
		ArrayList<Mob> list = new ArrayList<>();
		if (hero == null || Dungeon.level == null) return list;
		for (Mob m : hero.getVisibleEnemies()) {
			if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY
					&& Dungeon.level.distance(hero.pos, m.pos) <= maxRange) {
				list.add(m);
			}
		}
		return list;
	}
}
