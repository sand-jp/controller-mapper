package sand.controllermapper.client;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** A slider in steps, between two numbers. */
final class Slider extends AbstractSliderButton {
	static final int WIDTH = 150;
	static final int HEIGHT = 20;
	private final double min;
	private final double max;
	private final double step;
	private final DoubleSupplier get;
	private final DoubleConsumer set;
	private final DoubleFunction<Component> text;

	Slider(double min, double max, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<Component> text) {
		super(0, 0, WIDTH, HEIGHT, text.apply(get.getAsDouble()), Mth.clamp((get.getAsDouble() - min) / (max - min), 0.0, 1.0));
		this.min = min;
		this.max = max;
		this.step = step;
		this.get = get;
		this.set = set;
		this.text = text;
	}

	/** Shows the value read again, as after what it reads from was replaced. */
	void reload() {
		value = Mth.clamp((get.getAsDouble() - min) / (max - min), 0.0, 1.0);
		updateMessage();
	}

	private double current() {
		return Mth.clamp(min + Math.round(value * (max - min) / step) * step, min, max);
	}

	@Override
	protected void updateMessage() {
		setMessage(text.apply(current()));
	}

	@Override
	protected void applyValue() {
		set.accept(current());
	}
}
