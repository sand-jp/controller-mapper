package sand.controllermapper.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import sand.controllermapper.InputSender;

/** Modifiers held from the pad go with the real mouse's clicks: sneak and click is a shift-click. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@ModifyVariable(method = "onButton", at = @At("HEAD"), argsOnly = true)
	private MouseButtonInfo controllerMapper$clickModifiers(MouseButtonInfo info) {
		int mods = info.modifiers() | InputSender.heldModifiers();
		return mods == info.modifiers() ? info : new MouseButtonInfo(info.button(), mods);
	}
}
