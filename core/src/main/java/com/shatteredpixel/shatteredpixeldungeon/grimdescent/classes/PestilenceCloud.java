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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.audio.Sample;

public class PestilenceCloud extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	@Override
	public String targetingPrompt() {
		return "Choose a tile to unleash Pestilence Cloud";
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null) return;
		int cell = new Ballistica(hero.pos, target, Ballistica.PROJECTILE).collisionPos;

		armor.charge -= chargeUse(hero);
		armor.updateQuickslot();

		int gas = 320 + 80 * hero.pointsInTalent(Talent.DENSE_MIASMA);
		GameScene.add(Blob.seed(cell, gas, ToxicGas.class));
		if (hero.hasTalent(Talent.ROT_TOUCH)) {
			GameScene.add(Blob.seed(cell, 120 + 40 * hero.pointsInTalent(Talent.ROT_TOUCH), ParalyticGas.class));
		}
		Char ch = Actor.findChar(cell);
		if (ch != null && ch != hero) {
			Buff.affect(ch, Poison.class).set(6 + 2 * hero.pointsInTalent(Talent.PLAGUE_RECALL));
		}
		Corruption.add(hero, 6);
		CellEmitter.get(cell).burst(Speck.factory(Speck.TOXIC), 12);
		Sample.INSTANCE.play(Assets.Sounds.GAS);
		hero.sprite.zap(cell);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.SMOKE_BOMB;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.DENSE_MIASMA, Talent.ROT_TOUCH, Talent.PLAGUE_RECALL, Talent.HEROIC_ENERGY};
	}

	@Override
	public String name() {
		return "Pestilence Cloud";
	}

	@Override
	public String shortDesc() {
		return "_Pestilence Cloud:_ Unleash a dense cloud of toxic and paralytic blight at a targeted location.";
	}

	@Override
	public String desc() {
		return "Channels your Plaguebearer's Shroud to conjure a choking cloud of virulent blight at the target tile (+6 Corruption).";
	}
}
