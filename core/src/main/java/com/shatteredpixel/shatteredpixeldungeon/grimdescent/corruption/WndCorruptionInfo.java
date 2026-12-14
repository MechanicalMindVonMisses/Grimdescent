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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;

public class WndCorruptionInfo extends Window {

	private static final int WIDTH_P = 122;
	private static final int WIDTH_L = 180;

	public WndCorruptionInfo(CorruptionState state) {
		super();
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle title = new IconTitle(Icons.get(Icons.WARNING), state.summaryLine());
		title.color(state.currentTier().color & 0x00FFFFFF);
		title.setRect(0, 0, width, 0);
		add(title);

		RenderedTextBlock body = PixelScene.renderTextBlock(state.detailedDescription(), 6);
		body.maxWidth(width);
		body.setPos(0, title.bottom() + 4);
		add(body);

		resize(width, (int) body.bottom() + 2);
	}
}
