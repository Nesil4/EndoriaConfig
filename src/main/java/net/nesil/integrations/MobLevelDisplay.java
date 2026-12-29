
package net.nesil.integrations;

import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;

import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class MobLevelDisplay {

    private static final Logger LOGGER =
            LogUtils.getLogger();

    private static final DecimalFormat LEVEL_FORMAT =
            new DecimalFormat("##");

    private static final String APPLIED_TAG =
            "endoriaconfig_level_name_applied";

    private static final String ORIG_NAME_TAG =
            "endoriaconfig_apoth_orig_name";

    // ==================================
    // AUTO LEVELING API
    // ==================================

    private static volatile boolean apiLookupAttempted = false;

    private static volatile Method displayLevelMethod;

    private static volatile boolean apiAvailable = false;

    private static boolean apiWarningLogged = false;

    // ==================================
    // MOB TICK
    // ==================================

    @SubscribeEvent
    public static void onLivingTick(
            LivingEvent.LivingTickEvent event
    ) {

        // ==================================
        // CONFIG
        // ==================================

        if (!ReforgeConfig.isMobLevelDisplayEnabled()) {
            return;
        }

        Entity entity = event.getEntity();

        if (entity.level().isClientSide()) {
            return;
        }

        if (!(entity instanceof Mob mob)) {
            return;
        }

        // ==================================
        // ALREADY PROCESSED
        // ==================================

        var data = entity.getPersistentData();

        if (data.getBoolean(APPLIED_TAG)) {
            return;
        }

        // ==================================
        // APOTHEOSIS
        // ==================================

        String rarity =
                data.getString("apoth.rarity");

        boolean isApothBoss =
                !rarity.isEmpty()
                        || data.getBoolean("apoth.boss");

        if (!isApothBoss && entity.hasCustomName()) {
            return;
        }

        // ==================================
        // GET LEVEL
        // ==================================

        OptionalInt levelOptional =
                getDisplayLevel(mob);

        if (levelOptional.isEmpty()) {
            return;
        }

        int level = levelOptional.getAsInt();

        String formattedLevel =
                LEVEL_FORMAT.format(level);

        // ==================================
        // LEVEL COLOR
        // ==================================

        ChatFormatting levelColor;

        if (level <= 15) {

            levelColor = ChatFormatting.GREEN;

        } else if (level <= 30) {

            levelColor = ChatFormatting.YELLOW;

        } else if (level <= 50) {

            levelColor = ChatFormatting.GOLD;

        } else if (level <= 75) {

            levelColor = ChatFormatting.RED;

        } else {

            levelColor = ChatFormatting.DARK_RED;
        }

        // ==================================
        // RARITY COLOR
        // ==================================

        ChatFormatting rarityColor =
                switch (rarity.toLowerCase(Locale.ROOT)) {

                    case "apotheosis:common", "common" ->
                            ChatFormatting.GRAY;

                    case "apotheosis:uncommon", "uncommon" ->
                            ChatFormatting.GREEN;

                    case "apotheosis:rare", "rare" ->
                            ChatFormatting.DARK_BLUE;

                    case "apotheosis:epic", "epic" ->
                            ChatFormatting.DARK_PURPLE;

                    case "apotheosis:mythic", "mythic" ->
                            ChatFormatting.GOLD;

                    case "apotheosis:ancient", "ancient" ->
                            ChatFormatting.LIGHT_PURPLE;

                    default ->
                            ChatFormatting.WHITE;
                };

        // ==================================
        // ORIGINAL NAME
        // ==================================

        String baseName;

        if (isApothBoss) {

            if (!data.contains(ORIG_NAME_TAG)
                    && entity.hasCustomName()
                    && entity.getCustomName() != null) {

                String rawName =
                        entity.getCustomName()
                                .getString()
                                .replaceAll("§.", "")
                                .trim();

                data.putString(
                        ORIG_NAME_TAG,
                        rawName
                );
            }

            baseName = data.contains(ORIG_NAME_TAG)
                    ? data.getString(ORIG_NAME_TAG)
                    : entity.getType()
                    .getDescription()
                    .getString();

        } else {

            baseName = entity.getType()
                    .getDescription()
                    .getString();
        }

        // ==================================
        // APPLY CUSTOM NAME
        // ==================================

        Component newName = Component.literal(
                levelColor
                        + "§lLvl. "
                        + formattedLevel
                        + " "
                        + rarityColor
                        + baseName
        );

        entity.setCustomName(newName);

        entity.setCustomNameVisible(true);

        data.putBoolean(
                APPLIED_TAG,
                true
        );
    }

    // ==================================
    // FIND AUTO LEVELING API
    // ==================================

    private static void initializeApi() {

        if (apiLookupAttempted) {
            return;
        }

        synchronized (MobLevelDisplay.class) {

            if (apiLookupAttempted) {
                return;
            }

            try {

                Class<?> apiClass =
                        Class.forName(
                                "daripher.autoleveling.api.LevelingApi",
                                true,
                                MobLevelDisplay.class.getClassLoader()
                        );

                Method bestMatch = null;

                // Szukamy displayLevel z dowolnym parametrem
                // będącym nadtypem Mob, np. LivingEntity.
                for (Method method : apiClass.getMethods()) {

                    if (!method.getName().equals("displayLevel")) {
                        continue;
                    }

                    if (method.getParameterCount() != 1) {
                        continue;
                    }

                    if (!Modifier.isStatic(method.getModifiers())) {
                        continue;
                    }

                    Class<?> parameter =
                            method.getParameterTypes()[0];

                    if (!parameter.isAssignableFrom(Mob.class)) {
                        continue;
                    }

                    // Preferuj najbardziej konkretny parametr.
                    if (bestMatch == null
                            || bestMatch.getParameterTypes()[0]
                            .isAssignableFrom(parameter)) {

                        bestMatch = method;
                    }
                }

                if (bestMatch == null) {

                    throw new NoSuchMethodException(
                            "Could not find compatible displayLevel method."
                    );
                }

                displayLevelMethod = bestMatch;

                apiAvailable = true;

                LOGGER.info(
                        "[Endoria Config] Auto Leveling API connected: {}",
                        bestMatch
                );

            } catch (ReflectiveOperationException
                     | LinkageError exception) {

                apiAvailable = false;

                LOGGER.warn(
                        "[Endoria Config] Could not connect to Auto Leveling API.",
                        exception
                );

            } finally {

                apiLookupAttempted = true;
            }
        }
    }

    // ==================================
    // GET DISPLAY LEVEL
    // ==================================

    private static OptionalInt getDisplayLevel(Mob mob) {

        initializeApi();

        if (!apiAvailable || displayLevelMethod == null) {
            return OptionalInt.empty();
        }

        try {

            Object result =
                    displayLevelMethod.invoke(
                            null,
                            mob
                    );

            if (result instanceof OptionalInt optional) {
                return optional;
            }

            // Compatibility fallback.
            if (result instanceof Optional<?> optional) {

                Object value = optional.orElse(null);

                if (value instanceof Number number) {

                    return OptionalInt.of(
                            number.intValue()
                    );
                }
            }

            if (result instanceof Number number) {

                return OptionalInt.of(
                        number.intValue()
                );
            }

            return OptionalInt.empty();

        } catch (ReflectiveOperationException
                 | LinkageError exception) {

            if (!apiWarningLogged) {

                synchronized (MobLevelDisplay.class) {

                    if (!apiWarningLogged) {

                        LOGGER.warn(
                                "[Endoria Config] Failed to read mob level from Auto Leveling.",
                                exception
                        );

                        apiWarningLogged = true;
                    }
                }
            }

            return OptionalInt.empty();
        }
    }

    private MobLevelDisplay() {
    }
}
