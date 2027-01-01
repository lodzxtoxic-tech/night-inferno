package zx.inferno;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

final class HudEditor extends Screen {
	private int x, y;
	HudEditor() {
		super(Component.literal("HUD editor"));
		x = Config.get("HudX") == null ? 2 : Config.num("HudX");
		y = Config.num("HudY");
	}

	private void move(MouseButtonEvent e) {
		x = Math.max(0, Math.min((int) e.x(), width - 80));
		y = Math.max(0, Math.min((int) e.y(), height - 40));
		Config.put("HudX", x);
		Config.put("HudY", y);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (e.button() != 0) return false;
		move(e);
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (e.button() != 0) return false;
		move(e);
		return true;
	}

	// save once on close instead of on every drag event
	@Override
	public void removed() { Config.save(); }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		g.centeredText(font, "Click or drag to place the HUD. Esc saves.", width / 2, height / 2, 0xFFFFFFFF);
		g.fill(x, y, x + 80, y + 40, 0x80B040FF);
		super.extractRenderState(g, mx, my, delta);
	}
}
