/*
 * First person mode for Shattered Pixel Dungeon (GPL-3.0-or-later).
 * The level, turns and rules are the original ones; this class only draws the level
 * in 3D from the hero's eyes, with the game's own tile and sprite textures,
 * and holds the direction the hero faces.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.glutils.ImmediateModeRenderer20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glscripts.Script;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

import java.util.HashMap;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class FirstPersonView extends Gizmo {

	//where the hero looks, in radians: 0 = north, clockwise. Kept between floors.
	private static float yaw = 0f, pitch = -0.1f;
	private static final int RANGE = 12;

	//Sizes follow the sprites of the 2D game: a tile is 16 pixels wide and the hero is 15 pixels tall,
	//and so are gnolls, guards and most other humanoids. SCALE turns a pixel into world units.
	private static final float SCALE = 1.3f;
	private static final float PX = SCALE / 16f;
	private static final float TILE_H = SCALE;      //height one wall tile covers
	private static final float WALL_H = 1.75f;      //room height
	private static final float EYE_H = 13.2f * PX;  //the hero's eyes, 13 of his 15 pixels up
	private static final float BAND = (WALL_H - TILE_H) / TILE_H;
	private static final float BEVEL = 0.18f;   //how much of an outer wall corner is cut off
	private static final float FOG = 0.11f;

	private static final String VERT =
			"attribute vec4 a_position;\n" +
			"attribute vec4 a_color;\n" +
			"attribute vec2 a_texCoord0;\n" +
			"uniform mat4 u_projModelView;\n" +
			"varying vec4 v_col;\n" +
			"varying vec2 v_uv;\n" +
			"varying float v_fog;\n" +
			"void main() {\n" +
			"  gl_Position = u_projModelView * a_position;\n" +
			"  v_col = a_color;\n" +
			"  v_uv = a_texCoord0;\n" +
			"  v_fog = clamp(exp(-gl_Position.w * " + FOG + "), 0.0, 1.0);\n" +
			"}\n";
	private static final String FRAG =
			"#ifdef GL_ES\nprecision mediump float;\n#endif\n" +
			"uniform sampler2D u_sampler0;\n" +
			"varying vec4 v_col;\n" +
			"varying vec2 v_uv;\n" +
			"varying float v_fog;\n" +
			"void main() {\n" +
			"  vec4 c = texture2D(u_sampler0, v_uv);\n" +
			"  if (c.a < 0.5) discard;\n" +
			"  gl_FragColor = vec4(c.rgb * v_col.rgb * v_fog, 1.0);\n" +
			"}\n";

	private ShaderProgram shader;
	private ImmediateModeRenderer20 r;
	private PerspectiveCamera cam;
	private Matrix4 proj;
	//position of the hero in tiles. It moves freely inside Dungeon.hero.pos; entering another cell is a turn.
	private float eyeX = -1, eyeY, lookX, lookY;
	//World clock. It only runs while the hero walks or a turn is being played, so standing still freezes everything.
	private float time, flow, dt;
	private float walked, swing;
	private static FirstPersonView inst;

	//state while a cell is being emitted
	private float light;
	private float tr = 1f, tg = 1f, tb = 1f;
	private float u0, v0, u1, v1;
	//unit vector pointing to the right of the view, for sprites that face the viewer
	private float rightX, rightZ;

	private static final float WALK = 3.2f;     //tiles per second at normal speed
	private static final float BODY = 0.22f;    //distance kept from walls and creatures
	private static final float SWING = 0.3f;

	public FirstPersonView(){
		inst = this;
		STATUSES.clear();
		DYING.clear();
		MISSILES.clear();
	}

	public static void look( float dx, float dy ){
		yaw += dx * 0.005f;
		pitch = Math.max(-0.7f, Math.min(0.5f, pitch - dy * 0.004f));
	}

	private static boolean open( Level level, int x, int y ){
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return false;
		int c = x + y*level.width();
		return (level.passable[c] || level.avoid[c]) && Actor.findChar(c) == null;
	}

	//called every frame with the held movement keys
	public static void control( float forward, float side, float turn ){
		if (testInput != 0) forward = testInput;
		if (inst != null && Dungeon.hero != null && Dungeon.level != null) inst.walk(forward, side, turn);
	}

	private void walk( float forward, float side, float turn ){
		Level level = Dungeon.level;
		Hero hero = Dungeon.hero;
		int w = level.width(), hx = hero.pos % w, hy = hero.pos / w;
		yaw += turn * 2.4f * Game.elapsed;

		//new floor, teleport or a long push
		if (eyeX < 0 || Math.abs(eyeX - hx - 0.5f) > 1.6f || Math.abs(eyeY - hy - 0.5f) > 1.6f){
			eyeX = hx + 0.5f;
			eyeY = hy + 0.5f;
		}

		float len = (float)Math.sqrt(forward*forward + side*side);
		float nx = eyeX, ny = eyeY;
		if (len > 0 && hero.isAlive() && hero.paralysed == 0 && !hero.rooted){
			float d = WALK * hero.speed() * Math.min(0.05f, Game.elapsed) / len;
			float sin = (float)Math.sin(yaw), cos = (float)Math.cos(yaw);
			nx += (sin*forward + cos*side) * d;
			ny += (-cos*forward + sin*side) * d;
		}

		int sx = nx >= hx + 1 ? 1 : nx < hx ? -1 : 0;
		int sy = ny >= hy + 1 ? 1 : ny < hy ? -1 : 0;
		//one border at a time, so nobody slips diagonally between two walls
		if (sx != 0 && !open(level, hx + sx, hy)) sx = 0;
		if (sy != 0 && (sx != 0 || !open(level, hx, hy + sy))) sy = 0;
		if (len > 0 && (sx != 0 || sy != 0) && hero.ready && !GameScene.interfaceBlockingHero()){
			enter(level, hero, hx + sx + (hy + sy)*w);
		}

		//until the turn has moved the hero, stay inside the current cell
		float e = 0.001f;
		nx = Math.max(hx + (open(level, hx-1, hy) ? e : BODY), Math.min(hx + 1 - (open(level, hx+1, hy) ? e : BODY), nx));
		ny = Math.max(hy + (open(level, hx, hy-1) ? e : BODY), Math.min(hy + 1 - (open(level, hx, hy+1) ? e : BODY), ny));
		float moved = Math.abs(nx - eyeX) + Math.abs(ny - eyeY);
		if (len > 0 && moved > 0.0005f){
			flow = 0.1f;
			walked += moved;
		}
		eyeX = nx;
		eyeY = ny;
	}

	private void enter( Level level, Hero hero, int cell ){
		if (GameScene.cancelCellSelector()) return;
		LevelTransition tr = level.getTransition(cell);
		if (tr != null && tr.type != LevelTransition.Type.REGULAR_EXIT){
			//walking over the way up must not leave the floor; a click does that
			hero.curAction = new HeroAction.Move(cell);
		} else if (!hero.handle(cell)){
			return;
		}
		hero.ready = false;
		hero.next();
	}

	//the creature under the crosshair, not hidden behind a wall
	static Mob aimed(){
		if (inst == null || Dungeon.level == null) return null;
		float dx = (float)Math.sin(yaw), dy = -(float)Math.cos(yaw);
		float best = inst.wallDistance() + 0.4f;
		Mob found = null;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (m.sprite == null || !m.sprite.visible || !Dungeon.level.heroFOV[m.pos]) continue;
			Vis v = inst.vis(m);
			float mx = v.x - inst.eyeX, my = v.z - inst.eyeY;
			float along = mx*dx + my*dy, off = Math.abs(mx*dy - my*dx);
			float half = Math.max(0.32f, Math.min(0.9f, m.sprite.width() * PX * 0.45f));
			if (along > 0 && along < best && off < half){
				best = along;
				found = m;
			}
		}
		return found;
	}

	private float wallDistance(){
		float dx = (float)Math.sin(yaw), dy = -(float)Math.cos(yaw);
		int w = Dungeon.level.width();
		for (float d = 0; d < RANGE; d += 0.05f){
			int c = (int)(eyeX + dx*d) + (int)(eyeY + dy*d)*w;
			if (c < 0 || c >= Dungeon.level.length()) return d;
			if (c != Dungeon.hero.pos && Dungeon.level.losBlocking[c] && Dungeon.level.solid[c]) return d;
		}
		return RANGE;
	}

	//The cell a click acts on, or -1 when the swing only cuts the air.
	//choosing: a spell, throw or examine is waiting for a target, or the click only asks for information
	static int target( boolean choosing ){
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (inst == null) return -1;
		Mob m = aimed();
		if (m != null){
			if (choosing) return m.pos;
			boolean near = level.adjacent(hero.pos, m.pos);
			return (m.heroShouldInteract() ? near : hero.canAttack(m)) ? m.pos : -1;
		}
		float dx = (float)Math.sin(yaw), dy = -(float)Math.cos(yaw);
		int w = level.width(), last = hero.pos;
		for (float d = 0; d < (choosing ? RANGE : 1.7f); d += 0.05f){
			int c = (int)(inst.eyeX + dx*d) + (int)(inst.eyeY + dy*d)*w;
			if (c < 0 || c >= level.length()) break;
			if (c == last) continue;
			if (!choosing && !level.adjacent(hero.pos, c)) break;
			int t = level.map[c];
			if (level.heaps.get(c) != null || t == Terrain.ALCHEMY || t == Terrain.LOCKED_DOOR
					|| t == Terrain.HERO_LKD_DR || t == Terrain.CRYSTAL_DOOR || t == Terrain.LOCKED_EXIT) return c;
			if (level.solid[c] && t != Terrain.DOOR){
				if (choosing) return last == hero.pos ? c : last;
				return level instanceof MiningLevel ? c : own(level, hero);
			}
			last = c;
		}
		return choosing ? last : own(level, hero);
	}

	//stairs or items under the hero's feet
	private static int own( Level level, Hero hero ){
		return level.heaps.get(hero.pos) != null || level.getTransition(hero.pos) != null ? hero.pos : -1;
	}

	//---- used by FirstPersonDebug only ----
	static float testInput = 0;
	static void aimAt( float x, float z ){
		yaw = (float)Math.atan2(x - inst.eyeX, inst.eyeY - z);
	}
	static void aimAway(){
		yaw += Math.PI;
	}
	static void lookAtShown( Mob m ){
		Vis v = inst.vis(m);
		aimAt(v.x, v.z);
	}

	static void swing(){
		if (inst != null && inst.swing <= 0) inst.swing = SWING;
	}

	//---- things that happen in the 2D game and are shown here ----

	private static class Status { Char ch; int color; String text; RenderedTextBlock block; float age; }
	private static class Missile { Image img; float dx, dy; }
	private static final CopyOnWriteArrayList<Status> STATUSES = new CopyOnWriteArrayList<>();
	private static final CopyOnWriteArrayList<CharSprite> DYING = new CopyOnWriteArrayList<>();
	private static final CopyOnWriteArrayList<Missile> MISSILES = new CopyOnWriteArrayList<>();

	public static void status( Char ch, int color, String text ){
		if (ch == null) return;
		Status s = new Status();
		s.ch = ch; s.color = color; s.text = text;
		STATUSES.add(s);
	}

	public static void died( CharSprite sprite ){
		if (sprite.ch != Dungeon.hero) DYING.addIfAbsent(sprite);
	}

	public static void missile( Image img, float dx, float dy ){
		Missile m = new Missile();
		float len = Math.max(0.001f, (float)Math.sqrt(dx*dx + dy*dy));
		m.img = img; m.dx = dx/len; m.dy = dy/len;
		MISSILES.add(m);
	}

	@Override
	public void draw() {
		Level level = Dungeon.level;
		if (level == null || Dungeon.hero == null) return;
		if (r == null) {
			shader = new ShaderProgram(VERT, FRAG);
			if (!shader.isCompiled()) throw new RuntimeException(shader.getLog());
			r = new ImmediateModeRenderer20(60000, false, true, 1, shader);
			cam = new PerspectiveCamera(75, Game.width, Game.height);
			cam.near = 0.05f;
			cam.far = 40f;
		}
		int w = level.width();
		int hx = Dungeon.hero.pos % w, hy = Dungeon.hero.pos / w;
		if (eyeX < 0) walk(0, 0, 0);
		//a turn is being played (attack, waiting, reading...): let it be seen
		if (!Dungeon.hero.ready) flow = 0.1f;
		dt = flow > 0 ? Math.min(0.05f, Game.elapsed) : 0;
		flow -= Game.elapsed;
		time += dt;
		if (swing > 0) swing -= Game.elapsed;
		else if (Dungeon.hero.sprite != null && Dungeon.hero.sprite.poseAttack() > 0) swing = SWING;

		lookX = (float)Math.sin(yaw);
		lookY = -(float)Math.cos(yaw);
		cam.viewportWidth = Game.width;
		cam.viewportHeight = Game.height;
		cam.direction.set(lookX, (float)Math.tan(pitch), lookY).nor();
		cam.up.set(0, 1, 0);
		cam.position.set(eyeX, EYE_H + 0.025f*(float)Math.sin(walked*6f), eyeY);
		cam.update();
		proj = cam.combined;
		rightX = -lookY;
		rightZ = lookX;

		Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
		Gdx.gl.glClearColor(0, 0, 0, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
		Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glDisable(GL20.GL_BLEND);

		int x0 = Math.max(0, hx - RANGE), x1 = Math.min(w - 1, hx + RANGE);
		int y0 = Math.max(0, hy - RANGE), y1 = Math.min(level.height() - 1, hy + RANGE);

		//everything that uses the tile sheet of this region
		begin(TextureCache.get(level.tilesTex()));
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				int c = x + y*w;
				if (known(level, c)) cell(level, c, x, y);
			}
		}
		end();

		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w, t = level.map[c];
			if (!known(level, c) || !furnished(t)) continue;
			light(level, c, x, y);
			boolean round = t == Terrain.ALCHEMY || t == Terrain.REGION_DECO || t == Terrain.REGION_DECO_ALT;
			furniture(TextureCache.get(level.tilesTex()), visual(DungeonTileSheet.directFlatVisuals.get(t), c), x + 0.5f, y + 0.5f, round);
		}

		//water, drifting slowly
		SmartTexture water = TextureCache.get(level.waterTex());
		water.wrap(Texture.REPEAT, Texture.REPEAT);
		begin(water);
		float drift = time * 0.08f;
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				int c = x + y*w;
				if (known(level, c) && level.water[c]) {
					light(level, c, x, y);
					float s = 0.5f, h = -0.06f;
					vertex(x, h, y, x*s, y*s + drift, 0.9f);
					vertex(x+1, h, y, (x+1)*s, y*s + drift, 0.9f);
					vertex(x+1, h, y+1, (x+1)*s, (y+1)*s + drift, 0.9f);
					vertex(x, h, y, x*s, y*s + drift, 0.9f);
					vertex(x+1, h, y+1, (x+1)*s, (y+1)*s + drift, 0.9f);
					vertex(x, h, y+1, x*s, (y+1)*s + drift, 0.9f);
				}
			}
		}
		end();

		//traps lie on the floor, plants stand up
		begin(TextureCache.get(Assets.Environment.TERRAIN_FEATURES));
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				int c = x + y*w;
				if (!known(level, c)) continue;
				light(level, c, x, y);
				Trap trap = level.traps.get(c);
				Plant plant = level.plants.get(c);
				if (trap != null && trap.visible){
					tile((trap.active ? trap.color : Trap.BLACK) + trap.shape*16);
					float h = 0.012f;
					quad(x, h, y,  x+1, h, y,  x+1, h, y+1,  x, h, y+1,  u0, v0, u1, v1, 1f, 1f);
				} else if (level.map[c] == Terrain.HIGH_GRASS || level.map[c] == Terrain.FURROWED_GRASS){
					//the overlay sheet has the grass of each region without the ground behind it
					boolean high = level.map[c] == Terrain.HIGH_GRASS;
					int region = Math.min(4, (Dungeon.depth-1)/5);
					tile(128 + 16*region + (high ? 0 : 2) + (c*7 % 3 == 0 ? 1 : 0));
					float h = (high ? 0.8f : 0.45f) * SCALE;
					for (int i = 0; i < 3; i++){
						float o = 0.2f + i*0.3f;
						quadV(x, y + o, x + 1, y + o, 0, h, 0.9f);
						quadV(x + o, y, x + o, y + 1, 0, h, 0.8f);
					}
				}
				if (plant != null && !(trap != null && trap.visible)){
					tile(plant.image + 7*16);
					cross(x + 0.5f, y + 0.5f, 0.8f, 0.8f * SCALE);
				}
			}
		}
		end();

		for (Mob m : level.mobs.toArray(new Mob[0])){
			Vis v = vis(m);
			advance(m, v, w);
			if (m.sprite != null && m.sprite.visible && level.heroFOV[m.pos] && !DYING.contains(m.sprite)){
				light(level, m.pos, m.pos % w, m.pos / w);
				if (m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL){
					crate(level, m.sprite, m.pos);
				} else {
					creature(m.sprite, v, m.flying, 0);
					marks(m, v);
				}
			}
		}
		for (CharSprite d : DYING){
			if (!d.exists || d.parent == null || !(d.ch instanceof Mob)) { DYING.remove(d); continue; }
			if (!d.visible) continue;
			light(level, d.ch.pos, d.ch.pos % w, d.ch.pos / w);
			creature(d, vis((Mob)d.ch), false, 1f - d.alpha());
		}
		for (Heap h : level.heaps.valueList()){
			if (h.seen && h.sprite != null && known(level, h.pos)){
				light(level, h.pos, h.pos % w, h.pos / w);
				Image img = h.sprite;
				if (h.type == Heap.Type.HEAP || h.type == Heap.Type.FOR_SALE){
					float a = time*0.8f + h.pos;
					upright(h.pos % w + 0.5f, 0.12f, h.pos / w + 0.5f, (float)Math.cos(a), (float)Math.sin(a));
					item(img, h.peek(), PX*0.65f);
				} else if (h.type == Heap.Type.SKELETON || h.type == Heap.Type.REMAINS){
					upright(h.pos % w + 0.5f, 0, h.pos / w + 0.5f, 1, 0);
					model(img.texture, img.frame(), PX*0.9f, 1.4f);
				} else {
					crate(level, img, h.pos);
				}
			}
		}
		for (Missile m : MISSILES){
			if (!m.img.exists || m.img.parent == null) { MISSILES.remove(m); continue; }
			light = 1f;
			ox = (m.img.x + m.img.width/2f) / 16f; oy = 0.75f; oz = (m.img.y + m.img.height/2f) / 16f;
			diagonal(m.dx, 0, m.dy, 0, 1, 0);
			model(m.img.texture, m.img.frame(), PX*0.6f, 0.6f, m.img.frame().width()*m.img.texture.width/2f, m.img.frame().height()*m.img.texture.height/2f);
		}
		blobs(level, x0, x1, y0, y1);
		hand(level);
		if (FirstPersonDebug.ON) FirstPersonDebug.frame(this);

		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
		Gdx.gl.glEnable(GL20.GL_BLEND);
		//libGDX changed the bound program and texture behind noosa's back
		Script.unuse();
		Texture.clear();
		if (!FirstPersonDebug.gallery()) overlay();
	}

	private static boolean known( Level level, int c ){
		return level.heroFOV[c] || level.visited[c] || level.mapped[c];
	}

	private void begin( SmartTexture tx ){
		tx.bind();
		texW = tx.width;
		texH = tx.height;
		r.begin(proj, GL20.GL_TRIANGLES);
	}

	private void end(){
		r.end();
	}

	private int texW, texH;

	//selects one 16x16 tile of the bound sheet, inset slightly so neighbours do not bleed in
	private void tile( int index ){
		int cols = texW / 16;
		float e = 0.02f;
		u0 = ((index % cols) * 16 + e) / texW;
		v0 = ((index / cols) * 16 + e) / texH;
		u1 = ((index % cols) * 16 + 16 - e) / texW;
		v1 = ((index / cols) * 16 + 16 - e) / texH;
	}

	//brightness of a cell: torch-like falloff, and remembered cells are dim
	private void light( Level level, int c, int x, int y ){
		float dx = x + 0.5f - eyeX, dy = y + 0.5f - eyeY;
		float dist = (float)Math.sqrt(dx*dx + dy*dy);
		light = (level.heroFOV[c] ? 1f : 0.45f) * Math.max(0.5f, 1.15f - dist*0.07f);
	}

	private static boolean wall( Level level, int x, int y ){
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return true;
		return DungeonTileSheet.wallStitcheable(level.map[x + y*level.width()]);
	}

	private static int visual( Integer v, int pos ){
		return DungeonTileSheet.getVisualWithAlts(v == null ? DungeonTileSheet.FLOOR : v, pos);
	}

	private static boolean furnished( int t ){
		return !DungeonTileSheet.wallStitcheable(t) && !DungeonTileSheet.doorTile(t)
				&& t != Terrain.HIGH_GRASS && t != Terrain.FURROWED_GRASS && t != Terrain.WATER && t != Terrain.CHASM
				&& DungeonTileSheet.directVisuals.get(t, -1) == -1 && DungeonTileSheet.directFlatVisuals.get(t, -1) != -1;
	}

	private void cell( Level level, int c, int x, int y ){
		int t = level.map[c];
		light(level, c, x, y);

		if (DungeonTileSheet.wallStitcheable(t)){
			wallBlock(level, c, x, y, t);
			return;
		}

		boolean door = DungeonTileSheet.doorTile(t);
		boolean grass = t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS;
		boolean prop = !door && !grass && DungeonTileSheet.directVisuals.get(t, -1) == -1
				&& t != Terrain.WATER && t != Terrain.CHASM;

		//floor
		if (!level.pit[c] && !level.water[c]){
			int v;
			if (door || prop)   v = visual(DungeonTileSheet.FLOOR, c);
			else if (grass)     v = visual(DungeonTileSheet.GRASS, c);
			else                v = visual(DungeonTileSheet.directVisuals.get(t, DungeonTileSheet.FLOOR), c);
			tile(v);
			quad(x, 0, y,  x+1, 0, y,  x+1, 0, y+1,  x, 0, y+1,  u0, v0, u1, v1, 1f, 1f);
		}
		if (level.water[c]){
			//stone rim where the lowered water meets dry floor
			tile(visual(DungeonTileSheet.FLOOR, c));
			int w = level.width();
			float h = -0.06f, vr = v0 + (v1 - v0)*0.1f;
			if (!level.water[c-w]) wallQuad(x, y, x+1, y, h, 0, u0, u1, vr, v0, 0.5f, 0.6f);
			if (!level.water[c+w]) wallQuad(x, y+1, x+1, y+1, h, 0, u0, u1, vr, v0, 0.5f, 0.6f);
			if (!level.water[c-1]) wallQuad(x, y, x, y+1, h, 0, u0, u1, vr, v0, 0.5f, 0.6f);
			if (!level.water[c+1]) wallQuad(x+1, y, x+1, y+1, h, 0, u0, u1, vr, v0, 0.5f, 0.6f);
		}
		if (level.pit[c]){
			//the sides of a chasm fade into the dark
			tile(DungeonTileSheet.CHASM_FLOOR);
			int w = level.width();
			for (int k = 0; k < 2; k++){
				float top = -k*0.8f, bottom = top - 0.8f, st = 0.7f - k*0.4f, sb = 0.3f - k*0.3f;
				if (k == 1) tile(DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c));
				if (y > 0 && !level.pit[c-w])                  wallQuad(x, y, x+1, y, bottom, top, u0, u1, v1, v0, sb, st);
				if (y < level.height()-1 && !level.pit[c+w])   wallQuad(x, y+1, x+1, y+1, bottom, top, u0, u1, v1, v0, sb, st);
				if (x > 0 && !level.pit[c-1])                  wallQuad(x, y, x, y+1, bottom, top, u0, u1, v1, v0, sb, st);
				if (x < w-1 && !level.pit[c+1])                wallQuad(x+1, y, x+1, y+1, bottom, top, u0, u1, v1, v0, sb, st);
			}
		}
		//ceiling: the floor stone again, much darker
		tile(visual(DungeonTileSheet.FLOOR, c));
		quad(x, WALL_H, y,  x+1, WALL_H, y,  x+1, WALL_H, y+1,  x, WALL_H, y+1,  u0, v0, u1, v1, 0.4f, 0.4f);

		if (door){
			door(level, c, x, y, t);
		}
	}

	//a wall block. Outer corners are cut off at 45 degrees, which is what makes rooms look less boxy.
	private void wallBlock( Level level, int c, int x, int y, int t ){
		Integer v = DungeonTileSheet.directFlatVisuals.get(t);
		if (v == null) v = DungeonTileSheet.directVisuals.get(t, DungeonTileSheet.FLAT_WALL);
		int face = DungeonTileSheet.getVisualWithAlts(v, c);
		int plain = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c);

		boolean n = !wall(level, x, y-1), e = !wall(level, x+1, y), s = !wall(level, x, y+1), wt = !wall(level, x-1, y);
		float nw = n && wt ? BEVEL : 0, ne = n && e ? BEVEL : 0, se = s && e ? BEVEL : 0, sw = s && wt ? BEVEL : 0;

		//each face runs from the viewer's left to their right
		if (n)  wallFace(face, plain, x+1-ne, y, x+nw, y, ne, 1-nw, 1f);
		if (e)  wallFace(face, plain, x+1, y+1-se, x+1, y+ne, se, 1-ne, 0.8f);
		if (s)  wallFace(face, plain, x+sw, y+1, x+1-se, y+1, sw, 1-se, 1f);
		if (wt) wallFace(face, plain, x, y+nw, x, y+1-sw, nw, 1-sw, 0.8f);

		if (nw > 0) corner(c, plain, x, y+nw, x+nw, y, x, y);
		if (ne > 0) corner(c, plain, x+1-ne, y, x+1, y+ne, x+1, y);
		if (se > 0) corner(c, plain, x+1, y+1-se, x+1-se, y+1, x+1, y+1);
		if (sw > 0) corner(c, plain, x+sw, y+1, x, y+1-sw, x, y+1);
	}

	//one side of a wall: the tile on the lower part, plain wall above it up to the ceiling
	private void wallFace( int face, int plain, float ax, float az, float bx, float bz, float ua, float ub, float side ){
		tile(face);
		float full = u1 - u0;
		//ua and ub keep the texture in place when the face is shortened by a cut corner
		float fu0 = u0 + full*ua, fu1 = u0 + full*ub;
		wallQuad(ax, az, bx, bz, 0, TILE_H, fu0, fu1, v1, v0, side*0.8f, side);
		tile(plain);
		fu0 = u0 + full*ua; fu1 = u0 + full*ub;
		wallQuad(ax, az, bx, bz, TILE_H, WALL_H, fu0, fu1, v1, v1 - (v1 - v0)*BAND, side, side*0.55f);
	}

	//the diagonal face of a cut corner, plus the bits of floor and ceiling it uncovers
	private void corner( int c, int plain, float ax, float az, float bx, float bz, float cx, float cz ){
		tile(plain);
		float cut = u0 + (u1 - u0)*0.25f;
		wallQuad(ax, az, bx, bz, 0, TILE_H, u0, cut, v1, v0, 0.72f, 0.9f);
		wallQuad(ax, az, bx, bz, TILE_H, WALL_H, u0, cut, v1, v1 - (v1 - v0)*BAND, 0.9f, 0.5f);
		tile(visual(DungeonTileSheet.FLOOR, c));
		float m = (u0 + u1)/2;
		vertex(ax, 0, az, u0, v0, 0.8f); vertex(bx, 0, bz, u1, v0, 0.8f); vertex(cx, 0, cz, m, v1, 0.8f);
		vertex(ax, WALL_H, az, u0, v0, 0.4f); vertex(bx, WALL_H, bz, u1, v0, 0.4f); vertex(cx, WALL_H, cz, m, v1, 0.4f);
	}

	private void door( Level level, int c, int x, int y, int t ){
		//the passage runs north-south when there are walls east and west
		boolean ns = wall(level, x-1, y) && wall(level, x+1, y);
		int plain = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c);
		//lintel above the door, on both sides
		tile(plain);
		float top = v1 - (v1 - v0)*BAND;
		if (ns) {
			wallQuad(x, y+0.4f, x+1, y+0.4f, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
			wallQuad(x, y+0.6f, x+1, y+0.6f, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
		} else {
			wallQuad(x+0.4f, y, x+0.4f, y+1, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
			wallQuad(x+0.6f, y, x+0.6f, y+1, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
		}
		quad(ns ? x : x+0.4f, TILE_H, ns ? y+0.4f : y,  ns ? x+1 : x+0.6f, TILE_H, ns ? y+0.4f : y,
				ns ? x+1 : x+0.6f, TILE_H, ns ? y+0.6f : y+1,  ns ? x : x+0.4f, TILE_H, ns ? y+0.6f : y+1,
				u0, v0, u1, v1, 0.45f, 0.45f);

		int leaf = t == Terrain.DOOR || t == Terrain.OPEN_DOOR ? DungeonTileSheet.FLAT_DOOR
				: t == Terrain.CRYSTAL_DOOR ? DungeonTileSheet.FLAT_DOOR_CRYSTAL : DungeonTileSheet.FLAT_DOOR_LOCKED;
		tile(leaf);
		if (t == Terrain.OPEN_DOOR){
			//swung open against the side of the passage
			if (ns) quadV(x+0.04f, y+0.5f, x+0.04f, y+1.4f, 0, TILE_H, 0.8f);
			else    quadV(x+0.5f, y+0.04f, x+1.4f, y+0.04f, 0, TILE_H, 0.8f);
		} else {
			if (ns) quadV(x, y+0.5f, x+1, y+0.5f, 0, TILE_H, 1f);
			else    quadV(x+0.5f, y, x+0.5f, y+1, 0, TILE_H, 1f);
		}
	}

	//two crossed upright quads of the selected tile
	private void cross( float cx, float cz, float size, float height ){
		float h = size/2;
		quadV(cx-h, cz-h, cx+h, cz+h, 0, height, 1f);
		quadV(cx-h, cz+h, cx+h, cz-h, 0, height, 1f);
	}

	//upright quad showing the whole selected tile
	private void quadV( float ax, float az, float bx, float bz, float bottom, float top, float shade ){
		wallQuad(ax, az, bx, bz, bottom, top, u0, u1, v1, v0, shade*0.85f, shade);
	}

	private void wallQuad( float ax, float az, float bx, float bz, float bottom, float top,
	                       float ua, float ub, float vBottom, float vTop, float shadeBottom, float shadeTop ){
		vertex(ax, bottom, az, ua, vBottom, shadeBottom);
		vertex(bx, bottom, bz, ub, vBottom, shadeBottom);
		vertex(bx, top, bz, ub, vTop, shadeTop);
		vertex(ax, bottom, az, ua, vBottom, shadeBottom);
		vertex(bx, top, bz, ub, vTop, shadeTop);
		vertex(ax, top, az, ua, vTop, shadeTop);
	}

	//flat quad, corners in the order north-west, north-east, south-east, south-west
	private void quad( float ax, float ay, float az, float bx, float by, float bz,
	                   float cx, float cy, float cz, float dx, float dy, float dz,
	                   float ua, float va, float ub, float vb, float shadeA, float shadeB ){
		vertex(ax, ay, az, ua, va, shadeA);
		vertex(bx, by, bz, ub, va, shadeA);
		vertex(cx, cy, cz, ub, vb, shadeB);
		vertex(ax, ay, az, ua, va, shadeA);
		vertex(cx, cy, cz, ub, vb, shadeB);
		vertex(dx, dy, dz, ua, vb, shadeB);
	}

	private void vertex( float x, float y, float z, float u, float v, float shade ){
		float l = Math.min(1f, light*shade);
		r.color(l*tr, l*tg, l*tb, 1f);
		r.texCoord(u, v);
		r.vertex(x, y, z);
	}

	//---- creatures as solid models ----
	//A sprite of the 2D game is a side view. Each of its pixels becomes a column of voxels, thicker
	//the further the pixel is from the outline, so the flat picture turns into a rounded body.
	//The model looks along the way the creature moves, so it can be seen from every side.

	private static final int MAX_DEPTH = 7;
	static final float FAT = 1.4f;              //creatures are this much thicker than their picture suggests

	//half thickness, in pixels, of a column that lies d pixels inside the outline.
	//The square root makes cross-sections round: limbs become rods, bodies become barrels.
	private static float thick( int d ){
		return 1.9f * (float)Math.sqrt(d) - 0.9f;
	}
	private final HashMap<Long, byte[]> depths = new HashMap<>();
	private final WeakHashMap<Mob, Vis> shown = new WeakHashMap<>();

	//How a creature is shown. The rules move it a whole cell at once; here it walks there on the world clock.
	static class Vis { float x, z, yaw, gait, hurt; int hp; boolean moving; }

	private Vis vis( Mob m ){
		Vis v = shown.get(m);
		if (v == null){
			int w = Dungeon.level.width();
			v = new Vis();
			v.x = m.pos % w + 0.5f;
			v.z = m.pos / w + 0.5f;
			v.yaw = m.sprite != null && m.sprite.flipHorizontal ? (float)Math.PI : 0f;
			v.hp = m.HP;
			shown.put(m, v);
		}
		return v;
	}

	private void advance( Mob m, Vis v, int w ){
		float dx = m.pos % w + 0.5f - v.x, dz = m.pos / w + 0.5f - v.z;
		float dist = (float)Math.sqrt(dx*dx + dz*dz);
		v.moving = dist > 0.03f;
		float aim = v.yaw;
		if (dist > 3f){
			v.x += dx; v.z += dz;
		} else if (v.moving){
			float step = Math.min(dist, dt * WALK * 1.15f * Math.max(1f, dist));
			v.x += dx/dist*step;
			v.z += dz/dist*step;
			v.gait += step * 7f;
			aim = (float)Math.atan2(dz, dx);
		}
		if (m.alignment == Char.Alignment.ENEMY && m.state == m.HUNTING){
			//slightly turned, because the sprites are side views and show their face that way
			aim = (float)Math.atan2(eyeY - v.z, eyeX - v.x) + 0.6f;
		}
		float diff = (aim - v.yaw) % (float)(2*Math.PI);
		if (diff > Math.PI) diff -= 2*Math.PI;
		if (diff < -Math.PI) diff += 2*Math.PI;
		v.yaw += diff * Math.min(1f, dt * 8f);
		if (m.HP < v.hp) v.hurt = 0.25f;
		v.hp = m.HP;
		if (v.hurt > 0) v.hurt -= Game.elapsed;
	}

	private void creature( CharSprite s, Vis v, boolean flying, float gone ){
		if (s.texture == null) return;
		float cos = (float)Math.cos(v.yaw), sin = (float)Math.sin(v.yaw);
		//leaning into an attack and back
		float lunge = 0.35f * (float)Math.sin(Math.PI * s.poseAttack());
		float bob = v.moving ? 0.05f * Math.abs((float)Math.sin(v.gait)) : 0f;
		if (flying) bob += 0.25f + 0.05f * (float)Math.sin(time*4f);
		upright(v.x + cos*lunge, bob - gone*0.8f, v.z + sin*lunge, cos, sin);
		float roll = v.moving ? 0.07f * (float)Math.sin(v.gait) : 0f;
		yx = zx*roll + xx*lunge*0.5f;
		yz = zz*roll + xz*lunge*0.5f;
		if (v.hurt > 0) { tg = 0.4f; tb = 0.4f; }
		model(s.texture, s.pose(v.moving, time), PX, FAT);
		tr = tg = tb = 1f;
	}

	//health bar and the asleep / alert / lost signs
	private void marks( Mob m, Vis v ){
		float top = m.sprite.height() * PX + 0.12f + (m.flying ? 0.3f : 0f);
		light = 1f;
		if (m.HP < m.HT && m.HT > 0){
			float f = Math.max(0f, m.HP / (float)m.HT);
			begin(TextureCache.createSolid(0xFFFFFFFF));
			tr = 0.5f; tg = tb = 0.05f;
			billboard(v.x, v.z, -0.3f, 0.3f, top, top + 0.06f, 0, 0, 1, 1);
			tr = 0.1f; tg = 0.9f; tb = 0.1f;
			float k = 0.01f;
			billboard(v.x - lookX*k, v.z - lookY*k, -0.3f, -0.3f + 0.6f*f, top, top + 0.06f, 0, 0, 1, 1);
			tr = tg = tb = 1f;
			end();
		}
		Image icon = m.state == m.SLEEPING ? icon(0) : m.alignment == Char.Alignment.ENEMY && m.state == m.HUNTING ? icon(1) : null;
		if (icon != null){
			RectF f = icon.frame();
			begin(icon.texture);
			billboard(v.x, v.z, -0.1f, 0.1f, top + 0.1f, top + 0.3f, f.left, f.top, f.right, f.bottom);
			end();
		}
	}

	private final Image[] icons = new Image[2];
	private Image icon( int i ){
		if (icons[i] == null) icons[i] = Icons.get(i == 0 ? Icons.SLEEP : Icons.ALERT);
		return icons[i];
	}

	private void billboard( float x, float z, float left, float right, float bottom, float top, float ua, float va, float ub, float vb ){
		wallQuad(x + rightX*left, z + rightZ*left, x + rightX*right, z + rightZ*right, bottom, top, ua, ub, vb, va, 1f, 1f);
	}

	//fire, gas and the like: small drifting cubes
	private void blobs( Level level, int x0, int x1, int y0, int y1 ){
		begin(TextureCache.createSolid(0xFFFFFFFF));
		for (Blob b : level.blobs.values().toArray(new Blob[0])){
			if (b == null || b.volume <= 0 || b.cur == null) continue;
			String n = b.getClass().getSimpleName();
			boolean fire = n.contains("Fire") || n.contains("Inferno");
			if (fire)                                                 { tr = 1f;   tg = 0.5f; tb = 0.1f; }
			else if (n.contains("Toxic"))                             { tr = 0.3f; tg = 0.9f; tb = 0.3f; }
			else if (n.contains("Corrosive"))                         { tr = 0.9f; tg = 0.6f; tb = 0.2f; }
			else if (n.contains("Paralytic"))                         { tr = 0.95f; tg = 0.95f; tb = 0.3f; }
			else if (n.contains("Confusion"))                         { tr = 0.8f; tg = 0.3f; tb = 0.9f; }
			else if (n.contains("Freez") || n.contains("Blizzard"))   { tr = 0.6f; tg = 0.9f; tb = 1f; }
			else if (n.contains("Electric") || n.contains("Storm"))   { tr = 0.7f; tg = 0.8f; tb = 1f; }
			else if (n.contains("Gas") || n.contains("Smoke") || n.contains("Web") || n.contains("Darkness")) { tr = tg = tb = 0.75f; }
			else continue;
			for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
				int c = x + y*level.width();
				if (c >= b.cur.length || b.cur[c] <= 0 || !level.heroFOV[c]) continue;
				light = 1f;
				for (int i = 0; i < 7; i++){
					float p = (time*(fire ? 1.6f : 0.35f) + i*0.37f + c*0.13f) % 1f;
					float s = (fire ? 0.14f : 0.1f) * (1f - p*0.6f);
					float a = i*2.4f + c + time*0.4f;
					float bx = x + 0.5f + 0.33f*(float)Math.cos(a), bz = y + 0.5f + 0.33f*(float)Math.sin(a);
					cube(bx, p*(fire ? 0.7f : 1.2f), bz, s);
				}
			}
		}
		tr = tg = tb = 1f;
		end();
	}

	private void cube( float x, float y, float z, float s ){
		float h = s/2;
		quad(x-h, y+s, z-h,  x+h, y+s, z-h,  x+h, y+s, z+h,  x-h, y+s, z+h,  0, 0, 1, 1, 1f, 1f);
		wallQuad(x-h, z-h, x+h, z-h, y, y+s, 0, 1, 1, 0, 0.8f, 0.8f);
		wallQuad(x-h, z+h, x+h, z+h, y, y+s, 0, 1, 1, 0, 0.8f, 0.8f);
		wallQuad(x-h, z-h, x-h, z+h, y, y+s, 0, 1, 1, 0, 0.65f, 0.65f);
		wallQuad(x+h, z-h, x+h, z+h, y, y+s, 0, 1, 1, 0, 0.65f, 0.65f);
	}

	//---- the hero's hand with the equipped weapon ----

	private ItemSprite held;
	private int heldImage = -1;

	private static boolean upright( int image ){
		return image == ItemSpriteSheet.GLOVES || image == ItemSpriteSheet.GAUNTLETS
				|| image == ItemSpriteSheet.ROUND_SHIELD || image == ItemSpriteSheet.GREATSHIELD;
	}

	private void hand( Level level ){
		if (!Dungeon.hero.isAlive()) return;
		KindOfWeapon wep = Dungeon.hero.belongings.weapon();
		//in front of everything, so it never sticks into a wall
		Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
		light(level, Dungeon.hero.pos, (int)eyeX, (int)eyeY);
		light = Math.max(light, 0.9f);

		float s = swing > 0 ? (float)Math.sin(Math.PI * (1f - swing/SWING)) : 0f;
		Vector3 d = cam.direction, rt = new Vector3(d).crs(cam.up).nor(), up = new Vector3(rt).crs(d).nor();
		float bob = 0.012f * (float)Math.sin(walked*6f);
		//forward, right and up from the eye
		float hf = 0.55f + 0.2f*s, hr = 0.22f - 0.14f*s, hu = -0.21f + 0.03f*s + bob;
		float px = cam.position.x + d.x*hf + rt.x*hr + up.x*hu;
		float py = cam.position.y + d.y*hf + rt.y*hr + up.y*hu;
		float pz = cam.position.z + d.z*hf + rt.z*hr + up.z*hu;

		if (wep != null){
			if (heldImage != wep.image() || held == null) {
				held = new ItemSprite(wep.image());
				heldImage = wep.image();
			}
			//the way the tip points: up at rest, forward and across at the end of a swing
			Vector3 tip = new Vector3(up).scl(0.9f - 1.1f*s).mulAdd(d, 0.45f + 0.7f*s).mulAdd(rt, -0.15f - 0.35f*s).nor();
			Vector3 edge = new Vector3(d).scl(0.4f).mulAdd(rt, 0.9f);
			edge.mulAdd(tip, -edge.dot(tip)).nor();
			ox = px; oy = py; oz = pz;
			float iw = held.frame().width()*held.texture.width, ih = held.frame().height()*held.texture.height;
			if (upright(heldImage)){
				axes(edge.x, edge.y, edge.z, tip.x, tip.y, tip.z);
				model(held.texture, held.frame(), PX*0.42f, 0.7f, iw/2f, ih*0.3f);
			} else {
				diagonal(tip.x, tip.y, tip.z, -edge.x, -edge.y, -edge.z);
				model(held.texture, held.frame(), PX*0.5f, 0.75f, 2.5f, 2.5f);
			}
		}
		if (wep == null || !upright(heldImage)){
			begin(TextureCache.createSolid(0xFFFFFFFF));
			tr = 0.85f; tg = 0.62f; tb = 0.48f;
			cube(px, py - 0.045f, pz, 0.075f);
			tr = tg = tb = 1f;
			end();
		}
	}

	//---- crosshair and floating texts, drawn like the rest of the interface ----

	private ColorBlock crossH, crossV;

	private void overlay(){
		Camera ui = PixelScene.uiCamera;
		if (ui == null) return;
		if (crossH == null){
			crossH = new ColorBlock(7, 1, 0xFFFFFFFF);
			crossV = new ColorBlock(1, 7, 0xFFFFFFFF);
			crossH.camera = crossV.camera = ui;
		}
		Mob m = aimed();
		int color = m == null ? 0xFFFFFF : m.alignment != Char.Alignment.ENEMY ? 0x66FF66
				: Dungeon.hero.canAttack(m) ? 0xFF3333 : 0xFFCC33;
		crossH.hardlight(color);
		crossV.hardlight(color);
		//the point the hero looks at, level with the horizon
		crossH.x = ui.width/2f - 3; crossH.y = ui.height/2f;
		crossV.x = ui.width/2f;     crossV.y = ui.height/2f - 3;
		crossH.draw();
		crossV.draw();

		for (Status s : STATUSES){
			s.age += Game.elapsed;
			if (s.age > 1.2f){
				STATUSES.remove(s);
				if (s.block != null) s.block.destroy();
				continue;
			}
			if (s.block == null){
				s.block = PixelScene.renderTextBlock(s.text, 9);
				s.block.hardlight(s.color);
				s.block.camera = ui;
			}
			float x = ui.width/2f, y = ui.height*0.62f;
			if (s.ch instanceof Mob && s.ch != Dungeon.hero){
				Vis v = vis((Mob)s.ch);
				float along = (v.x - eyeX)*lookX + (v.z - eyeY)*lookY;
				if (along < 0.2f) continue;
				Vector3 p = cam.project(new Vector3(v.x, 1.1f, v.z), 0, 0, Game.width, Game.height);
				PointF q = ui.screenToCamera((int)p.x, (int)(Game.height - p.y));
				x = q.x; y = q.y;
			}
			s.block.setPos(x - s.block.width()/2f, y - s.age*18f);
			s.block.draw();
		}
	}

	//---- voxel models ----

	//a chest stands with its lock towards an open neighbouring cell
	private void crate( Level level, Image img, int pos ){
		int w = level.width(), x = pos % w, y = pos / w;
		float cos = 1, sin = 0;
		if (!level.solid[pos + w])      { cos = 1;  sin = 0; }
		else if (!level.solid[pos - w]) { cos = -1; sin = 0; }
		else if (!level.solid[pos + 1]) { cos = 0;  sin = -1; }
		else if (!level.solid[pos - 1]) { cos = 0;  sin = 1; }
		upright(x + 0.5f, 0, y + 0.5f, cos, sin);
		RectF f = img.frame();
		solid(img.texture, f, PX*0.85f, 1f, f.width()*img.texture.width/2f, 0, Shape.CRATE);
	}

	//items lying around or shown in the gallery: vessels are round, books and scrolls thick, the rest rounded
	void item( Image img, Item it, float px ){
		if (img.texture == null) return;
		RectF f = img.frame();
		boolean round = it instanceof Potion || it instanceof Bomb || it instanceof Runestone || it instanceof Waterskin
				|| it instanceof Food || it instanceof Plant.Seed || it instanceof ThrowingStone;
		boolean blade = it instanceof Weapon && !upright(it.image());
		solid(img.texture, f, px, round ? 0.9f : blade ? 0.8f : 1.3f, f.width()*img.texture.width/2f, 0, round ? Shape.ROUND : Shape.BODY);
	}

	//depth of every pixel of a frame: 0 = empty, otherwise distance to the outline in pixels
	private byte[] depth( SmartTexture tx, int left, int top, int fw, int fh ){
		long key = ((long)System.identityHashCode(tx) << 32) | (left << 16) | top;
		byte[] d = depths.get(key);
		if (d != null) return d;
		d = new byte[fw*fh];
		for (int i = 0; i < fw*fh; i++){
			int x = left + i % fw, y = top + i / fw, p = tx.getPixel(x, y);
			d[i] = (byte)((p >>> 24) >= 128 && !(cutFloor && floorPixel(tx, x % 16, y % 16, p)) ? MAX_DEPTH : 0);
		}
		for (int pass = 1; pass < MAX_DEPTH; pass++){
			byte[] n = d.clone();
			for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
				if (d[i + j*fw] == 0) continue;
				int min = Math.min(Math.min(at(d, i-1, j, fw, fh), at(d, i+1, j, fw, fh)),
						Math.min(at(d, i, j-1, fw, fh), at(d, i, j+1, fw, fh)));
				n[i + j*fw] = (byte)Math.min(d[i + j*fw], min + 1);
			}
			d = n;
		}
		depths.put(key, d);
		return d;
	}

	//Furniture tiles are painted together with the floor below them. Pixels equal to a floor tile are left out.
	private boolean cutFloor;
	private static final int[] FLOORS = {DungeonTileSheet.FLOOR, DungeonTileSheet.FLOOR_ALT_1, DungeonTileSheet.FLOOR_ALT_2,
			DungeonTileSheet.FLOOR_SP, DungeonTileSheet.FLOOR_SP_ALT};
	private static boolean floorPixel( SmartTexture tx, int x, int y, int p ){
		for (int t : FLOORS) if (tx.getPixel(t % 16 * 16 + x, t / 16 * 16 + y) == p) return true;
		return false;
	}

	void furniture( SmartTexture tx, int tile, float x, float z, boolean round ){
		upright(x, 0, z, 1, 0);
		cutFloor = true;
		RectF f = tx.uvRectBySize(tile % 16 * 16, tile / 16 * 16, 16, 16);
		solid(tx, f, PX*0.95f, round ? 0.95f : 1.5f, 8, 0, round ? Shape.ROUND : Shape.BODY);
		cutFloor = false;
	}

	private static int at( byte[] d, int i, int j, int fw, int fh ){
		return i < 0 || j < 0 || i >= fw || j >= fh ? 0 : d[i + j*fw];
	}

	//Placement of the next model: origin, then the directions of its x (right in the picture), y (up) and z (thickness).
	private float ox, oy, oz, xx, xy, xz, yx, yy, yz, zx, zy, zz;

	void upright( float x, float y, float z, float cos, float sin ){
		ox = x; oy = y; oz = z;
		axes(cos, 0, sin, 0, 1, 0);
	}

	private void axes( float ax, float ay, float az, float bx, float by, float bz ){
		xx = ax; xy = ay; xz = az;
		yx = bx; yy = by; yz = bz;
		zx = ay*bz - az*by; zy = az*bx - ax*bz; zz = ax*by - ay*bx;
	}

	//for pictures of weapons, which point to the upper right corner: a = the way the tip points, b = perpendicular to it
	private void diagonal( float ax, float ay, float az, float bx, float by, float bz ){
		float k = 0.7071f;
		axes((ax-bx)*k, (ay-by)*k, (az-bz)*k, (ax+bx)*k, (ay+by)*k, (az+bz)*k);
	}

	void model( SmartTexture tx, RectF f, float px, float fat ){
		model(tx, f, px, fat, f.width()*tx.width/2f, 0);
	}

	//px = size of a pixel, fat = thickness, cx and cy = the pixel that sits on the origin, from the lower left
	void model( SmartTexture tx, RectF f, float px, float fat, float cx, float cy ){
		solid(tx, f, px, fat, cx, cy, Shape.BODY);
	}

	//BODY: thicker away from the outline. ROUND: turned like a pot, every row is a circle.
	//CRATE: a box with a rounded lid; its sides and back repeat the wood beside the lock.
	enum Shape { BODY, ROUND, CRATE }

	void solid( SmartTexture tx, RectF f, float px, float fat, float cx, float cy, Shape shape ){
		if (tx == null || tx.bitmap == null) return;
		int left = Math.round(f.left * tx.width), top = Math.round(f.top * tx.height);
		int fw = Math.round(f.width() * tx.width), fh = Math.round(f.height() * tx.height);
		if (fw <= 0 || fh <= 0) return;
		byte[] d = depth(tx, left, top, fw, fh);
		float[] h = halves(d, fw, fh, fat, shape);

		begin(tx);
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			int dd = d[i + j*fw];
			if (dd == 0) continue;
			float hh = h[i + j*fw];
			float u = (left + i + 0.5f) / tx.width, v = (top + j + 0.5f) / tx.height;
			float x0 = (i - cx) * px, x1 = x0 + px;
			float y1 = (fh - j - cy) * px, y0 = y1 - px;
			float z = hh * px, n;
			float ub = shape == Shape.CRATE ? (left + plain(d, i, j, fw, fh) + 0.5f) / tx.width : u;
			face(x0, y0, z,  x1, y0, z,  x1, y1, z,  x0, y1, z,  u, v, 0.95f);
			face(x0, y0, -z, x1, y0, -z, x1, y1, -z, x0, y1, -z, ub, v, 0.8f);
			//steps down to thinner or empty neighbours
			if ((n = half(h, i, j-1, fw, fh)) < hh) step(x0, y1, x1, y1, n*px, z, ub, v, 1f);
			if ((n = half(h, i, j+1, fw, fh)) < hh) step(x0, y0, x1, y0, n*px, z, u, v, 0.55f);
			for (int side = -1; side <= 1; side += 2){
				n = half(h, i + side, j, fw, fh);
				if (n >= hh) continue;
				float x = side < 0 ? x0 : x1, shade = side < 0 ? 0.7f : 0.85f;
				if (shape == Shape.CRATE && n == 0){
					//the side of a crate: planks from the edge of the front, mirrored
					int cols = Math.max(2, Math.round(2*hh));
					float zs = 2*z / cols;
					for (int k = 0; k < cols; k++){
						int in = Math.min(Math.min(k, cols-1-k), Math.max(1, fw/2 - 3));
						int c = i - side*in;
						if (at(d, c, j, fw, fh) == 0) c = i;
						float uk = (left + c + 0.5f) / tx.width;
						face(x, y0, -z + k*zs,  x, y0, -z + (k+1)*zs,  x, y1, -z + (k+1)*zs,  x, y1, -z + k*zs,  uk, v, shade);
					}
				} else {
					//The picture has a dark outline. Seen from the front it would be a stripe down the middle of the body,
					//so there the front and back edges take the colour that lies behind the outline.
					step(x, y0, x, y1, n*px, z, shape == Shape.BODY ? inner(d, i, j, -side, fw, fh, left, tx.width) : u, v, shade);
				}
			}
		}
		end();
	}

	//half thickness of every pixel column, in pixels
	private static float[] halves( byte[] d, int fw, int fh, float fat, Shape shape ){
		float[] h = new float[fw*fh];
		int first = 0;
		while (first < fh-1 && rowEmpty(d, first, fw)) first++;
		for (int j = 0; j < fh; j++){
			for (int i = 0; i < fw; i++){
				int dd = d[i + j*fw];
				if (dd == 0) continue;
				if (shape == Shape.BODY){
					h[i + j*fw] = thick(dd) * fat;
				} else if (shape == Shape.CRATE){
					h[i + j*fw] = Math.max(1f, fw*0.33f*fat - Math.max(0, 2 - (j - first)));
				} else {
					int a = i, b = i;
					while (at(d, a-1, j, fw, fh) > 0) a--;
					while (at(d, b+1, j, fw, fh) > 0) b++;
					float rad = (b - a + 1) / 2f, off = i + 0.5f - (a + b + 1) / 2f;
					h[i + j*fw] = Math.max(0.5f, fat * (float)Math.sqrt(rad*rad - off*off));
				}
			}
		}
		return h;
	}

	private static boolean rowEmpty( byte[] d, int j, int fw ){
		for (int i = 0; i < fw; i++) if (d[i + j*fw] != 0) return false;
		return true;
	}

	private static float half( float[] h, int i, int j, int fw, int fh ){
		return i < 0 || j < 0 || i >= fw || j >= fh ? 0 : h[i + j*fw];
	}

	//column to show on the back: the lock in the middle is replaced by the wood beside it
	private static int plain( byte[] d, int i, int j, int fw, int fh ){
		int c = fw/2, off = i - c;
		if (off < -3 || off > 2) return i;
		int k = c - 4 - (off & 1);
		return at(d, k, j, fw, fh) > 0 ? k : i;
	}

	private static float inner( byte[] d, int i, int j, int dir, int fw, int fh, int left, int width ){
		int k = i;
		for (int s = 0; s < 2 && at(d, k, j, fw, fh) < 3 && at(d, k + dir, j, fw, fh) > at(d, k, j, fw, fh); s++) k += dir;
		return (left + k + 0.5f) / width;
	}

	//the strip between a pixel column and a thinner neighbour, on both sides of the body
	//za and zb: half thickness of the neighbour and of this column
	private void step( float ax, float ay, float bx, float by, float za, float zb, float u, float v, float shade ){
		if (za == 0){
			face(ax, ay, -zb, bx, by, -zb, bx, by, zb, ax, ay, zb, u, v, shade);
		} else {
			face(ax, ay, za, bx, by, za, bx, by, zb, ax, ay, zb, u, v, shade);
			face(ax, ay, -zb, bx, by, -zb, bx, by, -za, ax, ay, -za, u, v, shade);
		}
	}

	//a quad in model space (x = forward, y = up, z = sideways), all in one texel's colour
	private void face( float ax, float ay, float az, float bx, float by, float bz,
	                   float cx, float cy, float cz, float dx, float dy, float dz, float u, float v, float shade ){
		mv(ax, ay, az, u, v, shade); mv(bx, by, bz, u, v, shade); mv(cx, cy, cz, u, v, shade);
		mv(ax, ay, az, u, v, shade); mv(cx, cy, cz, u, v, shade); mv(dx, dy, dz, u, v, shade);
	}

	private void mv( float x, float y, float z, float u, float v, float shade ){
		vertex(ox + xx*x + yx*y + zx*z, oy + xy*x + yy*y + zy*z, oz + xz*x + yz*y + zz*z, u, v, shade);
	}

	//for FirstPersonDebug: draws with another projection and full light
	void studio( Matrix4 m ){
		proj = m;
		light = 1f;
	}

	@Override
	public void destroy() {
		super.destroy();
		if (inst == this) inst = null;
		if (r != null) r.dispose();
		if (shader != null) shader.dispose();
		r = null;
	}
}
