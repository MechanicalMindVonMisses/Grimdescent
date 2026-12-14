/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.SanctuaryScene;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.store.StoreScene;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;

/**
 * Compatibility route forwarding to StoreScene when billing is enabled, or SanctuaryScene in Free Edition.
 */
public class SupporterScene extends PixelScene {

	@Override
	public void create() {
		super.create();
		ShatteredPixelDungeon.switchNoFade(Billing.supportsBilling() ? StoreScene.class : SanctuaryScene.class);
	}
}
