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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * The Plaguebearer's unique alchemical relic: hurl concentrated blight onto a tile,
 * or distill Corruption into a purifying breath.
 */
public class BlightVial extends Item {

	public static final String AC_CAST = "CAST BLIGHT";
	public static final String AC_PURGE = "DISTILL";

	private static final String KEY_CHARGES = "blight_charges";
	private static final String KEY_PARTIAL = "blight_partial";

	private int charges = 3;
	private int maxCharges = 3;
	private float partialCharge = 0f;

	{
		image = ItemSpriteSheet.POTION_JADE;
		defaultAction = AC_CAST;
		usesTargeting = true;
		unique = true;
		bones = false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_CAST);
		actions.add(AC_PURGE);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_CAST.equals(action)) return "CAST BLIGHT";
		if (AC_PURGE.equals(action)) return "DISTILL";
		return super.actionName(action, hero);
	}

	public void recharge(float amount) {
		if (charges < maxCharges) {
			partialCharge += amount;
			while (partialCharge >= 1f && charges < maxCharges) {
				partialCharge -= 1f;
				charges++;
			}
			updateQuickslot();
		}
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_CAST.equals(action)) {
			if (charges <= 0) {
				GLog.w("Your Blight Vial is empty—slay foes or wait to distill more miasma.");
				return;
			}
			curUser = hero;
			GameScene.selectCell(blightTargeter);
		} else if (AC_PURGE.equals(action)) {
			if (charges <= 0) {
				GLog.w("No blight charges left to distill.");
				return;
			}
			charges--;
			int purgeAmt = hero.subClass == HeroSubClass.MIASMIST ? 18 : 12;
			Corruption.purge(hero, purgeAmt);
			hero.spend(1f);
			hero.busy();
			hero.sprite.operate(hero.pos);
			Sample.INSTANCE.play(Assets.Sounds.CHARMS);
			GLog.p("You distill the vial's tincture, purging -" + purgeAmt + " Corruption.");
			updateQuickslot();
		}
	}

	private final CellSelector.Listener blightTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target == null || curUser == null) return;
			Ballistica shot = new Ballistica(curUser.pos, target, Ballistica.PROJECTILE);
			int cell = shot.collisionPos;

			charges = Math.max(0, charges - 1);
			curUser.sprite.zap(cell);
			curUser.spend(1f);
			curUser.busy();

			int gasAmount = curUser.subClass == HeroSubClass.MIASMIST ? 240 : 160;
			GameScene.add(Blob.seed(cell, gasAmount, ToxicGas.class));
			Char hit = Actor.findChar(cell);
			if (hit != null && hit != curUser) {
				int dmg = 3 + curUser.lvl + Corruption.stateOf(curUser).getValue() / 15;
				hit.damage(dmg, BlightVial.this);
				Buff.affect(hit, Poison.class).set(4 + curUser.lvl / 2);
			}
			Corruption.add(curUser, 4);
			CellEmitter.get(cell).burst(Speck.factory(Speck.TOXIC), 8);
			Sample.INSTANCE.play(Assets.Sounds.SHATTER);
			updateQuickslot();
			curUser.next();
		}

		@Override
		public String prompt() {
			return "Select a tile to release blight";
		}
	};

	@Override
	public String status() {
		return charges + "/" + maxCharges;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0x44AA55, 0.9f);
	}

	@Override
	public String name() {
		return "Blight Vial";
	}

	@Override
	public String desc() {
		return "An apothecary's sealed glass phial. Cast blight at foes to unleash toxic clouds and Poison (+4 Corruption), or distill a charge to purge -12 Corruption.\n\nRecharges passively as you explore and slay enemies.";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_CHARGES, charges);
		bundle.put(KEY_PARTIAL, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = Math.max(0, Math.min(maxCharges, bundle.getInt(KEY_CHARGES)));
		partialCharge = bundle.getFloat(KEY_PARTIAL);
	}
}
