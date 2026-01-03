package io.github.gummiangler.smpcore.mobevents;

import io.github.gummiangler.smpcore.SMPCore;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class MobEventManager implements Listener {
    private final SMPCore plugin;

    public MobEventManager(SMPCore plugin) {
        this.plugin = plugin;
    }


    @EventHandler
    public void onEntityDeath(EntityDeathEvent event){
        if (event.getEntityType() != EntityType.ZOMBIE) return;
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null) return;
        String bossType = entity.getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "boss"), PersistentDataType.STRING, "none");
        ItemStack loot;
        switch (bossType){
            case "iron":
                loot = LootHelper.getNewIronBossLoot();
                break;
            case "diamond":
                loot = LootHelper.getNewDiamondBossLoot();
                break;
            case "netherite":
                loot = LootHelper.getNewNetheriteBossLoot();
                break;
            default: return;
        }
        killer.sendMessage("Du hast den Boss erfolgreich gekillt! Der Loot wurde dir ins Inventar gegeben.");
        killer.give(loot);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event){
        if (event.getEntityType() != EntityType.ZOMBIE) return;
        Entity entity = event.getEntity();
        String bossType = entity.getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "boss"), PersistentDataType.STRING, "none");
        if (bossType.equals("none")) return;
        DamageSource damageSource = event.getDamageSource();
        if (damageSource.getCausingEntity() == null) return;
        if (damageSource.getCausingEntity() instanceof Player) {
            entity.getPersistentDataContainer().set(new NamespacedKey(plugin, "lastDamage"), PersistentDataType.LONG, System.currentTimeMillis());
        } else {
            event.setCancelled(true);
        }
    }
}
