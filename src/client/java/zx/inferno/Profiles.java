package zx.inferno;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class Profiles extends Screen {
	private String status = "";
	Profiles() { super(Component.literal("Profiles")); }

	@Override
	protected void init() {
		for (int i = 1; i <= 3; i++) {
			int slot = i, y = 30 + i * 24;
			add("Save slot " + i, -154, y, () -> status = Config.saveSlot(slot) ? "Saved slot " + slot : "Save failed");
			add("Load slot " + i, 4, y, () -> status = Config.loadSlot(slot) ? "Loaded slot " + slot : "Slot " + slot + " not found");
		}
		add("Back", -75, 140, () -> minecraft.gui.setScreen(new MenuScreen()));
	}

	private void add(String text, int dx, int y, Runnable r) {
		addRenderableWidget(Button.builder(Component.literal(text), b -> r.run()).bounds(width / 2 + dx, y, 150, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		g.centeredText(font, title, width / 2, 24, 0xFFB040FF);
		g.centeredText(font, status, width / 2, 170, 0xFFFFFFFF);
		super.extractRenderState(g, mx, my, delta);
	}
}
