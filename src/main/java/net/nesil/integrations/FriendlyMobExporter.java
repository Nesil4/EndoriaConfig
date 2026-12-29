package net.nesil.integrations;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(
        modid = "endoriaconfig",
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class FriendlyMobExporter {

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {

        List<String> friendlyMobs = new ArrayList<>();

        // Przejdź przez wszystkie zarejestrowane encje,
        // również te dodane przez inne mody.
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {

            MobCategory category = type.getCategory();

            // Tylko przyjazne kategorie.
            // MISC pomijamy, ponieważ obejmuje m.in. pociski
            // i inne encje, które nie są zwykłymi mobami.
            if (!category.isFriendly() || category == MobCategory.MISC) {
                continue;
            }

            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);

            if (id != null) {
                friendlyMobs.add(id.toString());
            }
        }

        // Posortuj alfabetycznie
        Collections.sort(friendlyMobs);

        // Przygotuj poprawną tablicę JSON
        List<String> output = new ArrayList<>();
        output.add("[");

        for (int i = 0; i < friendlyMobs.size(); i++) {
            String comma = i < friendlyMobs.size() - 1 ? "," : "";
            output.add("  \"" + friendlyMobs.get(i) + "\"" + comma);
        }

        output.add("]");

        // Zapisz w folderze config
        Path file = FMLPaths.CONFIGDIR.get()
                .resolve("endoria-friendly-mobs.json");

        try {
            Files.write(file, output, StandardCharsets.UTF_8);

            System.out.println(
                    "[EndoriaConfig] Generated friendly mob list: "
                            + friendlyMobs.size() + " entities."
            );

            System.out.println(
                    "[EndoriaConfig] File: " + file.toAbsolutePath()
            );

        } catch (Exception e) {
            System.err.println(
                    "[EndoriaConfig] Failed to generate friendly mob list!"
            );
            e.printStackTrace();
        }
    }
}