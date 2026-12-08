
package com.questbook.mod;

import com.questbook.mod.event.QuestEvents;
import com.questbook.mod.quest.ObjectiveType;
import com.questbook.mod.quest.Quest;
import com.questbook.mod.quest.QuestManager;
import com.questbook.mod.quest.QuestObjective;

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

		// Create our first test quest
		Quest woodQuest = new Quest(
				"first_steps",
				"First Steps",
				"Break 5 oak logs."
		);

		woodQuest.addObjective(
				new QuestObjective(
						ObjectiveType.BREAK_BLOCK,
						"minecraft:oak_log",
						"Break 5 oak logs",
						5
				)
		);

		// Register and activate the quest
		QUEST_MANAGER.registerQuest(woodQuest);
		QUEST_MANAGER.activateQuest("first_steps");

		// Register Minecraft events
		QuestEvents.register();

		LOGGER.info("QuestBook initialized successfully!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
