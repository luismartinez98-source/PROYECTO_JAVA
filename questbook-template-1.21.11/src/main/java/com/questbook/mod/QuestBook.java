
package com.questbook.mod;

import com.questbook.mod.event.QuestEvents;
import com.questbook.mod.quest.QuestManager;
import com.questbook.mod.quest.QuestRuleController;

import net.fabricmc.api.ModInitializer;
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

		// Register Minecraft events
		QuestEvents.register();

		LOGGER.info("QuestBook initialized successfully!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
