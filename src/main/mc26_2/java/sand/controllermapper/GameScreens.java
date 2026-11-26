package sand.controllermapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;

/** The game's screens from 26.2: opened through the gui. */
public final class GameScreens {
	private GameScreens() {
	}

	public static void open(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}

	public static Screen current() {
		return Minecraft.getInstance().gui.screen();
	}

	/** A loading overlay is up. */
	public static boolean overlayOpen() {
		return Minecraft.getInstance().gui.overlay() != null;
	}

	public static ToastManager toasts() {
		return Minecraft.getInstance().gui.toastManager();
	}

	/** A widget the whole width of the list. */
	public static void addBig(OptionsList list, AbstractWidget widget) {
		list.addBig(widget);
	}
}
