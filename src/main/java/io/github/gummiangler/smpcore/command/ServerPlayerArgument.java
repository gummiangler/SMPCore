package io.github.gummiangler.smpcore.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

@NullMarked
public class ServerPlayerArgument implements CustomArgumentType<String, String> {

    private static final SimpleCommandExceptionType ERROR_BAD_SOURCE = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("The source needs to be a CommandSourceStack!"))
    );

    private static final SimpleCommandExceptionType ERROR_SELF_TARGETING = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("Du kannst dich nicht selbst als Spieler angeben."))
    );

    private static final SimpleCommandExceptionType EXECUTOR_NOT_PLAYER = new SimpleCommandExceptionType(
            MessageComponentSerializer.message().serialize(Component.text("Nur ein Spieler kann diesen Command ausführen!"))
    );

    @Override
    public String parse(StringReader reader) {
        throw new UnsupportedOperationException("This should never be called directly");
    }

    @Override
    public <S> String parse(StringReader reader, S source) throws CommandSyntaxException {
        if (!(source instanceof CommandSourceStack stack)) {
            throw ERROR_BAD_SOURCE.create();
        }

        if (!(stack.getExecutor() instanceof Player executor)) {
            throw EXECUTOR_NOT_PLAYER.create();
        }

        String inputName = getNativeType().parse(reader, source);
        String executorName = executor.getName();
        if (executorName.equalsIgnoreCase(inputName)) {
            throw ERROR_SELF_TARGETING.create();
        }

        return inputName;
    }

    public ArgumentType<String> getNativeType() {
        return StringArgumentType.string();
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> ctx, SuggestionsBuilder builder) {
        if (!(ctx.getSource() instanceof CommandSourceStack stack)) {
            return builder.buildFuture();
        }
        if (!(stack.getExecutor() instanceof Player executor)) {
            return builder.buildFuture();
        }
        Bukkit.getOnlinePlayers()
                .stream()
                .filter(player -> !player.getName().equalsIgnoreCase(executor.getName()))
                .filter(player -> player.getName().toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                .forEach(player -> builder.suggest(player.getName()));

        return builder.buildFuture();
    }
}
