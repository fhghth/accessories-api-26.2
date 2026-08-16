package yuboobo.accessories.api;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;

import yuboobo.accessories.api.AccessoriesConstants;

public class AccessoriesResources {

	public static final String MOD_ID = AccessoriesConstants.MOD_ID;
	public static final String MOD_NAME = "Accessories API";
	public static final Logger LOG = AccessoriesConstants.LOGGER;

	public static Identifier resource(String path) {
		return AccessoriesConstants.id(path);
	}
}
