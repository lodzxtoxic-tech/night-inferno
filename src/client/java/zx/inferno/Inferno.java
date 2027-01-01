package zx.inferno;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Inferno implements ClientModInitializer {
	static final ArrayDeque<Long> clicks = new ArrayDeque<>();
	private boolean wasAttacking;

	@Override
	public void onInitializeClient() {
		Config.load();
		Macros.register();
		KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.nightinferno.menu",
				InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (open.consumeClick()) client.gui.setScreen(new MenuScreen());
		});
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nightinferno", "hud"), this::hud);
	}

	private void hud(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		var p = mc.player;
		if (p == null) return;
		long now = System.currentTimeMillis();
		boolean attacking = mc.options.keyAttack.isDown();
		if (attacking && !wasAttacking) clicks.add(now);
		wasAttacking = attacking;
		while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

		List<String> lines = new ArrayList<>();
		if (Config.on("FPS")) lines.add("FPS " + mc.getFps());
		if (Config.on("CPS")) lines.add("CPS " + clicks.size());
		if (Config.on("Ping") && mc.getConnection() != null) {
			var info = mc.getConnection().getPlayerInfo(p.getUUID());
			if (info != null) lines.add("Ping " + info.getLatency() + " ms");
		}
		if (Config.on("Coordinates")) lines.add("XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
		if (Config.on("Direction")) lines.add("Facing " + p.getDirection().getName());
		if (Config.on("Cooldown")) lines.add("Attack " + (int) (p.getAttackStrengthScale(0f) * 100) + "%");
		if (Config.on("Armor")) {
			for (EquipmentSlot s : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
				ItemStack i = p.getItemBySlot(s);
				if (i.getMaxDamage() > 0) lines.add(s.getName() + " " + (i.getMaxDamage() - i.getDamageValue()));
			}
		}
		if (Config.on("Keystrokes")) {
			var o = mc.options;
			lines.add((o.keyUp.isDown() ? "[W]" : " W ") + (o.keyLeft.isDown() ? "[A]" : " A ")
					+ (o.keyDown.isDown() ? "[S]" : " S ") + (o.keyRight.isDown() ? "[D]" : " D "));
		}
		int style = Math.floorMod(Config.num("Crosshair"), 4);
		if (style > 0) {
			int c = new int[] {0xFFFFFFFF, 0xFFB040FF, 0xFFFF3040}[style - 1];
			int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
			g.fill(cx - 6, cy, cx - 2, cy + 1, c);
			g.fill(cx + 3, cy, cx + 7, cy + 1, c);
			g.fill(cx, cy - 6, cx + 1, cy - 2, c);
			g.fill(cx, cy + 3, cx + 1, cy + 7, c);
		}
		boolean right = "true".equals(Config.get("HudRight"));
		boolean custom = Config.get("HudX") != null;
		int y = custom ? Math.max(2, Math.min(Config.num("HudY") + 2, g.guiHeight() - lines.size() * 12)) : 4;
		for (String line : lines) {
			int x = custom ? Math.max(0, Math.min(Config.num("HudX"), g.guiWidth() - mc.font.width(line) - 6)) : right ? g.guiWidth() - mc.font.width(line) - 8 : 2;
			g.fill(x, y - 2, x + mc.font.width(line) + 6, y + 9, 0xA0151518);
			g.fill(x, y - 2, x + 1, y + 9, 0xFFB040FF);
			g.text(mc.font, line, x + 3, y, 0xFFFFFFFF, true);
			y += 12;
		}
	}
}
