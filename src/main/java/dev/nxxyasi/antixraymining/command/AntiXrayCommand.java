package dev.nxxyasi.antixraymining.command;

import dev.nxxyasi.antixraymining.config.ConfigManager;
import dev.nxxyasi.antixraymining.service.OreRevealService;
import dev.nxxyasi.antixraymining.service.OreRevealTask;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Main command handler for /antixray using Brigadier API.
 *
 * @author nxxyasi
 */
@SuppressWarnings("UnstableApiUsage")
public final class AntiXrayCommand implements BasicCommand {

    private static final String PERMISSION_ADMIN = "antixraymining.admin";

    private final ConfigManager config;
    private final OreRevealService oreService;
    private final OreRevealTask revealTask;

    /**
     * Creates a new AntiXrayCommand.
     *
     * @param config     The configuration manager
     * @param oreService The ore reveal service
     * @param revealTask The reveal task
     */
    public AntiXrayCommand(
            @NotNull ConfigManager config,
            @NotNull OreRevealService oreService,
            @NotNull OreRevealTask revealTask
    ) {
        this.config = config;
        this.oreService = oreService;
        this.revealTask = revealTask;
    }

    /**
     * Registers the command with the server using lifecycle events.
     *
     * @param plugin The plugin instance
     */
    public void register(@NotNull Plugin plugin) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();
            commands.register("antixray", "AntiXrayMining admin commands", this);
        });
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!sender.hasPermission(PERMISSION_ADMIN)) {
            sender.sendMessage(config.getNoPermissionMessage());
            return;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "status" -> handleStatus(sender);
            default -> sendHelp(sender);
        }
    }

    @Override
    @NotNull
    public Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (!stack.getSender().hasPermission(PERMISSION_ADMIN)) {
            return List.of();
        }

        if (args.length <= 1) {
            String input = args.length == 0 ? "" : args[0].toLowerCase();
            return List.of("reload", "status").stream()
                    .filter(cmd -> cmd.startsWith(input))
                    .toList();
        }

        return List.of();
    }

    private void handleReload(@NotNull CommandSender sender) {
        config.reload();
        revealTask.restart();
        sender.sendMessage(config.getReloadMessage());
    }

    private void handleStatus(@NotNull CommandSender sender) {
        var status = Component.text()
                .append(Component.text("=== AntiXrayMining Status ===", NamedTextColor.GOLD))
                .appendNewline()
                .append(Component.text("Tracked Ores: ", NamedTextColor.YELLOW))
                .append(Component.text(String.valueOf(oreService.getTrackedOreCount()), NamedTextColor.WHITE))
                .appendNewline()
                .append(Component.text("Player Caches: ", NamedTextColor.YELLOW))
                .append(Component.text(String.valueOf(oreService.getPlayerCacheCount()), NamedTextColor.WHITE))
                .appendNewline()
                .append(Component.text("Reveal Distance: ", NamedTextColor.YELLOW))
                .append(Component.text(config.getRevealDistance() + " blocks", NamedTextColor.WHITE))
                .appendNewline()
                .append(Component.text("Check Interval: ", NamedTextColor.YELLOW))
                .append(Component.text(config.getCheckInterval() + " ticks", NamedTextColor.WHITE))
                .appendNewline()
                .append(Component.text("Task Running: ", NamedTextColor.YELLOW))
                .append(Component.text(revealTask.isRunning() ? "Yes" : "No",
                        revealTask.isRunning() ? NamedTextColor.GREEN : NamedTextColor.RED))
                .appendNewline()
                .append(Component.text("Debug Mode: ", NamedTextColor.YELLOW))
                .append(Component.text(config.isDebug() ? "Enabled" : "Disabled",
                        config.isDebug() ? NamedTextColor.GREEN : NamedTextColor.GRAY))
                .build();

        sender.sendMessage(status);
    }

    private void sendHelp(@NotNull CommandSender sender) {
        var help = Component.text()
                .append(Component.text("=== AntiXrayMining Commands ===", NamedTextColor.GOLD))
                .appendNewline()
                .append(Component.text("/antixray reload", NamedTextColor.YELLOW))
                .append(Component.text(" - Reload configuration", NamedTextColor.GRAY))
                .appendNewline()
                .append(Component.text("/antixray status", NamedTextColor.YELLOW))
                .append(Component.text(" - Show plugin status", NamedTextColor.GRAY))
                .build();

        sender.sendMessage(help);
    }
}
