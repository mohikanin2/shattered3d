/*
 * Still things as 3D models made only from the pictures of the game (GPL-3.0-or-later).
 * The front of a model is the picture itself, pixel for pixel. The depth follows from what
 * the thing is, and the sides, top and back repeat pixels of the front, so its lines go on.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.gltextures.SmartTexture;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

class FirstPersonVoxels {

	//BOX: straight sides, depth pixels deep. CHEST: a box with a rounded lid and a lock that sticks out one pixel.
	//ROUND: every row is round, depth = how deep compared with its width. FLAT: cut out, depth pixels thick.
	//SQUARE: round with flat sides. ROLL: round about a lying axis. PAPER: a sheet bent from top to bottom, rolled at its ends.
	//HALF: a split stone, flat in front and domed behind.
	//HEAD: thick where the picture is broad, thin at the handle. DRAWN: front and back shells, open at the collar.
	enum Kind { BOX, CHEST, ROUND, FLAT, SQUARE, ROLL, PAPER, HEAD, OPEN, RELIEF, HALF }

	//what is changed in the picture before it gets depth
	enum Cut { NONE, WOOD, WOOD_GREY, DROP, SMOOTH }

	//where the chest of the game has its lock, in pixels of its frame
	private static final int LOCK_LEFT = 6, LOCK_RIGHT = 9, LOCK_TOP = 7, LOCK_BOTTOM = 9;

	//the columns of the picture of a chest that make up the wider front
	static final int[] WIDE = {0, 1, 2, 3, 4, 4, 5, 6, 7, 8, 9, 10, 11, 11, 12, 13, 14, 15};
	private static final int ADDED = 1;   //columns added left of the lock

	private static class Mesh {
		float[] corners;    //x, y, z in pixels, six corners a face
		int[] texel;        //the pixel of the sheet that colours each face
		float[] shade;
	}

	private final FirstPersonView view;
	private final HashMap<String, Mesh> meshes = new HashMap<>();

	FirstPersonVoxels( FirstPersonView view ){
		this.view = view;
	}

	//Stands the model on (x, y, z). Its front looks along (-sin, cos). px = size of one pixel.
	//floor: what of a tile is the floor under the thing and is left out, see shape()
	static final int ALL = 0, AROUND = 1, THROUGH = 2;

	void draw( SmartTexture tx, RectF f, Kind kind, float depth, int floor, float px,
	           float x, float y, float z, float cos, float sin ){
		draw(tx, f, kind, depth, floor, Cut.NONE, 1, px, x, y, z, cos, sin);
	}

	//fine: how many model pixels a picture pixel is cut into, for rounder shapes
	void draw( SmartTexture tx, RectF f, Kind kind, float depth, int floor, Cut cut, int fine, float px,
	           float x, float y, float z, float cos, float sin ){
		if (tx == null || tx.bitmap == null) return;
		int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
		int fw = Math.round(f.width()*tx.width), fh = Math.round(f.height()*tx.height);
		if (fw <= 0 || fh <= 0) return;
		String key = System.identityHashCode(tx) + " " + left + " " + top + " " + fw + " " + fh + " " + kind + " " + depth + floor + cut + fine;
		Mesh m = meshes.get(key);
		if (m == null) meshes.put(key, m = build(tx, left, top, fw, fh, kind, depth, floor, cut, fine));
		emit(tx, m, px/fine, x, y, z, cos, sin);
	}

	//one frame of a creature: the picture with a little relief. mirrored: it looks the other way.
	void creature( SmartTexture tx, RectF f, float px, float x, float y, float z, float cos, float sin, boolean mirrored ){
		int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
		int fw = Math.round(f.width()*tx.width), fh = Math.round(f.height()*tx.height);
		if (tx.bitmap == null || fw <= 0 || fh <= 0) return;
		String key = "mob " + System.identityHashCode(tx) + " " + left + " " + top + " " + fw + " " + fh;
		Mesh m = meshes.get(key);
		if (m == null) meshes.put(key, m = build(tx, left, top, fw, fh, Kind.RELIEF, 2, ALL, Cut.NONE, 1));
		this.mirrored = mirrored;
		//the sole of the foot, not the lowest row of the frame, stands on the floor: as the flat picture did
		int below = 0;
		while (below < fh - 1 && empty(tx, left, top + fh - 1 - below, fw)) below++;
		emit(tx, m, px, x, y + below*px, z, cos, sin);
		this.mirrored = false;
	}

	private boolean mirrored;

	private static boolean empty( SmartTexture tx, int left, int row, int fw ){
		for (int i = 0; i < fw; i++) if ((tx.getPixel(left + i, row) >>> 24) >= 128) return false;
		return true;
	}

	private void emit( SmartTexture tx, Mesh m, float px, float x, float y, float z, float cos, float sin ){

		view.begin(tx);
		for (int i = 0; i < m.texel.length; i++){
			int sx = m.texel[i] & 0xFFFF, sy = m.texel[i] >>> 16;
			float u = (sx + 0.5f) / tx.width, v = (sy + 0.5f) / tx.height;
			for (int k = 0; k < 6; k++){
				int c = i*18 + k*3;
				float mx = m.corners[c]*(mirrored ? -px : px), mz = m.corners[c+2]*px;
				view.vertex(x + cos*mx - sin*mz, y + m.corners[c+1]*px, z + sin*mx + cos*mz, u, v, m.shade[i]);
			}
		}
		view.end();
	}

	//which pixels of a frame belong to the thing itself
	//ALL: every opaque pixel stays. AROUND: the floor round the thing goes. THROUGH: also the floor seen between bars.
	static boolean[] shape( SmartTexture tx, int left, int top, int fw, int fh, int floor ){
		boolean[] on = new boolean[fw*fh];
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			int p = tx.getPixel(left + i, top + j);
			on[i + j*fw] = (p >>> 24) >= 128;
		}
		if (floor == ALL) return on;
		boolean[] ground = new boolean[fw*fh];
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			ground[i + j*fw] = !on[i + j*fw] || FirstPersonView.floorPixel(tx, (left + i) % 16, (top + j) % 16, tx.getPixel(left + i, top + j));
		}
		if (floor == THROUGH){
			for (int i = 0; i < fw*fh; i++) if (ground[i]) on[i] = false;
			return on;
		}
		//from the edge of the picture inwards, so that pixels of the thing which only look like floor stay
		int[] queue = new int[fw*fh];
		boolean[] seen = new boolean[fw*fh];
		int end = 0;
		for (int i = 0; i < fw*fh; i++){
			if ((i < fw || i >= fw*(fh-1) || i % fw == 0 || i % fw == fw-1) && ground[i]){ seen[i] = true; queue[end++] = i; }
		}
		for (int head = 0; head < end; head++){
			int c = queue[head];
			on[c] = false;
			int[] near = {c % fw == 0 ? -1 : c-1, c % fw == fw-1 ? -1 : c+1, c - fw, c + fw};
			for (int o : near) if (o >= 0 && o < fw*fh && !seen[o] && ground[o]){ seen[o] = true; queue[end++] = o; }
		}
		return on;
	}

	private static Mesh build( SmartTexture tx, int left, int top, int fw, int fh, Kind kind, float depth, int floor,
	                           Cut cut, int fine ){
		boolean[] on = shape(tx, left, top, fw, fh, floor);
		//the sheet pixel behind every pixel of the model
		int[] src = new int[fw*fh];
		for (int i = 0; i < fw*fh; i++) src[i] = ((top + i/fw) << 16) | (left + i%fw);

		if (cut == Cut.WOOD || cut == Cut.WOOD_GREY){
			//only the planks: the stone behind them is grey or blue
			for (int i = 0; i < fw*fh; i++){
				int p = tx.getPixel(left + i%fw, top + i/fw);
				if (((p >> 16) & 0xFF) - (p & 0xFF) < (cut == Cut.WOOD ? 17 : 9)) on[i] = false;
			}
		} else if (cut == Cut.DROP){
			drop(on, src, fw, fh);
		}
		if (kind == Kind.CHEST && fw == 16){
			int wide = WIDE.length;
			boolean[] wideOn = new boolean[wide*fh];
			int[] wideSrc = new int[wide*fh];
			for (int j = 0; j < fh; j++) for (int i = 0; i < wide; i++){
				wideOn[i + j*wide] = on[WIDE[i] + j*fw];
				wideSrc[i + j*wide] = src[WIDE[i] + j*fw];
			}
			on = wideOn; src = wideSrc; fw = wide;
		}
		if (kind == Kind.HEAD) blunt(on, fw, fh);
		//cut finer
		for (int s = fine; s > 1; s /= 2){
			boolean[] bigOn = new boolean[fw*fh*4];
			int[] bigSrc = new int[fw*fh*4];
			enlarge(tx, on, src, fw, fh, bigOn, bigSrc, cut == Cut.SMOOTH);
			on = bigOn; src = bigSrc; fw *= 2; fh *= 2;
		}

		boolean boxy = kind == Kind.BOX || kind == Kind.CHEST;
		int lowest = 0, highest = fh - 1;
		int[] from = new int[fh], to = new int[fh];
		for (int j = 0; j < fh; j++){
			from[j] = fw; to[j] = -1;
			for (int i = 0; i < fw; i++) if (on[i + j*fw]){ from[j] = Math.min(from[j], i); to[j] = i; }
			if (to[j] >= 0) lowest = j;
		}
		while (highest > 0 && to[highest] < 0) highest--;
		for (int j = 0; j < fh; j++) if (to[j] >= 0){ highest = j; break; }

		//a box has no holes: see-through glass gets the colour beside it
		if (boxy) for (int j = 0; j < fh; j++) for (int i = from[j] + 1; i < to[j]; i++){
			if (!on[i + j*fw]){
				on[i + j*fw] = true;
				src[i + j*fw] = src[i - 1 + j*fw];
			}
		}

		//how many voxels deep each pixel is
		int[] deep = new int[fw*fh];
		int most = 1;
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			if (!on[i + j*fw]) continue;
			int n;
			if (kind == Kind.ROLL){
				int a = j, b = j;
				while (a > 0 && on[i + (a - 1)*fw]) a--;
				while (b < fh - 1 && on[i + (b + 1)*fw]) b++;
				float r = (b - a + 1)/2f, off = j + 0.5f - (a + b + 1)/2f;
				n = Math.round(2*depth*(float)Math.sqrt(Math.max(0, r*r - off*off)));
			} else if (kind == Kind.SQUARE){
				int a = i, b = i;
				while (a > 0 && on[a - 1 + j*fw]) a--;
				while (b < fw - 1 && on[b + 1 + j*fw]) b++;
				float r = (b - a + 1)/2f, off = Math.abs(i + 0.5f - (a + b + 1)/2f);
				n = Math.round(2*depth*r*(float)Math.pow(Math.max(0, 1 - Math.pow(off/r, 6)), 1/6.0));
			} else if (kind == Kind.PAPER){
				//the two rows at each end are the rolls of the scroll
				n = j < highest + 2 || j > lowest - 3 ? 2*fine : 1;
			} else if (kind == Kind.HALF){
				float r = (lowest - highest + 1)/2f + 0.5f;
				float dx = (i + 0.5f - (from[j] + to[j] + 1)/2f) * r / Math.max(r, (to[j] - from[j] + 1)/2f + 0.5f);
				float dy = j + 0.5f - (highest + lowest + 1)/2f;
				n = Math.round(depth*(float)Math.sqrt(Math.max(0, 1 - (dx*dx + dy*dy)/(r*r))));
			} else if (kind == Kind.RELIEF){
				//plump: two pixels at the outline, four one pixel in, six in the middle of the body
				n = 2;
				if (filled(on, i, j, fw, fh, 1)) n = filled(on, i, j, fw, fh, 2) ? 6 : 4;
				//a face is one flat plane: no ledge of brows or moustache sticking out over the eyes
				if (n == 4 && j - highest < Math.round((lowest - highest + 1)*0.45f)) n = 6;
			} else if (kind == Kind.HEAD){
				n = broad(on, i, j, fw, fh) ? Math.round(depth) : 2;
			} else if (kind == Kind.ROUND){
				int a = i, b = i;
				while (a > 0 && on[a - 1 + j*fw]) a--;
				while (b < fw - 1 && on[b + 1 + j*fw]) b++;
				float r = (b - a + 1)/2f, off = i + 0.5f - (a + b + 1)/2f;
				n = Math.round(2*depth*(float)Math.sqrt(Math.max(0, r*r - off*off)));
			} else if (kind == Kind.CHEST){
				//only the two top rows of the lid step in, by the same amount front and back: no groove anywhere
				n = Math.round(depth) - 2*Math.max(0, highest + 2 - j);
			} else {
				n = Math.round(depth);
			}
			//a figurine stands on a square block
			if (cut == Cut.SMOOTH && j > lowest - 4*fine) n = Math.round((to[j] - from[j] + 1)*0.75f);
			deep[i + j*fw] = Math.max(1, n);
			most = Math.max(most, deep[i + j*fw]);
		}

		//a sheet of paper bends towards the back in the middle of its height
		int[] bend = new int[fw*fh];
		int bent = 0;
		if (kind == Kind.PAPER){
			for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
				if (to[j] < 0) continue;
				float at = (j - highest + 0.5f) / (lowest - highest + 1);
				bend[i + j*fw] = Math.round(2.5f*fine*(1 - (float)Math.sin(Math.PI*Math.max(0, Math.min(1, at)))));
				bent = Math.max(bent, bend[i + j*fw]);
			}
			most = bent + 2*fine;
		}

		//creatures: a thin body with the legs one in front of the other and the arms forward
		if (kind == Kind.RELIEF){
			int tall = lowest - highest + 1;
			for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
				if (!on[i + j*fw]) continue;
				int step = 0;
				if (j > lowest - Math.max(2, tall/5)){
					step = i + 0.5f < (from[j] + to[j] + 1)/2f ? 1 : -1;
				} else if (j - highest >= tall*0.35f && j - highest <= tall*0.75f && to[j] - from[j] >= 5
						&& (i < from[j] + 2 || i > to[j] - 2)){
					step = 1;
				}
				//the thicker pixels swell to the front and to the back alike
				bend[i + j*fw] = 1 + step + (6 - deep[i + j*fw])/2;
			}
			most = 10;
		}

		int D = most + 1; //one spare layer in front for the lock
		//the lock: the rows of the chest where its middle differs from the wood beside it. A mimic's is shorter.
		boolean[] locks = new boolean[fw*fh];
		if (kind == Kind.CHEST) for (int j = LOCK_TOP; j <= LOCK_BOTTOM && j < fh; j++){
			if (tx.getPixel(left + LOCK_LEFT, top + j) == tx.getPixel(left + LOCK_LEFT - 2, top + j)) continue;
			for (int i = LOCK_LEFT + ADDED; i <= LOCK_RIGHT + ADDED; i++) locks[i + j*fw] = true;
		}
		boolean[] full = new boolean[fw*fh*D];
		int[] first = new int[fw*fh], last = new int[fw*fh];
		for (int i = 0; i < fw*fh; i++){
			if (deep[i] == 0) continue;
			first[i] = kind == Kind.PAPER || kind == Kind.RELIEF ? bend[i] : (most - deep[i])/2;
			//a half stone: its flat face is the front one
			if (kind == Kind.HALF) first[i] = most - deep[i];
			last[i] = first[i] + deep[i] - 1;
			//neighbours of a bent sheet stay joined
			if (kind == Kind.PAPER && i >= fw && deep[i-fw] > 0){
				first[i] = Math.min(first[i], bend[i-fw]);
				last[i] = Math.max(last[i], bend[i-fw]);
			}
			if (kind == Kind.CHEST && locks[i]) last[i]++;
			for (int k = first[i]; k <= last[i]; k++) full[i + k*fw*fh] = true;
			//the collar: nothing between front and back at the top middle
			if (kind == Kind.OPEN && i/fw < highest + 4 && Math.abs(i % fw + 0.5f - (from[i/fw] + to[i/fw] + 1)/2f) < 2.5f){
				for (int k = first[i] + 1; k < last[i]; k++) full[i + k*fw*fh] = false;
			}
		}

		ArrayList<float[]> corners = new ArrayList<>();
		ArrayList<Integer> texel = new ArrayList<>();
		ArrayList<Float> shade = new ArrayList<>();
		for (int k = 0; k < D; k++) for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			int c = i + j*fw;
			if (!full[c + k*fw*fh]) continue;
			float x0 = i - fw/2f, x1 = x0 + 1, y1 = lowest - j + 1, y0 = y1 - 1, z0 = k - most/2f, z1 = z0 + 1;
			//layers to the nearer of the front and back faces
			int in = Math.max(0, Math.min(k - first[c], first[c] + deep[c] - 1 - k));
			boolean lock = locks[c];

			//front: the picture itself
			if (k == D-1 || !full[c + (k+1)*fw*fh]){
				quad(corners, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1);
				texel.add(src[c]); shade.add(1f);
			}
			//back: the same, without the lock of a chest
			if (k == 0 || !full[c + (k-1)*fw*fh]){
				quad(corners, x0,y0,z0, x1,y0,z0, x1,y1,z0, x0,y1,z0);
				texel.add(lock ? src[LOCK_LEFT + ADDED - 1 + j*fw] : kind == Kind.HALF ? stone(tx, on, src, c, fw) : src[c]); shade.add(0.8f);
			}
			for (int side = -1; side <= 1; side += 2){
				int n = i + side;
				if (n >= 0 && n < fw && full[n + j*fw + k*fw*fh]) continue;
				float x = side < 0 ? x0 : x1;
				quad(corners, x,y0,z0, x,y0,z1, x,y1,z1, x,y1,z0);
				int s = c;
				if (boxy){
					//the same row of the front, from its corner inwards: the trim of the corner comes round
					int reach = Math.min(in, Math.max(0, Math.min(4, (to[j] - from[j])/2)));
					s = (side < 0 ? from[j] + reach : to[j] - reach) + j*fw;
					if (!on[s]) s = c;
				} else if (kind == Kind.ROUND && i - side >= 0 && i - side < fw && on[i - side + j*fw]){
					//past the dark outline
					s = i - side + j*fw;
				}
				if (kind == Kind.HEAD && deep[c] > 2) s = inward(on, deep, c, fw, fh);
				texel.add(kind == Kind.HALF ? stone(tx, on, src, s, fw) : src[s]); shade.add(0.72f);
			}
			if (j == 0 || !full[c - fw + k*fw*fh]){
				quad(corners, x0,y1,z0, x1,y1,z0, x1,y1,z1, x0,y1,z1);
				int s = c;
				if (boxy){
					//the upper rows of the front laid over the top, so upright lines run on to the back
					int row = Math.min(highest + Math.min(in, 4), lowest);
					if (on[i + row*fw]) s = i + row*fw;
				} else if (j + fine < fh && on[c + fine*fw]){
					s = c + fine*fw;
				} else if (j + 1 < fh && on[c + fw]){
					s = c + fw;
				}
				if (kind == Kind.HEAD && deep[c] > 2) s = inward(on, deep, c, fw, fh);
				texel.add(kind == Kind.HALF ? stone(tx, on, src, s, fw) : src[s]); shade.add(0.9f);
			}
			if (j == fh-1 || !full[c + fw + k*fw*fh]){
				quad(corners, x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1);
				texel.add(src[c]); shade.add(0.55f);
			}
		}

		if (kind == Kind.PAPER){
			//wood: two browns of the horn on the same sheet
			int horn = ItemSpriteSheet.ARTIFACT_HORN1;
			int hx = horn % 16 * 16, hy = horn / 16 * 16;
			int wood = ((hy + 2) << 16) | (hx + 13), dark = ((hy + 6) << 16) | (hx + 2);
			int left0 = fw, right0 = -1;
			for (int j = 0; j < fh; j++) if (to[j] >= 0){ left0 = Math.min(left0, from[j]); right0 = Math.max(right0, to[j]); }
			//one along the top edge, one along the bottom edge
			for (int end = 0; end < 2; end++){
				int row = end == 0 ? highest : lowest;
				float cz = bend[from[row] + row*fw] + fine - most/2f;
				rod(corners, texel, shade, left0 - fw/2f - 3, right0 - fw/2f + 4, lowest - row + (end == 0 ? 1 : 2), cz, wood, dark);
			}
		}

		return mesh(corners, texel, shade);
	}

	//a round stick lying across, from x0 to x1, with a knob at each end
	private static void rod( ArrayList<float[]> corners, ArrayList<Integer> texel, ArrayList<Float> shade,
	                         float x0, float x1, float cy, float cz, int wood, int knob ){
		int sides = 8;
		float[][] parts = {{x0, x0 + 2, 2.9f}, {x0 + 2, x1 - 2, 1.8f}, {x1 - 2, x1, 2.9f}};
		for (int p = 0; p < parts.length; p++){
			float a = parts[p][0], b = parts[p][1], r = parts[p][2];
			int colour = p == 1 ? wood : knob;
			for (int s = 0; s < sides; s++){
				double t0 = 2*Math.PI*s/sides, t1 = 2*Math.PI*(s + 1)/sides;
				float y0 = cy + r*(float)Math.sin(t0), z0 = cz + r*(float)Math.cos(t0);
				float y1 = cy + r*(float)Math.sin(t1), z1 = cz + r*(float)Math.cos(t1);
				quad(corners, a,y0,z0, b,y0,z0, b,y1,z1, a,y1,z1);
				texel.add(colour); shade.add(0.75f + 0.25f*(float)Math.sin(t0 + Math.PI/sides));
				//its two ends
				quad(corners, a,cy,cz, a,y0,z0, a,y1,z1, a,cy,cz);
				texel.add(colour); shade.add(0.7f);
				quad(corners, b,cy,cz, b,y0,z0, b,y1,z1, b,cy,cz);
				texel.add(colour); shade.add(0.85f);
			}
		}
	}

	private static Mesh mesh( ArrayList<float[]> corners, ArrayList<Integer> texel, ArrayList<Float> shade ){
		Mesh m = new Mesh();
		m.corners = new float[corners.size()*18];
		m.texel = new int[texel.size()];
		m.shade = new float[shade.size()];
		for (int i = 0; i < m.texel.length; i++){
			System.arraycopy(corners.get(i), 0, m.corners, i*18, 18);
			m.texel[i] = texel.get(i);
			m.shade[i] = shade.get(i);
		}
		return m;
	}

	//thick part of a hammer or an axe: a pixel inside a filled 3x3 block of the picture
	private static boolean broad( boolean[] on, int i, int j, int fw, int fh ){
		for (int cj = j - 1; cj <= j + 1; cj++) for (int ci = i - 1; ci <= i + 1; ci++){
			if (ci < 1 || cj < 1 || ci >= fw - 1 || cj >= fh - 1) continue;
			int full = 0;
			for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) if (on[ci + a + (cj + b)*fw]) full++;
			if (full == 9) return true;
		}
		return false;
	}

	//every pixel up to reach away (straight) is part of the thing
	private static boolean filled( boolean[] on, int i, int j, int fw, int fh, int reach ){
		for (int d = -reach; d <= reach; d++){
			if (i + d < 0 || i + d >= fw || j + d < 0 || j + d >= fh) return false;
			if (!on[i + d + j*fw] || !on[i + (j + d)*fw]) return false;
		}
		return true;
	}

	//takes away pixels that hang on the thick part by a single side
	private static void blunt( boolean[] on, int fw, int fh ){
		boolean[] was = on.clone();
		for (int j = 1; j < fh - 1; j++) for (int i = 1; i < fw - 1; i++){
			int c = i + j*fw;
			if (!was[c] || broad(was, i, j, fw, fh)) continue;
			int sides = (was[c-1] ? 1 : 0) + (was[c+1] ? 1 : 0) + (was[c-fw] ? 1 : 0) + (was[c+fw] ? 1 : 0);
			boolean byHead = broad(was, i-1, j, fw, fh) || broad(was, i+1, j, fw, fh)
					|| broad(was, i, j-1, fw, fh) || broad(was, i, j+1, fw, fh);
			if (sides == 1 && byHead) on[c] = false;
		}
	}

	//the sign is only on the flat face of a stone: elsewhere the grey pixel left of it is taken
	private static int stone( SmartTexture tx, boolean[] on, int[] src, int c, int fw ){
		for (int o = c; o >= c - c % fw; o--){
			int p = tx.getPixel(src[o] & 0xFFFF, src[o] >>> 16);
			if (on[o] && Math.abs(((p >> 16) & 0xFF) - (p & 0xFF)) < 40) return src[o];
		}
		return src[c];
	}

	//a pixel from the inside of the thick part, next to c if there is one
	private static int inward( boolean[] on, int[] deep, int c, int fw, int fh ){
		for (int o : new int[]{fw, -1, -fw, 1}){
			int a = c + o, b = c + 2*o;
			if (b >= 0 && b < fw*fh && on[a] && on[b] && deep[a] == deep[c] && deep[b] == deep[c]) return b;
		}
		return c;
	}

	//a drop of water: pointed at the top, round below
	private static void drop( boolean[] on, int[] src, int fw, int fh ){
		int[] widths = {1, 2, 2, 4, 6, 8, 8, 8, 6, 4};
		int light = -1, mid = -1;
		for (int i = 0; i < fw*fh; i++){
			if (!on[i]) continue;
			if (light < 0) light = src[i];
			mid = src[i];
		}
		if (mid < 0) return;
		int[] was = src.clone();
		boolean[] wasOn = on.clone();
		java.util.Arrays.fill(on, false);
		int top = Math.max(0, fh - widths.length);
		for (int r = 0; r < widths.length && top + r < fh; r++){
			int w = Math.min(fw, widths[r]), left = (fw - w)/2;
			for (int i = left; i < left + w; i++){
				int c = i + (top + r)*fw;
				on[c] = true;
				src[c] = wasOn[c] ? was[c] : mid;
				if (r >= 5 && r <= 6 && i == left + 2) src[c] = light;
			}
		}
	}

	//twice as many pixels. smooth: corners are rounded off (the Scale2x rule)
	private static void enlarge( SmartTexture tx, boolean[] on, int[] src, int fw, int fh, boolean[] bigOn, int[] bigSrc,
	                             boolean smooth ){
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			int c = i + j*fw;
			int up = j > 0 ? c - fw : -1, down = j < fh-1 ? c + fw : -1, lf = i > 0 ? c - 1 : -1, rt = i < fw-1 ? c + 1 : -1;
			int[][] corner = {{lf, up, rt, down}, {up, rt, down, lf}, {down, lf, up, rt}, {rt, down, lf, up}};
			for (int q = 0; q < 4; q++){
				int take = c;
				int[] n = corner[q];
				if (smooth && same(tx, on, src, n[0], n[1]) && !same(tx, on, src, n[0], n[3]) && !same(tx, on, src, n[1], n[2])){
					take = n[0];
				}
				int to = i*2 + q%2 + (j*2 + q/2)*fw*2;
				bigOn[to] = take >= 0 && on[take];
				if (take >= 0) bigSrc[to] = src[take];
			}
		}
	}

	private static boolean same( SmartTexture tx, boolean[] on, int[] src, int a, int b ){
		boolean fa = a >= 0 && on[a], fb = b >= 0 && on[b];
		if (!fa || !fb) return fa == fb;
		return tx.getPixel(src[a] & 0xFFFF, src[a] >>> 16) == tx.getPixel(src[b] & 0xFFFF, src[b] >>> 16);
	}

	//---- shapes that a flat picture cannot give: built voxel by voxel, coloured with its pixels ----

	private static final int N = 16;

	//coins stacked in piles
	void coins( SmartTexture tx, RectF f, float px, float x, float y, float z, float cos, float sin ){
		String key = "coins " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int[] shades = shades(tx, f);
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			//centre x, centre z, coins in the pile
			int[][] piles = {{5, 6, 6}, {11, 7, 4}, {7, 11, 3}, {12, 12, 1}, {2, 11, 1}};
			for (int[] p : piles) for (int h = 0; h < p[2]; h++){
				int shift = h % 2;
				for (int dz = -3; dz <= 2; dz++) for (int dx = -3; dx <= 2; dx++){
					float r = (float)Math.hypot(dx + 0.5f, dz + 0.5f);
					int cx = p[0] + dx + shift*(p[2] > 2 && h == p[2]-1 ? 1 : 0), cz = p[1] + dz;
					if (r > 2.9f || cx < 0 || cz < 0 || cx >= N || cz >= N) continue;
					v[cx + h*N + cz*N*N] = h % 2 == 1 ? shades[0] : r > 2f ? shades[1] : shades[2];
				}
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, cos, sin);
	}

	//a barrel, the same all round: straight hoops, flat below and on top. Colours from the middle of its tile.
	void barrel( SmartTexture tx, RectF f, float px, float x, float y, float z ){
		String key = "barrel " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
			boolean[] on = shape(tx, left, top, N, N, AROUND);
			int high = -1, low = 0;
			for (int j = 0; j < N; j++) if (on[7 + j*N]){ if (high < 0) high = j; low = j; }
			if (high < 0){ high = 2; low = 14; }
			int rows = low - high + 1;
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			for (int h = 0; h < rows; h++){
				int edge = Math.min(h, rows - 1 - h);
				float radius = edge == 0 ? 5.1f : edge < 3 ? 5.8f : 6.4f;
				for (int i = 0; i < N; i++) for (int k = 0; k < N; k++){
					float r = (float)Math.hypot(i - 7.5f, k - 7.5f);
					if (r > radius) continue;
					//the lid: its wood inside a rim of the outline colour
					int row = h == rows - 1 ? high + (r > radius - 1.2f ? 0 : 2) : low - h;
					int col = h == rows - 1 ? 7 : 5 + Math.min(3, Math.min(i, N - 1 - i));
					v[i + h*N + k*N*N] = ((top + row) << 16) | (left + col);
				}
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, 1, 0);
	}

	//a square column with a flat, wider slab on top. Colours from its tile.
	void column( SmartTexture tx, RectF f, float px, float x, float y, float z, float cos, float sin ){
		String key = "column " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			//the shaft: the lower rows of the tile, the same on all four sides
			for (int h = 0; h < 11; h++) for (int i = 4; i < 12; i++) for (int k = 4; k < 12; k++){
				int col = i == 4 || i == 11 ? k : i;
				int row = h == 0 ? 13 : 12 - (h - 1)%6;
				v[i + h*N + k*N*N] = ((top + row) << 16) | (left + col);
			}
			//the slab: its lit edge is the light row of the tile
			for (int h = 11; h < 14; h++) for (int i = 2; i < 14; i++) for (int k = 2; k < 14; k++){
				boolean rim = i == 2 || i == 13 || k == 2 || k == 13;
				int col = i == 2 || i == 13 ? k : i;
				int row = h == 11 ? 5 : h == 12 ? 4 : rim ? 2 : 3;
				v[i + h*N + k*N*N] = ((top + row) << 16) | (left + Math.max(3, Math.min(12, col)));
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, cos, sin);
	}

	//a horn like that of a buffalo: its open mouth is in front, it bends away and ends in a tip up to the right
	void horn( SmartTexture tx, RectF f, float px, float x, float y, float z, float cos, float sin ){
		String key = "horn " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
			//pixels of the picture: two browns of the horn, its rim, the dark inside
			int[] skin = {((top + 5) << 16) | (left + 13), ((top + 6) << 16) | (left + 11), ((top + 7) << 16) | (left + 11)};
			int rim = ((top + 5) << 16) | (left + 12), dark = ((top + 8) << 16) | (left + 6), dim = ((top + 6) << 16) | (left + 4);
			//the line through the middle of the horn
			float[][] p = {{6f, 5.5f, 14f}, {8f, 4f, 4f}, {13.5f, 6f, 5f}, {14f, 14.5f, 9f}};
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			for (int i = 0; i < N; i++) for (int h = 0; h < N; h++) for (int k = 0; k < 14; k++){
				float best = 99, at = 0, wide = 0;
				for (int s = 0; s <= 60; s++){
					float t = s/60f, u = 1 - t;
					float a = u*u*u, b = 3*u*u*t, c = 3*u*t*t, d = t*t*t;
					float dx = i + 0.5f - (a*p[0][0] + b*p[1][0] + c*p[2][0] + d*p[3][0]);
					float dy = h + 0.5f - (a*p[0][1] + b*p[1][1] + c*p[2][1] + d*p[3][1]);
					float dz = k + 0.5f - (a*p[0][2] + b*p[1][2] + c*p[2][2] + d*p[3][2]);
					float r = 0.7f + 4.6f*(float)Math.pow(u, 1.2);
					float off = (float)Math.sqrt(dx*dx + dy*dy + dz*dz);
					if (off - r < best - wide){ best = off; wide = r; at = t; }
				}
				if (best > wide) continue;
				boolean inside = best < wide - 1.8f;
				//open: empty down to the dark at the bottom of the mouth
				if (inside && at < 0.3f) continue;
				//the lip of the mouth is light, the wall behind it darkens towards the bottom
				int texel = inside ? dark
						: k >= 13 ? rim
						: at < 0.4f && best < wide - 0.9f ? (k >= 10 ? dim : dark)
						: best < wide - 0.9f ? dim : skin[(int)(at*7) % 2];
				set(v, i, h, k, texel);
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, cos, sin);
	}

	//a round cage like one for birds: a floor, upright bars, two hoops and a domed top
	void cage( SmartTexture tx, RectF f, float px, float x, float y, float z ){
		String key = "cage " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int[] s = shades(tx, f);
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			for (int h = 0; h < 2; h++) ring(v, h, h == 0 ? 0f : 5f, 6.5f, s[1]);
			for (int k = 0; k < 8; k++){
				double a = 2*Math.PI*k/8 + Math.PI/8;
				for (int h = 2; h < 15; h++){
					float r = h < 10 ? 5.8f : 5.8f*(float)Math.sqrt(Math.max(0, 1 - Math.pow((h - 9)/5.6, 2)));
					set(v, (int)Math.floor(8 + Math.cos(a)*r), h, (int)Math.floor(8 + Math.sin(a)*r), s[2]);
				}
			}
			ring(v, 6, 5.2f, 6.4f, s[2]);
			ring(v, 10, 5.0f, 6.2f, s[2]);
			ring(v, 14, 0f, 2f, s[2]);
			ring(v, 15, 0f, 1f, s[1]);
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, 1, 0);
	}

	//a pot: round belly, narrower neck, open with a rim. Colours from the tile: its lower rows and its rim.
	void pot( SmartTexture tx, RectF f, float px, float x, float y, float z ){
		String key = "pot " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			float[] radius = {4f, 5.5f, 6.5f, 7f, 7f, 6.5f, 5.8f, 5f, 5f, 6f};
			for (int h = 0; h < radius.length; h++){
				//the tile's body is in its lower half, its light rim in the upper rows
				int row = h == radius.length-1 ? 2 : h >= 7 ? 12 : 14 - h/2;
				for (int i = 0; i < N; i++) for (int k = 0; k < N; k++){
					float r = (float)Math.hypot(i - 7.5f, k - 7.5f);
					boolean wall = r <= radius[h] && (h < 2 || r > radius[h] - 1.6f);
					if (!wall) continue;
					int col = Math.max(3, Math.min(12, i));
					v[i + h*N + k*N*N] = ((top + row) << 16) | (left + col);
				}
			}
			//two ears
			for (int i : new int[]{0, 1, 14, 15}) for (int k = 7; k <= 8; k++){
				set(v, i, 6, k, ((top + 12) << 16) | (left + 4));
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, 1, 0);
	}

	private static void set( int[] v, int x, int y, int z, int texel ){
		if (x >= 0 && y >= 0 && z >= 0 && x < N && y < N && z < N) v[x + y*N + z*N*N] = texel;
	}

	private static void ring( int[] v, int h, float inner, float outer, int texel ){
		for (int i = 0; i < N; i++) for (int k = 0; k < N; k++){
			float r = (float)Math.hypot(i - 7.5f, k - 7.5f);
			if (r >= inner && r <= outer) set(v, i, h, k, texel);
		}
	}

	//a dark, a middle and a light pixel of a picture
	private static int[] shades( SmartTexture tx, RectF f ){
		int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
		int fw = Math.round(f.width()*tx.width), fh = Math.round(f.height()*tx.height);
		ArrayList<int[]> found = new ArrayList<>();
		for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
			int p = tx.getPixel(left + i, top + j);
			if ((p >>> 24) < 128) continue;
			int light = ((p >> 16) & 0xFF)*3 + ((p >> 8) & 0xFF)*6 + (p & 0xFF);
			//not the outline and not the floor of a tile
			if (light > 500) found.add(new int[]{light, ((top + j) << 16) | (left + i)});
		}
		java.util.Collections.sort(found, (a, b) -> a[0] - b[0]);
		if (found.isEmpty()) return new int[]{(top << 16) | left, (top << 16) | left, (top << 16) | left};
		return new int[]{found.get(found.size()/12)[1], found.get(found.size()*3/5)[1], found.get(found.size()*9/10)[1]};
	}

	//the outer faces of a block of N*N*N voxels, -1 = empty. It stands on the middle of its floor.
	private static Mesh volume( int[] v ){
		ArrayList<float[]> corners = new ArrayList<>();
		ArrayList<Integer> texel = new ArrayList<>();
		ArrayList<Float> shade = new ArrayList<>();
		for (int i = 0; i < N*N*N; i++){
			if (v[i] < 0) continue;
			int x = i % N, y = i / N % N, z = i / (N*N);
			float x0 = x - N/2f, x1 = x0 + 1, y0 = y, y1 = y0 + 1, z0 = z - N/2f, z1 = z0 + 1;
			if (z == N-1 || v[i + N*N] < 0){ quad(corners, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1); texel.add(v[i]); shade.add(1f); }
			if (z == 0 || v[i - N*N] < 0){ quad(corners, x0,y0,z0, x1,y0,z0, x1,y1,z0, x0,y1,z0); texel.add(v[i]); shade.add(0.75f); }
			if (x == 0 || v[i - 1] < 0){ quad(corners, x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0); texel.add(v[i]); shade.add(0.65f); }
			if (x == N-1 || v[i + 1] < 0){ quad(corners, x1,y0,z0, x1,y0,z1, x1,y1,z1, x1,y1,z0); texel.add(v[i]); shade.add(0.85f); }
			if (y == N-1 || v[i + N] < 0){ quad(corners, x0,y1,z0, x1,y1,z0, x1,y1,z1, x0,y1,z1); texel.add(v[i]); shade.add(0.95f); }
			if (y == 0 || v[i - N] < 0){ quad(corners, x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1); texel.add(v[i]); shade.add(0.55f); }
		}
		return mesh(corners, texel, shade);
	}

	//a skull: the upper rows of the picture of bones are a ball, the bones below lie in front of and behind it
	void skull( SmartTexture tx, RectF f, float px, float x, float y, float z, float cos, float sin ){
		String key = "skull " + System.identityHashCode(tx) + f.left + " " + f.top;
		Mesh m = meshes.get(key);
		if (m == null){
			int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
			int fw = Math.min(N, Math.round(f.width()*tx.width)), fh = Math.min(N, Math.round(f.height()*tx.height));
			boolean[] on = shape(tx, left, top, fw, fh, ALL);
			int high = 0, low = 0;
			for (int i = 0; i < on.length; i++) if (on[i]) low = i / fw;
			for (int i = on.length - 1; i >= 0; i--) if (on[i]) high = i / fw;
			int head = Math.min(low, high + 6);
			float cx = fw/2f, cy = (high + head + 1)/2f, r = (head - high + 1)/2f + 0.5f;
			int[] v = new int[N*N*N];
			java.util.Arrays.fill(v, -1);
			//the colour of bare bone, for the back of the head
			int plain = shades(tx, f)[1];
			for (int j = 0; j < fh; j++) for (int i = 0; i < fw; i++){
				if (!on[i + j*fw]) continue;
				int texel = ((top + j) << 16) | (left + i);
				float dx = i + 0.5f - cx, dy = j + 0.5f - cy;
				float half = j <= head ? (float)Math.sqrt(Math.max(1, r*r*1.3f - dx*dx - dy*dy)) : 2f;
				int from = Math.round(8 - half), to = Math.max(from + 1, Math.round(8 + half));
				for (int k = from; k < to; k++){
					set(v, i + (N - fw)/2, low - j, k, k == to - 1 || j > head ? texel : plain);
				}
			}
			meshes.put(key, m = volume(v));
		}
		emit(tx, m, px, x, y, z, cos, sin);
	}

	//corners in order round the face
	private static void quad( ArrayList<float[]> into, float ax, float ay, float az, float bx, float by, float bz,
	                          float cx, float cy, float cz, float dx, float dy, float dz ){
		into.add(new float[]{ax,ay,az, bx,by,bz, cx,cy,cz, ax,ay,az, cx,cy,cz, dx,dy,dz});
	}
}
