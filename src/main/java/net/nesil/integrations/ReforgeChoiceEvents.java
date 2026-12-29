
package net.nesil.integrations;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class ReforgeChoiceEvents {

    @SubscribeEvent
    public static void onRightClickItem(
            PlayerInteractEvent.RightClickItem event
    ) {
        handlePendingChoice(event);
    }

    @SubscribeEvent
    public static void onRightClickBlock(
            PlayerInteractEvent.RightClickBlock event
    ) {
        handlePendingChoice(event);
    }

    @SubscribeEvent
    public static void onRightClickEntity(
            PlayerInteractEvent.EntityInteract event
    ) {
        handlePendingChoice(event);
    }

    @SubscribeEvent
    public static void onRightClickEntitySpecific(
            PlayerInteractEvent.EntityInteractSpecific event
    ) {
        handlePendingChoice(event);
    }

    private static void handlePendingChoice(
            PlayerInteractEvent event
    ) {

        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        ItemStack stack = event.getItemStack();

        if (!isPendingReforgeItem(stack)) {
            return;
        }

        List<String> offers =
                ReforgeData.getPendingOffers(stack);

        if (offers.isEmpty() || offers.size() > 3) {
            return;
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);

        if (event.getLevel().isClientSide()) {
            return;
        }

        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack held = player.getMainHandItem();

        if (!isPendingReforgeItem(held)) {
            return;
        }

        List<String> serverOffers =
                ReforgeData.getPendingOffers(held);

        if (serverOffers.isEmpty() || serverOffers.size() > 3) {
            return;
        }

        ReforgeTags.ItemCategory category =
                ReforgeTags.getCategory(held);

        if (category == null) {
            return;
        }

        int milestone =
                ReforgeData.getPendingMilestone(held);

        int slot = player.getInventory().selected;

        ReforgeNetwork.openChoice(
                player,
                slot,
                milestone,
                category,
                serverOffers
        );
    }

    private static boolean isPendingReforgeItem(ItemStack stack) {
        return !stack.isEmpty()
                && ReforgeTags.isReforgeable(stack)
                && ReforgeData.hasPendingChoice(stack);
    }

    private ReforgeChoiceEvents() {
    }
}
