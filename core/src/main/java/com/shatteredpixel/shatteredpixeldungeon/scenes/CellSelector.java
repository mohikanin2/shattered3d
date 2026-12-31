/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.input.ScrollEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ScrollArea;
import com.watabou.utils.GameMath;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Signal;
import com.watabou.noosa.ui.Cursor;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

public class CellSelector extends ScrollArea {

	public Listener listener = null;
	
	public boolean enabled;
	
	private float dragThreshold;
	
	public CellSelector( DungeonTilemap map ) {
		super( map );
		camera = map.camera();
		
		dragThreshold = PixelScene.defaultZoom * 3;
		
		mouseZoom = camera.zoom;
		KeyEvent.addKeyListener( keyListener );
	}
	
	private float mouseZoom;
	
	@Override
	protected void onScroll( ScrollEvent event ) {
		float diff = event.amount/10f;
		
		//scale zoom difference so zooming is consistent
		diff /= ((camera.zoom+1)/camera.zoom)-1;
		diff = Math.min(1, diff);
		mouseZoom = GameMath.gate( PixelScene.minZoom, mouseZoom - diff, PixelScene.maxZoom );
		
		zoom( Math.round(mouseZoom) );
	}
	
	@Override
	protected void onClick( PointerEvent event ) {
		if (dragging) {
			
			dragging = false;
			
		} else {
			
			//first person: a click acts on the square under the mouse pointer
			if (Dungeon.hero != null) {
				if (FirstPersonView.mapClick(event.current.x, event.current.y)) return;
				//the held button already attacked, its release must not add one more hit
				if (event.button == PointerEvent.LEFT && heldAttacks) return;
				if (!Dungeon.hero.ready) {
					GameScene.cancel();
					return;
				}
				boolean aiming = GameScene.aiming(listener);
				int cell = FirstPersonView.pick(event.current.x, event.current.y, aiming || event.button == PointerEvent.RIGHT);
				if (event.button == PointerEvent.RIGHT && !aiming) {
					if (cell != -1) GameScene.examineCell(cell);
					return;
				}
				if (cell != -1) {
					//throwing and wands still work from afar
					if (!aiming && FirstPersonView.outOfReach(cell)) return;
					if (!aiming && FirstPersonView.walkToWayOut(cell)) return;
					if (!aiming) FirstPersonView.clicked();
					select(cell, event.button);
				}
				return;
			}

			PointF p = Camera.main.screenToCamera( (int) event.current.x, (int) event.current.y );
			//Prioritizes a sprite if it and a tile overlap, so long as that sprite isn't more than 4 pixels into another tile.
			//The extra check prevents large sprites from blocking the player from clicking adjacent tiles

			//hero first
			if (Dungeon.hero.sprite != null && Dungeon.hero.sprite.overlapsPoint( p.x, p.y )){
				PointF c = DungeonTilemap.tileCenterToWorld(Dungeon.hero.pos);
				if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
					select(Dungeon.hero.pos, event.button);
					return;
				}
			}

			//then mobs
			for (Char mob : Dungeon.level.mobs.toArray(new Mob[0])){
				if (mob.sprite != null && mob.sprite.overlapsPoint( p.x, p.y )){
					PointF c = DungeonTilemap.tileCenterToWorld(mob.pos);
					if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
						select(mob.pos, event.button);
						return;
					}
				}
			}

