package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.ui.HandheldControlPad;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.watabou.input.GameAction;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class CardinalMovementTest {

	@Test
	void cardinallyAdjacentRejectsDiagonalsAndRowWraps() {
		int w = 7;
		int center = 3 + 3 * w; // (3,3)

		assertTrue(PathFinder.isCardinallyAdjacent(center, center - w, w)); // N
		assertTrue(PathFinder.isCardinallyAdjacent(center, center + w, w)); // S
		assertTrue(PathFinder.isCardinallyAdjacent(center, center - 1, w)); // W
		assertTrue(PathFinder.isCardinallyAdjacent(center, center + 1, w)); // E

		// Strictly reject diagonals & self
		assertFalse(PathFinder.isCardinallyAdjacent(center, center, w));
		assertFalse(PathFinder.isCardinallyAdjacent(center, center - w - 1, w)); // NW
		assertFalse(PathFinder.isCardinallyAdjacent(center, center - w + 1, w)); // NE
		assertFalse(PathFinder.isCardinallyAdjacent(center, center + w - 1, w)); // SW
		assertFalse(PathFinder.isCardinallyAdjacent(center, center + w + 1, w)); // SE

		// Reject row-wrap neighbors (end of row 0 -> start of row 1)
		assertFalse(PathFinder.isCardinallyAdjacent(w - 1, w, w));
		assertFalse(PathFinder.isCardinallyAdjacent(w, w - 1, w));
	}

	@Test
	void findCardinalRoutesAroundDiagonalsWithStrictlyOrthogonalSteps() {
		int w = 7;
		int h = 7;
		PathFinder.setMapSize(w, h);
		boolean[] passable = new boolean[w * h];
		Arrays.fill(passable, true);

		int from = 1 + 1 * w; // (1,1)
		int diag = 2 + 2 * w; // (2,2) diagonally adjacent
		PathFinder.Path path = PathFinder.findCardinal(from, diag, passable);
		assertNotNull(path);
		assertEquals(2, path.size(), "Reaching a diagonally adjacent tile must take 2 orthogonal steps");

		int cur = from;
		for (int next : path) {
			assertTrue(PathFinder.isCardinallyAdjacent(cur, next, w),
					"Every step must be cardinally adjacent: " + cur + " -> " + next);
			cur = next;
		}
		assertEquals(diag, cur);
	}

	@Test
	void findCardinalNeverSqueezesThroughDiagonalPinch() {
		int w = 5;
		int h = 5;
		PathFinder.setMapSize(w, h);
		boolean[] passable = new boolean[w * h];
		// Two open tiles touching ONLY diagonally across walls:
		// . W
		// W .
		int a = 1 + 1 * w;
		int b = 2 + 2 * w;
		passable[a] = true;
		passable[b] = true;

		assertNull(PathFinder.findCardinal(a, b, passable),
				"Cardinal pathfinder must not cross diagonal-only gaps");

		PathFinder.buildCardinalDistanceMap(a, passable);
		assertEquals(0, PathFinder.distance[a]);
		assertEquals(Integer.MAX_VALUE, PathFinder.distance[b]);

		// Opening one orthogonal bridge cell connects them in 2 steps
		passable[2 + 1 * w] = true;
		PathFinder.Path bridged = PathFinder.findCardinal(a, b, passable);
		assertNotNull(bridged);
		assertEquals(2, bridged.size());
		assertEquals(2 + 1 * w, bridged.get(0));
		assertEquals(b, bridged.get(1));
	}

	@Test
	void directionalKeyAndStickMappingIsStrictlyFourWay() {
		assertEquals(new Point(0, -1), CellSelector.cardinalDirectionFromAction(SPDAction.N));
		assertEquals(new Point(1, 0), CellSelector.cardinalDirectionFromAction(SPDAction.E));
		assertEquals(new Point(0, 1), CellSelector.cardinalDirectionFromAction(SPDAction.S));
		assertEquals(new Point(-1, 0), CellSelector.cardinalDirectionFromAction(SPDAction.W));

		// Diagonal actions must map to zero
		assertTrue(CellSelector.cardinalDirectionFromAction(SPDAction.NE).isZero());
		assertTrue(CellSelector.cardinalDirectionFromAction(SPDAction.NW).isZero());
		assertTrue(CellSelector.cardinalDirectionFromAction(SPDAction.SE).isZero());
		assertTrue(CellSelector.cardinalDirectionFromAction(SPDAction.SW).isZero());

		// Analog stick sweep across 360 degrees never emits a diagonal action
		for (int deg = 0; deg < 360; deg += 15) {
			float rad = (float) Math.toRadians(deg);
			GameAction act = CellSelector.cardinalActionFromStick((float) Math.cos(rad), (float) Math.sin(rad));
			assertTrue(act == SPDAction.N || act == SPDAction.E || act == SPDAction.S || act == SPDAction.W,
					"Angle " + deg + " mapped to non-cardinal action " + act);
		}
		assertEquals(SPDAction.NONE, CellSelector.cardinalActionFromStick(0.1f, -0.2f));
	}

	@Test
	void dpadTouchResolverAlwaysProducesPureCardinalDelta() {
		assertEquals(HandheldControlPad.DIR_NONE, HandheldControlPad.resolveCardinalDirection(0f, 0f, 4f));
		assertEquals(HandheldControlPad.DIR_NONE, HandheldControlPad.resolveCardinalDirection(2f, -3f, 4f));

		assertEquals(HandheldControlPad.DIR_UP, HandheldControlPad.resolveCardinalDirection(0f, -15f, 4f));
		assertEquals(HandheldControlPad.DIR_DOWN, HandheldControlPad.resolveCardinalDirection(0f, 15f, 4f));
		assertEquals(HandheldControlPad.DIR_LEFT, HandheldControlPad.resolveCardinalDirection(-15f, 0f, 4f));
		assertEquals(HandheldControlPad.DIR_RIGHT, HandheldControlPad.resolveCardinalDirection(15f, 0f, 4f));

		// Full 360-degree sweep including exact 45-degree diagonals
		for (int deg = 0; deg < 360; deg += 5) {
			float rad = (float) Math.toRadians(deg);
			int dir = HandheldControlPad.resolveCardinalDirection(
					(float) Math.cos(rad) * 20f, (float) Math.sin(rad) * 20f, 4f);
			Point d = HandheldControlPad.deltaForDirection(dir);
			assertEquals(1, Math.abs(d.x) + Math.abs(d.y),
					"D-Pad angle " + deg + " produced non-cardinal delta (" + d.x + "," + d.y + ")");
		}
	}
}
