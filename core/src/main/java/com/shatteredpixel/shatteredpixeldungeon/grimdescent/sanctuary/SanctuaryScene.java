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

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.sanctuary;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.ThemeManager;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.theme.UITheme;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.SupporterScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.services.billing.Billing;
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
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

/**
 * The Sanctuary — between-run dark-gothic meta-progression hub with 4 interactive tabs:
 * Relic Archive, Altar Blessings, Dark Contracts, and Cosmetic Shrine.
 */
public class SanctuaryScene extends PixelScene {

	private static int selectedTab = 0;

	private RenderedTextBlock shardHeader;
	private StyledButton[] tabButtons = new StyledButton[4];
	private ScrollPane scrollPane;
	private Component content;
	private final java.util.ArrayList<CardAction> cardActions = new java.util.ArrayList<>();

	private static class CardAction {
		final RedButton button;
		final boolean enabled;
		final Runnable action;

		CardAction(RedButton button, boolean enabled, Runnable action) {
			this.button = button;
			this.enabled = enabled;
			this.action = action;
		}
	}

	private static class ScrollableRedButton extends RedButton {
		ScrollableRedButton(String label, int size) {
			super(label, size);
			hotArea.active = false;
			hotArea.killAndErase();
		}

		@Override
		public void update() {
			super.update();
			hotArea.active = false;
		}
	}

	private float panelLeft;
	private float panelWidth;
	private float listTop;
	private float listHeight;

