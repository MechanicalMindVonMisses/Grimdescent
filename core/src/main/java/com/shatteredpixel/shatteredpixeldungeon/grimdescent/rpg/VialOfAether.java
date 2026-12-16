/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * Consumable mana elixir that restores a large burst of Mana and grants 3 turns of Mana Surge.
 */
public class VialOfAether extends Item {

	public static final String AC_DRINK = "DRINK";

	{
		image = ItemSpriteSheet.POTION_AZURE;
		defaultAction = AC_DRINK;
		stackable = true;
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
		if (AC_DRINK.equals(action) && hero != null && hero.rpgState != null) {
			detach(hero.belongings.backpack);
			int amount = Math.max(18, Math.round(hero.rpgState.getMaxMana() * 0.50f));
			int gained = hero.rpgState.restoreMana(amount);

			Sample.INSTANCE.play(Assets.Sounds.DRINK);
			if (hero.sprite != null) {
				hero.sprite.operate(hero.pos);
				hero.sprite.showStatus(CharSprite.NEUTRAL, "+" + gained + " MP");
				CellEmitter.center(hero.pos).burst(Speck.factory(Speck.STAR), 6);
			}
			GLog.p("Vial of Aether restores " + gained + " Mana and surges Mana regen for 3 turns!");
			hero.busy();
			hero.spend(1f);
			hero.rpgState.grantManaSurge(3);
			hero.next();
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
		return 35 * quantity;
	}

	@Override
	public String name() {
		return "Vial of Aether";
	}

	@Override
	public String desc() {
		return "A shimmering sapphire phial of condensed cathedral aether. Drinking it immediately restores 50% of your Max Mana (minimum 18 MP) and grants 3 turns of Mana Surge (+3 MP/turn).";
	}
}