			//then heaps
			for (Heap heap : Dungeon.level.heaps.valueList()){
				if (heap.sprite != null && heap.sprite.overlapsPoint( p.x, p.y)){
					PointF c = DungeonTilemap.tileCenterToWorld(heap.pos);
					if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
						select(heap.pos, event.button);
						return;
					}
				}
			}
			
			select( ((DungeonTilemap)target).screenToTile(
				(int) event.current.x,
				(int) event.current.y,
					true ), event.button );
		}
	}

	private float zoom( float value ) {

		value = GameMath.gate( PixelScene.minZoom, value, PixelScene.maxZoom );
		SPDSettings.zoom((int) (value - PixelScene.defaultZoom));
		camera.zoom( value );

		//Resets char and item sprite positions with the new camera zoom
		//This is important as sprites are centered on a 16x16 tile, but may have any sprite size
		//This can lead to none-whole coordinate, which need to be aligned with the zoom
		for (Char c : Actor.chars()){
			if (c.sprite != null && !c.sprite.isMoving){
				c.sprite.point(c.sprite.worldToCamera(c.pos));
			}
		}
		if (Dungeon.level != null) {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.sprite != null) {
					heap.sprite.point(heap.sprite.worldToCamera(heap.pos));
				}
			}
		}

		return value;
	}
	
	public void select( int cell, int button ) {
		if (enabled && Dungeon.hero.ready && !GameScene.interfaceBlockingHero()
				&& listener != null && cell != -1) {

			switch (button){
				default:
					listener.onSelect( cell );
					break;
				case PointerEvent.RIGHT:
					listener.onRightClick( cell );
					break;
			}
			GameScene.ready();
			
		} else {
			
			GameScene.cancel();
			
		}
	}
	
	private boolean pinching = false;
	private PointerEvent another;
	private float startZoom;
	private float startSpan;
	
	@Override
	protected void onPointerDown( PointerEvent event ) {
		camera.edgeScroll.set(-1);
		if (event != curEvent && another == null) {
					
			if (curEvent.type == PointerEvent.Type.UP) {
				curEvent = event;
				onPointerDown( event );
				return;
			}
			
			pinching = true;
			
			another = event;
			startSpan = PointF.distance( curEvent.current, another.current );
			startZoom = camera.zoom;

			dragging = false;
		} else if (event != curEvent) {
			reset();
		}
	}
	
	@Override
	protected void onPointerUp( PointerEvent event ) {
		camera.edgeScroll.set(1);
		if (pinching && (event == curEvent || event == another)) {
			
			pinching = false;
			
			zoom(Math.round( camera.zoom ));
			
			dragging = true;
			if (event == curEvent) {
				curEvent = another;
			}
			another = null;
			lastPos.set( curEvent.current );
		}
	}
	
	private boolean dragging = false;
	private PointF lastPos = new PointF();
	
	@Override
	protected void onDrag( PointerEvent event ) {

		if (pinching) {

			float curSpan = PointF.distance( curEvent.current, another.current );
			float zoom = (startZoom * curSpan / startSpan);
			camera.zoom( GameMath.gate(
				PixelScene.minZoom,
					zoom - (zoom % 0.1f),
				PixelScene.maxZoom ) );

		}
		
	}

	//used for movement
	private GameAction heldAction1 = SPDAction.NONE;
	private GameAction heldAction2 = SPDAction.NONE;
	//not used for movement, but helpful if the player holds 3 keys briefly
	private GameAction heldAction3 = SPDAction.NONE;

	private float heldDelay = 0f;
	private boolean delayingForRelease = false;

	private static float initialDelay(){
		switch (SPDSettings.movementHoldSensitivity()){
			case 0:
				return Float.POSITIVE_INFINITY;
			case 1:
				return 0.13f;
			case 2:
				return 0.09f;
			//note that delay starts ticking down on the frame it is processed
			// so in most cases the actual default wait is 50-58ms
			case 3: default:
				return 0.06f;
			case 4:
				return 0.03f;
		}
	}
	
	//A short tap of the key that walks back uses the magnifier, holding it walks.
	//Only while the magnifier has no key of its own.
	private static final float TAP = 0.18f;
	private int tapKey = -1;
	private float tapTime;

	//holding the button on an enemy in reach keeps attacking
	private static final float REPEAT_AFTER = 0.35f;
	private float buttonTime;
	private boolean heldAttacks;

	private void holdAttack(){
		if (!Cursor.isCursorCaptured() || !(Gdx.input.isButtonPressed(Input.Buttons.LEFT) || FirstPersonDebug.holding)){
			//one frame late, so the click of this release still sees heldAttacks
			if (buttonTime == 0) heldAttacks = false;
			buttonTime = 0;
			return;
		}
		if (buttonTime == 0) heldAttacks = false;
		buttonTime += Game.elapsed;
		if (buttonTime < REPEAT_AFTER || Dungeon.hero == null || !Dungeon.hero.ready || GameScene.aiming(listener)) return;
		int cell = FirstPersonView.pick(Game.width/2f, Game.height/2f, false);
		Char ch = cell == -1 ? null : Actor.findChar(cell);
		if (ch != null && ch.alignment == Char.Alignment.ENEMY && !FirstPersonView.outOfReach(cell)){
			heldAttacks = true;
			FirstPersonView.clicked();
			select(cell, PointerEvent.LEFT);
		}
	}

	private Signal.Listener<KeyEvent> keyListener = new Signal.Listener<KeyEvent>() {
		@Override
		public boolean onSignal(KeyEvent event) {
			GameAction action = KeyBindings.getActionForKey( event );
			if (event.pressed && Dungeon.testMode && event.code == Input.Keys.T){
				if (!GameScene.interfaceBlockingHero()) GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndTestItems());
				return true;
			}
			if (event.pressed && (action == SPDAction.MAP
					|| (action == SPDAction.BACK && FirstPersonView.mapOpen()))){
				if (FirstPersonView.mapOpen() || !GameScene.interfaceBlockingHero()) FirstPersonView.toggleMap();
				return true;
			}
			if (!event.pressed){

				if (tapKey == event.code){
					tapKey = -1;
					if (tapTime < TAP) Toolbar.useMagnifier();
				}

				if (action == SPDAction.ZOOM_IN){
					zoom( camera.zoom+1 );
					mouseZoom = camera.zoom;
					return true;

				} else if (action == SPDAction.ZOOM_OUT){
					zoom( camera.zoom-1 );
					mouseZoom = camera.zoom;
					return true;
				}
				
				if (heldAction1 != SPDAction.NONE && heldAction1 == action) {
					heldAction1 = SPDAction.NONE;
					if (heldAction2 != SPDAction.NONE){
						heldAction1 = heldAction2;
						heldAction2 = SPDAction.NONE;
						if (heldAction3 != SPDAction.NONE){
							heldAction2 = heldAction3;
							heldAction3 = SPDAction.NONE;
						}
					}
				} else if (heldAction2 != SPDAction.NONE && heldAction2 == action){
					heldAction2 = SPDAction.NONE;
					if (heldAction3 != SPDAction.NONE){
						heldAction2 = heldAction3;
						heldAction3 = SPDAction.NONE;
					}
				} else if (heldAction3 != SPDAction.NONE && heldAction3 == action){
					heldAction3 = SPDAction.NONE;
				}

				if (heldAction1 == GameAction.NONE && heldAction2 == GameAction.NONE) {
					resetKeyHold();
					return true;
				} else {
					delayingForRelease = true;
					//in case more keys are being released
					//note that this delay can tick down while the hero is moving
					heldDelay = initialDelay();
				}

			} else if (!directionFromAction(action).isZero()) {

				Dungeon.hero.resting = false;
				if (action == SPDAction.S && KeyBindings.getKeyboardKeysForAction(SPDAction.EXAMINE).isEmpty()
						&& event.code != Input.Keys.DOWN && event.code != Input.Keys.NUMPAD_2){
					tapKey = event.code;
					tapTime = 0;
				}
				if (heldAction1 == SPDAction.NONE){
					heldAction1 = action;
					heldDelay = initialDelay();
					delayingForRelease = false;
				} else if (heldAction2 == SPDAction.NONE){
					heldAction2 = action;
				} else {
					heldAction3 = action;
				}

				return true;
			} else if (Dungeon.hero != null && Dungeon.hero.resting){
				Dungeon.hero.resting = false;
				return true;
			}
			
			return false;
		}
	};

	private GameAction leftStickAction = SPDAction.NONE;

	//first person: W/S walk, A/D step sideways, the mouse looks around
	@Override
	public void update() {
		super.update();

		//The mouse turns the view and a crosshair marks the middle of the screen. The pointer comes back
		// while something has to be clicked: a window, the inventory, the large map, or while Alt is held.
		boolean look = DeviceCompat.isDesktop() && !ControllerHandler.controllerActive
				&& !GameScene.needsCursor() && !FirstPersonView.mapOpen() && !Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT);
		if (look && Cursor.isCursorCaptured()){
			PointF d = Cursor.getCursorDelta();
			FirstPersonView.look(d.x, d.y);
		} else if (look != Cursor.isCursorCaptured()){
			Cursor.captureCursor(look);
		}

		FirstPersonView.aiming = GameScene.aiming(listener);
		holdAttack();
		if (tapKey != -1) tapTime += Game.elapsed;

		leftStickAction = actionFromStick(ControllerHandler.leftStickPosition.x,
				ControllerHandler.leftStickPosition.y);

		if (GameScene.interfaceBlockingHero()){
			//keys held while a window opened do not go on walking after it
			resetKeyHold();
			FirstPersonView.control(0, 0, 0);
			return;
		}

		float forward = 0, side = 0, turn = 0;
		for (GameAction a : new GameAction[]{heldAction1, heldAction2, heldAction3, leftStickAction}){
			if (a == SPDAction.N)                              forward++;
			else if (a == SPDAction.S)                         { if (tapKey == -1 || tapTime >= TAP) forward--; }
			else if (a == SPDAction.W)                         side--;
			else if (a == SPDAction.E)                         side++;
			else if (a == SPDAction.NW || a == SPDAction.SW)   turn--;
			else if (a == SPDAction.NE || a == SPDAction.SE)   turn++;
		}
		FirstPersonView.control(forward, side, turn);
	}

	private Point directionFromAction(GameAction action){
		if (action == SPDAction.N)  return new Point( 0, -1);
		if (action == SPDAction.NE) return new Point(+1, -1);
		if (action == SPDAction.E)  return new Point(+1,  0);
		if (action == SPDAction.SE) return new Point(+1, +1);
		if (action == SPDAction.S)  return new Point( 0, +1);
		if (action == SPDAction.SW) return new Point(-1, +1);;
		if (action == SPDAction.W)  return new Point(-1,  0);
		if (action == SPDAction.NW) return new Point(-1, -1);
		else                        return new Point();
	}

	//~80% deadzone
	private GameAction actionFromStick(float x, float y){
		if (x > 0.5f){
			if (y < -0.5f){
				return SPDAction.NE;
			} else if (y > 0.5f){
				return SPDAction.SE;
			} else if (x > 0.8f){
				return SPDAction.E;
			}
		} else if (x < -0.5f){
			if (y < -0.5f){
				return SPDAction.NW;
			} else if (y > 0.5f){
				return SPDAction.SW;
			} else if (x < -0.8f){
				return SPDAction.W;
			}
		} else if (y > 0.8f){
			return SPDAction.S;
		} else if (y < -0.8f){
			return SPDAction.N;
		}
		return SPDAction.NONE;
	}

	//walking is continuous, see update()
	public void processKeyHold() {}
	
	public void resetKeyHold(){
		heldAction1 = heldAction2 = heldAction3 = SPDAction.NONE;
		tapKey = -1;
	}
	
	public void cancel() {
		
		if (listener != null) {
			listener.onSelect( null );
		}
		
		GameScene.ready();
	}

	@Override
	public void reset() {
		super.reset();
		another = null;
		if (pinching){
			pinching = false;

			zoom( Math.round( camera.zoom ) );
		}
	}

	public void enable(boolean value){
		if (enabled != value){
			enabled = value;
		}
	}
	
	@Override
	public void destroy() {
		super.destroy();
		if (Cursor.isCursorCaptured()) Cursor.captureCursor(false);
		KeyEvent.removeKeyListener( keyListener );
	}
	
	public static abstract class Listener {
		public abstract void onSelect( Integer cell );

		public void onRightClick( Integer cell ){} //do nothing by default

		public abstract String prompt();
	}
}
