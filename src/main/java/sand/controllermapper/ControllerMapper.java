package sand.controllermapper;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The pad is opened on the first frame, where the game's SDL is up: see {@link Mapper#frame}. */
public final class ControllerMapper implements ClientModInitializer {
	public static final String MOD_ID = "controller_mapper";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		MapperConfig.load();
	}
}
