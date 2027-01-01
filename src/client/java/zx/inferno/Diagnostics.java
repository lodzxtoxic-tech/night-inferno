package zx.inferno;
import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

final class Diagnostics {
	static boolean export() {
		FabricLoader f = FabricLoader.getInstance();
		StringBuilder s = new StringBuilder();
		for (String id : new String[] {"nightinferno", "minecraft", "fabricloader", "fabric-api"}) {
			f.getModContainer(id).ifPresent(m -> s.append(id).append(' ').append(m.getMetadata().getVersion().getFriendlyString()).append('\n'));
		}
		s.append("java ").append(System.getProperty("java.version")).append('\n');
		s.append("max memory MB ").append(Runtime.getRuntime().maxMemory() / 1048576).append('\n');
		try {
			Files.writeString(f.getConfigDir().resolve("nightinferno-diagnostics.txt"), s);
			return true;
		} catch (IOException e) {
			e.printStackTrace();
			return false;
		}
	}
}
