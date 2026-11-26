package sand.controllermapper.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.Defaults;
import sand.controllermapper.mapping.Mode;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.Profile;
import sand.controllermapper.mapping.Role;

/**
 * One row in full: its name, the kind of output and its values, the mode, and the tilts. The rows of buttons stay
 * where they are whatever the kind: what goes with one kind and not another shows in the same place, and what does
 * not apply is greyed. Nothing is built again on a change, so a second quick click lands on the same button.
 */
public class RoleScreen extends OptionsSubScreen {
	private static final String KEY = Labels.KEY;
	private static final int WIDTH = Slider.WIDTH;
	private static final int HEIGHT = Slider.HEIGHT;
	private static final com.google.gson.Gson GSON = new com.google.gson.Gson();

	private final MapperScreen parent;
	private final Role role;
	private final OutputCapture capture = new OutputCapture();
	/** The row as it was when its screen was first opened, for Cancel. */
	private final Role original;
	private final String originalText;
	private Button cancel;

	private Button clearInput;
	private Button type;
	// One of these four is shown right of the kind
	private Button keyButton;
	private Button choose;
	private Button proportional;
	private Slider scroll;
	private Button special;
	/** Under the special kind, for the sensitivity: the cursor's and the view's. */
	private Slider factor;
	private Slider viewFactor;
	/** Under the special kind, for the profile: which one, in turn. */
	private Button target;
	/** Under the wheel: the wait before it goes on, and the time between. */
	private Slider repeatDelay;
	private Slider repeatInterval;
	// The row under it: the common keys in turn for a key, the two moves for mouse movement
	private Button common;
	/** What the common-keys button steps through: those hard to put in by pressing, and Escape. */
	static final List<String> COMMON_KEYS = List.of("key.mouse.left", "key.mouse.middle", "key.mouse.right", "key.keyboard.escape");
	private Slider moveX;
	private Slider moveY;
	private Button mode;
	private Slider pressPoint;
	private Slider deadzone;
	private Slider curve;

	public RoleScreen(MapperScreen parent, Role role) {
		this(parent, role, role.copy());
	}

	private RoleScreen(MapperScreen parent, Role role, Role original) {
		super(parent, Minecraft.getInstance().options, Labels.role(role));
		this.parent = parent;
		this.role = role;
		this.original = original;
		this.originalText = GSON.toJson(original);
	}

