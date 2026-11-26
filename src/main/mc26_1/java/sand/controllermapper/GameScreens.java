package sand.controllermapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;

/** The game's screens on 26.1: opened through Minecraft itself. */
public final class GameScreens {
	private GameScreens() {
	}

	public static void open(Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}

	public static Screen current() {
		return Minecraft.getInstance().screen;
	}

	/** A loading overlay is up. */
	public static boolean overlayOpen() {
		return Minecraft.getInstance().getOverlay() != null;
	}

	public static ToastManager toasts() {
		return Minecraft.getInstance().getToastManager();
	}

	/** A widget the whole width of the list: 26.1 takes only options as big ones, so it goes on the left with nothing beside it. */
	public static void addBig(OptionsList list, AbstractWidget widget) {
		list.addSmall(widget, null);
	}
}
