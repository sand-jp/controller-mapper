package sand.controllermapper.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Where the game's own clicks and wheel go in: private before 26.3. */
@Mixin(MouseHandler.class)
public interface MouseHandlerInvoker {
	@Invoker("onButton")
	void controllerMapper$onButton(long window, MouseButtonInfo info, int action);

	@Invoker("onScroll")
	void controllerMapper$onScroll(long window, double x, double y);
}
