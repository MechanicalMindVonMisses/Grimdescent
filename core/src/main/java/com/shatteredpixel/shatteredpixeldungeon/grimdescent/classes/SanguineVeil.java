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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class SanguineVeil extends ArmorAbility {

	{
		baseChargeUse = 30f;
	}

	@Override
	public String targetingPrompt() {
		return "Select a visible tile to step through the Sanguine Veil";
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null || Dungeon.level == null) return;
		int maxRange = 4 + hero.pointsInTalent(Talent.MIST_STEP);
		if (!Dungeon.level.heroFOV[target] || Dungeon.level.solid[target] || Actor.findChar(target) != null
				|| Dungeon.level.distance(hero.pos, target) > maxRange) {
			GLog.w("Choose an open visible tile within " + maxRange + " tiles.");
			return;
		}

		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		CellEmitter.get(hero.pos).burst(BloodParticle.BURST, 8);
		ScrollOfTeleportation.appear(hero, target);
		CellEmitter.get(target).burst(BloodParticle.BURST, 8);

		float invisTurns = 3f + 2f * hero.pointsInTalent(Talent.CRIMSON_AMBUSHER);
		Buff.affect(hero, Invisibility.class, invisTurns);
		if (hero.hasTalent(Talent.SHADOW_CLOT)) {
			Buff.affect(hero, Barrier.class).incShield(6 * hero.pointsInTalent(Talent.SHADOW_CLOT));
		}

		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		Dungeon.observe();
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.SHADOW_CLONE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.MIST_STEP, Talent.SHADOW_CLOT, Talent.CRIMSON_AMBUSHER, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Sanguine Veil";
	}

	@Override
	public String shortDesc() {
		return "_Sanguine Veil:_ Dissolve into crimson mist, blinking to a nearby tile with brief Invisibility.";
	}

	@Override
	public String desc() {
		return "Transforms your vestments into a shroud of crimson mist, blinking instantly across the battlefield and granting brief Invisibility.";
	}
}
