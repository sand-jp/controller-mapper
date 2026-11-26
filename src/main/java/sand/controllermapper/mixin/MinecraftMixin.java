package sand.controllermapper.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sand.controllermapper.Mapper;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	/** Each frame, once the keyboard's and mouse's own events have been run, and before the game's ticks. */
	@Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V", shift = At.Shift.AFTER))
	private void controllerMapper$frame(boolean advanceGameTime, CallbackInfo info) {
		Mapper.frame();
	}
}
