package sand.controllermapper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import sand.controllermapper.mapping.MapperSettings;

/** The settings file, read once at start and written when the screen closes. */
public final class MapperConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("controller_mapper.json");

	public static MapperSettings current = new MapperSettings();

	private MapperConfig() {
	}

	public static void load() {
		if (Files.exists(PATH)) {
			try {
				MapperSettings loaded = GSON.fromJson(Files.readString(PATH), MapperSettings.class);
				if (loaded != null) {
					loaded.repair();
					current = loaded;
				}
			} catch (IOException | JsonParseException | IllegalStateException e) {
				// Kept aside, not written over with the defaults: a slip while editing it by hand loses nothing
				Path kept = PATH.resolveSibling(PATH.getFileName() + ".broken");
				ControllerMapper.LOGGER.warn("Could not read {}; it is kept as {} and the defaults are used", PATH, kept, e);
				try {
					Files.copy(PATH, kept, StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException copyFailed) {
					ControllerMapper.LOGGER.warn("Could not keep {}", PATH, copyFailed);
				}
				return;
			}
		}
		save();
	}

	public static void save() {
		try {
			// Beside it first, then moved over it: a crash mid-write leaves the old file whole
			Path written = PATH.resolveSibling(PATH.getFileName() + ".tmp");
			Files.writeString(written, GSON.toJson(current));
			try {
				Files.move(written, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				// Some file systems cannot: moved plainly then, which still leaves no half-written file in its place
				Files.move(written, PATH, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			ControllerMapper.LOGGER.warn("Could not write {}", PATH, e);
		}
	}

	/** Everything back to how it comes, but the notice once shown stays shown. */
	public static void resetToDefaults() {
		boolean shown = current.controlifyNoticeShown;
		current = new MapperSettings();
		current.controlifyNoticeShown = shown;
	}
}
