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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * The Plaguebearer's signature starter melee weapon: swings a fuming iron censer
 * that inflicts Poison and scales with Corruption.
 */
public class CenserFlail extends MeleeWeapon {

	{
		image = ItemSpriteSheet.FLAIL;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.9f;

		tier = 1;
		bones = false;
	}

	@Override
	public int max(int lvl) {
		return 11 + lvl * 2;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		if (attacker instanceof Hero) {
			Hero hero = (Hero) attacker;
			int corVal = Corruption.stateOf(hero).getValue();
			float poisonChance = 0.35f + (corVal / 250f);
			if (Random.Float() < poisonChance) {
				Buff.affect(defender, Poison.class).set(3 + buffedLvl() + corVal / 30);
			}
			if (hero.subClass == HeroSubClass.FLAGELLANT) {
				damage += Math.round(damage * 0.15f);
			}
		}
		return super.proc(attacker, defender, damage);
	}

	@Override
	public String name() {
		return "Censer Flail";
	}

	@Override
	public String desc() {
		return "A blackened iron censer hung from linked penitent chains. Its heavy strikes can inflict Poison, growing more virulent as your Corruption rises.";
	}
}