	@Override
	public void create() {
		super.create();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_2, Assets.Music.THEME_1},
				new float[]{1, 1},
				false);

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

		IconTitle title = new IconTitle(Icons.TALENT.get(), "The Sanctuary");
		title.color(0xC8A96A);
		title.setSize(panelWidth - 20, 0);
		title.setPos(panelLeft, insets.top + 4);
		add(title);

		shardHeader = PixelScene.renderTextBlock(7);
		shardHeader.hardlight(0xD8C088);
		shardHeader.setPos(panelLeft, title.bottom() + 2);
		add(shardHeader);
		updateHeaderText();

		// 4 Tab Bar — positioned dynamically below shardHeader so wrapped text never overlaps
		String[] tabTitles = {"Relics", "Blessings", "Contracts", "Cosmetics"};
		float tabY = shardHeader.bottom() + 4;
		float tabW = (panelWidth - 6) / 4f;
		for (int i = 0; i < 4; i++) {
			final int idx = i;
			StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, tabTitles[i], landscape() ? 7 : 5) {
				@Override
				protected void onClick() {
					super.onClick();
					boolean tabChanged = selectedTab != idx;
					selectedTab = idx;
					Sample.INSTANCE.play(Assets.Sounds.CLICK);
					rebuildTabContent(tabChanged);
				}
			};
			btn.setRect(panelLeft + idx * (tabW + 2), tabY, tabW, 18);
			add(btn);
			tabButtons[i] = btn;
		}

		listTop = tabY + 21;
		listHeight = insets.top + usableH - listTop - 4;

		NinePatch listBg = Chrome.get(Chrome.Type.WINDOW);
		listBg.x = panelLeft - 2;
		listBg.y = listTop - 2;
		listBg.size(panelWidth + 4, listHeight + 4);
		add(listBg);

		content = new Component();
		scrollPane = new ScrollPane(content) {
			@Override
			public void onClick(float x, float y) {
				for (CardAction entry : cardActions) {
					if (entry.enabled && entry.action != null
							&& x >= entry.button.left() && x <= entry.button.right()
							&& y >= entry.button.top() && y <= entry.button.bottom()) {
						entry.action.run();
						return;
					}
				}
			}
		};
		add(scrollPane);
		scrollPane.setRect(panelLeft + 2, listTop + 2, panelWidth - 4, listHeight - 4);

		rebuildTabContent(true);
		fadeIn();
	}

	private void updateHeaderText() {
		SanctuaryProfile profile = SanctuaryProfile.get();
		int multPct = Math.round(profile.getContractShardMultiplier() * 100f);
		String summary = "Shards: " + profile.soulShards + "  |  Shard Rate: " + multPct + "%";
		SanctuaryManager.RunRewardSummary last = SanctuaryManager.getLastRunReward();
		if (last != null) {
			summary += "  (+" + last.shardsEarned + " last)";
		}
		shardHeader.text(summary, (int) panelWidth);
	}

	private void updateHeader() {
		updateHeaderText();
		for (int i = 0; i < 4; i++) {
			if (tabButtons[i] != null) {
				tabButtons[i].textColor(i == selectedTab ? Window.TITLE_COLOR : 0xAAAAAA);
			}
		}
	}

	private void rebuildTabContent(boolean resetScroll) {
		float prevScrollY = (!resetScroll && content != null && content.camera != null) ? content.camera.scroll.y : 0f;
		updateHeader();
		content.clear();
		cardActions.clear();

		float cw = panelWidth - 8;
		float y = 2;

		SanctuaryProfile profile = SanctuaryProfile.get();

		if (selectedTab == 0) {
			y = addSectionNote(y, cw,
					"Unlock Gothic Relics to add them to future dungeon drop tables. Unlocked: "
							+ profile.unlockedRelicIds.size() + "/" + GothicRelic.values().length);
			for (final GothicRelic relic : GothicRelic.values()) {
				boolean owned = profile.isRelicUnlocked(relic);
				String btnLabel = owned ? "UNLOCKED" : ("Unlock (" + relic.shardCost + " Shards)");
				y = addCard(y, cw, relic.title, relic.desc, btnLabel,
						!owned && profile.soulShards >= relic.shardCost, owned, () -> {
							if (profile.unlockRelic(relic)) {
								profile.saveToDisk();
								Sample.INSTANCE.play(Assets.Sounds.MASTERY);
								rebuildTabContent(false);
							}
						});
			}
		} else if (selectedTab == 1) {
			y = addSectionNote(y, cw,
					"Altar Blessings grant balanced side-grade pacts for your next descent (1 active at a time).");
			for (final AltarBlessing blessing : AltarBlessing.values()) {
				boolean unlocked = profile.isBlessingUnlocked(blessing);
				boolean active = blessing.id.equals(profile.activeBlessingId);
				String btnLabel;
				if (!unlocked) {
					btnLabel = "Unlock (" + blessing.shardCost + " Shards)";
				} else {
					btnLabel = active ? "ACTIVE (Tap to Remove)" : "Equip Pact";
				}
				boolean enabled = unlocked || profile.soulShards >= blessing.shardCost;
				y = addCard(y, cw, blessing.title, blessing.summary(), btnLabel, enabled, active, () -> {
					if (!unlocked) {
						if (profile.unlockBlessing(blessing)) {
							profile.saveToDisk();
							Sample.INSTANCE.play(Assets.Sounds.MASTERY);
							rebuildTabContent(false);
						}
					} else {
						profile.setActiveBlessing(blessing);
						profile.saveToDisk();
						Sample.INSTANCE.play(Assets.Sounds.CLICK);
						rebuildTabContent(false);
					}
				});
			}
		} else if (selectedTab == 2) {
			int multPct = Math.round(profile.getContractShardMultiplier() * 100f);
			y = addSectionNote(y, cw,
					"Bind Dark Contracts to raise run difficulty for +25% Soul Shards each. Current rate: " + multPct + "%.");
			for (final DarkContract contract : DarkContract.values()) {
				boolean active = profile.isContractActive(contract);
				String btnLabel = active ? "BOUND (+" + contract.bonusPercent + "%)" : "Bind Contract (+" + contract.bonusPercent + "%)";
				y = addCard(y, cw, contract.title, contract.desc, btnLabel, true, active, () -> {
					profile.toggleContract(contract);
					profile.saveToDisk();
					Sample.INSTANCE.play(active ? Assets.Sounds.CLICK : Assets.Sounds.CURSED);
					rebuildTabContent(false);
				});
			}
		} else {
			y = addSectionNote(y, cw,
					Billing.supportsBilling()
							? "Equip owned Gothic UI Themes, Cursed Order Hero Skins, and Supporter Portrait Frames."
							: "All Gothic UI Themes, Cursed Order Hero Skins, and Portrait Frames are unlocked free in this edition.");
			for (final UITheme theme : UITheme.values()) {
				boolean owned = ThemeManager.isThemeUnlocked(theme);
				boolean equipped = ThemeManager.activeTheme() == theme;
				String label = !owned ? "Visit Store (" + Billing.getFormattedPrice(theme.requiredSku) + ")"
						: (equipped ? "EQUIPPED" : "Equip Theme");
				y = addCard(y, cw, "Theme: " + theme.displayName,
						owned ? "Applies live gothic UI chrome across all menus and HUD."
								: "Purchasable in the Grimdescent Store (or All Themes Bundle).",
						label, true, equipped, () -> {
							if (owned) {
								ThemeManager.equipTheme(theme);
								Sample.INSTANCE.play(Assets.Sounds.CHARMS);
								ShatteredPixelDungeon.seamlessResetScene();
							} else {
								ShatteredPixelDungeon.switchNoFade(SupporterScene.class);
							}
						});
			}

			boolean skinsOwned = ThemeManager.isCursedOrderSkinOwned();
			boolean skinActive = "cursed_order".equals(profile.getEquippedSkin(HeroClass.WARRIOR));
			y = addCard(y, cw, "Hero Skins: Cursed Order",
					skinsOwned ? "Toggle the Cursed Order gothic hero armor tint across core classes."
							: "Unlock the Cursed Order Hero Skin Pack in the Grimdescent Store.",
					skinsOwned ? (skinActive ? "EQUIPPED (Tap to Revert)" : "Equip Cursed Order")
							: "Visit Store (" + Billing.getFormattedPrice(ProductSku.SKINS_CURSED_ORDER) + ")",
					true, skinActive, () -> {
						if (skinsOwned) {
							String next = skinActive ? "default" : "cursed_order";
							for (HeroClass hc : HeroClass.values()) {
								profile.setEquippedSkin(hc, next);
							}
							profile.saveToDisk();
							Sample.INSTANCE.play(Assets.Sounds.CHARMS);
							rebuildTabContent(false);
						} else {
							ShatteredPixelDungeon.switchNoFade(SupporterScene.class);
						}
					});

			ProductSku[] frames = {
					ProductSku.SUPPORTER_ACOLYTE,
					ProductSku.SUPPORTER_INQUISITOR,
					ProductSku.SUPPORTER_ARCHON
			};
			String[] freeFrameTitles = {
					"Frame: Bronze Acolyte",
					"Frame: Crimson Inquisitor",
					"Frame: Obsidian Archon"
			};
			String[] freeFrameDescs = {
					"Equips the Bronze Acolyte gilded portrait frame.",
					"Equips the Crimson Inquisitor portrait frame.",
					"Equips the Obsidian Archon gilded portrait frame."
			};
			for (int fIdx = 0; fIdx < frames.length; fIdx++) {
				final ProductSku frameSku = frames[fIdx];
				boolean owned = !Billing.supportsBilling() || Billing.isOwned(frameSku);
				boolean equipped = frameSku.productId.equals(profile.equippedFrameId);
				String frameTitle = Billing.supportsBilling() ? ("Frame: " + frameSku.displayName) : freeFrameTitles[fIdx];
				String frameDesc = Billing.supportsBilling() ? frameSku.description : freeFrameDescs[fIdx];
				y = addCard(y, cw, frameTitle, frameDesc,
						owned ? (equipped ? "EQUIPPED" : "Equip Frame")
								: "Visit Store (" + Billing.getFormattedPrice(frameSku) + ")",
						true, equipped, () -> {
							if (owned) {
								profile.equippedFrameId = equipped ? "none" : frameSku.productId;
								profile.saveToDisk();
								Sample.INSTANCE.play(Assets.Sounds.CHARMS);
								rebuildTabContent(false);
							} else {
								ShatteredPixelDungeon.switchNoFade(SupporterScene.class);
							}
						});
			}
		}

		content.setSize(cw, y + 6);
		scrollPane.scrollTo(0, resetScroll ? 0 : prevScrollY);
	}

	private float addSectionNote(float y, float w, String text) {
		RenderedTextBlock note = PixelScene.renderTextBlock(text, 6);
		note.maxWidth((int) w);
		note.hardlight(0xBBBBBB);
		note.setPos(0, y);
		content.add(note);
		return note.bottom() + 4;
	}

	private float addCard(float y, float w, String title, String body, String buttonLabel,
	                      boolean enabled, boolean highlighted, Runnable onAction) {
		RenderedTextBlock ttl = PixelScene.renderTextBlock(title, 7);
		ttl.maxWidth((int) w - 4);
		ttl.hardlight(highlighted ? 0xE6C46A : 0xFFFFFF);
		ttl.setPos(2, y + 2);
		content.add(ttl);

		RenderedTextBlock desc = PixelScene.renderTextBlock(body, 6);
		desc.maxWidth((int) w - 4);
		desc.hardlight(0xCCCCCC);
		desc.setPos(2, ttl.bottom() + 2);
		content.add(desc);

		ScrollableRedButton btn = new ScrollableRedButton(buttonLabel, 6);
		btn.enable(enabled);
		if (highlighted) {
			btn.textColor(Window.TITLE_COLOR);
		}
		btn.setRect(2, desc.bottom() + 3, w - 4, 16);
		content.add(btn);
		cardActions.add(new CardAction(btn, enabled, onAction));

		ColorBlock sep = new ColorBlock(w, 1, 0xFF3A2D3F);
		sep.x = 0;
		sep.y = btn.bottom() + 4;
		content.add(sep);

		return sep.y + 4;
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}
