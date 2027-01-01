package zx.inferno;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Draws the neon dashboard. Layout is in 640x400 units (half of the 1280x800 design). */
final class MenuScreen extends Screen {
	private static final int RED = 0xFFFF2D55, BLUE = 0xFF1E90FF, CYAN = 0xFF00D9FF, CARD = 0xFF11131F, GREY = 0xFFAAB0C8, WHITE = 0xFFFFFFFF;
	private static final String[] NAV = {"Dashboard", "PvP HUD", "FPS engine", "Aura (soon)", "Sky (soon)", "HUD editor", "Profiles", "Diagnostics"};
	private static final String[] CROSS = {"Vanilla", "White", "Purple", "Red"};
	private static final String[] SHORT = {"FPS", "CPS", "Ping", "XYZ", "Dir", "Armor", "CD", "Keys"};
	private static final int[] history = new int[12];
	private static int page;
	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {}
	private final List<Hit> hits = new ArrayList<>();
	private GuiGraphicsExtractor g;
	private float s;
	private int ox, oy;
	private long sampled;
	private String status = "";
	private final long opened = System.currentTimeMillis();
	private final float[] knob = new float[Config.HUD.length];
	private final float[] bar = new float[history.length];
	private long lastFrame = opened;
	private float blend;
	private int mx, my;

	MenuScreen() {
		super(Component.literal("NIGHT INFERNO ULTRA"));
		// start each toggle in its saved position, so nothing jumps on open
		for (int i = 0; i < knob.length; i++) knob[i] = Config.on(Config.HUD[i]) ? 1 : 0;
	}