	@Override
	protected void addContents() {
		GridLayout grid = new GridLayout().columnSpacing(10).rowSpacing(4);
		EditBox name = new EditBox(font, 0, 0, WIDTH, HEIGHT, Component.translatable(KEY + "detail.name"));
		name.setMaxLength(48);
		name.setValue(Labels.role(role).getString());
		name.setResponder(text -> role.name = text);
		name.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.name.tooltip")));
		clearInput = Button.builder(Component.empty(), button -> {
			role.input = null;
			refresh();
		}).width(WIDTH).build();
		grid.addChild(name, 0, 0);
		grid.addChild(clearInput, 0, 1);

		type = Button.builder(Component.empty(), button -> {
			capture.cancel();
			role.output = defaultOf(role.output.type.next());
			refresh();
		}).width(WIDTH).build();
		type.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.type.tooltip")));
		keyButton = Button.builder(Component.empty(), button -> {
			capture.start(role, this::refresh);
			refresh();
		}).width(WIDTH).build();
		keyButton.setTooltip(Tooltip.create(Component.translatable(KEY + "column.output.tooltip")));
		choose = Button.builder(Component.empty(), button -> GameScreens.open(new MappingChoiceScreen(this, role,
				() -> GameScreens.open(new RoleScreen(parent, role, original))))).width(WIDTH).build();
		choose.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.mapping.tooltip")));
		proportional = Button.builder(Component.empty(), button -> {
			role.output.proportional = !role.output.proportional;
			refresh();
		}).width(WIDTH).build();
		proportional.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.proportional.tooltip")));
		scroll = new Slider(-Role.MAX_SCROLL, Role.MAX_SCROLL, 1, () -> role.output.y, value -> role.output.y = value,
				value -> Component.translatable(KEY + "detail.scroll", Labels.number(value)));
		special = Button.builder(Component.empty(), button -> {
			role.output.special = role.output.special.next();
			role.mode = Role.fitMode(role.mode, role.output);
			refresh();
		}).width(WIDTH).build();
		grid.addChild(type, 1, 0);
		for (AbstractWidget slot : List.of(keyButton, choose, proportional, scroll, special)) {
			grid.addChild(slot, 1, 1);
		}

		common = Button.builder(Component.empty(), button -> {
			capture.cancel();
			int at = COMMON_KEYS.indexOf(role.output.key);
			role.output = Output.key(COMMON_KEYS.get((at + 1) % COMMON_KEYS.size()));
			refresh();
		}).width(WIDTH).build();
		common.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.common.tooltip")));
		moveX = new Slider(-Role.MAX_MOVE, Role.MAX_MOVE, 10, () -> role.output.x, value -> role.output.x = value,
				value -> Component.translatable(KEY + moveUnit() + "_x", Labels.number(value)));
		moveY = new Slider(-Role.MAX_MOVE, Role.MAX_MOVE, 10, () -> role.output.y, value -> role.output.y = value,
				value -> Component.translatable(KEY + moveUnit() + "_y", Labels.number(value)));
		factor = new Slider(Output.MIN_FACTOR, Output.MAX_FACTOR, 0.01, () -> role.output.factor, value -> role.output.factor = value,
				value -> Component.translatable(KEY + "detail.factor", percent(value)));
		factor.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.factor.tooltip")));
		viewFactor = new Slider(Output.MIN_FACTOR, Output.MAX_FACTOR, 0.01, () -> role.output.viewFactor, value -> role.output.viewFactor = value,
				value -> Component.translatable(KEY + "detail.view_factor", percent(value)));
		viewFactor.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.view_factor.tooltip")));
		repeatDelay = new Slider(Output.MIN_REPEAT_DELAY, Output.MAX_REPEAT_DELAY, 0.01, () -> role.output.repeatDelay, value -> role.output.repeatDelay = value,
				value -> Component.translatable(KEY + "detail.repeat_delay", String.format(Locale.ROOT, "%.2f", value)));
		repeatDelay.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.repeat_delay.tooltip")));
		repeatInterval = new Slider(Output.MIN_REPEAT_INTERVAL, Output.MAX_REPEAT_INTERVAL, 0.01, () -> role.output.repeatInterval,
				value -> role.output.repeatInterval = value, value -> Component.translatable(KEY + "detail.repeat_interval", String.format(Locale.ROOT, "%.2f", value)));
		repeatInterval.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.repeat_interval.tooltip")));
		target = Button.builder(Component.empty(), button -> {
			// The others in turn, not the one this row is in
			List<Profile> others = new ArrayList<>(MapperConfig.current.profiles);
			others.remove(MapperConfig.current.activeProfile());
			if (!others.isEmpty()) {
				int at = -1;
				for (int i = 0; i < others.size(); i++) {
					if (others.get(i).id.equals(role.output.profile)) {
						at = i;
					}
				}
				role.output.profile = others.get((at + 1) % others.size()).id;
			}
			refresh();
		}).width(WIDTH).build();
		grid.addChild(target, 2, 0);
		grid.addChild(common, 2, 0);
		grid.addChild(factor, 2, 0);
		grid.addChild(viewFactor, 2, 1);
		grid.addChild(moveX, 2, 0);
		grid.addChild(moveY, 2, 1);

		mode = Button.builder(Component.empty(), button -> {
			role.mode = role.output.type == Output.Type.SPECIAL ? role.mode.nextForSpecial(role.output.special == Output.Special.PROFILE) : role.mode.next(MapperConfig.current.cheatFeatures);
			refresh();
		}).width(WIDTH).build();
		boolean cheats = MapperConfig.current.cheatFeatures;
		mode.setTooltip(Tooltip.create(Component.translatable(KEY + (cheats ? "detail.mode.tooltip" : "detail.mode.tooltip_no_turbo"))));
		pressPoint = new Slider(Role.MIN_PRESS_POINT, Role.MAX_PRESS_POINT, 0.05, () -> role.pressPoint, value -> role.pressPoint = value,
				value -> Component.translatable(KEY + "detail.press_point", percent(value)));
		pressPoint.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.press_point.tooltip")));
		grid.addChild(mode, 3, 0);
		grid.addChild(pressPoint, 3, 1);

		deadzone = new Slider(0, Role.MAX_DEADZONE, 0.01, () -> role.deadzone, value -> role.deadzone = value,
				value -> Component.translatable(KEY + "detail.deadzone", percent(value)));
		deadzone.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.deadzone.tooltip")));
		curve = new Slider(Role.MIN_CURVE, Role.MAX_CURVE, 0.1, () -> role.curve, value -> role.curve = value,
				value -> Component.translatable(KEY + "detail.curve", String.format(Locale.ROOT, "%.1f", value)));
		curve.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.curve.tooltip")));
		grid.addChild(deadzone, 4, 0);
		grid.addChild(curve, 4, 1);
		// In their place for what repeats: the tilt's shape is for the movement by tilt only
		grid.addChild(repeatDelay, 4, 0);
		grid.addChild(repeatInterval, 4, 1);

		Button remove = Button.builder(Component.translatable(KEY + "detail.remove"), button -> {
			MapperConfig.current.activeProfile().roles.remove(role);
			Mapper.stop();
			GameScreens.open(parentAgain());
		}).width(WIDTH).build();
		remove.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.remove.tooltip")));
		Button clear = Button.builder(Component.translatable(KEY + "detail.clear"), button -> {
			capture.cancel();
			Role blank = new Role(role.name, null, Output.none());
			role.set(blank);
			Mapper.stop();
			refresh();
		}).width(WIDTH).build();
		clear.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.clear.tooltip")));
		// A copy right after this row, opened at once: the one way to put a row in the middle
		Button duplicate = Button.builder(Component.translatable(KEY + "detail.duplicate"), button -> {
			capture.cancel();
			List<Role> roles = MapperConfig.current.activeProfile().roles;
			Role copy = role.copy();
			copy.name = Component.translatable(KEY + "profile.copy_name", Labels.role(role)).getString();
			roles.add(roles.indexOf(role) + 1, copy);
			Mapper.stop();
			GameScreens.open(new RoleScreen(parent, copy));
		}).width(WIDTH).build();
		duplicate.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.duplicate.tooltip")));
		// Apart from the rest: these act on the whole row
		grid.addChild(SpacerElement.height(10), 5, 0);
		grid.addChild(duplicate, 6, 0);
		grid.addChild(clear, 7, 0);
		grid.addChild(remove, 7, 1);
		layout.addToContents(grid);
		refresh();
	}

