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
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StatueSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * Interactive Dark Altar spawned in dungeon regions: trades +20 Corruption for an eldritch boon.
 */
public class DarkAltar extends NPC {

	public static final int CORRUPTION_COST = 20;
	private boolean used = false;

	{
		spriteClass = DarkAltarSprite.class;
		properties.add(Property.IMMOVABLE);
	}

	@Override
	protected boolean act() {
		// saves from before the removal fix can hold a used, invisible altar: clear it away
		if (used) {
			destroy();
			if (sprite != null) sprite.killAndErase();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage(int dmg, Object src) {
		// Indestructible altar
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
			GLog.i("The Dark Altar stands cold and silent, its pact already sealed.");
			return true;
		}

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene.show(new WndOptions(
						Icons.get(Icons.CHALLENGE_COLOR),
						"Dark Altar",
						"An obsidian plinth weeping black ichor. Whispering its sigil will bind your spirit to the Abyss.\n\n"
								+ "_Cost:_ +" + CORRUPTION_COST + " Corruption\n"
								+ "_Boon:_ Claim an empowered gothic relic or Scroll of Upgrade.",
						"Accept Dark Pact (+20 Corruption)",
						"Step Away"
				) {
					@Override
					protected void onSelect(int index) {
						if (index == 0 && !used) {
							used = true;
							// Bypass Clarity immunity if player explicitly accepts a Dark Pact
							CorruptionState state = Corruption.stateOf(hero);
							int beforeVal = state.getValue();
							if (state.isClarityImmune()) {
								// Dark pacts still add corruption directly
								state.grantClarityImmunity(0);
							}
							Corruption.add(hero, CORRUPTION_COST);
							if (state.getValue() == beforeVal && !state.isAtMaxCorruption()) {
								// If immunity blocked add(), apply manually for explicit pact
								CorruptionState.Tier before = state.currentTier();
								// Force through immunity
								Bundle b = new Bundle();
								state.storeInBundle(b);
								b.put("value", Math.min(100, beforeVal + CORRUPTION_COST));
								state.restoreFromBundle(b);
							}

							Item reward;
							if (Random.Int(3) == 0) {
								reward = new ScrollOfUpgrade();
							} else {
								reward = Generator.random(Random.oneOf(
										Generator.Category.WEAPON,
										Generator.Category.RING,
										Generator.Category.WAND));
								if (reward != null && reward.isUpgradable()) {
									reward.upgrade();
								}
							}
							// qualify with DarkAltar.this: inside this anonymous window, a bare destroy()
							// would close the window instead of removing the altar, leaving an invisible
							// altar blocking the reward tile
							int altarPos = DarkAltar.this.pos;
							if (reward != null) {
								reward.identify();
								Dungeon.level.drop(reward, altarPos).sprite.drop();
							}
							CellEmitter.get(altarPos).burst(ShadowParticle.CURSE, 12);
							Sample.INSTANCE.play(Assets.Sounds.CURSED);
							GLog.w("The Dark Altar answers your oath with forbidden power!");
							DarkAltar.this.destroy();
							if (DarkAltar.this.sprite != null) DarkAltar.this.sprite.killAndErase();
						}
					}
				});
			}
		});
		return true;
	}

	@Override
	public String name() {
		return "Dark Altar";
	}

	@Override
	public String description() {
		return "A carved obsidian altar humming with eldritch resonance. Offer your sanity (+20 Corruption) to draw forth an upgraded boon from the Abyss.";
	}

	private static final String KEY_USED = "altar_used";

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

	public static class DarkAltarSprite extends StatueSprite {
		public DarkAltarSprite() {
			super();
			hardlight(0.85f, 0.2f, 0.35f);
		}
	}
}
