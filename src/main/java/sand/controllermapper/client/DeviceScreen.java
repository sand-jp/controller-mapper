package sand.controllermapper.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.MapperSettings;

/** Which device is read: auto, or one of those seen now, by name. A click picks it and goes back. */
public class DeviceScreen extends OptionsSubScreen {
	private static final String KEY = Labels.KEY;
	private final MapperScreen parent;

	public DeviceScreen(MapperScreen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(KEY + "device.title"));
		this.parent = parent;
	}

	@Override
	protected void addOptions() {
		MapperSettings settings = MapperConfig.current;
		row("", Component.translatable(KEY + "device.auto_choice"), Component.translatable(KEY + "device.auto_hint"))
				.setTooltip(Tooltip.create(Component.translatable(KEY + "device.auto.tooltip")));
		List<String> seen = new ArrayList<>();
		for (Mapper.Device device : Mapper.devices()) {
			if (seen.contains(device.name())) {
				continue;
			}
			seen.add(device.name());
			row(device.name(), Component.literal(device.name()), Component.translatable(KEY + (device.gamepad() ? "device.gamepad" : "device.raw")));
		}
		if (!settings.device.isEmpty() && !seen.contains(settings.device)) {
			row(settings.device, Component.literal(settings.device), Component.translatable(KEY + "device.not_connected").withStyle(ChatFormatting.GRAY));
		}
	}

	private Button row(String device, Component name, Component note) {
		MutableComponent text = name.copy();
		if (device.equals(MapperConfig.current.device)) {
			text.withStyle(ChatFormatting.YELLOW);
		}
		Button choose = Button.builder(text, button -> {
			MapperConfig.current.device = device;
			Mapper.stop();
			MapperConfig.save();
			onClose();
		}).width(Slider.WIDTH).build();
		StringWidget info = new StringWidget(Slider.WIDTH, Slider.HEIGHT, note, font);
		list.addSmall(choose, info);
		return choose;
	}

	@Override
	public void onClose() {
		GameScreens.open(parent);
	}
}
