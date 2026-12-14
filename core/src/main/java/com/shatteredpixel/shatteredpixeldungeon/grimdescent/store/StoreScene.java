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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.store;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.SanctuaryProfile;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary.SanctuaryScene;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.ThemeManager;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.UITheme;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.BillingService;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.ProductSku;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

/**
 * Ethical Free-to-Play in-game Store powered by :services:billing (Google Play Billing v7+ on Android,
 * DebugBilling on Desktop/Debug). Zero ads, zero pay-to-win, full Restore Purchases & offline support.
 */
public class StoreScene extends PixelScene {

	private ScrollPane scrollPane;
	private Component content;
	private float panelLeft;
	private float panelWidth;

	@Override
	public void create() {
		super.create();

		if (!Billing.supportsBilling()) {
			ShatteredPixelDungeon.switchNoFade(SanctuaryScene.class);
			return;
		}

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		TitleBackground bg = new TitleBackground(w, h);
		add(bg);
		add(new ColorBlock(w, h, 0x660B0810));

		float usableW = w - insets.left - insets.right;
		float usableH = h - insets.top - insets.bottom;
		panelWidth = Math.min(usableW - 8, landscape() ? 240 : 140);
		panelLeft = insets.left + (usableW - panelWidth) / 2f;

		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(TitleScene.class);
			}
		};
		btnExit.setPos(insets.left + usableW - btnExit.width() - 2, insets.top + 2);
		add(btnExit);

		IconTitle title = new IconTitle(Icons.GOLD.get(), "Grimdescent Store");
		title.color(0xC8A96A);
		title.setSize(panelWidth - 20, 0);
		title.setPos(panelLeft, insets.top + 4);
		add(title);

		RenderedTextBlock subtitle = PixelScene.renderTextBlock(
				"100% Ethical Support — Zero Ads, Zero Pay-to-Win. Purchases restore across devices via Google Play.", 6);
		subtitle.maxWidth((int) panelWidth);
		subtitle.hardlight(0xCCCCCC);
		subtitle.setPos(panelLeft, title.bottom() + 2);
		add(subtitle);

		float topBarY = subtitle.bottom() + 4;
		float halfW = (panelWidth - 4) / 2f;

		StyledButton btnRestore = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Restore Purchases", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				if (!Billing.isAvailable()) {
					addToFront(new WndMessage("Unable to connect to Google Play right now. Previously unlocked items remain active offline; reconnect to restore new purchases."));
					return;
				}
				Billing.restorePurchases(() -> Game.runOnRenderThread(() -> {
					rebuildCatalog();
					addToFront(new WndMessage("Purchases synchronized with Google Play."));
				}));
			}
		};
		btnRestore.icon(Icons.get(Icons.PREFS));
		btnRestore.setRect(panelLeft, topBarY, halfW, 18);
		add(btnRestore);

		StyledButton btnSanctuary = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Cosmetic Shrine", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				ShatteredPixelDungeon.switchNoFade(SanctuaryScene.class);
			}
		};
		btnSanctuary.icon(Icons.get(Icons.TALENT));
		btnSanctuary.setRect(btnRestore.right() + 4, topBarY, halfW, 18);
		add(btnSanctuary);

		float listTop = topBarY + 22;
		float listHeight = insets.top + usableH - listTop - 4;

		NinePatch listBg = Chrome.get(Chrome.Type.WINDOW);
		listBg.x = panelLeft - 2;
		listBg.y = listTop - 2;
		listBg.size(panelWidth + 4, listHeight + 4);
		add(listBg);

		content = new Component();
		scrollPane = new ScrollPane(content);
		add(scrollPane);
		scrollPane.setRect(panelLeft + 2, listTop + 2, panelWidth - 4, listHeight - 4);

		rebuildCatalog();

		// Fetch localized prices from Google Play asynchronously
		Billing.queryProducts(() -> Game.runOnRenderThread(this::rebuildCatalog));

		fadeIn();
	}

	private void rebuildCatalog() {
		if (content == null) return;
		content.clear();

		float cw = panelWidth - 8;
		float y = 2;

		for (ProductSku.Category cat : ProductSku.Category.values()) {
			RenderedTextBlock header = PixelScene.renderTextBlock(cat.title.toUpperCase(), 7);
			header.hardlight(0xC8A96A);
			header.setPos(2, y + 2);
			content.add(header);
			y = header.bottom() + 3;

			for (final ProductSku sku : ProductSku.values()) {
				if (sku.category != cat) continue;
				y = addSkuCard(y, cw, sku);
			}
		}

		content.setSize(cw, y + 6);
		scrollPane.scrollTo(0, 0);
	}

	private float addSkuCard(float y, float w, final ProductSku sku) {
		boolean owned = Billing.isOwned(sku);
		boolean pending = Billing.isPending(sku);
		String price = Billing.getFormattedPrice(sku);

		RenderedTextBlock name = PixelScene.renderTextBlock(sku.displayName, 7);
		name.maxWidth((int) w - 4);
		name.hardlight(owned ? 0x88DD88 : (pending ? 0xFFCC44 : 0xFFFFFF));
		name.setPos(2, y + 2);
		content.add(name);

		RenderedTextBlock desc = PixelScene.renderTextBlock(sku.description, 6);
		desc.maxWidth((int) w - 4);
		desc.hardlight(0xCCCCCC);
		desc.setPos(2, name.bottom() + 2);
		content.add(desc);

		String btnText;
		if (owned) {
			if (isEquipableTheme(sku)) {
				btnText = "OWNED — Equip Live";
			} else if (sku == ProductSku.CLASS_BLOODBINDER) {
				btnText = "OWNED — Play Class";
			} else if (sku == ProductSku.THEME_BUNDLE_ALL || sku == ProductSku.SKINS_CURSED_ORDER) {
				btnText = "OWNED — Open Shrine";
			} else {
				btnText = "OWNED — Equip Crest";
			}
		} else if (pending) {
			btnText = "PURCHASE PENDING";
		} else {
			btnText = "Unlock — " + price;
		}

		RedButton actionBtn = new RedButton(btnText, 6) {
			@Override
			protected void onClick() {
				super.onClick();
				if (owned) {
					handleOwnedAction(sku);
					return;
				}
				if (pending) {
					addToFront(new WndMessage("This purchase is pending confirmation from Google Play. It will unlock automatically once completed."));
					return;
				}
				if (!Billing.isAvailable()) {
					addToFront(new WndMessage("Google Play Billing is currently unavailable offline. Please check your internet connection and try again."));
					return;
				}
				Billing.launchPurchase(sku, new BillingService.PurchaseCallback() {
					@Override
					public void onSuccess(ProductSku purchased) {
						Game.runOnRenderThread(() -> {
							Sample.INSTANCE.play(Assets.Sounds.MASTERY);
							final String confirmMsg = "Thank you for supporting Grimdescent! _" + purchased.displayName + "_ is now unlocked and active.";
							if (isEquipableTheme(purchased)) {
								equipThemeSku(purchased);
								ShatteredPixelDungeon.seamlessResetScene(new Game.SceneChangeCallback() {
									@Override public void beforeCreate() {}
									@Override public void afterCreate() {
										ShatteredPixelDungeon.scene().addToFront(new WndMessage(confirmMsg));
									}
								});
							} else {
								applyOwnedSkuLive(purchased);
								rebuildCatalog();
								ShatteredPixelDungeon.scene().addToFront(new WndMessage(confirmMsg));
							}
						});
					}

					@Override
					public void onPending(ProductSku pendingSku) {
						Game.runOnRenderThread(() -> {
							rebuildCatalog();
							ShatteredPixelDungeon.scene().addToFront(new WndMessage("Purchase pending! _" + pendingSku.displayName + "_ will unlock automatically when Google Play confirms payment."));
						});
					}

					@Override
					public void onError(int code, String message) {
						if (code != BillingService.ERROR_USER_CANCELED) {
							Game.runOnRenderThread(() -> ShatteredPixelDungeon.scene().addToFront(new WndMessage(
									message != null ? message : "Unable to complete purchase. Please try again.")));
						}
					}
				});
			}
		};
		if (owned) {
			actionBtn.textColor(0x88DD88);
		} else if (pending) {
			actionBtn.textColor(0xFFCC44);
		} else {
			actionBtn.textColor(Window.TITLE_COLOR);
		}
		actionBtn.setRect(2, desc.bottom() + 3, w - 4, 16);
		content.add(actionBtn);

		ColorBlock sep = new ColorBlock(w, 1, 0xFF3A2D3F);
		sep.x = 0;
		sep.y = actionBtn.bottom() + 4;
		content.add(sep);

		return sep.y + 4;
	}

	private boolean isEquipableTheme(ProductSku sku) {
		return sku == ProductSku.THEME_BLOODMOON
				|| sku == ProductSku.THEME_OSSUARY
				|| sku == ProductSku.THEME_ABYSSAL;
	}

	private void equipThemeSku(ProductSku sku) {
		if (sku == ProductSku.THEME_BLOODMOON) {
			ThemeManager.equipTheme(UITheme.BLOODMOON);
		} else if (sku == ProductSku.THEME_OSSUARY) {
			ThemeManager.equipTheme(UITheme.OSSUARY);
		} else if (sku == ProductSku.THEME_ABYSSAL) {
			ThemeManager.equipTheme(UITheme.ABYSSAL);
		}
	}

	private void handleOwnedAction(ProductSku sku) {
		if (isEquipableTheme(sku)) {
			equipThemeSku(sku);
			ShatteredPixelDungeon.seamlessResetScene();
		} else if (sku == ProductSku.CLASS_BLOODBINDER) {
			ShatteredPixelDungeon.switchNoFade(HeroSelectScene.class);
		} else if (sku == ProductSku.THEME_BUNDLE_ALL || sku == ProductSku.SKINS_CURSED_ORDER) {
			ShatteredPixelDungeon.switchNoFade(SanctuaryScene.class);
		} else {
			applyOwnedSkuLive(sku);
			Sample.INSTANCE.play(Assets.Sounds.CLICK);
			addToFront(new WndMessage("_" + sku.displayName + "_ crest is now equipped in your Sanctuary profile."));
		}
	}

	private void applyOwnedSkuLive(ProductSku sku) {
		SanctuaryProfile profile = SanctuaryProfile.get();
		if (isEquipableTheme(sku)) {
			equipThemeSku(sku);
			ShatteredPixelDungeon.seamlessResetScene();
		} else if (sku == ProductSku.SUPPORTER_ACOLYTE
				|| sku == ProductSku.SUPPORTER_INQUISITOR
				|| sku == ProductSku.SUPPORTER_ARCHON) {
			profile.equippedFrameId = sku.productId;
			profile.saveToDisk();
		}
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}
