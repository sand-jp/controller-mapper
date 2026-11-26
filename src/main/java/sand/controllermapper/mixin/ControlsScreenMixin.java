package sand.controllermapper.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sand.controllermapper.GameScreens;
import sand.controllermapper.client.MapperScreen;

/** The mapping screen from the game's own controls, for those without Mod Menu. */
@Mixin(ControlsScreen.class)
abstract class ControlsScreenMixin extends OptionsSubScreen {
	private ControlsScreenMixin(Screen parent, net.minecraft.client.Options options, Component title) {
		super(parent, options, title);
	}

	@Inject(method = "addOptions", at = @At("TAIL"))
	private void controllerMapper$button(CallbackInfo info) {
		Screen self = this;
		list.addSmall(Button.builder(Component.translatable("controller_mapper.open"),
				button -> GameScreens.open(new MapperScreen(self))).build(), null);
	}
}
