/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.BattleSkill;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.HeroRpgState;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.input.GameAction;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;

/**
 * One class battle skill button (MP cost, cooldown countdown, long-press / right-click info).
 * Shared by the mobile {@link HandheldControlPad} and the Mixed/Full {@link com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar},
 * and bound to {@link SPDAction#SKILL_1}..{@link SPDAction#SKILL_3} so keyboards can cast too.
 */
public class SkillSlotButton extends Button {

	private int slotIndex;
	private NinePatch bg;
	private ItemSprite icon;
	private ColorBlock cdOverlay;
	private BitmapText mpText;
	private BitmapText tagText;
	private BitmapText cdText;

	private BattleSkill boundSkill;
	private int lastCooldown;
	private boolean lastHasMana;
	private boolean lastHeroAlive;
	private float baseAlpha;
	private float iconAlpha = 1f;

	public SkillSlotButton(int slotIndex) {
		super();
		this.slotIndex = slotIndex;
		bindSkillForHero();
	}

	@Override
	protected void createChildren() {
		super.createChildren();
		lastCooldown = -1;
		lastHasMana = true;
		lastHeroAlive = true;
		baseAlpha = 1f;
		hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;

		bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
		add(bg);

		cdOverlay = new ColorBlock(1, 1, 0xAA0A0810);
		cdOverlay.visible = false;
		add(cdOverlay);

		mpText = new BitmapText(PixelScene.pixelFont);
		mpText.scale.set(PixelScene.align(0.5f));
		add(mpText);

		tagText = new BitmapText(PixelScene.pixelFont);
		tagText.scale.set(PixelScene.align(0.5f));
		add(tagText);

		cdText = new BitmapText(PixelScene.pixelFont);
		cdText.hardlight(0xFFD866);
		cdText.visible = false;
		add(cdText);
	}

	public int slotIndex() {
		return slotIndex;
	}

	public BattleSkill boundSkill() {
		return boundSkill;
	}

	private void bindSkillForHero() {
		if (Dungeon.hero == null) return;
		BattleSkill skill = BattleSkill.skillForSlot(Dungeon.hero.heroClass, slotIndex);
		if (skill == null || skill == boundSkill) return;
		boundSkill = skill;

		if (icon != null) {
			remove(icon);
			icon.destroy();
		}
		icon = new ItemSprite(skill.iconSprite);
		icon.scale.set(0.75f);
		add(icon);
		// Ensure overlays & text stay above the icon
		bringToFront(cdOverlay);
		bringToFront(mpText);
		bringToFront(tagText);
		bringToFront(cdText);

		mpText.text(Integer.toString(skill.manaCost));
		tagText.text(skill.shortTag);
		layout();
		refreshVisuals(true);
	}

	@Override
	protected void layout() {
		super.layout();
		bg.x = x;
		bg.y = y;
		bg.size(width, height);

		cdOverlay.x = x + 1f;
		cdOverlay.y = y + 1f;
		cdOverlay.size(Math.max(1f, width - 2f), Math.max(1f, height - 2f));

		if (icon != null) {
			icon.x = x + (width - icon.width()) / 2f;
			icon.y = y + 2f;
			PixelScene.align(icon);
		}

		mpText.measure();
		mpText.x = x + 2f;
		mpText.y = y + 2f;
		PixelScene.align(mpText);

		tagText.measure();
		tagText.x = x + (width - tagText.width()) / 2f;
		tagText.y = y + height - tagText.height() - 1f;
		PixelScene.align(tagText);

		cdText.measure();
		cdText.x = x + (width - cdText.width()) / 2f;
		cdText.y = y + (height - cdText.height()) / 2f;
		PixelScene.align(cdText);
	}

	@Override
	public void update() {
		super.update();
		if (Dungeon.hero == null) return;
		if (boundSkill == null || boundSkill.heroClass != Dungeon.hero.heroClass) {
			bindSkillForHero();
		}
		refreshVisuals(false);
	}

