package sand.controllermapper.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sand.controllermapper.InputSender;

@Mixin(InputConstants.class)
abstract class InputConstantsMixin {
	/** The game's own look at the keyboard sees the keys held from the pad too. Before 26.3 the window goes first, so the key is taken by type. */
	@Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
	private static void controllerMapper$held(CallbackInfoReturnable<Boolean> info, @Local(argsOnly = true) int key) {
		if (InputSender.isHeld(key)) {
			info.setReturnValue(true);
		}
	}
}
