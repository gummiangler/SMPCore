package io.github.gummiangler.smpcore.mobevents;

import io.github.gummiangler.smpcore.SMPCore;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTables;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MobSpawner {
    private static final Random rand = new Random();
    private final SMPCore plugin;

    public MobSpawner(SMPCore plugin) {
        this.plugin = plugin;
    }

    //Spawnt eine Mob-Wave
    public void spawnMobWave(Location location){
        if (location == null) {
            return;
        }
        World world = location.getWorld();
        double r = rand.nextDouble();
        List<LivingEntity> mobs = new ArrayList<>();
        if (r < 0.1) {
            mobs.add(spawnNetheriteZombie(world, location));
            mobs.addAll(spawnBossCompanion(location, 15, mobs.getFirst()));
        } else {
            if (r < 0.4) mobs.add(spawnDiamondZombie(world, location));
            else mobs.add(spawnIronZombie(world, location));
            mobs.addAll(spawnBossCompanion(location, rand.nextInt(10, 15), mobs.getFirst()));
        }
        executeCleanup(mobs, 6000L);
    }

    public void executeCleanup(List<LivingEntity> mobs, long delay) {
        if (mobs.isEmpty()) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            boolean noMobDamaged = true;
            long currentTime = System.currentTimeMillis();
            for (LivingEntity mob : mobs) {
                long lastDamage = mob.getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "lastDamage"), PersistentDataType.LONG, 0L);
                if (currentTime - lastDamage < 60000L) {
                    noMobDamaged = false;
                    break;
                }
            }
            if (noMobDamaged) {
                for (LivingEntity mob : mobs) {
                    mob.remove();
                }
                mobs.clear();
            } else {
                executeCleanup(mobs, 1200L);
            }
        }, delay);
    }

    //Iron Zombie Konfiguration
    private LivingEntity spawnIronZombie(World world, Location location){
        LivingEntity ironZombie = (LivingEntity) world.spawnEntity(location, EntityType.ZOMBIE);
        EntityEquipment equipment = ironZombie.getEquipment();
        if (equipment == null) return null;

        prepMob(ironZombie, "iron");

        ItemStack boots = new ItemStack(Material.IRON_BOOTS, 1);
        boots.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack leggins = new ItemStack(Material.IRON_LEGGINGS, 1);
        leggins.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack chestplate = new ItemStack(Material.IRON_CHESTPLATE, 1);
        chestplate.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack helmet = new ItemStack(Material.IRON_HELMET, 1);
        helmet.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack sword = new ItemStack(Material.IRON_SWORD, 1);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);

        prepEquipment(equipment, boots, leggins, chestplate, helmet, sword, null);

        return ironZombie;
    }

    //Diamond Zombie Konfiguration
    private LivingEntity spawnDiamondZombie(World world, Location location){
        LivingEntity diamondZombie = (LivingEntity) world.spawnEntity(location, EntityType.ZOMBIE);
        EntityEquipment equipment = diamondZombie.getEquipment();
        if (equipment == null) return null;

        prepMob(diamondZombie, "diamond");

        ItemStack boots = new ItemStack(Material.DIAMOND_BOOTS, 1);
        boots.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack leggins = new ItemStack(Material.DIAMOND_LEGGINGS, 1);
        leggins.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack chestplate = new ItemStack(Material.DIAMOND_CHESTPLATE, 1);
        chestplate.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack helmet = new ItemStack(Material.DIAMOND_HELMET, 1);
        helmet.addEnchantment(Enchantment.PROTECTION, 3);

        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD, 1);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);

        prepEquipment(equipment, boots, leggins, chestplate, helmet, sword, new ItemStack(Material.TOTEM_OF_UNDYING));

        return diamondZombie;
    }

    //Netherite Zombie Konfiguration
    private LivingEntity spawnNetheriteZombie(World world, Location location){
        LivingEntity netheriteZombie = (LivingEntity) world.spawnEntity(location, EntityType.ZOMBIE);
        EntityEquipment equipment = netheriteZombie.getEquipment();
        if (equipment == null) return null;

        prepMob(netheriteZombie, "netherite");

        ItemStack boots = new ItemStack(Material.NETHERITE_BOOTS, 1);
        boots.addEnchantment(Enchantment.PROTECTION, 4);

        ItemStack leggins = new ItemStack(Material.NETHERITE_LEGGINGS, 1);
        leggins.addEnchantment(Enchantment.PROTECTION, 4);

        ItemStack chestplate = new ItemStack(Material.NETHERITE_CHESTPLATE, 1);
        chestplate.addEnchantment(Enchantment.PROTECTION, 4);

        ItemStack helmet = new ItemStack(Material.NETHERITE_HELMET, 1);
        helmet.addEnchantment(Enchantment.PROTECTION, 4);

        ItemStack sword = new ItemStack(Material.NETHERITE_SWORD, 1);
        sword.addEnchantment(Enchantment.SHARPNESS, 3);

        prepEquipment(equipment, boots, leggins, chestplate, helmet, sword, new ItemStack(Material.TOTEM_OF_UNDYING, 1));

        return netheriteZombie;

    }

    private void prepEquipment(EntityEquipment equipment, ItemStack boots, ItemStack leggins, ItemStack chestplate, ItemStack helmet, ItemStack sword, ItemStack offHand) {
        equipment.setBoots(boots);
        equipment.setLeggings(leggins);
        equipment.setChestplate(chestplate);
        equipment.setHelmet(helmet);
        equipment.setItemInMainHand(sword);
        equipment.setItemInOffHand(offHand);

        equipment.setBootsDropChance(0.0F);
        equipment.setLeggingsDropChance(0.0F);
        equipment.setChestplateDropChance(0.0F);
        equipment.setHelmetDropChance(0.0F);
        equipment.setItemInMainHandDropChance(0.0F);
        equipment.setItemInOffHandDropChance(0.0F);
    }

    private void prepMob(LivingEntity mob, String bossType){
        mob.setPersistent(false);
        mob.setRemoveWhenFarAway(true);
        mob.setCanPickupItems(false);
        mob.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, PotionEffect.INFINITE_DURATION, 1, false, false));
        mob.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 1, false, false));
        if (bossType != null) {
            mob.getPersistentDataContainer().set(new NamespacedKey(plugin, "boss"), PersistentDataType.STRING, bossType);
            if (!bossType.equals("companion")) {
                Mob bossMob = (Mob) mob;
                bossMob.setLootTable(LootTables.BAT.getLootTable());
            }
        }
    }

    private List<LivingEntity> spawnBossCompanion(Location location, int amount, LivingEntity boss){
        List<LivingEntity> companions = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            LivingEntity spawnedCompanion = spawnCompanionZombie(location, boss);
            EntityEquipment companionEquipment = spawnedCompanion.getEquipment();
            if (companionEquipment == null) continue;
            prepMob(spawnedCompanion, "companion");
            prepEquipment(companionEquipment, null, null, null, new ItemStack(Material.OAK_BUTTON, 1), null, null);
            companions.add(spawnedCompanion);
        }
        return companions;
    }

    public LivingEntity spawnCompanionZombie(Location loc, LivingEntity target) {
        CompanionZombie customZombie = new CompanionZombie(loc.getWorld(), target);
        LivingEntity bukkitEntity = customZombie.getBukkitLivingEntity();
        bukkitEntity.spawnAt(loc);
        return bukkitEntity;
    }

}
