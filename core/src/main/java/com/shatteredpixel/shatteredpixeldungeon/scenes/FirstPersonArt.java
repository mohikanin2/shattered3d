/*
 * Pictures of creatures, items and things for reviewing the graphics (GPL-3.0-or-later).
 * Does nothing unless started with SPD_FP_ART=<folder>: two views of a staged room, then one PNG per subject.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Game;

import java.util.ArrayList;

class FirstPersonArt {

	static final String DIR = System.getenv("SPD_FP_ART");
	private static final String ROOT = "com.shatteredpixel.shatteredpixeldungeon.";
	private static final int SIZE = 400;

	private interface Drawing { void draw( FirstPersonView view, FirstPersonModels models ); }
	private static class Subject { String name; float height; boolean front; Drawing drawing; }

	private static final ArrayList<Subject> SUBJECTS = new ArrayList<>();
	private static int frames, next;

	static void frame( FirstPersonView view ) throws Exception {
		frames++;
		if (frames == 60) stageRoom();
		if (frames == 150) { look(0); }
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
		String[] mobs = {"Rat", "Gnoll", "Snake", "Crab", "Skeleton"};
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

	private static void add( String name, float height, boolean front, Drawing d ){
		Subject s = new Subject();
		s.name = name; s.height = height; s.front = front; s.drawing = d;
		SUBJECTS.add(s);
	}

	private static void list(){
		String[] mobs = ("Rat Albino Gnoll Crab Snake Swarm Slime Goo Skeleton Thief Guard Necromancer DM100 Bat Brute Shaman$RedShaman "
				+ "Spinner DM200 Ghoul Elemental$FireElemental Warlock Monk Golem Succubus Eye Scorpio RipperDemon DemonSpawner "
				+ "Wraith Bee Mimic Statue Tengu DM300 DwarfKing FetidRat GnollTrickster GreatCrab "
				+ "npcs.Ghost npcs.Wandmaker npcs.Blacksmith npcs.Imp npcs.Shopkeeper npcs.RatKing npcs.Sheep").split(" ");
		for (String n : mobs){
			try {
				Mob m = (Mob)Class.forName(ROOT + "actors.mobs." + n).getDeclaredConstructor().newInstance();
				final CharSprite s = m.sprite();
				add("mob-" + n.replace("npcs.", ""), s.height()*1.3f/16f, true, (v, md) -> {
					md.shadow(0, 0, Math.min(0.45f, s.width()*1.3f/16f*0.35f));
					v.picture(s.texture, s.pose(false, 0), 0, 0, 0, 1, 0);
				});
			} catch (Throwable e) {
				System.out.println("FPART missing " + n + ": " + e);
			}
		}
		for (FirstPersonModels.Chest kind : FirstPersonModels.Chest.values()){
			add("obj-chest_" + kind.name(), 0.7f, false, (v, m) -> m.chest(0, 0, 1, 0, kind));
		}
		add("obj-tomb", 0.8f, false, (v, m) -> m.grave(0, 0, 1, 0, 0xC8C8C0));
		add("obj-skeleton", 0.4f, false, (v, m) -> m.bones(0, 0, 1, 0, false));
		add("obj-remains", 0.4f, false, (v, m) -> m.bones(0, 0, 1, 0, true));
		String[] deco = {"barrel", "cage", "ironbox", "urn", "gravestone"};
		float[] tall = {0.8f, 1.2f, 0.7f, 0.85f, 0.75f};
		for (int i = 0; i < deco.length; i++){
			final int region = i;
			add("obj-" + deco[i], tall[i], false, (v, m) -> v.decoration(region, 0, 0));
		}
		add("obj-statue", 1.35f, false, (v, m) -> m.statue(0, 0, 1, 0, 0xE0E0DC));
		add("obj-cauldron", 0.9f, false, (v, m) -> m.cauldron(0, 0, 0.3f));
		add("obj-barricade", 1.1f, false, (v, m) -> m.barricade(0, 0, 1, 0));
		add("obj-crystals", 1.15f, false, (v, m) -> m.crystals(0, 0, 5));
		add("obj-boulder", 0.75f, false, (v, m) -> m.boulder(0, 0, 5));
		add("obj-pedestal", 0.4f, false, (v, m) -> m.pedestal(0, 0));
		add("obj-well", 0.45f, false, (v, m) -> m.well(0, 0, true));

		String[] items = ("Gold potions.PotionOfHealing potions.PotionOfStrength potions.PotionOfFrost scrolls.ScrollOfIdentify scrolls.ScrollOfUpgrade "
				+ "weapon.melee.WornShortsword weapon.melee.Dagger weapon.melee.Spear weapon.melee.Longsword weapon.melee.WarHammer weapon.melee.RoundShield "
				+ "weapon.missiles.ThrowingStone weapon.missiles.Javelin armor.ClothArmor armor.PlateArmor "
				+ "wands.WandOfMagicMissile wands.WandOfFireblast rings.RingOfHaste artifacts.HornOfPlenty artifacts.CloakOfShadows "
				+ "food.Food food.MysteryMeat keys.IronKey keys.GoldenKey bombs.Bomb stones.StoneOfBlink Torch Waterskin Ankh Dewdrop Amulet").split(" ");
		for (String n : items){
			try {
				final Item it = (Item)Class.forName(ROOT + "items." + n).getDeclaredConstructor().newInstance();
				final ItemSprite img = new ItemSprite(it.image());
				add("item-" + n.substring(n.lastIndexOf('.') + 1), 0.8f, false, (v, m) -> v.loose(img, it, 0, 0, 0, 1));
			} catch (Throwable e) {
				System.out.println("FPART missing " + n + ": " + e);
			}
		}
	}

	private static void picture( FirstPersonView view, Subject s ) throws Exception {
		float size = Math.max(s.front ? 0.8f : 0.55f, s.height);
		PerspectiveCamera cam = new PerspectiveCamera(30, SIZE, SIZE);
		float dist = size*(s.front ? 2.5f : 3.1f), high = s.front ? 0.05f : 0.55f, turn = s.front ? 0f : 0.6f;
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
		s.drawing.draw(view, new FirstPersonModels(view));
		save(s.name, 0, 0, SIZE, SIZE);
		Gdx.gl.glViewport(0, 0, Game.width, Game.height);
	}

	private static void save( String name, int x, int y, int w, int h ){
		Pixmap p = Pixmap.createFromFrameBuffer(x, y, w, h);
		PixmapIO.writePNG(Gdx.files.absolute(DIR + "/" + name + ".png"), p, -1, true);
		p.dispose();
	}
}
