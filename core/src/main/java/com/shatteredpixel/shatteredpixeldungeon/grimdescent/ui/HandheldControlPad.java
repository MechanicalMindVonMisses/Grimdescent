/*
 * Grimdescent — Dark-Gothic Roguelike
 * Copyright (C) 2026 MechanicalMindVonMisses
 *
 * Based on Shattered Pixel Dungeon (GPLv3).
 */

package com.shatteredpixel.shatteredpixeldungeon.grimdescent.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.GooWarn;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HoldFast;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.HeroRpgState;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.watabou.input.GameAction;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

/**
 * Handheld / classic console-style control overlay for Grimdescent:
 * - Bottom-left: 4-way cardinal D-Pad (N/S/E/W strictly; zero diagonal movement).
 * - Bottom-right: Tactile Action Pad (Primary ATK/ACT button, Class Ability / Quickslots,
 *   Wait/Rest, Search/Examine, and Backpack).
 * Adapts cleanly to both Portrait and Landscape viewports with zero HUD overlap.
 */
public class HandheldControlPad extends Component {

	public static final int DIR_NONE  = -1;
	public static final int DIR_UP    = 0;
	public static final int DIR_RIGHT = 1;
	public static final int DIR_DOWN  = 2;
	public static final int DIR_LEFT  = 3;

	private static final int[] DIR_DX = {  0, +1,  0, -1 };
	private static final int[] DIR_DY = { -1,  0, +1,  0 };

	private static final float HOLD_INITIAL_DELAY = 0.19f;
	private static final float HOLD_REPEAT_DELAY  = 0.06f;

	private DPadWidget dpad;

	private PrimaryActionButton btnPrimary;
	private QuickSlotPad[] btnQuick;
	private SkillSlotButton[] btnSkills;
	private UtilityPadButton btnWait;
	private UtilityPadButton btnSearch;
	private InventoryPadButton btnInventory;
	private Toolbar.PickedUpItem pickedUp;

	public boolean examining;
	private boolean lastEnabled;

	private float controlsTopY;
	private float dpadRightX;
	private float actionPadLeftX;
	private float skillsLeftX;
	private float skillsTopY;

	private RectF safeInsets;

	private static HandheldControlPad instance;

	public HandheldControlPad() {
		super();
		instance = this;
		lastEnabled = true;
		safeInsets = new RectF();
	}

	@Override
	public synchronized void destroy() {
		super.destroy();
		if (instance == this) instance = null;
	}

	public void setInsets(RectF insets) {
		this.safeInsets = insets != null ? insets : new RectF();
		layout();
	}

	public float controlsTop() {
		return controlsTopY;
	}

	public float dpadRight() {
		return dpadRightX;
	}

	public float actionPadLeft() {
		return actionPadLeftX;
	}

	public float skillsLeft() {
		return skillsLeftX;
	}

	public float skillsTop() {
		return skillsTopY;
	}

	public void resetDPad() {
		if (dpad != null) {
			dpad.releaseDirection();
		}
	}

	public void pickup(Item item, int cell) {
		if (pickedUp != null && btnInventory != null) {
			pickedUp.reset(item, cell, btnInventory.centerX(), btnInventory.centerY());
		}
	}

	public void alpha(float value) {
		if (dpad != null) dpad.setAlpha(value);
		if (btnPrimary != null) btnPrimary.setAlpha(value);
		if (btnWait != null) btnWait.setAlpha(value);
		if (btnSearch != null) btnSearch.setAlpha(value);
		if (btnInventory != null) btnInventory.setAlpha(value);
		if (btnQuick != null) {
			for (QuickSlotPad q : btnQuick) {
				if (q != null) q.setAlpha(value);
			}
		}
		if (btnSkills != null) {
			for (SkillSlotButton s : btnSkills) {
				if (s != null) s.setAlpha(value);
			}
		}
	}

	/**
	 * Strictly maps a pointer offset (relX, relY) from the D-Pad center into one of the
	 * 4 cardinal directions (DIR_UP, DIR_RIGHT, DIR_DOWN, DIR_LEFT) or DIR_NONE inside deadzone.
	 * Mathematically impossible to produce diagonal movement.
	 */
	public static int resolveCardinalDirection(float relX, float relY, float deadzone) {
		float ax = Math.abs(relX);
		float ay = Math.abs(relY);
		if (ax < deadzone && ay < deadzone) {
			return DIR_NONE;
		}
		if (ax >= ay) {
			return relX > 0f ? DIR_RIGHT : DIR_LEFT;
		} else {
			return relY > 0f ? DIR_DOWN : DIR_UP;
		}
	}

	public static Point deltaForDirection(int dir) {
		if (dir < 0 || dir >= 4) return new Point(0, 0);
		return new Point(DIR_DX[dir], DIR_DY[dir]);
	}