	@Override
	protected void addOptions() {
	}

	@Override
	protected void addFooter() {
		LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
		cancel = footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> {
			capture.cancel();
			role.set(original);
			Mapper.stop();
			GameScreens.open(parentAgain());
		}).width(150).build());
		cancel.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.cancel.tooltip")));
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(150).build());
		cancel.active = false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (cancel != null) {
			// Sliders and the name change the row without a refresh
			cancel.active = !originalText.equals(GSON.toJson(role));
		}
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	/** For the tests. */
	public Button cancelButton() {
		return cancel;
	}

	/** Every button's text and state from the row as it is now. */
	private void refresh() {
		Output output = role.output;
		Output.Type kind = output.type;
		clearInput.setMessage(Component.translatable(KEY + "detail.clear_input", Labels.input(role.input)));
		clearInput.active = role.input != null;
		type.setMessage(Component.translatable(KEY + "detail.type", Labels.type(kind)));

		keyButton.visible = kind == Output.Type.KEY;
		keyButton.setMessage(capture.isActive() ? Component.translatable(KEY + "capture.output") : Labels.output(output));
		choose.visible = kind == Output.Type.KEY_MAPPING;
		choose.setMessage(Labels.output(output));
		proportional.visible = kind == Output.Type.MOUSE_MOVE;
		proportional.setMessage(Component.translatable(KEY + "detail.proportional",
				output.proportional ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF));
		scroll.visible = kind == Output.Type.SCROLL;
		common.visible = kind == Output.Type.KEY;
		common.setMessage(Component.translatable(KEY + "detail.common", COMMON_KEYS.contains(output.key) ? Labels.output(output)
				: Component.translatable(KEY + "detail.common.other")));
		moveX.visible = kind == Output.Type.MOUSE_MOVE;
		moveY.visible = kind == Output.Type.MOUSE_MOVE;
		special.visible = kind == Output.Type.SPECIAL;
		special.setMessage(Labels.output(output));
		special.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.special.tooltip",
				Component.translatable(KEY + "special." + output.special.name().toLowerCase(Locale.ROOT) + ".tooltip"))));
		factor.visible = kind == Output.Type.SPECIAL && output.special == Output.Special.SENSITIVITY;
		viewFactor.visible = factor.visible;
		target.visible = kind == Output.Type.SPECIAL && output.special == Output.Special.PROFILE;
		target.setMessage(Component.translatable(KEY + "detail.target", Labels.profileOf(output)));
		target.active = MapperConfig.current.profiles.size() > 1;
		target.setTooltip(Tooltip.create(Component.translatable(KEY + (target.active ? "detail.target.tooltip" : "detail.target.tooltip_alone"))));
		repeatDelay.visible = output.repeats();
		repeatInterval.visible = output.repeats();
		deadzone.visible = !output.repeats();
		curve.visible = !output.repeats();
		// Tap Once is one click, and Turbo clicks at its own rate
		repeatDelay.active = role.mode == Mode.HOLD || role.mode == Mode.TOGGLE;
		repeatInterval.active = repeatDelay.active;
		role.mode = Role.fitMode(role.mode, output);
		mode.setTooltip(Tooltip.create(Component.translatable(KEY + (kind == Output.Type.SPECIAL ? (output.special == Output.Special.PROFILE ? "detail.mode.tooltip_profile" : "detail.mode.tooltip_special")
				: MapperConfig.current.cheatFeatures ? "detail.mode.tooltip" : "detail.mode.tooltip_no_turbo"))));
		for (Slider slider : List.of(scroll, moveX, moveY, pressPoint, deadzone, curve, factor, viewFactor, repeatDelay, repeatInterval)) {
			slider.reload();
		}

		boolean cheats = MapperConfig.current.cheatFeatures;
		mode.setMessage(role.mode == Mode.TURBO && !cheats
				? Component.translatable(KEY + "detail.mode", Component.translatable(KEY + "mode.turbo_off"))
				: Component.translatable(KEY + "detail.mode", Labels.mode(role.mode)));
		boolean flow = output.isFlow();
		mode.active = !flow;
		pressPoint.active = !flow;
		deadzone.active = flow;
		curve.active = flow;
	}

	private String moveUnit() {
		return role.output.proportional ? "detail.move_speed" : "detail.move";
	}

	private static String percent(double share) {
		return String.valueOf(Math.round(share * 100));
	}

	/** Each kind starts from what it would most often be. */
	static Output defaultOf(Output.Type type) {
		return switch (type) {
			case NONE -> Output.none();
			case KEY -> Output.key("");
			case KEY_MAPPING -> Output.mapping("key.jump");
			case MOUSE_MOVE -> Output.move(Defaults.LOOK_SPEED, 0, true);
			case SCROLL -> Output.scroll(1);
			case SPECIAL -> Output.special(Output.Special.TURBO_ON);
		};
	}

	private MapperScreen parentAgain() {
		// The rows are built again, as one may be gone
		return parent.again();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return capture.key(event) || super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return capture.mouse(event) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public void removed() {
		capture.cancel();
		super.removed();
	}

	@Override
	public void onClose() {
		capture.cancel();
		GameScreens.open(parentAgain());
	}
}
