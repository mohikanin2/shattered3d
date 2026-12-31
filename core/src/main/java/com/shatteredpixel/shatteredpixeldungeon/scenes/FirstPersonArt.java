/*
 * Pictures of creatures, items and things for reviewing the graphics (GPL-3.0-or-later).
 * Does nothing unless started with SPD_FP_ART=<folder>: two views of a staged room, then one PNG per subject.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

import java.util.ArrayList;

class FirstPersonArt {

	static final String DIR = System.getenv("SPD_FP_ART");
	private static final String ROOT = "com.shatteredpixel.shatteredpixeldungeon.";
	private static final int SIZE = 400;

	private interface Drawing { void draw( FirstPersonView view ); }
	private static class Subject { String name; float height; boolean front; Drawing drawing;
		//the picture the model was made from, to compare its front with
		SmartTexture tx; RectF frame; int floor; float px; }

	private static final ArrayList<Subject> SUBJECTS = new ArrayList<>();
	private static int frames, next;

	static void frame( FirstPersonView view ) throws Exception {
		frames++;
		if (frames == 60) stageRoom();
		if (frames == 150) { look(0); FirstPersonView.look(0, -60); }
		if (frames == 180) save("scene-1", 0, 0, Game.width, Game.height);
		if (frames == 181) { look(1); }
		if (frames == 210) save("scene-2", 0, 0, Game.width, Game.height);
		if (frames == 211) list();
		if (frames > 212){
			if (next < SUBJECTS.size()) picture(view, SUBJECTS.get(next++));
			else if (next++ == SUBJECTS.size()) { System.out.println("FPART end"); Game.switchScene(TitleScene.class); }
		}
	}

	private static int[] spots;

	//chests, a grave and some creatures around the hero, in the two directions with the most room
	private static void stageRoom() throws Exception {
		Level l = Dungeon.level;
		int w = l.width(), pos = Dungeon.hero.pos;
		for (Mob m : l.mobs.toArray(new Mob[0])) { if (m.sprite != null) m.sprite.killAndErase(); m.destroy(); }
		ArrayList<Integer> free = new ArrayList<>();
		for (int c = 0; c < l.length(); c++){
			if (l.heroFOV[c] && l.passable[c] && !l.solid[c] && Actor.findChar(c) == null && l.heaps.get(c) == null
					&& l.getTransition(c) == null && l.distance(c, pos) >= 2 && l.distance(c, pos) <= 4) free.add(c);
		}
		java.util.Collections.shuffle(free, new java.util.Random(3));
		Heap.Type[] types = {Heap.Type.CHEST, Heap.Type.LOCKED_CHEST, Heap.Type.CRYSTAL_CHEST, Heap.Type.TOMB, Heap.Type.SKELETON, Heap.Type.HEAP, Heap.Type.HEAP, Heap.Type.HEAP};
		String[] loot = {"Gold", "Gold", "Gold", "Gold", "Gold", "Gold", "potions.PotionOfHealing", "scrolls.ScrollOfIdentify"};
		String[] mobs = {"Wraith", "npcs.Ghost", "Rat", "Mimic", "Gnoll"};
		int i = 0;
		for (int t = 0; t < types.length && i < free.size(); t++, i++){
			Item it = (Item)Class.forName(ROOT + "items." + loot[t]).getDeclaredConstructor().newInstance();
			Heap h = l.drop(it, free.get(i));
			h.type = types[t];
			h.sprite.view(h).place(h.pos);
		}
		for (int m = 0; m < mobs.length && i < free.size(); m++, i++){
			Mob mob = (Mob)Class.forName(ROOT + "actors.mobs." + mobs[m]).getDeclaredConstructor().newInstance();
			mob.pos = free.get(i);
			mob.state = mob.PASSIVE;
			GameScene.add(mob);
		}
		Dungeon.observe();
		spots = new int[]{free.get(0), free.get(Math.min(free.size() - 1, 9))};
	}

	private static void look( int which ){
		int w = Dungeon.level.width();
		FirstPersonView.aimAt(spots[which] % w + 0.5f, spots[which] / w + 0.5f);
	}

	private static Added add( String name, float height, boolean front, Drawing d ){
		Subject s = new Subject();
		s.name = name; s.height = height; s.front = front; s.drawing = d;
		SUBJECTS.add(s);
		return (img, px) -> { s.tx = img.texture; s.frame = img.frame(); s.px = px; };
	}

	private interface Added { void of( Image img, float px ); }

	private static void furniture( String name, String sheet, int tile, int terrain, int region ){
		SmartTexture tx = TextureCache.get(sheet);
		add(name, 1.2f, false, v -> v.tileModel(tx, tile, terrain, region, 0, 0, 1, 0));
		Subject s = SUBJECTS.get(SUBJECTS.size() - 1);
		s.tx = tx;
		s.frame = tx.uvRectBySize(tile % 16 * 16, tile / 16 * 16, 16, 16);
		s.floor = region == 1 ? FirstPersonVoxels.THROUGH : FirstPersonVoxels.AROUND;
		s.px = 1.3f/16f*0.95f;
	}

	private static void list(){
		String[] mobs = ("Rat Albino Gnoll Crab Snake Swarm Slime Goo Skeleton Thief Guard Necromancer DM100 Bat Brute Shaman$RedShaman "
				+ "Spinner DM200 Ghoul Elemental$FireElemental Warlock Monk Golem Succubus Eye Scorpio RipperDemon DemonSpawner "
				+ "Wraith Bee Statue Tengu DM300 DwarfKing FetidRat GnollTrickster GreatCrab "
				+ "npcs.Ghost npcs.Wandmaker npcs.Blacksmith npcs.Imp npcs.Shopkeeper npcs.RatKing npcs.Sheep").split(" ");
		for (String n : mobs){
			try {
				Mob m = (Mob)Class.forName(ROOT + "actors.mobs." + n).getDeclaredConstructor().newInstance();
				final CharSprite s = m.sprite();
				add("mob-" + n.replace("npcs.", ""), s.height()*1.3f/16f, true, v -> {
					if (FirstPersonView.ghostly(s)){
						//a see-through creature needs something behind it to be seen
						Gdx.gl.glClearColor(0.29f, 0.27f, 0.25f, 1);
						Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
						FirstPersonView.Vis vis = new FirstPersonView.Vis();
						v.ghost(s, vis, false);
					} else {
						v.picture(s.texture, s.pose(false, 0), 0, 0, 0, 1, 0);
					}
				});
			} catch (Throwable e) {
				System.out.println("FPART missing " + n + ": " + e);
			}
		}
		final float px = 1.3f/16f;
		int[] chests = {ItemSpriteSheet.CHEST, ItemSpriteSheet.LOCKED_CHEST, ItemSpriteSheet.CRYSTAL_CHEST};
		String[] chestNames = {"chest_WOODEN", "chest_GOLDEN", "chest_CRYSTAL_CHEST"};
		for (int i = 0; i < chests.length; i++){
			final ItemSprite img = new ItemSprite(chests[i]);
			add("obj-" + chestNames[i], 0.95f, false, v -> v.chestModel(img, 0, 0, 1, 0)).of(img, px*0.68f);
		}
		{
			//a mimic in its chest disguise, with its shorter lock
			SmartTexture tx = TextureCache.get(Assets.Sprites.MIMIC);
			RectF f = tx.uvRectBySize(16, 0, 16, 16);
			add("obj-mimic", 0.95f, false, v -> v.mimicModel(tx, f));
		}
		int[] graves = {ItemSpriteSheet.TOMB, ItemSpriteSheet.BONES, ItemSpriteSheet.REMAINS};
		Heap.Type[] types = {Heap.Type.TOMB, Heap.Type.SKELETON, Heap.Type.REMAINS};
		String[] graveNames = {"tomb", "skeleton", "remains"};
		for (int i = 0; i < graves.length; i++){
			final ItemSprite img = new ItemSprite(graves[i]);
			final Heap.Type type = types[i];
			add("obj-" + graveNames[i], type == Heap.Type.TOMB ? 0.95f : 0.6f, false, v -> v.remainsModel(img, type, 0, 0, 1, 0)).of(img, px*0.8f);
		}
		//furniture, from the tiles of each region
		String[] sheets = {Assets.Environment.TILES_SEWERS, Assets.Environment.TILES_PRISON, Assets.Environment.TILES_CAVES,
				Assets.Environment.TILES_CITY, Assets.Environment.TILES_HALLS};
		String[] deco = {"barrel", "cage", "ironbox", "urn", "gravestone"};
		for (int i = 0; i < deco.length; i++){
			furniture("obj-" + deco[i], sheets[i], DungeonTileSheet.FLAT_REGION_DECO, Terrain.REGION_DECO, i);
		}
		furniture("obj-statue", sheets[0], DungeonTileSheet.FLAT_STATUE, Terrain.STATUE, -1);
		furniture("obj-cauldron", sheets[0], DungeonTileSheet.FLAT_ALCHEMY_POT, Terrain.ALCHEMY, -1);
		furniture("obj-barricade", sheets[0], DungeonTileSheet.FLAT_BARRICADE, Terrain.BARRICADE, -1);

		String[] items = ("Gold potions.PotionOfHealing potions.PotionOfStrength potions.PotionOfFrost scrolls.ScrollOfIdentify scrolls.ScrollOfUpgrade "
				+ "weapon.melee.WornShortsword weapon.melee.Dagger weapon.melee.Spear weapon.melee.Longsword weapon.melee.WarHammer weapon.melee.RoundShield "
				+ "weapon.missiles.ThrowingStone weapon.missiles.Javelin armor.ClothArmor armor.PlateArmor "
				+ "wands.WandOfMagicMissile wands.WandOfFireblast rings.RingOfHaste artifacts.HornOfPlenty artifacts.CloakOfShadows "
				+ "food.Food food.MysteryMeat keys.IronKey keys.GoldenKey bombs.Bomb stones.StoneOfBlink Torch Waterskin Ankh Dewdrop Amulet").split(" ");
		for (String n : items){
			try {
				final Item it = (Item)Class.forName(ROOT + "items." + n).getDeclaredConstructor().newInstance();
				final ItemSprite img = new ItemSprite(it.image());
				add("item-" + n.substring(n.lastIndexOf('.') + 1), 0.7f, false, v -> v.loose(img, it, 0, 0, 0, 0)).of(img, 1.3f/16f*0.65f);
			} catch (Throwable e) {
				System.out.println("FPART missing " + n + ": " + e);
			}
		}
	}

	private static void picture( FirstPersonView view, Subject s ) throws Exception {
		float size = Math.max(s.front ? 0.8f : 0.55f, s.height);
		PerspectiveCamera cam = new PerspectiveCamera(30, SIZE, SIZE);
		float dist = size*(s.front ? 2.5f : 3.1f), high = s.front ? 0.05f : 0.55f, turn = s.front ? 0.55f : 0.6f;
		cam.near = 0.05f;
		cam.far = 30f;
		cam.position.set(dist*(float)(Math.sin(turn)*Math.cos(high)), s.height/2 + dist*(float)Math.sin(high), dist*(float)(Math.cos(turn)*Math.cos(high)));
		cam.lookAt(0, s.height/2, 0);
		cam.up.set(0, 1, 0);
		cam.update();

		Gdx.gl.glViewport(0, 0, SIZE, SIZE);
		Gdx.gl.glClearColor(0, 0, 0, 0);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
		Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
		view.studio(cam.combined);
		view.studioEye(0, 10);
		s.drawing.draw(view);
		save(s.name, 0, 0, SIZE, SIZE);
		if (s.tx != null) front(view, s);
		Gdx.gl.glViewport(0, 0, Game.width, Game.height);
	}

	//The model seen straight from the front, one picture pixel = 16 screen pixels. It must be the picture itself.
	private static void front( FirstPersonView view, Subject s ){
		int left = Math.round(s.frame.left*s.tx.width), top = Math.round(s.frame.top*s.tx.height);
		int fw = Math.round(s.frame.width()*s.tx.width), fh = Math.round(s.frame.height()*s.tx.height);
		//chests are wider than their picture
		int[] column = new int[s.name.startsWith("obj-chest") ? FirstPersonVoxels.WIDE.length : fw];
		for (int i = 0; i < column.length; i++) column[i] = column.length == fw ? i : FirstPersonVoxels.WIDE[i];
		boolean[] on = FirstPersonVoxels.shape(s.tx, left, top, fw, fh, s.floor);
		int lowest = 0;
		for (int i = 0; i < on.length; i++) if (on[i]) lowest = i / fw;

		OrthographicCamera cam = new OrthographicCamera(column.length*s.px, (lowest + 1)*s.px);
		cam.position.set(0, (lowest + 1)*s.px/2, 10);
		cam.near = 0.05f;
		cam.far = 30f;
		cam.update();
		int w = column.length*16, h = (lowest + 1)*16;
		Gdx.gl.glViewport(0, 0, w, h);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
		view.studio(cam.combined);
		//fog off: it grows with the distance, and this camera has none
		s.drawing.draw(view);

		Pixmap p = Pixmap.createFromFrameBuffer(0, 0, w, h);
		int wrong = 0, seen = 0;
		for (int j = 0; j <= lowest; j++) for (int i = 0; i < column.length; i++){
			int got = p.getPixel(i*16 + 8, h - 1 - (j*16 + 8));
			if (on[column[i] + j*fw]){
				seen++;
				int want = s.tx.getPixel(left + column[i], top + j);
				if (far(got >>> 24, want >> 16) || far(got >>> 16, want >> 8) || far(got >>> 8, want)) wrong++;
			}
		}
		System.out.println("FPART front " + s.name + " wrong " + wrong + " of " + seen);
		PixmapIO.writePNG(Gdx.files.absolute(DIR + "/" + s.name + "~front.png"), p, -1, true);
		p.dispose();
		Gdx.gl.glViewport(0, 0, Game.width, Game.height);
	}

	//the fog of the game takes a little light away
	private static boolean far( int got, int want ){
		return Math.abs((got & 0xFF) - (want & 0xFF)*0.93f) > 12 + (want & 0xFF)*0.05f;
	}

	private static void save( String name, int x, int y, int w, int h ){
		Pixmap p = Pixmap.createFromFrameBuffer(x, y, w, h);
		PixmapIO.writePNG(Gdx.files.absolute(DIR + "/" + name + ".png"), p, -1, true);
		p.dispose();
	}
}
