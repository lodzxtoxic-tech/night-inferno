package zx.inferno;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** One key press sends one chat message or command. No movement, attack or repeat automation. */
final class Macros {
	static void register() {
		int[] defaults = {InputConstants.KEY_F6, InputConstants.KEY_F7, InputConstants.KEY_F8};
		KeyMapping[] keys = new KeyMapping[defaults.length];
		for (int i = 0; i < keys.length; i++) {
			keys[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.nightinferno.macro" + (i + 1),
					InputConstants.Type.KEYBOARD, defaults[i], KeyMapping.Category.MISC));
		}
		long[] last = new long[1];
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			for (int i = 0; i < keys.length; i++) {
				while (keys[i].consumeClick()) {
					String text = Config.get("macro" + (i + 1));
					long now = System.currentTimeMillis();
					// one message per second at most, to avoid spam kicks
					if (text == null || text.isBlank() || client.getConnection() == null || now - last[0] < 1000) continue;
					last[0] = now;
					if (text.startsWith("/")) client.getConnection().sendCommand(text.substring(1));
					else client.getConnection().sendChat(text);
				}
			}
		});
	}
}