	private void refreshVisuals(boolean force) {
		if (boundSkill == null || Dungeon.hero == null || Dungeon.hero.rpgState == null) return;
		HeroRpgState rpg = Dungeon.hero.rpgState;
		int cd = rpg.getCooldown(slotIndex);
		boolean hasMana = rpg.canSpendMana(boundSkill.manaCost);
		boolean alive = Dungeon.hero.isAlive();

		if (!force && cd == lastCooldown && hasMana == lastHasMana && alive == lastHeroAlive) {
			return;
		}
		lastCooldown = cd;
		lastHasMana = hasMana;
		lastHeroAlive = alive;

		boolean readyNow = alive && cd == 0 && hasMana;
		if (readyNow) {
			bg.hardlight(boundSkill.accentColor);
			iconAlpha = 1f;
			cdOverlay.visible = false;
			cdText.visible = false;
			tagText.visible = true;
			tagText.hardlight(0xF0ECF8);
			mpText.hardlight(0x66CCFF);
		} else if (cd > 0) {
			bg.hardlight(0x3C3846);
			iconAlpha = 0.35f;
			cdOverlay.visible = true;
			cdText.text(Integer.toString(cd));
			cdText.measure();
			cdText.x = x + (width - cdText.width()) / 2f;
			cdText.y = y + (height - cdText.height()) / 2f;
			PixelScene.align(cdText);
			cdText.visible = true;
			tagText.visible = false;
			mpText.hardlight(hasMana ? 0x6699CC : 0xCC5555);
		} else {
			// Out of mana (or the hero is dead)
			bg.hardlight(0x463B4C);
			iconAlpha = 0.45f;
			cdOverlay.visible = false;
			cdText.visible = false;
			tagText.visible = true;
			tagText.hardlight(0x9A92A8);
			mpText.hardlight(hasMana ? 0x6699CC : 0xFF5555);
		}
		applyAlpha();
	}

	private void applyAlpha() {
		float mult = (active ? 1f : 0.6f) * baseAlpha;
		bg.alpha(0.92f * mult);
		if (icon != null) icon.alpha(iconAlpha * mult);
		mpText.alpha(mult);
		tagText.alpha(mult);
		cdText.alpha(mult);
		cdOverlay.alpha(0.72f * baseAlpha);
	}

	public void setAlpha(float value) {
		baseAlpha = value;
		refreshVisuals(true);
	}

	public void enable(boolean value) {
		//this is Gizmo.active: while false update() no longer runs, so repaint now. Otherwise a
		// hero who just died keeps skills that look ready (accent colours, full-bright icons).
		active = value;
		refreshVisuals(true);
		applyAlpha();
	}

	@Override
	protected void onPointerDown() {
		bg.brightness(1.35f);
	}

	@Override
	protected void onPointerUp() {
		refreshVisuals(true);
	}

	@Override
	protected void onClick() {
		if (boundSkill == null || Dungeon.hero == null || !Dungeon.hero.ready || !Dungeon.hero.isAlive()) {
			return;
		}
		if (GameScene.cancel()) return;
		boundSkill.cast(Dungeon.hero);
		refreshVisuals(true);
	}

	@Override
	protected boolean onLongClick() {
		return showInfo();
	}

	@Override
	protected void onRightClick() {
		showInfo();
	}

	private boolean showInfo() {
		if (boundSkill != null && Dungeon.hero != null) {
			GameScene.show(new WndTitledMessage(
					new ItemSprite(boundSkill.iconSprite),
					boundSkill.title,
					boundSkill.tooltipInfo(Dungeon.hero)
			));
			return true;
		}
		return false;
	}

	@Override
	public GameAction keyAction() {
		return SPDAction.skillAction(slotIndex);
	}

	@Override
	protected String hoverText() {
		// Button appends the bound key, e.g. "Crimson Slash (8 MP) (V)"
		return boundSkill != null ? boundSkill.title + " (" + boundSkill.manaCost + " MP)" : null;
	}
}
