/*
 * First person mode for Shattered Pixel Dungeon (GPL-3.0-or-later).
 * The level, turns and rules are the original ones; this class only draws the level
 * in 3D from the hero's eyes, with the game's own tile and sprite textures,
 * and holds the direction the hero faces.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.watabou.noosa.Visual;
import com.watabou.noosa.PseudoPixel;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.Group;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.glutils.ImmediateModeRenderer20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GhostSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TormentedSpiritSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WraithSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.watabou.utils.Rect;
import com.watabou.utils.PathFinder;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Cursor;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.watabou.input.KeyBindings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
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
import com.watabou.glwrap.Quad;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.glwrap.Blending;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class FirstPersonView extends Gizmo {

	//where the hero looks, in radians: 0 = north, clockwise. Kept between floors.
	private static float yaw = 0f, pitch = -0.33f;
	private static final int RANGE = 24;

	//Sizes follow the sprites of the 2D game: a tile is 16 pixels wide and the hero is 15 pixels tall,
	//and so are gnolls, guards and most other humanoids. SCALE turns a pixel into world units.
	private static final float SCALE = 1.3f;
	private static final float PX = SCALE / 16f;
	private static final float TILE_H = SCALE;      //height one wall tile covers
	private static final float WALL_H = 1.75f;      //room height
	private static final float EYE_H = 13.2f * PX;  //the hero's eyes, 13 of his 15 pixels up
	private static final float BAND = (WALL_H - TILE_H) / TILE_H;
	private static final float BEVEL = 0.18f;   //how much of an outer wall corner is cut off
	private static final float FOG = 0.07f;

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
	//the glide of the eyes from one square to the next
	private float fromX, fromY, stepT = 1f;
	private int stepPos = -1;
	//the hero walks to a clicked square: the way is marked
	private static boolean auto;
	private static FirstPersonView inst;

	//state while a cell is being emitted
	float light;
	float tr = 1f, tg = 1f, tb = 1f;
	private float u0, v0, u1, v1;
	//unit vector pointing to the right of the view, for sprites that face the viewer
	private float rightX, rightZ;

	private static final float WALK = 3.2f;     //tiles per second at normal speed
	public static final float STEP = 0.22f;     //seconds the hero takes for one square
	private static final float SWING = 0.3f;

	private final FirstPersonVoxels voxels = new FirstPersonVoxels(this);

	public FirstPersonView(){
		inst = this;
		STATUSES.clear();
		bigMap = false;
		marked = -1;
		DYING.clear();
		MISSILES.clear();
	}

	public static void look( float dx, float dy ){
		yaw += dx * 2f*(float)Math.PI / Game.width;
		pitch = Math.max(-0.7f, Math.min(0.5f, pitch - dy * 0.004f));
	}

	private static boolean open( Level level, int x, int y ){
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return false;
		int c = x + y*level.width();
		//the way out of a boss floor is drawn as a door in a wall block: walking into it would show the inside
		return (level.passable[c] || level.avoid[c]) && level.map[c] != Terrain.UNLOCKED_EXIT
				&& Actor.findChar(c) == null;
	}

	//called every frame with the held movement keys
	public static void control( float forward, float side, float turn ){
		if (testInput != 0) forward = testInput;
		if (inst != null && Dungeon.hero != null && Dungeon.level != null) inst.walk(forward, side, turn);
	}

	private void walk( float forward, float side, float turn ){
		Level level = Dungeon.level;
		Hero hero = Dungeon.hero;
		int w = level.width(), pos = hero.pos, hx = pos % w, hy = pos / w;
		yaw += turn * 2.4f * Game.elapsed;

		//new floor, teleport or a long push
		if (eyeX < 0 || Math.abs(eyeX - hx - 0.5f) > 1.6f || Math.abs(eyeY - hy - 0.5f) > 1.6f){
			eyeX = hx + 0.5f;
			eyeY = hy + 0.5f;
			stepPos = pos;
			stepT = 1f;
		}
		if (pos != stepPos){
			stepPos = pos;
			fromX = eyeX;
			fromY = eyeY;
			stepT = 0f;
		}

		//always glide to the middle of the hero's square, also after the keys are released
		if (stepT < 1f){
			stepT = Math.min(1f, stepT + Math.min(0.05f, Game.elapsed) * hero.speed() / STEP);
			float nx = fromX + (hx + 0.5f - fromX)*stepT, ny = fromY + (hy + 0.5f - fromY)*stepT;
			walked += Math.abs(nx - eyeX) + Math.abs(ny - eyeY);
			flow = 0.1f;
			eyeX = nx;
			eyeY = ny;
		}

		if (forward == 0 && side == 0){
			jumpAsked = false;
			return;
		}
		//after the question about jumping the keys have to be pressed again
		if (jumpAsked) return;
		if (auto){
			//the keys take over from a clicked walk
			auto = false;
			hero.curAction = null;
		}
		if (!hero.ready || stepT < 0.9f || !hero.isAlive() || hero.paralysed > 0 || hero.rooted
				|| GameScene.interfaceBlockingHero()) return;

		//the pressed direction, turned with the view and snapped to the eight neighbouring squares
		float sin = (float)Math.sin(yaw), cos = (float)Math.cos(yaw);
		double heading = Math.atan2(sin*forward + cos*side, cos*forward - sin*side);
		double a = Math.round(heading / (Math.PI/4)) * (Math.PI/4);
		int sx = (int)Math.round(Math.sin(a)), sy = -(int)Math.round(Math.cos(a));
		//a diagonal step that is blocked slides along the wall
		if (!open(level, hx + sx, hy + sy)){
			if (sx != 0 && open(level, hx + sx, hy)) sy = 0;
			else if (sy != 0 && open(level, hx, hy + sy)) sx = 0;
			else return;
		}
		if (sx == 0 && sy == 0) return;
		int to = hx + sx + (hy + sy)*w;

		//walks round traps and chasms by itself. Straight into a chasm: the game asks about jumping.
		//Stepping on a trap on purpose is done with a click.
		if (!hero.flying && dangerous(level, to)){
			double dir = Math.atan2(sx, -sy), off = Math.IEEEremainder(heading - dir, 2*Math.PI);
			if (!level.pit[to] || Math.abs(off) > Math.PI/12){
				int around = -1;
				for (int k : off < 0 ? new int[]{-1, 1} : new int[]{1, -1}){
					int ox = (int)Math.round(Math.sin(dir + k*Math.PI/4)), oy = -(int)Math.round(Math.cos(dir + k*Math.PI/4));
					if (around == -1 && open(level, hx + ox, hy + oy) && !dangerous(level, hx + ox + (hy + oy)*w)){
						around = hx + ox + (hy + oy)*w;
					}
				}
				if (around != -1) to = around;
				else if (!level.pit[to]) return;
			}
			jumpAsked = level.pit[to];
		}
		enter(level, hero, to);
	}

	private boolean jumpAsked;

	//a chasm, or a trap the hero knows about
	private static boolean dangerous( Level level, int c ){
		Trap trap = level.traps.get(c);
		return level.pit[c] || (trap != null && trap.visible && trap.active);
	}

	//an enemy stands there and the weapon does not reach: a click must not walk up to it
	static boolean outOfReach( int cell ){
		Char ch = Actor.findChar(cell);
		return ch != null && ch.alignment == Char.Alignment.ENEMY && !Dungeon.hero.canAttack(ch);
	}

	//a click there would use something: an item, a chest, a door, stairs, a character
	private static boolean usable( int cell ){
		Level level = Dungeon.level;
		if (cell == Dungeon.hero.pos) return false;
		Char ch = Actor.findChar(cell);
		if (ch != null) return level.heroFOV[cell];
		Heap h = level.heaps.get(cell);
		int t = level.map[cell];
		return (h != null && h.seen) || level.getTransition(cell) != null || t == Terrain.DOOR || t == Terrain.ALCHEMY
				|| t == Terrain.LOCKED_DOOR || t == Terrain.HERO_LKD_DR || t == Terrain.CRYSTAL_DOOR || t == Terrain.LOCKED_EXIT;
	}

	//red: a click attacks. Grey: an enemy, too far. Yellow: something to use. White: anything else.
	static int crosshairColor( int aimed ){
		Char ch = aimed == -1 ? null : Actor.findChar(aimed);
		if (ch == null || ch.alignment != Char.Alignment.ENEMY) return aimed != -1 && usable(aimed) ? 0xFFDD33 : 0xFFFFFF;
		//a throw or a wand has no reach to worry about
		return !aiming && outOfReach(aimed) ? 0x888888 : 0xFF3333;
	}

	//a throw or a spell is waiting for its target
	static boolean aiming;

	//a square was clicked and the hero is about to walk there or act on it
	static void clicked(){
		auto = true;
	}

	//A click from afar on stairs or a way out only walks there; going through takes a click next to it
	//or space on it. True: the click was used up by walking.
	static boolean walkToWayOut( int cell ){
		Level level = Dungeon.level;
		Hero hero = Dungeon.hero;
		if (level.getTransition(cell) == null || level.adjacent(hero.pos, cell) || hero.pos == cell) return false;
		//a creature there is attacked or talked to, a locked door is walked to and unlocked as ever
		if (Actor.findChar(cell) != null || level.map[cell] == Terrain.LOCKED_EXIT) return false;
		//a way out in a wall is approached, not entered
		int to = level.getTransition(cell).cell();
		if (level.solid[to] || level.map[to] == Terrain.UNLOCKED_EXIT) to += level.width();
		if (!level.passable[to] || !known(level, to)) return true;
		auto = true;
		inst.enter(level, hero, to);
		return true;
	}

	//space next to the way out of a boss floor, which cannot be stood on
	public static int wayOutBeside(){
		Level level = Dungeon.level;
		for (int o : PathFinder.NEIGHBOURS8){
			int c = Dungeon.hero.pos + o;
			if (c >= 0 && c < level.length() && level.map[c] == Terrain.UNLOCKED_EXIT) return c;
		}
		return -1;
	}

	//Walking with the keys only walks. Picking up, opening and stairs need a click or space.
	private void enter( Level level, Hero hero, int cell ){
		if (GameScene.cancelCellSelector()) return;
		hero.curAction = new HeroAction.Move(cell);
		hero.ready = false;
		hero.next();
	}

	//The square under the mouse pointer, or -1. A creature or an item counts as its square.
	//choosing: a spell, throw or examine is waiting for a target
	static int pick( float screenX, float screenY, boolean choosing ){
		Level level = Dungeon.level;
		if (inst == null || inst.cam == null || level == null) return -1;
		Ray ray = inst.cam.getPickRay(screenX, screenY, 0, 0, Game.width, Game.height);
		int hit = inst.cast(level, ray, choosing);
		//a shot that only just misses a creature goes to it. Pointing right at one always wins.
		if (choosing && (hit == -1 || hit == Dungeon.hero.pos || Actor.findChar(hit) == null)){
			int near = inst.almost(level, ray);
			if (near != -1) return near;
		}
		return hit;
	}

	private static final double ASSIST = Math.toRadians(2.5);

	//the square of the visible creature the ray passes closest to, within a small angle, or -1
	private int almost( Level level, Ray ray ){
		int best = -1, w = level.width();
		double bestAngle = ASSIST;
		for (Mob m : level.mobs.toArray(new Mob[0])){
			if (m.sprite == null || !m.sprite.visible || !level.heroFOV[m.pos]) continue;
			Vis v = vis(m);
			float height = m.sprite.height()*PX, half = Math.max(0.32f, Math.min(0.9f, m.sprite.width() * PX * 0.45f));
			float t = new Vector3(v.x, height/2, v.z).sub(ray.origin).dot(ray.direction);
			if (t <= 0 || t >= RANGE) continue;
			Vector3 p = new Vector3(ray.direction).scl(t).add(ray.origin);
			float y = Math.max(0, Math.min(height, p.y));
			float gap = Math.max(0, p.dst(v.x, y, v.z) - half);
			double angle = Math.atan2(gap, t);
			if (angle >= bestAngle) continue;
			//not through walls
			boolean hidden = false;
			for (float f = 0.05f; f < 1f && !hidden; f += 0.02f){
				int c = (int)(ray.origin.x + (v.x - ray.origin.x)*f) + (int)(ray.origin.z + (v.z - ray.origin.z)*f)*w;
				hidden = c != m.pos && c != Dungeon.hero.pos && level.solid[c];
			}
			if (!hidden){
				best = m.pos;
				bestAngle = angle;
			}
		}
		return best;
	}

	private int cast( Level level, Ray ray, boolean choosing ){
		int w = level.width(), last = -1;
		Mob[] mobs = level.mobs.toArray(new Mob[0]);
		for (float d = 0; d < RANGE; d += 0.04f){
			float x = ray.origin.x + ray.direction.x*d, y = ray.origin.y + ray.direction.y*d, z = ray.origin.z + ray.direction.z*d;
			for (Mob m : mobs){
				if (m.sprite == null || !m.sprite.visible || !level.heroFOV[m.pos]) continue;
				Vis v = vis(m);
				float half = Math.max(0.32f, Math.min(0.9f, m.sprite.width() * PX * 0.45f));
				if (y >= 0 && y <= m.sprite.height()*PX + (m.flying ? 0.3f : 0f)
						&& (x - v.x)*(x - v.x) + (z - v.z)*(z - v.z) < half*half) return m.pos;
			}
			if (x < 0 || z < 0 || x >= w || z >= level.height() || y > WALL_H) break;
			int c = (int)x + (int)z*w, t = level.map[c];
			Heap h = level.heaps.get(c);
			if (h != null && h.seen && h.sprite != null && y < height(h)
					&& Math.abs(x - (int)x - 0.5f) < 0.45f && Math.abs(z - (int)z - 0.5f) < 0.45f) return c;
			if (y <= 0) return known(level, c) ? c : -1;
			if (level.solid[c] && c != Dungeon.hero.pos){
				if (t == Terrain.DOOR){
					if (y < TILE_H) return c;
				} else {
					if (t == Terrain.ALCHEMY || t == Terrain.LOCKED_DOOR || t == Terrain.HERO_LKD_DR
							|| t == Terrain.CRYSTAL_DOOR || t == Terrain.LOCKED_EXIT || level instanceof MiningLevel) return c;
					return choosing ? (last == -1 ? c : last) : -1;
				}
			}
			last = c;
		}
		return choosing ? last : -1;
	}

	//how high a heap reaches, as it is drawn
	private static float height( Heap h ){
		if (h.type == Heap.Type.HEAP || h.type == Heap.Type.FOR_SALE){
			return 0.15f + h.sprite.frame().height() * h.sprite.texture.height * PX*0.65f;
		}
		if (h.type == Heap.Type.TOMB) return 0.78f;
		return h.type == Heap.Type.SKELETON || h.type == Heap.Type.REMAINS ? 0.3f : 0.66f;
	}

	//hair lines that divide the floor into squares, and the way to a clicked square, slightly whitened
	private void squares( Level level, int x0, int x1, int y0, int y1 ){
		int w = level.width();
		SmartTexture white = TextureCache.createSolid(0xFFFFFFFF);
		light = 1f;
		//see-through: the shader writes a solid colour, so the amount comes from the blend constant
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(GL20.GL_CONSTANT_ALPHA, GL20.GL_ONE_MINUS_CONSTANT_ALPHA);
		Gdx.gl.glDepthMask(false);

		int to = wayTo(level);
		if (to != -1){
			Gdx.gl.glBlendColor(0, 0, 0, 0.16f);
			white.bind();
			r.begin(proj, GL20.GL_TRIANGLES);
			for (int c : way(level, Dungeon.hero.pos, to)){
				int x = c % w, y = c / w;
				float h = level.water[c] ? -0.05f : 0.006f;
				quad(x, h, y,  x+1, h, y,  x+1, h, y+1,  x, h, y+1,  0, 0, 1, 1, 1f, 1f);
			}
			r.end();
		}

		//lines are one pixel wide at any distance
		Gdx.gl.glBlendColor(0, 0, 0, 0.35f);
		tr = tg = tb = 0f;
		white.bind();
		r.begin(proj, GL20.GL_LINES);
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w;
			if (!known(level, c) || level.pit[c] || DungeonTileSheet.wallStitcheable(level.map[c])) continue;
			float h = level.water[c] ? -0.052f : 0.004f;
			vertex(x, h, y, 0, 0, 1f);       vertex(x+1, h, y, 1, 0, 1f);
			vertex(x, h, y, 0, 0, 1f);       vertex(x, h, y+1, 0, 1, 1f);
			vertex(x+1, h, y, 1, 0, 1f);     vertex(x+1, h, y+1, 1, 1, 1f);
			vertex(x, h, y+1, 0, 1, 1f);     vertex(x+1, h, y+1, 1, 1, 1f);
		}
		r.end();
		tr = tg = tb = 1f;

		Gdx.gl.glDepthMask(true);
		Gdx.gl.glDisable(GL20.GL_BLEND);
		Blending.useDefault();
		Gdx.gl.glDisable(GL20.GL_BLEND);
	}

	//shortest way over known squares, without the start. Own search: PathFinder belongs to the game thread.
	private static int[] way( Level level, int from, int to ){
		int w = level.width(), n = level.length();
		int[] next = new int[n], queue = new int[n];
		Arrays.fill(next, -1);
		next[to] = to;
		queue[0] = to;
		for (int head = 0, tail = 1; head < tail && next[from] == -1; head++){
			int c = queue[head];
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++){
				int x = c % w + dx, y = c / w + dy;
				if (x < 0 || y < 0 || x >= w || y >= level.height()) continue;
				int o = x + y*w;
				if (next[o] != -1 || (o != from && !(known(level, o) && (level.passable[o] || level.avoid[o])))) continue;
				next[o] = c;
				queue[tail++] = o;
			}
		}
		if (next[from] == -1) return new int[]{to};
		int len = 0;
		for (int c = from; c != to; c = next[c]) queue[len++] = next[c];
		return Arrays.copyOf(queue, len);
	}

	//---- used by FirstPersonDebug only ----
	static float testInput = 0;
	static float[] onScreen( float x, float y, float z ){
		Vector3 p = inst.cam.project(new Vector3(x, y, z), 0, 0, Game.width, Game.height);
		return new float[]{p.x, Game.height - p.y};
	}
	static void aimAt( float x, float z ){
		yaw = (float)Math.atan2(x - inst.eyeX, inst.eyeY - z);
	}
	static float yaw(){
		return yaw;
	}
	//puts the crosshair exactly on a point
	static void aimCentre( float x, float y, float z ){
		aimAt(x, z);
		pitch = (y - EYE_H) / (float)Math.hypot(x - inst.eyeX, z - inst.eyeY);
	}
	static float[] eye(){
		return new float[]{inst.eyeX, inst.eyeY};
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
			r = new ImmediateModeRenderer20(400000, false, true, 1, shader);
			cam = new PerspectiveCamera(75, Game.width, Game.height);
			cam.near = 0.05f;
			cam.far = 60f;
		}
		int w = level.width();
		int hx = Dungeon.hero.pos % w, hy = Dungeon.hero.pos / w;
		if (eyeX < 0) walk(0, 0, 0);
		//creatures, water, gas and the like move whether the hero does or not
		dt = Math.min(0.05f, Game.elapsed);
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

		lookOverGrass(level);

		//everything that uses the tile sheet of this region
		begin(tileSheet = TextureCache.get(level.tilesTex()));
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				int c = x + y*w;
				if (seen(level, c)) cell(level, c, x, y);
			}
		}
		end();

		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w, t = level.map[c];
			if (!seen(level, c) || !furnished(t)) continue;
			light(level, c, x, y);
			thing(level, c, x, y, t);
		}

		//water, drifting slowly
		SmartTexture water = TextureCache.get(level.waterTex());
		water.wrap(Texture.REPEAT, Texture.REPEAT);
		begin(water);
		float drift = time * 0.08f;
		for (int y = y0; y <= y1; y++){
			for (int x = x0; x <= x1; x++){
				int c = x + y*w;
				if (seen(level, c) && level.water[c]) {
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
				if (!seen(level, c)) continue;
				light(level, c, x, y);
				Trap trap = level.traps.get(c);
				Plant plant = level.plants.get(c);
				if (sunken(level, c)){
					//the sign of the trap lies at the bottom of its hollow
					tile((trap.active ? trap.color : Trap.BLACK) + trap.shape*16);
					float h = -TRAP_DEEP + 0.004f, a = TRAP_RIM, b = 1 - TRAP_RIM;
					quad(x+a, h, y+a,  x+b, h, y+a,  x+b, h, y+b,  x+a, h, y+b,  u0, v0, u1, v1, 1f, 1f);
				} else if (level.map[c] == Terrain.HIGH_GRASS || level.map[c] == Terrain.FURROWED_GRASS){
					//the overlay sheet has the grass of each region without the ground behind it
					boolean high = level.map[c] == Terrain.HIGH_GRASS;
					int region = Math.min(4, (Dungeon.depth-1)/5);
					tile(128 + 16*region + (high ? 0 : 2) + (c*7 % 3 == 0 ? 1 : 0));
					//well below the eyes, so that one looks over it
					float h = (high ? 0.48f : 0.28f) * SCALE;
					for (int i = 0; i < 3; i++){
						float o = 0.2f + i*0.3f;
						quadV(x, y + o, x + 1, y + o, 0, h, 0.9f);
						quadV(x + o, y, x + o, y + 1, 0, h, 0.8f);
					}
				}
				if (plant != null && known(level, c) && !(trap != null && trap.visible)){
					tile(plant.image + 7*16);
					cross(x + 0.5f, y + 0.5f, 0.8f, 0.8f * SCALE);
				}
			}
		}
		end();

		squares(level, x0, x1, y0, y1);

		//ghosts are see-through, so they are drawn after everything solid
		ArrayList<Mob> ghosts = new ArrayList<>();
		for (Mob m : level.mobs.toArray(new Mob[0])){
			Vis v = vis(m);
			advance(m, v, w);
			if (m.sprite != null && m.sprite.visible && level.heroFOV[m.pos] && !DYING.contains(m.sprite)){
				light(level, m.pos, m.pos % w, m.pos / w);
				if (m instanceof Mimic){
					mimic(level, (Mimic)m, v);
					if (m.alignment != Char.Alignment.NEUTRAL) marks(m, v);
				} else if (ghostly(m.sprite)){
					ghosts.add(m);
				} else if (m instanceof Piranha && level.water[m.pos]){
					piranha(m.sprite, v);
					marks(m, v);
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
				heap(level, h);
			}
		}
		for (Missile m : MISSILES){
			if (!m.img.exists || m.img.parent == null) { MISSILES.remove(m); continue; }
			light = 1f;
			ox = (m.img.x + m.img.width/2f) / 16f; oy = 0.75f; oz = (m.img.y + m.img.height/2f) / 16f;
			diagonal(m.dx, 0, m.dy, 0, 1, 0);
			model(m.img.texture, m.img.frame(), PX*0.6f, 0.6f, m.img.frame().width()*m.img.texture.width/2f, m.img.frame().height()*m.img.texture.height/2f);
		}
		if (level instanceof CavesBossLevel) gate(level);
		pylons(level);
		if (Dungeon.bossLevel()) arena(level);
		effects(level);
		blobs(level, x0, x1, y0, y1);
		for (Mob m : ghosts){
			light(level, m.pos, m.pos % w, m.pos / w);
			ghost(m.sprite, vis(m), m.flying);
			marks(m, vis(m));
		}
		hand(level);
		if (FirstPersonDebug.ON) FirstPersonDebug.frame(this);

		Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
		if (!FirstPersonDebug.gallery()) minimap(level);
		Gdx.gl.glEnable(GL20.GL_BLEND);
		//libGDX changed the bound program and texture behind noosa's back
		Script.unuse();
		Texture.clear();
		if (!FirstPersonDebug.gallery()) overlay();
	}

	//squares hidden only by grass: their walls, floor and ceiling show above it
	private boolean[] overGrass = new boolean[0], clear = new boolean[0];

	private void lookOverGrass( Level level ){
		if (overGrass.length != level.length()){
			overGrass = new boolean[level.length()];
			clear = new boolean[level.length()];
		}
		int w = level.width();
		for (int c = 0; c < clear.length; c++){
			int t = level.map[c];
			clear[c] = level.losBlocking[c] && t != Terrain.HIGH_GRASS && t != Terrain.FURROWED_GRASS;
		}
		ShadowCaster.castShadow(Dungeon.hero.pos % w, Dungeon.hero.pos / w, w, overGrass, clear, level.viewDistance);
	}

	private boolean seen( Level level, int c ){
		return known(level, c) || overGrass[c];
	}

	private static boolean known( Level level, int c ){
		return level.heroFOV[c] || level.visited[c] || level.mapped[c];
	}

	void begin( SmartTexture tx ){
		tx.bind();
		texW = tx.width;
		texH = tx.height;
		r.begin(proj, GL20.GL_TRIANGLES);
	}

	void end(){
		r.end();
	}

	private int texW, texH;
	private SmartTexture tileSheet;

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
		light = (level.heroFOV[c] ? 1f : overGrass[c] ? 0.75f : 0.45f) * Math.max(0.5f, 1.15f - dist*0.07f);
	}

	private static boolean wall( Level level, int x, int y ){
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return true;
		return DungeonTileSheet.wallStitcheable(level.map[x + y*level.width()]);
	}

	private static int visual( Integer v, int pos ){
		return DungeonTileSheet.getVisualWithAlts(v == null ? DungeonTileSheet.FLOOR : v, pos);
	}

	//what stands on a square and never moves, made from its tile
	private void thing( Level level, int c, int x, int y, int t ){
		int tile = visual(DungeonTileSheet.directFlatVisuals.get(t), c);
		float cos = 1, sin = 0;
		if (t == Terrain.BARRICADE){
			//across the passage
			if (!(wall(level, x-1, y) || wall(level, x+1, y))){ cos = 0; sin = 1; }
		} else {
			float[] front = facing(level, c);
			cos = front[0]; sin = front[1];
		}
		boolean deco = t == Terrain.REGION_DECO || t == Terrain.REGION_DECO_ALT;
		tileModel(TextureCache.get(level.tilesTex()), tile, t, deco ? Math.min(4, (Dungeon.depth-1)/5) : -1, x + 0.5f, y + 0.5f, cos, sin);
	}

	//the shape of each kind of furniture. region (sewers, prison, caves, city, halls) matters for some of them
	void tileModel( SmartTexture tx, int tile, int t, int region, float x, float z, float cos, float sin ){
		FirstPersonVoxels.Kind kind = FirstPersonVoxels.Kind.ROUND;
		FirstPersonVoxels.Cut cut = FirstPersonVoxels.Cut.NONE;
		float depth = 1f, px = PX*0.95f;
		int fine = 1;
		RectF f = tx.uvRectBySize(tile % 16 * 16, tile / 16 * 16, 16, 16);
		if (t == Terrain.ALCHEMY){
			voxels.pot(tx, f, px, x, 0, z);
			//water in the pot
			SmartTexture water = TextureCache.get(Dungeon.level.waterTex());
			begin(water);
			float r = 4.6f*px, high = 8*px;
			quad(x-r, high, z-r,  x+r, high, z-r,  x+r, high, z+r,  x-r, high, z+r,  0, 0, 0.3f, 0.3f, 1f, 1f);
			end();
			return;
		}
		if (t == Terrain.STATUE || t == Terrain.STATUE_SP){
			depth = 0.6f; cut = FirstPersonVoxels.Cut.SMOOTH;
		} else if (t == Terrain.BARRICADE){
			kind = FirstPersonVoxels.Kind.FLAT; depth = 3;
			cut = Math.min(4, (Dungeon.depth-1)/5) == 2 ? FirstPersonVoxels.Cut.WOOD_GREY : FirstPersonVoxels.Cut.WOOD;
		} else if (region == 0){
			voxels.barrel(tx, f, px, x, 0, z);
			return;
		} else if (region == 1){
			voxels.cage(tx, f, px, x, 0, z);
			return;
		} else if (region == 2){
			kind = FirstPersonVoxels.Kind.BOX; depth = 12;
		} else if (region == 3){
			voxels.column(tx, f, px, x, 0, z, cos, sin);
			return;
		} else if (region == 4){
			kind = FirstPersonVoxels.Kind.FLAT; depth = 5;
		}
		voxels.draw(tx, f, kind, depth, FirstPersonVoxels.AROUND, cut, fine, px, x, 0, z, cos, sin);
	}

	//the direction of an open neighbouring square, as cosine and sine of the turn
	private static float[] facing( Level level, int c ){
		int w = level.width();
		if (!level.solid[c + w]) return new float[]{1, 0};
		if (!level.solid[c - w]) return new float[]{-1, 0};
		if (!level.solid[c + 1]) return new float[]{0, -1};
		if (!level.solid[c - 1]) return new float[]{0, 1};
		return new float[]{1, 0};
	}

	//a chest or what a chest pretends to be, from its picture
	void chestModel( Image img, float x, float z, float cos, float sin ){
		voxels.draw(img.texture, img.frame(), FirstPersonVoxels.Kind.CHEST, 10, FirstPersonVoxels.ALL, PX*0.68f, x, 0, z, cos, sin);
	}

	//for FirstPersonArt
	void mimicModel( SmartTexture tx, RectF f ){
		voxels.draw(tx, f, FirstPersonVoxels.Kind.CHEST, 10, FirstPersonVoxels.ALL, PX*0.68f, 0, 0, 0, 1, 0);
	}

	//graves and bones, from their pictures
	void remainsModel( Image img, Heap.Type type, float x, float z, float cos, float sin ){
		if (type == Heap.Type.TOMB){
			voxels.draw(img.texture, img.frame(), FirstPersonVoxels.Kind.FLAT, 4, FirstPersonVoxels.ALL, PX*0.8f, x, 0, z, cos, sin);
		} else {
			voxels.skull(img.texture, img.frame(), PX*0.8f, x, 0, z, cos, sin);
		}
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
		if (sunken(level, c)){
			hollow(c, x, y);
		} else if (t == Terrain.EXIT){
			int w = level.width();
			boolean wide = level.map[c-1] == Terrain.EXIT || level.map[c+1] == Terrain.EXIT
					|| (c >= w && level.map[c-w] == Terrain.EXIT) || (c + w < level.length() && level.map[c+w] == Terrain.EXIT);
			if (wide) wideStairs(level, c, x, y);
			else stairsDown(level, c, x, y);
		} else if (!level.pit[c] && !level.water[c]){
			int v;
			if (door || prop || t == Terrain.ENTRANCE) v = visual(DungeonTileSheet.FLOOR, c);
			else if (grass)     v = visual(DungeonTileSheet.GRASS, c);
			else                v = visual(DungeonTileSheet.directVisuals.get(t, DungeonTileSheet.FLOOR), c);
			if (t == Terrain.PEDESTAL && level instanceof CityBossLevel) v = visual(DungeonTileSheet.FLOOR, c);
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
		if (level.pit[c]) chasm(level, c, x, y);
		if (t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP) stairsUp(level, c, x, y);
		//ceiling: the floor stone again, much darker
		tile(visual(DungeonTileSheet.FLOOR, c));
		quad(x, WALL_H, y,  x+1, WALL_H, y,  x+1, WALL_H, y+1,  x, WALL_H, y+1,  u0, v0, u1, v1, 0.4f, 0.4f);

		if (t == Terrain.BARRICADE) closeUp(level, c, x, y);
		if (door){
			door(level, c, x, y, t);
		}
	}

	private static final float TRAP_DEEP = 0.13f, TRAP_RIM = 0.1f;

	//a known trap is a hollow in the floor
	private boolean sunken( Level level, int c ){
		Trap trap = level.traps.get(c);
		return trap != null && trap.visible && !level.pit[c] && !level.water[c];
	}

	//a flat piece of the selected floor tile, cut to the part of the square it covers
	private void slab( int x, int y, float ax, float az, float bx, float bz, float h, float shade ){
		float du = u1 - u0, dv = v1 - v0;
		quad(x+ax, h, y+az,  x+bx, h, y+az,  x+bx, h, y+bz,  x+ax, h, y+bz,
				u0 + du*ax, v0 + dv*az, u0 + du*bx, v0 + dv*bz, shade, shade);
	}

	private void hollow( int c, int x, int y ){
		tile(visual(DungeonTileSheet.FLOOR, c));
		float a = TRAP_RIM, b = 1 - TRAP_RIM, d = -TRAP_DEEP;
		slab(x, y, 0, 0, 1, a, 0, 1f);
		slab(x, y, 0, b, 1, 1, 0, 1f);
		slab(x, y, 0, a, a, b, 0, 1f);
		slab(x, y, b, a, 1, b, 0, 1f);
		//the floor under the sign, darker
		slab(x, y, a, a, b, b, d, 0.55f);
		float u = u0 + (u1 - u0)*0.8f, v = v0 + (v1 - v0)*0.2f;
		wallQuad(x+a, y+a, x+b, y+a, d, 0, u0, u, v, v0, 0.25f, 0.5f);
		wallQuad(x+a, y+b, x+b, y+b, d, 0, u0, u, v, v0, 0.25f, 0.5f);
		wallQuad(x+a, y+a, x+a, y+b, d, 0, u0, u, v, v0, 0.2f, 0.4f);
		wallQuad(x+b, y+a, x+b, y+b, d, 0, u0, u, v, v0, 0.2f, 0.4f);
	}

	private static final int PIT_ROWS = 3;

	//a chasm is a shaft of brick wall all the way down, with a floor far below
	private void chasm( Level level, int c, int x, int y ){
		int w = level.width();
		tile(DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c));
		boolean n = y > 0 && edge(level, c-w), s = y < level.height()-1 && edge(level, c+w);
		boolean wt = x > 0 && edge(level, c-1), e = x < w-1 && edge(level, c+1);
		for (int k = 0; k < PIT_ROWS; k++){
			float top = -k*TILE_H, bottom = top - TILE_H;
			float st = 0.85f - k*0.17f, sb = st - 0.17f;
			if (n)  wallQuad(x, y, x+1, y, bottom, top, u0, u1, v1, v0, sb, st);
			if (s)  wallQuad(x, y+1, x+1, y+1, bottom, top, u0, u1, v1, v0, sb, st);
			if (wt) wallQuad(x, y, x, y+1, bottom, top, u0, u1, v1, v0, sb*0.85f, st*0.85f);
			if (e)  wallQuad(x+1, y, x+1, y+1, bottom, top, u0, u1, v1, v0, sb*0.85f, st*0.85f);
		}
		tile(visual(DungeonTileSheet.FLOOR, c));
		slab(x, y, 0, 0, 1, 1, -PIT_ROWS*TILE_H, 0.45f);
	}

	//the shaft has a wall on that side: unless the chasm goes on there and is drawn
	private boolean edge( Level level, int next ){
		return !level.pit[next] || !seen(level, next);
	}

	//a box of the selected tile, between two corners of a square turned so that (0, 0)-(1, 0) is its front edge
	private void block( int x, int y, float[] front, float a0, float d0, float a1, float d1, float low, float high,
	                    float shade ){
		float du = u1 - u0, dv = v1 - v0;
		float[] p = turned(x, y, front, a0, d0), q = turned(x, y, front, a1, d0);
		float[] r2 = turned(x, y, front, a1, d1), s = turned(x, y, front, a0, d1);
		quad(p[0], high, p[1],  q[0], high, q[1],  r2[0], high, r2[1],  s[0], high, s[1],
				u0 + du*a0, v0 + dv*d0, u0 + du*a1, v0 + dv*d1, shade, shade);
		float vh = v0 + dv*Math.min(1f, high - low);
		wallQuad(p[0], p[1], q[0], q[1], low, high, u0 + du*a0, u0 + du*a1, vh, v0, shade*0.55f, shade*0.75f);
		wallQuad(s[0], s[1], r2[0], r2[1], low, high, u0 + du*a0, u0 + du*a1, vh, v0, shade*0.55f, shade*0.75f);
		wallQuad(p[0], p[1], s[0], s[1], low, high, u0 + du*d0, u0 + du*d1, vh, v0, shade*0.45f, shade*0.65f);
		wallQuad(q[0], q[1], r2[0], r2[1], low, high, u0 + du*d0, u0 + du*d1, vh, v0, shade*0.45f, shade*0.65f);
	}

	//a point of a square: across from the left of its front edge, and depth from that edge
	private static float[] turned( int x, int y, float[] front, float across, float depth ){
		float cos = front[0], sin = front[1];
		float mx = across - 0.5f, mz = 0.5f - depth;
		return new float[]{x + 0.5f + cos*mx - sin*mz, y + 0.5f + sin*mx + cos*mz};
	}

	private static final int STEPS = 5;
	private static final float STAIR_DEEP = 0.75f;

	//the way to the next floor: a bricked shaft with stone steps that go down into the dark
	private void stairsDown( Level level, int c, int x, int y ){
		float[] front = facing(level, c);
		float rim = 0.08f;
		tile(visual(DungeonTileSheet.FLOOR, c));
		//a light stone kerb round the hole, open in front
		slab(x, y, 0, 0, 1, rim, 0.001f, 1f);
		slab(x, y, 0, 1 - rim, 1, 1, 0.001f, 1f);
		slab(x, y, 0, rim, rim, 1 - rim, 0.001f, 1f);
		slab(x, y, 1 - rim, rim, 1, 1 - rim, 0.001f, 1f);
		block(x, y, front, 0, rim, rim, 1, 0, 0.09f, 1.3f);
		block(x, y, front, 1 - rim, rim, 1, 1, 0, 0.09f, 1.3f);
		block(x, y, front, rim, 1 - rim, 1 - rim, 1, 0, 0.09f, 1.3f);
		//gentle enough that the eye sees every tread: light stone, each one darker than the one above
		float step = (1 - 2*rim) / STEPS;
		int stone = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c);
		for (int k = 0; k < STEPS; k++){
			float top = -(k + 1)*(STAIR_DEEP/STEPS) + 0.06f, from = rim + k*step;
			float shade = 1f - k*0.19f;
			//one pixel of the wall stone, so that a tread reads as one smooth slab
			tile(stone);
			u0 += (u1 - u0)*0.3f; v0 += (v1 - v0)*0.3f; u1 = u0 + 0.5f/texW; v1 = v0 + 0.5f/texH;
			block(x, y, front, rim, from, 1 - rim, from + step, -STAIR_DEEP - 0.4f, top, shade);
			//the worn edge of each step
			tile(visual(DungeonTileSheet.FLOOR, c));
			block(x, y, front, rim, from, 1 - rim, from + step*0.2f, top, top + 0.008f, shade*0.5f);
		}
		tile(DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c));
		float[] a = turned(x, y, front, rim, rim), b = turned(x, y, front, 1 - rim, rim);
		float[] d = turned(x, y, front, rim, 1 - rim), e = turned(x, y, front, 1 - rim, 1 - rim);
		wallQuad(a[0], a[1], b[0], b[1], -STAIR_DEEP - 0.4f, 0, u0, u1, v1, v0, 0.1f, 0.3f);
		wallQuad(d[0], d[1], e[0], e[1], -STAIR_DEEP - 0.4f, 0, u0, u1, v1, v0, 0.08f, 0.3f);
		wallQuad(a[0], a[1], d[0], d[1], -STAIR_DEEP - 0.4f, 0, u0, u1, v1, v0, 0.08f, 0.3f);
		wallQuad(b[0], b[1], e[0], e[1], -STAIR_DEEP - 0.4f, 0, u0, u1, v1, v0, 0.08f, 0.3f);
	}

	//a way down that takes up several squares is one broad flight of steps, each square drawing its part
	private void wideStairs( Level level, int c, int x, int y ){
		int w = level.width(), x0 = x, x1 = x, y0 = y, y1 = y;
		while (x0 > 0 && level.map[x0-1 + y*w] == Terrain.EXIT) x0--;
		while (x1 < w-1 && level.map[x1+1 + y*w] == Terrain.EXIT) x1++;
		while (y0 > 0 && level.map[x + (y0-1)*w] == Terrain.EXIT) y0--;
		while (y1 < level.height()-1 && level.map[x + (y1+1)*w] == Terrain.EXIT) y1++;
		//one walks down from the side with open floor, by preference from the south
		float[] front = {1, 0};
		int index = y1 - y, length = y1 - y0 + 1;
		boolean left = x == x0, right = x == x1;
		if (y1 + 1 >= level.height() || level.solid[x + (y1+1)*w]){
			if (y0 > 0 && !level.solid[x + (y0-1)*w]){
				front = new float[]{-1, 0};
				index = y - y0;
				left = x == x1; right = x == x0;
			}
		}
		float deep = Math.min(1.1f, 0.3f*length), rise = deep/(length*3);
		int stone = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c);
		for (int k = 0; k < 3; k++){
			int n = index*3 + k;
			float top = -(n + 1)*rise + 0.04f, shade = 1f - 0.75f*n/(length*3);
			tile(stone);
			u0 += (u1 - u0)*0.3f; v0 += (v1 - v0)*0.3f; u1 = u0 + 0.5f/texW; v1 = v0 + 0.5f/texH;
			block(x, y, front, 0, k/3f, 1, (k+1)/3f, -deep - 0.4f, top, shade);
			tile(visual(DungeonTileSheet.FLOOR, c));
			//a light lip where the next step drops away, so every step can be told apart
			block(x, y, front, 0, (k+1)/3f - 0.08f, 1, (k+1)/3f, top, top + 0.012f, shade*1.7f);
		}
		tile(stone);
		float[] a = turned(x, y, front, 0, 0), b = turned(x, y, front, 0, 1);
		float[] d = turned(x, y, front, 1, 0), e = turned(x, y, front, 1, 1);
		if (left)  wallQuad(a[0], a[1], b[0], b[1], -deep - 0.4f, 0, u0, u1, v1, v0, 0.1f, 0.35f);
		if (right) wallQuad(d[0], d[1], e[0], e[1], -deep - 0.4f, 0, u0, u1, v1, v0, 0.1f, 0.35f);
		if (index == length - 1) wallQuad(b[0], b[1], e[0], e[1], -deep - 0.4f, 0, u0, u1, v1, v0, 0.05f, 0.25f);
		if (left)  block(x, y, front, 0, 0, 0.09f, 1, 0, 0.12f, 1.25f);
		if (right) block(x, y, front, 0.91f, 0, 1, 1, 0, 0.12f, 1.25f);
	}

	//the way back: steps up against a wall. The hero stands in front of them.
	private void stairsUp( Level level, int c, int x, int y ){
		int w = level.width();
		//behind the stairs is a wall, in front of them open floor
		int[] beside = {-w, w, -1, 1};
		float[][] fronts = {{1, 0}, {-1, 0}, {0, -1}, {0, 1}};
		float[] front = null;
		for (int k = 0; k < 4 && front == null; k++) if (level.solid[c + beside[k]]) front = fronts[k];
		if (front == null) front = facing(level, c);
		tile(DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c));
		for (int k = 0; k < 4; k++){
			float from = 0.62f + k*0.095f;
			block(x, y, front, 0.12f, from, 0.88f, from + 0.095f, 0, 0.22f*(k + 1), 1.1f + k*0.2f);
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

		//only walls of stone have bricks to raise
		boolean stone = t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.SECRET_DOOR;

		//each face runs from the viewer's left to their right
		if (n)  wallFace(face, plain, x+1-ne, y, x+nw, y, ne, 1-nw, 1f, c*4, stone);
		if (e)  wallFace(face, plain, x+1, y+1-se, x+1, y+ne, se, 1-ne, 0.8f, c*4+1, stone);
		if (s)  wallFace(face, plain, x+sw, y+1, x+1-se, y+1, sw, 1-se, 1f, c*4+2, stone);
		if (wt) wallFace(face, plain, x, y+nw, x, y+1-sw, nw, 1-sw, 0.8f, c*4+3, stone);

		if (nw > 0) corner(c, plain, x, y+nw, x+nw, y, x, y);
		if (ne > 0) corner(c, plain, x+1-ne, y, x+1, y+ne, x+1, y);
		if (se > 0) corner(c, plain, x+1, y+1-se, x+1-se, y+1, x+1, y+1);
		if (sw > 0) corner(c, plain, x+sw, y+1, x, y+1-sw, x, y+1);
	}

	//---- bricks that stand out of the wall, found in the picture of the wall itself ----

	private static final float RELIEF_NEAR = 11f;
	private static final float[] OUT = {0.014f, 0.014f, 0.014f, 0.024f, 0.024f, 0.038f};
	//each brick as rectangles {left, top, right, bottom, number of the brick}, per sheet and tile
	private final HashMap<String, ArrayList<int[]>> bricks = new HashMap<>();

	private ArrayList<int[]> bricks( SmartTexture tx, int index ){
		String key = System.identityHashCode(tx) + " " + index;
		ArrayList<int[]> found = bricks.get(key);
		if (found != null) return found;
		bricks.put(key, found = new ArrayList<>());
		int left = index % (tx.width/16) * 16, top = index / (tx.width/16) * 16;
		int[] light = new int[256];
		int sum = 0;
		for (int i = 0; i < 256; i++){
			int p = tx.getPixel(left + i%16, top + i/16);
			light[i] = (((p >> 16) & 0xFF)*3 + ((p >> 8) & 0xFF)*6 + (p & 0xFF)) / 10;
			sum += light[i];
		}
		//the mortar is what is clearly darker than the rest
		int[] brick = new int[256];
		int[] queue = new int[256];
		int count = 0;
		for (int i = 0; i < 256; i++){
			if (brick[i] != 0 || light[i] < sum/256*0.72f) continue;
			brick[i] = ++count;
			queue[0] = i;
			for (int head = 0, end = 1; head < end; head++){
				int c = queue[head];
				int[] near = {c%16 == 0 ? -1 : c-1, c%16 == 15 ? -1 : c+1, c-16, c+16};
				for (int o : near) if (o >= 0 && o < 256 && brick[o] == 0 && light[o] >= sum/256*0.72f){
					brick[o] = count;
					queue[end++] = o;
				}
			}
		}
		boolean[] used = new boolean[256];
		for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++){
			int b = brick[i + j*16];
			if (b == 0 || used[i + j*16]) continue;
			int i1 = i + 1, j1 = j + 1;
			while (i1 < 16 && brick[i1 + j*16] == b && !used[i1 + j*16]) i1++;
			grow: while (j1 < 16){
				for (int k = i; k < i1; k++) if (brick[k + j1*16] != b || used[k + j1*16]) break grow;
				j1++;
			}
			for (int y = j; y < j1; y++) for (int x = i; x < i1; x++) used[x + y*16] = true;
			found.add(new int[]{i, j, i1, j1, b});
		}
		return found;
	}

	//Raises the bricks of the selected tile out of a face that runs from a to b and shows the columns
	//from..to (as parts of the tile) and the rows row0..16, between the heights bottom and top.
	private void relief( int index, int seed, float ax, float az, float bx, float bz, float from, float to,
	                     float row0, float bottom, float top, float shade ){
		float dx = (bx - ax), dz = (bz - az), len = (float)Math.hypot(dx, dz);
		float mx = (ax + bx)/2f - eyeX, mz = (az + bz)/2f - eyeY;
		if (len <= 0 || mx*mx + mz*mz > RELIEF_NEAR*RELIEF_NEAR) return;
		//out of the wall, towards whoever looks at it
		float nx = -dz/len, nz = dx/len;
		if (nx*mx + nz*mz > 0) return;
		if (r.getNumVertices() > 300000){
			r.end();
			r.begin(proj, GL20.GL_TRIANGLES);
		}
		tile(index);
		float du = u1 - u0, dv = v1 - v0;
		for (int[] b : bricks(tileSheet, index)){
			//at a cut corner the bricks end well before it, or they would stand off it as loose plates
			float l = Math.max(from > 0 ? from + 0.16f : from, b[0]/16f), rt = Math.min(to < 1 ? to - 0.16f : to, b[2]/16f);
			float t = Math.max(row0, b[1]), lo = b[3];
			//a sliver left over from a clipped brick would stick out like a fin
			if (rt - l < Math.min(2.5f, b[2] - b[0])/16f || t >= lo) continue;
			float out = OUT[Math.floorMod((seed*31 + b[4])*0x9E3779B1, 1 << 30) % OUT.length];
			float sl = (l - from)/(to - from), sr = (rt - from)/(to - from);
			float x0 = ax + dx*sl, z0 = az + dz*sl, x1 = ax + dx*sr, z1 = az + dz*sr;
			float high = top - (t - row0)/(16 - row0)*(top - bottom), low = top - (lo - row0)/(16 - row0)*(top - bottom);
			float ua = u0 + du*l, ub = u0 + du*rt, va = v0 + dv*t/16f, vb = v0 + dv*lo/16f;
			float ox = nx*out, oz = nz*out;
			wallQuad(x0+ox, z0+oz, x1+ox, z1+oz, low, high, ua, ub, vb, va, shade*0.9f, shade*1.05f);
			//its edges: lit from above, shadow below
			quad(x0, high, z0,  x1, high, z1,  x1+ox, high, z1+oz,  x0+ox, high, z0+oz,  ua, va, ub, va + dv*0.05f, shade*1.2f, shade*1.2f);
			quad(x0, low, z0,  x1, low, z1,  x1+ox, low, z1+oz,  x0+ox, low, z0+oz,  ua, vb - dv*0.05f, ub, vb, shade*0.4f, shade*0.4f);
			wallQuad(x0, z0, x0+ox, z0+oz, low, high, ua, ua + du*0.05f, vb, va, shade*0.6f, shade*0.7f);
			wallQuad(x1, z1, x1+ox, z1+oz, low, high, ub - du*0.05f, ub, vb, va, shade*0.6f, shade*0.7f);
		}
	}

	//one side of a wall: the tile on the lower part, plain wall above it up to the ceiling
	private void wallFace( int face, int plain, float ax, float az, float bx, float bz, float ua, float ub, float side,
	                       int seed, boolean stone ){
		tile(face);
		float full = u1 - u0;
		//ua and ub keep the texture in place when the face is shortened by a cut corner
		float fu0 = u0 + full*ua, fu1 = u0 + full*ub;
		wallQuad(ax, az, bx, bz, 0, TILE_H, fu0, fu1, v1, v0, side*0.8f, side);
		tile(plain);
		fu0 = u0 + full*ua; fu1 = u0 + full*ub;
		wallQuad(ax, az, bx, bz, TILE_H, WALL_H, fu0, fu1, v1, v1 - (v1 - v0)*BAND, side, side*0.55f);
		if (stone){
			relief(face, seed, ax, az, bx, bz, ua, ub, 0, 0, TILE_H, side*0.92f);
			relief(plain, seed + 7, ax, az, bx, bz, ua, ub, 16 - 16*BAND, TILE_H, WALL_H, side*0.75f);
		}
	}

	//the diagonal face of a cut corner, plus the bits of floor and ceiling it uncovers
	private void corner( int c, int plain, float ax, float az, float bx, float bz, float cx, float cz ){
		tile(plain);
		float cut = u0 + (u1 - u0)*0.25f;
		wallQuad(ax, az, bx, bz, 0, TILE_H, u0, cut, v1, v0, 0.72f, 0.9f);
		wallQuad(ax, az, bx, bz, TILE_H, WALL_H, u0, cut, v1, v1 - (v1 - v0)*BAND, 0.9f, 0.5f);
		//floor and ceiling: the piece of the large floor tile that belongs there, at the same scale as beside it
		tile(visual(DungeonTileSheet.FLOOR, c));
		int w = Dungeon.level.width();
		float x = c % w, z = c / w, du = u1 - u0, dv = v1 - v0;
		float[][] points = {{ax, az}, {bx, bz}, {cx, cz}};
		for (float[] p : points) vertex(p[0], 0, p[1], u0 + du*(p[0] - x), v0 + dv*(p[1] - z), 1f);
		for (float[] p : points) vertex(p[0], WALL_H, p[1], u0 + du*(p[0] - x), v0 + dv*(p[1] - z), 0.4f);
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
		//how far it is open, and to which side of the doorway it swung
		float[] swung = opened.get(c);
		if (t != Terrain.OPEN_DOOR){
			opened.remove(c);
			swung = null;
		} else if (swung == null){
			float off = ns ? eyeY - (y + 0.5f) : eyeX - (x + 0.5f);
			opened.put(c, swung = new float[]{0, off < 0 ? -1 : 1});
		}
		float p = 0, side = 1;
		if (swung != null){
			swung[0] = Math.min(1f, swung[0] + Math.min(0.05f, Game.elapsed)*4f);
			p = swung[0];
			side = swung[1];
		}
		leaf(ns, x, y, p, side);
	}

	//a barricade is lower than the room and has gaps: wall above it and boards behind, so nothing shows through
	private void closeUp( Level level, int c, int x, int y ){
		int w = level.width();
		boolean ns = wall(level, x-1, y) || wall(level, x+1, y);
		int a = ns ? c - 1 : c - w, b = ns ? c + 1 : c + w;
		boolean between = (wall(level, a % w, a / w) || level.map[a] == Terrain.BARRICADE)
				&& (wall(level, b % w, b / w) || level.map[b] == Terrain.BARRICADE);
		tile(DungeonTileSheet.FLAT_DOOR);
		if (ns) wallQuad(x, y+0.5f, x+1, y+0.5f, 0, TILE_H, u0, u1, v1, v0, 0.3f, 0.4f);
		else    wallQuad(x+0.5f, y, x+0.5f, y+1, 0, TILE_H, u0, u1, v1, v0, 0.3f, 0.4f);
		if (!between) return;
		tile(DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FLAT_WALL, c));
		float top = v1 - (v1 - v0)*BAND;
		for (float at = 0.4f; at < 0.7f; at += 0.2f){
			if (ns) wallQuad(x, y+at, x+1, y+at, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
			else    wallQuad(x+at, y, x+at, y+1, TILE_H, WALL_H, u0, u1, v1, top, 0.8f, 0.5f);
		}
		quad(ns ? x : x+0.4f, TILE_H, ns ? y+0.4f : y,  ns ? x+1 : x+0.6f, TILE_H, ns ? y+0.4f : y,
				ns ? x+1 : x+0.6f, TILE_H, ns ? y+0.6f : y+1,  ns ? x : x+0.4f, TILE_H, ns ? y+0.6f : y+1,
				u0, v0, u1, v1, 0.45f, 0.45f);
	}

	private final HashMap<Integer, float[]> opened = new HashMap<>();
	private static final float THICK = 0.12f;

	//p: 0 across the doorway, 1 against its side wall. The hinge slides away from the hero as the door
	//turns towards them, so an open door never leaves its own square.
	private void leaf( boolean ns, int x, int y, float p, float side ){
		float cos = (float)Math.cos(p*Math.PI/2), sin = (float)Math.sin(p*Math.PI/2);
		//across and along the passage, from the hinge
		float ha = p*0.005f, hl = 0.5f - side*0.5f*p;
		float da = cos, dl = side*sin;
		float na = side*dl, nl = -side*da;
		float half = THICK/2*(1 - p);
		float[] a = {ha - na*half, hl - nl*half}, b = {a[0] + da, a[1] + dl};
		float[] d = {a[0] + na*THICK, a[1] + nl*THICK}, e = {b[0] + na*THICK, b[1] + nl*THICK};
		face(ns, x, y, a, b, u0, u1, 1f);
		face(ns, x, y, d, e, u0, u1, 1f);
		float edge = u0 + (u1 - u0)*0.14f;
		face(ns, x, y, a, d, u0, edge, 0.6f);
		face(ns, x, y, b, e, u0, edge, 0.6f);
		float u = (u0 + u1)/2, v = (v0 + v1)/2;
		float[] pa = at(ns, x, y, a), pb = at(ns, x, y, b), pd = at(ns, x, y, d), pe = at(ns, x, y, e);
		quad(pa[0], TILE_H, pa[1],  pb[0], TILE_H, pb[1],  pe[0], TILE_H, pe[1],  pd[0], TILE_H, pd[1],
				u, v, u + 0.001f, v + 0.001f, 0.6f, 0.6f);
	}

	private static float[] at( boolean ns, int x, int y, float[] p ){
		return ns ? new float[]{x + p[0], y + p[1]} : new float[]{x + p[1], y + p[0]};
	}

	private void face( boolean ns, int x, int y, float[] from, float[] to, float ua, float ub, float shade ){
		float[] a = at(ns, x, y, from), b = at(ns, x, y, to);
		wallQuad(a[0], a[1], b[0], b[1], 0, TILE_H, ua, ub, v1, v0, shade*0.85f, shade);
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

	void vertex( float x, float y, float z, float u, float v, float shade ){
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
		if (m.HP < v.hp){
			v.hurt = 0.25f;
			//hit from afar, by a throw or a wand
			if (m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos]) FirstPersonFoe.show(m, false);
		}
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
		float x = v.x + cos*lunge, z = v.z + sin*lunge;
		if (v.hurt > 0) { tg = 0.4f; tb = 0.4f; }
		picture(skin != null ? skin : s.texture, s.pose(v.moving, time), x, bob - gone*0.8f, z, cos, sin);
		tr = tg = tb = 1f;
	}

	private void piranha( CharSprite s, Vis v ){
		if (s.texture == null) return;
		//the dark shape under the surface
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendColor(0, 0, 0, 0.6f);
		Gdx.gl.glBlendFunc(GL20.GL_CONSTANT_ALPHA, GL20.GL_ONE_MINUS_CONSTANT_ALPHA);
		Gdx.gl.glDepthMask(false);
		float full = light;
		light = 1f;
		tr = tg = tb = 0.03f;
		begin(TextureCache.createSolid(0xFFFFFFFF));
		float y = -0.052f;
		for (int i = 0; i < 16; i++){
			double a = i*Math.PI/8, b = (i + 1)*Math.PI/8;
			vertex(v.x, y, v.z, 0, 0, 1f);
			vertex(v.x + 0.46f*(float)Math.cos(a), y, v.z + 0.46f*(float)Math.sin(a), 0, 0, 1f);
			vertex(v.x + 0.46f*(float)Math.cos(b), y, v.z + 0.46f*(float)Math.sin(b), 0, 0, 1f);
		}
		end();
		tr = tg = tb = 1f;
		light = full;
		Gdx.gl.glDepthMask(true);
		Gdx.gl.glDisable(GL20.GL_BLEND);
		//sunk to the middle: the water hides the rest
		//Its standing frames are only a faint shadow, so the fish of its leap is shown, half out of the water
		//(frame 7: seen from the side). Attacking and dying play as they do.
		RectF f = s.pose(false, time);
		if (f.left*s.texture.width < 36) f = s.texture.uvRectBySize(7*12, 0, 12, 16);
		//picture() keeps the empty rows under a figure (8 of them in this frame), so they are taken off again
		float sunk = -0.27f - 8*PX + 0.05f*(float)Math.sin(time*3f + v.x*2f);
		picture(s.texture, f, v.x, sunk, v.z, (float)Math.cos(v.yaw), (float)Math.sin(v.yaw));
	}

	static boolean ghostly( CharSprite s ){
		return s instanceof GhostSprite || s instanceof WraithSprite || s instanceof TormentedSpiritSprite;
	}

	//See-through. The sad ghost shines as in the 2D game, inside a soft white glow.
	void ghost( CharSprite s, Vis v, boolean flying ){
		if (s.texture == null) return;
		boolean shining = s instanceof GhostSprite;
		boolean black = s instanceof WraithSprite;
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glDepthMask(false);
		if (shining){
			Gdx.gl.glBlendColor(0, 0, 0, 0.45f);
			Gdx.gl.glBlendFunc(GL20.GL_CONSTANT_ALPHA, GL20.GL_ONE);
			float full = light;
			light = 1f;
			float mid = s.height()*PX/2 + (flying ? 0.25f : 0f), r = s.height()*PX*0.85f;
			begin(glow());
			billboard(v.x, v.z, -r, r, mid - r, mid + r, 0, 0, 1, 1);
			end();
			light = full;
		}
		//first only the depth of its front, so that its own back does not show through
		Gdx.gl.glDepthMask(true);
		Gdx.gl.glColorMask(false, false, false, false);
		skin = shining ? frosted(s.texture) : null;
		creature(s, v, flying, 0);
		Gdx.gl.glColorMask(true, true, true, true);
		Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
		Gdx.gl.glBlendColor(0, 0, 0, shining ? 0.74f : black ? 0.75f : 0.55f);
		Gdx.gl.glBlendFunc(GL20.GL_CONSTANT_ALPHA, GL20.GL_ONE_MINUS_CONSTANT_ALPHA);
		if (black) tr = tg = tb = 0.6f;
		creature(s, v, flying, 0);
		tr = tg = tb = 1f;
		skin = null;
		Gdx.gl.glDepthFunc(GL20.GL_LESS);
		Blending.useDefault();
		Gdx.gl.glDisable(GL20.GL_BLEND);
	}

	//what a ghost is drawn with instead of its own sheet
	private SmartTexture skin;

	//the sheet of the sad ghost with its body made white, streaked like scratched glass. Its dark face stays.
	private static SmartTexture frosted( SmartTexture from ){
		boolean fresh = !TextureCache.contains("fp_frosted");
		SmartTexture tx = TextureCache.create("fp_frosted", from.width, from.height);
		if (fresh){
			for (int y = 0; y < from.height; y++) for (int x = 0; x < from.width; x++){
				int p = from.getPixel(x, y);
				int c = (p >> 16) & 0xFF;
				if (c > 80) c = (x + 2*y) % 7 == 0 ? 255 : 200 + c/5;
				tx.bitmap.drawPixel(x, y, (c << 24) | (c << 16) | (Math.min(255, c + 4) << 8) | ((p >>> 24) >= 128 ? 0xFF : 0));
			}
			tx.bitmap(tx.bitmap);
		}
		return tx;
	}

	//white in the middle, fading to nothing
	private static SmartTexture glow(){
		boolean fresh = !TextureCache.contains("fp_glow");
		SmartTexture tx = TextureCache.create("fp_glow", 32, 32);
		if (fresh){
			for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++){
				float d = (float)Math.hypot(x - 15.5f, y - 15.5f) / 15.5f;
				int c = (int)(200 * Math.pow(Math.max(0, 1 - d), 1.5));
				tx.bitmap.drawPixel(x, y, (c << 24) | (c << 16) | (c << 8) | 0xFF);
			}
			tx.bitmap(tx.bitmap);
		}
		return tx;
	}

	//one frame of a sprite, standing upright and facing the eyes, mirrored to look the way it is heading
	void picture( SmartTexture tx, RectF f, float x, float y, float z, float cos, float sin ){
		float dx = x - eyeX, dz = z - eyeY, len = Math.max(0.001f, (float)Math.hypot(dx, dz));
		float rx = -dz/len, rz = dx/len;
		voxels.creature(tx, f, PX, x, y, z, rx, rz, cos*rx + sin*rz < 0);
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

	//the gate of the DM-300 arena: the 2D game paints it over the floor, here it stands as a real grate
	private void gate( Level level ){
		SmartTexture tx = TextureCache.get(Assets.Environment.CAVES_BOSS);
		begin(tx);
		Rect g = CavesBossLevel.gate;
		int w = level.width(), cols = tx.width/16;
		for (int x = g.left; x < g.right; x++){
			int c = x + g.top*w;
			if (!known(level, c)) continue;
			light(level, c, x, g.top);
			int i = x - g.left;
			if (!level.solid[c]){
				//broken: the stumps of the bars lie on the floor
				tile(32 + i);
				quad(x, 0.004f, g.top,  x+1, 0.004f, g.top,  x+1, 0.004f, g.top+1,  x, 0.004f, g.top+1,  u0, v0, u1, v1, 1f, 1f);
				continue;
			}
			//every light pixel of its picture is iron, the dark ones are the gaps between the bars
			int index = 40 + i, left = index % cols * 16, top = index / cols * 16;
			for (int py = 0; py < 16; py++){
				int from = -1;
				for (int px = 0; px <= 16; px++){
					boolean iron = false;
					if (px < 16){
						int p = tx.getPixel(left + px, top + py);
						iron = (((p >> 16) & 0xFF)*3 + ((p >> 8) & 0xFF)*6 + (p & 0xFF)) / 10 > 70;
					}
					if (iron && from < 0) from = px;
					if (!iron && from >= 0){
						bar(x + from/16f, x + px/16f, (15 - py)/16f, (16 - py)/16f, g.top + 0.5f,
								(left + from + 0.02f)/tx.width, (left + px - 0.02f)/tx.width,
								(top + py + 0.02f)/tx.height, (top + py + 0.98f)/tx.height);
						from = -1;
					}
				}
			}
		}
		end();
	}

	private void bar( float l, float rt, float low, float high, float z, float ua, float ub, float va, float vb ){
		float a = z - 0.07f, b = z + 0.07f;
		wallQuad(l, a, rt, a, low, high, ua, ub, vb, va, 0.95f, 1.1f);
		wallQuad(l, b, rt, b, low, high, ua, ub, vb, va, 0.95f, 1.1f);
		wallQuad(l, a, l, b, low, high, ua, ua, vb, va, 0.6f, 0.7f);
		wallQuad(rt, a, rt, b, low, high, ub, ub, vb, va, 0.6f, 0.7f);
		quad(l, high, a,  rt, high, a,  rt, high, b,  l, high, b,  ua, va, ub, vb, 1.2f, 1.2f);
	}

	//the electricity of the arena: sparks run over water and wires towards what has to be attacked
	private void sparks( Level level, Blob b, int x0, int x1, int y0, int y1 ){
		Mob goal = null;
		for (Mob m : level.mobs){
			if (m instanceof Pylon && m.alignment != Char.Alignment.NEUTRAL){ goal = m; break; }
			if (m instanceof DM300) goal = m;
		}
		if (goal == null) return;
		int w = level.width();
		light = 1f;
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w;
			if (c >= b.cur.length || b.cur[c] <= 0 || !level.heroFOV[c]) continue;
			float dx = goal.pos % w - x, dz = goal.pos / w - y;
			float len = (float)Math.sqrt(dx*dx + dz*dz);
			if (len < 0.5f) continue;
			dx /= len; dz /= len;
			for (int i = 0; i < 2; i++){
				int h = (c*31 + i*17) * 0x9E3779B1;
				float side = ((h >>> 8 & 255)/255f - 0.5f) * 0.8f;
				float p = (time*1.1f + (h >>> 16 & 255)/255f) % 1f;
				float along = p*1.3f - 0.5f;
				float sx = x + 0.5f - dz*side + dx*along, sz = y + 0.5f + dx*side + dz*along;
				float sy = 0.05f + 0.3f*(float)Math.sin(p*Math.PI);
				//a bright head with a fading tail behind it shows which way it flies
				for (int t = 0; t < 4; t++){
					tr = 1f - 0.2f*t; tg = 1f - 0.1f*t; tb = 1f;
					cube(sx - dx*0.07f*t, sy, sz - dz*0.07f*t, 0.06f - 0.012f*t);
				}
			}
		}
		tr = tg = tb = 1f;
	}

	//the pictures a boss arena paints over its floor: wires, carpets, seals and the like
	private void arena( Level level ){
		int w = level.width();
		for (int pass = 0; pass < 2; pass++){
			for (CustomTilemap t : pass == 0 ? level.customTerrain : level.customTiles){
				SmartTexture tx = t.sheet();
				begin(tx);
				for (int ty = 0; ty < t.tileH; ty++) for (int tx0 = 0; tx0 < t.tileW; tx0++){
					int x = t.tileX + tx0, y = t.tileY + ty, c = x + y*w;
					//the summoning squares of the dwarf king look like the floor around them
					boolean plate = level instanceof CityBossLevel && c >= 0 && c < level.length() && level.map[c] == Terrain.PEDESTAL;
					int index = t.tileAt(plate && tx0 > 0 ? tx0 - 1 : tx0, ty);
					if (index < 0 || c < 0 || c >= level.length() || !known(level, c)) continue;
					if (level.map[c] == Terrain.CHASM || level.map[c] == Terrain.EXIT) continue;
					if (level instanceof CavesBossLevel && CavesBossLevel.gate.inside(level.cellToPoint(c))) continue;
					light(level, c, x, y);
					tile(index);
					float h = 0.002f + 0.001f*pass;
					if (!wall(level, x, y)){
						quad(x, h, y,  x+1, h, y,  x+1, h, y+1,  x, h, y+1,  u0, v0, u1, v1, 1f, 1f);
					} else if (!wall(level, x, y+1)){
						//what is painted on a wall hangs on its face
						quadV(x, y + 1.01f, x+1, y + 1.01f, 0, 1, 1f);
					}
				}
				end();
			}
		}
	}

	//everything the 2D game shows as particles, lightning, beams and red warnings
	private void effects( Level level ){
		SmartTexture white = TextureCache.createSolid(0xFFFFFFFF);
		begin(white);
		light = 1f;
		synchronized (TargetedCell.cells){
			for (TargetedCell t : TargetedCell.cells.valueList()){
				if (!t.alive || t.parent == null || !level.heroFOV[t.pos]) continue;
				float x = t.pos % level.width(), z = t.pos / level.width();
				float in = 0.06f + 0.06f*(float)Math.abs(Math.sin(time*6f)), h = 0.012f;
				tr = 1f; tg = 0.15f; tb = 0.1f;
				for (int side = 0; side < 4; side++){
					float ax = x + in, az = z + in, bx = x + 1 - in, bz = z + 1 - in, th = 0.08f;
					if (side == 0) bz = az + th;
					else if (side == 1) az = bz - th;
					else if (side == 2) bx = ax + th;
					else ax = bx - th;
					quad(ax, h, az,  bx, h, az,  bx, h, bz,  ax, h, bz,  0, 0, 1, 1, 1f, 1f);
				}
				cube(x + 0.5f, 0.01f, z + 0.5f, 0.12f);
			}
		}
		pictures.clear();
		for (Group g : GameScene.effectGroups()) walk(level, g, 0);
		tr = tg = tb = 1f;
		end();
		//particles that are pictures of their own, drawn sheet by sheet
		SmartTexture bound = null;
		for (Bit b : pictures){
			if (b.texture != bound){
				if (bound != null) end();
				begin(bound = b.texture);
			}
			u0 = b.frame.left; v0 = b.frame.top; u1 = b.frame.right; v1 = b.frame.bottom;
			quadV(b.x + b.hw*lookY, b.z - b.hw*lookX, b.x - b.hw*lookY, b.z + b.hw*lookX,
					b.y - b.hh, b.y + b.hh, 1.1f);
		}
		if (bound != null) end();
	}

	private static class Bit { SmartTexture texture; RectF frame; float x, y, z, hw, hh; }
	private final ArrayList<Bit> pictures = new ArrayList<>();

	private void walk( Level level, Group g, int depth ){
		if (g == null || depth > 3) return;
		for (int i = 0; i < g.length; i++){
			Gizmo m = g.member(i);
			if (m == null || !m.exists || !m.visible) continue;
			if (m instanceof Emitter){
				//gas and fire have their own clouds, see blobs()
				if (!(m instanceof BlobEmitter)) particles((Emitter)m);
			} else if (m instanceof Lightning){
				for (Lightning.Arc a : ((Lightning)m).arcs()) bolt(a.from().x/16f, a.from().y/16f, a.to().x/16f, a.to().y/16f);
			} else if (m instanceof Beam){
				Beam b = (Beam)m;
				float sx = (b.x + b.origin.x)/16f, sz = (b.y + b.origin.y)/16f;
				float len = b.width*b.scale.x/16f, a = (float)Math.toRadians(b.angle);
				int n = (int)(len*14);
				tr = 1f; tg = 0.5f; tb = 0.9f;
				float thick = 0.09f*Math.max(0.2f, b.scale.y);
				for (int k = 0; k <= n; k++){
					float f = k/14f;
					cube(sx + (float)Math.cos(a)*f, 0.5f, sz + (float)Math.sin(a)*f, thick);
				}
			} else if (m instanceof Group){
				walk(level, (Group)m, depth+1);
			}
		}
	}

	//particles of the flat picture: where they are above their source becomes their height here
	private void particles( Emitter e ){
		Visual on = e.target();
		float left = on != null ? on.x : e.x, top = on != null ? on.y : e.y;
		float width = on != null ? on.width() : e.width, height = on != null ? on.height() : e.height;
		float bx = (left + width/2f)/16f, bz = (top + height - 8f)/16f;
		int cx = (int)Math.floor(bx), cz = (int)Math.floor(bz), w = Dungeon.level.width();
		if (cx < 0 || cz < 0 || cx >= w || cz >= Dungeon.level.height() || !Dungeon.level.heroFOV[cx + cz*w]) return;
		for (int i = 0; i < e.length; i++){
			Gizmo m = e.member(i);
			if (!(m instanceof Image) || !m.exists || !m.visible) continue;
			Image p = (Image)m;
			if (p.am + p.aa < 0.2f) continue;
			float x = (p.x + p.width()/2f)/16f, y = (top + height - (p.y + p.height()/2f))/16f;
			//no depth in the 2D picture, so each particle keeps a place of its own
			int h = System.identityHashCode(p) * 0x9E3779B1;
			float z = bz + ((h >>> 8 & 255)/255f - 0.5f)*0.45f;
			y = Math.max(0.03f, Math.min(0.98f, y));
			//a puff right in front of the eyes would hide the whole fight
			if ((x - eyeX)*(x - eyeX) + (z - eyeY)*(z - eyeY) < 0.5f) continue;
			if (p instanceof PseudoPixel){
				tr = clamp(p.rm + p.ra); tg = clamp(p.gm + p.ga); tb = clamp(p.bm + p.ba);
				cube(x, y, z, Math.max(0.025f, Math.min(0.08f, p.width()/16f)));
			} else if (p.texture != null && pictures.size() < 600){
				Bit b = new Bit();
				b.texture = p.texture; b.frame = p.frame(); b.x = x; b.y = y; b.z = z;
				b.hw = Math.min(0.16f, p.width()/32f); b.hh = Math.min(0.16f, p.height()/32f);
				pictures.add(b);
			}
		}
	}

	private static float clamp( float f ){
		return Math.max(0f, Math.min(1f, f));
	}

	//a crackling line of light at half height
	private void bolt( float ax, float az, float bx, float bz ){
		float px = ax, py = 0.55f, pz = az;
		int flicker = (int)(time*18f);
		for (int i = 1; i <= 6; i++){
			float f = i/6f, jitter = i == 6 ? 0f : 0.15f;
			int h = (flicker*131 + (int)(ax*64 + bx*8) + i) * 0x9E3779B1;
			float nx = ax + (bx - ax)*f + ((h >>> 8 & 255)/255f - 0.5f)*jitter*2;
			float ny = 0.55f + ((h >>> 16 & 255)/255f - 0.5f)*jitter*2;
			float nz = az + (bz - az)*f + ((h >>> 24 & 255)/255f - 0.5f)*jitter*2;
			for (int k = 0; k < 7; k++){
				float t = k/7f;
				tr = k % 2 == 0 ? 1f : 0.55f; tg = k % 2 == 0 ? 1f : 0.8f; tb = 1f;
				cube(px + (nx - px)*t, py + (ny - py)*t, pz + (nz - pz)*t, 0.035f);
			}
			px = nx; py = ny; pz = nz;
		}
	}

	//an active pylon crackles: lightning to the squares it shocks and sparks flying off it
	private void pylons( Level level ){
		int w = level.width();
		begin(TextureCache.createSolid(0xFFFFFFFF));
		light = 1f;
		for (Mob m : level.mobs){
			if (!(m instanceof Pylon) || m.alignment == Char.Alignment.NEUTRAL || !level.heroFOV[m.pos]) continue;
			float x = m.pos % w + 0.5f, z = m.pos / w + 0.5f;
			int flicker = (int)(time*14f);
			for (int cell : ((Pylon)m).shocked()){
				float tx = cell % w + 0.5f, tz = cell / w + 0.5f;
				float px = x, py = 0.95f, pz = z;
				for (int i = 1; i <= 6; i++){
					float f = i/6f, jitter = i == 6 ? 0f : 0.16f;
					int h = (flicker*131 + cell*17 + i) * 0x9E3779B1;
					float nx = x + (tx - x)*f + ((h >>> 8 & 255)/255f - 0.5f)*jitter*2;
					float ny = 0.95f - 0.9f*f + ((h >>> 16 & 255)/255f - 0.5f)*jitter*2;
					float nz = z + (tz - z)*f + ((h >>> 24 & 255)/255f - 0.5f)*jitter*2;
					for (int k = 0; k < 7; k++){
						float t = k/7f;
						tr = k % 2 == 0 ? 1f : 0.55f; tg = k % 2 == 0 ? 1f : 0.8f; tb = 1f;
						cube(px + (nx - px)*t, py + (ny - py)*t, pz + (nz - pz)*t, 0.06f);
					}
					px = nx; py = ny; pz = nz;
				}
			}
			for (int i = 0; i < 60; i++){
				float p = (time*1.8f + i*0.137f) % 1f;
				float a = i*2.4f + (int)(time*1.8f + i*0.137f)*1.7f;
				float out = 0.2f + p*0.55f;
				tr = 1f; tg = 1f; tb = 0.5f + 0.5f*(i % 2);
				cube(x + out*(float)Math.cos(a), 0.15f + (i % 7)*0.14f + 0.25f*p - 0.4f*p*p, z + out*(float)Math.sin(a), 0.075f*(1f - p*0.7f));
			}
		}
		tr = tg = tb = 1f;
		end();
	}

	//fire, gas and the like: small drifting cubes
	private void blobs( Level level, int x0, int x1, int y0, int y1 ){
		begin(TextureCache.createSolid(0xFFFFFFFF));
		for (Blob b : level.blobs.values().toArray(new Blob[0])){
			if (b == null || b.volume <= 0 || b.cur == null) continue;
			String n = b.getClass().getSimpleName();
			if (b instanceof CavesBossLevel.PylonEnergy){
				sparks(level, b, x0, x1, y0, y1);
				continue;
			}
			boolean fire = n.contains("Fire") || n.contains("Inferno");
			if (fire)                                                 { tr = 1f;   tg = 0.5f; tb = 0.1f; }
			else if (n.contains("Toxic"))                             { tr = 0.3f; tg = 0.9f; tb = 0.3f; }
			else if (n.contains("Corrosive"))                         { tr = 0.9f; tg = 0.6f; tb = 0.2f; }
			else if (n.contains("Paralytic"))                         { tr = 0.95f; tg = 0.95f; tb = 0.3f; }
			else if (n.contains("Confusion"))                         { tr = 0.8f; tg = 0.3f; tb = 0.9f; }
			else if (n.contains("Freez") || n.contains("Blizzard"))   { tr = 0.6f; tg = 0.9f; tb = 1f; }
			else if (n.contains("Electric") || n.contains("Storm") || n.contains("Shocker"))   { tr = 0.7f; tg = 0.8f; tb = 1f; }
			else if (n.contains("GooWarn"))                           { tr = 0.25f; tg = 0.25f; tb = 0.25f; }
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

	//---- the small map: the floor seen from above, with the tiles and sprites of the 2D game ----

	private static final int MAP_CELLS = 17;  //squares shown across the small map
	private static boolean bigMap;            //the whole floor, opened by a click on the small map
	private static int marked = -1;           //a square chosen on the map: only the way there is shown

	//where the shown way leads, or -1
	private static int wayTo( Level level ){
		HeroAction action = Dungeon.hero.curAction;
		if (auto && action != null && action.dst >= 0 && action.dst < level.length()) return action.dst;
		if (marked == Dungeon.hero.pos || marked >= level.length()) marked = -1;
		return marked;
	}

	//left, bottom (as OpenGL counts) and side length of the map, in pixels
	private static int[] mapRect(){
		int shortSide = Math.min(Game.width, Game.height);
		if (bigMap){
			int size = Math.round(shortSide * 0.72f);
			return new int[]{(Game.width - size)/2, Game.height - size - Math.round(Game.height * 0.08f), size};
		}
		int size = Math.round(shortSide * 0.3f);
		int margin = Math.max(4, size / 24);
		//on the right, under the buttons of the top corner
		return new int[]{Game.width - size - margin, Game.height - size - Math.round(Game.height * 0.13f), size};
	}

	//centre and number of squares across of what the map shows
	private float[] mapView( Level level ){
		if (!bigMap) return new float[]{eyeX, eyeY, MAP_CELLS};
		//the large map is fitted to what has been explored
		int w = level.width(), x0 = w, x1 = 0, y0 = level.height(), y1 = 0;
		for (int c = 0; c < level.length(); c++){
			if (!known(level, c)) continue;
			x0 = Math.min(x0, c % w); x1 = Math.max(x1, c % w);
			y0 = Math.min(y0, c / w); y1 = Math.max(y1, c / w);
		}
		return new float[]{(x0 + x1 + 1)/2f, (y0 + y1 + 1)/2f, Math.max(MAP_CELLS, Math.max(x1 - x0, y1 - y0) + 3)};
	}

	static int marked(){
		return marked;
	}

	static float[] mapPoint( int c ){
		int[] box = mapRect();
		float[] view = inst.mapView(Dungeon.level);
		int w = Dungeon.level.width();
		return new float[]{box[0] + (c % w + 0.5f - view[0] + view[2]/2) / view[2] * box[2],
				Game.height - box[1] - box[2] + (c / w + 0.5f - view[1] + view[2]/2) / view[2] * box[2]};
	}

	static boolean mapOpen(){
		return bigMap;
	}

	static void toggleMap(){
		bigMap = !bigMap;
	}

	//A click on the map never walks: it opens the map or marks a square. False: the click was not for the map.
	static boolean mapClick( float screenX, float screenY ){
		Level level = Dungeon.level;
		if (inst == null || level == null) return false;
		int[] box = mapRect();
		float px = screenX - box[0], py = screenY - (Game.height - box[1] - box[2]);
		boolean inside = px >= 0 && py >= 0 && px < box[2] && py < box[2];
		if (!bigMap){
			if (inside) bigMap = true;
			return inside;
		}
		if (!inside){
			bigMap = false;
			return true;
		}
		float[] view = inst.mapView(level);
		int x = (int)Math.floor(view[0] - view[2]/2 + px / box[2] * view[2]);
		int y = (int)Math.floor(view[1] - view[2]/2 + py / box[2] * view[2]);
		if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) return true;
		int c = x + y*level.width();
		//unexplored squares and walls are ignored; a second click on the mark removes it
		if (known(level, c) && (!level.solid[c] || level.passable[c])) marked = marked == c ? -1 : c;
		return true;
	}

	private void minimap( Level level ){
		int[] box = mapRect();
		int left = box[0], bottom = box[1], size = box[2];
		Gdx.gl.glViewport(left, bottom, size, size);
		Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
		Gdx.gl.glScissor(left, bottom, size, size);
		Gdx.gl.glClearColor(0, 0, 0, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

		int w = level.width();
		float[] view = mapView(level);
		float cx = view[0], cy = view[1], n = view[2], half = n / 2f;
		//north is up
		Matrix4 flat = new Matrix4().setToOrtho(cx - half, cx + half, cy + half, cy - half, -1, 1);
		Matrix4 keep = proj;
		proj = flat;
		int x0 = Math.max(0, (int)(cx - half)), x1 = Math.min(w - 1, (int)(cx + half));
		int y0 = Math.max(0, (int)(cy - half)), y1 = Math.min(level.height() - 1, (int)(cy + half));

		begin(TextureCache.get(level.waterTex()));
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w;
			if (!known(level, c) || !level.water[c]) continue;
			light = level.heroFOV[c] ? 1f : 0.45f;
			flatQuad(x, y, 1, 1, 0, 0, 0.5f, 0.5f);
		}
		end();

		begin(TextureCache.get(level.tilesTex()));
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++){
			int c = x + y*w, t = level.map[c];
			if (!known(level, c)) continue;
			light = level.heroFOV[c] ? 1f : 0.45f;
			int v = DungeonTileSheet.directVisuals.get(t, -1);
			if (v == -1) v = DungeonTileSheet.directFlatVisuals.get(t, -1);
			if (DungeonTileSheet.wallStitcheable(t)) v = DungeonTileSheet.directFlatVisuals.get(t, DungeonTileSheet.FLAT_WALL);
			if (v == -1){
				if (level.water[c] || level.pit[c]) continue;
				v = DungeonTileSheet.FLOOR;
			}
			tile(DungeonTileSheet.getVisualWithAlts(v, c));
			flatQuad(x, y, 1, 1, u0, v0, u1, v1);
		}
		end();

		//the shortest way to the chosen square
		light = 1f;
		int to = wayTo(level);
		if (to != -1){
			begin(TextureCache.createSolid(0xFFFFFFFF));
			tr = 1f; tg = 0.85f; tb = 0.2f;
			for (int c : way(level, Dungeon.hero.pos, to)){
				float a = c == to ? 0.1f : 0.32f;
				flatQuad(c % w + a, c / w + a, 1 - 2*a, 1 - 2*a, 0, 0, 1, 1);
			}
			tr = tg = tb = 1f;
			end();
		}

		for (Heap h : level.heaps.valueList()){
			if (h.seen && h.sprite != null && known(level, h.pos)) flatSprite(h.sprite, h.sprite.frame(), h.pos % w + 0.5f, h.pos / w + 0.5f);
		}
		for (Mob m : level.mobs.toArray(new Mob[0])){
			if (m.sprite == null || !m.sprite.visible || !level.heroFOV[m.pos]) continue;
			Vis v = vis(m);
			flatSprite(m.sprite, m.sprite.pose(v.moving, time), v.x, v.z);
		}
		CharSprite me = Dungeon.hero.sprite;
		if (me != null) flatSprite(me, me.pose(stepT < 1f, time), eyeX, eyeY);

		//which way the view points
		begin(TextureCache.createSolid(0xFFFFFFFF));
		tr = 1f; tg = 0.85f; tb = 0.2f;
		float fx = (float)Math.sin(yaw), fy = -(float)Math.cos(yaw);
		float ax = eyeX + fx*1.5f, ay = eyeY + fy*1.5f, bx = eyeX + fx*0.75f, by = eyeY + fy*0.75f;
		vertex(ax, ay, 0, 0, 0, 1f);
		vertex(bx - fy*0.3f, by + fx*0.3f, 0, 1, 0, 1f);
		vertex(bx + fy*0.3f, by - fx*0.3f, 0, 0, 1, 1f);
		//frame
		tr = tg = tb = 0.55f;
		float e = n * 2f / size, l = cx - half, t = cy - half;
		flatQuad(l, t, n, e, 0, 0, 1, 1);
		flatQuad(l, t + n - e, n, e, 0, 0, 1, 1);
		flatQuad(l, t, e, n, 0, 0, 1, 1);
		flatQuad(l + n - e, t, e, n, 0, 0, 1, 1);
		tr = tg = tb = 1f;
		end();

		proj = keep;
		Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
		Gdx.gl.glViewport(0, 0, Game.width, Game.height);
	}

	//a sprite standing on a point of the map, at the size it has in the 2D game
	private void flatSprite( Image img, RectF f, float x, float y ){
		if (img.texture == null || f == null) return;
		float fw = Math.abs(f.width())*img.texture.width/16f, fh = Math.abs(f.height())*img.texture.height/16f;
		begin(img.texture);
		float ua = img.flipHorizontal ? f.right : f.left, ub = img.flipHorizontal ? f.left : f.right;
		flatQuad(x - fw/2, y + 0.5f - fh, fw, fh, ua, f.top, ub, f.bottom);
		end();
	}

	private void flatQuad( float x, float y, float w, float h, float ua, float va, float ub, float vb ){
		vertex(x, y, 0, ua, va, 1f); vertex(x+w, y, 0, ub, va, 1f); vertex(x+w, y+h, 0, ub, vb, 1f);
		vertex(x, y, 0, ua, va, 1f); vertex(x+w, y+h, 0, ub, vb, 1f); vertex(x, y+h, 0, ua, vb, 1f);
	}

	private RenderedTextBlock fps;
	private ColorBlock crossH, crossV;
	private float fpsAge;

	private RenderedTextBlock mapHint;
	private String mapHintText;

	private RenderedTextBlock testHint;
	private final FirstPersonFoe foeBar = new FirstPersonFoe();

	private void overlay(){
		Camera ui = PixelScene.uiCamera;
		if (ui == null) return;

		if (Cursor.isCursorCaptured()){
			if (crossH == null){
				crossH = new ColorBlock(7, 1, 0xFFFFFFFF);
				crossV = new ColorBlock(1, 7, 0xFFFFFFFF);
				crossH.camera = crossV.camera = ui;
			}
			int color = crosshairColor(pick(Game.width/2f, Game.height/2f, aiming));
			crossH.hardlight(color);
			crossV.hardlight(color);
			crossH.x = ui.width/2f - 3; crossH.y = ui.height/2f;
			crossV.x = ui.width/2f;     crossV.y = ui.height/2f - 3;
			crossH.draw();
			crossV.draw();
		}

		//which key opens the map, under the small map
		int key = KeyBindings.getFirstKeyForAction(SPDAction.MAP, false);
		if (key != 0){
			if (mapHint == null){
				mapHint = PixelScene.renderTextBlock(7);
				mapHint.hardlight(0xCCCCCC);
				mapHint.camera = ui;
			}
			String name = "[" + KeyBindings.getKeyName(key) + "]";
			if (!name.equals(mapHintText)) mapHint.text(mapHintText = name);
			int[] box = mapRect();
			PointF under = ui.screenToCamera(box[0] + box[2]/2, Game.height - box[1]);
			mapHint.setPos(under.x - mapHint.width()/2f, under.y + 1);
			mapHint.draw();
		}

		//frames per second, at the top of the screen
		fpsAge += Game.elapsed;
		if (fps == null){
			fps = PixelScene.renderTextBlock(7);
			fps.hardlight(0xFFFF66);
			fps.camera = ui;
			fpsAge = 1f;
		}
		if (fpsAge >= 0.5f){
			fpsAge = 0;
			fps.text("FPS: " + Gdx.graphics.getFramesPerSecond());
		}
		fps.setPos((ui.width - fps.width())/2f, 2);
		fps.draw();

		foeBar.draw(ui);

		if (Dungeon.testMode){
			if (testHint == null){
				testHint = PixelScene.renderTextBlock(7);
				testHint.hardlight(0x88FF88);
				testHint.camera = ui;
				testHint.text("TRYB TESTOWY  [T]");
			}
			testHint.setPos((ui.width - testHint.width())/2f, ui.height*0.74f);
			testHint.draw();
		}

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

	private void heap( Level level, Heap h ){
		int w = level.width(), pos = h.pos;
		float x = pos % w + 0.5f, z = pos / w + 0.5f;
		if (h.type == Heap.Type.HEAP || h.type == Heap.Type.FOR_SALE){
			loose(h.sprite, h.peek(), x, 0, z, pos);
			return;
		}
		//the front looks at an open neighbouring square
		float[] front = facing(level, pos);
		if (h.type == Heap.Type.TOMB || h.type == Heap.Type.SKELETON || h.type == Heap.Type.REMAINS){
			remainsModel(h.sprite, h.type, x, z, front[0], front[1]);
		} else {
			chestModel(h.sprite, x, z, front[0], front[1]);
		}
	}

	//an item on the floor. It lies still, turned in a way of its own.
	void loose( Image img, Item it, float x, float y, float z, int seed ){
		float a = seed*2.4f;
		if (it instanceof Gold){
			voxels.coins(img.texture, img.frame(), PX*0.65f, x, y, z, (float)Math.cos(a), (float)Math.sin(a));
			return;
		}
		if (it instanceof HornOfPlenty){
			voxels.horn(img.texture, img.frame(), PX*0.65f, x, y, z, (float)Math.cos(a), (float)Math.sin(a));
			return;
		}
		//things that look alike get the same shape
		FirstPersonVoxels.Kind kind = FirstPersonVoxels.Kind.ROUND;
		FirstPersonVoxels.Cut cut = FirstPersonVoxels.Cut.NONE;
		float depth = 0.7f;
		int fine = 1;
		if (it instanceof Scroll)                               { kind = FirstPersonVoxels.Kind.PAPER; fine = 2; }
		else if (it instanceof Potion)                          { depth = 1f; fine = 2; }
		else if (it instanceof Runestone)                       { kind = FirstPersonVoxels.Kind.HALF; depth = 7; }
		else if (it instanceof Amulet || it instanceof Ankh)    { kind = FirstPersonVoxels.Kind.FLAT; depth = 2; }
		else if (it.getClass() == Food.class || it instanceof SmallRation){ kind = FirstPersonVoxels.Kind.FLAT; depth = 4; }
		else if (it instanceof Dewdrop)                         { cut = FirstPersonVoxels.Cut.DROP; depth = 1f; fine = 2; }
		else if (it instanceof ClothArmor)                      { kind = FirstPersonVoxels.Kind.OPEN; depth = 6; }
		else if (it instanceof RoundShield || it instanceof Greatshield){ kind = FirstPersonVoxels.Kind.FLAT; depth = 2; }
		else if (it instanceof WarHammer || it instanceof Mace || it instanceof HandAxe || it instanceof BattleAxe
				|| it instanceof Greataxe)                      { kind = FirstPersonVoxels.Kind.HEAD; depth = 6; }
		else if (it instanceof Weapon && !upright(it.image()) && !(it instanceof ThrowingStone)){ kind = FirstPersonVoxels.Kind.FLAT; depth = 1; }
		else if (it instanceof Key)                             { kind = FirstPersonVoxels.Kind.FLAT; depth = 1; }
		else if (it instanceof Ring || it instanceof Artifact)  { kind = FirstPersonVoxels.Kind.FLAT; depth = 2; }
		else if (it instanceof Guidebook)                       { kind = FirstPersonVoxels.Kind.BOX; depth = 4; }
		else if (it instanceof Armor)                           depth = 0.45f;
		else if (it instanceof Bomb)                            depth = 1f;
		voxels.draw(img.texture, img.frame(), kind, depth, FirstPersonVoxels.ALL, cut, fine, PX*0.65f, x, y, z, (float)Math.cos(a), (float)Math.sin(a));
	}

	//a chest model of the mimic's own frames, so it keeps their details, like the shorter lock
	private void mimic( Level level, Mimic m, Vis v ){
		if (m.sprite.texture == null) return;
		float x = v.x, z = v.z, cos, sin;
		float[] front;
		if (m.alignment == Char.Alignment.NEUTRAL){
			front = facing(level, m.pos);
		} else {
			//awake, it turns its lid and teeth to the hero
			float dx = eyeX - x, dz = eyeY - z, len = Math.max(0.001f, (float)Math.hypot(dx, dz));
			front = new float[]{dz/len, -dx/len};
		}
		if (v.hurt > 0) { tg = 0.4f; tb = 0.4f; }
		voxels.draw(m.sprite.texture, m.sprite.pose(v.moving, time), FirstPersonVoxels.Kind.CHEST, 10, FirstPersonVoxels.ALL,
				PX*0.68f, x, 0, z, front[0], front[1]);
		tr = tg = tb = 1f;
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
	private static final int[] FLOORS = {DungeonTileSheet.FLOOR, DungeonTileSheet.FLOOR_DECO, DungeonTileSheet.GRASS, DungeonTileSheet.FLOOR_ALT_1, DungeonTileSheet.FLOOR_ALT_2,
			DungeonTileSheet.FLOOR_SP, DungeonTileSheet.FLOOR_SP_ALT};
	static boolean floorPixel( SmartTexture tx, int x, int y, int p ){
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

	//for FirstPersonArt: where creature pictures turn to
	void studioEye( float x, float z ){
		eyeX = x;
		eyeY = z;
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
		//disposing leaves no index buffer bound, but the 2D renderer binds its own only once:
		// without this the next screen (main menu) crashes
		Script.unuse();
		Texture.clear();
		Quad.bindIndices();
	}




}
