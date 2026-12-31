/*
 * Hand made models for the first person mode (GPL-3.0-or-later): the things that do not walk.
 * Built from boxes, turned shapes and tubes, with small pixel textures painted in code,
 * so they need no asset files.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;

import java.util.Random;

class FirstPersonModels {

	//cells of the material sheet, 16x16 each
	static final int PLAIN = 0, WOOD = 1, STONE = 2, IRON = 3, GOLD = 4, BONE = 5, CRYSTAL = 6, PARCHMENT = 7;

	private static final String KEY = "fp_materials";
	private static final float PI = (float)Math.PI;

	private final FirstPersonView view;
	private float ox, oy, oz, cos = 1, sin = 0;
	private float u0, v0, u1, v1;

	FirstPersonModels( FirstPersonView view ){
		this.view = view;
	}

	private static SmartTexture materials(){
		boolean fresh = !TextureCache.contains(KEY);
		SmartTexture tx = TextureCache.create(KEY, 128, 16);
		if (fresh){
			int[] base = {0xFFFFFF, 0x8A5A2B, 0x8C8A84, 0x4C5058, 0xE0AE2C, 0xE4DCC2, 0x66C8E8, 0xE8D59A};
			Random r = new Random(7);
			for (int m = 0; m < base.length; m++) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++){
				float k = 1f;
				if (m == WOOD)           k = y % 5 == 0 ? 0.55f : 0.85f + 0.2f*r.nextFloat() + (x*3 + y/5*7) % 11 * 0.012f;
				else if (m == STONE)     k = 0.8f + 0.3f*r.nextFloat();
				else if (m == IRON)      k = x % 8 == 2 && y % 8 == 2 ? 1.7f : 0.9f + 0.15f*r.nextFloat();
				else if (m == GOLD)      k = (x + y) % 9 < 2 ? 1.2f : 0.9f + 0.1f*r.nextFloat();
				else if (m == BONE)      k = 0.9f + 0.12f*r.nextFloat();
				else if (m == CRYSTAL)   k = (x + 2*y) % 11 < 3 ? 1.35f : 0.85f + 0.2f*r.nextFloat();
				else if (m == PARCHMENT) k = 0.92f + 0.1f*r.nextFloat();
				tx.bitmap.drawPixel(m*16 + x, y, rgba(base[m], k));
			}
			tx.bitmap(tx.bitmap);
			tx.filter(Texture.NEAREST, Texture.NEAREST);
		}
		return tx;
	}

	private static int rgba( int rgb, float k ){
		int r = Math.min(255, (int)(((rgb >> 16) & 0xFF)*k)), g = Math.min(255, (int)(((rgb >> 8) & 0xFF)*k)),
				b = Math.min(255, (int)((rgb & 0xFF)*k));
		return (r << 24) | (g << 16) | (b << 8) | 0xFF;
	}

	//---- shapes ----

	//every model starts with this: where it stands and which way its front (+z) looks, as in FirstPersonView.crate
	void at( float x, float y, float z, float cos, float sin ){
		ox = x; oy = y; oz = z;
		this.cos = cos; this.sin = sin;
		view.begin(materials());
	}

	void done(){
		view.tr = view.tg = view.tb = 1f;
		view.end();
	}

	private void paint( int material, int tint ){
		u0 = (material*16 + 0.05f) / 128f;
		u1 = (material*16 + 15.95f) / 128f;
		v0 = 0.003f;
		v1 = 0.997f;
		view.tr = ((tint >> 16) & 0xFF)/255f;
		view.tg = ((tint >> 8) & 0xFF)/255f;
		view.tb = (tint & 0xFF)/255f;
	}

	private void paint( int material ){
		paint(material, 0xFFFFFF);
	}

	//light falls from above and a little from the side
	private static float shade( float nx, float ny, float nz ){
		float len = (float)Math.sqrt(nx*nx + ny*ny + nz*nz);
		if (len == 0) return 1f;
		return 0.62f + 0.48f*Math.max(0, (0.35f*nx + 0.82f*ny + 0.45f*nz)/len);
	}

	private void point( float x, float y, float z, float u, float v, float s ){
		view.vertex(ox + cos*x - sin*z, oy + y, oz + sin*x + cos*z, u0 + (u1 - u0)*u, v0 + (v1 - v0)*v, s);
	}

	//corners in order round the face, n = which way it looks
	private void face( float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz ){
		float s = shade(cos*nx - sin*nz, ny, sin*nx + cos*nz);
		point(a[0], a[1], a[2], 0, 1, s); point(b[0], b[1], b[2], 1, 1, s); point(c[0], c[1], c[2], 1, 0, s);
		point(a[0], a[1], a[2], 0, 1, s); point(c[0], c[1], c[2], 1, 0, s); point(d[0], d[1], d[2], 0, 0, s);
	}

	private static float[] p( float x, float y, float z ){
		return new float[]{x, y, z};
	}

	private void box( float x0, float y0, float z0, float x1, float y1, float z1 ){
		face(p(x0,y0,z1), p(x1,y0,z1), p(x1,y1,z1), p(x0,y1,z1), 0, 0, 1);
		face(p(x1,y0,z0), p(x0,y0,z0), p(x0,y1,z0), p(x1,y1,z0), 0, 0, -1);
		face(p(x1,y0,z1), p(x1,y0,z0), p(x1,y1,z0), p(x1,y1,z1), 1, 0, 0);
		face(p(x0,y0,z0), p(x0,y0,z1), p(x0,y1,z1), p(x0,y1,z0), -1, 0, 0);
		face(p(x0,y1,z1), p(x1,y1,z1), p(x1,y1,z0), p(x0,y1,z0), 0, 1, 0);
	}

	//a shape turned round the upright axis: pairs of radius and height, from the bottom up
	private void turned( float cx, float cz, int sides, float leanX, float leanZ, float... profile ){
		for (int i = 0; i + 3 < profile.length; i += 2){
			float r0 = profile[i], y0 = profile[i+1], r1 = profile[i+2], y1 = profile[i+3];
			for (int k = 0; k < sides; k++){
				float a = 2*PI*k/sides + PI/sides, b = 2*PI*(k+1)/sides + PI/sides, m = (a + b)/2;
				float ca = (float)Math.cos(a), sa = (float)Math.sin(a), cb = (float)Math.cos(b), sb = (float)Math.sin(b);
				face(p(cx + ca*r0 + leanX*y0, y0, cz + sa*r0 + leanZ*y0), p(cx + cb*r0 + leanX*y0, y0, cz + sb*r0 + leanZ*y0),
						p(cx + cb*r1 + leanX*y1, y1, cz + sb*r1 + leanZ*y1), p(cx + ca*r1 + leanX*y1, y1, cz + sa*r1 + leanZ*y1),
						(float)Math.cos(m)*(y1 - y0), r0 - r1, (float)Math.sin(m)*(y1 - y0));
			}
		}
	}

	private void round( float cx, float cz, float... profile ){
		turned(cx, cz, 14, 0, 0, profile);
	}

	//a round bar lying along x. from and to: the part of the circle, 0 = front, PI/2 = top
	private void tube( float x0, float x1, float cy, float cz, float r, float from, float to, boolean ends ){
		int n = 10;
		for (int k = 0; k < n; k++){
			float a = from + (to - from)*k/n, b = from + (to - from)*(k+1)/n;
			float ya = cy + r*(float)Math.sin(a), za = cz + r*(float)Math.cos(a);
			float yb = cy + r*(float)Math.sin(b), zb = cz + r*(float)Math.cos(b);
			face(p(x0,ya,za), p(x1,ya,za), p(x1,yb,zb), p(x0,yb,zb), 0, (float)Math.sin((a+b)/2), (float)Math.cos((a+b)/2));
			if (ends){
				face(p(x0,cy,cz), p(x0,ya,za), p(x0,yb,zb), p(x0,cy,cz), -1, 0, 0);
				face(p(x1,cy,cz), p(x1,ya,za), p(x1,yb,zb), p(x1,cy,cz), 1, 0, 0);
			}
		}
	}

	//a board in the upright plane z, from one point to another
	private void beam( float ax, float ay, float bx, float by, float z, float wide, float thick ){
		float len = (float)Math.hypot(bx - ax, by - ay), nx = -(by - ay)/len*wide/2, ny = (bx - ax)/len*wide/2;
		float f = z + thick/2, k = z - thick/2;
		face(p(ax-nx,ay-ny,f), p(bx-nx,by-ny,f), p(bx+nx,by+ny,f), p(ax+nx,ay+ny,f), 0, 0, 1);
		face(p(bx-nx,by-ny,k), p(ax-nx,ay-ny,k), p(ax+nx,ay+ny,k), p(bx+nx,by+ny,k), 0, 0, -1);
		face(p(ax+nx,ay+ny,f), p(bx+nx,by+ny,f), p(bx+nx,by+ny,k), p(ax+nx,ay+ny,k), nx, ny, 0);
		face(p(ax-nx,ay-ny,k), p(bx-nx,by-ny,k), p(bx-nx,by-ny,f), p(ax-nx,ay-ny,f), -nx, -ny, 0);
	}

	//a soft dark patch under something that stands on the floor
	void shadow( float x, float z, float r ){
		at(x, 0, z, 1, 0);
		paint(PLAIN, 0x111111);
		for (int k = 0; k < 12; k++){
			float a = 2*PI*k/12, b = 2*PI*(k+1)/12;
			float[] c = p(0, 0.008f, 0);
			face(c, p((float)Math.cos(a)*r, 0.008f, (float)Math.sin(a)*r), p((float)Math.cos(b)*r, 0.008f, (float)Math.sin(b)*r), c, 0, 1, 0);
		}
		done();
	}

	//---- chests and graves ----

	enum Chest { WOODEN, GOLDEN, CRYSTAL_CHEST }

	void chest( float x, float z, float cos, float sin, Chest kind ){
		at(x, 0, z, cos, sin);
		int body = kind == Chest.WOODEN ? WOOD : kind == Chest.GOLDEN ? GOLD : CRYSTAL;
		int band = kind == Chest.CRYSTAL_CHEST ? GOLD : IRON;
		float w = 0.36f, d = 0.25f, h = 0.34f;
		paint(body);
		box(-w, 0.03f, -d, w, h, d);
		tube(-w, w, h, 0, d, 0, PI, true);
		paint(band);
		//rim between box and lid, bottom edge, corners and two straps over the lid
		box(-w-0.015f, h-0.035f, -d-0.015f, w+0.015f, h+0.025f, d+0.015f);
		box(-w-0.015f, 0, -d-0.015f, w+0.015f, 0.06f, d+0.015f);
		for (int i = -1; i <= 1; i += 2){
			for (int j = -1; j <= 1; j += 2) box(i*w-0.035f, 0, j*d-0.035f, i*w+0.035f, h, j*d+0.035f);
			tube(i*0.2f-0.035f, i*0.2f+0.035f, h, 0, d+0.015f, 0, PI, false);
			box(i*0.2f-0.035f, 0.06f, d, i*0.2f+0.035f, h, d+0.012f);
		}
		//lock
		paint(kind == Chest.GOLDEN ? IRON : GOLD);
		box(-0.075f, h-0.12f, d, 0.075f, h+0.07f, d+0.045f);
		paint(PLAIN, 0x141414);
		box(-0.018f, h-0.075f, d+0.045f, 0.018f, h-0.005f, d+0.05f);
		done();
	}

	//a headstone on a low mound
	void grave( float x, float z, float cos, float sin, int tint ){
		at(x, 0, z, cos, sin);
		paint(STONE, 0x8A7A66);
		round(0, 0.1f, 0.34f, 0f, 0.26f, 0.07f, 0.1f, 0.11f, 0f, 0.115f);
		paint(STONE, tint);
		box(-0.3f, 0, -0.28f, 0.3f, 0.09f, -0.08f);
		box(-0.24f, 0.09f, -0.25f, 0.24f, 0.55f, -0.11f);
		//rounded top: a short bar lying front to back
		for (int k = 0; k < 8; k++){
			float a = PI*k/8, b = PI*(k+1)/8;
			float[] m = p(0, 0.55f, -0.11f), n = p(0, 0.55f, -0.25f);
			float[] af = p(0.24f*(float)Math.cos(a), 0.55f + 0.2f*(float)Math.sin(a), -0.11f), bf = p(0.24f*(float)Math.cos(b), 0.55f + 0.2f*(float)Math.sin(b), -0.11f);
			float[] ak = p(af[0], af[1], -0.25f), bk = p(bf[0], bf[1], -0.25f);
			face(m, af, bf, m, 0, 0, 1);
			face(n, bk, ak, n, 0, 0, -1);
			face(af, ak, bk, bf, (float)Math.cos((a+b)/2), (float)Math.sin((a+b)/2), 0);
		}
		paint(PLAIN, 0x33302C);
		box(-0.025f, 0.34f, -0.11f, 0.025f, 0.64f, -0.104f);
		box(-0.11f, 0.5f, -0.11f, 0.11f, 0.55f, -0.104f);
		done();
	}

	void bones( float x, float z, float cos, float sin, boolean cloth ){
		at(x, 0, z, cos, sin);
		if (cloth){
			paint(PLAIN, 0x6B2F2A);
			box(-0.3f, 0, -0.2f, 0.24f, 0.035f, 0.2f);
		}
		paint(BONE);
		//skull
		round(0.2f, 0.1f, 0.05f, 0f, 0.1f, 0.04f, 0.125f, 0.12f, 0.1f, 0.19f, 0.045f, 0.23f, 0f, 0.235f);
		//spine and ribs
		tube(-0.22f, 0.12f, 0.05f, -0.08f, 0.022f, 0, 2*PI, true);
		for (int i = 0; i < 4; i++) tube(-0.16f + i*0.07f, -0.135f + i*0.07f, 0.03f, -0.08f, 0.11f - i*0.008f, 0, PI, false);
		//long bones
		beam(-0.32f, 0.03f, -0.04f, 0.045f, 0.16f, 0.045f, 0.05f);
		beam(-0.2f, 0.03f, 0.06f, 0.03f, 0.27f, 0.045f, 0.05f);
		for (float[] e : new float[][]{{-0.32f, 0.16f}, {-0.04f, 0.16f}, {-0.2f, 0.27f}, {0.06f, 0.27f}}){
			round(e[0], e[1], 0.025f, 0.005f, 0.045f, 0.035f, 0.025f, 0.065f, 0f, 0.07f);
		}
		paint(PLAIN, 0x17120E);
		box(0.15f, 0.11f, 0.205f, 0.19f, 0.15f, 0.226f);
		box(0.22f, 0.11f, 0.205f, 0.26f, 0.15f, 0.226f);
		done();
	}

	//---- furniture of the levels ----

	void barrel( float x, float z ){
		at(x, 0, z, 1, 0);
		paint(WOOD);
		round(0, 0, 0.27f, 0f, 0.33f, 0.2f, 0.35f, 0.4f, 0.33f, 0.6f, 0.27f, 0.8f);
		paint(WOOD, 0x9A8070);
		round(0, 0, 0.27f, 0.8f, 0.24f, 0.77f, 0f, 0.775f);
		paint(IRON);
		for (float y : new float[]{0.07f, 0.24f, 0.55f, 0.71f}){
			float r = 0.362f - 0.55f*(y - 0.4f)*(y - 0.4f);
			round(0, 0, r, y - 0.028f, r, y + 0.028f);
		}
		done();
	}

	void cage( float x, float z ){
		at(x, 0, z, 1, 0);
		paint(IRON, 0xB8B8C0);
		round(0, 0, 0.36f, 0f, 0.36f, 0.08f, 0f, 0.085f);
		for (int k = 0; k < 10; k++){
			float a = 2*PI*k/10, bx = 0.31f*(float)Math.cos(a), bz = 0.31f*(float)Math.sin(a);
			turned(bx, bz, 6, 0, 0, 0.022f, 0.08f, 0.022f, 0.95f);
		}
		for (float y : new float[]{0.5f, 0.93f}) round(0, 0, 0.335f, y, 0.335f, y + 0.045f, 0.29f, y + 0.045f, 0.29f, y);
		round(0, 0, 0.33f, 0.97f, 0.2f, 1.08f, 0.06f, 1.13f, 0.06f, 1.19f, 0f, 1.2f);
		done();
	}

	void ironBox( float x, float z ){
		at(x, 0, z, 1, 0);
		paint(IRON, 0xA09890);
		box(-0.34f, 0, -0.34f, 0.34f, 0.66f, 0.34f);
		paint(IRON, 0xD8D0C8);
		for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) box(i*0.34f-0.04f, 0, j*0.34f-0.04f, i*0.34f+0.04f, 0.7f, j*0.34f+0.04f);
		for (int i = -1; i <= 1; i += 2){
			beam(-0.32f, 0.04f, 0.32f, 0.62f, i*0.35f, 0.08f, 0.03f);
			beam(-0.32f, 0.62f, 0.32f, 0.04f, i*0.35f, 0.08f, 0.03f);
		}
		done();
	}

	void urn( float x, float z ){
		at(x, 0, z, 1, 0);
		paint(STONE, 0xF0C8BC);
		round(0, 0, 0.24f, 0f, 0.24f, 0.06f, 0.12f, 0.1f, 0.14f, 0.16f, 0.33f, 0.36f, 0.3f, 0.56f, 0.15f, 0.68f, 0.14f, 0.76f, 0.23f, 0.82f, 0.19f, 0.84f, 0f, 0.8f);
		paint(GOLD);
		round(0, 0, 0.335f, 0.37f, 0.335f, 0.43f);
		done();
	}

	void cauldron( float x, float z, float time ){
		at(x, 0, z, 1, 0);
		paint(IRON, 0x80828C);
		for (int k = 0; k < 3; k++){
			float a = 2*PI*k/3 + 0.5f;
			turned(0.25f*(float)Math.cos(a), 0.25f*(float)Math.sin(a), 6, 0, 0, 0.03f, 0f, 0.055f, 0.2f);
		}
		round(0, 0, 0f, 0.12f, 0.24f, 0.16f, 0.39f, 0.34f, 0.38f, 0.52f, 0.31f, 0.62f, 0.37f, 0.66f, 0.37f, 0.7f, 0.3f, 0.7f, 0.29f, 0.6f);
		paint(PLAIN, 0x3FD060);
		round(0, 0, 0.31f, 0.645f, 0f, 0.65f);
		for (int i = 0; i < 6; i++){
			float t = (time*0.5f + i*0.17f) % 1f, a = i*2.3f, s = 0.04f*(1f - t) + 0.008f;
			paint(PLAIN, 0x8CF5A0);
			round(0.19f*(float)Math.cos(a), 0.19f*(float)Math.sin(a), 0f, 0.65f + t*0.3f - s, s, 0.65f + t*0.3f, 0f, 0.65f + t*0.3f + s);
		}
		done();
	}

	void barricade( float x, float z, float cos, float sin ){
		at(x, 0, z, cos, sin);
		paint(WOOD, 0xC8B090);
		for (float bx : new float[]{-0.42f, 0f, 0.42f}) box(bx - 0.05f, 0, -0.05f, bx + 0.05f, 1.05f - Math.abs(bx)*0.2f, 0.05f);
		paint(WOOD);
		beam(-0.49f, 0.2f, 0.49f, 0.82f, 0.08f, 0.13f, 0.05f);
		beam(-0.49f, 0.8f, 0.49f, 0.24f, -0.08f, 0.13f, 0.05f);
		beam(-0.49f, 0.55f, 0.49f, 0.6f, 0.11f, 0.11f, 0.04f);
		paint(IRON);
		for (float bx : new float[]{-0.42f, 0f, 0.42f}) box(bx - 0.015f, 0.56f, 0.13f, bx + 0.015f, 0.59f, 0.145f);
		done();
	}

	void statue( float x, float z, float cos, float sin, int tint ){
		at(x, 0, z, cos, sin);
		paint(STONE, 0xB8B8B0);
		box(-0.34f, 0, -0.34f, 0.34f, 0.1f, 0.34f);
		box(-0.26f, 0.1f, -0.26f, 0.26f, 0.38f, 0.26f);
		box(-0.3f, 0.38f, -0.3f, 0.3f, 0.44f, 0.3f);
		paint(STONE, tint);
		//robe, chest, head
		round(0, 0, 0.22f, 0.44f, 0.13f, 0.82f, 0.12f, 0.88f, 0.17f, 1.04f, 0.15f, 1.1f, 0.05f, 1.13f);
		round(0, 0, 0.055f, 1.12f, 0.1f, 1.19f, 0.095f, 1.27f, 0.05f, 1.33f, 0f, 1.34f);
		for (int i = -1; i <= 1; i += 2){
			beam(i*0.17f, 1.06f, i*0.21f, 0.86f, 0.02f, 0.08f, 0.09f);
			beam(i*0.21f, 0.87f, i*0.03f, 0.84f, 0.13f, 0.07f, 0.08f);
		}
		//a sword held point down
		paint(IRON, 0xE8E8F0);
		box(-0.025f, 0.45f, 0.17f, 0.025f, 0.82f, 0.195f);
		box(-0.09f, 0.82f, 0.16f, 0.09f, 0.855f, 0.205f);
		box(-0.02f, 0.855f, 0.165f, 0.02f, 0.93f, 0.2f);
		done();
	}

	void crystals( float x, float z, int seed ){
		Random r = new Random(seed);
		at(x, 0, z, 1, 0);
		for (int i = 0; i < 6; i++){
			paint(CRYSTAL, i % 2 == 0 ? 0xC0F0FF : 0x90C0FF);
			float cx = i == 0 ? 0 : 0.26f*(float)Math.cos(i*1.26f), cz = i == 0 ? 0 : 0.26f*(float)Math.sin(i*1.26f);
			float h = i == 0 ? 1.15f : 0.35f + 0.4f*r.nextFloat(), rad = i == 0 ? 0.14f : 0.09f;
			turned(cx, cz, 6, cx*0.7f, cz*0.7f, rad*0.8f, 0f, rad, h*0.75f, 0f, h);
		}
		done();
	}

	void boulder( float x, float z, int seed ){
		Random r = new Random(seed);
		at(x, 0, z, 1, 0);
		paint(STONE);
		turned(0, 0, 7, r.nextFloat()*0.1f - 0.05f, 0, 0.3f, 0f, 0.42f, 0.22f, 0.36f, 0.5f, 0.18f, 0.68f, 0f, 0.72f);
		turned(0.27f, 0.2f, 5, 0, 0, 0.14f, 0f, 0.15f, 0.12f, 0f, 0.24f);
		done();
	}

	void pedestal( float x, float z ){
		at(x, 0, z, 1, 0);
		paint(STONE, 0xC8C4B8);
		box(-0.38f, 0, -0.38f, 0.38f, 0.08f, 0.38f);
		box(-0.28f, 0.08f, -0.28f, 0.28f, 0.2f, 0.28f);
		box(-0.34f, 0.2f, -0.34f, 0.34f, 0.27f, 0.34f);
		done();
	}

	void well( float x, float z, boolean full ){
		at(x, 0, z, 1, 0);
		paint(STONE);
		turned(0, 0, 12, 0, 0, 0.44f, 0f, 0.44f, 0.3f, 0.46f, 0.3f, 0.46f, 0.38f, 0.32f, 0.38f, 0.32f, 0.05f);
		paint(PLAIN, full ? 0x3A8FD8 : 0x101010);
		turned(0, 0, 12, 0, 0, 0.32f, full ? 0.24f : 0.02f, 0f, full ? 0.245f : 0.025f);
		done();
	}

	//---- loose items ----

	void coins( float x, float y, float z, int seed ){
		Random r = new Random(seed);
		at(x, y, z, 1, 0);
		for (int i = 0; i < 7; i++){
			float cx = i < 3 ? 0 : 0.17f*(float)Math.cos(i*1.7f) + 0.04f*r.nextFloat(), cz = i < 3 ? 0 : 0.17f*(float)Math.sin(i*1.7f);
			float base = i < 3 ? i*0.032f : 0;
			paint(GOLD, i % 2 == 0 ? 0xFFFFFF : 0xE8D8B0);
			round(cx, cz, 0.08f, base, 0.085f, base + 0.028f, 0.06f, base + 0.028f, 0f, base + 0.034f);
		}
		done();
	}

	void potion( float x, float y, float z, int color ){
		at(x, y, z, 1, 0);
		paint(CRYSTAL, color);
		round(0, 0, 0.08f, 0f, 0.14f, 0.05f, 0.15f, 0.12f, 0.11f, 0.2f, 0.05f, 0.235f);
		paint(CRYSTAL, 0xE8F4F8);
		round(0, 0, 0.05f, 0.235f, 0.045f, 0.32f, 0.065f, 0.33f, 0.065f, 0.35f);
		paint(WOOD, 0xE0C090);
		round(0, 0, 0.045f, 0.35f, 0.04f, 0.41f, 0f, 0.415f);
		done();
	}

	void scroll( float x, float y, float z, float cos, float sin ){
		at(x, y, z, cos, sin);
		paint(PARCHMENT);
		tube(-0.2f, 0.2f, 0.08f, 0, 0.075f, 0, 2*PI, true);
		paint(WOOD);
		tube(-0.26f, 0.26f, 0.08f, 0, 0.022f, 0, 2*PI, true);
		paint(PLAIN, 0xC03028);
		tube(-0.03f, 0.03f, 0.08f, 0, 0.082f, 0, 2*PI, false);
		done();
	}
}
