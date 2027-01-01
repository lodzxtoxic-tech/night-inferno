package zx.inferno;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

final class Config {
	static final String[] HUD = {"FPS", "CPS", "Ping", "Coordinates", "Direction", "Armor", "Cooldown", "Keystrokes"};
	private static final Properties P = new Properties();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nightinferno.properties");
	static boolean on(String k) { return Boolean.parseBoolean(P.getProperty(k, "true")); }
	static int num(String k) { try { return Integer.parseInt(P.getProperty(k, "0")); } catch (NumberFormatException e) { return 0; } }
	static String get(String k) { return P.getProperty(k); }
	static void set(String k, Object v) { P.setProperty(k, String.valueOf(v)); save(); }
	static void remove(String... keys) { for (String k : keys) P.remove(k); save(); }
	static void put(String k, Object v) { P.setProperty(k, String.valueOf(v)); }
	private static Path slot(int n) { return FILE.resolveSibling("nightinferno-slot" + n + ".properties"); }
	static boolean saveSlot(int n) {
		Properties copy = new Properties();
		copy.putAll(P);
		copy.keySet().removeIf(k -> k.toString().startsWith("old") || k.toString().startsWith("macro"));
		try (Writer w = Files.newBufferedWriter(slot(n))) { copy.store(w, "slot"); return true; } catch (IOException e) { e.printStackTrace(); return false; }
	}
	static boolean loadSlot(int n) {
		Properties in = new Properties();
		try (Reader r = Files.newBufferedReader(slot(n))) { in.load(r); } catch (IOException | IllegalArgumentException e) { return false; }
		// keep the video-settings backup, replace everything else
		P.keySet().removeIf(k -> !k.toString().startsWith("old") && !k.toString().startsWith("macro"));
		in.keySet().removeIf(k -> k.toString().startsWith("old") || k.toString().startsWith("macro"));
		P.putAll(in);
		save();
		return true;
	}
	static void load() {
		if (!Files.exists(FILE)) return;
		try (Reader r = Files.newBufferedReader(FILE)) { P.load(r); } catch (IOException | IllegalArgumentException e) { e.printStackTrace(); }
	}
	static void save() {
		try (Writer w = Files.newBufferedWriter(FILE)) { P.store(w, "NIGHT INFERNO"); } catch (IOException e) { e.printStackTrace(); }
	}
}
