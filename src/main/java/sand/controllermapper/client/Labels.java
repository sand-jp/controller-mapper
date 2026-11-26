package sand.controllermapper.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.Mode;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.PadInput;
import sand.controllermapper.mapping.Profile;
import sand.controllermapper.mapping.Role;

/** How rows, inputs and outputs are named on the screens. */
public final class Labels {
	public static final String KEY = "controller_mapper.";
	private static final int GAMEPAD_BUTTON_NAMES = 26;
	private static final int GAMEPAD_AXIS_NAMES = 6;

	private Labels() {
	}

	/** This mod's own names are translated; a name the player gave is shown as it is. */
	public static Component text(String name) {
		if (name == null || name.isBlank()) {
			return Component.translatable(KEY + "unnamed");
		}
		if (!name.startsWith(KEY)) {
			return Component.literal(name);
		}
		// "key#3": the key with a number, as for the spare rows
		int mark = name.indexOf('#');
		return mark < 0 ? Component.translatable(name) : Component.translatable(name.substring(0, mark), name.substring(mark + 1));
	}

	public static Component role(Role role) {
		return text(role.name);
	}

	public static Component input(PadInput input) {
		if (input == null) {
			return Component.translatable(KEY + "input.none");
		}
		if (!input.raw) {
			return switch (input.kind) {
				case BUTTON -> input.index < GAMEPAD_BUTTON_NAMES ? Component.translatable(KEY + "input.button." + input.index)
						: Component.translatable(KEY + "input.raw_button", input.index + 1);
				case AXIS -> input.index < GAMEPAD_AXIS_NAMES
						? Component.translatable(KEY + "input.axis." + input.index + (input.direction > 0 ? ".plus" : ".minus"))
						: Component.translatable(KEY + "input.raw_axis", input.index + 1, sign(input.direction));
				case HAT -> Component.translatable(KEY + "input.none");
			};
		}
		// From 1, as printed on the pads and shown by Windows and JoyToKey; the file keeps SDL's numbers, from 0
		return switch (input.kind) {
			case BUTTON -> Component.translatable(KEY + "input.raw_button", input.index + 1);
			case AXIS -> Component.translatable(KEY + "input.raw_axis", input.index + 1, sign(input.direction));
			case HAT -> Component.translatable(KEY + "input.raw_hat", input.index + 1, Component.translatable(KEY + "input.hat." + input.direction));
		};
	}

	private static String sign(int direction) {
		return direction > 0 ? "+" : "-";
	}

	public static Component output(Output output) {
		return switch (output.type) {
			case NONE -> Component.translatable(KEY + "output.none");
			case KEY -> {
				InputConstants.Key key = Mapper.keyByName(output.key);
				if (key == null) {
					yield output.key.isEmpty() ? Component.translatable(KEY + "output.none") : Component.translatable(KEY + "output.missing_key", output.key);
				}
				yield key.getDisplayName();
			}
			case KEY_MAPPING -> {
				KeyMapping mapping = KeyMapping.get(output.key);
				if (mapping == null) {
					yield Component.translatable(KEY + "output.missing_mapping", output.key);
				}
				yield Component.translatable(KEY + "output.mapping", Component.translatable(output.key), mapping.getTranslatedKeyMessage());
			}
			case MOUSE_MOVE -> Component.translatable(KEY + (output.proportional ? "output.move_speed" : "output.move"), number(output.x), number(output.y));
			case SCROLL -> Component.translatable(KEY + "output.scroll", number(output.y));
			case SPECIAL -> switch (output.special) {
				case TURBO_ON -> Component.translatable(KEY + (MapperConfig.current.cheatFeatures ? "special.turbo_on" : "special.turbo_on_off"));
				case TURBO_OFF -> Component.translatable(KEY + "special.turbo_off");
				case SENSITIVITY -> Component.translatable(KEY + "special.sensitivity");
				case PROFILE -> Component.translatable(KEY + "special.profile");
			};
		};
	}

	/** The profile a special row puts in, by its name. */
	public static Component profileOf(Output output) {
		Profile profile = MapperConfig.current.profile(output.profile);
		return profile == null ? Component.translatable(KEY + "output.none") : text(profile.name);
	}

	public static Component type(Output.Type type) {
		return Component.translatable(KEY + "type." + type.name().toLowerCase(Locale.ROOT));
	}

	public static Component mode(Mode mode) {
		return Component.translatable(KEY + "mode." + mode.name().toLowerCase(Locale.ROOT));
	}

	public static String number(double value) {
		if (value == Math.rint(value)) {
			return String.format(Locale.ROOT, "%+d", (long) value);
		}
		return String.format(Locale.ROOT, "%+.1f", value);
	}
}
