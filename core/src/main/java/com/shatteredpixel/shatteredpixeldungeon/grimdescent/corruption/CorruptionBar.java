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
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.audio.Sample;

/**
 * Compact, colorblind-friendly HUD bar displaying Corruption (0-100) and Tier title.
 * Tapping opens WndCorruptionInfo with full tier breakdowns.
 */
public class CorruptionBar extends Button {

	private ColorBlock frame;
	private ColorBlock track;
	private ColorBlock fill;
	private BitmapText label;

	private int lastValue = -1;
	private boolean lastImmune = false;

	@Override
	protected void createChildren() {
		super.createChildren();

		frame = new ColorBlock(1, 1, 0xCC0D0A10);
		add(frame);

		track = new ColorBlock(1, 1, 0xFF231926);
		add(track);

		fill = new ColorBlock(1, 1, 0xFF7A9E7E);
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

		updateBarVisuals(true);
	}

	@Override
	public void update() {
		super.update();
		if (Dungeon.hero == null) return;
		CorruptionState state = Corruption.stateOf(Dungeon.hero);
		if (state.getValue() != lastValue || state.isClarityImmune() != lastImmune) {
			updateBarVisuals(false);
		}
	}

	private void updateBarVisuals(boolean force) {
		if (Dungeon.hero == null) return;
		CorruptionState state = Corruption.stateOf(Dungeon.hero);
		int val = state.getValue();
		boolean immune = state.isClarityImmune();
		if (!force && val == lastValue && immune == lastImmune) return;

		lastValue = val;
		lastImmune = immune;

		CorruptionState.Tier tier = state.currentTier();
		float innerW = Math.max(1, width - 2);
		float fillW = innerW * (val / 100f);

		fill.x = x + 1;
		fill.y = y + 1;
		fill.size(Math.max(0, fillW), Math.max(1, height - 2));
		fill.color(immune ? 0xFF55AADD : tier.color);

		String text = immune
				? "COR " + val + " [WARD]"
				: "COR " + val + " " + tier.title.toUpperCase();
		label.text(text);
		label.measure();
		label.x = x + (width - label.width()) / 2f;
		label.y = y + (height - label.baseLine()) / 2f;
		PixelScene.align(label);
	}

	@Override
	protected void onClick() {
		Sample.INSTANCE.play(Assets.Sounds.CLICK);
		if (Dungeon.hero != null) {
			GameScene.show(new WndCorruptionInfo(Corruption.stateOf(Dungeon.hero)));
		}
	}

	public void alpha(float value) {
		frame.alpha(0.8f * value);
		track.alpha(value);
		fill.alpha(value);
		label.alpha(0.9f * value);
	}
}
