package sand.controllermapper.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import sand.controllermapper.InputSender;

/** Modifiers held from the pad go with the real keyboard's keys. */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
	@ModifyVariable(method = "keyPress", at = @At("HEAD"), argsOnly = true)
	private KeyEvent controllerMapper$keyModifiers(KeyEvent event) {
		return InputSender.withHeldModifiers(event);
	}
}
