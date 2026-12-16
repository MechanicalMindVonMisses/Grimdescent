/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.watabou.noosa.audio.Sample;

/**
 * Compact Level-Up & Stat Point Allocation window usable in both Portrait and Landscape.
 * Opens automatically on Hero level-up and can also be opened anytime from WndHero.
 */
public class WndLevelUp extends Window {

	private static final int WIDTH = 124;
	private static final int GAP = 3;

	private final Hero hero;
	private final Runnable onUpdated;

	private RenderedTextBlock pointsHeader;
	private RenderedTextBlock[] statLabels = new RenderedTextBlock[4];
	private RedButton[] plusButtons = new RedButton[4];
	private RedButton btnClose;

	public WndLevelUp(Hero hero) {
		this(hero, null);
	}

	public WndLevelUp(Hero hero, Runnable onUpdated) {
		super();
		this.hero = hero;
		this.onUpdated = onUpdated;

		IconTitle title = new IconTitle(
				HeroSprite.avatar(hero),
				"LEVEL " + hero.lvl + " ATTRIBUTES"
		);
		title.color(TITLE_COLOR);
		title.setRect(0, 0, WIDTH, 0);
		add(title);

		pointsHeader = PixelScene.renderTextBlock(6);
		pointsHeader.hardlight(0x66CCFF);
		pointsHeader.setPos(0, title.bottom() + 2);
		add(pointsHeader);

		float y = title.bottom() + 13;
		HeroRpgState.Stat[] stats = HeroRpgState.Stat.values();
		for (int i = 0; i < stats.length; i++) {
			final HeroRpgState.Stat stat = stats[i];
			final int idx = i;

			RenderedTextBlock lbl = PixelScene.renderTextBlock(6);
			lbl.maxWidth(WIDTH - 28);
			lbl.setPos(0, y);
			add(lbl);
			statLabels[i] = lbl;

			RedButton btn = new RedButton("+", 8) {
				@Override
				protected void onClick() {
					if (hero != null && hero.rpgState != null && hero.rpgState.allocateStat(stat, hero)) {
						Sample.INSTANCE.play(Assets.Sounds.CLICK);
						refresh();
						if (onUpdated != null) onUpdated.run();
					}
				}
			};
			btn.setRect(WIDTH - 24, y, 24, 16);
			add(btn);
			plusButtons[idx] = btn;

			y += 20;
		}

		btnClose = new RedButton("Later", 7) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnClose.setRect(0, y + 2, WIDTH, 16);
		add(btnClose);

		resize(WIDTH, (int) (btnClose.bottom() + 2));
		refresh();
	}

	private void refresh() {
		if (hero == null || hero.rpgState == null) return;
		HeroRpgState rpg = hero.rpgState;
		int unspent = rpg.getUnspentStatPoints();

		if (unspent > 0) {
			pointsHeader.text("Points: " + unspent + "  |  HP " + hero.HP + "/" + hero.HT + "  MP " + rpg.getMana() + "/" + rpg.getMaxMana());
			pointsHeader.hardlight(0xFFD866);
			btnClose.text("Later");
		} else {
			pointsHeader.text("0 Points  |  HP " + hero.HP + "/" + hero.HT + "  MP " + rpg.getMana() + "/" + rpg.getMaxMana());
			pointsHeader.hardlight(0x88EE88);
			btnClose.text("Done");
		}

		HeroRpgState.Stat[] stats = HeroRpgState.Stat.values();
		for (int i = 0; i < stats.length; i++) {
			HeroRpgState.Stat s = stats[i];
			int val = rpg.getStat(s);
			String shortBonus;
			switch (s) {
				case VITALITY: shortBonus = "+6 HP, +5% Heal"; break;
				case ARCANA:   shortBonus = "+8 MP, +8% Skill"; break;
				case MIGHT:    shortBonus = "+8% Dmg, +1 Acc"; break;
				case HASTE:
				default:       shortBonus = "-6% CD, +4% Crit"; break;
			}
			statLabels[i].text("_" + s.title + " (" + val + ")_\n" + shortBonus);
			plusButtons[i].enable(unspent > 0);
		}
	}
}
