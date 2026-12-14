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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.audio.Sample;

public class CrimsonNova extends ArmorAbility {

	{
		baseChargeUse = 40f;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		int range = 4 + hero.pointsInTalent(Talent.NOVA_RADIUS);
		int baseDmg = 10 + hero.lvl * 2 + 4 * hero.pointsInTalent(Talent.BLOOD_ECHO);
		int totalHeal = 0;

		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m.isAlive() && m.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.heroFOV[m.pos]
						&& Dungeon.level.distance(hero.pos, m.pos) <= range) {
					m.damage(baseDmg, this);
					Buff.affect(m, Bleeding.class).set(4 + hero.pointsInTalent(Talent.BLOOD_ECHO));
					CellEmitter.get(m.pos).burst(BloodParticle.BURST, 8);
					totalHeal += Math.max(2, baseDmg / (4 - Math.min(2, hero.pointsInTalent(Talent.VAMPIRIC_SURGE))));
				}
			}
		}

		if (totalHeal > 0) {
			hero.HP = Math.min(hero.HT, hero.HP + totalHeal);
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(totalHeal), FloatingText.HEALING);
		}
		Corruption.add(hero, 8);
		Sample.INSTANCE.play(Assets.Sounds.BLAST);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ELEMENTAL_BLAST;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.NOVA_RADIUS, Talent.VAMPIRIC_SURGE, Talent.BLOOD_ECHO, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Crimson Nova";
	}

	@Override
	public String shortDesc() {
		return "_Crimson Nova:_ Detonate a shockwave of blood magic that bleeds nearby foes and heals you for each target struck.";
	}

	@Override
	public String desc() {
		return "Unleashes a radial burst of crimson magic, damaging and bleeding all enemies within range while siphoning their vitality (+8 Corruption).";
	}
}
