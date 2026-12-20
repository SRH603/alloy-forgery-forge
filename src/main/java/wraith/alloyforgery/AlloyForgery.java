package wraith.alloyforgery;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import wraith.alloyforgery.client.AlloyForgeryClient;
import wraith.alloyforgery.data.GeneratedDataPack;
import wraith.alloyforgery.data.ServerDataEvents;
import wraith.alloyforgery.forges.ForgeControllerRegistration;
import wraith.alloyforgery.registry.ModRegistries;

@Mod(AlloyForgery.MOD_ID)
public final class AlloyForgery {

    public static final String MOD_ID = "alloy_forgery";

    public AlloyForgery() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeControllerRegistration.loadDefinitions();

        modBus.addListener(ForgeControllerRegistration::onRegister);
        modBus.addListener(GeneratedDataPack::onAddPackFinders);
        ModRegistries.register(modBus);

        MinecraftForge.EVENT_BUS.addListener(ServerDataEvents::onAddReloadListeners);
        MinecraftForge.EVENT_BUS.addListener(ServerDataEvents::onTagsUpdated);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AlloyForgeryClient.init(modBus));
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
