/*
 * The test mode's inventory: every item by category, dragged into the backpack or the toolbar (GPL-3.0-or-later).
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.PointF;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class WndTestItems extends Window {

	private static final int CELL = 17, COLS = 11, ROWS = 4, BAG_ROWS = 2, TABS = 10;
	private static final int WIDTH = COLS*CELL;

	private static final String[] NAMES = {"Broń", "Zbroje", "Broń miotana", "Różdżki", "Pierścienie", "Artefakty",
			"Błyskotki", "Wyposażenie różne", "Mikstury", "Nasiona", "Zwoje", "Kamienie", "Jedzenie",
			"Mikstury egzotyczne", "Zwoje egzotyczne", "Bomby", "Strzałki", "Wywary i eliksiry", "Zaklęcia", "Różne"};

	private enum Kind { TAB, SOURCE, BAG, QUICK, TRASH }

	//the last looked-at category is kept while the game runs
	private static int category = 0, page = 0;

	private final ArrayList<Cell> cells = new ArrayList<>();
	private final ArrayList<Item> samples = new ArrayList<>();
	private final RenderedTextBlock head, info;
	private final RedButton next;
	private ItemSprite ghost;
	private Cell dragged;

	public WndTestItems(){
		super();

		head = text("", 9);
		head.hardlight(TITLE_COLOR);
		float y = 12;

		Catalog[] groups = groups();
		for (int i = 0; i < groups.length; i++){
			Cell tab = cell(Kind.TAB, i, (i % TABS)*(WIDTH/(float)TABS), y + (i / TABS)*CELL, WIDTH/(float)TABS);
			ArrayList<Item> first = samplesOf(groups[i]);
			tab.show(first.isEmpty() ? null : first.get(0));
		}
		y += 2*CELL + 3;

		for (int i = 0; i < COLS*ROWS; i++){
			cell(Kind.SOURCE, i, (i % COLS)*CELL, y + (i / COLS)*CELL, CELL);
		}
		y += ROWS*CELL + 2;

		info = text("", 6);
		info.setPos(0, y);
		next = new RedButton("dalej >", 6){
			@Override
			protected void onClick() {
				page++;
				refresh();
			}
		};
		next.setRect(WIDTH - 30, y - 1, 30, 9);
		add(next);
		y += 10;

		for (int i = 0; i < COLS*BAG_ROWS; i++){
			cell(Kind.BAG, i, (i % COLS)*CELL, y + (i / COLS)*CELL, CELL);
		}
		y += BAG_ROWS*CELL + 3;

		for (int i = 0; i < QuickSlot.SIZE; i++){
			cell(Kind.QUICK, i, i*CELL, y, CELL);
		}
		cell(Kind.TRASH, 0, WIDTH - 2*CELL, y, 2*CELL);
		RenderedTextBlock trash = text("Kosz", 6);
		trash.setPos(WIDTH - CELL - trash.width()/2f, y + (CELL - trash.height())/2f);
		y += CELL + 3;

		RedButton more = new RedButton("Moby, piętra i reszta", 7){
			@Override
			protected void onClick() {
				WndTestItems.this.hide();
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(new WndTestMode());
			}
		};
		more.setRect(0, y, WIDTH, 14);
		add(more);

		resize(WIDTH, (int)y + 14);
		refresh();
	}

	private RenderedTextBlock text( String s, int size ){
		RenderedTextBlock t = PixelScene.renderTextBlock(s, size);
		add(t);
		return t;
	}

	private static Catalog[] groups(){
		return new Catalog[]{Catalog.MELEE_WEAPONS, Catalog.ARMOR, Catalog.THROWN_WEAPONS, Catalog.WANDS, Catalog.RINGS,
				Catalog.ARTIFACTS, Catalog.TRINKETS, Catalog.MISC_EQUIPMENT, Catalog.POTIONS, Catalog.SEEDS, Catalog.SCROLLS,
				Catalog.STONES, Catalog.FOOD, Catalog.EXOTIC_POTIONS, Catalog.EXOTIC_SCROLLS, Catalog.BOMBS,
				Catalog.TIPPED_DARTS, Catalog.BREWS_ELIXIRS, Catalog.SPELLS, Catalog.MISC_CONSUMABLES};
	}

	private static ArrayList<Item> samplesOf( Catalog group ){
		ArrayList<Item> list = new ArrayList<>();
		for (Class<?> c : group.items()){
			if (!Item.class.isAssignableFrom(c)) continue;
			try {
				Item i = (Item)Reflection.newInstance(c);
				if (i != null) list.add(i);
			} catch (Throwable ignored){
				//a few can only be made by the game itself
			}
		}
		return list;
	}

	private void refresh(){
		samples.clear();
		samples.addAll(samplesOf(groups()[category]));
		int per = COLS*ROWS;
		if (page*per >= samples.size()) page = 0;
		next.visible = next.active = samples.size() > per;

		ArrayList<Item> bag = new ArrayList<>(Dungeon.hero.belongings.backpack.items);
		for (Cell c : cells){
			if (c.kind == Kind.SOURCE){
				int i = page*per + c.index;
				c.show(i < samples.size() ? samples.get(i) : null);
			} else if (c.kind == Kind.BAG){
				c.show(c.index < bag.size() ? bag.get(c.index) : null);
			} else if (c.kind == Kind.QUICK){
				c.show(Dungeon.quickslot.getItem(c.index));
			} else if (c.kind == Kind.TAB){
				c.bg.color(c.index == category ? 0xFF8A8A3C : 0xFF3A3A3A);
			}
		}
		head.text(NAMES[category]);
		head.setPos((WIDTH - head.width())/2f, 1);
		say("Przeciągnij item do plecaka lub na pasek");
	}

	private void say( String s ){
		info.text(s);
	}

	//puts a fresh item of this class into the backpack and returns what the hero now holds
	private Item give( Item sample ){
		Item item = (Item)Reflection.newInstance(sample.getClass());
		if (item == null) return null;
		if (item.stackable) item.quantity(10);
		item.identify(false);
		if (!item.collect()) return null;
		for (Item held : Dungeon.hero.belongings){
			if (held.getClass() == item.getClass()) return held;
		}
		return item;
	}

	private void drop( Cell from, Cell to ){
		Item item = from.item;
		if (item == null) return;
		String said = null;
		if (from.kind == Kind.SOURCE){
			//a click on the item is enough for the backpack
			if (to == from || (to != null && (to.kind == Kind.BAG || to.kind == Kind.QUICK))){
				Item held = give(item);
				if (held == null){
					said = "Plecak pełny - wyrzuć coś do kosza";
				} else {
					said = "Dodano: " + Messages.titleCase(held.trueName());
					if (to != from && to.kind == Kind.QUICK) said = slot(to.index, held, said);
				}
			}
		} else if (to != null && to != from){
			if (to.kind == Kind.QUICK){
				said = slot(to.index, item, "Na pasku: " + Messages.titleCase(item.trueName()));
				if (from.kind == Kind.QUICK && item.defaultAction() != null) said = "Przeniesiono";
			} else if (to.kind == Kind.TRASH){
				if (from.kind == Kind.QUICK){
					Dungeon.quickslot.clearSlot(from.index);
				} else {
					item.detachAll(Dungeon.hero.belongings.backpack);
					Dungeon.quickslot.clearItem(item);
				}
				said = "Usunięto";
			}
		}
		QuickSlotButton.refresh();
		refresh();
		if (said != null) say(said);
	}

	private String slot( int index, Item item, String ok ){
		if (item.defaultAction() == null) return "Tego nie da się dać na pasek";
		Dungeon.quickslot.setSlot(index, item);
		return ok;
	}

	//the cell under a point of the screen
	private Cell at( PointF screen ){
		PointF p = camera().screenToCamera((int)screen.x, (int)screen.y);
		for (Cell c : cells){
			if (p.x >= c.bg.x && p.x < c.bg.x + c.bg.width() && p.y >= c.bg.y && p.y < c.bg.y + c.bg.height()) return c;
		}
		return null;
	}

	private Cell cell( Kind kind, int index, float x, float y, float width ){
		Cell c = new Cell(kind, index);
		c.bg = new ColorBlock(width - 1, CELL - 1, kind == Kind.TRASH ? 0xFF6A2E2E : 0xFF3A3A3A);
		c.bg.x = x;
		c.bg.y = y;
		add(c.bg);
		c.icon = new ItemSprite(ItemSpriteSheet.SOMETHING);
		//an ItemSprite decides its own visibility, so an empty slot is made see-through
		c.icon.alpha(0);
		add(c.icon);
		add(c.area = c.new Area());
		cells.add(c);
		return c;
	}

	private void lift( Cell from, PointerEvent event ){
		if (ghost == null){
			ghost = new ItemSprite(ItemSpriteSheet.SOMETHING);
			add(ghost);
		}
		ghost.view(from.item);
		ghost.alpha(1);
		follow(event);
	}

	private void follow( PointerEvent event ){
		if (ghost == null) return;
		PointF p = camera().screenToCamera((int)event.current.x, (int)event.current.y);
		ghost.x = p.x - ghost.width()/2f;
		ghost.y = p.y - ghost.height()/2f;
	}

	private class Cell {
		final Kind kind;
		final int index;
		Item item;
		ColorBlock bg;
		ItemSprite icon;
		Area area;

		Cell( Kind kind, int index ){
			this.kind = kind;
			this.index = index;
		}

		void show( Item shown ){
			item = shown;
			if (shown == null){
				icon.alpha(0);
				return;
			}
			icon.view(shown);
			icon.alpha(1);
			icon.x = bg.x + (bg.width() - icon.width())/2f;
			icon.y = bg.y + (bg.height() - icon.height())/2f;
		}

		class Area extends PointerArea {
			Area(){
				super(bg);
			}

			@Override
			protected void onPointerDown( PointerEvent event ) {
				if (kind == Kind.TAB){
					category = index;
					page = 0;
					refresh();
				} else if (item != null && kind != Kind.TRASH){
					dragged = Cell.this;
					lift(Cell.this, event);
					say(Messages.titleCase(item.trueName()));
				}
			}

			@Override
			protected void onDrag( PointerEvent event ) {
				if (dragged == Cell.this) follow(event);
			}

			@Override
			protected void onPointerUp( PointerEvent event ) {
				if (dragged != Cell.this) return;
				dragged = null;
				ghost.alpha(0);
				if (event.type != PointerEvent.Type.CANCEL) drop(Cell.this, at(event.current));
			}
		}
	}

	@Override
	public boolean onSignal( com.watabou.input.KeyEvent event ) {
		if (event.pressed && event.code == com.badlogic.gdx.Input.Keys.T){
			hide();
			return true;
		}
		return super.onSignal(event);
	}
}
