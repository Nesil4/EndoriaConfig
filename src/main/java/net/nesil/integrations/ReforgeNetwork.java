
package net.nesil.integrations;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import net.nesil.integrations.ReforgeTags.ItemCategory;
import net.nesil.integrations.ReforgeTags.ReforgeType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ReforgeNetwork {

    private static final String PROTOCOL = "3";

    public static final SimpleChannel CHANNEL =
            NetworkRegistry.newSimpleChannel(
                    new ResourceLocation("endoriaconfig", "reforge"),
                    () -> PROTOCOL,
                    PROTOCOL::equals,
                    PROTOCOL::equals
            );

    private static boolean registered = false;

    public static void register() {
        if (registered) {
            return;
        }

        CHANNEL.registerMessage(
                0,
                OpenChoicePacket.class,
                OpenChoicePacket::encode,
                OpenChoicePacket::decode,
                OpenChoicePacket::handle
        );

        CHANNEL.registerMessage(
                1,
                ChooseSkillPacket.class,
                ChooseSkillPacket::encode,
                ChooseSkillPacket::decode,
                ChooseSkillPacket::handle
        );

        CHANNEL.registerMessage(
                2,
                ApplyCurrencyPacket.class,
                ApplyCurrencyPacket::encode,
                ApplyCurrencyPacket::decode,
                ApplyCurrencyPacket::handle
        );

        CHANNEL.registerMessage(
                3,
                CurrencyFeedbackPacket.class,
                CurrencyFeedbackPacket::encode,
                CurrencyFeedbackPacket::decode,
                CurrencyFeedbackPacket::handle
        );

        registered = true;
    }

    // ==================================
    // SERVER -> CLIENT FEEDBACK
    // ==================================

    public static void sendCurrencyFeedback(
            ServerPlayer player,
            String title,
            String message,
            int color
    ) {
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new CurrencyFeedbackPacket(title, message, color)
        );
    }

    // ==================================
    // OPEN SKILL CHOICE
    // ==================================

    public static void openChoice(
            ServerPlayer player,
            int slot,
            int milestone,
            ItemCategory category,
            List<String> offers
    ) {
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new OpenChoicePacket(
                        slot,
                        milestone,
                        category,
                        offers
                )
        );
    }

    // ==================================
    // OPEN CHOICE PACKET
    // ==================================

    public static class OpenChoicePacket {

        public final int slot;
        public final int milestone;
        public final ItemCategory category;
        public final List<String> offers;

        public OpenChoicePacket(
                int slot,
                int milestone,
                ItemCategory category,
                List<String> offers
        ) {
            this.slot = slot;
            this.milestone = milestone;
            this.category = category;
            this.offers = List.copyOf(offers);
        }

        public static void encode(
                OpenChoicePacket msg,
                FriendlyByteBuf buf
        ) {
            buf.writeVarInt(msg.slot);
            buf.writeVarInt(msg.milestone);
            buf.writeEnum(msg.category);
            buf.writeVarInt(msg.offers.size());

            for (String offer : msg.offers) {
                buf.writeUtf(offer, 128);
            }
        }

        public static OpenChoicePacket decode(FriendlyByteBuf buf) {
            int slot = buf.readVarInt();
            int milestone = buf.readVarInt();
            ItemCategory category = buf.readEnum(ItemCategory.class);
            int count = buf.readVarInt();

            if (category == null) {
                throw new IllegalArgumentException(
                        "Invalid reforge item category"
                );
            }

            if (count < 1 || count > 3) {
                throw new IllegalArgumentException(
                        "Invalid offer count"
                );
            }

            List<String> offers = new ArrayList<>();

            for (int i = 0; i < count; i++) {
                offers.add(buf.readUtf(128));
            }

            return new OpenChoicePacket(
                    slot,
                    milestone,
                    category,
                    offers
            );
        }

        public static void handle(
                OpenChoicePacket msg,
                Supplier<NetworkEvent.Context> contextSupplier
        ) {
            NetworkEvent.Context context = contextSupplier.get();

            context.enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(
                            Dist.CLIENT,
                            () -> () ->
                                    net.nesil.integrations.client.ReforgeClient.open(
                                            msg.slot,
                                            msg.milestone,
                                            msg.category,
                                            msg.offers
                                    )
                    )
            );

            context.setPacketHandled(true);
        }
    }

    // ==================================
    // CHOOSE SKILL PACKET
    // ==================================

    public static class ChooseSkillPacket {

        public final int slot;
        public final int milestone;
        public final String skillToken;

        public ChooseSkillPacket(
                int slot,
                int milestone,
                String skillToken
        ) {
            this.slot = slot;
            this.milestone = milestone;
            this.skillToken = skillToken;
        }

        public static void encode(
                ChooseSkillPacket msg,
                FriendlyByteBuf buf
        ) {
            buf.writeVarInt(msg.slot);
            buf.writeVarInt(msg.milestone);
            buf.writeUtf(msg.skillToken, 128);
        }

        public static ChooseSkillPacket decode(FriendlyByteBuf buf) {
            return new ChooseSkillPacket(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readUtf(128)
            );
        }

        public static void handle(
                ChooseSkillPacket msg,
                Supplier<NetworkEvent.Context> contextSupplier
        ) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();

            context.enqueueWork(() -> {
                if (player == null || !validInventoryIndex(msg.slot)) {
                    return;
                }

                ItemStack stack =
                        player.getInventory().getItem(msg.slot);

                if (stack.isEmpty()
                        || !ReforgeTags.isReforgeable(stack)) {
                    return;
                }

                ItemCategory category =
                        ReforgeTags.getCategory(stack);

                if (category == null
                        || !ReforgeData.hasPendingChoice(stack)
                        || ReforgeData.getPendingMilestone(stack)
                        != msg.milestone
                        || ReforgeData.hasSkillAtMilestone(
                        stack,
                        msg.milestone
                )) {
                    return;
                }

                List<String> pendingOffers =
                        ReforgeData.getPendingOffers(stack);

                ReforgeSkillRegistry.SkillOffer offer =
                        ReforgeSkillRegistry.SkillOffer.fromToken(
                                msg.skillToken
                        );

                if (offer == null
                        || !pendingOffers.contains(offer.toToken())) {
                    return;
                }

                ReforgeType pool =
                        ReforgeTags.getSkillPool(msg.milestone);

                if (pool == null) {
                    return;
                }

                ReforgeSkillRegistry.SkillVariant skill =
                        ReforgeSkillRegistry.getVariant(
                                offer.id(),
                                offer.rarity(),
                                category,
                                pool
                        );

                if (skill == null) {
                    return;
                }

                ReforgeData.addSelectedSkill(
                        stack,
                        msg.milestone,
                        pool,
                        skill
                );

                ReforgeData.clearPendingChoice(stack);

                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();

                player.displayClientMessage(
                        Component.literal(
                                "Reforge: " + skill.name()
                                        + " [" + skill.rarity().name() + "]"
                        ).withStyle(ChatFormatting.GREEN),
                        true
                );
            });

            context.setPacketHandled(true);
        }
    }

    // ==================================
    // APPLY CURRENCY PACKET
    // ==================================

    public static class ApplyCurrencyPacket {

        public final int sourceInventoryIndex;
        public final int targetInventoryIndex;

        public ApplyCurrencyPacket(
                int sourceInventoryIndex,
                int targetInventoryIndex
        ) {
            this.sourceInventoryIndex = sourceInventoryIndex;
            this.targetInventoryIndex = targetInventoryIndex;
        }

        public static void encode(
                ApplyCurrencyPacket msg,
                FriendlyByteBuf buf
        ) {
            buf.writeVarInt(msg.sourceInventoryIndex);
            buf.writeVarInt(msg.targetInventoryIndex);
        }

        public static ApplyCurrencyPacket decode(FriendlyByteBuf buf) {
            return new ApplyCurrencyPacket(
                    buf.readVarInt(),
                    buf.readVarInt()
            );
        }

        public static void handle(
                ApplyCurrencyPacket msg,
                Supplier<NetworkEvent.Context> contextSupplier
        ) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer player = context.getSender();

            context.enqueueWork(() -> {
                if (player == null
                        || !validInventoryIndex(msg.sourceInventoryIndex)
                        || !validInventoryIndex(msg.targetInventoryIndex)
                        || msg.sourceInventoryIndex == msg.targetInventoryIndex) {
                    return;
                }

                ItemStack orb =
                        player.getInventory().getItem(
                                msg.sourceInventoryIndex
                        );

                ItemStack target =
                        player.getInventory().getItem(
                                msg.targetInventoryIndex
                        );

                if (orb.isEmpty() || target.isEmpty()) {
                    return;
                }

                if (!ReforgeTags.isReforgeable(target)
                        || target.getCount() != 1) {
                    sendCurrencyFeedback(
                            player,
                            "INVALID TARGET",
                            "This item cannot receive Reforge Currency.",
                            0xFFFF5555
                    );
                    return;
                }

                if (ReforgeData.hasPendingChoice(target)) {
                    sendCurrencyFeedback(
                            player,
                            "CURRENCY BLOCKED",
                            "Finish the pending skill selection first.",
                            0xFFFF5555
                    );
                    return;
                }

                if (orb.is(ReforgeTags.REFORGE_GUARANTEE_ORB)) {
                    applyGuaranteeOrb(
                            player,
                            msg.sourceInventoryIndex,
                            msg.targetInventoryIndex
                    );
                } else if (orb.is(ReforgeTags.GREATER_UPGRADE_ORB)) {
                    applyGreaterUpgradeOrb(
                            player,
                            msg.sourceInventoryIndex,
                            msg.targetInventoryIndex
                    );
                } else {
                    sendCurrencyFeedback(
                            player,
                            "INVALID CURRENCY",
                            "The selected item is not a supported Reforge Orb.",
                            0xFFFF5555
                    );
                }
            });

            context.setPacketHandled(true);
        }

        // ==================================
        // GUARANTEE ORB
        // ==================================

        private static void applyGuaranteeOrb(
                ServerPlayer player,
                int sourceIndex,
                int targetIndex
        ) {
            ItemStack target =
                    player.getInventory().getItem(targetIndex);

            if (ReforgeData.hasGuaranteedNextAttempt(target)) {
                sendCurrencyFeedback(
                        player,
                        "GUARANTEE ALREADY ACTIVE",
                        "This item already has a guaranteed Reforge attempt.",
                        0xFFFFAA33
                );
                return;
            }

            int cost =
                    ReforgeConfig.getOrbPotentialCost(
                            "reforge_guarantee"
                    );

            ItemStack modified = target.copy();

            ReforgeData.ensurePotentialInitialized(modified);

            if (!ReforgeData.spendPotentialPoints(modified, cost)) {
                sendPotentialError(player, modified, cost);
                return;
            }

            ReforgeData.setGuaranteedNextAttempt(modified, true);

            player.getInventory().setItem(targetIndex, modified);

            consumeOrb(player, sourceIndex);

            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();

            playOrbSound(player, "orb_success");

            int current = ReforgeData.getPotentialPoints(modified);
            int capacity = ReforgeData.getPotentialCapacity(modified);

            sendCurrencyFeedback(
                    player,
                    "GUARANTEE APPLIED",
                    "Next Reforge: 100%\n"
                            + cost + " Potential spent\n"
                            + "Potential left: " + current
                            + " / " + capacity,
                    0xFF55DD77
            );
        }

        // ==================================
        // GREATER UPGRADE ORB
        // ==================================

        private static void applyGreaterUpgradeOrb(
                ServerPlayer player,
                int sourceIndex,
                int targetIndex
        ) {
            ItemStack target =
                    player.getInventory().getItem(targetIndex);

            ItemCategory category =
                    ReforgeTags.getCategory(target);

            if (category == null) {
                return;
            }

            int level = ReforgeData.getLevel(target);

            int requiredLevel =
                    ReforgeConfig.getGreaterUpgradeMinimumLevel();

            if (level < requiredLevel) {
                sendCurrencyFeedback(
                        player,
                        "CURRENCY REQUIREMENT NOT MET",
                        "Greater Upgrade requires Reforge +"
                                + requiredLevel + ".",
                        0xFFFF5555
                );
                return;
            }

            List<ReforgeData.SelectedSkill> selected =
                    ReforgeData.getSelectedSkills(target);

            List<UpgradeCandidate> candidates =
                    new ArrayList<>();

            for (int i = 0; i < selected.size(); i++) {
                ReforgeData.SelectedSkill normal = selected.get(i);

                if (normal.pool() != ReforgeType.NORMAL) {
                    continue;
                }

                String greaterId =
                        ReforgeConfig.getGreaterUpgradeId(
                                category,
                                normal.id()
                        );

                if (greaterId == null || greaterId.isBlank()) {
                    continue;
                }

                ReforgeSkillRegistry.SkillVariant greater =
                        ReforgeSkillRegistry.getVariant(
                                greaterId,
                                normal.rarity(),
                                category,
                                ReforgeType.GREATER
                        );

                if (greater != null) {
                    candidates.add(
                            new UpgradeCandidate(i, greater)
                    );
                }
            }

            if (candidates.isEmpty()) {
                sendCurrencyFeedback(
                        player,
                        "NO UPGRADEABLE SKILLS",
                        "This item has no Normal skills with a configured Greater counterpart.",
                        0xFFFF5555
                );
                return;
            }

            int cost =
                    ReforgeConfig.getOrbPotentialCost(
                            "greater_upgrade"
                    );

            ItemStack modified = target.copy();

            ReforgeData.ensurePotentialInitialized(modified);

            if (!ReforgeData.spendPotentialPoints(modified, cost)) {
                sendPotentialError(player, modified, cost);
                return;
            }

            UpgradeCandidate candidate =
                    candidates.get(
                            player.getRandom().nextInt(
                                    candidates.size()
                            )
                    );

            ReforgeData.SelectedSkill oldSkill =
                    selected.get(candidate.index());

            int chance =
                    ReforgeConfig.getGreaterUpgradeChance();

            boolean success =
                    player.getRandom().nextInt(100) < chance;

            if (success) {
                ReforgeData.replaceSelectedSkill(
                        modified,
                        candidate.index(),
                        candidate.greaterSkill(),
                        ReforgeType.GREATER
                );
            } else {
                ReforgeData.removeSelectedSkill(
                        modified,
                        candidate.index()
                );
            }

            player.getInventory().setItem(targetIndex, modified);

            consumeOrb(player, sourceIndex);

            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();

            int potential =
                    ReforgeData.getPotentialPoints(modified);

            int capacity =
                    ReforgeData.getPotentialCapacity(modified);

            String potentialInfo =
                    cost + " Potential spent\n"
                            + "Potential left: " + potential
                            + " / " + capacity;

            if (success) {
                playOrbSound(player, "orb_success");

                sendCurrencyFeedback(
                        player,
                        "GREATER UPGRADE SUCCESS",
                        oldSkill.name() + " -> "
                                + candidate.greaterSkill().name()
                                + "\n" + potentialInfo,
                        0xFF55DD77
                );
            } else {
                playOrbSound(player, "orb_failure");

                sendCurrencyFeedback(
                        player,
                        "GREATER UPGRADE FAILED",
                        oldSkill.name()
                                + " was destroyed.\n"
                                + potentialInfo,
                        0xFFFF5555
                );
            }
        }

        private record UpgradeCandidate(
                int index,
                ReforgeSkillRegistry.SkillVariant greaterSkill
        ) {
        }

        // ==================================
        // CONSUME ORB
        // ==================================

        private static void consumeOrb(
                ServerPlayer player,
                int inventoryIndex
        ) {
            ItemStack orb =
                    player.getInventory().getItem(inventoryIndex);

            if (orb.isEmpty()) {
                return;
            }

            orb.shrink(1);

            if (orb.isEmpty()) {
                player.getInventory().setItem(
                        inventoryIndex,
                        ItemStack.EMPTY
                );
            }

            player.getInventory().setChanged();
        }

        // ==================================
        // POTENTIAL ERROR
        // ==================================

        private static void sendPotentialError(
                ServerPlayer player,
                ItemStack target,
                int cost
        ) {
            int current =
                    ReforgeData.getPotentialPoints(target);

            sendCurrencyFeedback(
                    player,
                    "NOT ENOUGH POTENTIAL",
                    "Required: " + cost
                            + "\nAvailable: " + current,
                    0xFFFF5555
            );
        }

        // ==================================
        // SOUND
        // ==================================

        private static void playOrbSound(
                ServerPlayer player,
                String soundName
        ) {
            String soundId =
                    ReforgeConfig.getSoundId(soundName);

            if (soundId == null || soundId.isBlank()) {
                return;
            }

            ResourceLocation location =
                    ResourceLocation.tryParse(soundId);

            if (location == null) {
                return;
            }

            SoundEvent sound =
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT
                            .getOptional(location)
                            .orElse(null);

            if (sound == null) {
                return;
            }

            player.level().playSound(
                    null,
                    player.blockPosition(),
                    sound,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F
            );
        }
    }

    // ==================================
    // CURRENCY FEEDBACK PACKET
    // ==================================

    public static class CurrencyFeedbackPacket {

        public final String title;
        public final String message;
        public final int color;

        public CurrencyFeedbackPacket(
                String title,
                String message,
                int color
        ) {
            this.title = title;
            this.message = message;
            this.color = color;
        }

        public static void encode(
                CurrencyFeedbackPacket msg,
                FriendlyByteBuf buf
        ) {
            buf.writeUtf(msg.title, 128);
            buf.writeUtf(msg.message, 512);
            buf.writeInt(msg.color);
        }

        public static CurrencyFeedbackPacket decode(
                FriendlyByteBuf buf
        ) {
            return new CurrencyFeedbackPacket(
                    buf.readUtf(128),
                    buf.readUtf(512),
                    buf.readInt()
            );
        }

        public static void handle(
                CurrencyFeedbackPacket msg,
                Supplier<NetworkEvent.Context> contextSupplier
        ) {
            NetworkEvent.Context context =
                    contextSupplier.get();

            context.enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(
                            Dist.CLIENT,
                            () -> () ->
                                    ReforgeOrbClientHandler.showFeedback(
                                            msg.title,
                                            msg.message,
                                            msg.color
                                    )
                    )
            );

            context.setPacketHandled(true);
        }
    }

    // ==================================
    // INVENTORY INDEX VALIDATION
    // ==================================

    private static boolean validInventoryIndex(int index) {
        return index >= 0 && index < 36;
    }

    private ReforgeNetwork() {
    }
}
