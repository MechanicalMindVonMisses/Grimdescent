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
import java.util.Set;

/**
 * Static core facade for Grimdescent billing & entitlements, mirroring Updates.java and News.java.
 * Combines live Google Play Billing (or DebugBilling) with offline-safe HMAC EntitlementCache.
 */
public class Billing {

	public static BillingService service;
	private static EntitlementCache cache = new EntitlementCache();
	private static final Set<ProductSku> pendingSkus = Collections.synchronizedSet(EnumSet.noneOf(ProductSku.class));
	private static volatile boolean hasAuthoritativeSync = false;
	private static volatile boolean cacheNeedsDiskSave = false;

	public static boolean supportsBilling() {
		return service != null;
	}

	public static void initialize(BillingService billingService) {
		initialize(billingService, null);
	}

	public static void initialize(BillingService billingService, String deviceSalt) {
		service = billingService;
		hasAuthoritativeSync = false;
		cacheNeedsDiskSave = false;
		pendingSkus.clear();
		cache = (deviceSalt != null && !deviceSalt.isEmpty())
				? new EntitlementCache(deviceSalt)
				: new EntitlementCache();
		loadCachedEntitlements();

		if (service != null) {
			service.setEntitlementSyncListener((owned, pending) -> {
				pendingSkus.clear();
				if (pending != null) {
					pendingSkus.addAll(pending);
				}
				boolean authoritative = service != null && service.isAuthoritativeSync();
				if (authoritative) {
					hasAuthoritativeSync = true;
					Set<ProductSku> synced = (owned == null || owned.isEmpty())
							? EnumSet.noneOf(ProductSku.class)
							: EnumSet.copyOf(owned);
					cache.updateOwned(synced, System.currentTimeMillis());
					cacheNeedsDiskSave = !cache.saveToDisk();
				} else if (owned != null && !owned.isEmpty()) {
					// Non-authoritative local mock: merge owned entitlements without wiping cold-start cache on empty init
					Set<ProductSku> merged = EnumSet.copyOf(owned);
					cache.updateOwned(merged, System.currentTimeMillis());
					cacheNeedsDiskSave = !cache.saveToDisk();
				}
			});
			service.initialize();
		}
	}

	/**
	 * Loads persisted offline entitlements once libGDX Gdx.files is initialized (called from Game.create()).
	 * If an authoritative Play Billing sync already completed before Gdx.files was ready, flushes that
	 * fresh state to disk instead of overwriting it with stale cache data.
	 */
	public static void loadCachedEntitlements() {
		if (hasAuthoritativeSync || cacheNeedsDiskSave) {
			if (cache.saveToDisk()) {
				cacheNeedsDiskSave = false;
			}
			return;
		}
		cache.loadFromDisk();
	}

	public static boolean isAvailable() {
		return service != null && service.isAvailable();
	}

	public static boolean isOwned(ProductSku sku) {
		if (sku == null) return false;
		if (service != null && service.isOwned(sku)) {
			return true;
		}
		return cache.isOwned(sku);
	}

	public static boolean isPending(ProductSku sku) {
		if (sku == null) return false;
		return (service != null && service.isPending(sku)) || pendingSkus.contains(sku);
	}

	public static String getFormattedPrice(ProductSku sku) {
		if (sku == null) return "";
		if (service != null) {
			return service.getFormattedPrice(sku);
		}
		return sku.defaultPrice;
	}

	public static void queryProducts(Runnable onLoaded) {
		if (service != null) {
			service.queryProducts(onLoaded);
		} else if (onLoaded != null) {
			onLoaded.run();
		}
	}

	public static void launchPurchase(ProductSku sku, BillingService.PurchaseCallback callback) {
		if (service == null) {
			if (callback != null) {
				callback.onError(BillingService.ERROR_UNAVAILABLE, "Store service is not available on this platform.");
			}
			return;
		}
		service.launchPurchase(sku, new BillingService.PurchaseCallback() {
			@Override
			public void onSuccess(ProductSku purchasedSku) {
				pendingSkus.remove(purchasedSku);
				cache.addOwned(purchasedSku, System.currentTimeMillis());
				cacheNeedsDiskSave = !cache.saveToDisk();
				if (callback != null) callback.onSuccess(purchasedSku);
			}

			@Override
			public void onPending(ProductSku pendingSku) {
				pendingSkus.add(pendingSku);
				if (callback != null) callback.onPending(pendingSku);
			}

			@Override
			public void onError(int code, String message) {
				if (callback != null) callback.onError(code, message);
			}
		});
	}

	public static void restorePurchases(Runnable onComplete) {
		if (service != null) {
			service.restorePurchases(onComplete);
		} else if (onComplete != null) {
			onComplete.run();
		}
	}

	public static EntitlementCache getCache() {
		return cache;
	}

	public static void shutdown() {
		if (service != null) {
			service.shutdown();
		}
	}
}
