package io.github.gummiangler.smpcore.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.gummiangler.smpcore.utils.WorldUtils;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@NullMarked
public class SameWorldPlayerArgument implements CustomArgumentType<Player, PlayerSelectorArgumentResolver> {

    private static final SimpleCommandExceptionType ERROR_BAD_SOURCE = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("The source needs to be a CommandSourceStack!"))
    );

    private static final SimpleCommandExceptionType ERROR_SELF_TARGETING = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("Du kannst dich nicht selbst als Spieler angeben."))
    );

    private static final SimpleCommandExceptionType EXECUTOR_NOT_PLAYER = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("Nur ein Spieler kann diesen Command ausführen!"))
    );

    private static final DynamicCommandExceptionType ERROR_NOT_IN_SAME_WORLD = new DynamicCommandExceptionType(name ->
            MessageComponentSerializer.message().serialize(Component.text(name + " ist nicht auf diesem SMP!"))
    );

    @Override
    public Player parse(StringReader reader) {
        throw new UnsupportedOperationException("This should never be called directly");
    }

    @Override
    public <S> Player parse(StringReader reader, S source) throws CommandSyntaxException {
        if (!(source instanceof CommandSourceStack stack)) {
            throw ERROR_BAD_SOURCE.create();
        }

        if (!(stack.getExecutor() instanceof Player executor)) {
            throw EXECUTOR_NOT_PLAYER.create();
        }

        Player selectedPlayer = getNativeType().parse(reader).resolve(stack).getFirst();

        if (selectedPlayer.getUniqueId().equals(executor.getUniqueId())) {
            throw ERROR_SELF_TARGETING.create();
        }

        if (!WorldUtils.getBaseWorldName(selectedPlayer.getWorld().getName()).equals(WorldUtils.getBaseWorldName(executor.getWorld().getName()))) {
            throw ERROR_NOT_IN_SAME_WORLD.create(selectedPlayer.getName());
        }

        return selectedPlayer;
    }

    @Override
    public ArgumentType<PlayerSelectorArgumentResolver> getNativeType() {
        return ArgumentTypes.player();
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> ctx, SuggestionsBuilder builder) {
        if (!(ctx.getSource() instanceof CommandSourceStack stack)) {
            return builder.buildFuture();
        }
        if (!(stack.getExecutor() instanceof Player executor)) {
            return builder.buildFuture();
        }

        String currentWorldKey = WorldUtils.getBaseWorldName(executor.getWorld().getName());

        Bukkit.getOnlinePlayers().stream()
                .filter(p -> WorldUtils.getBaseWorldName(p.getWorld().getName()).equals(currentWorldKey))
                .filter(p -> !p.getUniqueId().equals(executor.getUniqueId()))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                .forEach(builder::suggest);

        return builder.buildFuture();
    }
}
