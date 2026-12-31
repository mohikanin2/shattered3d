/*
 * The test mode: every item, every creature and every floor (GPL-3.0-or-later).
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.LinkedHashSet;

public class WndTestMode extends Window {

	private static final int WIDTH = 130, ROW = 16;

	private interface Choice { void take(); }

	private static class Entry {
		final String label;
		final Choice choice;
		Entry( String label, Choice choice ){ this.label = label; this.choice = choice; }
	}

	public WndTestMode(){
		this("Tryb testowy", menu());
	}

	private WndTestMode( String title, ArrayList<Entry> entries ){
		super();

		RenderedTextBlock head = PixelScene.renderTextBlock(title, 9);
		head.hardlight(TITLE_COLOR);
		head.setPos((WIDTH - head.width())/2f, 2);
		add(head);

		final ArrayList<RedButton> buttons = new ArrayList<>();
		final Component content = new Component();
		float y = 0;
		for (Entry e : entries){
			RedButton b = new RedButton(e.label, 7);
			b.setRect(0, y, WIDTH, ROW - 1);
			content.add(b);
			buttons.add(b);
			y += ROW;
		}
		content.setSize(WIDTH, y);

		int height = (int)Math.min(y, Math.min(170, PixelScene.uiCamera.height - 50));
		ScrollPane list = new ScrollPane(content){
			@Override
			public void onClick( float x, float y ){
				for (int i = 0; i < buttons.size(); i++){
					if (buttons.get(i).inside(x, y)){
						hide();
						entries.get(i).choice.take();
						return;
					}
				}
			}
		};
		add(list);
		resize(WIDTH, 16 + height);
		list.setRect(0, 16, WIDTH, height);
	}

	private static void open( String title, ArrayList<Entry> entries ){
		GameScene.show(new WndTestMode(title, entries));
	}

	private static ArrayList<Entry> menu(){
		ArrayList<Entry> m = new ArrayList<>();
		m.add(new Entry("Itemy", () -> open("Itemy", itemGroups())));
		m.add(new Entry("Moby", () -> open("Przywołaj moba", mobs())));
		m.add(new Entry("Piętra", () -> open("Idź na piętro", floors())));
		m.add(new Entry("Odkryj całe piętro", () -> {
			Level l = Dungeon.level;
			for (int c = 0; c < l.length(); c++) l.mapped[c] = l.discoverable[c];
			GameScene.updateFog();
		}));
		m.add(new Entry("Usuń wszystkie moby", () -> {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
				if (mob.sprite != null) mob.sprite.killAndErase();
				mob.destroy();
			}
		}));
		return m;
	}

	//---- items ----

	private static ArrayList<Entry> itemGroups(){
		String[] names = {"Broń", "Zbroje", "Broń miotana", "Różdżki", "Pierścienie", "Artefakty", "Błyskotki",
				"Wyposażenie różne", "Mikstury", "Nasiona", "Zwoje", "Kamienie", "Jedzenie", "Mikstury egzotyczne",
				"Zwoje egzotyczne", "Bomby", "Strzałki", "Wywary i eliksiry", "Zaklęcia", "Różne"};
		Catalog[] groups = {Catalog.MELEE_WEAPONS, Catalog.ARMOR, Catalog.THROWN_WEAPONS, Catalog.WANDS, Catalog.RINGS,
				Catalog.ARTIFACTS, Catalog.TRINKETS, Catalog.MISC_EQUIPMENT, Catalog.POTIONS, Catalog.SEEDS, Catalog.SCROLLS,
				Catalog.STONES, Catalog.FOOD, Catalog.EXOTIC_POTIONS, Catalog.EXOTIC_SCROLLS, Catalog.BOMBS,
				Catalog.TIPPED_DARTS, Catalog.BREWS_ELIXIRS, Catalog.SPELLS, Catalog.MISC_CONSUMABLES};
		ArrayList<Entry> list = new ArrayList<>();
		for (int i = 0; i < groups.length; i++){
			Catalog group = groups[i];
			String name = names[i];
			list.add(new Entry(name, () -> open(name, items(group))));
		}
		return list;
	}

	private static ArrayList<Entry> items( Catalog group ){
		ArrayList<Entry> list = new ArrayList<>();
		for (Class<?> c : group.items()){
			if (!Item.class.isAssignableFrom(c)) continue;
			try {
				Item sample = (Item)Reflection.newInstance(c);
				list.add(new Entry(Messages.titleCase(sample.trueName()), () -> give(c)));
			} catch (Throwable ignored){
				//a few can only be made by the game itself
			}
		}
		return list;
	}

	private static void give( Class<?> c ){
		Item item = (Item)Reflection.newInstance(c);
		if (item == null) return;
		if (item.stackable) item.quantity(10);
		item.identify(false);
		if (!item.collect()) Dungeon.level.drop(item, Dungeon.hero.pos).sprite.drop();
	}

	//---- creatures ----

	private static ArrayList<Entry> mobs(){
		LinkedHashSet<Class<?>> all = new LinkedHashSet<>();
		for (Bestiary group : new Bestiary[]{Bestiary.REGIONAL, Bestiary.BOSSES, Bestiary.UNIVERSAL, Bestiary.RARE,
				Bestiary.QUEST, Bestiary.NEUTRAL, Bestiary.ALLY}){
			all.addAll(group.entities());
		}
		ArrayList<Entry> list = new ArrayList<>();
		for (Class<?> c : all){
			if (!Mob.class.isAssignableFrom(c)) continue;
			try {
				Mob sample = (Mob)Reflection.newInstance(c);
				list.add(new Entry(Messages.titleCase(sample.name()), () -> spawn(c)));
			} catch (Throwable ignored){
				//a few can only be made by their own level
			}
		}
		return list;
	}

	//a free square two or three steps away, otherwise any free one nearby
	public static boolean spawn( Class<?> c ){
		Level l = Dungeon.level;
		int hero = Dungeon.hero.pos, best = -1;
		for (int cell = 0; cell < l.length(); cell++){
			int d = l.distance(cell, hero);
			if (d < 1 || d > 6 || !l.passable[cell] || l.pit[cell] || !l.heroFOV[cell] || Actor.findChar(cell) != null) continue;
			if (best == -1 || Math.abs(d - 2) < Math.abs(l.distance(best, hero) - 2)) best = cell;
		}
		if (best == -1) return false;
		Mob mob = (Mob)Reflection.newInstance(c);
		if (mob == null) return false;
		//statues carry gear that their room would give them
		if (mob instanceof Statue) ((Statue)mob).createWeapon(false);
		mob.pos = best;
		GameScene.add(mob);
		Dungeon.observe();
		return true;
	}

	//---- floors ----

	private static ArrayList<Entry> floors(){
		String[] region = {"kanały", "więzienie", "jaskinie", "miasto", "piekło"};
		ArrayList<Entry> list = new ArrayList<>();
		for (int d = 1; d <= 26; d++){
			int depth = d;
			String name = "Piętro " + d + " - " + region[Math.min(4, (d - 1)/5)] + (d % 5 == 0 ? " (boss)" : "");
			list.add(new Entry(name, () -> go(depth)));
		}
		return list;
	}

	public static void go( int depth ){
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = 0;
		InterlevelScene.returnPos = -1;
		Game.switchScene(InterlevelScene.class);
	}
}
