package yuboobo.accessories.api.type;

import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.extensions.ICurioSlotExtension;

/**
 * Representation of an accessory slot in menus and user interfaces.
 */
public interface ICurioSlot {

	default String getId() {
		return this.getSlotContext().identifier();
	}

	ICurioSlotExtension getSlotExtension();

	SlotContext getSlotContext();
}
