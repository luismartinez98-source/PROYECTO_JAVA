package com.questbook.mod;

import com.questbook.mod.event.QuestEvents;
import com.questbook.mod.quest.QuestManager;
import com.questbook.mod.quest.QuestRuleController;
import com.questbook.mod.quest.QuestStorage;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QuestBook implements ModInitializer {

	public static final String MOD_ID = "questbook";

	public static final Logger LOGGER =
			LoggerFactory.getLogger(MOD_ID);

	public static final QuestManager QUEST_MANAGER =
			new QuestManager();

	@Override
	public void onInitialize() {

		// Load quests from the rules folder
		QuestRuleController.loadRules(QUEST_MANAGER);

		// Restore the saved progress from the text file
		QuestStorage.load(QUEST_MANAGER);

		// From now on every progress change is persisted
		QUEST_MANAGER.setStorageReady(true);

		// Register Minecraft events
		QuestEvents.register();

		// Commands: /adventurer reset and /adventurer clear
		com.questbook.mod.command.AdventurerCommand.register();

		// Background thread that writes the mission report
		QuestStorage.startReportThread(QUEST_MANAGER);

		// Flush the progress when the world closes
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			QuestStorage.saveNow(QUEST_MANAGER);
			com.questbook.mod.socket.QuestSocketServer.stop();
		});

		// LAN socket bridge for the Adventurer's Book Studio
		ServerLifecycleEvents.SERVER_STARTED.register(
				com.questbook.mod.socket.QuestSocketServer::start
		);

		LOGGER.info("QuestBook initialized successfully!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
