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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme;

import com.shatteredpixel.shatteredpixeldungeon.services.billing.ProductSku;

/**
 * Purchasable and default dark-gothic UI Chrome themes (REQ-002 & REQ-006).
 */
public enum UITheme {

	DEFAULT_GOTHIC(
			"default",
			"Cathedral Stone",
			"interfaces/chrome.png",
			0xFF1A141A,
			0xFFC8A96A,
			null
	),
	BLOODMOON(
			"theme_bloodmoon",
			"Bloodmoon",
			"interfaces/themes/chrome_bloodmoon.png",
			0xFF210B0E,
			0xFFD9383A,
			ProductSku.THEME_BLOODMOON
	),
	OSSUARY(
			"theme_ossuary",
			"Ossuary",
			"interfaces/themes/chrome_ossuary.png",
			0xFF161614,
			0xFFD8D2C0,
			ProductSku.THEME_OSSUARY
	),
	ABYSSAL(
			"theme_abyssal",
			"Abyssal",
			"interfaces/themes/chrome_abyssal.png",
			0xFF0A0D18,
			0xFF7B68EE,
			ProductSku.THEME_ABYSSAL
	);

	public final String id;
	public final String displayName;
	public final String chromeAsset;
	public final int backgroundColor;
	public final int accentColor;
	public final ProductSku requiredSku;

	UITheme(String id, String displayName, String chromeAsset, int backgroundColor, int accentColor, ProductSku requiredSku) {
		this.id = id;
		this.displayName = displayName;
		this.chromeAsset = chromeAsset;
		this.backgroundColor = backgroundColor;
		this.accentColor = accentColor;
		this.requiredSku = requiredSku;
	}

	public static UITheme fromId(String id) {
		if (id == null) return DEFAULT_GOTHIC;
		for (UITheme t : values()) {
			if (t.id.equals(id)) return t;
		}
		return DEFAULT_GOTHIC;
	}
}
