/*
 * The panel of the creature being fought: picture, name, health and state (GPL-3.0-or-later).
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;


public class FirstPersonFoe {

	//set by the rules thread, read while drawing
	private static volatile Mob foe;
	private static volatile float since;
	private static volatile boolean mine;

	//the hero and a creature have just exchanged blows, hit or missed
	public static void fought( Char attacker, Char defender ){
		if (attacker == Dungeon.hero && defender instanceof Mob) show((Mob)defender, true);
		else if (defender == Dungeon.hero && attacker instanceof Mob) show((Mob)attacker, false);
	}

	static void show( Mob m, boolean byHero ){
		//the one the hero is hitting stays, even when another one hits the hero in the same turn
		if (!byHero && mine && foe != null && foe != m && foe.isAlive() && Actor.now() - since < 1.5f) return;
		mine = byHero;
		foe = m;
		since = Actor.now();
	}

	private static final int WIDTH = 128, HEIGHT = 36, BAR = 88;

	private ColorBlock edge, back, track, health;
	private Image picture;
	private RenderedTextBlock name, numbers, state;
	private Mob shown;
	private float full, fallen;
	private String numbersText, stateText;

	void draw( Camera ui ){
		Mob m = foe;
		if (m == null) return;
		boolean alive = m.isAlive() && Dungeon.level.mobs.contains(m);
		if (alive){
			fallen = 0;
			//out of sight, or the fight is over
			if (!Dungeon.level.heroFOV[m.pos]
					|| (Actor.now() - since > 5 && !Dungeon.level.adjacent(Dungeon.hero.pos, m.pos))) {
				foe = null;
				return;
			}
		} else {
			//an empty bar for a moment after it dies
			fallen += Game.elapsed;
			if (fallen > 1.2f || m != shown){
				foe = null;
				return;
			}
		}

		if (edge == null){
			edge = new ColorBlock(WIDTH, HEIGHT, 0xFFE8E0C8);
			back = new ColorBlock(WIDTH - 2, HEIGHT - 2, 0xFF26221E);
			track = new ColorBlock(BAR, 5, 0xFF000000);
			health = new ColorBlock(1, 5, 0xFFFFFFFF);
			name = PixelScene.renderTextBlock(7);
			numbers = PixelScene.renderTextBlock(6);
			state = PixelScene.renderTextBlock(6);
			state.hardlight(0xFFCC66);
			edge.camera = back.camera = track.camera = health.camera = ui;
			name.camera = numbers.camera = state.camera = ui;
		}
		float part = alive ? Math.max(0, Math.min(1, m.HP / (float)m.HT)) : 0;
		if (m != shown){
			shown = m;
			full = part;
			numbersText = stateText = null;
			name.text(Messages.titleCase(m.name()));
			picture = null;
			CharSprite s = m.sprite;
			if (s != null && s.texture != null){
				picture = new Image();
				picture.texture = s.texture;
				picture.frame(s.pose(false, 0));
				picture.camera = ui;
				picture.scale.set(Math.min(1.6f, 28f / Math.max(picture.width, picture.height)));
			}
		}
		//the bar runs down smoothly
		full += (part - full) * Math.min(1f, Game.elapsed*6f);

		float x = (float)Math.floor((ui.width - WIDTH)/2f), y = BossHealthBar.isAssigned() ? 40 : 12;
		edge.x = x; edge.y = y;
		back.x = x + 1; back.y = y + 1;
		edge.draw();
		back.draw();
		if (picture != null){
			picture.x = x + 3 + (28 - picture.width*picture.scale.x)/2f;
			picture.y = y + 4 + (28 - picture.height*picture.scale.y)/2f;
			picture.draw();
		}
		name.setPos(x + 35, y + 4);
		name.draw();
		track.x = health.x = x + 35;
		track.y = health.y = y + 15;
		track.draw();
		health.size(BAR*full, 5);
		health.hardlight(full > 0.5f ? 0x55CC55 : full > 0.2f ? 0xEECC33 : 0xEE3333);
		health.draw();

		String n = "HP " + Math.max(0, m.HP) + " / " + m.HT + (m.shielding() > 0 ? "  +" + m.shielding() : "");
		if (!n.equals(numbersText)) numbers.text(numbersText = n);
		numbers.setPos(x + 35, y + 22);
		numbers.draw();

		String s = alive ? condition(m) : "pokonany";
		if (!s.equals(stateText)) state.text(stateText = s);
		state.setPos(x + 35, y + 28.5f);
		state.draw();
	}

	//what it is doing and what lies on it
	private static String condition( Mob m ){
		String s = m.state == m.SLEEPING ? "śpi" : m.state == m.FLEEING ? "ucieka"
				: m.state == m.HUNTING ? "atakuje" : "błądzi";
		int count = 0;
		for (Buff b : m.buffs()){
			if (b.icon() == BuffIndicator.NONE || count == 2) continue;
			s += ", " + b.name().toLowerCase();
			count++;
		}
		return s;
	}
}
