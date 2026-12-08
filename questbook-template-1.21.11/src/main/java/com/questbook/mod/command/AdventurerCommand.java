package com.questbook.mod.command;

import com.questbook.mod.QuestBook;
import com.questbook.mod.event.UpgradeApplier;
import com.questbook.mod.quest.QuestRuleController;
import com.questbook.mod.quest.QuestStorage;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.context.CommandContext;

/**
 * Player commands of the mod: {@code /adventurer reset} restarts every quest
 * from zero, keeping all the quest definitions in place.
 */
public final class AdventurerCommand {

    private AdventurerCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("adventurer")
                                .then(Commands.literal("reset")
                                        .executes(AdventurerCommand::reset))
                                .then(Commands.literal("reiniciar")
                                        .executes(AdventurerCommand::reset))
                                .then(Commands.literal("reload")
                                        .executes(AdventurerCommand::reload))
                                .then(Commands.literal("recargar")
                                        .executes(AdventurerCommand::reload))
                )
        );
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        // Safety net: if the quests were ever removed, load them back first.
        if (QuestBook.QUEST_MANAGER.getAllQuests().isEmpty()) {
            QuestRuleController.loadRules(QuestBook.QUEST_MANAGER);
        }

        QuestBook.QUEST_MANAGER.resetAllProgress();

        QuestStorage.saveNow(QuestBook.QUEST_MANAGER);
        refreshPlayers(context.getSource());

        context.getSource().sendSuccess(
                () -> Component.literal(
                        "The adventurer's book - misiones reiniciadas desde cero."
                ),
                true
        );

        return 1;
    }

    /**
     * Reloads the quest definitions from disk (config/reglas or the jar) and
     * resets the progress of the new list.
     */
    private static int reload(CommandContext<CommandSourceStack> context) {
        QuestBook.QUEST_MANAGER.clearAll();
        QuestRuleController.loadRules(QuestBook.QUEST_MANAGER);

        QuestStorage.saveNow(QuestBook.QUEST_MANAGER);
        refreshPlayers(context.getSource());

        int total = QuestBook.QUEST_MANAGER.getAllQuests().size();

        context.getSource().sendSuccess(
                () -> Component.literal(
                        "The adventurer's book - " + total + " misiones recargadas."
                ),
                true
        );

        return total;
    }

    /**
     * Re-applies (or removes) the attribute modifiers after the state changed.
     */
    private static void refreshPlayers(CommandSourceStack source) {
        if (source.getServer() == null) {
            return;
        }

        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            UpgradeApplier.forget(player);
            UpgradeApplier.applyAll(player, QuestBook.QUEST_MANAGER);
        }
    }
}
