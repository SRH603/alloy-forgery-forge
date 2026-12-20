package wraith.alloyforgery.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import wraith.alloyforgery.block.ForgeControllerBlock;
import wraith.alloyforgery.forges.ForgeDefinition;

import java.util.List;

public class ForgeControllerItem extends BlockItem {

    public ForgeControllerItem(ForgeControllerBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ForgeDefinition definition = getForgeDefinition();
        tooltip.add(Component.translatable("tooltip.alloy_forgery.forge_tier", definition.forgeTier()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.alloy_forgery.fuel_capacity", definition.fuelCapacity()).withStyle(ChatFormatting.GRAY));
    }

    public ForgeDefinition getForgeDefinition() {
        return ((ForgeControllerBlock) getBlock()).definition();
    }
}
