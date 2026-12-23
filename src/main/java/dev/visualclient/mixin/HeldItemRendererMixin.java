package dev.visualclient.mixin;

import dev.visualclient.Config;
import dev.visualclient.Module;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.item.ItemStack;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SwingAnim: предмет в руке меньше, а при ударе уходит вперёд и вращается (3D).
 * Оба метода стабильны между версиями; require = 0, чтобы при смене имён игра не падала.
 */
@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "applyEquipOffset", at = @At("TAIL"), require = 0)
    private void visualclient$smaller(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
        float k = Module.SWING_ANIM.enabled ? Config.swingScale / 100f : 1f;
        if (Module.VIEW_MODEL.enabled) k *= Config.vm[3] / 10f;
        matrices.scale(k, k, k);
    }

    /** Сдвиг всей руки (и пустой тоже): ViewModel и гребки при плавании в режиме 3D. */
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void visualclient$push(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                   float swing, ItemStack item, float equip, MatrixStack matrices,
                                   OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.push();
        float side = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT) ? 1f : -1f;
        if (Module.VIEW_MODEL.enabled) {
            matrices.translate(side * Config.vm[0] * 0.08f, Config.vm[1] * 0.08f, -Config.vm[2] * 0.08f);
        }
        if (Module.SWING_ANIM.enabled && Config.swingMode == 3 && player.isSwimming()) {
            float t = (player.age + tickProgress) * 0.35f;
            matrices.translate(side * 0.18f * MathHelper.sin(t), 0.08f * MathHelper.cos(t), -0.2f * MathHelper.cos(t));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 25f * MathHelper.sin(t)));
        }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void visualclient$pop(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                  float swing, ItemStack item, float equip, MatrixStack matrices,
                                  OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        matrices.pop();
    }

    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void visualclient$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        if (!Module.SWING_ANIM.enabled) return;
        ci.cancel();
        if (swingProgress <= 0f) return;

        float side = arm == Arm.RIGHT ? 1f : -1f;
        float s = MathHelper.clamp(swingProgress, 0f, 1f);
        float arc = MathHelper.sin(s * MathHelper.PI);
        float ease = s * s * (3f - 2f * s);
        float angle = ease * 360f;

        // Предмет уходит вперёд и чуть наклоняется к экрану: так вращение выглядит объёмным.
        matrices.translate(side * 0.10f * arc, -0.04f * arc, -0.40f * arc);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28f * arc));
        switch (Config.swingMode) {
            case 3 -> {
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * 70f * arc));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side * 25f * arc));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-55f * arc));
            }
            case 1 -> matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * angle));
            case 2 -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-angle));
            default -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * angle));
        }
    }
}
