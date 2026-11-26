package sand.controllermapper.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Mouse movement as SDL gives it from 26.3: where it is, and how far it went. */
@Mixin(MouseHandler.class)
public interface MouseMoveInvoker {
	@Invoker("onMove")
	void controllerMapper$onMove(long window, double x, double y, double dx, double dy);
}
