package sand.controllermapper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.MapperSettings;

/** What goes for all the rows: the speeds of the cursor and the view, and the macro switch with the turbo under it, and the reset of all. */
public class MapperSettingsScreen extends OptionsSubScreen {
	private static final String KEY = Labels.KEY;
	private final MapperScreen parent;

	public MapperSettingsScreen(MapperScreen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(KEY + "settings"));
		this.parent = parent;
	}

	@Override
	protected void addOptions() {
		MapperSettings settings = MapperConfig.current;
		AbstractWidget cursor = new Slider(MapperSettings.MIN_CURSOR_PERCENT, MapperSettings.MAX_CURSOR_PERCENT, 1, () -> settings.cursorPercent,
				value -> settings.cursorPercent = (int) value, value -> Component.translatable(KEY + "settings.cursor", (int) value));
		cursor.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.cursor.tooltip")));
		AbstractWidget view = new Slider(MapperSettings.MIN_CURSOR_PERCENT, MapperSettings.MAX_CURSOR_PERCENT, 1, () -> settings.viewPercent,
				value -> settings.viewPercent = (int) value, value -> Component.translatable(KEY + "settings.view", (int) value));
		view.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.view.tooltip")));
		list.addSmall(cursor, view);
		AbstractWidget smoothing = new Slider(0, MapperSettings.MAX_SMOOTHING, 1, () -> settings.smoothing, value -> settings.smoothing = (int) value,
				value -> (int) value == 0 ? Component.translatable(KEY + "settings.smoothing_off") : Component.translatable(KEY + "settings.smoothing", (int) value));
		smoothing.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.smoothing.tooltip")));
		Button release = Button.builder(releaseText(settings.releaseTogglesOnScreen), button -> {
			settings.releaseTogglesOnScreen = !settings.releaseTogglesOnScreen;
			button.setMessage(releaseText(settings.releaseTogglesOnScreen));
		}).width(Slider.WIDTH).build();
		release.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.release_toggles.tooltip")));
		list.addSmall(smoothing, release);

		list.addHeader(Component.translatable(KEY + "settings.cheats_header"));
		AbstractWidget turbo = new Slider(MapperSettings.MIN_TURBO, MapperSettings.MAX_TURBO, 1, () -> settings.turboPerSecond,
				value -> settings.turboPerSecond = (int) value, value -> Component.translatable(KEY + "settings.turbo", (int) value));
		Button cheats = Button.builder(cheatText(settings.cheatFeatures), button -> {
			settings.cheatFeatures = !settings.cheatFeatures;
			button.setMessage(cheatText(settings.cheatFeatures));
			turbo.active = settings.cheatFeatures;
			turbo.setTooltip(turboTooltip(settings.cheatFeatures));
		}).width(Slider.WIDTH).build();
		cheats.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.cheats.tooltip")));
		turbo.active = settings.cheatFeatures;
		turbo.setTooltip(turboTooltip(settings.cheatFeatures));
		list.addSmall(cheats, turbo);

		list.addHeader(Component.translatable(KEY + "settings.reset_header"));
		GameScreens.addBig(list, Button.builder(Component.translatable(KEY + "reset"), button -> GameScreens.open(new ConfirmScreen(yes -> {
			if (yes) {
				MapperConfig.resetToDefaults();
				Mapper.stop();
				MapperConfig.save();
			}
			GameScreens.open(new MapperSettingsScreen(parent));
		}, Component.translatable(KEY + "reset.confirm_title"), Component.translatable(KEY + "reset.confirm_body")))).width(310).build());
	}

	private static Component releaseText(boolean on) {
		return Component.translatable(KEY + "settings.release_toggles", on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
	}

	private static Component cheatText(boolean on) {
		return Component.translatable(KEY + "settings.cheats", on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
	}

	private static Tooltip turboTooltip(boolean on) {
		return Tooltip.create(Component.translatable(KEY + (on ? "settings.turbo.tooltip" : "settings.turbo.tooltip_off")));
	}

	@Override
	public void onClose() {
		MapperConfig.save();
		GameScreens.open(parent.again());
	}
}
