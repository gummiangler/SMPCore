package io.github.gummiangler.smpcore.mobevents;

import net.minecraft.world.entity.monster.zombie.Zombie;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;

public class CompanionZombie extends Zombie {
    public CompanionZombie(org.bukkit.World world, org.bukkit.entity.LivingEntity entity) {
        super(((CraftWorld)world).getHandle());
        this.goalSelector.addGoal(5, new GoalWalkToBoss(this, ((CraftLivingEntity)entity).getHandle(), 1.0));

    }
}
