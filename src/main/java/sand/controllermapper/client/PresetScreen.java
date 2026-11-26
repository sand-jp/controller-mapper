package sand.controllermapper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.InputPresets;

/** Common button layouts for the left column. One is chosen, asked once more, then put in the rows. */
public class PresetScreen extends OptionsSubScreen {
	private static final String KEY = Labels.KEY;
	private final MapperScreen parent;

	public PresetScreen(MapperScreen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(KEY + "preset.title"));
		this.parent = parent;
	}

	@Override
	protected void addOptions() {
		for (InputPresets.Preset preset : InputPresets.ALL) {
			Component name = Component.translatable(KEY + "preset." + preset.id());
			Button button = Button.builder(name, pressed -> GameScreens.open(new ConfirmScreen(yes -> {
				if (yes) {
					InputPresets.apply(preset, MapperConfig.current.activeProfile());
					Mapper.stop();
					MapperConfig.save();
					GameScreens.open(parent.again());
				} else {
					GameScreens.open(this);
				}
			}, Component.translatable(KEY + "preset.confirm_title", name), Component.translatable(KEY + "preset.confirm_body")))).width(310).build();
			button.setTooltip(Tooltip.create(Component.translatable(KEY + "preset." + preset.id() + ".tooltip")));
			GameScreens.addBig(list, button);
		}
		Button clear = Button.builder(Component.translatable(KEY + "preset.clear"), pressed -> GameScreens.open(new ConfirmScreen(yes -> {
			if (yes) {
				InputPresets.clearInputs(MapperConfig.current.activeProfile());
				Mapper.stop();
				MapperConfig.save();
				GameScreens.open(parent.again());
			} else {
				GameScreens.open(this);
			}
		}, Component.translatable(KEY + "preset.clear.confirm_title"), Component.translatable(KEY + "preset.clear.confirm_body")))).width(310).build();
		clear.setTooltip(Tooltip.create(Component.translatable(KEY + "preset.clear.tooltip")));
		GameScreens.addBig(list, clear);
	}

	@Override
	public void onClose() {
		GameScreens.open(parent);
	}
}
