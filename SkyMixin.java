package dev.ectl.mixin;

import dev.ectl.Module;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public class SkyMixin {
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    private void ectl$purple(EnvironmentAttribute<?> a, float partial, CallbackInfoReturnable<Object> cir) {
        if (!Module.PurpleSky.on) return;
        if (a == EnvironmentAttributes.SKY_COLOR) cir.setReturnValue(0xFF7B2CBF);
        else if (a == EnvironmentAttributes.FOG_COLOR) cir.setReturnValue(0xFFC77DFF);
    }
}
