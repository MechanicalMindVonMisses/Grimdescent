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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.audio.Sample;

public class SanctuaryCenser extends ArmorAbility {

	{
		baseChargeUse = 40f;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		int purge = 25 + 5 * hero.pointsInTalent(Talent.PURE_INCENSE);
		Corruption.purge(hero, purge);
		Corruption.grantImmunity(hero, 5 + 3 * hero.pointsInTalent(Talent.LINGERING_GRACE));

		int shield = Math.max(12, hero.HT / 4 + 5 * hero.pointsInTalent(Talent.WARDING_ASH));
		Buff.affect(hero, Barrier.class).incShield(shield);

		int heal = Math.max(5, hero.HT / 8);
		hero.HP = Math.min(hero.HT, hero.HP + heal);
		hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);

		CellEmitter.get(hero.pos).burst(Speck.factory(Speck.LIGHT), 12);
		Sample.INSTANCE.play(Assets.Sounds.CHARMS);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ASCENDED_FORM;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.PURE_INCENSE, Talent.WARDING_ASH, Talent.LINGERING_GRACE, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Sanctuary Censer";
	}

	@Override
	public String shortDesc() {
		return "_Sanctuary Censer:_ Swing consecrated incense to purge Corruption, heal, and raise a protective Barrier.";
	}

	@Override
	public String desc() {
		return "Ignites purifying sanctuary herbs within your shroud, purging 25+ Corruption, granting Clarity Ward, healing vitality, and raising a strong Barrier.";
	}
}
