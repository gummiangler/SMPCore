package io.github.gummiangler.smpcore.clan;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.gummiangler.smpcore.SMPCore;
import io.github.gummiangler.smpcore.database.ClanDatabaseManager;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class ClanCommand {

    private final ClanDatabaseManager clanManager;
    private final SMPCore plugin;

    public ClanCommand(ClanDatabaseManager clanManager, SMPCore plugin) {
        this.clanManager = clanManager;
        this.plugin = plugin;
    }

    public LiteralCommandNode<CommandSourceStack> clanCommand() {
        return Commands.literal("clan")
                .requires(sender -> sender.getSender().hasPermission("smp.clan"))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    if (!(sender instanceof Player player)) {
                                        sender.sendPlainMessage("Nur Spieler können diesen Befehl nutzen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    String clanName = ctx.getArgument("name", String.class);
                                    String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());

                                    ClanResult result = clanManager.createClan(
                                            worldKey,
                                            clanName,
                                            player.getUniqueId()
                                    );

                                    switch (result) {
                                        case SUCCESS -> player.sendMessage("§aClan §e" + clanName + " §awurde erfolgreich erstellt!");
                                        case CLAN_NAME_TAKEN -> player.sendMessage("§cEin Clan mit diesem Namen existiert bereits.");
                                        case NAME_LENGTH -> player.sendMessage("§cDein Clanname kann nicht länger als 5 Zeichen sein.");
                                        case PLAYER_ALREADY_IN_CLAN -> player.sendMessage("§cDu bist bereits in einem Clan!");
                                    }

                                    return Command.SINGLE_SUCCESS;

                                })))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", ArgumentTypes.player())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    if (!(sender instanceof Player player)) {
                                        sender.sendPlainMessage("§cNur Spieler können diesen Befehl nutzen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    final PlayerSelectorArgumentResolver targetResolver = ctx.getArgument("player", PlayerSelectorArgumentResolver.class);
                                    final Player target = targetResolver.resolve(ctx.getSource()).getFirst();
                                    UUID targetUUID = target.getUniqueId();

                                    String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
                                    Clan clan = clanManager.getClanOfPlayer(worldKey, player.getUniqueId());

                                    if (clan == null) {
                                        player.sendMessage("§cDu bist in keinem Clan.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    if (player.getUniqueId().equals(targetUUID)) {
                                        player.sendMessage("§cDu kannst dich nicht selbst einladen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    ClanResult result = clanManager.invitePlayerToClan(
                                            worldKey,
                                            clan.getName(),
                                            player.getUniqueId(),
                                            targetUUID
                                    );

                                    switch (result) {
                                        case SUCCESS -> {
                                            player.sendMessage("§aDu hast §e" + target.getName() + " §aerfolgreich eingeladen. Der Spieler hat 5 Minuten Zeit, die Einladung zu akzeptieren");
                                            target.sendMessage("§aDu wurdest in den Clan §e" + clan.getName() + " §aeingeladen. Du hast 5 Minuten Zeit, die Einladung mit §e/clan join " + clan.getName() + " §azu akzeptieren");
                                            Bukkit.getScheduler().runTaskLater(plugin, () -> clanManager.expireInviteFromClan(worldKey, clan.getName(), targetUUID), 6000L);
                                        }
                                        case PLAYER_NOT_LEADER -> player.sendMessage("§cNur der Clan-Leader kann Einladungen verschicken.");
                                        case PLAYER_ALREADY_MEMBER -> player.sendMessage("§cDieser Spieler ist bereits Mitglied deines Clans.");
                                        case PLAYER_ALREADY_INVITED -> player.sendMessage("§cDieser Spieler wurde bereits eingeladen.");
                                        case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                                    }

                                    return Command.SINGLE_SUCCESS;
                                }))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("player", ArgumentTypes.player())
                                        .executes(ctx -> {
                                            CommandSender sender = ctx.getSource().getSender();
                                            if (!(sender instanceof Player player)) {
                                                sender.sendMessage("§cNur Spieler können diesen Befehl nutzen.");
                                                return Command.SINGLE_SUCCESS;
                                            }

                                            final PlayerSelectorArgumentResolver targetResolver = ctx.getArgument("player", PlayerSelectorArgumentResolver.class);
                                            final Player target = targetResolver.resolve(ctx.getSource()).getFirst();

                                            String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
                                            Clan clan = clanManager.getClanOfPlayer(worldKey, player.getUniqueId());

                                            if (clan == null) {
                                                player.sendMessage("§cDu bist in keinem Clan.");
                                                return Command.SINGLE_SUCCESS;
                                            }

                                            if (player.getUniqueId().equals(target.getUniqueId())) {
                                                player.sendMessage("§cDu kannst dir nicht selber eine Einladung entziehen.");
                                                return Command.SINGLE_SUCCESS;
                                            }

                                            ClanResult result = clanManager.revokeInviteFromClan(
                                                    worldKey,
                                                    clan.getName(),
                                                    player.getUniqueId(),
                                                    target.getUniqueId()
                                            );

                                            switch (result) {
                                                case SUCCESS -> {
                                                    player.sendMessage("§aDie Einladung für §e" + target.getName() + " §awurde zurückgezogen.");
                                                    target.sendMessage("§cDeine Einladung für den Clan §e" + clan.getName() + " §cwurde zurückgezogen.");
                                                }
                                                case PLAYER_NOT_LEADER -> player.sendMessage("§cNur der Clan-Leader kann Einladungen zurückziehen.");
                                                case PLAYER_NOT_INVITED -> player.sendMessage("§cDieser Spieler hat keine Einladung erhalten.");
                                                case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                                            }

                                            return Command.SINGLE_SUCCESS;
                                        })))

                )
                .then(Commands.literal("join")
                        .then(Commands.argument("clan", StringArgumentType.word())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    if (!(sender instanceof Player player)) {
                                        sender.sendPlainMessage("§cNur Spieler können diesen Befehl nutzen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    String clanName = ctx.getArgument("clan", String.class);
                                    String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());

                                    ClanResult result = clanManager.joinClan(
                                            worldKey,
                                            clanName,
                                            player.getUniqueId()
                                    );

                                    switch (result) {
                                        case SUCCESS -> {
                                            player.sendMessage("§aDu bist dem Clan §e" + clanName + " §abeigetreten!");
                                            List<Player> otherMembers = clanManager.getOnlineMembersByClanName(worldKey, clanName);
                                            otherMembers.remove(player);
                                            for (Player member : otherMembers) {
                                                member.sendMessage("§e" + player.getName() + " §aist deinem Clan beigetreten.");
                                            }
                                        }
                                        case PLAYER_ALREADY_IN_CLAN -> player.sendMessage("§cDu bist bereits in einem Clan.");
                                        case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                                        case PLAYER_NOT_INVITED -> player.sendMessage("§cDu wurdest nicht zu diesem Clan eingeladen.");
                                    }

                                    return Command.SINGLE_SUCCESS;
                                })))

                .then(Commands.literal("leave")
                        .executes(ctx -> {
                            CommandSender sender = ctx.getSource().getSender();
                            if (!(sender instanceof Player player)) {
                                sender.sendPlainMessage("§cNur Spieler können diesen Befehl nutzen.");
                                return Command.SINGLE_SUCCESS;
                            }

                            String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
                            Clan clan = clanManager.getClanOfPlayer(worldKey, player.getUniqueId());

                            if (clan == null) {
                                player.sendMessage("§cDu bist in keinem Clan.");
                                return Command.SINGLE_SUCCESS;
                            }

                            ClanResult result = clanManager.leaveClan(
                                    worldKey,
                                    clan.getName(),
                                    player.getUniqueId()
                            );

                            switch (result) {
                                case SUCCESS -> {
                                    player.sendMessage("§aDu hast den Clan §e" + clan.getName() + " §averlassen.");
                                    List<Player> members = clanManager.getOnlineMembersByClanName(worldKey, clan.getName());
                                    for (Player member : members) {
                                        member.sendMessage("§e" + player.getName() + " §chat deinem Clan verlassen.");
                                    }
                                }
                                case CLAN_DISBANDED -> player.sendMessage("§cDer Clan §e" + clan.getName() + " §cwurde aufgelöst.");
                                case PLAYER_NOT_IN_CLAN -> player.sendMessage("§cDu bist nicht in diesem Clan.");
                                case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                            }

                            return Command.SINGLE_SUCCESS;
                        }))

                .then(Commands.literal("leader")
                        .then(Commands.argument("player", ArgumentTypes.player())
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    if (!(sender instanceof Player player)) {
                                        sender.sendPlainMessage("§cNur Spieler können diesen Befehl nutzen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    final PlayerSelectorArgumentResolver targetResolver = ctx.getArgument("player", PlayerSelectorArgumentResolver.class);
                                    final Player target = targetResolver.resolve(ctx.getSource()).getFirst();

                                    String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
                                    Clan clan = clanManager.getClanOfPlayer(worldKey, player.getUniqueId());

                                    if (clan == null) {
                                        player.sendMessage("§cDu bist in keinem Clan.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    if (player.getUniqueId().equals(target.getUniqueId())) {
                                        player.sendMessage("§cDu kannst dich nicht selbst zum Leader machen.");
                                        return Command.SINGLE_SUCCESS;
                                    }

                                    ClanResult result = clanManager.transferClanLeader(
                                            worldKey,
                                            clan.getName(),
                                            player.getUniqueId(),
                                            target.getUniqueId()
                                    );

                                    switch (result) {
                                        case SUCCESS -> {
                                            player.sendMessage("§aDu hast die Clanführung an §e" + target.getName() + " §aübertragen.");
                                            target.sendMessage("§aDu bist nun der Anführer deines Clans!");
                                            List<Player> otherMembers = clanManager.getOnlineMembersByClanName(worldKey, clan.getName());
                                            otherMembers.remove(target);
                                            otherMembers.remove(player);
                                            for (Player member : otherMembers) {
                                                member.sendMessage("§e" + target.getName() + " §aist nun der neue Leader des Clans.");
                                            }
                                        }
                                        case PLAYER_NOT_IN_CLAN -> player.sendMessage("§cDu bist in keinem Clan");
                                        case PLAYER_NOT_LEADER -> player.sendMessage("§cNur der Clan-Leader kann die Führung übertragen.");
                                        case TARGET_NOT_IN_CLAN -> player.sendMessage("§cDer Spieler ist kein Mitglied deines Clans.");
                                        case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                                    }

                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("disband")
                        .executes(ctx -> {
                            CommandSender sender = ctx.getSource().getSender();
                            if (!(sender instanceof Player player)) {
                                sender.sendMessage("§cNur Spieler können diesen Befehl benutzen.");
                                return Command.SINGLE_SUCCESS;
                            }

                            String worldKey = WorldUtils.getBaseWorldName(player.getWorld().getName());
                            Clan clan = clanManager.getClanOfPlayer(worldKey, player.getUniqueId());

                            if (clan == null) {
                                player.sendMessage("§cDu bist in keinem Clan.");
                                return Command.SINGLE_SUCCESS;
                            }
                            List<Player> members = clanManager.getOnlineMembersByClanName(worldKey, clan.getName());
                            ClanResult result = clanManager.disbandClan(worldKey, clan.getName(), player.getUniqueId());

                            switch (result) {
                                case SUCCESS -> {
                                    for (Player member : members) {
                                        member.sendMessage("§cDein Clan wurde aufgelöst.");
                                    }
                                }
                                case CLAN_NOT_FOUND -> player.sendMessage("§cClan nicht gefunden.");
                                case PLAYER_NOT_LEADER -> player.sendMessage("§cNur der Clan-Leader kann den Clan auflösen.");
                            }

                            return Command.SINGLE_SUCCESS;
                        }))


                .build();
    }
}