package com.shatteredpixel.shatteredpixeldungeon.grimdescent.levels;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import java.util.ArrayDeque;

/**
 * Upstream level generation assumes the hero can step diagonally, so some rooms are only
 * reachable through a diagonal pinch (e.g. a secret library whose entry corridor ends next to
 * the floor ellipse corner, cave rooms, pillar rooms). Grimdescent movement is strictly 4-way,
 * so after painting we clear one corner of every such pinch. Everything upstream let the hero
 * reach stays reachable, without ever opening a path around a door.
 */
public final class CardinalConnectivity {

	private CardinalConnectivity() {}

	/** Terrain the hero can eventually walk on: secret doors can be searched for, visible traps
	 *  stepped on deliberately, and locked doors and barricades open with keys or fire. */
	public static boolean walkable(int terrain) {
		int flags = Terrain.flags[terrain];
		if ((flags & Terrain.PIT) != 0) return false;
		if ((flags & Terrain.PASSABLE) != 0) return true;
		switch (terrain) {
			case Terrain.SECRET_DOOR:
			case Terrain.TRAP:
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR:
			case Terrain.CRYSTAL_DOOR:
			case Terrain.LOCKED_EXIT:
			case Terrain.BARRICADE:
				return true;
			default:
				return false;
		}
	}

	private static boolean doorLike(int terrain) {
		switch (terrain) {
			case Terrain.DOOR:
			case Terrain.OPEN_DOOR:
			case Terrain.SECRET_DOOR:
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR:
			case Terrain.CRYSTAL_DOOR:
			case Terrain.BARRICADE:
			case Terrain.LOCKED_EXIT:
			case Terrain.UNLOCKED_EXIT:
				return true;
			default:
				return false;
		}
	}

	/** Lower is better; -1 means this cell must never be cleared. */
	private static int clearCost(int terrain, boolean nextToDoor, boolean avoidTraps) {
		switch (terrain) {
			case Terrain.BOOKSHELF:
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return 0;
			case Terrain.WALL:
			case Terrain.WALL_DECO:
				// a wall corner next to a doorway is a room border: clearing it would bypass the door
				return nextToDoor ? -1 : 1;
			case Terrain.CHASM:
				return 2;
			case Terrain.TRAP:
				// last resort: a visible trap that 8-way movement could step around
				return avoidTraps ? 3 : -1;
			default:
				return -1;
		}
	}

	private static int floorFor(int preferred, int fallback) {
		for (int t : new int[]{preferred, fallback}) {
			switch (t) {
				case Terrain.EMPTY:
				case Terrain.EMPTY_SP:
				case Terrain.EMPTY_DECO:
				case Terrain.GRASS:
				case Terrain.HIGH_GRASS:
				case Terrain.FURROWED_GRASS:
				case Terrain.WATER:
				case Terrain.EMBERS:
					return t;
			}
		}
		return Terrain.EMPTY;
	}

	/**
	 * Clears blocking corners until every cell reachable from the entrance with 8-way movement
	 * is also reachable with 4-way movement, first counting visible traps as steppable, then
	 * again avoiding them, so a trap-free 8-way route never becomes a forced trap step.
	 * Before that, removes every trap that 8-way movement could side-step locally but 4-way
	 * movement cannot ({@link #isLocalTrapPinch}), even when a long detour exists.
	 * Deterministic (no RNG), so the rest of level generation is unaffected.
	 * Returns the number of cells changed.
	 */
	public static int ensure(Level level) {
		return ensure(level, null);
	}

	/** As {@link #ensure(Level)}, but never clears cells marked in {@code keep} (e.g. a boss chamber's walls). */
	public static int ensure(Level level, boolean[] keep) {
		int start = level.entrance();
		if (start < 0 || start >= level.length()) return 0;
		return clearLocalTrapPinches(level, keep) + stitch(level, keep, false) + stitch(level, keep, true);
	}

	/** The 8 cells around a cell, in ring order. */
	private static final int[][] RING = {{-1,-1},{0,-1},{1,-1},{1,0},{1,1},{0,1},{-1,1},{-1,0}};

	private static boolean isTrap(int terrain) {
		return terrain == Terrain.TRAP || terrain == Terrain.SECRET_TRAP;
	}

	/** How far around a trap a 4-way detour may go before the trap counts as a pinch. */
	private static final int DETOUR_RADIUS = 2;

	private static boolean openForPinch(Level level, int x, int y) {
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return false;
		int t = level.map[x + y * level.width()];
		return walkable(t) && !isTrap(t);
	}

