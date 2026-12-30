/*
 * Updates of the 3D version (GPL-3.0-or-later).
 * There is no silent self-update anymore: a program that quietly downloads and swaps its
 * own executable looks exactly like a trojan dropper to antivirus software, and got this
 * build quarantined. Instead this opens the download page in the user's own browser -
 * one click in the game, one click to run the installer they get, nothing done in the
 * background and no file on disk is touched by the game itself.
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;

public class FirstPersonUpdate {

	//raise this with every published build
	public static final int BUILD = 3;

	public enum State { IDLE, OPENED, FAILED }

	public static volatile State state = State.IDLE;
	public static volatile String error = "";

	//opens the update page in the system browser; does not touch any file itself
	public static synchronized void start(){
		try {
			String dir = System.getProperty("fp.app");
			if (dir == null) throw new Exception("start the game with Shattered3D.exe");
			File file = new File(dir, "update-url.txt");
			String address = file.exists() ? new String(Files.readAllBytes(file.toPath()), "UTF-8").trim() : "";
			if (address.isEmpty()) throw new Exception("no update address set");
			if (!address.startsWith("https://")) throw new Exception("updates need https");

			if (!browse(address)) throw new Exception("could not open the browser");
			state = State.OPENED;
		} catch (Exception e) {
			error = e.getMessage() == null ? e.toString() : e.getMessage();
			state = State.FAILED;
		}
	}

	//tries java.awt.Desktop first, then falls back to the Windows shell handler
	private static boolean browse(String address) {
		try {
			if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
				Desktop.getDesktop().browse(new URI(address));
				return true;
			}
		} catch (Exception ignored) {}
		if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
			try {
				new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", address).start();
				return true;
			} catch (Exception ignored) {}
		}
		return false;
	}
}
