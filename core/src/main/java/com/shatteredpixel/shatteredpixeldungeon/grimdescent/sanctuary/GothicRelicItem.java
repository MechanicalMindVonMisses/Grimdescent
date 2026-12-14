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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * In-dungeon usable gothic relic unlocked via The Sanctuary's Relic Archive.
 * Each relic holds 3 charges and refreshes on boss victories or deep descent.
 */
public class GothicRelicItem extends Item {

	public static final String AC_EVOKE = "EVOKE";
	private static final String KEY_RELIC = "relic_id";
	private static final String KEY_CHARGES = "relic_charges";

	private GothicRelic relicType = GothicRelic.PLAGUE_CENSER;
	private int charges = 3;

	{
		image = ItemSpriteSheet.ARTIFACT_CHALICE1;
		defaultAction = AC_EVOKE;
		unique = false;
		bones = true;
	}

	public GothicRelicItem() {
		this(GothicRelic.PLAGUE_CENSER);
	}

	public GothicRelicItem(GothicRelic relicType) {
		this.relicType = relicType != null ? relicType : GothicRelic.PLAGUE_CENSER;
		this.image = spriteForRelic(this.relicType);
	}

	private static int spriteForRelic(GothicRelic r) {
		switch (r) {
			case PLAGUE_CENSER: return ItemSpriteSheet.ARTIFACT_CHALICE1;
			case BONE_CHALICE: return ItemSpriteSheet.ARTIFACT_CHALICE2;
			case ASHEN_LANTERN: return ItemSpriteSheet.TORCH;
			case THORNED_ROSARY: return ItemSpriteSheet.ARTIFACT_ROSE1;
			case CRIMSON_SIGNET: return ItemSpriteSheet.RING_RUBY;
			case VELLUM_CODEX: return ItemSpriteSheet.ARTIFACT_SPELLBOOK;
			case WEEPING_IDOL: return ItemSpriteSheet.AMULET;
			case ABYSSAL_BELL: default: return ItemSpriteSheet.ARTIFACT_HORN1;
		}
	}

	public GothicRelic getRelicType() {
		return relicType;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (charges > 0) actions.add(AC_EVOKE);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_EVOKE.equals(action)) return "EVOKE";
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_EVOKE.equals(action)) {
			if (charges <= 0) {
				GLog.w("This gothic relic has spent all of its resonance.");
				return;
			}
			charges--;
			hero.spend(1f);
			hero.busy();
			hero.sprite.operate(hero.pos);
			evokeEffect(hero);
			if (charges <= 0) {
				detach(hero.belongings.backpack);
				GLog.i("The " + name() + " crumbles into ash after its final evocation.");
			}
		}
	}

	private void evokeEffect(Hero hero) {
		switch (relicType) {
			case PLAGUE_CENSER:
				GameScene.add(Blob.seed(hero.pos, 260, ToxicGas.class));
				Corruption.add(hero, 8);
				Sample.INSTANCE.play(Assets.Sounds.GAS);
				GLog.w("The Plague Censer billows with emerald miasma!");
				break;
			case BONE_CHALICE: {
				int curCor = Corruption.stateOf(hero).getValue();
				int purged = Math.min(15, curCor);
				Corruption.purge(hero, purged);
				int heal = Math.max(8, Math.round(hero.HT * 0.25f) + purged);
				hero.HP = Math.min(hero.HT, hero.HP + heal);
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
				Sample.INSTANCE.play(Assets.Sounds.DRINK);
				GLog.p("The Bone Chalice distills Corruption into +%d HP!", heal);
				break;
			}
			case ASHEN_LANTERN:
				Buff.prolong(hero, Light.class, 60f);
				Corruption.grantImmunity(hero, 10);
				CellEmitter.get(hero.pos).burst(Speck.factory(Speck.LIGHT), 8);
				Sample.INSTANCE.play(Assets.Sounds.CHARMS);
				GLog.p("The Ashen Lantern parts the dark and wards your mind for 10 turns.");
				break;
			case THORNED_ROSARY: {
				int shield = Math.max(10, hero.HT / 3);
				Buff.affect(hero, Barrier.class).incShield(shield);
				Corruption.add(hero, 10);
				CellEmitter.get(hero.pos).burst(ShadowParticle.CURSE, 8);
				Sample.INSTANCE.play(Assets.Sounds.CURSED);
				GLog.w("Thorns of shadow coil around you (+%d Barrier)!", shield);
				break;
			}
			case CRIMSON_SIGNET: {
				int drained = 0;
				if (Dungeon.level != null) {
					for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
						if (m.isAlive() && Dungeon.level.heroFOV[m.pos] && m.alignment == Mob.Alignment.ENEMY) {
							int dmg = Math.max(4, Dungeon.depth * 2);
							m.damage(dmg, this);
							drained += Math.max(2, dmg / 2);
						}
					}
				}
				if (drained > 0) {
					hero.HP = Math.min(hero.HT, hero.HP + drained);
					hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(drained), FloatingText.HEALING);
				}
				Corruption.add(hero, 6);
				Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC);
				GLog.p("The Crimson Signet siphons %d vitality from visible foes!", drained);
				break;
			}
			case VELLUM_CODEX:
				Buff.affect(hero, Recharging.class, 20f);
				Buff.affect(hero, ArtifactRecharge.class).set(15f);
				Corruption.add(hero, 10);
				Sample.INSTANCE.play(Assets.Sounds.READ);
				GLog.p("Forbidden glyphs surge through your wands and artifacts!");
				break;
			case WEEPING_IDOL:
				Corruption.purge(hero, 25);
				Sample.INSTANCE.play(Assets.Sounds.CHARMS);
				GLog.p("The Weeping Idol absorbs -25 Corruption.");
				break;
			case ABYSSAL_BELL:
				if (Dungeon.level != null) {
					for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
						if (m.isAlive() && Dungeon.level.heroFOV[m.pos] && m.alignment == Mob.Alignment.ENEMY) {
							Buff.prolong(m, Weakness.class, 12f);
						}
					}
				}
				Dungeon.gold += 35 + Dungeon.depth * 10;
				Corruption.add(hero, 12);
				Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
				GLog.w("The Abyssal Bell tolls—foes falter and cursed coin manifests!");
				break;
		}
	}

	@Override
	public String status() {
		return charges + "/3";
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
	public int value() {
		return 55;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0xC8A96A, 1.0f);
	}

	@Override
	public String name() {
		return relicType.title;
	}

	@Override
	public String desc() {
		return relicType.desc + "\n\n_Charges remaining:_ " + charges + "/3";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_RELIC, relicType.id);
		bundle.put(KEY_CHARGES, charges);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		GothicRelic parsed = GothicRelic.fromId(bundle.getString(KEY_RELIC));
		relicType = parsed != null ? parsed : GothicRelic.PLAGUE_CENSER;
		charges = Math.max(1, bundle.getInt(KEY_CHARGES));
		image = spriteForRelic(relicType);
	}
}
