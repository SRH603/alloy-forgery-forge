package wraith.alloyforgery.forges;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import wraith.alloyforgery.block.ForgeControllerBlock;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ForgeRegistry {

    private static volatile Map<ResourceLocation, ForgeDefinition> definitions = Map.of();
    private static volatile Map<ResourceLocation, ForgeControllerBlock> controllers = Map.of();

    private ForgeRegistry() {
    }

    static void setDefinitions(Map<ResourceLocation, ForgeDefinition> loaded) {
        definitions = Map.copyOf(loaded);
    }

    static void setControllers(Map<ResourceLocation, ForgeControllerBlock> registered) {
        controllers = Map.copyOf(registered);
    }

    public static Map<ResourceLocation, ForgeDefinition> definitions() {
        return definitions;
    }

    public static Optional<ForgeDefinition> getForgeDefinition(ResourceLocation id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public static Map<ResourceLocation, ForgeControllerBlock> controllersByDefinition() {
        return controllers;
    }

    public static List<Block> getControllerBlocks() {
        return controllers.values().stream()
                .sorted(Comparator.comparingInt((ForgeControllerBlock block) -> block.definition().forgeTier())
                        .thenComparing(block -> block.definition().controllerId()))
                .map(Block.class::cast)
                .toList();
    }
}