	private float ease(float current, float target) { return current + (target - current) * blend; }
	private boolean hover(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private int px(int x) { return x; }
	private int py(int y) { return y; }
	private void rect(int x, int y, int w, int h, int c) { g.fill(px(x), py(y), px(x + w), py(y + h), c); }
	// rounded corners drawn row by row
	private void round(int x, int y, int w, int h, int c) {
		int r = Math.min(6, Math.min(w, h) / 2);
		rect(x, y + r, w, h - 2 * r, c);
		for (int i = 0; i < r; i++) {
			double d = r - i - 0.5;
			int in = (int) Math.round(r - Math.sqrt(r * r - d * d));
			rect(x + in, y + i, w - 2 * in, 1, c);
			rect(x + in, y + h - 1 - i, w - 2 * in, 1, c);
		}
	}
	private void card(int x, int y, int w, int h, int edge) {
		round(x - 3, y - 3, w + 6, h + 6, edge & 0x30FFFFFF);
		round(x, y, w, h, edge);
		round(x + 1, y + 1, w - 2, h - 2, CARD);
	}
	private void text(String t, int x, int y, int c) { g.text(font, t, px(x), py(y), c, false); }
	private void big(String t, int x, int y, int c) {
		float k = 3f;
		g.pose().pushMatrix();
		g.pose().translate(px(x), py(y));
		g.pose().scale(k, k);
		g.text(font, t, 0, 0, c, false);
		g.pose().popMatrix();
	}
	private void area(int x, int y, int w, int h, Runnable action) { hits.add(new Hit(px(x), py(y), px(x + w), py(y + h), action)); }
	private void button(String t, int x, int y, int w, Runnable action) {
		round(x, y, w, 22, CYAN);
		round(x + 1, y + 1, w - 2, 20, hover(x, y, w, 22) ? 0xFF1C3A52 : CARD);
		g.centeredText(font, t, px(x + w / 2), py(y + 11) - 4, WHITE);
		area(x, y, w, 22, action);
	}
	private void line(int x1, int y1, int x2, int y2, int c) {
		int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
		for (int i = 0; i <= steps; i++) rect(x1 + (x2 - x1) * i / steps, y1 + (y2 - y1) * i / steps, 2, 2, c);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		g = graphics;
		s = Math.min(width / 640f, height / 400f);
		ox = Math.round((width - 640 * s) / 2);
		oy = Math.round((height - 400 * s) / 2);
		hits.clear();
		long time = System.currentTimeMillis();
		blend = 1f - (float) Math.exp(-(time - lastFrame) / 70.0);
		lastFrame = time;
		mx = (int) ((mouseX - ox) / s);
		my = (int) ((mouseY - oy) / s);
		float left = 1f - Math.min(1f, (time - opened) / 220f);
		int fps = minecraft.getFps();
		long now = System.currentTimeMillis();
		if (now - sampled > 500) {
			sampled = now;
			System.arraycopy(history, 1, history, 0, history.length - 1);
			history[history.length - 1] = fps;
		}
		g.fill(0, 0, width, height, 0xFF05060C);
		g.pose().pushMatrix();
		g.pose().translate(ox, oy + left * left * left * 16f);
		g.pose().scale(s, s);
		nav();
		if (page == 0) dashboard(fps, now);
		else if (page == 1) {
			card(216, 20, 414, 360, BLUE);
			text("PvP HUD", 236, 36, WHITE);
			int style = Math.floorMod(Config.num("Crosshair"), 4);
			button("Crosshair: " + CROSS[style], 236, 64, 180, () -> Config.set("Crosshair", (style + 1) % 4));
			boolean right = "true".equals(Config.get("HudRight"));
			button("HUD side: " + (right ? "RIGHT" : "LEFT"), 236, 96, 180, () -> { Config.set("HudRight", !right); Config.remove("HudX", "HudY"); });
		} else {
			card(216, 20, 414, 360, BLUE);
			text("FPS engine - current FPS " + fps, 236, 36, WHITE);
			button("Max FPS", 236, 64, 180, () -> preset(6, 5, false));
			button("Ultra Low", 236, 96, 180, () -> preset(4, 5, false));
			button("Balanced", 236, 128, 180, () -> preset(10, 8, true));
			button("Restore video", 236, 160, 180, this::restore);
		}
		text(status, 10, 380, GREY);
		g.pose().popMatrix();
	}

	private void nav() {
		for (int i = 0; i < NAV.length; i++) {
			int n = i, y = 10 + i * 24;
			if (page == i) round(10, y, 188, 20, RED);
			else if (i != 3 && i != 4 && hover(10, y, 188, 20)) round(10, y, 188, 20, 0x30FFFFFF);
			text(NAV[i], 20, y + 6, i == 3 || i == 4 ? 0xFF666B80 : WHITE);
			if (i < 3) area(10, y, 188, 20, () -> page = n);
		}
		area(10, 130, 188, 20, () -> minecraft.gui.setScreen(new HudEditor()));
		area(10, 154, 188, 20, () -> minecraft.gui.setScreen(new Profiles()));
		area(10, 178, 188, 20, () -> status = Diagnostics.export() ? "Diagnostics exported" : "Export failed");
	}

	private void dashboard(int fps, long now) {
		card(216, 20, 240, 206 - 20, RED);
		text("NIGHT INFERNO ULTRA", 236, 36, WHITE);
		line(236, 120, 300, 100, BLUE); line(300, 100, 370, 122, BLUE); line(370, 122, 436, 95, BLUE);
		line(236, 140, 320, 128, CYAN); line(320, 128, 436, 138, CYAN);
		line(250, 150, 420, 96, WHITE);
		card(474, 20, 74, 186, BLUE);
		text("FPS", 484, 36, WHITE);
		big(String.valueOf(fps), 484, 64, CYAN);
		if (fps > 0) text(String.format("%.1f ms", 1000f / fps), 484, 120, GREY);
		card(560, 20, 70, 186, RED);
		text("CPS", 570, 36, WHITE);
		Inferno.clicks.removeIf(t -> now - t > 1000);
		big(String.valueOf(Inferno.clicks.size()), 570, 64, 0xFFFF5C7A);

		card(216, 222, 332, 74, BLUE);
		text("Performance (real FPS)", 236, 228, WHITE);
		int max = Math.max(1, Arrays.stream(history).max().orElse(1));
		for (int i = 0; i < history.length; i++) {
			bar[i] = ease(bar[i], history[i] * 48f / max);
			int h = Math.round(bar[i]);
			rect(236 + i * 25, 290 - h, 20, h, CYAN);
		}
		card(560, 222, 70, 158, BLUE);
		text("HUD", 568, 230, WHITE);
		for (int i = 0; i < Config.HUD.length; i++) {
			String k = Config.HUD[i];
			String shortName = SHORT[i];
			int y = 246 + i * 16;
			boolean on = Config.on(k);
			text(shortName, 568, y + 2, WHITE);
			knob[i] = ease(knob[i], on ? 1 : 0);
			round(604, y, 22, 12, on ? CYAN : 0xFF33384D);
			round(605 + Math.round(knob[i] * 10), y + 1, 10, 10, WHITE);
			area(564, y, 64, 14, () -> Config.set(k, !on));
		}
		card(216, 308, 200, 72, BLUE);
		text("Aura preview (not built)", 228, 314, GREY);
		line(316, 328, 306, 348, RED); line(306, 348, 316, 368, RED); line(316, 368, 326, 348, RED); line(326, 348, 316, 328, RED);
		line(276, 366, 316, 374, CYAN); line(316, 374, 356, 366, CYAN);
		card(428, 308, 120, 72, BLUE);
		button("Max FPS", 436, 312, 104, () -> preset(6, 5, false));
		button("Competitive", 436, 334, 104, () -> preset(8, 5, false));
		button("Balanced", 436, 356, 104, () -> preset(10, 8, true));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		double x = (e.x() - ox) / s, y = (e.y() - oy) / s;
		for (Hit h : e.button() == 0 ? hits : List.<Hit>of()) {
			if (x >= h.x1() && x < h.x2() && y >= h.y1() && y < h.y2()) {
				h.action().run();
				return true;
			}
		}
		return super.mouseClicked(e, doubleClick);
	}

	private void preset(int render, int sim, boolean shadows) {
		var o = minecraft.options;
		// back up once, so a second click cannot overwrite the original values
		if (Config.get("oldRender") == null) {
			Config.set("oldRender", o.renderDistance().get());
			Config.set("oldSim", o.simulationDistance().get());
			Config.set("oldShadows", o.entityShadows().get());
		}
		o.renderDistance().set(render);
		o.simulationDistance().set(sim);
		o.entityShadows().set(shadows);
		o.save();
		status = "Preset applied";
	}

	private void restore() {
		int render = Config.num("oldRender"), sim = Config.num("oldSim");
		if (render <= 0 || sim <= 0) { status = "No valid backup"; return; }
		var o = minecraft.options;
		o.renderDistance().set(render);
		o.simulationDistance().set(sim);
		o.entityShadows().set(Boolean.parseBoolean(Config.get("oldShadows")));
		Config.remove("oldRender", "oldSim", "oldShadows");
		o.save();
		status = "Video settings restored";
	}
}
