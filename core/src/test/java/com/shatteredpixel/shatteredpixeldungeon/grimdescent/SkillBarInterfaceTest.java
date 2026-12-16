package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.rpg.HeroRpgState;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.ui.SkillBarLayout;
import com.watabou.input.GameAction;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Battle skills must be usable in every interface size: the mobile HandheldControlPad (size 0)
 * and the Mixed/Full Toolbar (sizes 1/2, tablets and desktop), with mouse, touch and keyboard.
 */
public class SkillBarInterfaceTest {

	// Large-UI geometry, in UI-camera pixels (see Toolbar.layout and StatusPane.layout, large = true)
	private static final float TOOLBAR_H = 26f;        // search / wait / backpack tools
	private static final float TOOLS_W = 64f + 111f;   // 3 tools (24+20+20) + 6 quickslots (20+18*4+19)
	private static final float INVENTORY_PANE_H = 82f; // InventoryPane.HEIGHT, Full UI only
	private static final float STATUS_AND_LOG_RIGHT = 172f; // status pane + busy arc (~170), game log (160)
	private static final float TAG_W = 24f;            // attack/loot/action/resume tags on the right edge

	@Test
	void everySkillSlotHasItsOwnKeyAction() {
		Set<GameAction> seen = new HashSet<>();
		for (int slot = 0; slot < HeroRpgState.SKILL_SLOTS; slot++) {
			GameAction action = SPDAction.skillAction(slot);
			assertNotNull(action, "skill slot " + slot + " has no key action");
			assertTrue(seen.add(action), "skill slots share a key action");
			assertEquals(slot, SPDAction.skillSlot(action), "skillSlot must invert skillAction");
		}
		assertNull(SPDAction.skillAction(-1));
		assertNull(SPDAction.skillAction(HeroRpgState.SKILL_SLOTS));
		assertEquals(-1, SPDAction.skillSlot(SPDAction.QUICKSLOT_1));
		assertEquals(-1, SPDAction.skillSlot(null));
	}

	@Test
	void skillKeysAreBoundByDefaultWithoutStealingUpstreamKeys() {
		LinkedHashMap<Integer, GameAction> defaults = SPDAction.getDefaults();

		for (int slot = 0; slot < HeroRpgState.SKILL_SLOTS; slot++) {
			assertTrue(defaults.containsValue(SPDAction.skillAction(slot)),
					"Battle Skill " + (slot + 1) + " needs a default keyboard key");
		}
		assertEquals(SPDAction.SKILL_1, defaults.get(Input.Keys.V));
		assertEquals(SPDAction.SKILL_2, defaults.get(Input.Keys.B));
		assertEquals(SPDAction.SKILL_3, defaults.get(Input.Keys.N));
		assertEquals(SPDAction.SKILL_1, defaults.get(Input.Keys.NUM_7));
		assertEquals(SPDAction.SKILL_2, defaults.get(Input.Keys.NUM_8));
		assertEquals(SPDAction.SKILL_3, defaults.get(Input.Keys.NUM_9));

		// A key maps to one action, so a skill key placed on a used key would silently unbind it
		Map<Integer, GameAction> upstream = new LinkedHashMap<>();
		upstream.put(Input.Keys.NUM_1, SPDAction.QUICKSLOT_1);
		upstream.put(Input.Keys.NUM_2, SPDAction.QUICKSLOT_2);
		upstream.put(Input.Keys.NUM_3, SPDAction.QUICKSLOT_3);
		upstream.put(Input.Keys.NUM_4, SPDAction.QUICKSLOT_4);
		upstream.put(Input.Keys.NUM_5, SPDAction.QUICKSLOT_5);
		upstream.put(Input.Keys.NUM_6, SPDAction.QUICKSLOT_6);
		upstream.put(Input.Keys.Z, SPDAction.REST);
		upstream.put(Input.Keys.X, SPDAction.TAG_ACTION);
		upstream.put(Input.Keys.C, SPDAction.TAG_LOOT);
		upstream.put(Input.Keys.Q, SPDAction.TAG_ATTACK);
		upstream.put(Input.Keys.E, SPDAction.EXAMINE);
		upstream.put(Input.Keys.R, SPDAction.TAG_RESUME);
		upstream.put(Input.Keys.F, SPDAction.INVENTORY);
		upstream.put(Input.Keys.I, SPDAction.INVENTORY);
		upstream.put(Input.Keys.H, SPDAction.HERO_INFO);
		upstream.put(Input.Keys.J, SPDAction.JOURNAL);
		upstream.put(Input.Keys.W, SPDAction.N);
		upstream.put(Input.Keys.A, SPDAction.W);
		upstream.put(Input.Keys.S, SPDAction.S);
		upstream.put(Input.Keys.D, SPDAction.E);
		upstream.put(Input.Keys.SPACE, SPDAction.WAIT_OR_PICKUP);
		for (Map.Entry<Integer, GameAction> e : upstream.entrySet()) {
			assertEquals(e.getValue(), defaults.get(e.getKey()),
					"default key " + Input.Keys.toString(e.getKey()) + " lost its upstream action");
		}
	}

