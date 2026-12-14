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

import java.util.Set;

/**
 * Platform-agnostic billing abstraction mirroring UpdateService and NewsService.
 * Implemented by :services:billing:debugBilling (desktop/debug) and :services:billing:playBilling (Android Play).
 */
public abstract class BillingService {

	public static final int ERROR_OFFLINE = -1;
	public static final int ERROR_UNAVAILABLE = -2;
	public static final int ERROR_USER_CANCELED = 1;
	public static final int ERROR_ALREADY_OWNED = 7;
	public static final int ERROR_ACK_FAILED = -3;

	public interface PurchaseCallback {
		void onSuccess(ProductSku sku);
		void onPending(ProductSku sku);
		void onError(int code, String message);
	}

	public interface EntitlementSyncListener {
		void onEntitlementsSynced(Set<ProductSku> ownedSkus, Set<ProductSku> pendingSkus);
	}

	protected EntitlementSyncListener syncListener;

	public void setEntitlementSyncListener(EntitlementSyncListener listener) {
		this.syncListener = listener;
	}

	public abstract void initialize();

	public abstract void queryProducts(Runnable onLoaded);

	public abstract String getFormattedPrice(ProductSku sku);

	public abstract boolean isOwned(ProductSku sku);

	public abstract boolean isPending(ProductSku sku);

	public abstract boolean isAvailable();

	public abstract void launchPurchase(ProductSku sku, PurchaseCallback cb);

	public abstract void restorePurchases(Runnable onComplete);

	public void shutdown() {
		// Optional override for platform billing clients
	}

	/**
	 * Returns true when entitlement sync callbacks represent an authoritative server response
	 * (e.g. Google Play Billing queryPurchasesAsync OK), allowing refunded SKUs to be cleared.
	 */
	public boolean isAuthoritativeSync() {
		return false;
	}
}