	/** A detour may only use cells tap-to-move can path over right now (no secret/locked doors). */
	private static boolean passableForDetour(Level level, int x, int y) {
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return false;
		int t = level.map[x + y * level.width()];
		return (Terrain.flags[t] & Terrain.PASSABLE) != 0 && !isTrap(t);
	}

	/**
	 * Whether the trap on {@code cell} is a pinch only 4-way movement suffers from: upstream's
	 * 8-way movement side-steps it with one diagonal step, but 4-way movement has no trap-free way
	 * round it nearby (e.g. a trap right in front of a doorway with floor diagonally beside it, or
	 * on a 1-wide corridor bend). Every route through that spot is then a forced trap step, and
	 * tap-to-move (which never paths over a known trap) silently does nothing until a far detour
	 * has been explored. Other traps count as closed, so trap fields and rows are left alone.
	 */
	public static boolean isLocalTrapPinch(Level level, int cell) {
		int x = cell % level.width(), y = cell / level.width();
		boolean[] open = new boolean[8];
		for (int i = 0; i < 8; i++) open[i] = openForPinch(level, x + RING[i][0], y + RING[i][1]);
		// the cardinal neighbours are the odd ring indices
		int sides = 0;
		boolean doorway = false;
		for (int i = 1; i < 8; i += 2) {
			if (!open[i]) continue;
			sides++;
			int nx = x + RING[i][0], ny = y + RING[i][1];
			if (doorLike(level.map[nx + ny * level.width()])) doorway = true;
		}
		if (sides < 2 || !sidesLinkedDiagonally(open)) return false;
		// right in front of a doorway any detour leads through other, often unexplored, rooms
		return doorway || !sidesLinkedCardinally(level, x, y);
	}

	/** Whether 8-way steps link all open sides using only the 8 cells around the trap. */
	private static boolean sidesLinkedDiagonally(boolean[] open) {
		boolean[] seen = new boolean[8];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		int first = -1;
		for (int i = 1; i < 8; i += 2) if (open[i]) { first = i; break; }
		seen[first] = true;
		queue.add(first);
		while (!queue.isEmpty()) {
			int a = queue.poll();
			for (int b = 0; b < 8; b++) {
				if (!open[b] || seen[b]) continue;
				if (Math.max(Math.abs(RING[a][0] - RING[b][0]), Math.abs(RING[a][1] - RING[b][1])) == 1) {
					seen[b] = true;
					queue.add(b);
				}
			}
		}
		for (int i = 1; i < 8; i += 2) if (open[i] && !seen[i]) return false;
		return true;
	}

	/** Whether 4-way steps link all open sides without the trap, within {@link #DETOUR_RADIUS}. */
	private static boolean sidesLinkedCardinally(Level level, int x, int y) {
		int r = DETOUR_RADIUS, size = 2 * r + 1;
		boolean[] seen = new boolean[size * size];
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		for (int i = 1; i < 8; i += 2) {
			if (openForPinch(level, x + RING[i][0], y + RING[i][1])) {
				seen[(RING[i][0] + r) + (RING[i][1] + r) * size] = true;
				queue.add(RING[i]);
				break;
			}
		}
		int[][] steps = {{0,-1},{1,0},{0,1},{-1,0}};
		while (!queue.isEmpty()) {
			int[] a = queue.poll();
			for (int[] s : steps) {
				int dx = a[0] + s[0], dy = a[1] + s[1];
				if (Math.abs(dx) > r || Math.abs(dy) > r || (dx == 0 && dy == 0)) continue;
				int k = (dx + r) + (dy + r) * size;
				boolean side = Math.abs(dx) + Math.abs(dy) == 1;
				if (seen[k] || !(side ? openForPinch(level, x + dx, y + dy) : passableForDetour(level, x + dx, y + dy))) continue;
				seen[k] = true;
				queue.add(new int[]{dx, dy});
			}
		}
		for (int i = 1; i < 8; i += 2) {
			if (openForPinch(level, x + RING[i][0], y + RING[i][1])
					&& !seen[(RING[i][0] + r) + (RING[i][1] + r) * size]) return false;
		}
		return true;
	}

