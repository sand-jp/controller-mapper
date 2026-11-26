package sand.controllermapper.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.Defaults;
import sand.controllermapper.mapping.MapperSettings;
import sand.controllermapper.mapping.Profile;

/**
 * The profiles, one chosen as with radio buttons. The name field, Copy and Delete act on the chosen one. Apply uses
 * it and goes back; Cancel puts all back as it was when the screen was opened.
 */
public class ProfileScreen extends OptionsSubScreen {
	private static final String KEY = Labels.KEY;
	public static final String NEW_PROFILE = KEY + "profile.new_name";
	private static final int FOOTER_WIDTH = 150;
	private final MapperScreen parent;
	private final Snapshot opened;
	private final List<Button> choices = new ArrayList<>();
	private EditBox name;
	/** While the program puts a name in the field: the field then tells its responder, which is for typing only. */
	private boolean settingName;
	private Button remove;
	private Button cancel;

	public ProfileScreen(MapperScreen parent) {
		this(parent, new Snapshot());
	}

	private ProfileScreen(MapperScreen parent, Snapshot opened) {
		super(parent, Minecraft.getInstance().options, Component.translatable(KEY + "profile.title"));
		this.parent = parent;
		this.opened = opened;
	}

	@Override
	protected void addOptions() {
		MapperSettings settings = MapperConfig.current;
		name = new EditBox(font, 0, 0, Slider.WIDTH, Slider.HEIGHT, Component.translatable(KEY + "settings.profile_name"));
		name.setMaxLength(48);
		name.setValue(Labels.text(settings.activeProfile().name).getString());
		name.setResponder(text -> {
			// Else choosing a profile would write its shown name over a translation key such as the default's
			if (!settingName) {
				settings.activeProfile().name = text;
			}
			refresh();
		});
		name.setTooltip(Tooltip.create(Component.translatable(KEY + "settings.profile_name.tooltip")));
		Button add = Button.builder(Component.translatable(KEY + "profile.new"), button -> {
			Profile profile = Defaults.profile();
			profile.name = NEW_PROFILE + "#" + (settings.profiles.size() + 1);
			settings.profiles.add(profile);
			settings.active = settings.profiles.size() - 1;
			rebuild();
		}).width(Slider.WIDTH).build();
		add.setTooltip(Tooltip.create(Component.translatable(KEY + "profile.new.tooltip")));
		list.addSmall(name, add);

		Button copy = Button.builder(Component.translatable(KEY + "profile.copy"), button -> {
			Profile profile = settings.activeProfile();
			settings.profiles.add(settings.active + 1,
					profile.copy(Component.translatable(KEY + "profile.copy_name", Labels.text(profile.name)).getString()));
			settings.active++;
			rebuild();
		}).width(Slider.WIDTH).build();
		copy.setTooltip(Tooltip.create(Component.translatable(KEY + "profile.copy.tooltip")));
		remove = Button.builder(Component.translatable(KEY + "profile.remove"), button -> {
			Component shown = Labels.text(settings.activeProfile().name);
			GameScreens.open(new ConfirmScreen(yes -> {
				if (yes) {
					settings.profiles.remove(settings.active);
					settings.active = Math.max(0, settings.active - 1);
				}
				rebuild();
			}, Component.translatable(KEY + "profile.remove.confirm_title", shown), Component.translatable(KEY + "profile.remove.confirm_body")));
		}).width(Slider.WIDTH).build();
		list.addSmall(copy, remove);

		list.addHeader(Component.translatable(KEY + "profile.list"));
		for (int i = 0; i < settings.profiles.size(); i++) {
			int index = i;
			Button choice = Button.builder(Component.empty(), button -> {
				settings.active = index;
				settingName = true;
				name.setValue(Labels.text(settings.activeProfile().name).getString());
				settingName = false;
				refresh();
			}).width(310).build();
			choices.add(choice);
			GameScreens.addBig(list, choice);
		}
		refresh();
	}

	/** The marks, names and states as they are now. Nothing is built again, so quick clicks all land. */
	private void refresh() {
		MapperSettings settings = MapperConfig.current;
		for (int i = 0; i < choices.size(); i++) {
			boolean chosen = i == settings.active;
			Component text = Component.literal(chosen ? "● " : "○ ").append(Labels.text(settings.profiles.get(i).name));
			choices.get(i).setMessage(chosen ? text.copy().withStyle(ChatFormatting.YELLOW) : text);
		}
		remove.active = settings.profiles.size() > 1;
		remove.setTooltip(Tooltip.create(Component.translatable(KEY + (remove.active ? "profile.remove.tooltip" : "profile.remove.tooltip_last"))));
	}

	@Override
	protected void addFooter() {
		LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
		cancel = footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> {
			opened.restore();
			GameScreens.open(parent.again());
		}).width(FOOTER_WIDTH).build());
		cancel.setTooltip(Tooltip.create(Component.translatable(KEY + "profile.cancel.tooltip")));
		cancel.active = false;
		Button apply = footer.addChild(Button.builder(Component.translatable(KEY + "profile.apply"), button -> onClose()).width(FOOTER_WIDTH).build());
		apply.setTooltip(Tooltip.create(Component.translatable(KEY + "profile.apply.tooltip")));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (cancel != null) {
			cancel.active = opened.changed();
		}
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	/** The list again, after one was added or removed. Cancel still goes back to how it was at the opening. */
	private void rebuild() {
		GameScreens.open(new ProfileScreen(parent, opened));
	}

	/** For the tests. */
	public Button cancelButton() {
		return cancel;
	}

	/** Esc applies too, as Done does on the game's own option screens. */
	@Override
	public void onClose() {
		Mapper.stop();
		MapperConfig.save();
		// The rows are those of the profile in use, which may have changed
		GameScreens.open(parent.again());
	}
}
