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

import android.app.Activity;

public class BillingImpl {

	private static final PlayBilling billingService = new PlayBilling();

	public static BillingService getBillingService() {
		return billingService;
	}

	public static boolean supportsBilling() {
		return true;
	}

	public static void bindActivity(Object activity) {
		if (activity instanceof Activity) {
			billingService.bindActivity((Activity) activity);
		}
	}
}
