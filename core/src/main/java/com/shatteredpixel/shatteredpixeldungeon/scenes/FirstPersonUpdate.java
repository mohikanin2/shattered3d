/*
 * Updates of the 3D version (GPL-3.0-or-later).
 * Downloads the latest installer from a public GitHub Release (no login needed, unlike a
 * workspace share link) and launches it - visibly, only when the user clicks Update, and
 * only ever writing to a fresh temp file. It never touches its own running files, which is
 * the behaviour that got an earlier build flagged as a trojan dropper.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;

public class FirstPersonUpdate {

	//raise this with every published build
	public static final int BUILD = 13;

	private static final String URL_ = "https://github.com/mohikanin2/shattered3d/releases/latest/download/Shattered3DSetup.exe";

	public enum State { IDLE, DOWNLOADING, LAUNCHING, FAILED }

	public static volatile State state = State.IDLE;
	public static volatile int percent = 0;
	public static volatile String error = "";

	public static synchronized void start(){
		if (state == State.DOWNLOADING || state == State.LAUNCHING) return;
		state = State.DOWNLOADING;
		percent = 0;
		Thread t = new Thread(() -> {
			try {
				run();
			} catch (Exception e) {
				error = e.getMessage() == null ? e.toString() : e.getMessage();
				state = State.FAILED;
			}
		}, "update");
		t.setDaemon(true);
		t.start();
	}

	private static void run() throws Exception {
		File out = new File(System.getProperty("java.io.tmpdir"), "Shattered3DSetup.exe");
		HttpURLConnection c = openFollowingRedirects(new URL(URL_));
		long size = c.getContentLengthLong();
		try (InputStream in = c.getInputStream(); OutputStream os = Files.newOutputStream(out.toPath())) {
			byte[] buf = new byte[65536];
			long total = 0;
			for (int n; (n = in.read(buf)) > 0; ) {
				os.write(buf, 0, n);
				total += n;
				if (size > 0) percent = (int)(100 * total / size);
			}
		}
		if (out.length() < 1_000_000) throw new IOException("downloaded file looks too small");

		state = State.LAUNCHING;
		new ProcessBuilder(out.getAbsolutePath()).start();
		Thread.sleep(500);
		System.exit(0);
	}

	//follows redirects by hand, checking https at every hop (GitHub release assets redirect once)
	private static HttpURLConnection openFollowingRedirects(URL url) throws IOException {
		for (int i = 0; i < 5; i++){
			if (!url.getProtocol().equals("https")) throw new IOException("updates need https");
			HttpURLConnection c = (HttpURLConnection) url.openConnection();
			c.setInstanceFollowRedirects(false);
			c.setConnectTimeout(10000);
			c.setReadTimeout(20000);
			int code = c.getResponseCode();
			if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308){
				String loc = c.getHeaderField("Location");
				if (loc == null) throw new IOException("redirect without a location");
				url = new URL(url, loc);
				continue;
			}
			if (code != 200) throw new IOException("server answered " + code);
			return c;
		}
		throw new IOException("too many redirects");
	}
}
