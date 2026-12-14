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
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsResult;
import com.android.billingclient.api.QueryPurchasesParams;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Google Play Billing Library v8.3.0 (Apache 2.0) adapter for Grimdescent Android release builds.
 * Handles automatic service reconnection, product price queries, checkout flow, mandatory purchase
 * acknowledgement, pending purchase state tracking, refund reconciliation, and purchase restoration.
 */
public class PlayBilling extends BillingService implements PurchasesUpdatedListener {

	private BillingClient billingClient;
	private WeakReference<Activity> activityRef = new WeakReference<>(null);
	private Context appContext;

	private final Map<ProductSku, ProductDetails> productDetailsMap = new ConcurrentHashMap<>();
	private final Set<ProductSku> ownedSkus = Collections.synchronizedSet(EnumSet.noneOf(ProductSku.class));
	private final Set<ProductSku> pendingSkus = Collections.synchronizedSet(EnumSet.noneOf(ProductSku.class));

	private volatile boolean isConnected = false;
	private volatile boolean isConnecting = false;
	private volatile PurchaseCallback activeCallback;
	private volatile ProductSku activePurchaseSku;
	private volatile Runnable pendingProductsCallback;

	public void bindActivity(Activity activity) {
		if (activity != null) {
			this.activityRef = new WeakReference<>(activity);
			this.appContext = activity.getApplicationContext();
		}
	}

