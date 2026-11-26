package sand.controllermapper.client;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.Role;

/** Every key mapping, the game's and other mods', by category as on the game's controls screen. */
public class MappingChoiceScreen extends OptionsSubScreen {
	private final Role role;
	/** Back to the screen it came from, built again with the choice. */
	private final Runnable back;

	public MappingChoiceScreen(Screen parent, Role role, Runnable back) {
		super(parent, Minecraft.getInstance().options, Component.translatable(Labels.KEY + "detail.mapping"));
		this.role = role;
		this.back = back;
	}

	@Override
	protected void addOptions() {
		KeyMapping[] mappings = options.keyMappings.clone();
		Arrays.sort(mappings);
		KeyMapping.Category category = null;
		Button left = null;
		for (KeyMapping mapping : mappings) {
			if (mapping.getCategory() != category) {
				if (left != null) {
					list.addSmall(left, null);
					left = null;
				}
				category = mapping.getCategory();
				list.addHeader(category.label());
			}
			Component name = Component.translatable(mapping.getName());
			if (mapping.getName().equals(role.output.key)) {
				name = name.copy().withStyle(ChatFormatting.YELLOW);
			}
			Button button = Button.builder(name, pressed -> {
				role.output = Output.mapping(mapping.getName());
				back.run();
			}).width(Slider.WIDTH).build();
			if (left == null) {
				left = button;
			} else {
				list.addSmall(left, button);
				left = null;
			}
		}
		if (left != null) {
			list.addSmall(left, null);
		}
	}

	@Override
	public void onClose() {
		back.run();
	}
}
