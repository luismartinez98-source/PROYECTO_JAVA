package com.questbook.mod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.questbook.mod.QuestBook;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.lwjgl.glfw.GLFW;

public class QuestBookClient implements ClientModInitializer {

	private static boolean BEAM_WAS_DOWN = false;

	/** Category shown in the controls menu. */
	public static final KeyMapping.Category CATEGORY =
			KeyMapping.Category.register(
					Identifier.fromNamespaceAndPath("questbook", "main")
			);

	public static final KeyMapping OPEN_BOOK = KeyBindingHelper.registerKeyBinding(
			new KeyMapping(
					"key.questbook.open_book",
					InputConstants.Type.KEYSYM,
					GLFW.GLFW_KEY_K,
					CATEGORY
			)
	);

	public static final KeyMapping PROJECT_RAY = KeyBindingHelper.registerKeyBinding(
			new KeyMapping(
					"key.questbook.project",
					InputConstants.Type.KEYSYM,
					GLFW.GLFW_KEY_X,
					CATEGORY
			)
	);

	@Override
	public void onInitializeClient() {

		LaserBeamRenderer.register();

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
				onScreenInit(screen)
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {

			while (OPEN_BOOK.consumeClick()) {
				if (client.player != null) {
					LaserClient.stopSilently(client);
					client.setScreen(new QuestBookScreen());
				}
			}

			// X works while held down. The edge detection avoids the key repeat
			// that toggled the beam dozens of times per second.
			boolean beamPressed = PROJECT_RAY.isDown();

			if (beamPressed != BEAM_WAS_DOWN) {
				BEAM_WAS_DOWN = beamPressed;

				if (beamPressed) {
					if (client.player != null && client.level != null && client.screen == null) {
						LaserClient.setFiring(client, true);
					}
				} else {
					LaserClient.setFiring(client, false);
				}
			}

			if (LaserClient.isFiring()
					&& (client.screen != null || client.player == null || client.level == null)) {
				LaserClient.setFiring(client, false);
			}

			// Cyclops style stance while the beam is active.
			if (LaserClient.isFiring() && client.player != null) {
				client.player.setShiftKeyDown(true);
				client.player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
			}

			if (client.player != null && client.level != null) {
				for (var notification : QuestBook.QUEST_MANAGER.drainNotifications()) {
					QuestToast.show(notification);
				}
			}
		});

		HudRenderCallback.EVENT.register((graphics, tickDelta) ->
				QuestToast.render(graphics)
		);
	}

	// ------------------------------------------------------------------
	// Inventory button
	// ------------------------------------------------------------------

	private static void onScreenInit(Screen screen) {
		if (!(screen instanceof InventoryScreen)) {
			return;
		}

		// The vanilla inventory is 176 x 166 and is centred on screen.
		int guiLeft = (screen.width - 176) / 2;
		int guiTop = (screen.height - 166) / 2;

		Button button = Button.builder(
						Component.literal("Libro"),
						pressed -> {
							LaserClient.stopSilently(Minecraft.getInstance());
							Minecraft.getInstance().setScreen(new QuestBookScreen());
						}
				)
				.bounds(guiLeft + 176 + 6, guiTop + 60, 58, 20)
				.build();

		Screens.getButtons(screen).add(button);
	}
}
