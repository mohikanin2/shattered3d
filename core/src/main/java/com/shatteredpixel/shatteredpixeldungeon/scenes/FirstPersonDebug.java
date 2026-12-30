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
	static final boolean ON = LIST != null || TEST;

	static boolean gallery(){ return LIST != null; }

	static void frame( FirstPersonView view ){
		try {
			if (LIST != null) sheets(view);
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

	private static int stage = 0, swings, startHP, hits, startPos, ratPos;
	private static float wait, turn, hurtBefore;
	private static Rat rat;

	private static void check( String what, boolean ok ){
		System.out.println("FPTEST " + (ok ? "ok   " : "FAIL ") + what);
	}

	private static void face( float x, float z ){
		FirstPersonView.aimAt(x, z);
	}

	private static void test(){
		if (!Dungeon.hero.ready && stage != 2 && stage != 4) return;
		wait += Game.elapsed;
		Level l = Dungeon.level;
		int w = l.width(), pos = Dungeon.hero.pos;
		switch (stage){
			case 0:
				if (wait < 1.5f) return;
				for (Mob m : l.mobs.toArray(new Mob[0])) { if (m.sprite != null) m.sprite.killAndErase(); m.destroy(); }
				Dungeon.hero.HT = Dungeon.hero.HP = 500;
				int best = -1;
				for (int c = 0; c < l.length(); c++){
					if (l.heroFOV[c] && l.passable[c] && Actor.findChar(c) == null && l.distance(c, pos) >= 2 && l.distance(c, pos) <= 4
							&& l.heaps.get(c) == null && l.traps.get(c) == null && l.getTransition(c) == null) best = c;
				}
				check("room for the test", best != -1);
				if (best == -1) { stage = 9; System.out.println("FPTEST end"); return; }
				rat = new Rat();
				rat.pos = best;
				rat.HP = rat.HT = 40;
				rat.state = rat.HUNTING;
				GameScene.add(rat);
				rat.beckon(pos);
				next(); turn = Actor.now(); ratPos = rat.pos; startPos = pos;
				break;
			case 1: //standing still
				if (wait < 2f) return;
				check("standing still: no turn passes", Actor.now() == turn && rat.pos == ratPos && pos == startPos);
				next();
				break;
			case 2: //running away, to the open neighbour furthest from the rat
				if (wait > 3f){
					FirstPersonView.testInput = 0;
					check("walking moves the hero", pos != startPos);
					check("walking lets turns pass: " + (Actor.now() - turn), Actor.now() > turn);
					check("the rat follows: " + ratPos + " -> " + rat.pos + ", distance " + l.distance(rat.pos, pos), rat.pos != ratPos);
					next();
					return;
				}
				int to = pos; float far = -1;
				for (int d : new int[]{-1, 1, -w, w}){
					int c = pos + d;
					if (!l.passable[c] || Actor.findChar(c) != null || l.heaps.get(c) != null || l.getTransition(c) != null) continue;
					float dist = l.trueDistance(c, rat.pos);
					if (dist > far) { far = dist; to = c; }
				}
				if (to != pos) face(to % w + 0.5f, to / w + 0.5f);
				FirstPersonView.testInput = 1;
				break;
			case 3: //stopping freezes the chase
				if (wait < 0.5f) { turn = Actor.now(); ratPos = rat.pos; return; }
				if (wait < 2f) return;
				check("stopping stops the rat", Actor.now() == turn && rat.pos == ratPos);
				next(); startHP = Dungeon.hero.HP;
				break;
			case 4: //closing in
				face(rat.pos % w + 0.5f, rat.pos / w + 0.5f);
				if (Dungeon.hero.ready && l.adjacent(pos, rat.pos)){
					FirstPersonView.testInput = 0;
					if (wait < 100) { wait = 100; return; }
					if (wait < 100.5f) return;
					check("next to the rat: crosshair finds it", FirstPersonView.aimed() == rat);
					check("next to the rat: click attacks it", FirstPersonView.target(false) == rat.pos);
					FirstPersonView.aimAway();
					check("looking away: click does not attack", FirstPersonView.target(false) != rat.pos);
					next();
					return;
				}
				if (wait < 99) FirstPersonView.testInput = 1;
				if (wait > 15 && wait < 99) { check("reach the rat", false); stage = 9; System.out.println("FPTEST end"); }
				break;
			case 5: //fighting
				if (wait < 0.6f) return;
				if (!rat.isAlive()){
					check("rat dies after " + swings + " swings", true);
					check("the rat strikes back, hero lost " + (startHP - Dungeon.hero.HP), Dungeon.hero.HP < startHP);
					stage = 9;
					System.out.println("FPTEST end");
					return;
				}
				if (swings > 60) { check("kill the rat, HP " + rat.HP, false); stage = 9; System.out.println("FPTEST end"); return; }
				FirstPersonView.lookAtShown(rat);
				int cell = FirstPersonView.target(false);
				if (cell != rat.pos) { check("aim during the fight", false); stage = 9; System.out.println("FPTEST end"); return; }
				swings++;
				FirstPersonView.swing();
				GameScene.handleCell(cell);
				wait = 0;
				break;
		}
	}

	private static void next(){ stage++; wait = 0; }
}
