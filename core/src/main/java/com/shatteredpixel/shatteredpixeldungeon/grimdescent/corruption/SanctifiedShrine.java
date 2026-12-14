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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

/**
 * Interactive Sanctified Shrine spawned in dungeon regions: purges -30 Corruption for Gold or HP.
 */
public class SanctifiedShrine extends NPC {

	public static final int PURGE_AMOUNT = 30;
	private boolean used = false;

	{
		spriteClass = SanctifiedShrineSprite.class;
		properties.add(Property.IMMOVABLE);
	}

	@Override
	protected boolean act() {
		spend(TICK);
		return true;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage(int dmg, Object src) {
		// Indestructible shrine
	}

	@Override
	public boolean add(Buff buff) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public boolean interact(Char c) {
		if (!(c instanceof Hero)) return true;
		final Hero hero = (Hero) c;
		if (used) {
			GLog.i("The Sanctified Shrine's pale flame has dimmed.");
			return true;
		}

		final int goldCost = 40 + Dungeon.depth * 15;
		final int hpCost = Math.max(4, Math.round(hero.HT * 0.20f));

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene.show(new WndOptions(
						Icons.get(Icons.SHPX),
						"Sanctified Shrine",
						"A silver-bound reliquary burning with pale sanctuary fire. Offer tribute to cleanse -"
								+ PURGE_AMOUNT + " Corruption from your spirit.\n\n"
								+ "Current Corruption: " + Corruption.stateOf(hero).getValue() + "/100",
						"Tithe " + goldCost + " Gold (-" + PURGE_AMOUNT + " Corruption)",
						"Blood Penance (-" + hpCost + " HP, -" + PURGE_AMOUNT + " Corruption)",
						"Leave"
				) {
					@Override
					protected void onSelect(int index) {
						if (used) return;
						if (index == 0) {
							if (Dungeon.gold < goldCost) {
								GLog.w("You do not carry enough gold (" + goldCost + " required).");
								return;
							}
							Dungeon.gold -= goldCost;
							completePurge(hero);
						} else if (index == 1) {
							if (hero.HP <= hpCost) {
								GLog.w("Your body is too frail to survive blood penance.");
								return;
							}
							hero.damage(hpCost, SanctifiedShrine.this);
							if (hero.isAlive()) {
								completePurge(hero);
							}
						}
					}
				});
			}
		});
		return true;
	}

	private void completePurge(Hero hero) {
		used = true;
		Corruption.purge(hero, PURGE_AMOUNT);
		CellEmitter.get(pos).burst(Speck.factory(Speck.LIGHT), 10);
		Sample.INSTANCE.play(Assets.Sounds.CHARMS);
		GLog.p("Pale sanctuary fire washes away -" + PURGE_AMOUNT + " Corruption.");
		destroy();
		sprite.killAndErase();
	}

	@Override
	public String name() {
		return "Sanctified Shrine";
	}

	@Override
	public String description() {
		return "A silver gothic reliquary untouched by the Abyss. Tithe gold or endure blood penance to purge -30 Corruption.";
	}

	private static final String KEY_USED = "shrine_used";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_USED, used);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		used = bundle.getBoolean(KEY_USED);
	}

	public static class SanctifiedShrineSprite extends StatueSprite {
		public SanctifiedShrineSprite() {
			super();
			hardlight(0.85f, 0.9f, 1.0f);
		}
	}
}
