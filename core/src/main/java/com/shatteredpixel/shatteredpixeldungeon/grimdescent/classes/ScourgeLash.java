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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class ScourgeLash extends ArmorAbility {

	{
		baseChargeUse = 25f;
	}

	@Override
	public String targetingPrompt() {
		return "Choose an enemy to strike with Scourge Lash";
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null) return;
		int cell = new Ballistica(hero.pos, target, Ballistica.PROJECTILE).collisionPos;
		Char enemy = Actor.findChar(cell);
		if (enemy == null || enemy == hero) {
			GLog.w("There is no enemy at that target.");
			return;
		}

		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		int cor = Corruption.stateOf(hero).getValue();
		int dmg = Math.round((12 + hero.lvl * 2 + cor / 3f) * (1f + 0.15f * hero.pointsInTalent(Talent.RELENTLESS_SCOURGE)));
		enemy.damage(dmg, this);
		Buff.prolong(enemy, Cripple.class, 4f + 2f * hero.pointsInTalent(Talent.WHIP_REACH));
		Buff.affect(enemy, Poison.class).set(5 + 2 * hero.pointsInTalent(Talent.INFECTED_WOUNDS));

		Corruption.add(hero, 5);
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH);
		hero.sprite.attack(cell);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.SHOCKWAVE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.WHIP_REACH, Talent.INFECTED_WOUNDS, Talent.RELENTLESS_SCOURGE, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Scourge Lash";
	}

	@Override
	public String shortDesc() {
		return "_Scourge Lash:_ Whip a distant foe with a corrupted chain, inflicting Poison, Cripple, and heavy scaling damage.";
	}

	@Override
	public String desc() {
		return "Hurls a blazing scourge chain that deals damage scaled by your current Corruption, crippling and poisoning the struck foe (+5 Corruption).";
	}
}