	@Override
	public void initialize() {
		if (appContext == null) return;

		if (billingClient == null) {
			billingClient = BillingClient.newBuilder(appContext)
					.setListener(this)
					.enableAutoServiceReconnection()
					.enablePendingPurchases(
							PendingPurchasesParams.newBuilder()
									.enableOneTimeProducts()
									.build()
					)
					.build();
		}

		if (billingClient.isReady()) {
			isConnected = true;
			isConnecting = false;
			queryProducts(null);
			restorePurchases(null);
			return;
		}

		if (isConnecting) {
			return;
		}
		isConnecting = true;

		billingClient.startConnection(new BillingClientStateListener() {
			@Override
			public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
				isConnecting = false;
				if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
					isConnected = true;
					queryProducts(pendingProductsCallback);
					pendingProductsCallback = null;
					restorePurchases(null);
				} else {
					isConnected = false;
				}
			}

			@Override
			public void onBillingServiceDisconnected() {
				isConnected = false;
				isConnecting = false;
			}
		});
	}

	@Override
	public void queryProducts(Runnable onLoaded) {
		if (billingClient == null || !billingClient.isReady()) {
			pendingProductsCallback = onLoaded;
			initialize();
			return;
		}

		List<QueryProductDetailsParams.Product> productList = new ArrayList<>();
		for (ProductSku sku : ProductSku.values()) {
			productList.add(
					QueryProductDetailsParams.Product.newBuilder()
							.setProductId(sku.productId)
							.setProductType(BillingClient.ProductType.INAPP)
							.build()
			);
		}

		QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
				.setProductList(productList)
				.build();

		billingClient.queryProductDetailsAsync(params, (billingResult, queryResult) -> {
			if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && queryResult != null) {
				List<ProductDetails> list = queryResult.getProductDetailsList();
				if (list != null) {
					for (ProductDetails details : list) {
						ProductSku sku = ProductSku.fromProductId(details.getProductId());
						if (sku != null) {
							productDetailsMap.put(sku, details);
						}
					}
				}
			}
			if (onLoaded != null) {
				onLoaded.run();
			}
		});
	}

	@Override
	public String getFormattedPrice(ProductSku sku) {
		if (sku == null) return "";
		ProductDetails details = productDetailsMap.get(sku);
		if (details != null && details.getOneTimePurchaseOfferDetails() != null) {
			return details.getOneTimePurchaseOfferDetails().getFormattedPrice();
		}
		return sku.defaultPrice;
	}

	@Override
	public boolean isOwned(ProductSku sku) {
		if (sku == null) return false;
		synchronized (ownedSkus) {
			if (ownedSkus.contains(sku)) return true;
			if (ownedSkus.contains(ProductSku.THEME_BUNDLE_ALL)
					&& (sku == ProductSku.THEME_BLOODMOON
					|| sku == ProductSku.THEME_OSSUARY
					|| sku == ProductSku.THEME_ABYSSAL)) {
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isPending(ProductSku sku) {
		return sku != null && pendingSkus.contains(sku);
	}

	@Override
	public boolean isAvailable() {
		return billingClient != null && billingClient.isReady() && isConnected;
	}

	@Override
	public void launchPurchase(ProductSku sku, PurchaseCallback cb) {
		Activity activity = activityRef.get();
		if (activity == null || activity.isFinishing()) {
			if (cb != null) cb.onError(ERROR_UNAVAILABLE, "Store window is unavailable.");
			return;
		}
		if (!isAvailable()) {
			initialize();
			if (cb != null) cb.onError(ERROR_OFFLINE, "Unable to reach Google Play. Check your internet connection and retry.");
			return;
		}

		ProductDetails details = productDetailsMap.get(sku);
		if (details == null) {
			queryProducts(null);
			if (cb != null) cb.onError(ERROR_UNAVAILABLE, "Product details are still loading from Google Play. Please try again in a moment.");
			return;
		}

		activeCallback = cb;
		activePurchaseSku = sku;

		BillingFlowParams.ProductDetailsParams productParams =
				BillingFlowParams.ProductDetailsParams.newBuilder()
						.setProductDetails(details)
						.build();

		BillingFlowParams flowParams = BillingFlowParams.newBuilder()
				.setProductDetailsParamsList(Collections.singletonList(productParams))
				.build();

		BillingResult result = billingClient.launchBillingFlow(activity, flowParams);
		if (result.getResponseCode() != BillingClient.BillingResponseCode.OK) {
			activeCallback = null;
			activePurchaseSku = null;
			if (cb != null) {
				cb.onError(result.getResponseCode(),
						result.getDebugMessage() != null && !result.getDebugMessage().isEmpty()
								? result.getDebugMessage()
								: "Could not start Google Play checkout.");
			}
		}
	}

	@Override
	public void restorePurchases(Runnable onComplete) {
		if (billingClient == null || !billingClient.isReady()) {
			if (billingClient != null && !isConnecting) {
				initialize();
			}
			if (onComplete != null) onComplete.run();
			return;
		}

		QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
				.setProductType(BillingClient.ProductType.INAPP)
				.build();

		billingClient.queryPurchasesAsync(params, (billingResult, purchases) -> {
			if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK && purchases != null) {
				Set<ProductSku> freshOwned = EnumSet.noneOf(ProductSku.class);
				Set<ProductSku> freshPending = EnumSet.noneOf(ProductSku.class);
				List<Purchase> needsAck = new ArrayList<>();

				for (Purchase purchase : purchases) {
					List<ProductSku> matchedSkus = extractMatchedSkus(purchase);
					if (matchedSkus.isEmpty()) continue;

					int state = purchase.getPurchaseState();
					if (state == Purchase.PurchaseState.PENDING) {
						freshPending.addAll(matchedSkus);
					} else if (state == Purchase.PurchaseState.PURCHASED) {
						if (purchase.isAcknowledged()) {
							addExpandedSkus(freshOwned, matchedSkus);
						} else {
							needsAck.add(purchase);
						}
					}
				}

				synchronized (ownedSkus) {
					ownedSkus.clear();
					ownedSkus.addAll(freshOwned);
				}
				synchronized (pendingSkus) {
					pendingSkus.clear();
					pendingSkus.addAll(freshPending);
				}
				notifySync();

				for (Purchase unacked : needsAck) {
					handlePurchase(unacked, null);
				}
			}
			if (onComplete != null) {
				onComplete.run();
			}
		});
	}

	@Override
	public void onPurchasesUpdated(@NonNull BillingResult billingResult, @Nullable List<Purchase> purchases) {
		PurchaseCallback cb = activeCallback;
		ProductSku expectedSku = activePurchaseSku;
		activeCallback = null;
		activePurchaseSku = null;

		int code = billingResult.getResponseCode();
		if (code == BillingClient.BillingResponseCode.OK && purchases != null) {
			for (Purchase purchase : purchases) {
				handlePurchase(purchase, cb);
			}
		} else if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
			if (cb != null) cb.onError(ERROR_USER_CANCELED, "Purchase canceled.");
		} else if (code == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
			restorePurchases(() -> {
				if (cb != null && expectedSku != null) {
					cb.onSuccess(expectedSku);
				}
			});
		} else {
			if (cb != null) {
				cb.onError(code, billingResult.getDebugMessage() != null && !billingResult.getDebugMessage().isEmpty()
						? billingResult.getDebugMessage()
						: "Google Play billing error (" + code + ").");
			}
		}
	}

	private List<ProductSku> extractMatchedSkus(Purchase purchase) {
		List<ProductSku> matchedSkus = new ArrayList<>();
		for (String productId : purchase.getProducts()) {
			ProductSku sku = ProductSku.fromProductId(productId);
			if (sku != null) {
				matchedSkus.add(sku);
			}
		}
		return matchedSkus;
	}

	private void addExpandedSkus(Set<ProductSku> target, List<ProductSku> skus) {
		for (ProductSku sku : skus) {
			target.add(sku);
			if (sku == ProductSku.THEME_BUNDLE_ALL) {
				target.add(ProductSku.THEME_BLOODMOON);
				target.add(ProductSku.THEME_OSSUARY);
				target.add(ProductSku.THEME_ABYSSAL);
			}
		}
	}

	private void handlePurchase(Purchase purchase, @Nullable PurchaseCallback cb) {
		List<ProductSku> matchedSkus = extractMatchedSkus(purchase);
		if (matchedSkus.isEmpty()) return;

		int state = purchase.getPurchaseState();
		if (state == Purchase.PurchaseState.PENDING) {
			pendingSkus.addAll(matchedSkus);
			notifySync();
			if (cb != null) {
				cb.onPending(matchedSkus.get(0));
			}
			return;
		}

		if (state == Purchase.PurchaseState.PURCHASED) {
			if (!purchase.isAcknowledged()) {
				AcknowledgePurchaseParams ackParams = AcknowledgePurchaseParams.newBuilder()
						.setPurchaseToken(purchase.getPurchaseToken())
						.build();
				billingClient.acknowledgePurchase(ackParams, ackResult -> {
					if (ackResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
						grantSkus(matchedSkus);
						if (cb != null) cb.onSuccess(matchedSkus.get(0));
					} else {
						if (cb != null) cb.onError(ERROR_ACK_FAILED, "Could not confirm purchase with Google Play. Tap Restore Purchases once online.");
					}
				});
			} else {
				grantSkus(matchedSkus);
				if (cb != null) cb.onSuccess(matchedSkus.get(0));
			}
		}
	}

	private void grantSkus(List<ProductSku> skus) {
		synchronized (ownedSkus) {
			for (ProductSku sku : skus) {
				pendingSkus.remove(sku);
			}
			addExpandedSkus(ownedSkus, skus);
		}
		notifySync();
	}

	@Override
	public boolean isAuthoritativeSync() {
		return true;
	}

	private void notifySync() {
		if (syncListener != null) {
			Set<ProductSku> ownedCopy;
			Set<ProductSku> pendingCopy;
			synchronized (ownedSkus) {
				ownedCopy = ownedSkus.isEmpty() ? EnumSet.noneOf(ProductSku.class) : EnumSet.copyOf(ownedSkus);
			}
			synchronized (pendingSkus) {
				pendingCopy = pendingSkus.isEmpty() ? EnumSet.noneOf(ProductSku.class) : EnumSet.copyOf(pendingSkus);
			}
			syncListener.onEntitlementsSynced(
					Collections.unmodifiableSet(ownedCopy),
					Collections.unmodifiableSet(pendingCopy)
			);
		}
	}

	@Override
	public void shutdown() {
		if (billingClient != null) {
			billingClient.endConnection();
			isConnected = false;
			isConnecting = false;
		}
	}
}
