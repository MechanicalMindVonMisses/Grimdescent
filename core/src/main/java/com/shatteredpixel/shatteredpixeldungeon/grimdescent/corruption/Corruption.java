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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/**
 * Hero-attached Buff driving turn-by-turn Corruption ticks, ambient whispers, phantom hallucinations,
 * and Abyss Stalker ambushes at 75+ Corruption.
 */
public class Corruption extends Buff {

	{
		revivePersists = true;
	}

	private static final String[] TAINTED_WHISPERS = {
			"A cold whisper brushes the edge of your mind...",
			"The stonework seems to breathe in the peripheral dark.",
			"Shadows lengthen toward your heels."
	};

	private static final String[] AFFLICTED_WHISPERS = {
			"Phantom silhouettes flicker just beyond your torchlight!",
			"Your pulse hammers with forbidden clarity—the Abyss watches.",
			"Voices in the mortar promise strength for a little more blood."
	};

	public static Corruption attach(Hero hero) {
		if (hero == null) return null;
		Corruption existing = hero.buff(Corruption.class);
		if (existing == null) {
			existing = Buff.affect(hero, Corruption.class);
		}
		return existing;
	}

	public static CorruptionState stateOf(Hero hero) {
		if (hero == null) return new CorruptionState();
		if (hero.corruptionState == null) {
			hero.corruptionState = new CorruptionState();
		}
		return hero.corruptionState;
	}

	public static void add(Hero hero, int delta) {
		if (hero == null || delta == 0) return;
		CorruptionState state = stateOf(hero);
		CorruptionState.Tier before = state.currentTier();
		boolean changed = state.add(delta);
		if (changed) {
			onTierChanged(hero, before, state.currentTier());
		}
		if (Dungeon.level != null && Dungeon.hero == hero) {
			Dungeon.observe();
		}
	}

	public static void purge(Hero hero, int amount) {
		if (hero == null || amount <= 0) return;
		CorruptionState state = stateOf(hero);
		CorruptionState.Tier before = state.currentTier();
		boolean changed = state.purge(amount);
		if (changed) {
			onTierChanged(hero, before, state.currentTier());
		}
		if (Dungeon.level != null && Dungeon.hero == hero) {
			Dungeon.observe();
		}
	}

	public static void grantImmunity(Hero hero, int turns) {
		if (hero == null || turns <= 0) return;
		stateOf(hero).grantClarityImmunity(turns);
	}

	private static void onTierChanged(Hero hero, CorruptionState.Tier before, CorruptionState.Tier after) {
		if (after.ordinal() > before.ordinal()) {
			GLog.n("Your Corruption deepens: " + after.title + " (" + stateOf(hero).getValue() + "/100)!");
			if (Game.scene() instanceof GameScene) {
				Sample.INSTANCE.play(Assets.Sounds.CURSED);
				GameScene.flash(after == CorruptionState.Tier.ABYSS_TOUCHED ? 0x66880022 : 0x44440066);
			}
		} else if (after.ordinal() < before.ordinal()) {
			GLog.p("Your mind clears to " + after.title + " (" + stateOf(hero).getValue() + "/100).");
			if (Game.scene() instanceof GameScene) {
				Sample.INSTANCE.play(Assets.Sounds.CHARMS);
			}
		}
	}

	@Override
	public boolean act() {
		if (target instanceof Hero) {
			Hero hero = (Hero) target;
			CorruptionState state = stateOf(hero);
			state.tickTurn();

			CorruptionState.Tier tier = state.currentTier();
			if (tier == CorruptionState.Tier.TAINTED && Random.Int(45) == 0) {
				GLog.i(Random.element(TAINTED_WHISPERS));
			} else if (tier == CorruptionState.Tier.AFFLICTED && Random.Int(28) == 0) {
				GLog.w(Random.element(AFFLICTED_WHISPERS));
				triggerPhantomCue(hero);
			} else if (tier == CorruptionState.Tier.ABYSS_TOUCHED) {
				if (Random.Int(22) == 0) {
					triggerPhantomCue(hero);
				}
				if (state.canTriggerStalker()) {
					if (spawnAbyssStalker(hero)) {
						state.resetStalkerCooldown();
					}
				}
			}
		}
		spend(TICK);
		return true;
	}

	private void triggerPhantomCue(Hero hero) {
		if (Dungeon.level == null || hero.pos < 0) return;
		int candidate = -1;
		for (int tries = 0; tries < 8; tries++) {
			int offset = PathFinder.NEIGHBOURS8[Random.Int(8)] * Random.IntRange(2, 3);
			int cell = hero.pos + offset;
			if (cell >= 0 && cell < Dungeon.level.length()
					&& Dungeon.level.passable[cell]
					&& Dungeon.level.heroFOV[cell]) {
				candidate = cell;
				break;
			}
		}
		if (candidate != -1) {
			CellEmitter.get(candidate).burst(ShadowParticle.UP, 6);
		}
	}

	private boolean spawnAbyssStalker(Hero hero) {
		if (Dungeon.level == null || Dungeon.depth <= 0) return false;
		// Cap active stalkers on floor to 1 so ambushes stay tense rather than unfair
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs) {
			if (m instanceof AbyssStalker) {
				return false;
			}
		}

		int spawnCell = -1;
		for (int tries = 0; tries < 25; tries++) {
			int cell = Dungeon.level.randomRespawnCell(new AbyssStalker());
			if (cell != -1 && Dungeon.level.distance(hero.pos, cell) >= 4 && Dungeon.level.distance(hero.pos, cell) <= 12) {
				spawnCell = cell;
				break;
			}
		}
		if (spawnCell == -1) return false;

		AbyssStalker stalker = AbyssStalker.createForDepth(Dungeon.depth);
		stalker.pos = spawnCell;
		stalker.state = stalker.HUNTING;
		GameScene.add(stalker);
		CellEmitter.get(spawnCell).burst(ShadowParticle.CURSE, 10);
		Sample.INSTANCE.play(Assets.Sounds.GHOST);
		GLog.n("An Abyss Stalker tears through the veil, drawn to your Corruption!");
		return true;
	}

	@Override
	public int icon() {
		if (target instanceof Hero && stateOf((Hero) target).getValue() > 0) {
			return BuffIndicator.CORRUPT;
		}
		return BuffIndicator.NONE;
	}

	@Override
	public void tintIcon(Image icon) {
		if (target instanceof Hero) {
			CorruptionState.Tier tier = stateOf((Hero) target).currentTier();
			switch (tier) {
				case LUCID:
					icon.hardlight(0.55f, 0.8f, 0.6f);
					break;
				case TAINTED:
					icon.hardlight(0.9f, 0.75f, 0.4f);
					break;
				case AFFLICTED:
					icon.hardlight(0.85f, 0.35f, 0.7f);
					break;
				case ABYSS_TOUCHED:
					icon.hardlight(1.0f, 0.2f, 0.25f);
					break;
			}
		}
	}

	@Override
	public String name() {
		if (target instanceof Hero) {
			return stateOf((Hero) target).summaryLine();
		}
		return "Corruption";
	}

	@Override
	public String desc() {
		if (target instanceof Hero) {
			return stateOf((Hero) target).detailedDescription();
		}
		return "";
	}
}
