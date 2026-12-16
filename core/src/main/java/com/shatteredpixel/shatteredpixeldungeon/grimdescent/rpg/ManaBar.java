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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.audio.Sample;

/**
 * Compact sapphire Mana HUD bar displayed inside StatusPane.
 * Tapping opens WndLevelUp when unspent stat points are available, or WndHero otherwise.
 */
public class ManaBar extends Button {

	private ColorBlock frame;
	private ColorBlock track;
	private ColorBlock fill;
	private BitmapText label;

	private int lastMana;
	private int lastMaxMana;
	private int lastUnspent;
	private boolean lastSurge;

	@Override
	protected void createChildren() {
		super.createChildren();
		lastMana = -1;
		lastMaxMana = -1;
		lastUnspent = -1;
		lastSurge = false;

		frame = new ColorBlock(1, 1, 0xCC0A0E18);
		add(frame);

		track = new ColorBlock(1, 1, 0xFF151E32);
		add(track);

		fill = new ColorBlock(1, 1, 0xFF2E78D6);
		add(fill);

		label = new BitmapText(PixelScene.pixelFont);
		label.scale.set(PixelScene.align(0.5f));
		add(label);
	}

	@Override
	protected void layout() {
		super.layout();
		frame.size(width, height);
		frame.x = x;
		frame.y = y;

		track.size(Math.max(1, width - 2), Math.max(1, height - 2));
		track.x = x + 1;
		track.y = y + 1;

		updateVisuals(true);
	}

	@Override
	public void update() {
		super.update();
		if (Dungeon.hero == null || Dungeon.hero.rpgState == null) return;
		HeroRpgState rpg = Dungeon.hero.rpgState;
		boolean surge = rpg.getManaSurgeTurns() > 0;
		if (rpg.getMana() != lastMana || rpg.getMaxMana() != lastMaxMana
				|| rpg.getUnspentStatPoints() != lastUnspent || surge != lastSurge) {
			updateVisuals(false);
		}
	}

	private void updateVisuals(boolean force) {
		if (Dungeon.hero == null || Dungeon.hero.rpgState == null) return;
		HeroRpgState rpg = Dungeon.hero.rpgState;
		int cur = rpg.getMana();
		int max = rpg.getMaxMana();
		int unspent = rpg.getUnspentStatPoints();
		boolean surge = rpg.getManaSurgeTurns() > 0;
		if (!force && cur == lastMana && max == lastMaxMana && unspent == lastUnspent && surge == lastSurge) {
			return;
		}
		lastMana = cur;
		lastMaxMana = max;
		lastUnspent = unspent;
		lastSurge = surge;

		float innerW = Math.max(1, width - 2);
		float ratio = Math.max(0f, Math.min(1f, cur / (float) Math.max(1, max)));
		fill.x = x + 1;
		fill.y = y + 1;
		fill.size(innerW * ratio, Math.max(1, height - 2));
		fill.color(surge ? 0xFF48C4F0 : 0xFF2E78D6);

		String text = unspent > 0
				? "MP " + cur + "/" + max + " (+" + unspent + "PT)"
				: "MP " + cur + "/" + max;
		label.text(text);
		label.hardlight(unspent > 0 ? 0xFFFF88 : 0xDCEEFF);
		label.measure();
		label.x = x + (width - label.width()) / 2f;
		label.y = y + (height - label.baseLine()) / 2f;
		PixelScene.align(label);
	}

	@Override
	protected void onClick() {
		Sample.INSTANCE.play(Assets.Sounds.CLICK);
		if (Dungeon.hero != null) {
			if (Dungeon.hero.rpgState != null && Dungeon.hero.rpgState.getUnspentStatPoints() > 0) {
				GameScene.show(new WndLevelUp(Dungeon.hero));
			} else {
				GameScene.show(new WndHero());
			}
		}
	}

	public void alpha(float value) {
		frame.alpha(0.8f * value);
		track.alpha(value);
		fill.alpha(value);
		label.alpha(0.95f * value);
	}
}
