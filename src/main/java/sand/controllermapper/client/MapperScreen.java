package sand.controllermapper.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import sand.controllermapper.GameScreens;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.Defaults;
import sand.controllermapper.mapping.InputPresets;
import sand.controllermapper.mapping.MapperSettings;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.PadState;
import sand.controllermapper.mapping.Role;

/**
 * The rows: the pad's input on the left, the role in the middle, the output on the right. A click on the left waits
 * for a push on the pad, a click on the right for a key or mouse button. The pad keeps working on this screen, but
 * not while either waits.
 */
public class MapperScreen extends Screen {
	static final String KEY = Labels.KEY;
	private static final int INPUT_WIDTH = 104;
	private static final int ROLE_WIDTH = 100;
	private static final int OUTPUT_WIDTH = 116;
	private static final int DETAIL_WIDTH = 20;
	private static final int GAP = 4;
	private static final int ROW_WIDTH = INPUT_WIDTH + ROLE_WIDTH + OUTPUT_WIDTH + DETAIL_WIDTH + 3 * GAP;
	private static final int FOOTER_GAP = 8;
	private static final int FOOTER_WIDTH = 120;
	/** The small cross right of an input or output, which sets it to none. */
	private static final int CROSS_WIDTH = 14;

	private final OutputCapture outputCapture = new OutputCapture();
	/** The row whose input waits for the pad. */
	private Role inputCapture;
	private MappingList rows;
	private final boolean scrollToEnd;
	private final Screen lastScreen;
	/** All as it was when this screen was opened from outside, for Cancel. The sub-screens keep it on the way back. */
	private final Snapshot session;
	private Button cancel;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	/** The input waits go down the rows one by one, set by pressing each in turn. */
	private boolean bulk;
	private Button help;
	private StringWidget titleText;
	private boolean titleShowsBulk;
	/** Where the rows were scrolled to: the screen is built again after a change, and comes back there. */
	private static double lastScroll;
	private static final int HELP_WIDTH = 300;
	private static final int BOTTOM_SPACE_ROWS = 3;

	public MapperScreen(Screen parent) {
		this(parent, false, new Snapshot());
	}

	private MapperScreen(Screen parent, boolean scrollToEnd, Snapshot session) {
		super(Component.translatable(KEY + "title"));
		this.lastScreen = parent;
		this.scrollToEnd = scrollToEnd;
		this.session = session;
	}

	/** This screen made again, for coming back from a sub-screen: the rows anew, the Cancel the same. */
	MapperScreen again() {
		return new MapperScreen(lastScreen, false, session);
	}

	// A plain screen laid out as the game's option screens are: Controlify then takes this mod's processor for it
	// (see compat.ControlifyCompat), where for an options screen it would keep its own
	@Override
	protected void init() {
		addTitle();
		addContents();
		addFooter();
		layout.visitWidgets(this::addRenderableWidget);
		repositionElements();
	}

	private void addTitle() {
		LinearLayout header = layout.addToHeader(LinearLayout.horizontal().spacing(6));
		header.defaultCellSetting().alignVerticallyMiddle();
		titleText = header.addChild(new StringWidget(title, font));
		// Says it all on a hover; pressing it does nothing more
		help = header.addChild(Button.builder(Component.literal("?"), button -> {
		}).width(20).build());
	}

	private void addContents() {
		rows = layout.addToContents(new MappingList(minecraft, width, layout.getContentHeight(), layout.getHeaderHeight()));
		rows.setScrollAmount(scrollToEnd ? Double.MAX_VALUE : lastScroll);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (inputCapture != null && !Mapper.pad().connected()) {
			// The pad went away while waiting: the wait ends, and the row shows it
			stopCaptures();
			setFocused(null);
		}
		if (titleText != null && titleShowsBulk != bulk) {
			// The status row may be scrolled away; the title is always in sight
			titleShowsBulk = bulk;
			titleText.setMessage(bulk ? Component.translatable(KEY + "bulk.running").withStyle(ChatFormatting.YELLOW) : title);
			layout.arrangeElements();
		}
		if (cancel != null) {
			cancel.active = session.changed();
		}
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		// Only under the mouse: a focus left on it would show it everywhere
		if (help != null && help.isHovered()) {
			List<FormattedCharSequence> lines = new ArrayList<>();
			for (String paragraph : Component.translatable(KEY + "help").getString().split("\n")) {
				lines.addAll(font.split(Component.literal(paragraph), HELP_WIDTH));
			}
			graphics.setTooltipForNextFrame(font, lines, mouseX, mouseY);
		}
	}

