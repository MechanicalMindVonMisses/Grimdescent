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

/**
 * Placement of the battle skill bar in the Mixed/Full (interface size 1/2) toolbar.
 *
 * The large UI keeps the status pane, MP/Corruption bars and game log in the bottom-left
 * and the toolbar tools (search, wait, backpack, quickslots) right-aligned. The skill bar
 * goes inline, just left of the quickslots, when that space is free. Otherwise (narrow
 * screens such as a landscape tablet at its default 360-ish wide UI) it stacks above the
 * toolbar, right-aligned against the tag column (attack / loot / action / resume), like the
 * mobile pad's skills above wait/search/backpack. Right-aligned matters in the Full UI: with
 * the inventory pane open the toolbar sits just below the hero's row, and a bar over the
 * leftmost quickslots would hide the tiles right next to the hero.
 *
 * Pure arithmetic with no UI dependencies, so it can be unit-tested headlessly.
 */
public final class SkillBarLayout {

	/** Skill button size: as wide as a quickslot, as tall as the quickslot row. */
	public static final float BTN_W = 20f;
	public static final float BTN_H = 24f;
	public static final float GAP = 1f;
	/** Space kept between the skill bar and the toolbar tools or the reserved left area. */
	public static final float EDGE_GAP = 2f;
	/** Toolbar tools are 26px tall; quickslots (and inline skills) sit 2px below the toolbar top. */
	public static final float ROW_OFFSET = 2f;

	private SkillBarLayout() {}

	public static float barWidth(int slots) {
		return slots * BTN_W + Math.max(0, slots - 1) * GAP;
	}

	/**
	 * @param slots        number of skill buttons
	 * @param toolbarTop   top of the toolbar row
	 * @param toolsLeft    left edge of the leftmost visible toolbar tool
	 * @param reservedLeft nothing may start left of this: the status pane and the game log end here
	 * @param stackRight   a stacked bar ends here: left of the tag column, if the tags are on the right
	 */
	public static Placement place(int slots, float toolbarTop, float toolsLeft, float reservedLeft, float stackRight) {
		float w = barWidth(slots);
		float inlineLeft = toolsLeft - EDGE_GAP - w;
		if (inlineLeft >= reservedLeft) {
			return new Placement(inlineLeft, toolbarTop + ROW_OFFSET, w, true);
		}
		return new Placement(Math.max(reservedLeft, stackRight - w), toolbarTop - BTN_H - 1f, w, false);
	}

	public static final class Placement {
		public final float left;
		public final float top;
		public final float width;
		public final boolean inline;

		Placement(float left, float top, float width, boolean inline) {
			this.left = left;
			this.top = top;
			this.width = width;
			this.inline = inline;
		}

		public float right() {
			return left + width;
		}

		public float bottom() {
			return top + BTN_H;
		}

		/** Left edge of skill button {@code slot}. */
		public float buttonLeft(int slot) {
			return left + slot * (BTN_W + GAP);
		}
	}
}
