/*
 * Checks for the first person mode (GPL-3.0-or-later). Does nothing unless started with
 *   SPD_FP_GALLERY=<file with names>  model sheets, one page every 3 seconds
 *   SPD_FP_TEST=1                     scripted test of walking and fighting, prints FPTEST lines
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Matrix4;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

class FirstPersonDebug {

	private static final String LIST = System.getenv("SPD_FP_GALLERY");
	private static final boolean TEST = System.getenv("SPD_FP_TEST") != null;
	static final boolean ON = LIST != null || TEST || FirstPersonArt.DIR != null;

	static boolean gallery(){ return LIST != null || FirstPersonArt.DIR != null; }

	static void frame( FirstPersonView view ){
		try {
			if (FirstPersonArt.DIR != null) FirstPersonArt.frame(view);
			else if (LIST != null) sheets(view);
			else test();
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	//---- model sheets ----
	//Lines of the list: "mob Rat", "item melee.Sword" (one cell each) or "anim Rat" (one row each)

	private static final int COLS = 8, ROWS = 4;
	private static final boolean LOOK_AROUND = System.getenv("SPD_FP_TURN") != null; //each model turned 45 degrees more
	private static List<String> lines;
	private static Image[] images;
	private static Item[] things;
	private static float clock;
	private static int page = -1;

	private static void sheets( FirstPersonView view ) throws Exception {
		if (lines == null){
			lines = Files.readAllLines(Paths.get(LIST));
			images = new Image[lines.size()];
			things = new Item[lines.size()];
			for (int i = 0; i < images.length; i++){
				String[] l = lines.get(i).split(" ");
				String root = "com.shatteredpixel.shatteredpixeldungeon.";
				try {
					if (l[0].equals("item")) {
						Item it = (Item)Class.forName(root + "items.weapon." + l[1]).getDeclaredConstructor().newInstance();
						images[i] = new ItemSprite(it.image());
					} else if (l[0].equals("thing")) {
						things[i] = (Item)Class.forName(root + "items." + l[1]).getDeclaredConstructor().newInstance();
						images[i] = new ItemSprite(things[i].image());
					} else if (l[0].equals("crate")) {
						images[i] = new ItemSprite(com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.class.getField(l[1]).getInt(null));
					} else if (l[0].equals("tile")) {
						images[i] = new Image("environment/tiles_" + l[1] + ".png");
					} else {
						images[i] = (Image)Class.forName(root + "sprites." + (l[1].contains("$") ? l[1] : l[1] + "Sprite")).getDeclaredConstructor().newInstance();
					}
				} catch (Throwable e) {
					System.out.println("FPGALLERY missing " + lines.get(i) + ": " + e);
				}
			}
		}
		clock += Game.elapsed;
		view.parent.bringToFront(view); //over the interface
		boolean anim = lines.get(0).startsWith("anim");
		int per = anim ? ROWS : COLS*ROWS;
		int now = (int)(clock / 3f);
		if (now * per >= images.length) { if (page != -2) System.out.println("FPGALLERY end"); page = -2; return; }
		if (now != page) { page = now; System.out.println("FPGALLERY page " + page); }

		Gdx.gl.glClearColor(0.22f, 0.24f, 0.28f, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
		//one unit per column; seen slightly from above
		float hh = COLS * Game.height / (float)Game.width;
		Matrix4 m = new Matrix4().setToOrtho(0, COLS, 0, hh, -10, 10);
		for (int k = 0; k < per && page*per + k < images.length; k++){
			Image img = images[page*per + k];
			if (img == null || img.texture == null) continue;
			for (int c = 0; c < (anim ? COLS : 1); c++){
				int col = anim ? c : k % COLS, row = anim ? k : k / COLS;
				com.watabou.utils.RectF f = anim ? animFrame((CharSprite)img, c) : img.frame();
				if (f == null) continue;
				float w = f.width()*img.texture.width, h = f.height()*img.texture.height;
				float size = 0.8f / Math.max(Math.max(w, h), 12f);
				Matrix4 at = new Matrix4(m).translate(col + 0.5f, hh - (row + 0.88f)*hh/ROWS, 0).rotate(1, 0, 0, 15);
				view.studio(at);
				float yaw = LOOK_AROUND ? k * (float)Math.PI/4 : 0.65f;
				view.upright(0, 0, 0, (float)Math.cos(yaw), -(float)Math.sin(yaw));
				String[] l = lines.get(page*per + k).split(" ");
				if (l[0].equals("thing")) { view.item(img, things[page*per + k], size); continue; }
				if (l[0].equals("crate")) { view.solid(img.texture, f, size, 1f, w/2f, 0, FirstPersonView.Shape.CRATE); continue; }
				if (l[0].equals("tile")) {
					view.studio(at.scale(0.6f, 0.6f, 0.6f));
					view.furniture(img.texture, Integer.parseInt(l[2]), 0, 0, l[3].equals("round"));
					continue;
				}
				view.model(img.texture, f, size, lines.get(page*per + k).startsWith("item") ? 0.6f : FirstPersonView.FAT);
			}
		}
	}

	//idle, three of walking, two of attacking, two of dying
	private static com.watabou.utils.RectF animFrame( CharSprite s, int c ){
		MovieClip.Animation a = s.animation(c == 0 ? 0 : c < 4 ? 1 : c < 6 ? 2 : 4);
		if (a == null || a.frames == null || a.frames.length == 0) return null;
		int n = a.frames.length;
		int i = c == 0 ? 0 : c < 4 ? (c-1)*n/3 : c == 4 ? n/3 : c == 5 ? 2*n/3 : c == 6 ? n/2 : n-1;
		return a.frames[Math.min(i, n-1)];
	}

	//---- scripted test ----

	private static int stage = 0, startPos, goal, ratPos, startHP, clicks;
	private static float wait, held = Float.NaN;
	private static Rat rat;

	private static void check( String what, boolean ok ){
		System.out.println("FPTEST " + (ok ? "ok   " : "FAIL ") + what);
	}

	private static void shot( String name ){
		com.badlogic.gdx.graphics.Pixmap p = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0, 0, Game.width, Game.height);
		com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(System.getenv("SPD_FP_TEST") + "/" + name + ".png"), p, -1, true);
		p.dispose();
	}

	private static void end(){ stage = 99; System.out.println("FPTEST end"); Game.switchScene(TitleScene.class); }

	//the pointer position over the middle of a square
	private static float[] over( int c ){
		int w = Dungeon.level.width();
		return FirstPersonView.onScreen(c % w + 0.5f, 0, c / w + 0.5f);
	}

	private static boolean free( Level l, int c ){
		return l.heroFOV[c] && l.passable[c] && !l.solid[c] && Actor.findChar(c) == null && l.heaps.get(c) == null
				&& l.traps.get(c) == null && l.getTransition(c) == null;
	}

	private static int farthest( Level l, int pos, int max ){
		int best = -1;
		for (int c = 0; c < l.length(); c++){
			if (free(l, c) && l.distance(c, pos) <= max && (best == -1 || l.distance(c, pos) > l.distance(best, pos))) best = c;
		}
		return best;
	}

	private static void test(){
		Level l = Dungeon.level;
		int w = l.width(), pos = Dungeon.hero.pos;
		wait += Game.elapsed;
		if (clickNext){
			//a real click, where the crosshair is
			clickNext = false;
			int x = Game.width/2, y = Game.height/2;
			com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(x, y, 0, com.watabou.input.PointerEvent.Type.DOWN, com.watabou.input.PointerEvent.LEFT));
			com.watabou.input.PointerEvent.addPointerEvent(new com.watabou.input.PointerEvent(x, y, 0, com.watabou.input.PointerEvent.Type.UP, com.watabou.input.PointerEvent.LEFT));
			return;
		}
		if (stage >= 8) { more(); return; }
		switch (stage){
			case 0:
				if (wait < 2f) return;
				for (Mob m : l.mobs.toArray(new Mob[0])) { if (m.sprite != null) m.sprite.killAndErase(); m.destroy(); }
				Dungeon.hero.HT = Dungeon.hero.HP = 500;
				float from = FirstPersonView.yaw();
				FirstPersonView.look(Game.width, 0);
				check("a screen width of mouse movement is a full turn",
						Math.abs(FirstPersonView.yaw() - from - 2*Math.PI) < 0.001);
				goal = farthest(l, pos, 4);
				check("a square to walk to", goal != -1);
				if (goal == -1) { end(); return; }
				FirstPersonView.aimAt(goal % w + 0.5f, goal / w + 0.5f);
				next();
				break;
			case 1: //click on a square
				if (wait < 0.5f) return;
				float[] p = over(goal);
				int got = FirstPersonView.pick(p[0], p[1], false);
				System.out.println("FPTEST info screen " + p[0] + "," + p[1] + " from " + pos + " goal " + goal + " w " + w + " terrain " + l.map[goal]);
				shot("pick");
				check("pointer over a square gives that square: " + got + " / " + goal, got == goal);
				startPos = pos;
				held = FirstPersonView.yaw();
				FirstPersonView.clicked();
				GameScene.handleCell(goal);
				next();
				break;
			case 2:
				if (wait > 0.15f && clicks++ == 0) shot("path");
				if (wait < 4f) return;
				check("a click and the walk do not turn the view", FirstPersonView.yaw() == held);
				check("a click walks the hero there: " + pos + " / " + goal, pos == goal);
				next();
				break;
			case 3: { //keys: walk, release, stand in the middle of a square
				if (wait < 0.05f) {
					int to = -1;
					for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d) && free(l, pos + 2*d)) to = pos + d;
					if (to == -1) for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) to = pos + d;
					FirstPersonView.aimAt(to % w + 0.5f, to / w + 0.5f);
					startPos = pos;
				}
				if (wait < 0.5f) { FirstPersonView.control(1, 0, 0); return; }
				if (wait < 1.5f) return;
				float[] e = FirstPersonView.eye();
				check("keys walk the hero", pos != startPos);
				check("released keys: stops in the middle of a square " + (e[0] % 1) + "," + (e[1] % 1),
						Math.abs(e[0] % 1 - 0.5f) < 0.01f && Math.abs(e[1] % 1 - 0.5f) < 0.01f);
				startPos = pos;
				next();
				break;
			}
			case 4: //a monster shows up during a clicked walk
				if (wait < 1f) return;
				check("stays put after the release", pos == startPos);
				goal = farthest(l, pos, 6);
				FirstPersonView.aimAt(goal % w + 0.5f, goal / w + 0.5f);
				FirstPersonView.clicked();
				GameScene.handleCell(goal);
				next();
				break;
			case 5:
				if (wait < 0.1f) return;
				int at = -1;
				for (int d : new int[]{-1, 1, -w, w, -w-1, -w+1, w-1, w+1}){
					int c = goal + d;
					if (free(l, c) && c != pos && l.distance(c, pos) >= 2) { at = c; break; }
				}
				if (at == -1) { check("room for a rat", false); end(); return; }
				rat = new Rat();
				rat.pos = at;
				rat.state = rat.PASSIVE;
				rat.HP = rat.HT = 40;
				GameScene.add(rat);
				next();
				break;
			case 6:
				if (wait < 2.5f) return;
				check("danger stops the walk", pos != goal && Dungeon.hero.curAction == null);
				FirstPersonView.aimAt(rat.pos % w + 0.5f, rat.pos / w + 0.5f);
				clicks = 0;
				next();
				break;
			case 7: { //click on the monster until the hero stands next to it and hits
				if (!Dungeon.hero.ready) return;
				//the player aims with the mouse; nothing turns the view for them
				if (wait < 0.8f) { FirstPersonView.aimAt(rat.pos % w + 0.5f, rat.pos / w + 0.5f); return; }
				wait = 0;
				float[] q = FirstPersonView.onScreen(rat.pos % w + 0.5f, 0.2f, rat.pos / w + 0.5f);
				int cell = FirstPersonView.pick(q[0], q[1], false);
				if (cell != rat.pos) { System.out.println("FPTEST info cell " + cell + " hero " + pos + " rat " + rat.pos + " w " + w + " fov " + l.heroFOV[rat.pos] + " shown " + rat.sprite.visible + " screen " + q[0] + "," + q[1] + " terrain " + (cell < 0 ? -1 : l.map[cell])); shot("rat"); check("pointer over the rat gives its square", false); end(); return; }
				if (!l.adjacent(pos, rat.pos) && startPos != -1){
					check("an enemy out of reach: grey crosshair", FirstPersonView.crosshairColor(cell) == 0x888888);
					FirstPersonView.aimCentre(rat.pos % w + 0.5f, 0.2f, rat.pos / w + 0.5f);
					startPos = -1;
					ratPos = pos;
					wait = -1f;
					clickNext = true;
					return;
				}
				if (startPos == -1 && !l.adjacent(pos, rat.pos)){
					check("a click on it does not walk up to it", pos == ratPos);
					int near = -1;
					for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) near = pos + d;
					if (near == -1) { check("room next to the hero", false); end(); return; }
					rat.pos = near;
					rat.sprite.place(near);
					Dungeon.observe();
					wait = 0;
					return;
				}
				if (l.adjacent(pos, rat.pos) && startHP == 0) check("an enemy in reach: red crosshair", FirstPersonView.crosshairColor(cell) == 0xFF3333);
				if (l.adjacent(pos, rat.pos) && startHP == 0) { startHP = rat.HP; shot("fight"); }
				if (rat.HP < 40) {
					check("a click on the rat hits it", true);
					rat.sprite.killAndErase(); rat.destroy();
					next(); return;
				}
				System.out.println("FPTEST info dist " + l.distance(pos, rat.pos) + " hero " + pos + " rat " + rat.pos + " hp " + rat.HP + " action " + Dungeon.hero.curAction);
				if (++clicks > 25) { check("a click on the rat hits it", false); end(); return; }
				FirstPersonView.clicked();
				GameScene.handleCell(cell);
				break;
			}
		}
	}

	//a free square next to the hero with another free one behind it
	private static int straight( Level l, int pos ){
		int w = l.width();
		for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d) && free(l, pos + 2*d)) return pos + d;
		return -1;
	}

	//the crosshair this far to the side of the rat
	private static void aside( float by ){
		int w = Dungeon.level.width();
		float x = rat.pos % w + 0.5f, z = rat.pos / w + 0.5f;
		float[] e = FirstPersonView.eye();
		float len = (float)Math.hypot(x - e[0], z - e[1]);
		FirstPersonView.aimCentre(x - (z - e[1])/len*by, 0.4f, z + (x - e[0])/len*by);
	}

	//pressed and released at once
	private static void key( int code ){
		com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(code, true));
		com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(code, false));
	}

	private static void space(){
		com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(com.badlogic.gdx.Input.Keys.SPACE, true));
		com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(com.badlogic.gdx.Input.Keys.SPACE, false));
	}

	private static int thing = -1;
	private static boolean clickNext, packShown;
	private static float turns;
	static boolean holding;

	private static void more(){
		Level l = Dungeon.level;
		int w = l.width(), pos = Dungeon.hero.pos;
		switch (stage){
			case 8: {
				if (wait < 1f || !Dungeon.hero.ready) return;
				for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) thing = pos + d;
				if (thing == -1) { check("room for an item", false); end(); return; }
				l.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(10), thing);
				Dungeon.observe();
				FirstPersonView.aimAt(thing % w + 0.5f, thing / w + 0.5f);
				next(); break;
			}
			case 9: {
				if (wait < 0.5f) return;
				float[] q = FirstPersonView.onScreen(thing % w + 0.5f, 0.45f, thing / w + 0.5f);
				check("pointing at the top of an item gives its square", FirstPersonView.pick(q[0], q[1], false) == thing);
				check("an item: yellow crosshair", FirstPersonView.crosshairColor(thing) == 0xFFDD33);
				next(); break;
			}
			case 10:
				if (pos != thing && wait < 1f) { FirstPersonView.control(1, 0, 0); return; }
				if (wait < 1.5f) return;
				check("walking onto an item picks it up", pos == thing && l.heaps.get(thing) == null);
				l.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(3), pos);
				next(); break;
			case 11:
				if (wait < 0.5f) return;
				if (clicks != -1) {
					check("an item dropped underfoot stays", l.heaps.get(pos) != null);
					space(); clicks = -1; wait = 0;
					return;
				}
				if (wait < 1.5f) return;
				check("space picks the item up", l.heaps.get(thing) == null);
				thing = -1;
				for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) thing = pos + d;
				if (thing == -1) { check("room for a chest", false); end(); return; }
				com.shatteredpixel.shatteredpixeldungeon.items.Heap h = l.drop(new com.shatteredpixel.shatteredpixeldungeon.items.Gold(5), thing);
				h.type = com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.CHEST;
				h.sprite.view(h).place(thing);
				Dungeon.observe();
				FirstPersonView.aimAt(thing % w + 0.5f, thing / w + 0.5f);
				next(); break;
			case 12: {
				if (wait < 0.5f) return;
				float[] q = FirstPersonView.onScreen(thing % w + 0.5f, 0.6f, thing / w + 0.5f);
				int cell = FirstPersonView.pick(q[0], q[1], false);
				check("pointing at the top of a chest gives its square", cell == thing);
				startPos = pos;
				GameScene.handleCell(cell);
				next(); break;
			}
			case 13:
				if (wait < 3f) return;
				check("a click opens the chest without walking round it",
						pos == startPos && l.heaps.get(thing) != null && l.heaps.get(thing).type == com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.HEAP);
				goal = farthest(l, pos, 4);
				if (!FirstPersonView.mapOpen()){
					int[] corner = {Game.width - 60, (int)(Game.height*0.25f)};
					check("a click on the small map opens the large one", FirstPersonView.mapClick(corner[0], corner[1]) && FirstPersonView.mapOpen());
				}
				next(); break;
			case 14: {
				if (wait < 0.5f) return;
				float[] q = FirstPersonView.mapPoint(goal);
				FirstPersonView.mapClick(q[0], q[1]);
				startPos = pos;
				next(); break;
			}
			case 15:
				if (wait < 1.5f) return;
				shot("map");
				check("a click on the map only marks the way", FirstPersonView.marked() == goal && pos == startPos);
				FirstPersonView.mapClick(1, 1);
				Dungeon.hero.pos = l.exit();
				Dungeon.hero.sprite.place(l.exit());
				Dungeon.observe();
				next(); break;
			case 16:
				if (wait < 1.5f) return;
				check("standing on the stairs does nothing by itself", Dungeon.depth == 1);
				space(); next(); break;
			case 17:
				if (wait < 4f) return;
				check("space takes the stairs, floor " + Dungeon.depth, Dungeon.depth == 2);
				next(); break;
			case 18:
				if (wait < 2f || !Dungeon.hero.ready) return;
				key(com.badlogic.gdx.Input.Keys.M);
				next(); break;
			case 19:
				if (wait < 0.5f) return;
				check("M opens the map", FirstPersonView.mapOpen());
				key(com.badlogic.gdx.Input.Keys.M);
				next(); break;
			case 20:
				if (wait < 0.5f) return;
				check("M closes the map", !FirstPersonView.mapOpen());
				startPos = pos;
				key(com.badlogic.gdx.Input.Keys.S);
				next(); break;
			case 21:
				if (wait < 0.5f) return;
				check("a tap of S takes the magnifier without a step", pos == startPos && GameScene.examining());
				key(com.badlogic.gdx.Input.Keys.S);
				next(); break;
			case 22:
				if (wait < 2f || !Dungeon.hero.ready) return;
				check("a second tap searches and puts it away", !GameScene.examining());
				packShown = GameScene.backpackShown();
				key(com.badlogic.gdx.Input.Keys.E);
				next(); break;
			case 23:
				if (wait < 0.5f) return;
				check("E opens or hides the backpack", GameScene.backpackShown() != packShown);
				shot("pack");
				key(com.badlogic.gdx.Input.Keys.E);
				next(); break;
			case 24: {
				if (wait < 1f || !Dungeon.hero.ready) return;
				for (Mob m : l.mobs.toArray(new Mob[0])) { if (m.sprite != null) m.sprite.killAndErase(); m.destroy(); }
				int near = -1;
				for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) near = pos + d;
				if (near == -1) { check("room for a second rat", false); end(); return; }
				rat = new Rat();
				rat.pos = near;
				rat.state = rat.PASSIVE;
				rat.HP = rat.HT = 1000;
				GameScene.add(rat);
				Dungeon.observe();
				next(); break;
			}
			case 25:
				if (wait < 1f) { FirstPersonView.aimCentre(rat.pos % w + 0.5f, 0.2f, rat.pos / w + 0.5f); return; }
				turns = com.shatteredpixel.shatteredpixeldungeon.Statistics.duration + Actor.now();
				holding = true;
				next(); break;
			case 26: {
				FirstPersonView.aimCentre(rat.pos % w + 0.5f, 0.2f, rat.pos / w + 0.5f);
				if (wait < 5f) return;
				holding = false;
				float spent = com.shatteredpixel.shatteredpixeldungeon.Statistics.duration + Actor.now() - turns;
				check("holding the button keeps attacking, turns " + spent, spent >= 3);
				rat.sprite.killAndErase(); rat.destroy();
				next(); break;
			}
			case 27: {
				if (wait < 1f || !Dungeon.hero.ready) return;
				int back = -1;
				for (int d : new int[]{-1, 1, -w, w}) if (free(l, pos + d)) back = pos + d;
				if (back == -1) { check("room behind the hero", false); end(); return; }
				//face away from that square
				int ahead = 2*pos - back;
				FirstPersonView.aimAt(ahead % w + 0.5f, ahead / w + 0.5f);
				startPos = pos;
				com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(com.badlogic.gdx.Input.Keys.S, true));
				next(); break;
			}
			case 28:
				if (wait < 0.6f) return;
				com.watabou.input.KeyEvent.addKeyEvent(new com.watabou.input.KeyEvent(com.badlogic.gdx.Input.Keys.S, false));
				next(); break;
			case 29:
				if (wait < 0.5f) return;
				check("holding S walks back without the magnifier", pos != startPos && !GameScene.examining());
				next(); break;
			case 30: {
				if (wait < 1f || !Dungeon.hero.ready) return;
				thing = straight(l, pos);
				if (thing == -1) { check("open floor for the trap", false); end(); return; }
				rat = new Rat();
				rat.pos = 2*thing - pos;
				rat.state = rat.PASSIVE;
				rat.HP = rat.HT = 1000;
				GameScene.add(rat);
				Dungeon.observe();
				next(); break;
			}
			case 31: {
				if (wait < 1f) { aside(0); return; }
				check("pointing at a creature gives it", FirstPersonView.pick(Game.width/2f, Game.height/2f, true) == rat.pos);
				aside(0.66f);
				next(); break;
			}
			case 32:
				if (wait < 0.3f) return;
				check("just beside it: a shot goes to it", FirstPersonView.pick(Game.width/2f, Game.height/2f, true) == rat.pos);
				check("just beside it: a click does not", FirstPersonView.pick(Game.width/2f, Game.height/2f, false) != rat.pos);
				aside(1.3f);
				next(); break;
			case 33:
				if (wait < 0.3f) return;
				check("well beside it: the shot goes where pointed", FirstPersonView.pick(Game.width/2f, Game.height/2f, true) != rat.pos);
				rat.sprite.killAndErase(); rat.destroy();
				l.setTrap(new com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap().reveal(), thing);
				Level.set(thing, com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.TRAP);
				FirstPersonView.aimAt(thing % w + 0.5f, thing / w + 0.5f);
				startPos = pos;
				next(); break;
			case 34:
				if (wait < 0.15f) { FirstPersonView.control(1, 0, 0); return; }
				if (wait < 1f) return;
				check("walking goes round a trap", pos != thing && l.traps.get(thing).active);
				Level.set(thing, com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY);
				l.traps.remove(thing);
				next(); break;
			case 35:
				if (wait < 1f || !Dungeon.hero.ready) return;
				thing = straight(l, pos);
				if (thing == -1) { check("open floor for the chasm", false); end(); return; }
				Level.set(thing, com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM);
				Dungeon.observe();
				FirstPersonView.aimAt(thing % w + 0.5f, thing / w + 0.5f);
				startPos = pos;
				next(); break;
			case 36:
				if (wait < 1f) { FirstPersonView.control(1, 0, 0); return; }
				shot("chasm");
				check("straight at a chasm: the hero stays and is asked", pos == startPos && GameScene.interfaceBlockingHero());
				end(); break;
		}
	}

	private static void next(){ stage++; wait = 0; }
}
