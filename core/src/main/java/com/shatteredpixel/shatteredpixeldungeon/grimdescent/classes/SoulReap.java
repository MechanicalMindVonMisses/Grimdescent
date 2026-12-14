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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class SoulReap extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	@Override
	public String targetingPrompt() {
		return "Choose an enemy to reap";
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null) return;
		int cell = new Ballistica(hero.pos, target, Ballistica.MAGIC_BOLT).collisionPos;
		Char enemy = Actor.findChar(cell);
		if (enemy == null || enemy == hero) {
			GLog.w("Select a living foe to reap.");
			return;
		}

		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		int dmg = 16 + hero.lvl * 2 + 5 * hero.pointsInTalent(Talent.REAPERS_MARK);
		if (enemy.HP <= enemy.HT / 2) {
			dmg = Math.round(dmg * 1.4f);
		}
		enemy.damage(dmg, this);
		if (enemy.isAlive()) {
			Buff.affect(enemy, Bleeding.class).set(6);
		} else {
			int heal = Math.max(10, hero.HT / 3 + 4 * hero.pointsInTalent(Talent.SOUL_HARVEST));
			hero.HP = Math.min(hero.HT, hero.HP + heal);
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
			Corruption.purge(hero, 20);
			if (hero.hasTalent(Talent.DEATHS_MOMENTUM)) {
				Buff.prolong(hero, Haste.class, 2f + 2f * hero.pointsInTalent(Talent.DEATHS_MOMENTUM));
			}
			GLog.p("Soul Reap executes the target—vitality restored and -20 Corruption purged!");
		}

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
		hero.sprite.zap(cell);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.DEATH_MARK;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.REAPERS_MARK, Talent.SOUL_HARVEST, Talent.DEATHS_MOMENTUM, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Soul Reap";
	}

	@Override
	public String shortDesc() {
		return "_Soul Reap:_ Strike a foe with an execution scythe; slaying it heals heavily and purges 20 Corruption.";
	}

	@Override
	public String desc() {
		return "Deals bonus execution damage against enemies below 50% HP. If Soul Reap kills the target, you siphon massive HP and purge 20 Corruption.";
	}
}
