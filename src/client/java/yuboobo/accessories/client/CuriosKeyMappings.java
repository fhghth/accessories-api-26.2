package yuboobo.accessories.client;

import net.minecraft.client.KeyMapping;

import org.lwjgl.glfw.GLFW;

import yuboobo.accessories.api.AccessoriesResources;

public class CuriosKeyMappings {

	public static final KeyMapping.Category CURIOS_KEY_CATEGORY = new KeyMapping.Category(
		AccessoriesResources.resource("key.curios.category"));

	public static final KeyMapping OPEN_CURIOS_INVENTORY =
		new KeyMapping("key.curios.open.desc", GLFW.GLFW_KEY_G, CURIOS_KEY_CATEGORY);
}
