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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WraithSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * Eldritch ambush predator spawned when the hero lingers at Abyss-Touched (75+ Corruption).
 */
public class AbyssStalker extends Mob {

	private int level = 1;

	{
		spriteClass = AbyssStalkerSprite.class;
		flying = true;
		EXP = 5;
		maxLvl = 30;
		properties.add(Property.UNDEAD);
		properties.add(Property.DEMONIC);
	}

	public static AbyssStalker createForDepth(int depth) {
		AbyssStalker stalker = new AbyssStalker();
		stalker.adjustStats(Math.max(1, depth));
		return stalker;
	}

	public void adjustStats(int depth) {
		this.level = depth;
		HT = HP = 14 + depth * 5;
		defenseSkill = 6 + depth * 2;
		EXP = 4 + depth / 2;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(2 + level, 5 + level * 2);
	}

	@Override
	public int attackSkill(Char target) {
		return 10 + level * 2;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange(0, 1 + level / 2);
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (enemy instanceof Hero) {
			Corruption.add((Hero) enemy, 6);
		}
		return damage;
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		if (Dungeon.level != null) {
			if (Random.Int(3) == 0) {
				Dungeon.level.drop(new TonicOfClarity(), pos).sprite.drop();
			} else {
				Dungeon.level.drop(new Gold(20 + level * 8), pos).sprite.drop();
			}
		}
	}

	@Override
	public String name() {
		return "Abyss Stalker";
	}

	@Override
	public String description() {
		return "A spectral predator manifested from fractured sanity. Drawn to Abyss-Touched minds, its claws deepen Corruption with every strike—yet slaying it can yield a Tonic of Clarity.";
	}

	private static final String KEY_LEVEL = "stalker_level";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_LEVEL, level);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		level = Math.max(1, bundle.getInt(KEY_LEVEL));
		defenseSkill = 6 + level * 2;
	}

	public static class AbyssStalkerSprite extends WraithSprite {
		public AbyssStalkerSprite() {
			super();
			hardlight(0.95f, 0.25f, 0.55f);
		}
	}
}