	@Test
	void everyBindableActionHasAKeyBindingsLabel() throws IOException {
		Properties windows = new Properties();
		try (Reader r = Files.newBufferedReader(windowsProperties(), StandardCharsets.UTF_8)) {
			windows.load(r);
		}
		// SPDAction registers its actions in GameAction's list when the class initializes
		assertTrue(GameAction.allActions().contains(SPDAction.SKILL_3));
		List<String> missing = new ArrayList<>();
		for (GameAction action : GameAction.allActions()) {
			if (action.code() < 1) continue; // NONE is never shown
			String key = "windows.wndkeybindings." + action.name();
			if (!windows.containsKey(key)) missing.add(key);
		}
		assertTrue(missing.isEmpty(), "Key Bindings window would show !!!NO TEXT FOUND!!! for " + missing);
	}

	@Test
	void toolbarSkillBarNeverOverlapsStatusPaneLogToolsOrTags() {
		int slots = HeroRpgState.SKILL_SLOTS;
		float barW = SkillBarLayout.barWidth(slots);
		assertEquals(slots * SkillBarLayout.BTN_W + (slots - 1) * SkillBarLayout.GAP, barW, 0.001f);

		// Large UI needs a camera at least 360x200 (PixelScene.MIN_WIDTH_FULL / MIN_HEIGHT_FULL)
		for (int w = 360; w <= 1200; w++) {
			for (float insetRight : new float[]{0f, 12f}) {
				for (boolean aboveInventory : new boolean[]{false, true}) {
					for (boolean tagsOnLeft : new boolean[]{false, true}) {
						float h = 240f;
						float toolbarTop = h - TOOLBAR_H - (aboveInventory ? INVENTORY_PANE_H : 0f);
						float toolbarRight = w - insetRight;
						float toolsLeft = toolbarRight - TOOLS_W;
						float stackRight = toolbarRight - (tagsOnLeft ? 0 : TAG_W) - SkillBarLayout.EDGE_GAP;

						SkillBarLayout.Placement p = SkillBarLayout.place(slots, toolbarTop, toolsLeft, STATUS_AND_LOG_RIGHT, stackRight);
						String where = "width " + w + ", inset " + insetRight
								+ (aboveInventory ? ", above inventory" : ", bottom row")
								+ (tagsOnLeft ? ", tags left" : ", tags right");

						assertTrue(p.left >= STATUS_AND_LOG_RIGHT, "skill bar covers status pane / log at " + where);
						assertTrue(p.top >= 0, "skill bar off-screen at " + where);
						assertTrue(p.right() <= toolbarRight, "skill bar off-screen at " + where);
						assertEquals(barW, p.right() - p.left, 0.001f);
						assertEquals(p.left + 2 * (SkillBarLayout.BTN_W + SkillBarLayout.GAP), p.buttonLeft(2), 0.001f);

						if (p.inline) {
							assertTrue(p.right() <= toolsLeft - SkillBarLayout.EDGE_GAP + 0.001f, "inline skills overlap tools at " + where);
							assertEquals(toolbarTop + SkillBarLayout.ROW_OFFSET, p.top, 0.001f, "inline skills must share the quickslot row at " + where);
							assertEquals(toolbarTop + TOOLBAR_H, p.bottom(), 0.001f, "inline skills must end with the toolbar at " + where);
						} else {
							assertTrue(p.bottom() < toolbarTop, "stacked skills overlap the toolbar at " + where);
							assertEquals(stackRight, p.right(), 0.001f, "stacked skills must sit against the tag column at " + where);
							if (!tagsOnLeft) {
								assertTrue(p.right() <= toolbarRight - TAG_W - 1, "stacked skills hit the tag column at " + where);
							}
						}
					}
				}
			}
		}
	}

