package ichttt.mods.mcpaint.common;

import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.common.block.BlockCanvas;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import ichttt.mods.mcpaint.common.item.ItemBrush;
import ichttt.mods.mcpaint.common.item.ItemStamp;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * All game objects of the mod. The ids match upstream, so worlds keep their block and block entity ids.
 */
public final class RegistryObjects {
    private static final ResourceKey<Block> CANVAS_KEY = ResourceKey.create(Registries.BLOCK, MCPaint.id("canvas"));
    private static final ResourceKey<Item> BRUSH_KEY = ResourceKey.create(Registries.ITEM, MCPaint.id("brush"));
    private static final ResourceKey<Item> STAMP_KEY = ResourceKey.create(Registries.ITEM, MCPaint.id("stamp"));

    public static final DataComponentType<Picture> PAINT;
    public static final BlockCanvas CANVAS_BLOCK;
    public static final BlockEntityType<CanvasBlockEntity> CANVAS_BE;
    public static final Item BRUSH;
    public static final Item STAMP;

    static {
        PAINT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MCPaint.id("paint"), DataComponentType.<Picture>builder()
                .persistent(Picture.CODEC)
                .networkSynchronized(Picture.STREAM_CODEC)
                .build());
        // Blocks and items have to know their id before they are constructed (vanilla does the same when it registers them)
        CANVAS_BLOCK = Registry.register(BuiltInRegistries.BLOCK, CANVAS_KEY, new BlockCanvas(BlockBehaviour.Properties.of().setId(CANVAS_KEY)));
        CANVAS_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MCPaint.id("canvas_te"),
                FabricBlockEntityTypeBuilder.create(CanvasBlockEntity::new, CANVAS_BLOCK).build());
        BRUSH = Registry.register(BuiltInRegistries.ITEM, BRUSH_KEY, new ItemBrush(new Item.Properties().setId(BRUSH_KEY)));
        STAMP = Registry.register(BuiltInRegistries.ITEM, STAMP_KEY, new ItemStamp(new Item.Properties().setId(STAMP_KEY)));
    }

    /**
     * Registers everything by forcing the static initializer.
     */
    public static void init() {
    }

    private RegistryObjects() {
    }
}
