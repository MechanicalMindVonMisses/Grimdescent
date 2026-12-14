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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * The Bloodbinder's signature starter melee weapon: a ritual obsidian blade
 * that inflicts Bleeding and siphons vitality from wounded foes.
 */
public class RitualAthame extends MeleeWeapon {

	{
		image = ItemSpriteSheet.ASSASSINS_BLADE;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;

		tier = 1;
		bones = false;
	}

	@Override
	public int max(int lvl) {
		return 10 + lvl * 2;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		if (attacker instanceof Hero) {
			Hero hero = (Hero) attacker;
			if (defender.buff(Bleeding.class) != null) {
				damage = Math.round(damage * 1.20f);
			}
			float bleedChance = hero.subClass == HeroSubClass.REAPER ? 0.55f : 0.30f;
			if (Random.Float() < bleedChance) {
				Buff.affect(defender, Bleeding.class).set(2 + buffedLvl());
			}
			// Execute bonus if hit kills the enemy
			if (damage >= defender.HP && hero.HP < hero.HT) {
				int heal = Math.max(2, hero.HT / 12);
				hero.HP = Math.min(hero.HT, hero.HP + heal);
				if (hero.sprite != null) {
					hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
				}
				if (hero.subClass == HeroSubClass.REAPER) {
					Corruption.purge(hero, 4);
				}
			}
		}
		return super.proc(attacker, defender, damage);
	}

	@Override
	public String name() {
		return "Ritual Athame";
	}

	@Override
	public String desc() {
		return "A curved crimson-inlaid ritual blade carried by Bloodbinders. Strikes can inflict Bleeding, deal +20% damage to bleeding foes, and siphon health on finishing blows.";
	}
}
