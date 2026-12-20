package wraith.alloyforgery.forges;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;
import wraith.alloyforgery.block.ForgeControllerBlock;
import wraith.alloyforgery.item.ForgeControllerItem;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class ForgeControllerRegistration {

    private static final Logger LOGGER = LogUtils.getLogger();

    private ForgeControllerRegistration() {
    }

    public static void loadDefinitions() {
        Map<ResourceLocation, ForgeDefinition> definitions = ForgeDefinitionLoader.loadAll();
        ForgeRegistry.setDefinitions(definitions);
        LOGGER.info("Loaded {} alloy forge definitions", definitions.size());
    }

    public static void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.BLOCKS, helper -> {
            Map<ResourceLocation, ForgeControllerBlock> controllers = createControllers();
            controllers.values().forEach(block -> helper.register(block.definition().controllerId(), block));
            ForgeRegistry.setControllers(controllers);
        });

        event.register(ForgeRegistries.Keys.ITEMS, helper ->
                ForgeRegistry.controllersByDefinition().values().forEach(block ->
                        helper.register(block.definition().controllerId(), new ForgeControllerItem(block, new Item.Properties()))));
    }

    private static Map<ResourceLocation, ForgeControllerBlock> createControllers() {
        Map<ResourceLocation, ForgeControllerBlock> controllers = new LinkedHashMap<>();
        Set<ResourceLocation> usedControllerIds = new HashSet<>();

        ForgeRegistry.definitions().forEach((definitionId, definition) -> {
            if (!usedControllerIds.add(definition.controllerId())) {
                LOGGER.warn("Forge {} uses the same material as another forge; controller {} is already registered",
                        definitionId, definition.controllerId());
                return;
            }
            controllers.put(definitionId, new ForgeControllerBlock(definition));
        });

        return controllers;
    }
}
