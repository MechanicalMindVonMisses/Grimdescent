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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.classes;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class PlaguebearerArmor extends ClassArmor {
	{
		image = ItemSpriteSheet.ARMOR_CLERIC;
	}

	@Override
	public String name() {
		return "Plaguebearer's Shroud";
	}

	@Override
	public String desc() {
		return "A wax-sealed gothic mantle stitched with alchemical brass plates, channeling the Plaguebearer's armor arts.";
	}
}
