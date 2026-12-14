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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * The Bloodbinder's signature blood-magic grimoire: weave ranged Blood Bolts
 * or transmute Corruption into a Crimson Ward barrier.
 */
public class SanguineGrimoire extends Item {

	public static final String AC_BLOOD_BOLT = "BLOOD BOLT";
	public static final String AC_CRIMSON_WARD = "CRIMSON WARD";

	private static final String KEY_CHARGES = "grimoire_charges";
	private static final String KEY_PARTIAL = "grimoire_partial";

	private int charges = 4;
	private int maxCharges = 4;
	private float partialCharge = 0f;

	{
		image = ItemSpriteSheet.ARTIFACT_SPELLBOOK;
		defaultAction = AC_BLOOD_BOLT;
		usesTargeting = true;
		unique = true;
		bones = false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_BLOOD_BOLT);
		actions.add(AC_CRIMSON_WARD);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_BLOOD_BOLT.equals(action)) return "BLOOD BOLT";
		if (AC_CRIMSON_WARD.equals(action)) return "CRIMSON WARD";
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
		if (AC_BLOOD_BOLT.equals(action)) {
			if (charges <= 0) {
				GLog.w("The Sanguine Grimoire has no blood charges ready.");
				return;
			}
			curUser = hero;
			GameScene.selectCell(boltTargeter);
		} else if (AC_CRIMSON_WARD.equals(action)) {
			if (charges <= 0) {
				GLog.w("The Sanguine Grimoire needs at least 1 charge for Crimson Ward.");
				return;
			}
			charges--;
			int cor = Corruption.stateOf(hero).getValue();
			int purged = Math.min(12, cor);
			Corruption.purge(hero, purged);
			int shield = Math.max(6, hero.HT / 6 + purged / 2);
			Buff.affect(hero, Barrier.class).incShield(shield);
			hero.spend(1f);
			hero.busy();
			hero.sprite.operate(hero.pos);
			Sample.INSTANCE.play(Assets.Sounds.CHARMS);
			GLog.p("Crimson Ward purges -" + purged + " Corruption and shields you for +" + shield + "!");
			updateQuickslot();
		}
	}

	private final CellSelector.Listener boltTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target == null || curUser == null) return;
			Ballistica shot = new Ballistica(curUser.pos, target, Ballistica.MAGIC_BOLT);
			int cell = shot.collisionPos;

			int hpCost = curUser.subClass == HeroSubClass.HEMOMANCER ? 1 : 2;
			if (curUser.HP <= hpCost) {
				GLog.w("You lack enough vitality to cast Blood Bolt!");
				return;
			}

			charges = Math.max(0, charges - 1);
			curUser.HP -= hpCost;
			curUser.sprite.zap(cell);
			curUser.spend(1f);
			curUser.busy();

			Char hit = Actor.findChar(cell);
			if (hit != null && hit != curUser) {
				int corBonus = Corruption.stateOf(curUser).getValue() / 10;
				int dmg = 6 + curUser.lvl * 2 + corBonus;
				if (curUser.subClass == HeroSubClass.HEMOMANCER) {
					dmg = Math.round(dmg * 1.25f);
				}
				hit.damage(dmg, SanguineGrimoire.this);
				Buff.affect(hit, Bleeding.class).set(2 + curUser.lvl / 3);
				int leech = Math.max(2, dmg / 3);
				curUser.HP = Math.min(curUser.HT, curUser.HP + leech);
				curUser.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(leech), FloatingText.HEALING);
			}
			Corruption.add(curUser, 5);
			CellEmitter.get(cell).burst(BloodParticle.BURST, 8);
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
			updateQuickslot();
			curUser.next();
		}

		@Override
		public String prompt() {
			return "Choose a target for Blood Bolt";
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
		return new ItemSprite.Glowing(0xD9383A, 0.8f);
	}

	@Override
	public String name() {
		return "Sanguine Grimoire";
	}

	@Override
	public String desc() {
		return "A leather-bound crimson codex inked with forbidden hematomancy. Spend a charge and a drop of HP to launch a leeching Blood Bolt (+5 Corruption), or weave Crimson Ward to purge -12 Corruption into shielding.";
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
