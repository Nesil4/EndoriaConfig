
package net.nesil.integrations.client;

import net.minecraft.client.Minecraft;

import java.util.List;

public class ReforgeClient {

    public static void open(
            int inventorySlot,
            int milestone,
            net.nesil.integrations.ReforgeTags.ItemCategory category,
            List<String> offers
    ) {

        Minecraft.getInstance().setScreen(
                new ReforgeChoiceScreen(
                        inventorySlot,
                        milestone,
                        category,
                        offers
                )
        );
    }

    private ReforgeClient() {
    }
}
