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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * Consumable gothic tonic that purges 35 Corruption and grants 15 turns of Corruption immunity.
 */
public class TonicOfClarity extends Item {

	public static final String AC_DRINK = "DRINK";
	public static final int PURGE_AMOUNT = 35;
	public static final int IMMUNITY_TURNS = 15;

	{
		image = ItemSpriteSheet.EXOTIC_AZURE;
		stackable = true;
		defaultAction = AC_DRINK;
		bones = true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_DRINK);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_DRINK.equals(action)) return "DRINK";
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_DRINK.equals(action)) {
			detach(hero.belongings.backpack);
			hero.spend(1f);
			hero.busy();
			hero.sprite.operate(hero.pos);

			Corruption.purge(hero, PURGE_AMOUNT);
			Corruption.grantImmunity(hero, IMMUNITY_TURNS);

			hero.sprite.emitter().start(Speck.factory(Speck.LIGHT), 0.15f, 8);
			Sample.INSTANCE.play(Assets.Sounds.DRINK);
			Sample.INSTANCE.play(Assets.Sounds.CHARMS);
			GLog.p("You drink the Tonic of Clarity: -%d Corruption and %d turns of Clarity Ward!",
					PURGE_AMOUNT, IMMUNITY_TURNS);
		}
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
		return 45 * quantity;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0x88CCFF, 0.8f);
	}

	@Override
	public String name() {
		return "Tonic of Clarity";
	}

	@Override
	public String desc() {
		return "A distilled silver-ash draught brewed by the Sanctuary apothecaries. Drinking it immediately purges "
				+ PURGE_AMOUNT + " Corruption and shields your mind from Corruption gain for "
				+ IMMUNITY_TURNS + " turns.";
	}
}
