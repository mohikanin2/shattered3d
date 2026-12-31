/*
 * Still things as 3D models made only from the pictures of the game (GPL-3.0-or-later).
 * The front of a model is the picture itself, pixel for pixel. The depth follows from what
 * the thing is, and the sides, top and back repeat pixels of the front, so its lines go on.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.watabou.gltextures.SmartTexture;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

class FirstPersonVoxels {

	//BOX: straight sides, depth pixels deep. CHEST: a box with a rounded lid and a lock that sticks out one pixel.
	//ROUND: every row is round, depth = how deep compared with its width. FLAT: cut out, depth pixels thick.
	enum Kind { BOX, CHEST, ROUND, FLAT }

	//where the chest of the game has its lock, in pixels of its frame
	private static final int LOCK_LEFT = 6, LOCK_RIGHT = 9, LOCK_TOP = 7, LOCK_BOTTOM = 9;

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
		if (tx == null || tx.bitmap == null) return;
		int left = Math.round(f.left*tx.width), top = Math.round(f.top*tx.height);
		int fw = Math.round(f.width()*tx.width), fh = Math.round(f.height()*tx.height);
		if (fw <= 0 || fh <= 0) return;
		String key = System.identityHashCode(tx) + " " + left + " " + top + " " + fw + " " + fh + " " + kind + " " + depth + floor;
		Mesh m = meshes.get(key);
		if (m == null) meshes.put(key, m = build(tx, left, top, fw, fh, kind, depth, floor));

		view.begin(tx);
		for (int i = 0; i < m.texel.length; i++){
			int sx = m.texel[i] & 0xFFFF, sy = m.texel[i] >>> 16;
			float u = (sx + 0.5f) / tx.width, v = (sy + 0.5f) / tx.height;
			for (int k = 0; k < 6; k++){
				int c = i*18 + k*3;
				float mx = m.corners[c]*px, mz = m.corners[c+2]*px;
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

	private static Mesh build( SmartTexture tx, int left, int top, int fw, int fh, Kind kind, float depth, int floor ){
		boolean[] on = shape(tx, left, top, fw, fh, floor);
		//the sheet pixel behind every pixel of the model
		int[] src = new int[fw*fh];
		for (int i = 0; i < fw*fh; i++) src[i] = ((top + i/fw) << 16) | (left + i%fw);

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
			if (kind == Kind.ROUND){
				int a = i, b = i;
				while (a > 0 && on[a - 1 + j*fw]) a--;
				while (b < fw - 1 && on[b + 1 + j*fw]) b++;
				float r = (b - a + 1)/2f, off = i + 0.5f - (a + b + 1)/2f;
				n = Math.round(2*depth*(float)Math.sqrt(Math.max(0, r*r - off*off)));
			} else if (kind == Kind.CHEST && j < LOCK_TOP){
				//the lid curves towards the back and the front
				float up = (LOCK_TOP - 0.5f - j) / (LOCK_TOP - highest + 0.5f);
				n = 2*Math.round(depth/2 * (float)Math.sqrt(Math.max(0, 1 - 0.8f*up*up)));
			} else {
				n = Math.round(depth);
			}
			deep[i + j*fw] = Math.max(1, n);
			most = Math.max(most, deep[i + j*fw]);
		}

		int D = most + 1; //one spare layer in front for the lock
		boolean[] full = new boolean[fw*fh*D];
		int[] first = new int[fw*fh], last = new int[fw*fh];
		for (int i = 0; i < fw*fh; i++){
			if (deep[i] == 0) continue;
			first[i] = (most - deep[i])/2;
			last[i] = first[i] + deep[i] - 1;
			if (kind == Kind.CHEST && lock(i % fw, i / fw)) last[i]++;
			for (int k = first[i]; k <= last[i]; k++) full[i + k*fw*fh] = true;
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
			boolean lock = kind == Kind.CHEST && lock(i, j);

			//front: the picture itself
			if (k == D-1 || !full[c + (k+1)*fw*fh]){
				quad(corners, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1);
				texel.add(src[c]); shade.add(1f);
			}
			//back: the same, without the lock of a chest
			if (k == 0 || !full[c + (k-1)*fw*fh]){
				quad(corners, x0,y0,z0, x1,y0,z0, x1,y1,z0, x0,y1,z0);
				texel.add(lock ? src[LOCK_LEFT - 1 + j*fw] : src[c]); shade.add(0.8f);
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
				texel.add(src[s]); shade.add(0.72f);
			}
			if (j == 0 || !full[c - fw + k*fw*fh]){
				quad(corners, x0,y1,z0, x1,y1,z0, x1,y1,z1, x0,y1,z1);
				int s = c;
				if (boxy){
					//the upper rows of the front laid over the top, so upright lines run on to the back
					int row = Math.min(highest + Math.min(in, 4), lowest);
					if (on[i + row*fw]) s = i + row*fw;
				} else if (j + 1 < fh && on[c + fw]){
					s = c + fw;
				}
				texel.add(src[s]); shade.add(0.9f);
			}
			if (j == fh-1 || !full[c + fw + k*fw*fh]){
				quad(corners, x0,y0,z0, x1,y0,z0, x1,y0,z1, x0,y0,z1);
				texel.add(src[c]); shade.add(0.55f);
			}
		}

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

	private static boolean lock( int i, int j ){
		return i >= LOCK_LEFT && i <= LOCK_RIGHT && j >= LOCK_TOP && j <= LOCK_BOTTOM;
	}

	//corners in order round the face
	private static void quad( ArrayList<float[]> into, float ax, float ay, float az, float bx, float by, float bz,
	                          float cx, float cy, float cz, float dx, float dy, float dz ){
		into.add(new float[]{ax,ay,az, bx,by,bz, cx,cy,cz, ax,ay,az, cx,cy,cz, dx,dy,dz});
	}
}
