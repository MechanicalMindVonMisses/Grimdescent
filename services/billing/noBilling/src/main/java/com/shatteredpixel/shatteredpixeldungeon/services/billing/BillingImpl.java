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

/**
 * Zero-monetization Free Edition billing adapter.
 * Includes no Google Play Billing SDK and adds no com.android.vending.BILLING permission.
 * Swap back to :services:billing:playBilling in android/build.gradle when enabling real-money IAPs later.
 */
public class BillingImpl {

	public static BillingService getBillingService() {
		return null;
	}

	public static boolean supportsBilling() {
		return false;
	}

	public static void bindActivity(Object activity) {
		// No-op in Free Edition (billing disabled)
	}
}
