package wraith.alloyforgery.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import wraith.alloyforgery.registry.ModRegistries;

public final class AlloyForgeryClient {

    private AlloyForgeryClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(AlloyForgeryClient::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModRegistries.ALLOY_FORGE_MENU.get(), AlloyForgeScreen::new));
    }
}
