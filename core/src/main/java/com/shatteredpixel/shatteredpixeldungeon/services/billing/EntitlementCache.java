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

import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Offline-first signed entitlement cache persisted in entitlements.dat.
 * Uses an HMAC-SHA256 digest bound to a device/app salt to deter casual tampering while staying GPLv3-clean.
 */
public class EntitlementCache {

	public static final String ENTITLEMENTS_FILE = "entitlements.dat";
	public static final int SCHEMA_VERSION = 1;

	private static final String KEY_SCHEMA = "schemaVersion";
	private static final String KEY_OWNED = "ownedSkus";
	private static final String KEY_VERIFIED_MS = "lastVerifiedEpochMs";
	private static final String KEY_MAC = "mac";

	private static final String HMAC_ALGO = "HmacSHA256";
	private static final String DEFAULT_SALT = "com.mechanicalmind.grimdescent.v1.entitlements";

	private final Set<ProductSku> cachedOwned = EnumSet.noneOf(ProductSku.class);
	private long lastVerifiedEpochMs = 0L;
	private String deviceSalt;

	public EntitlementCache() {
		this(DEFAULT_SALT);
	}

	public EntitlementCache(String deviceSalt) {
		this.deviceSalt = (deviceSalt != null && !deviceSalt.isEmpty()) ? deviceSalt : DEFAULT_SALT;
	}

	public synchronized void updateOwned(Set<ProductSku> owned, long nowEpochMs) {
		cachedOwned.clear();
		if (owned != null) {
			cachedOwned.addAll(owned);
		}
		lastVerifiedEpochMs = nowEpochMs;
	}

	public synchronized void addOwned(ProductSku sku, long nowEpochMs) {
		if (sku == null) return;
		cachedOwned.add(sku);
		if (sku == ProductSku.THEME_BUNDLE_ALL) {
			cachedOwned.add(ProductSku.THEME_BLOODMOON);
			cachedOwned.add(ProductSku.THEME_OSSUARY);
			cachedOwned.add(ProductSku.THEME_ABYSSAL);
		}
		lastVerifiedEpochMs = nowEpochMs;
	}

	public synchronized boolean isOwned(ProductSku sku) {
		if (sku == null) return false;
		if (cachedOwned.contains(sku)) return true;
		if (cachedOwned.contains(ProductSku.THEME_BUNDLE_ALL)
				&& (sku == ProductSku.THEME_BLOODMOON
				|| sku == ProductSku.THEME_OSSUARY
				|| sku == ProductSku.THEME_ABYSSAL)) {
			return true;
		}
		return false;
	}

	public synchronized Set<ProductSku> getOwnedSkus() {
		return cachedOwned.isEmpty()
				? Collections.emptySet()
				: Collections.unmodifiableSet(EnumSet.copyOf(cachedOwned));
	}

	public synchronized long getLastVerifiedEpochMs() {
		return lastVerifiedEpochMs;
	}

	public synchronized Bundle toBundle() {
		Bundle bundle = new Bundle();
		bundle.put(KEY_SCHEMA, SCHEMA_VERSION);

		List<String> sortedIds = new ArrayList<>();
		for (ProductSku sku : cachedOwned) {
			sortedIds.add(sku.productId);
		}
		Collections.sort(sortedIds);

		bundle.put(KEY_OWNED, sortedIds.toArray(new String[0]));
		bundle.put(KEY_VERIFIED_MS, lastVerifiedEpochMs);
		bundle.put(KEY_MAC, computeMac(sortedIds, lastVerifiedEpochMs, deviceSalt));
		return bundle;
	}

	public synchronized boolean fromBundle(Bundle bundle) {
		cachedOwned.clear();
		lastVerifiedEpochMs = 0L;
		if (bundle == null || bundle.isNull()) return false;

		int schema = bundle.getInt(KEY_SCHEMA);
		if (schema <= 0) return false;

		String[] rawIds = bundle.getStringArray(KEY_OWNED);
		long verifiedMs = bundle.getLong(KEY_VERIFIED_MS);
		String storedMac = bundle.getString(KEY_MAC);

		List<String> sortedIds = new ArrayList<>();
		if (rawIds != null) {
			for (String id : rawIds) {
				if (id != null) sortedIds.add(id);
			}
		}
		Collections.sort(sortedIds);

		String expectedMac = computeMac(sortedIds, verifiedMs, deviceSalt);
		if (storedMac == null || !constantTimeEquals(storedMac, expectedMac)) {
			// Tampered or corrupted cache: safely reject without crashing
			return false;
		}

		for (String id : sortedIds) {
			ProductSku sku = ProductSku.fromProductId(id);
			if (sku != null) {
				cachedOwned.add(sku);
			}
		}
		lastVerifiedEpochMs = verifiedMs;
		return true;
	}

	public synchronized boolean saveToDisk() {
		try {
			FileUtils.bundleToFile(ENTITLEMENTS_FILE, toBundle());
			return true;
		} catch (Exception ignored) {
			// Non-fatal: game remains playable offline (e.g. before Gdx.files is initialized)
			return false;
		}
	}

	public synchronized boolean loadFromDisk() {
		try {
			if (!FileUtils.fileExists(ENTITLEMENTS_FILE)) {
				return false;
			}
			Bundle bundle = FileUtils.bundleFromFile(ENTITLEMENTS_FILE);
			return fromBundle(bundle);
		} catch (IOException | RuntimeException e) {
			cachedOwned.clear();
			lastVerifiedEpochMs = 0L;
			return false;
		}
	}

	public static String computeMac(List<String> sortedProductIds, long verifiedMs, String salt) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGO);
			mac.init(new SecretKeySpec(salt.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
			StringBuilder payload = new StringBuilder();
			payload.append("v").append(SCHEMA_VERSION).append("|").append(verifiedMs).append("|");
			for (int i = 0; i < sortedProductIds.size(); i++) {
				if (i > 0) payload.append(",");
				payload.append(sortedProductIds.get(i));
			}
			byte[] digest = mac.doFinal(payload.toString().getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder(digest.length * 2);
			for (byte b : digest) {
				hex.append(String.format("%02x", b & 0xFF));
			}
			return hex.toString();
		} catch (Exception e) {
			return "";
		}
	}

	private static boolean constantTimeEquals(String a, String b) {
		if (a == null || b == null || a.length() != b.length()) return false;
		int diff = 0;
		for (int i = 0; i < a.length(); i++) {
			diff |= a.charAt(i) ^ b.charAt(i);
		}
		return diff == 0;
	}
}
