package com.shatteredpixel.shatteredpixeldungeon.grimdescent;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.DarkAltar;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.corruption.SanctifiedShrine;
import com.shatteredpixel.shatteredpixeldungeon.grimdescent.levels.CardinalConnectivity;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.watabou.utils.Point;
import com.watabou.utils.SparseArray;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameSettings;
import com.watabou.utils.PathFinder;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Grimdescent movement is strictly 4-way, while upstream level generation assumed 8-way
 * movement. Generates real floors headlessly and asserts that every floor's exit (and every
 * passable, non-secret region a player is meant to reach) is cardinally reachable from the
 * entrance, so no seed can soft-lock the player.
 */
public class LevelConnectivityTest {

	@BeforeAll
	static void headlessGdx() {
		GameSettings.set(new MemoryPreferences());
		Game.version = "1.0.0";
		Game.versionCode = 932;
		SPDSettings.intro(false); // tutorial floor-1 doors are hidden on purpose until the guidebook is read
		// level generation touches item/mob sprite sheets: load pixmap natives and stub GL with no-ops
		GdxNativesLoader.load();
		GL20 noGl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class[]{GL20.class},
				(proxy, method, args) -> {
					Class<?> r = method.getReturnType();
					if (r == boolean.class) return false;
					if (r == int.class) return 0;
					if (r == float.class) return 0f;
					if (r == long.class) return 0L;
					return null;
				});
		Gdx.gl = Gdx.gl20 = noGl;
		final File assets = locateAssets();
		final File saves;
		try {
			saves = java.nio.file.Files.createTempDirectory("gd-levelgen").toFile();
		} catch (java.io.IOException e){
			throw new IllegalStateException(e);
		}
		saves.deleteOnExit();
		Gdx.files = new Files() {
			private FileHandle a(String p){ return new FileHandle(new File(assets, p)); }
			private FileHandle s(String p){ return new FileHandle(new File(saves, p)); }
			@Override public FileHandle getFileHandle(String path, FileType type){ return type == FileType.Internal || type == FileType.Classpath ? a(path) : s(path); }
			@Override public FileHandle classpath(String path){ return a(path); }
			@Override public FileHandle internal(String path){ return a(path); }
			@Override public FileHandle external(String path){ return s(path); }
			@Override public FileHandle absolute(String path){ return new FileHandle(new File(path)); }
			@Override public FileHandle local(String path){ return s(path); }
			@Override public String getExternalStoragePath(){ return saves.getAbsolutePath(); }
			@Override public boolean isExternalStorageAvailable(){ return true; }
			@Override public String getLocalStoragePath(){ return saves.getAbsolutePath(); }
			@Override public boolean isLocalStorageAvailable(){ return true; }
		};
		FileUtils.setDefaultFileProperties(Files.FileType.Local, "");
	}

	private static File locateAssets(){
		for (String p : new String[]{"src/main/assets", "core/src/main/assets"}){
			File f = new File(p);
			if (f.isDirectory()) return f;
		}
		throw new IllegalStateException("assets folder not found from " + new File(".").getAbsolutePath());
	}

	/** Generates floors 1..maxDepth of the main branch exactly like a real run, checking each one. */
	private static List<String> checkRun(long seed, int maxDepth){
		Dungeon.seed = seed;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.customSeedText = "";
		GamesInProgress.selectedClass = HeroClass.PLAGUEBEARER;
		Dungeon.init();
		List<String> problems = new ArrayList<>();
		for (int d = 1; d <= maxDepth; d++){
			Dungeon.depth = d;
			Dungeon.branch = 0;
			Level level = Dungeon.newLevel();
			Dungeon.level = level;
			problems.addAll(check(level, seed, d));
		}
		return problems;
	}

	private static boolean[] walkable(Level level){
		boolean[] w = new boolean[level.length()];
		for (int i = 0; i < w.length; i++){
			w[i] = CardinalConnectivity.walkable(level.map[i]);
		}
		return w;
	}

	private static String unreachableReport(Level level, boolean[] w, int[] dist, long seed, int depth){
		return unreachableReport(level, w, dist, null, seed, depth);
	}

	private static String unreachableReport(Level level, boolean[] w, int[] dist, boolean[] stranded, long seed, int depth){
		StringBuilder sb = new StringBuilder();
		if (stranded != null && level instanceof RegularLevel){
			for (int i = 0; i < stranded.length; i++){
				if (!stranded[i]) continue;
				Point p = level.cellToPoint(i);
				sb.append("  stranded ").append(p.x).append(',').append(p.y).append(" terrain ").append(level.map[i]).append(" in");
				for (Room r : ((RegularLevel) level).rooms()){
					if (r.inside(p)) sb.append(' ').append(r.getClass().getSimpleName());
				}
				sb.append('\n');
			}
		}
		sb.append("seed ").append(DungeonSeed.convertToCode(seed)).append(" depth ").append(depth)
				.append(" (").append(level.getClass().getSimpleName()).append(")\n");
		for (int y = 0; y < level.height(); y++){
			for (int x = 0; x < level.width(); x++){
				int c = x + y * level.width();
				char ch;
				if (c == level.entrance()) ch = '<';
				else if (c == level.exit()) ch = '>';
				else if (!w[c]) ch = level.map[c] == Terrain.WALL || level.map[c] == Terrain.WALL_DECO ? '#'
						: level.pit[c] ? ':' : (char)('a' + Math.min(25, level.map[c] % 26));
				else if (dist[c] != Integer.MAX_VALUE) ch = '.';
				else ch = stranded != null && stranded[c] ? '!' : 'X';
				sb.append(ch);
			}
			sb.append('\n');
		}
		return sb.toString();
	}

	private static List<String> check(Level level, long seed, int depth){
		List<String> problems = new ArrayList<>();
		if (level.entrance() < 0) return problems;

		boolean[] w = walkable(level);
		PathFinder.setMapSize(level.width(), level.height());
		PathFinder.buildCardinalDistanceMap(level.entrance(), w);
		int[] dist = PathFinder.distance.clone();

		// boss floors keep their exit sealed until the boss is defeated
		if (!Dungeon.bossLevel() && level.exit() >= 0 && dist[level.exit()] == Integer.MAX_VALUE){
			problems.add("EXIT unreachable: " + unreachableReport(level, w, dist, seed, depth));
			return problems;
		}

		// immovable altars/shrines must not stand on items or wall off any reachable cell
		for (Mob m : level.mobs){
			if (!(m instanceof DarkAltar || m instanceof SanctifiedShrine)) continue;
			if (level.heaps.get(m.pos) != null){
				problems.add(m.getClass().getSimpleName() + " stands on an item: seed "
						+ DungeonSeed.convertToCode(seed) + " depth " + depth);
			}
			boolean[] blocked = w.clone();
			blocked[m.pos] = false;
			PathFinder.buildCardinalDistanceMap(level.entrance(), blocked);
			for (int i = 0; i < blocked.length; i++){
				if (i != m.pos && dist[i] != Integer.MAX_VALUE && PathFinder.distance[i] == Integer.MAX_VALUE){
					problems.add(m.getClass().getSimpleName() + " walls off cells: seed "
							+ DungeonSeed.convertToCode(seed) + " depth " + depth);
					break;
				}
			}
		}

		// every walkable cell that 8-way movement could reach must also be 4-way reachable,
		// and a trap-free 8-way route must not turn into a forced step onto a visible trap
		problems.addAll(stranded(level, w, dist, seed, depth, ""));
		boolean[] safe = w.clone();
		for (int i = 0; i < safe.length; i++) if (level.map[i] == Terrain.TRAP) safe[i] = false;
		PathFinder.buildCardinalDistanceMap(level.entrance(), safe);
		problems.addAll(stranded(level, safe, PathFinder.distance.clone(), seed, depth, " (avoiding visible traps)"));

		// no visible trap right in front of a doorway with floor beside it: 8-way movement steps
		// around it diagonally, 4-way tap-to-move would silently refuse until a detour is explored
		int lw = level.width();
		for (int c = 0; c < level.length(); c++){
			if (level.map[c] != Terrain.TRAP) continue;
			int x = c % lw, y = c / lw;
			for (int[] d : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}){
				int dx = x + d[0], dy = y + d[1];
				if (dx < 0 || dy < 0 || dx >= lw || dy >= level.height()) continue;
				int door = level.map[dx + dy * lw];
				if (door != Terrain.DOOR && door != Terrain.OPEN_DOOR) continue;
				for (int s = -1; s <= 1; s += 2){
					int side = (x + s * d[1]) + (y + s * d[0]) * lw;
					// only floor the hero can walk on now counts; a hidden trap beside it means a
					// trap field (trap vault), which 8-way movement can't side-step either
					if (side >= 0 && side < level.length()
							&& (Terrain.flags[level.map[side]] & Terrain.PASSABLE) != 0
							&& level.map[side] != Terrain.SECRET_TRAP){
						problems.add("visible trap in front of a doorway at " + x + "," + y + ": seed "
								+ DungeonSeed.convertToCode(seed) + " depth " + depth);
						return problems;
					}
				}
			}
		}
		return problems;
	}

	private static List<String> stranded(Level level, boolean[] w, int[] dist, long seed, int depth, String mode){
		List<String> problems = new ArrayList<>();
		PathFinder.buildDistanceMap(level.entrance(), w);
		int[] dist8 = PathFinder.distance.clone();
		int stranded = 0;
		boolean[] strandedCells = new boolean[w.length];
		for (int i = 0; i < w.length; i++){
			if (w[i] && dist8[i] != Integer.MAX_VALUE && dist[i] == Integer.MAX_VALUE){
				stranded++;
				strandedCells[i] = true;
			}
		}
		if (stranded > 0){
			problems.add(stranded + " cells only diagonally reachable" + mode + ": " + unreachableReport(level, w, dist, strandedCells, seed, depth));
		}
		return problems;
	}

	@Test
	void reportedSeedFloorOneExitIsCardinallyReachable(){
		// SMF-WVM-JKY floor 1 looked sealed on device: its entrance doors are the upstream tutorial's
		// hidden doors (revealed once the guidebook is read), not a 4-way soft-lock
		List<String> problems = checkRun(DungeonSeed.convertFromCode("SMF-WVM-JKY"), 1);
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void reportedSeedFloorOneHasNoTrapBlockingTheStartRoomDoor(){
		// BLX-MVF-VTN floor 1 (tablet playtest): a worn dart trap right below the start room's
		// south door made every tap into the room below do nothing
		List<String> problems = checkRun(DungeonSeed.convertFromCode("BLX-MVF-VTN"), 1);
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	@Test
	void everyDepthOfManySeedsHasNoDiagonalOnlyRegions(){
		List<String> problems = new ArrayList<>();
		long seeds = Long.parseLong(System.getenv().getOrDefault("GD_SEEDS", "24"));
		for (long s = 1; s <= seeds && problems.size() < 3; s++){
			long seed = s * 7_919_317L % DungeonSeed.TOTAL_SEEDS;
			problems.addAll(checkRun(seed, 26));
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}

	private static Level blankLevel(int w, int h, int entrance){
		Level level = new SewerLevel();
		level.setSize(w, h);
		level.transitions = new ArrayList<>();
		level.traps = new SparseArray<>();
		level.transitions.add(new LevelTransition(level, entrance, LevelTransition.Type.REGULAR_ENTRANCE));
		level.map[entrance] = Terrain.ENTRANCE;
		return level;
	}

	@Test
	void stitchClearsDecorationCornerOfDiagonalPinch(){
		// row-major 6x5, entrance at (1,1); floor at (2,2) touches it only diagonally
		Level level = blankLevel(6, 5, 1 + 6);
		level.map[2 + 6]     = Terrain.BOOKSHELF; // (2,1)
		level.map[1 + 2 * 6] = Terrain.WALL;      // (1,2)
		level.map[2 + 2 * 6] = Terrain.EMPTY_SP;  // (2,2)
		level.map[3 + 2 * 6] = Terrain.EMPTY_SP;  // (3,2)

		assertEquals(1, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.EMPTY_SP, level.map[2 + 6], "the bookshelf corner is cleared, not the wall");
		assertEquals(Terrain.WALL, level.map[1 + 2 * 6]);
	}

	@Test
	void stitchNeverOpensAWallBesideADoorway(){
		// entrance (1,1) -> floor (2,1) -> door (3,1); room floor (4,2) is diagonal to the door
		Level level = blankLevel(7, 5, 1 + 7);
		level.map[2 + 7]     = Terrain.EMPTY;
		level.map[3 + 7]     = Terrain.LOCKED_DOOR;
		level.map[4 + 2 * 7] = Terrain.EMPTY;
		// both corners of the pinch are walls: clearing either would bypass the locked door
		assertEquals(0, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.WALL, level.map[4 + 7]);
		assertEquals(Terrain.WALL, level.map[3 + 2 * 7]);

		// an interior statue in front of the door may be cleared instead
		level.map[3 + 2 * 7] = Terrain.STATUE;
		assertEquals(1, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.EMPTY, level.map[3 + 2 * 7]);
		assertEquals(Terrain.WALL, level.map[4 + 7]);
	}

	@Test
	void stitchRemovesAVisibleTrapOnlyDiagonalMovementCouldStepAround(){
		// entrance (1,1) -> (1,2) -> door (1,3) -> visible trap (1,4); room floor (2,4) is diagonal to the door
		int w = 6;
		Level level = blankLevel(w, 7, 1 + w);
		level.map[1 + 2 * w] = Terrain.EMPTY;
		level.map[1 + 3 * w] = Terrain.DOOR;
		level.map[1 + 4 * w] = Terrain.TRAP;
		level.traps.put(1 + 4 * w, new WornDartTrap());
		level.map[2 + 4 * w] = Terrain.EMPTY;
		level.map[3 + 4 * w] = Terrain.EMPTY;

		assertEquals(1, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.EMPTY, level.map[1 + 4 * w], "the pinching trap is removed");
		assertNull(level.traps.get(1 + 4 * w));
		assertEquals(Terrain.WALL, level.map[2 + 3 * w], "the wall beside the door stays");
	}

	@Test
	void stitchKeepsTrapsInsideOneWideCorridors(){
		// a trap in a straight 1-wide corridor is unavoidable for 8-way movement too: leave it
		int w = 7;
		Level level = blankLevel(w, 3, 1 + w);
		for (int x = 2; x <= 5; x++) level.map[x + w] = Terrain.EMPTY;
		level.map[3 + w] = Terrain.TRAP;
		level.traps.put(3 + w, new WornDartTrap());
		assertEquals(0, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.TRAP, level.map[3 + w]);
	}

	/** '#' wall, '.' floor, 'D' door, 'T' visible trap, '<' entrance. */
	private static Level levelFrom(String... rows){
		int w = rows[0].length();
		Level level = blankLevel(w, rows.length, rows[0].length() + 1);
		for (int y = 0; y < rows.length; y++){
			for (int x = 0; x < w; x++){
				int c = x + y * w;
				switch (rows[y].charAt(x)){
					case '.': level.map[c] = Terrain.EMPTY; break;
					case 'D': level.map[c] = Terrain.DOOR; break;
					case 'T': level.map[c] = Terrain.TRAP; level.traps.put(c, new WornDartTrap()); break;
					case '<':
						level.transitions.clear();
						level.transitions.add(new LevelTransition(level, c, LevelTransition.Type.REGULAR_ENTRANCE));
						level.map[c] = Terrain.ENTRANCE;
						break;
					default: level.map[c] = Terrain.WALL;
				}
			}
		}
		return level;
	}

	@Test
	void trapInFrontOfADoorIsClearedEvenWhenADetourExists(){
		// tablet playtest seed BLX-MVF-VTN floor 1: a worn dart trap right below the start room's door.
		// The room behind it is reachable the long way round, so the global pass kept the trap, but
		// tap-to-move only paths over explored cells and never over known traps: taps did nothing.
		Level level = levelFrom(
				"#########",
				"#<......#",
				"###D###.#",
				"##.T.##.#",
				"##...D..#",
				"#########");
		int trap = 3 + 3 * 9;
		assertTrue(CardinalConnectivity.isLocalTrapPinch(level, trap));
		assertEquals(1, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.EMPTY, level.map[trap]);
		assertNull(level.traps.get(trap));
		assertEquals(Terrain.WALL, level.map[2 + 2 * 9], "the walls beside the door stay");
		assertEquals(Terrain.WALL, level.map[4 + 2 * 9]);
	}

	@Test
	void trapsThatFourWayMovementCanWalkAroundAreKept(){
		// open room: middle trap and wall-side trap both have a 4-way way round
		Level room = levelFrom(
				"#######",
				"#<.T..#",
				"#.....#",
				"#..T..#",
				"#.....#",
				"#######");
		assertFalse(CardinalConnectivity.isLocalTrapPinch(room, 3 + 7));
		assertFalse(CardinalConnectivity.isLocalTrapPinch(room, 3 + 3 * 7));
		assertEquals(0, CardinalConnectivity.ensure(room));
		assertEquals(Terrain.TRAP, room.map[3 + 7]);
		assertEquals(Terrain.TRAP, room.map[3 + 3 * 7]);

		// pillars on two opposite diagonals: the 3x3 ring alone looks pinched, but a short
		// 4-way detour round the pillar exists, so tap-to-move simply walks around
		Level pillars = levelFrom(
				"#######",
				"#<....#",
				"#.#...#",
				"#..T..#",
				"#...#.#",
				"#.....#",
				"#######");
		assertFalse(CardinalConnectivity.isLocalTrapPinch(pillars, 3 + 3 * 7));
		assertEquals(0, CardinalConnectivity.ensure(pillars));
		assertEquals(Terrain.TRAP, pillars.map[3 + 3 * 7]);

		// a deliberate row of traps across a doorway (trap vault style) is not a side-step pinch
		Level row = levelFrom(
				"#########",
				"#<......#",
				"###D###.#",
				"##TTT##.#",
				"##...D..#",
				"#########");
		assertEquals(0, CardinalConnectivity.ensure(row));
		for (int x = 2; x <= 4; x++) assertEquals(Terrain.TRAP, row.map[x + 3 * 9]);
	}

	@Test
	void trapOnAOneWideBendIsClearedLikeUpstreamCornerCutting(){
		// upstream heroes cut the corner diagonally past a trap on a corridor bend
		Level level = levelFrom(
				"######",
				"#<..T#",
				"####.#",
				"####.#",
				"######");
		assertEquals(1, CardinalConnectivity.ensure(level));
		assertEquals(Terrain.EMPTY, level.map[4 + 6]);
	}

	private static class MemoryPreferences implements Preferences {
		private final Map<String, Object> m = new HashMap<>();
		@Override public Preferences putBoolean(String k, boolean v){ m.put(k, v); return this; }
		@Override public Preferences putInteger(String k, int v){ m.put(k, v); return this; }
		@Override public Preferences putLong(String k, long v){ m.put(k, v); return this; }
		@Override public Preferences putFloat(String k, float v){ m.put(k, v); return this; }
		@Override public Preferences putString(String k, String v){ m.put(k, v); return this; }
		@Override public Preferences put(Map<String, ?> vals){ m.putAll(vals); return this; }
		@Override public boolean getBoolean(String k){ return getBoolean(k, false); }
		@Override public int getInteger(String k){ return getInteger(k, 0); }
		@Override public long getLong(String k){ return getLong(k, 0); }
		@Override public float getFloat(String k){ return getFloat(k, 0); }
		@Override public String getString(String k){ return getString(k, ""); }
		@Override public boolean getBoolean(String k, boolean d){ Object v = m.get(k); return v instanceof Boolean ? (Boolean) v : d; }
		@Override public int getInteger(String k, int d){ Object v = m.get(k); return v instanceof Integer ? (Integer) v : d; }
		@Override public long getLong(String k, long d){ Object v = m.get(k); return v instanceof Long ? (Long) v : d; }
		@Override public float getFloat(String k, float d){ Object v = m.get(k); return v instanceof Float ? (Float) v : d; }
		@Override public String getString(String k, String d){ Object v = m.get(k); return v instanceof String ? (String) v : d; }
		@Override public Map<String, ?> get(){ return m; }
		@Override public boolean contains(String k){ return m.containsKey(k); }
		@Override public void clear(){ m.clear(); }
		@Override public void remove(String k){ m.remove(k); }
		@Override public void flush(){ }
	}
}