	private static int clearLocalTrapPinches(Level level, boolean[] keep) {
		int w = level.width(), h = level.height();
		int cleared = 0;
		// repeat until stable: clearing one trap opens its cell, which can turn a neighbouring
		// trap that was already checked (e.g. in a burned room) into a pinch
		boolean changed = true;
		while (changed) {
			changed = false;
			for (int c = 0; c < level.length(); c++) {
				if (!isTrap(level.map[c]) || onBorder(c, w, h) || (keep != null && keep[c])) continue;
				if (isLocalTrapPinch(level, c)) {
					level.traps.remove(c);
					level.map[c] = Terrain.EMPTY;
					cleared++;
					changed = true;
				}
			}
		}
		return cleared;
	}

	private static int stitch(Level level, boolean[] keep, boolean avoidTraps) {
		int start = level.entrance();
		int len = level.length();
		int w = level.width();
		int h = level.height();
		int[] map = level.map;

		boolean[] walk = new boolean[len];
		for (int i = 0; i < len; i++) {
			walk[i] = walkable(map[i]) && !(avoidTraps && map[i] == Terrain.TRAP);
		}
		boolean[] reach = new boolean[len];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		walk[start] = true;
		flood(start, w, h, walk, reach, queue);

		int carved = 0;
		boolean progress = true;
		while (progress) {
			progress = false;
			for (int a = 0; a < len; a++) {
				if (!reach[a]) continue;
				int ax = a % w, ay = a / w;
				for (int dy = -1; dy <= 1; dy += 2) {
					for (int dx = -1; dx <= 1; dx += 2) {
						int bx = ax + dx, by = ay + dy;
						if (bx < 0 || by < 0 || bx >= w || by >= h) continue;
						int b = bx + by * w;
						if (!walk[b] || reach[b]) continue;

						boolean nextToDoor = doorLike(map[a]) || doorLike(map[b]);
						int c1 = bx + ay * w;
						int c2 = ax + by * w;
						int cost1 = onBorder(c1, w, h) || (keep != null && keep[c1]) ? -1 : clearCost(map[c1], nextToDoor, avoidTraps);
						int cost2 = onBorder(c2, w, h) || (keep != null && keep[c2]) ? -1 : clearCost(map[c2], nextToDoor, avoidTraps);
						int pick;
						if (cost1 < 0 && cost2 < 0) continue;
						else if (cost1 < 0) pick = c2;
						else if (cost2 < 0) pick = c1;
						else pick = cost2 < cost1 ? c2 : c1;

						if (map[pick] == Terrain.TRAP) {
							level.traps.remove(pick);
							map[pick] = Terrain.EMPTY;
						} else {
							map[pick] = floorFor(map[b], map[a]);
						}
						walk[pick] = true;
						carved++;
						progress = true;
						flood(pick, w, h, walk, reach, queue);
					}
				}
			}
		}
		return carved;
	}

	/**
	 * Whether an immovable object (altar, shrine) may stand on {@code cell} without cutting
	 * off anything the hero can reach from the entrance with 4-way movement.
	 */
	public static boolean canBlock(Level level, int cell) {
		int start = level.entrance();
		int len = level.length();
		if (start < 0 || start >= len || cell == start) return false;
		int w = level.width();
		int h = level.height();
		boolean[] walk = new boolean[len];
		for (int i = 0; i < len; i++) walk[i] = walkable(level.map[i]);
		walk[start] = true;
		ArrayDeque<Integer> queue = new ArrayDeque<>();

		boolean[] before = new boolean[len];
		flood(start, w, h, walk, before, queue);
		if (!before[cell]) return true;

		walk[cell] = false;
		boolean[] after = new boolean[len];
		flood(start, w, h, walk, after, queue);
		for (int i = 0; i < len; i++) {
			if (before[i] && !after[i] && i != cell) return false;
		}
		return true;
	}

	private static boolean onBorder(int cell, int w, int h) {
		int x = cell % w, y = cell / w;
		return x <= 0 || y <= 0 || x >= w - 1 || y >= h - 1;
	}

	private static void flood(int from, int w, int h, boolean[] walk, boolean[] reach, ArrayDeque<Integer> queue) {
		if (reach[from]) return;
		reach[from] = true;
		queue.add(from);
		while (!queue.isEmpty()) {
			int c = queue.poll();
			int x = c % w, y = c / w;
			if (x > 0) visit(c - 1, walk, reach, queue);
			if (x < w - 1) visit(c + 1, walk, reach, queue);
			if (y > 0) visit(c - w, walk, reach, queue);
			if (y < h - 1) visit(c + w, walk, reach, queue);
		}
	}

	private static void visit(int c, boolean[] walk, boolean[] reach, ArrayDeque<Integer> queue) {
		if (walk[c] && !reach[c]) {
			reach[c] = true;
			queue.add(c);
		}
	}
}
