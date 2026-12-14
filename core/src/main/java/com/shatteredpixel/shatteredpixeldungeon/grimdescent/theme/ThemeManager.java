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

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.SanctuaryProfile;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.ProductSku;

/**
 * Runtime theme, hero skin, and supporter portrait frame resolver.
 */
public class ThemeManager {

	public static boolean isThemeUnlocked(UITheme theme) {
		if (theme == null || theme.requiredSku == null || !Billing.supportsBilling()) return true;
		return Billing.isOwned(theme.requiredSku) || Billing.isOwned(ProductSku.THEME_BUNDLE_ALL);
	}

	public static UITheme activeTheme() {
		String id = SanctuaryProfile.get().equippedThemeId;
		UITheme candidate = UITheme.fromId(id);
		if (isThemeUnlocked(candidate)) {
			return candidate;
		}
		return UITheme.DEFAULT_GOTHIC;
	}

	public static boolean equipTheme(UITheme theme) {
		if (theme == null || !isThemeUnlocked(theme)) return false;
		SanctuaryProfile profile = SanctuaryProfile.get();
		profile.equippedThemeId = theme.id;
		profile.saveToDisk();
		return true;
	}

	/**
	 * Resolves the active NinePatch chrome asset path, safely falling back to default chrome.png if missing.
	 */
	public static String activeChromeAsset() {
		UITheme theme = activeTheme();
		if (theme != UITheme.DEFAULT_GOTHIC) {
			try {
				if (Gdx.files != null && Gdx.files.internal(theme.chromeAsset).exists()) {
					return theme.chromeAsset;
				}
			} catch (Exception ignored) {
				// Fallback safely in headless tests
			}
		}
		return Assets.Interfaces.CHROME;
	}

	public static boolean isCursedOrderSkinOwned() {
		return !Billing.supportsBilling() || Billing.isOwned(ProductSku.SKINS_CURSED_ORDER);
	}

	public static int activeSupporterFrameColor() {
		String frame = SanctuaryProfile.get().equippedFrameId;
		boolean freeMode = !Billing.supportsBilling();
		if ("supporter_archon".equals(frame) && (freeMode || Billing.isOwned(ProductSku.SUPPORTER_ARCHON))) {
			return 0xFF9E7BFF;
		}
		if ("supporter_inquisitor".equals(frame) && (freeMode || Billing.isOwned(ProductSku.SUPPORTER_INQUISITOR))) {
			return 0xFFD9383A;
		}
		if ("supporter_acolyte".equals(frame) && (freeMode || Billing.isOwned(ProductSku.SUPPORTER_ACOLYTE))) {
			return 0xFFC8A96A;
		}
		return 0x00000000;
	}
}
