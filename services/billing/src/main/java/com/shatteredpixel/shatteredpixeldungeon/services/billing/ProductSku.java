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

package com.shatteredpixel.shatteredpixeldungeon.services.billing;

public enum ProductSku {

	SUPPORTER_ACOLYTE(
			"supporter_acolyte",
			"Acolyte Supporter",
			"Support solo gothic development and unlock the Bronze Acolyte portrait frame.",
			"$2.99",
			Category.SUPPORTER
	),
	SUPPORTER_INQUISITOR(
			"supporter_inquisitor",
			"Inquisitor Supporter",
			"Support Grimdescent and unlock the Crimson Inquisitor portrait frame.",
			"$6.99",
			Category.SUPPORTER
	),
	SUPPORTER_ARCHON(
			"supporter_archon",
			"Archon Supporter",
			"Supreme patronage tier unlocking the Obsidian Archon gilded portrait frame.",
			"$14.99",
			Category.SUPPORTER
	),

	THEME_BLOODMOON(
			"theme_bloodmoon",
			"Bloodmoon UI Theme",
			"Deep crimson stone panels and gilded scarlet accents across the interface.",
			"$1.99",
			Category.THEME
	),
	THEME_OSSUARY(
			"theme_ossuary",
			"Ossuary UI Theme",
			"Bleached bone parchment and crypt-slate chrome across all menus and HUD.",
			"$1.99",
			Category.THEME
	),
	THEME_ABYSSAL(
			"theme_abyssal",
			"Abyssal UI Theme",
			"Void-indigo obsidian frames illuminated with eldritch amethyst trim.",
			"$1.99",
			Category.THEME
	),
	THEME_BUNDLE_ALL(
			"theme_bundle_all",
			"All Gothic Themes Bundle",
			"Unlocks Bloodmoon, Ossuary, and Abyssal UI themes together at a discount.",
			"$4.49",
			Category.THEME
	),

	SKINS_CURSED_ORDER(
			"skins_cursed_order",
			"Cursed Order Skin Pack",
			"Unlocks dark gothic Cursed Order alternate skins for core hero classes.",
			"$2.99",
			Category.SKIN
	),

	CLASS_BLOODBINDER(
			"class_bloodbinder",
			"The Bloodbinder Expansion",
			"Unlocks The Bloodbinder hero class, Hemomancer & Reaper subclasses, and 3 armor abilities.",
			"$3.99",
			Category.EXPANSION
	);

	public enum Category {
		EXPANSION("Expansion Class"),
		THEME("Gothic UI Themes"),
		SKIN("Hero Skins"),
		SUPPORTER("Supporter Crests");

		public final String title;

		Category(String title) {
			this.title = title;
		}
	}

	public final String productId;
	public final String displayName;
	public final String description;
	public final String defaultPrice;
	public final Category category;

	ProductSku(String productId, String displayName, String description, String defaultPrice, Category category) {
		this.productId = productId;
		this.displayName = displayName;
		this.description = description;
		this.defaultPrice = defaultPrice;
		this.category = category;
	}

	public static ProductSku fromProductId(String productId) {
		if (productId == null) return null;
		for (ProductSku sku : values()) {
			if (sku.productId.equals(productId)) {
				return sku;
			}
		}
		return null;
	}
}
