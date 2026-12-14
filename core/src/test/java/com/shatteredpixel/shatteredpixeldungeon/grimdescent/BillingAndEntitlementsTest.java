package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.BillingService;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.DebugBilling;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.EntitlementCache;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.ProductSku;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class BillingAndEntitlementsTest {

	private DebugBilling debugBilling;

	@BeforeEach
	void setup() {
		debugBilling = new DebugBilling();
		Billing.initialize(debugBilling, "test-device-salt");
	}

	@Test
	void catalogContainsAllNineRequiredSkus() {
		assertEquals(9, ProductSku.values().length);
		assertNotNull(ProductSku.fromProductId("supporter_acolyte"));
		assertNotNull(ProductSku.fromProductId("supporter_inquisitor"));
		assertNotNull(ProductSku.fromProductId("supporter_archon"));
		assertNotNull(ProductSku.fromProductId("theme_bloodmoon"));
		assertNotNull(ProductSku.fromProductId("theme_ossuary"));
		assertNotNull(ProductSku.fromProductId("theme_abyssal"));
		assertNotNull(ProductSku.fromProductId("theme_bundle_all"));
		assertNotNull(ProductSku.fromProductId("skins_cursed_order"));
		assertNotNull(ProductSku.fromProductId("class_bloodbinder"));
	}

	@Test
	void purchaseAcknowledgesAndThemeBundleUnlocksAllThreeThemes() {
		AtomicBoolean succeeded = new AtomicBoolean(false);
		Billing.launchPurchase(ProductSku.THEME_BUNDLE_ALL, new BillingService.PurchaseCallback() {
			@Override public void onSuccess(ProductSku sku) { succeeded.set(true); }
			@Override public void onPending(ProductSku sku) { fail("Should not be pending"); }
			@Override public void onError(int code, String message) { fail(message); }
		});

		assertTrue(succeeded.get());
		assertTrue(debugBilling.isAcknowledged(ProductSku.THEME_BUNDLE_ALL));
		assertTrue(Billing.isOwned(ProductSku.THEME_BUNDLE_ALL));
		assertTrue(Billing.isOwned(ProductSku.THEME_BLOODMOON));
		assertTrue(Billing.isOwned(ProductSku.THEME_OSSUARY));
		assertTrue(Billing.isOwned(ProductSku.THEME_ABYSSAL));
	}

	@Test
	void pendingTransitionAndOfflineFailureHandledGracefully() {
		debugBilling.setSimulatePending(true);
		AtomicBoolean sawPending = new AtomicBoolean(false);
		Billing.launchPurchase(ProductSku.CLASS_BLOODBINDER, new BillingService.PurchaseCallback() {
			@Override public void onSuccess(ProductSku sku) { fail("Expected pending"); }
			@Override public void onPending(ProductSku sku) { sawPending.set(true); }
			@Override public void onError(int code, String message) { fail(message); }
		});
		assertTrue(sawPending.get());
		assertTrue(Billing.isPending(ProductSku.CLASS_BLOODBINDER));
		assertFalse(Billing.isOwned(ProductSku.CLASS_BLOODBINDER));

		// Complete pending purchase
		AtomicBoolean completed = new AtomicBoolean(false);
		debugBilling.completePendingPurchase(ProductSku.CLASS_BLOODBINDER, new BillingService.PurchaseCallback() {
			@Override public void onSuccess(ProductSku sku) { completed.set(true); }
			@Override public void onPending(ProductSku sku) {}
			@Override public void onError(int code, String message) {}
		});
		assertTrue(completed.get());
		assertFalse(Billing.isPending(ProductSku.CLASS_BLOODBINDER));
		assertTrue(Billing.isOwned(ProductSku.CLASS_BLOODBINDER));

		// Offline purchase fails gracefully without exception while existing entitlement persists
		debugBilling.setSimulatePending(false);
		debugBilling.setOffline(true);
		assertTrue(Billing.isOwned(ProductSku.CLASS_BLOODBINDER));

		AtomicInteger errCode = new AtomicInteger(0);
		Billing.launchPurchase(ProductSku.SKINS_CURSED_ORDER, new BillingService.PurchaseCallback() {
			@Override public void onSuccess(ProductSku sku) { fail("Should fail offline"); }
			@Override public void onPending(ProductSku sku) { fail("Should fail offline"); }
			@Override public void onError(int code, String message) { errCode.set(code); }
		});
		assertEquals(BillingService.ERROR_OFFLINE, errCode.get());
	}

	@Test
	void entitlementCacheHmacValidatesAndRejectsTampering() {
		EntitlementCache cache = new EntitlementCache("device-secret-42");
		cache.addOwned(ProductSku.CLASS_BLOODBINDER, 1797250000000L);
		cache.addOwned(ProductSku.SUPPORTER_ARCHON, 1797250000000L);

		Bundle serialized = cache.toBundle();

		EntitlementCache loaded = new EntitlementCache("device-secret-42");
		assertTrue(loaded.fromBundle(serialized));
		assertTrue(loaded.isOwned(ProductSku.CLASS_BLOODBINDER));
		assertTrue(loaded.isOwned(ProductSku.SUPPORTER_ARCHON));
		assertFalse(loaded.isOwned(ProductSku.SKINS_CURSED_ORDER));

		// Tamper with ownedSkus without updating MAC -> must reject cleanly
		serialized.put("ownedSkus", new String[]{"class_bloodbinder", "supporter_archon", "skins_cursed_order"});
		EntitlementCache tampered = new EntitlementCache("device-secret-42");
		assertFalse(tampered.fromBundle(serialized));
		assertFalse(tampered.isOwned(ProductSku.SKINS_CURSED_ORDER));
	}

	@Test
	void authoritativeSyncClearsRefundedEntitlements() {
		DebugBilling authoritativeService = new DebugBilling() {
			@Override
			public boolean isAuthoritativeSync() {
				return true;
			}
		};
		Billing.initialize(authoritativeService, "refund-test-salt");

		authoritativeService.seedOwned(ProductSku.CLASS_BLOODBINDER);
		assertTrue(Billing.isOwned(ProductSku.CLASS_BLOODBINDER));
		assertTrue(Billing.getCache().isOwned(ProductSku.CLASS_BLOODBINDER));

		// Simulate Google Play refund -> authoritative empty sync must revoke cached entitlement
		authoritativeService.resetAll();
		assertFalse(Billing.isOwned(ProductSku.CLASS_BLOODBINDER));
		assertFalse(Billing.getCache().isOwned(ProductSku.CLASS_BLOODBINDER));
	}
}
