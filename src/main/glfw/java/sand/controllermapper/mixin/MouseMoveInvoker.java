package sand.controllermapper.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Mouse movement as GLFW gives it before 26.3: only where it is. */
@Mixin(MouseHandler.class)
public interface MouseMoveInvoker {
	@Invoker("onMove")
	void controllerMapper$onMove(long window, double x, double y);
}
