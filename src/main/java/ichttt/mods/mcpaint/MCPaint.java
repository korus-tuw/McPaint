package ichttt.mods.mcpaint;

import ichttt.mods.mcpaint.common.ClientBridge;
import ichttt.mods.mcpaint.common.RegistryObjects;
import ichttt.mods.mcpaint.networking.MCPaintNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MCPaint implements ModInitializer {
    public static final String MODID = "mcpaint";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    /**
     * Set by the client entrypoint. Null on a dedicated server, so common code must check before use.
     */
    public static ClientBridge CLIENT;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @Override
    public void onInitialize() {
        RegistryObjects.init();
        MCPaintNetworking.init();

        // Vanilla keeps this key private, so build it by hand instead of relying on an access widener.
        ResourceKey<CreativeModeTab> toolsAndUtilities = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities"));
        CreativeModeTabEvents.modifyOutputEvent(toolsAndUtilities).register(output -> {
            output.accept(new ItemStack(RegistryObjects.BRUSH));
            output.accept(new ItemStack(RegistryObjects.STAMP));
        });
        LOGGER.info("Mc Paint initialised");
    }
}
