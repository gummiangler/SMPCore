package io.github.gummiangler.smpcore.mobevents;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.PathfinderMob;

import java.util.EnumSet;

public class GoalWalkToBoss extends Goal {
    private final PathfinderMob mob;
    private final LivingEntity target;
    private final double speed;


    public GoalWalkToBoss(PathfinderMob mob, LivingEntity target, double speed) {
        this.mob = mob;
        this.target = target;
        this.speed = speed;

        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return target != null && target.isAlive();
    }


    @Override
    public void start() {
        this.mob.getNavigation().moveTo(this.target, this.speed);
    }


    @Override
    public boolean canContinueToUse() {
        return !this.mob.getNavigation().isDone();
    }
}
