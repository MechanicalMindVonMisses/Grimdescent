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

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic in-memory mock BillingService for :desktop development, Android debug builds, and JUnit tests.
 */
public class DebugBilling extends BillingService {

	private final Set<ProductSku> owned = EnumSet.noneOf(ProductSku.class);
	private final Set<ProductSku> pending = EnumSet.noneOf(ProductSku.class);
	private final Set<ProductSku> acknowledged = EnumSet.noneOf(ProductSku.class);
	private final Map<ProductSku, String> prices = new HashMap<>();

	private boolean initialized = false;
	private boolean offline = false;
	private boolean simulatePending = false;

	public DebugBilling() {
		for (ProductSku sku : ProductSku.values()) {
			prices.put(sku, sku.defaultPrice);
		}
	}

	@Override
	public void initialize() {
		initialized = true;
		notifySync();
	}

	@Override
	public void queryProducts(Runnable onLoaded) {
		for (ProductSku sku : ProductSku.values()) {
			prices.put(sku, sku.defaultPrice);
		}
		if (onLoaded != null) {
			onLoaded.run();
		}
	}

	@Override
	public String getFormattedPrice(ProductSku sku) {
		if (sku == null) return "";
		String price = prices.get(sku);
		return price != null ? price : sku.defaultPrice;
	}

	@Override
	public boolean isOwned(ProductSku sku) {
		if (sku == null) return false;
		if (owned.contains(sku)) return true;
		if (owned.contains(ProductSku.THEME_BUNDLE_ALL)
				&& (sku == ProductSku.THEME_BLOODMOON
				|| sku == ProductSku.THEME_OSSUARY
				|| sku == ProductSku.THEME_ABYSSAL)) {
			return true;
		}
		return false;
	}

	@Override
	public boolean isPending(ProductSku sku) {
		return sku != null && pending.contains(sku);
	}

	@Override
	public boolean isAvailable() {
		return initialized && !offline;
	}

	@Override
	public void launchPurchase(ProductSku sku, PurchaseCallback cb) {
		if (sku == null) {
			if (cb != null) cb.onError(ERROR_UNAVAILABLE, "Invalid product SKU.");
			return;
		}
		if (offline) {
			if (cb != null) cb.onError(ERROR_OFFLINE, "No connection to Google Play. Please reconnect and try again.");
			return;
		}
		if (isOwned(sku)) {
			if (cb != null) cb.onSuccess(sku);
			return;
		}
		if (simulatePending) {
			pending.add(sku);
			notifySync();
			if (cb != null) cb.onPending(sku);
			return;
		}
		completePurchaseInternal(sku);
		if (cb != null) cb.onSuccess(sku);
	}

	@Override
	public void restorePurchases(Runnable onComplete) {
		if (!offline) {
			notifySync();
		}
		if (onComplete != null) {
			onComplete.run();
		}
	}

	// Helpers for deterministic QA & unit testing
	public void setOffline(boolean offline) {
		this.offline = offline;
	}

	public void setSimulatePending(boolean simulatePending) {
		this.simulatePending = simulatePending;
	}

	public void completePendingPurchase(ProductSku sku, PurchaseCallback cb) {
		if (sku != null && pending.remove(sku)) {
			completePurchaseInternal(sku);
			if (cb != null) cb.onSuccess(sku);
		}
	}

	public boolean isAcknowledged(ProductSku sku) {
		return sku != null && acknowledged.contains(sku);
	}

	public void seedOwned(ProductSku sku) {
		if (sku != null) {
			completePurchaseInternal(sku);
		}
	}

	public void resetAll() {
		owned.clear();
		pending.clear();
		acknowledged.clear();
		notifySync();
	}

	private void completePurchaseInternal(ProductSku sku) {
		pending.remove(sku);
		acknowledged.add(sku);
		owned.add(sku);
		if (sku == ProductSku.THEME_BUNDLE_ALL) {
			owned.add(ProductSku.THEME_BLOODMOON);
			owned.add(ProductSku.THEME_OSSUARY);
			owned.add(ProductSku.THEME_ABYSSAL);
		}
		notifySync();
	}

	private void notifySync() {
		if (syncListener != null) {
			syncListener.onEntitlementsSynced(
					Collections.unmodifiableSet(EnumSet.copyOf(owned)),
					Collections.unmodifiableSet(EnumSet.copyOf(pending))
			);
		}
	}
}
