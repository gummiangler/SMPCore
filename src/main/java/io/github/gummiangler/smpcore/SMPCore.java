package io.github.gummiangler.smpcore;

import com.zaxxer.hikari.HikariDataSource;
import io.github.gummiangler.smpcore.bounty.BountyManager;
import io.github.gummiangler.smpcore.bounty.BountyService;
import io.github.gummiangler.smpcore.clan.ClanCommand;
import io.github.gummiangler.smpcore.database.BountyDatabaseManager;
import io.github.gummiangler.smpcore.database.DatabaseManager;
import io.github.gummiangler.smpcore.database.HomeDatabaseManager;
import io.github.gummiangler.smpcore.database.StatsDatabaseManager;
import io.github.gummiangler.smpcore.essentials.EssentialsAfkHandler;
import io.github.gummiangler.smpcore.essentials.EssentialsTpaHandler;
import io.github.gummiangler.smpcore.listener.TeleportPluginMessageListener;
import io.github.gummiangler.smpcore.mobevents.MobEventDebugCommand;
import io.github.gummiangler.smpcore.mobevents.MobEventManager;
import io.github.gummiangler.smpcore.mobevents.MobSpawner;
import io.github.gummiangler.smpcore.mobevents.SpawnLocationFinder;
import io.github.gummiangler.smpcore.placeholder.BountyExpansion;
import io.github.gummiangler.smpcore.placeholder.ClanExpansion;
import io.github.gummiangler.smpcore.clan.ClanManager;
import io.github.gummiangler.smpcore.command.BountyCommand;
import io.github.gummiangler.smpcore.command.PayCommand;
import io.github.gummiangler.smpcore.economy.VaultManager;
import io.github.gummiangler.smpcore.home.HomeCommand;
import io.github.gummiangler.smpcore.placeholder.CombatStatsExpansion;
import io.github.gummiangler.smpcore.stats.CombatStatsManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitScheduler;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.bukkit.Bukkit.getPluginManager;

public final class SMPCore extends JavaPlugin implements Listener {
    private static SMPCore instance;
    private ClanManager clanManager;
    private VaultManager vaultManager;
    private BountyManager bountyManager;
    private BountyService bountyService;
    private CombatStatsManager combatStatsManager;
    private HomeDatabaseManager homeDatabaseManager;
    private StatsDatabaseManager statsDatabaseManager;
    private BountyDatabaseManager bountyDatabaseManager;
    private static Economy econ = null;
    private DatabaseManager databaseManager;
    private final Map<UUID, String> playerNames = new ConcurrentHashMap<>();


    @Override
    public void onEnable() {
        instance = this;

        //Vault überprüfen
        if (!setupEconomy() ) {
            getLogger().severe("[SMPCore] - Disabled due to no Vault dependency found!");
            getPluginManager().disablePlugin(instance);
            return;
        }

        //Database einrichten
        DatabaseManager dbManager = new DatabaseManager();
        dbManager.setupDatabase();
        HikariDataSource dataSource = dbManager.getDataSource();

        vaultManager = new VaultManager(econ);
        clanManager = new ClanManager(instance);
        bountyManager = new BountyManager();
        bountyService = new BountyService(bountyManager, vaultManager);
        combatStatsManager = new CombatStatsManager();
        homeDatabaseManager = new HomeDatabaseManager(instance, dataSource);
        statsDatabaseManager = new StatsDatabaseManager();
        bountyDatabaseManager = new BountyDatabaseManager(bountyManager);

        databaseManager.setupDatabase();

        clanManager.loadAll();
        databaseManager.loadAll();

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            commands.registrar().register(new HomeCommand(homeDatabaseManager).teleportHomeCommand(), "Command to teleport home");
            commands.registrar().register(new HomeCommand(homeDatabaseManager).setHomeCommand(), "Command to set your home");
            commands.registrar().register(new ClanCommand(clanManager, instance).clanCommand(), "Clan Commands");
            commands.registrar().register(new PayCommand(vaultManager).payCommand(), "Command to pay money to other players");
            commands.registrar().register(new BountyCommand(bountyService, instance).bountyCommand(), "Bounty Commands");
            commands.registrar().register(new MobEventDebugCommand(instance).debugMobSpawnCommand(), "Debug Mob Spawn Commands");
        });

        if (getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ClanExpansion(clanManager).register();
            new BountyExpansion(bountyService).register();
            new CombatStatsExpansion().register();
        }

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(new EssentialsTpaHandler(instance), instance);
        pluginManager.registerEvents(new MobEventManager(instance), instance);
        pluginManager.registerEvents(new EssentialsAfkHandler(), instance);
        pluginManager.registerEvents(combatStatsManager, instance);
        pluginManager.registerEvents(instance, instance);

        getServer().getMessenger().registerIncomingPluginChannel(this, "proxycommandmanager:teleport", new TeleportPluginMessageListener(instance));


        BukkitScheduler scheduler = Bukkit.getScheduler();
        scheduler.runTaskTimer(instance, () -> {
            clanManager.saveAllAsync();
            databaseManager.executeDatabaseSave();
        }, 6000L, 6000L);

        //Mob Events-Spawning
        scheduler.runTaskTimer(instance, () -> Bukkit.getOnlinePlayers().forEach(player -> {
                    String worldName = player.getWorld().getName();
                    if (!worldName.contains("nether") && !worldName.contains("end")) {
                        Location location = new SpawnLocationFinder().getSpawnLocation(player.getLocation());
                        new MobSpawner(instance).spawnMobWave(location);
                        player.sendMessage("§cEVENT! §aEine Mob-Army ist gespawnt, sei schnell, durch das Killen des zeitlich limitierten Bosses kannst du seltenen Loot bekommen. Schau bei folgenden Koordinaten: §ex=" + location.getX() + ", y=" + location.getY() + ", z=" + location.getZ());
                    }
                }
        ), 144000L, 144000L);


    }

    @Override
    public void onDisable() {
        clanManager.saveAllSync();
        databaseManager.executeDatabaseSave();
        databaseManager.closeConnection();
    }

    public static SMPCore getInstance() {return instance;}

    public ClanManager getClanManager() {return clanManager;}

    public VaultManager getVaultManager() {return vaultManager;}

    public CombatStatsManager getCombatStatsManager() {return combatStatsManager;}


    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        econ = rsp.getProvider();
        return true;
    }

    public static Economy getEconomy() {
        return econ;
    }

    public Map<UUID, String> getPlayerNames() {
        return playerNames;
    }

    public Optional<UUID> getUUID(String playerName) {
        return playerNames.entrySet().stream()
                .filter(e -> e.getValue().equalsIgnoreCase(playerName))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    public boolean playerExist(String playerName) {
        return getUUID(playerName).isPresent();
    }

}