	@Test
	void stackedSkillBarStaysAwayFromTheHeroInFullLandscape() {
		// Pixel Tablet landscape, Full UI with the inventory pane open: 365x228 UI camera. The camera keeps
		// the hero near the centre (x ~ 182), and the toolbar row sits right under the hero's row, so the
		// stacked bar must not start right beside the hero (each tile is 16px wide).
		float w = 365f, h = 228f;
		float toolbarTop = h - TOOLBAR_H - INVENTORY_PANE_H;
		SkillBarLayout.Placement p = SkillBarLayout.place(HeroRpgState.SKILL_SLOTS, toolbarTop, w - TOOLS_W,
				STATUS_AND_LOG_RIGHT, w - TAG_W - SkillBarLayout.EDGE_GAP);
		assertFalse(p.inline);
		float heroRight = w / 2f + 8f;
		assertTrue(p.left - heroRight >= 4 * 16f, "stacked skills cover tiles next to the hero: starts " + (p.left - heroRight) + "px away");
	}

	@Test
	void skillBarIsInlineOnDesktopAndStackedOnNarrowTablets() {
		int slots = HeroRpgState.SKILL_SLOTS;
		// Desktop default window 960x640 at zoom 2 -> 480 wide UI camera
		assertTrue(place(slots, 294f, 480f).inline);
		// Pixel Tablet landscape 2560 px at zoom 7 -> ~365 wide; portrait 1600 px at zoom 4 -> 400 wide
		assertFalse(place(slots, 202f, 365f).inline);
		assertFalse(place(slots, 614f, 400f).inline);
		// The switch-over: inline exactly when the bar plus its gap fits between the log and the tools
		float threshold = STATUS_AND_LOG_RIGHT + SkillBarLayout.barWidth(slots) + SkillBarLayout.EDGE_GAP;
		assertTrue(SkillBarLayout.place(slots, 0f, threshold, STATUS_AND_LOG_RIGHT, 1000f).inline);
		assertFalse(SkillBarLayout.place(slots, 0f, threshold - 0.5f, STATUS_AND_LOG_RIGHT, 1000f).inline);
	}

	private static SkillBarLayout.Placement place(int slots, float toolbarTop, float width) {
		return SkillBarLayout.place(slots, toolbarTop, width - TOOLS_W, STATUS_AND_LOG_RIGHT,
				width - TAG_W - SkillBarLayout.EDGE_GAP);
	}

	private static Path windowsProperties() {
		String rel = "src/main/assets/messages/windows/windows.properties";
		for (String prefix : new String[]{"", "core/"}) {
			Path p = Paths.get(prefix + rel);
			if (Files.exists(p)) return p;
		}
		fail("windows.properties not found from " + Paths.get("").toAbsolutePath());
		return null;
	}
}
