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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

/**
 * Lightweight 60-FPS-safe border vignette that pulses softly with dark-amethyst or crimson light
 * when the hero enters Afflicted (50+) or Abyss-Touched (75+) Corruption tiers.
 */
public class CorruptionVignette extends Group {

	private final ColorBlock top;
	private final ColorBlock bottom;
	private final ColorBlock left;
	private final ColorBlock right;

	private float pulseTime = 0f;

	public CorruptionVignette(int width, int height) {
		super();
		int thickness = Math.max(4, Math.min(width, height) / 28);

		top = new ColorBlock(width, thickness, 0xFF000000);
		top.x = 0;
		top.y = 0;
		add(top);

		bottom = new ColorBlock(width, thickness, 0xFF000000);
		bottom.x = 0;
		bottom.y = height - thickness;
		add(bottom);

		left = new ColorBlock(thickness, height, 0xFF000000);
		left.x = 0;
		left.y = 0;
		add(left);

		right = new ColorBlock(thickness, height, 0xFF000000);
		right.x = width - thickness;
		right.y = 0;
		add(right);

		setAlpha(0f);
	}

	@Override
	public void update() {
		super.update();
		if (Dungeon.hero == null) {
			setAlpha(0f);
			return;
		}
		CorruptionState state = Corruption.stateOf(Dungeon.hero);
		CorruptionState.Tier tier = state.currentTier();

		if (tier == CorruptionState.Tier.LUCID) {
			setAlpha(0f);
			return;
		}

		pulseTime += Game.elapsed * (tier == CorruptionState.Tier.ABYSS_TOUCHED ? 3.2f : 1.6f);
		float pulse = 0.5f + 0.5f * (float) Math.sin(pulseTime);

		int color;
		float baseAlpha;
		if (tier == CorruptionState.Tier.TAINTED) {
			color = 0xFF332211;
			baseAlpha = 0.08f + 0.04f * pulse;
		} else if (tier == CorruptionState.Tier.AFFLICTED) {
			color = 0xFF551144;
			baseAlpha = 0.16f + 0.08f * pulse;
		} else {
			color = 0xFF770815;
			baseAlpha = 0.25f + 0.14f * pulse;
		}

		setColor(color);
		setAlpha(baseAlpha);
	}

	private void setColor(int argb) {
		top.color(argb);
		bottom.color(argb);
		left.color(argb);
		right.color(argb);
	}

	private void setAlpha(float a) {
		top.alpha(a);
		bottom.alpha(a);
		left.alpha(a);
		right.alpha(a);
	}
}
