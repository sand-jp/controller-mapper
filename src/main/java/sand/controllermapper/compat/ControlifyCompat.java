package sand.controllermapper.compat;

import dev.isxander.controlify.api.ControlifyApi;
import dev.isxander.controlify.api.entrypoint.ControlifyEntrypoint;
import dev.isxander.controlify.api.entrypoint.InitContext;
import dev.isxander.controlify.api.entrypoint.PreInitContext;
import dev.isxander.controlify.controller.ControllerEntity;
import dev.isxander.controlify.screenop.ScreenProcessor;
import dev.isxander.controlify.screenop.ScreenProcessorFactory;
import sand.controllermapper.ControllerMapper;
import sand.controllermapper.client.MapperScreen;

/**
 * Called by Controlify only, when it is there (its "controlify" entrypoint). While the mapping screen waits for a push,
 * Controlify leaves the screen alone: else the same push moves its focus and presses its buttons. The rest of the time
 * it works on the screen as on any other. Nothing else of Controlify is changed.
 */
public final class ControlifyCompat implements ControlifyEntrypoint {
	@Override
	public void onControlifyPreInit(PreInitContext context) {
		try {
			ScreenProcessorFactory.registerProvider(MapperScreen.class, ControlifyCompat::processor);
		} catch (LinkageError e) {
			// The screen processor is outside Controlify's API package and may change: then only this is lost
			ControllerMapper.LOGGER.warn("Could not keep Controlify off the mapping screen while it waits for a push: {}", e.toString());
		}
	}

	@Override
	public void onControlifyInit(InitContext context) {
	}

	@Override
	public void onControllersDiscovered(ControlifyApi controlify) {
	}

	/** Called by Controlify as the screen opens, when WaitingAware is first loaded: a failure there gives Controlify its own. */
	private static ScreenProcessor<MapperScreen> processor(MapperScreen screen) {
		try {
			return new WaitingAware(screen);
		} catch (LinkageError e) {
			ControllerMapper.LOGGER.warn("Could not keep Controlify off the mapping screen while it waits for a push: {}", e.toString());
			return new ScreenProcessor<>(screen);
		}
	}

	private static final class WaitingAware extends ScreenProcessor<MapperScreen> {
		WaitingAware(MapperScreen screen) {
			super(screen);
		}

		@Override
		public void onControllerUpdate(ControllerEntity controller) {
			if (screen.isWaiting()) {
				return;
			}
			super.onControllerUpdate(controller);
		}
	}
}
