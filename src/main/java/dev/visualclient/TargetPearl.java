package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

/** Враг бросил эндер-жемчуг: считаем, где он упадёт, и кидаем свой в ту же точку. */
public final class TargetPearl {
    private static final double SPEED = 1.5;
    private static final double MIN_DISTANCE = 8.0;
    private static final double MAX_ERROR = 4.0;
    private static final Set<Integer> DONE = new HashSet<>();
    private static Object world;

    private record Aim(float yaw, float pitch, double error, int ticks) { }

    public static void tick(MinecraftClient mc) {
        if (world != mc.world) {
            world = mc.world;
            DONE.clear();
        }
        ClientPlayerEntity me = mc.player;
        if (!Module.TARGET_PEARL.enabled || me == null || mc.world == null) return;

        for (Entity e : mc.world.getEntities()) {
            if (e.getType() != EntityType.ENDER_PEARL || DONE.contains(e.getId())) continue;
            PlayerEntity owner = owner(mc, (ProjectileEntity) e);
            // Свой жемчуг, жемчуг друга или хозяин неизвестен: пропускаем навсегда.
            if (owner == null || !Killer.isTarget(me, owner)) {
                DONE.add(e.getId());
                continue;
            }
            // Пока открыто меню, идёт еда или кулдаун, попробуем на следующем тике.
            if (mc.currentScreen != null || me.isUsingItem() || !ready(me)) return;

            DONE.add(e.getId());
            Trajectory.Landing land = Trajectory.pearlLanding(mc, e, new Vec3d(e.getX(), e.getY(), e.getZ()), e.getVelocity());
            if (land == null || land.pos().distanceTo(me.getEyePos()) < MIN_DISTANCE) continue;
            Aim aim = solve(mc, me, land.pos());
            if (aim == null || aim.error > MAX_ERROR) {
                me.sendMessage(Text.literal("§cTargetPearl: не долететь до " + owner.getName().getString()), true);
                continue;
            }
            if (ClickPearl.throwAt(mc, aim.yaw, aim.pitch)) {
                me.sendMessage(Text.literal("§dTargetPearl §f→ " + owner.getName().getString()), true);
            }
            return;
        }
    }

    private static boolean ready(ClientPlayerEntity me) {
        ItemStack stack = me.getOffHandStack();
        if (!stack.isOf(Items.ENDER_PEARL)) {
            int slot = ClickPearl.hotbarPearl(me.getInventory());
            if (slot < 0) return false;
            stack = me.getInventory().getStack(slot);
        }
        return !me.getItemCooldownManager().isCoolingDown(stack);
    }

    /** Хозяин из данных сущности, а если сервер его не прислал, ближайший к жемчугу игрок. */
    private static PlayerEntity owner(MinecraftClient mc, ProjectileEntity pearl) {
        if (pearl.getOwner() instanceof PlayerEntity p) return p;
        if (pearl.age > 3) return null;
        PlayerEntity best = null;
        double bestDist = 25.0;
        for (PlayerEntity p : mc.world.getPlayers()) {
            double d = p.squaredDistanceTo(pearl);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    /** Перебор угла наклона с поправкой по горизонтали на собственную скорость. */
    private static Aim solve(MinecraftClient mc, ClientPlayerEntity me, Vec3d target) {
        Vec3d start = me.getEyePos().subtract(0, 0.1, 0);
        double wanted = Math.atan2(target.z - start.z, target.x - start.x);
        float yaw = (float) Math.toDegrees(wanted) - 90f;
        Aim best = null;
        for (int pass = 0; pass < 2; pass++) {
            for (float pitch = -75f; pitch <= 75f; pitch += 3f) best = pick(best, test(mc, me, start, target, yaw, pitch));
            if (best == null) return null;
            float center = best.pitch;
            for (float pitch = center - 3f; pitch <= center + 3f; pitch += 0.25f) {
                best = pick(best, test(mc, me, start, target, yaw, pitch));
            }
            Trajectory.Landing l = Trajectory.pearlLanding(mc, me, start, velocity(me, best.yaw, best.pitch));
            if (l == null) break;
            double got = Math.atan2(l.pos().z - start.z, l.pos().x - start.x);
            yaw = best.yaw + (float) Math.toDegrees(Math.IEEEremainder(wanted - got, Math.PI * 2));
        }
        return best;
    }

    /** Точнее важнее, при равной точности (в пределах блока) быстрее. */
    private static Aim pick(Aim a, Aim b) {
        if (a == null) return b;
        if (b == null) return a;
        double sa = Math.max(a.error, 1.0) * 1000 + a.ticks;
        double sb = Math.max(b.error, 1.0) * 1000 + b.ticks;
        return sb < sa ? b : a;
    }

    private static Aim test(MinecraftClient mc, ClientPlayerEntity me, Vec3d start, Vec3d target, float yaw, float pitch) {
        Trajectory.Landing l = Trajectory.pearlLanding(mc, me, start, velocity(me, yaw, pitch));
        return l == null ? null : new Aim(yaw, pitch, l.pos().distanceTo(target), l.ticks());
    }

    private static Vec3d velocity(ClientPlayerEntity me, float yawDeg, float pitchDeg) {
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        Vec3d own = me.getVelocity();
        return new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch))
                .multiply(SPEED).add(own.x, me.isOnGround() ? 0 : own.y, own.z);
    }
}