	@Override
	protected void createChildren() {
		dpad = new DPadWidget();
		add(dpad);

		btnQuick = new QuickSlotPad[QuickSlot.SIZE];
		for (int i = 0; i < btnQuick.length; i++) {
			btnQuick[i] = new QuickSlotPad(i);
			add(btnQuick[i]);
		}

		btnSkills = new SkillSlotButton[HeroRpgState.SKILL_SLOTS];
		for (int i = 0; i < btnSkills.length; i++) {
			btnSkills[i] = new SkillSlotButton(i);
			add(btnSkills[i]);
		}

		btnPrimary = new PrimaryActionButton();
		add(btnPrimary);

		btnWait = new UtilityPadButton(176, 0, 16, 16) {
			@Override
			protected void onClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(false);
				}
			}

			@Override
			protected boolean onLongClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(true);
				}
				return true;
			}

			@Override
			public GameAction keyAction() {
				return SPDAction.WAIT;
			}

			@Override
			protected String hoverText() {
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "wait"));
			}
		};
		add(btnWait);

		// Hidden REST keybind button
		add(new Button() {
			@Override
			protected void onClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(true);
				}
			}

			@Override
			public GameAction keyAction() {
				return btnWait.active ? SPDAction.REST : null;
			}
		});

		// Hidden WAIT_OR_PICKUP keybind button
		add(new Button() {
			@Override
			protected void onClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					Dungeon.hero.waitOrPickup = true;
					if ((Dungeon.level.heaps.get(Dungeon.hero.pos) != null || Dungeon.hero.canSelfTrample())
							&& Dungeon.hero.handle(Dungeon.hero.pos)) {
						if (Dungeon.hero.hasTalent(Talent.HOLD_FAST)) {
							Buff.affect(Dungeon.hero, HoldFast.class).pos = Dungeon.hero.pos;
						}
						if (Dungeon.hero.hasTalent(Talent.PATIENT_STRIKE)) {
							Buff.affect(Dungeon.hero, Talent.PatientStrikeTracker.class).pos = Dungeon.hero.pos;
						}
						Dungeon.hero.next();
					} else {
						examining = false;
						Dungeon.hero.rest(false);
					}
				}
			}

			@Override
			public GameAction keyAction() {
				return btnWait.active ? SPDAction.WAIT_OR_PICKUP : null;
			}
		});

		btnSearch = new UtilityPadButton(192, 0, 16, 16) {
			@Override
			protected void onClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready) {
					if (!examining && !GameScene.cancel()) {
						GameScene.selectCell(informer);
						examining = true;
					} else if (examining) {
						informer.onSelect(null);
						Dungeon.hero.search(true);
					}
				}
			}

			@Override
			protected boolean onLongClick() {
				if (Dungeon.hero != null && Dungeon.hero.ready) {
					examining = false;
					Dungeon.hero.search(true);
				}
				return true;
			}

			@Override
			public GameAction keyAction() {
				return SPDAction.EXAMINE;
			}

			@Override
			protected String hoverText() {
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "examine"));
			}
		};
		add(btnSearch);

		btnInventory = new InventoryPadButton();
		add(btnInventory);

		pickedUp = new Toolbar.PickedUpItem();
		add(pickedUp);
	}

	@Override
	protected void layout() {
		if (width <= 0 || height <= 0) return;
		if (safeInsets == null) safeInsets = new RectF();

		boolean isLandscape = PixelScene.landscape();
		float leftSafe = x + safeInsets.left;
		float rightSafe = x + width - safeInsets.right;
		float bottomSafe = y + height - safeInsets.bottom;
		float usableWidth = rightSafe - leftSafe;

		float marginX = isLandscape ? 6f : (usableWidth < 142f ? 2f : 4f);
		float marginBottom = 4f;

		// Bottom-left 4-way D-Pad (strictly orthogonal cross)
		float armSize = (!isLandscape && usableWidth < 142f) ? 17f : 18f;
		float dpadSize = armSize * 3f;
		float dpadX = leftSafe + marginX;
		float dpadY = bottomSafe - marginBottom - dpadSize;
		dpad.setRect(dpadX, dpadY, dpadSize, dpadSize);
		dpadRightX = dpad.right();

		// Bottom-right Action Pad
		float padRight = rightSafe - marginX;
		float gap = 2f;

		// Bottom row: [Slot2 (landscape)] [Slot1] [Slot0 / B] [Primary ATK/ACT / A]
		float primarySize = 26f;
		float slot0Size = 22f;
		float slotOtherSize = usableWidth >= 142f ? 21f : 20f;

		float primaryX = padRight - primarySize;
		float primaryY = bottomSafe - marginBottom - primarySize;
		btnPrimary.setRect(primaryX, primaryY, primarySize, primarySize);

		float slot0X = primaryX - gap - slot0Size;
		float slot0Y = bottomSafe - marginBottom - slot0Size - 1f;
		btnQuick[0].visible = true;
		btnQuick[0].setRect(slot0X, slot0Y, slot0Size, slot0Size);

		float slot1X = slot0X - gap - slotOtherSize;
		float slot1Y = bottomSafe - marginBottom - slotOtherSize - 1f;
		btnQuick[1].visible = true;
		btnQuick[1].setRect(slot1X, slot1Y, slotOtherSize, slotOtherSize);

		int visibleSlots = 2;
		float bottomRowLeft = slot1X;

		for (int i = 2; i < btnQuick.length; i++) {
			btnQuick[i].visible = false;
			btnQuick[i].setRect(0, y + height + 20, 0, 0);
		}
		QuickSlotButton.lastVisible = visibleSlots;

		// Top row of right Action Pad: [Wait] [Search] [Backpack]
		float topRowH = 22f;
		float topRowY = primaryY - 4f - topRowH;
		float bagW = 24f;
		float utilW = 20f;

		float bagX = padRight - bagW;
		btnInventory.setRect(bagX, topRowY, bagW, topRowH);

		float searchX = bagX - gap - utilW;
		btnSearch.setRect(searchX, topRowY, utilW, topRowH);

		float waitX = searchX - gap - utilW;
		btnWait.setRect(waitX, topRowY, utilW, topRowH);

		actionPadLeftX = Math.min(bottomRowLeft, waitX);

		// 3 Class Battle Skill buttons
		float skillW = (!isLandscape && usableWidth < 142f) ? 20f : 22f;
		float skillH = 22f;
		float skillTotalW = skillW * HeroRpgState.SKILL_SLOTS + gap * (HeroRpgState.SKILL_SLOTS - 1);

		if (isLandscape) {
			// Landscape: dock 3 skills cleanly to the left of the Right Action Pad along bottom edge
			float skStartX = actionPadLeftX - 5f - skillTotalW;
			float skY = bottomSafe - marginBottom - skillH - 1f;
			for (int i = 0; i < btnSkills.length; i++) {
				btnSkills[i].setRect(skStartX + i * (skillW + gap), skY, skillW, skillH);
			}
			skillsLeftX = skStartX;
			skillsTopY = skY;
			controlsTopY = Math.min(dpad.top(), topRowY);
		} else {
			// Portrait: stack 3 skills cleanly directly above Wait / Search / Backpack
			float skStartX = padRight - skillTotalW;
			float skY = topRowY - 3f - skillH;
			for (int i = 0; i < btnSkills.length; i++) {
				btnSkills[i].setRect(skStartX + i * (skillW + gap), skY, skillW, skillH);
			}
			skillsLeftX = skStartX;
			skillsTopY = skY;
			controlsTopY = Math.min(dpad.top(), skY);
		}
	}

	@Override
	public void update() {
		super.update();

		if (Dungeon.hero == null) return;

		boolean enabledNow = Dungeon.hero.ready && Dungeon.hero.isAlive();
		if (lastEnabled != enabledNow) {
			lastEnabled = enabledNow;
			btnWait.enable(enabledNow);
			btnSearch.enable(enabledNow);
			btnPrimary.enable(enabledNow);
			btnInventory.enable(enabledNow || !Dungeon.hero.isAlive());
			for (QuickSlotPad q : btnQuick) {
				q.enable(enabledNow && q.visible);
			}
			if (btnSkills != null) {
				for (SkillSlotButton s : btnSkills) {
					if (s != null) s.enable(enabledNow);
				}
			}
		}
		if (!Dungeon.hero.isAlive()) {
			btnInventory.enable(true);
		}
	}

	private static final CellSelector.Listener informer = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer cell) {
			if (instance != null) {
				instance.examining = false;
				GameScene.examineCell(cell);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(Toolbar.class, "examine_prompt");
		}
	};

	// =========================================================================
	// 4-Directional Handheld D-Pad (Strictly N / S / E / W — Zero Diagonals)
	// =========================================================================
	private static class DPadWidget extends Component {

		private static final int COLOR_OUTLINE     = 0xCC4A4252;
		private static final int COLOR_HOUSING     = 0xDC16131C;
		private static final int COLOR_ARM_IDLE    = 0xE025202E;
		private static final int COLOR_ARM_PRESSED = 0xEE7A1E28;
		private static final int COLOR_CENTER_WELL = 0xE6100D16;
		private static final int COLOR_CENTER_DOT  = 0xAA3B3345;
		private static final int ARROW_IDLE_TINT   = 0xD4CEDC;
		private static final int ARROW_PRESS_TINT  = 0xFFD866;

		private ColorBlock borderH, borderV;
		private ColorBlock bodyH, bodyV;
		private ColorBlock centerWell, centerDot;
		private ColorBlock[] armFills;
		private Image[] armArrows;
		private PointerArea touchArea;

		private int activeDir;
		private float holdTimer;
		private boolean initialStepTaken;
		private boolean holdHaltedByHazard;
		private float baseAlpha;

		@Override
		protected void createChildren() {
			activeDir = DIR_NONE;
			holdTimer = 0f;
			initialStepTaken = false;
			baseAlpha = 1f;
			armFills = new ColorBlock[4];
			armArrows = new Image[4];

			borderH = new ColorBlock(1, 1, COLOR_OUTLINE);
			borderV = new ColorBlock(1, 1, COLOR_OUTLINE);
			bodyH = new ColorBlock(1, 1, COLOR_HOUSING);
			bodyV = new ColorBlock(1, 1, COLOR_HOUSING);
			add(borderH);
			add(borderV);
			add(bodyH);
			add(bodyV);

			for (int i = 0; i < 4; i++) {
				armFills[i] = new ColorBlock(1, 1, COLOR_ARM_IDLE);
				add(armFills[i]);
			}

			centerWell = new ColorBlock(1, 1, COLOR_CENTER_WELL);
			centerDot = new ColorBlock(1, 1, COLOR_CENTER_DOT);
			add(centerWell);
			add(centerDot);

			// Icons.CHEVRON points UP at 0 deg; positive angle rotates clockwise in Noosa
			float[] angles = { 0f, 90f, 180f, 270f };
			for (int i = 0; i < 4; i++) {
				Image arrow = Icons.CHEVRON.get();
				arrow.originToCenter();
				arrow.angle = angles[i];
				arrow.scale.set(0.72f);
				arrow.hardlight(ARROW_IDLE_TINT);
				armArrows[i] = arrow;
				add(arrow);
			}

			touchArea = new PointerArea(0, 0, 0, 0) {
				@Override
				protected void onPointerDown(PointerEvent event) {
					if (GameScene.interfaceBlockingHero()) {
						releaseDirection();
						return;
					}
					int dir = resolveEventDirection(event);
					if (dir != DIR_NONE) {
						GameScene.resetCardinalStep();
						setActiveDirection(dir, true);
					}
				}

				@Override
				protected void onDrag(PointerEvent event) {
					if (GameScene.interfaceBlockingHero()) {
						releaseDirection();
						return;
					}
					int dir = resolveEventDirection(event);
					if (dir != activeDir) {
						if (dir != DIR_NONE) {
							GameScene.resetCardinalStep();
						}
						setActiveDirection(dir, dir != DIR_NONE);
					}
				}

				@Override
				protected void onPointerUp(PointerEvent event) {
					releaseDirection();
				}
			};
			touchArea.blockLevel = PointerArea.ALWAYS_BLOCK;
			add(touchArea);
		}

		private int resolveEventDirection(PointerEvent event) {
			if (event == null || camera() == null) return DIR_NONE;
			PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
			float cx = x + width / 2f;
			float cy = y + height / 2f;
			return resolveCardinalDirection(p.x - cx, p.y - cy, 4f);
		}

		private void setActiveDirection(int dir, boolean triggerNow) {
			activeDir = dir;
			updateArmVisuals();

			holdHaltedByHazard = false;
			if (dir == DIR_NONE) {
				holdTimer = 0f;
				initialStepTaken = false;
				return;
			}

			if (triggerNow) {
				initialStepTaken = tryStep(dir);
				holdTimer = HOLD_INITIAL_DELAY;
			}
		}

		public void releaseDirection() {
			if (activeDir != DIR_NONE) {
				activeDir = DIR_NONE;
				holdTimer = 0f;
				initialStepTaken = false;
				GameScene.resetCardinalStep();
				updateArmVisuals();
			}
		}

		private boolean heldStepIntoHazard(int dir) {
			if (dir == DIR_NONE || Dungeon.hero == null || Dungeon.level == null) return false;
			int w = Dungeon.level.width();
			int tx = Dungeon.hero.pos % w + DIR_DX[dir];
			int ty = Dungeon.hero.pos / w + DIR_DY[dir];
			if (tx < 0 || ty < 0 || tx >= w || ty >= Dungeon.level.height()) return false;
			return isVisibleHazard(tx + ty * w);
		}

		private boolean tryStep(int dir) {
			if (dir == DIR_NONE || Dungeon.hero == null || !Dungeon.hero.isAlive()) {
				return false;
			}
			if (!Dungeon.hero.ready || GameScene.interfaceBlockingHero()) {
				return false;
			}
			return GameScene.stepCardinal(DIR_DX[dir], DIR_DY[dir]);
		}

		@Override
		public void update() {
			super.update();

			if (activeDir == DIR_NONE) return;

			if (Dungeon.hero == null || !Dungeon.hero.isAlive() || GameScene.interfaceBlockingHero()) {
				releaseDirection();
				return;
			}

			if (!initialStepTaken && Dungeon.hero.ready) {
				initialStepTaken = tryStep(activeDir);
				holdTimer = HOLD_INITIAL_DELAY;
				return;
			}

			if (holdTimer > 0f) {
				holdTimer -= Game.elapsed;
			}
			if (holdTimer <= 0f && Dungeon.hero.ready && !holdHaltedByHazard) {
				// Auto-repeat never walks the hero into a visible hazard (fire, gas, traps, chasms).
				// A fresh press still steps in deliberately, exactly like upstream single-step movement.
				if (heldStepIntoHazard(activeDir)) {
					holdHaltedByHazard = true;
					GLog.w("Held step stopped at a hazard. Press again to step in.");
					return;
				}
				if (tryStep(activeDir)) {
					holdTimer = HOLD_REPEAT_DELAY;
				}
			}
		}

		private void updateArmVisuals() {
			for (int i = 0; i < 4; i++) {
				boolean pressed = (i == activeDir);
				armFills[i].color(pressed ? COLOR_ARM_PRESSED : COLOR_ARM_IDLE);
				armFills[i].alpha((pressed ? 0.94f : 0.86f) * baseAlpha);
				armArrows[i].hardlight(pressed ? ARROW_PRESS_TINT : ARROW_IDLE_TINT);
				armArrows[i].alpha((pressed ? 1.0f : 0.88f) * baseAlpha);
			}
		}

		public void setAlpha(float value) {
			baseAlpha = value;
			borderH.alpha(0.8f * value);
			borderV.alpha(0.8f * value);
			bodyH.alpha(0.86f * value);
			bodyV.alpha(0.86f * value);
			centerWell.alpha(0.9f * value);
			centerDot.alpha(0.75f * value);
			updateArmVisuals();
		}

		@Override
		protected void layout() {
			float arm = width / 3f;
			float pad = 1f;

			// Cross outer border
			borderH.size(width, arm);
			borderH.x = x;
			borderH.y = y + arm;

			borderV.size(arm, height);
			borderV.x = x + arm;
			borderV.y = y;

			// Cross inner housing
			bodyH.size(width - 2f, arm - 2f);
			bodyH.x = x + 1f;
			bodyH.y = y + arm + 1f;

			bodyV.size(arm - 2f, height - 2f);
			bodyV.x = x + arm + 1f;
			bodyV.y = y + 1f;

			// 4 Cardinal arm plates (UP, RIGHT, DOWN, LEFT)
			float inner = arm - 2f * pad;
			float[] ax = { x + arm + pad, x + 2f * arm + pad, x + arm + pad, x + pad };
			float[] ay = { y + pad,       y + arm + pad,      y + 2f * arm + pad, y + arm + pad };

			for (int i = 0; i < 4; i++) {
				armFills[i].size(inner, inner);
				armFills[i].x = ax[i];
				armFills[i].y = ay[i];

				Image arrow = armArrows[i];
				arrow.x = ax[i] + (inner - arrow.width()) / 2f;
				arrow.y = ay[i] + (inner - arrow.height()) / 2f;
				PixelScene.align(arrow);
			}

			// Recessed center hub
			float wellSize = arm - 4f;
			centerWell.size(wellSize, wellSize);
			centerWell.x = x + arm + 2f;
			centerWell.y = y + arm + 2f;

			float dotSize = 4f;
			centerDot.size(dotSize, dotSize);
			centerDot.x = x + (width - dotSize) / 2f;
			centerDot.y = y + (height - dotSize) / 2f;

			// Forgiving touch hit area covering the full cross + 2px outer margin
			touchArea.x = x - 2f;
			touchArea.y = y - 2f;
			touchArea.width = width + 4f;
			touchArea.height = height + 4f;

			updateArmVisuals();
		}
	}

	// =========================================================================
	// Primary Action / Attack ("A") Button
	// =========================================================================
	private static class PrimaryActionButton extends Button {

		private enum State { IDLE, ATTACK, INTERACT }

		private NinePatch bg;
		private Image iconSword;
		private Image iconInteract;
		private Image iconIdle;
		private BitmapText label;

		private State state;
		private Mob attackCandidate;
		private int interactCell;
		private boolean useActionIndicator;
		private float baseAlpha;

		@Override
		protected void createChildren() {
			super.createChildren();
			state = State.IDLE;
			interactCell = -1;
			baseAlpha = 1f;
			hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			add(bg);

			iconSword = new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD);
			iconSword.scale.set(0.85f);
			add(iconSword);

			iconInteract = Icons.ENTER.get();
			iconInteract.scale.set(0.75f);
			add(iconInteract);

			iconIdle = Icons.TARGET.get();
			iconIdle.scale.set(0.75f);
			add(iconIdle);

			label = new BitmapText("ACT", PixelScene.pixelFont);
			label.measure();
			add(label);

			applyVisualState();
		}

		@Override
		protected void layout() {
			super.layout();
			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			label.measure();
			label.x = x + (width - label.width()) / 2f;
			label.y = y + height - label.height() - 2f;
			PixelScene.align(label);

			float iconAreaH = height - label.height() - 3f;
			centerIcon(iconSword, iconAreaH);
			centerIcon(iconInteract, iconAreaH);
			centerIcon(iconIdle, iconAreaH);
		}

		private void centerIcon(Image img, float areaH) {
			if (img == null) return;
			img.x = x + (width - img.width()) / 2f;
			img.y = y + 2f + (areaH - img.height()) / 2f;
			PixelScene.align(img);
		}

		@Override
		public void update() {
			super.update();
			refreshContext();
		}

		private void refreshContext() {
			attackCandidate = null;
			interactCell = -1;
			useActionIndicator = false;

			if (Dungeon.hero == null || Dungeon.level == null || !Dungeon.hero.isAlive()) {
				setState(State.IDLE);
				return;
			}

			// 1. Check enemies in melee / attack range (prefer cardinally adjacent, then closest)
			int bestDist = Integer.MAX_VALUE;
			boolean bestCardinal = false;
			int visible = Dungeon.hero.visibleEnemies();
			for (int i = 0; i < visible; i++) {
				Mob mob = Dungeon.hero.visibleEnemy(i);
				if (mob != null && mob.isAlive() && Dungeon.hero.canAttack(mob)) {
					boolean cardinal = Dungeon.level.cardinallyAdjacent(Dungeon.hero.pos, mob.pos);
					int dist = Dungeon.level.distance(Dungeon.hero.pos, mob.pos);
					if (attackCandidate == null
							|| (cardinal && !bestCardinal)
							|| (cardinal == bestCardinal && dist < bestDist)) {
						attackCandidate = mob;
						bestCardinal = cardinal;
						bestDist = dist;
					}
				}
			}

			if (attackCandidate != null) {
				setState(State.ATTACK);
				return;
			}

			// 2. Check standing on item or stairs
			int heroPos = Dungeon.hero.pos;
			if (Dungeon.level.heaps.get(heroPos) != null) {
				interactCell = heroPos;
				setState(State.INTERACT);
				return;
			}
			LevelTransition trans = Dungeon.level.getTransition(heroPos);
			if (!Dungeon.level.locked && trans != null
					&& !(Dungeon.depth == 1
					&& trans.type == LevelTransition.Type.REGULAR_ENTRANCE
					&& Dungeon.hero.belongings.getItem(Amulet.class) == null)) {
				interactCell = heroPos;
				setState(State.INTERACT);
				return;
			}

			// 3. Check adjacent chests, locked doors, NPCs, alchemy pots, or nearby safe items
			interactCell = findNearbyInteractable(heroPos);
			if (interactCell != -1) {
				setState(State.INTERACT);
				return;
			}

			// 4. Class action indicator (e.g. Duelist weapon ability / Cleric / Rogue)
			if (ActionIndicator.action != null) {
				useActionIndicator = true;
				setState(State.INTERACT);
				return;
			}

			setState(State.IDLE);
		}

		private int findNearbyInteractable(int heroPos) {
			int w = Dungeon.level.width();
			int len = Dungeon.level.length();

			// Prefer cardinal neighbors first, then diagonal neighbors
			int[][] rings = { PathFinder.NEIGHBOURS4, PathFinder.NEIGHBOURS8 };
			for (int[] ring : rings) {
				for (int ofs : ring) {
					int c = heroPos + ofs;
					if (c < 0 || c >= len) continue;
					if (Math.abs((c % w) - (heroPos % w)) > 1) continue;

					Char ch = Actor.findChar(c);
					if (ch instanceof Mob && ((Mob) ch).heroShouldInteract()
							&& (Dungeon.level.heroFOV[c] || Char.hasProp(ch, Char.Property.OBJECT))) {
						return c;
					}
					Heap heap = Dungeon.level.heaps.get(c);
					if (heap != null && heap.type != Heap.Type.HEAP) {
						return c;
					}
					int t = Dungeon.level.map[c];
					if (t == Terrain.LOCKED_DOOR || t == Terrain.HERO_LKD_DR
							|| t == Terrain.CRYSTAL_DOOR || t == Terrain.LOCKED_EXIT
							|| t == Terrain.ALCHEMY) {
						return c;
					}
				}
			}
			// Safe cardinal floor item pickup
			if (Dungeon.hero.visibleEnemies() == 0) {
				for (int ofs : PathFinder.NEIGHBOURS4) {
					int c = heroPos + ofs;
					if (c < 0 || c >= len) continue;
					if (Math.abs((c % w) - (heroPos % w)) > 1) continue;
					if (Dungeon.level.heaps.get(c) != null) {
						return c;
					}
				}
			}
			return -1;
		}

		private void setState(State next) {
			if (state != next) {
				state = next;
				applyVisualState();
			}
		}

		private void applyVisualState() {
			iconSword.visible = (state == State.ATTACK);
			iconInteract.visible = (state == State.INTERACT);
			iconIdle.visible = (state == State.IDLE);

			switch (state) {
				case ATTACK:
					bg.hardlight(0xD83A44);
					label.text("ATK");
					label.hardlight(0xFFD8D8);
					break;
				case INTERACT:
					bg.hardlight(0xC89834);
					label.text("ACT");
					label.hardlight(0xFFF0B8);
					break;
				case IDLE:
				default:
					bg.hardlight(0x6B6478);
					label.text("ACT");
					label.hardlight(0xD4CEDC);
					break;
			}
			label.measure();
			label.x = x + (width - label.width()) / 2f;
			PixelScene.align(label);
			applyAlpha();
		}

		private void applyAlpha() {
			float mult = active ? baseAlpha : 0.45f * baseAlpha;
			bg.alpha(0.92f * mult);
			iconSword.alpha(mult);
			iconInteract.alpha(mult);
			iconIdle.alpha(0.85f * mult);
			label.alpha(mult);
		}

		public void setAlpha(float value) {
			baseAlpha = value;
			applyAlpha();
		}

		public void enable(boolean value) {
			active = value;
			applyAlpha();
		}

		@Override
		protected void onPointerDown() {
			bg.brightness(1.4f);
		}

		@Override
		protected void onPointerUp() {
			applyVisualState();
		}

		@Override
		protected void onClick() {
			if (Dungeon.hero == null || !Dungeon.hero.ready || !Dungeon.hero.isAlive()) return;
			if (GameScene.cancel()) return;

			refreshContext();

			if (attackCandidate != null) {
				if (Dungeon.hero.handle(attackCandidate.pos)) {
					Dungeon.hero.next();
				}
			} else if (interactCell != -1) {
				if (interactCell == Dungeon.hero.pos) {
					Dungeon.hero.waitOrPickup = true;
				}
				if (Dungeon.hero.handle(interactCell)) {
					Dungeon.hero.next();
				}
			} else if (useActionIndicator && ActionIndicator.action != null) {
				ActionIndicator.action.doAction();
			} else if (Dungeon.hero.canSelfTrample() && Dungeon.hero.handle(Dungeon.hero.pos)) {
				Dungeon.hero.next();
			} else {
				Dungeon.hero.rest(false);
			}
		}

		@Override
		protected boolean onLongClick() {
			if (Dungeon.hero != null && Dungeon.hero.ready && Dungeon.hero.isAlive() && !GameScene.cancel()) {
				Dungeon.hero.rest(true);
				return true;
			}
			return false;
		}
	}

	// =========================================================================
	// Quickslot Wrapper ("B" / Class Ability & Secondary Slots)
	// =========================================================================
	private static class QuickSlotPad extends Component {

		private NinePatch bg;
		private QuickSlotButton slot;
		private PointerArea blocker;
		private final int slotNum;

		public QuickSlotPad(int slotNum) {
			super();
			this.slotNum = slotNum;
			slot = new QuickSlotButton(slotNum);
			add(slot);
		}

		@Override
		protected void createChildren() {
			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			bg.hardlight(0x7C728A);
			add(bg);

			blocker = new PointerArea(0, 0, 0, 0);
			blocker.blockLevel = PointerArea.ALWAYS_BLOCK;
			add(blocker);
		}

		@Override
		protected void layout() {
			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			blocker.x = x;
			blocker.y = y;
			blocker.width = width;
			blocker.height = height;

			if (slot != null) {
				slot.setRect(x + 1, y + 1, Math.max(0, width - 2), Math.max(0, height - 2));
				slot.slotMargins(2, 2, 2, 2);
			}
		}

		public void setAlpha(float value) {
			bg.alpha(0.9f * value);
			if (slot != null) slot.alpha(value);
		}

		public void enable(boolean value) {
			active = value && visible;
			if (slot != null) slot.enable(value && visible);
			bg.alpha(value ? 0.9f : 0.45f);
		}
	}

	// =========================================================================
	// Utility Buttons (Wait / Search)
	// =========================================================================
	private static class UtilityPadButton extends Button {

		private NinePatch bg;
		private Image icon;
		private float baseAlpha;

		public UtilityPadButton(int u, int v, int iw, int ih) {
			super();
			icon = new Image(Assets.Interfaces.TOOLBAR);
			icon.frame(u, v, iw, ih);
			add(icon);
		}

		@Override
		protected void createChildren() {
			super.createChildren();
			baseAlpha = 1f;
			hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			bg.hardlight(0x6D667A);
			add(bg);
		}

		@Override
		protected void layout() {
			super.layout();
			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			if (icon != null) {
				icon.x = x + (width - icon.width()) / 2f;
				icon.y = y + (height - icon.height()) / 2f;
				PixelScene.align(icon);
			}
		}

		public void setAlpha(float value) {
			baseAlpha = value;
			bg.alpha(0.88f * value);
			if (icon != null) icon.alpha((active ? 1f : 0.4f) * value);
		}

		public void enable(boolean value) {
			active = value;
			if (icon != null) icon.alpha((value ? 1f : 0.4f) * baseAlpha);
		}

		@Override
		protected void onPointerDown() {
			bg.brightness(1.4f);
		}

		@Override
		protected void onPointerUp() {
			bg.resetColor();
			bg.hardlight(0x6D667A);
		}
	}

	// =========================================================================
	// Backpack / Inventory Pad Button
	// =========================================================================
	private static class InventoryPadButton extends Button {

		private NinePatch bg;
		private Image icon;
		private BitmapText goldText;
		private int lastGold;
		private float baseAlpha;

		@Override
		protected void createChildren() {
			super.createChildren();
			lastGold = -1;
			baseAlpha = 1f;
			hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			bg.hardlight(0x7B6C82);
			add(bg);

			icon = Icons.BACKPACK_LRG.get();
			icon.scale.set(0.72f);
			add(icon);

			goldText = new BitmapText(PixelScene.pixelFont);
			goldText.hardlight(0xFFFF66);
			add(goldText);
		}

		@Override
		protected void layout() {
			super.layout();
			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			icon.x = x + (width - icon.width()) / 2f;
			icon.y = y + 1.5f;
			PixelScene.align(icon);

			updateGoldLayout();
		}

		private void updateGoldLayout() {
			goldText.measure();
			goldText.x = x + (width - goldText.width()) / 2f;
			goldText.y = y + height - goldText.height() - 1f;
			PixelScene.align(goldText);
		}

		@Override
		public void update() {
			super.update();
			if (Dungeon.gold != lastGold) {
				lastGold = Dungeon.gold;
				goldText.text(Integer.toString(lastGold));
				updateGoldLayout();
			}
		}

		public void setAlpha(float value) {
			baseAlpha = value;
			bg.alpha(0.9f * value);
			icon.alpha(value);
			goldText.alpha(value);
		}

		public void enable(boolean value) {
			active = value;
			icon.alpha((value ? 1f : 0.45f) * baseAlpha);
		}

		@Override
		protected void onPointerDown() {
			bg.brightness(1.4f);
		}

		@Override
		protected void onPointerUp() {
			bg.resetColor();
			bg.hardlight(0x7B6C82);
		}

		@Override
		protected void onClick() {
			if (Dungeon.hero != null && (Dungeon.hero.ready || !Dungeon.hero.isAlive())) {
				if (!GameScene.cancel()) {
					GameScene.show(new WndBag(Dungeon.hero.belongings.backpack));
				}
			}
		}

		@Override
		public GameAction keyAction() {
			return SPDAction.INVENTORY;
		}

		@Override
		protected String hoverText() {
			return Messages.titleCase(Messages.get(WndKeyBindings.class, "inventory"));
		}
	}

	private static final Class<?>[] HARMFUL_BLOBS = {
			Fire.class, Inferno.class, Blizzard.class, Electricity.class,
			ToxicGas.class, CorrosiveGas.class, ConfusionGas.class, ParalyticGas.class,
			StenchGas.class, GooWarn.class, MagicalFireRoom.EternalFire.class
	};

	/**
	 * True when the hero can see a cell that would hurt or trap them: a revealed trap, a chasm,
	 * or a harmful blob (fire, magical fire, gases, lightning). Used to stop D-Pad auto-repeat.
	 */
	public static boolean isVisibleHazard(int cell) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		if (!Dungeon.level.heroFOV[cell]) return false;
		if (Dungeon.level.avoid[cell] || Dungeon.level.pit[cell]) return true;
		for (Class<?> c : HARMFUL_BLOBS) {
			Blob b = Dungeon.level.blobs.get(c);
			if (b != null && b.volume > 0 && b.cur != null && b.cur[cell] > 0) return true;
		}
		return false;
	}
}