	private void addFooter() {
		LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(FOOTER_GAP));
		footer.addChild(Button.builder(Component.translatable(KEY + "settings"),
				button -> GameScreens.open(new MapperSettingsScreen(this))).width(FOOTER_WIDTH).build());
		cancel = footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> {
			stopCaptures();
			session.restore();
			GameScreens.open(lastScreen);
			lastScroll = 0;
		}).width(FOOTER_WIDTH).build());
		cancel.setTooltip(Tooltip.create(Component.translatable(KEY + "cancel.tooltip")));
		cancel.active = false;
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(FOOTER_WIDTH).build());
	}

	@Override
	protected void repositionElements() {
		layout.arrangeElements();
		if (rows != null) {
			rows.updateSize(width, layout);
		}
	}

	/** A new screen: the rows' widgets are made with the rows. */
	void reopen(boolean toEnd) {
		GameScreens.open(new MapperScreen(lastScreen, toEnd, session));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (outputCapture.key(event)) {
			return true;
		}
		if (inputCapture != null && event.isEscape()) {
			stopCaptures();
			return true;
		}
		if (inputCapture != null && bulk && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
			// This row stays as it was
			nextInBulk(inputCapture);
			return true;
		}
		if (inputCapture != null && bulk && (event.key() == InputConstants.KEY_DELETE || event.key() == InputConstants.KEY_BACKSPACE)) {
			// Back one row, to set it again; the first stays the first
			List<Role> roles = MapperConfig.current.activeProfile().roles;
			startInputCapture(roles.get(Math.max(0, roles.indexOf(inputCapture) - 1)), true);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (outputCapture.mouse(event)) {
			return true;
		}
		if (inputCapture != null) {
			// A click anywhere leaves the input as it was
			stopCaptures();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void stopCaptures() {
		outputCapture.cancel();
		inputCapture = null;
		bulk = false;
		Mapper.cancelCapture();
	}

	@Override
	public void removed() {
		stopCaptures();
		if (rows != null) {
			lastScroll = rows.scrollAmount();
		}
		super.removed();
	}

	@Override
	public void onClose() {
		stopCaptures();
		MapperConfig.save();
		Mapper.stop();
		GameScreens.open(lastScreen);
		// Opened again later, it starts from the top
		lastScroll = 0;
	}

	/** For the tests. */
	public double scroll() {
		return rows.scrollAmount();
	}

	public void scrollTo(double amount) {
		rows.setScrollAmount(amount);
	}

	public Button presetsButton() {
		return rows.tools.presets;
	}

	public Button clearOutputsButton() {
		return rows.tools.clear;
	}

	public Button deviceButton() {
		return rows.statusEntry().device;
	}

	public Button bulkButton() {
		return rows.statusEntry().bulk;
	}

	public boolean isBulk() {
		return bulk;
	}

	/** Waiting for a push on the pad or a key: then nothing else may act on the pad's input on this screen. */
	public boolean isWaiting() {
		return inputCapture != null || outputCapture.isActive();
	}

	/** The top of a role row as it is scrolled now. */
	public int rowTop(int row) {
		return rows.getRowTop(rows.children().indexOf(rows.roleEntry(row)));
	}

	public Button helpButton() {
		return help;
	}

	/** For the tests: the role row's input or output button, by its place. */
	public Button inputButton(int row) {
		return rows.roleEntry(row).input;
	}

	public Button outputButton(int row) {
		return rows.roleEntry(row).output;
	}

	public Button clearInputButton(int row) {
		return rows.roleEntry(row).clearInput;
	}

	public Button clearOutputButton(int row) {
		return rows.roleEntry(row).clearOutput;
	}

	public Button cancelButton() {
		return cancel;
	}

	@Override
	public void setFocused(GuiEventListener focused) {
		if (bulk && focused != null) {
			return;
		}
		super.setFocused(focused);
	}

	private void startInputCapture(Role role, boolean inBulk) {
		stopCaptures();
		if (inBulk) {
			// Nothing focused, so no Enter or Space from anywhere presses a button meanwhile
			setFocused(null);
		}
		inputCapture = role;
		bulk = inBulk;
		if (inBulk) {
			rows.show(role);
		}
		Mapper.capture(input -> {
			role.input = input;
			if (bulk) {
				nextInBulk(role);
				return;
			}
			inputCapture = null;
			// Else the next Space or Enter from the pad presses the button again
			setFocused(null);
		});
	}

	/** The row after this one waits next, or the bulk is over at the last. */
	private void nextInBulk(Role done) {
		List<Role> roles = MapperConfig.current.activeProfile().roles;
		int next = roles.indexOf(done) + 1;
		if (next <= 0 || next >= roles.size()) {
			stopCaptures();
			setFocused(null);
			return;
		}
		startInputCapture(roles.get(next), true);
	}

	private void startOutputCapture(Role role) {
		stopCaptures();
		outputCapture.start(role, () -> setFocused(null));
	}

	final class MappingList extends ContainerObjectSelectionList<MappingList.Entry> {
		private StatusEntry status;
		private ToolsEntry tools;

		MappingList(Minecraft minecraft, int width, int height, int y) {
			super(minecraft, width, height, y, 24);
			MapperSettings settings = MapperConfig.current;
			addEntry(status = new StatusEntry());
			addEntry(new ProfileEntry());
			addEntry(tools = new ToolsEntry());
			addEntry(new ColumnsEntry());
			for (Role role : settings.activeProfile().roles) {
				addEntry(new RoleEntry(role));
			}
			addEntry(new AddEntry());
			// Room below the last row, so it can be scrolled up from the footer
			for (int i = 0; i < BOTTOM_SPACE_ROWS; i++) {
				addEntry(new SpaceEntry());
			}
		}

		StatusEntry statusEntry() {
			return status;
		}

		/** The row of this role in the middle, so the rows to come are in sight. */
		void show(Role role) {
			children().stream().filter(entry -> entry instanceof RoleEntry row && row.role == role).findFirst().ifPresent(this::centerScrollOn);
		}

		@Override
		public void setFocused(GuiEventListener child) {
			// While the bulk goes, focus that moves (from another mod reading the pad, say) would scroll the rows away
			if (bulk && child != null) {
				return;
			}
			super.setFocused(child);
		}

		RoleEntry roleEntry(int row) {
			return children().stream().filter(RoleEntry.class::isInstance).map(RoleEntry.class::cast).skip(row).findFirst().orElseThrow();
		}

		@Override
		public int getRowWidth() {
			return ROW_WIDTH;
		}

		abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
		}

		/** The device read, chosen from a list, and the bulk setting of the inputs. */
		final class StatusEntry extends Entry {
			private static final int BULK_WIDTH = OUTPUT_WIDTH + DETAIL_WIDTH + GAP;
			final Button bulk;
			final Button device;
			private String shownTip;

			StatusEntry() {
				device = Button.builder(Component.empty(), button -> {
					stopCaptures();
					GameScreens.open(new DeviceScreen(MapperScreen.this));
				}).width(ROW_WIDTH - BULK_WIDTH - GAP).build();
				bulk = Button.builder(Component.translatable(KEY + "bulk"), button -> {
					List<Role> roles = MapperConfig.current.activeProfile().roles;
					if (!roles.isEmpty()) {
						startInputCapture(roles.getFirst(), true);
					}
				}).width(BULK_WIDTH).build();
				bulk.setTooltip(Tooltip.create(Component.translatable(KEY + "bulk.tooltip")));
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				PadState pad = Mapper.pad();
				String wanted = MapperConfig.current.device;
				Component name;
				if (wanted.isEmpty()) {
					name = pad.connected() ? Component.translatable(KEY + "device.auto", pad.name()) : Component.translatable(KEY + "device.auto_none");
				} else {
					name = pad.connected() ? Component.literal(wanted) : Component.translatable(KEY + "device.missing", wanted).withStyle(ChatFormatting.GRAY);
				}
				device.setMessage(Component.translatable(KEY + "device", name));
				Component status = !pad.connected() ? Component.translatable(KEY + "status.none")
						: Component.translatable(KEY + (pad.isGamepad() ? "status.gamepad" : "status.raw"), pad.name());
				String tip = status.getString();
				if (!tip.equals(shownTip)) {
					// Made again only when it changes: a tooltip keeps its lines split once
					shownTip = tip;
					device.setTooltip(Tooltip.create(status.copy().append("\n").append(Component.translatable(KEY + "device.tooltip"))));
				}
				int x = getContentX();
				device.setPosition(x, getContentY());
				device.extractRenderState(graphics, mouseX, mouseY, partialTick);
				bulk.setPosition(x + ROW_WIDTH - BULK_WIDTH, getContentY());
				bulk.active = pad.connected() && !MapperScreen.this.bulk;
				bulk.extractRenderState(graphics, mouseX, mouseY, partialTick);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(device, bulk);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(device, bulk);
			}
		}

		/** The profile in use: a click opens the list of them. */
		final class ProfileEntry extends Entry {
			private final Button choice;

			ProfileEntry() {
				choice = Button.builder(Component.translatable(KEY + "profile", Labels.text(MapperConfig.current.activeProfile().name)), button -> {
					stopCaptures();
					GameScreens.open(new ProfileScreen(MapperScreen.this));
				}).width(ROW_WIDTH).build();
				choice.setTooltip(Tooltip.create(Component.translatable(KEY + "profile.tooltip")));
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				choice.setPosition(getContentX(), getContentY());
				choice.extractRenderState(graphics, mouseX, mouseY, partialTick);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(choice);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(choice);
			}
		}

		/** Over the columns: common layouts for the left one, and clearing the right one. */
		final class ToolsEntry extends Entry {
			private static final int CLEAR_WIDTH = OUTPUT_WIDTH + DETAIL_WIDTH + GAP;
			final Button presets;
			final Button clear;

			ToolsEntry() {
				presets = Button.builder(Component.translatable(KEY + "preset"), button -> {
					stopCaptures();
					GameScreens.open(new PresetScreen(MapperScreen.this));
				}).width(ROW_WIDTH - CLEAR_WIDTH - GAP).build();
				presets.setTooltip(Tooltip.create(Component.translatable(KEY + "preset.tooltip")));
				clear = Button.builder(Component.translatable(KEY + "clear_outputs"), button -> {
					stopCaptures();
					GameScreens.open(new ConfirmScreen(yes -> {
						if (yes) {
							InputPresets.clearOutputs(MapperConfig.current.activeProfile());
							Mapper.stop();
							MapperConfig.save();
						}
						reopen(false);
					}, Component.translatable(KEY + "clear_outputs.confirm_title"), Component.translatable(KEY + "clear_outputs.confirm_body")));
				}).width(CLEAR_WIDTH).build();
				clear.setTooltip(Tooltip.create(Component.translatable(KEY + "clear_outputs.tooltip")));
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				int x = getContentX();
				presets.setPosition(x, getContentY());
				clear.setPosition(x + ROW_WIDTH - CLEAR_WIDTH, getContentY());
				presets.extractRenderState(graphics, mouseX, mouseY, partialTick);
				clear.extractRenderState(graphics, mouseX, mouseY, partialTick);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(presets, clear);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(presets, clear);
			}
		}

		/** The heads of the three columns. */
		final class ColumnsEntry extends Entry {
			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				int x = getContentX();
				int y = getContentYMiddle() - font.lineHeight / 2;
				centered(graphics, Component.translatable(KEY + "column.input"), x, INPUT_WIDTH, y);
				centered(graphics, Component.translatable(KEY + "column.role"), x + INPUT_WIDTH + GAP, ROLE_WIDTH, y);
				centered(graphics, Component.translatable(KEY + "column.output"), x + INPUT_WIDTH + ROLE_WIDTH + 2 * GAP, OUTPUT_WIDTH, y);
			}

			private void centered(GuiGraphicsExtractor graphics, Component text, int x, int width, int y) {
				Component shown = text.copy().withStyle(ChatFormatting.YELLOW);
				graphics.text(font, shown, x + (width - font.width(shown)) / 2, y, -1);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of();
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of();
			}
		}

		final class RoleEntry extends Entry {
			private final Role role;
			final Button input;
			final Button output;
			final Button clearInput;
			final Button clearOutput;
			private final Button detail;
			private String shownInput;
			private String shownOutput;

			RoleEntry(Role role) {
				this.role = role;
				input = Button.builder(Component.empty(), button -> startInputCapture(role, false)).width(INPUT_WIDTH - CROSS_WIDTH).build();
				input.setTooltip(Tooltip.create(Component.translatable(KEY + "column.input.tooltip")));
				output = Button.builder(Component.empty(), button -> startOutputCapture(role)).width(OUTPUT_WIDTH - CROSS_WIDTH).build();
				output.setTooltip(Tooltip.create(Component.translatable(KEY + "column.output.tooltip")));
				clearInput = Button.builder(Component.literal("✕"), button -> {
					stopCaptures();
					role.input = null;
					// Greyed at once; the drawing keeps it so, but a row out of sight is not drawn
					button.active = false;
					setFocused(null);
				}).width(CROSS_WIDTH).build();
				clearInput.setTooltip(Tooltip.create(Component.translatable(KEY + "clear_input.tooltip")));
				clearOutput = Button.builder(Component.literal("✕"), button -> {
					stopCaptures();
					role.output = Output.none();
					Mapper.stop();
					button.active = false;
					setFocused(null);
				}).width(CROSS_WIDTH).build();
				clearOutput.setTooltip(Tooltip.create(Component.translatable(KEY + "clear_output.tooltip")));
				detail = Button.builder(Component.literal("..."), button -> {
					stopCaptures();
					GameScreens.open(new RoleScreen(MapperScreen.this, role));
				}).width(DETAIL_WIDTH).build();
				detail.setTooltip(Tooltip.create(Component.translatable(KEY + "detail.tooltip")));
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				// Read each frame: a capture, the detail screen or a rebinding may have changed them
				// An input by the gamepad layout, while the device is read by its numbers only: it is never pushed
				PadState pad = Mapper.pad();
				boolean unread = role.input != null && !role.input.raw && pad.connected() && !pad.isGamepad();
				input.setMessage(inputCapture == role ? waiting(Component.translatable(KEY + "capture.input"))
						: unread ? Labels.input(role.input).copy().withStyle(ChatFormatting.DARK_GRAY) : Labels.input(role.input));
				output.setMessage(outputCapture.isFor(role) ? waiting(Component.translatable(KEY + "capture.output")) : Labels.output(role.output));
				shownInput = tip(input, shownInput, unread ? "column.input.tooltip_unread" : "column.input.tooltip");
				shownOutput = tip(output, shownOutput, "column.output.tooltip");
				int x = getContentX();
				int y = getContentY();
				input.setPosition(x, y);
				clearInput.setPosition(x + INPUT_WIDTH - CROSS_WIDTH, y);
				clearInput.active = role.input != null;
				output.setPosition(x + INPUT_WIDTH + ROLE_WIDTH + 2 * GAP, y);
				clearOutput.setPosition(output.getX() + OUTPUT_WIDTH - CROSS_WIDTH, y);
				clearOutput.active = role.output.type != Output.Type.NONE;
				detail.setPosition(output.getX() + OUTPUT_WIDTH + GAP, y);
				input.extractRenderState(graphics, mouseX, mouseY, partialTick);
				clearInput.extractRenderState(graphics, mouseX, mouseY, partialTick);
				output.extractRenderState(graphics, mouseX, mouseY, partialTick);
				clearOutput.extractRenderState(graphics, mouseX, mouseY, partialTick);
				detail.extractRenderState(graphics, mouseX, mouseY, partialTick);
				Component name = Labels.role(role);
				int nameX = x + INPUT_WIDTH + GAP;
				String shown = font.plainSubstrByWidth(name.getString(), ROLE_WIDTH);
				graphics.text(font, shown, nameX + (ROLE_WIDTH - font.width(shown)) / 2, getContentYMiddle() - font.lineHeight / 2, -1);
				// The input pushed now, so the player sees which row it is
				if (role.input != null && Mapper.pad().value(role.input) >= role.pressPoint) {
					graphics.fill(x - 3, y, x - 1, y + 20, 0xFF55FF55);
				}
			}

			/** A name cut off on the button is put whole at the top of its tooltip. Made again only on a change. */
			private String tip(Button button, String shown, String hint) {
				String text = button.getMessage().getString() + hint;
				if (text.equals(shown)) {
					return shown;
				}
				Component help = Component.translatable(KEY + hint);
				button.setTooltip(Tooltip.create(font.width(button.getMessage()) > button.getWidth() - 8
						? button.getMessage().copy().append("\n").append(help) : help));
				return text;
			}

			private static Component waiting(Component text) {
				return Component.literal("> ").append(text.copy().withStyle(ChatFormatting.YELLOW)).append(" <");
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(input, clearInput, output, clearOutput, detail);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(input, clearInput, output, clearOutput, detail);
			}
		}

		final class SpaceEntry extends Entry {
			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of();
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of();
			}
		}

		final class AddEntry extends Entry {
			private final Button add;

			AddEntry() {
				add = Button.builder(Component.translatable(KEY + "add"), button -> {
					stopCaptures();
					Role role = new Role(Defaults.newRoleName(MapperConfig.current.activeProfile().roles), null,
							Output.none());
					MapperConfig.current.activeProfile().roles.add(role);
					reopen(true);
				}).width(ROW_WIDTH).build();
			}

			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
				add.setPosition(getContentX(), getContentY());
				add.extractRenderState(graphics, mouseX, mouseY, partialTick);
			}

			@Override
			public List<? extends GuiEventListener> children() {
				return List.of(add);
			}

			@Override
			public List<? extends NarratableEntry> narratables() {
				return List.of(add);
			}
		}
	}

}
