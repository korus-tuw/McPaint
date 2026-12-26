package ichttt.mods.mcpaint.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.render.batch.RenderCache;
import ichttt.mods.mcpaint.client.render.batch.SimpleCallback;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.RegistryObjects;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The model of the stamp item: its normal icon, or, while the local player holds shift, the picture of the stamp drawn
 * in place of the icon.
 */
public final class StampItemModel implements ItemModel {
    private final ItemModel icon;
    private final SpecialModelWrapper<Picture> preview;

    private StampItemModel(ItemModel icon, ModelRenderProperties properties, Matrix4fc transformation) {
        this.icon = icon;
        this.preview = new SpecialModelWrapper<>(new PreviewRenderer(), properties, transformation);
    }

    /**
     * Wraps the baked model of the stamp, for use as a {@link ModelModifier.AfterBakeItem}.
     */
    public static ItemModel modify(ItemModel model, ModelModifier.AfterBakeItem.Context context) {
        Identifier stamp = MCPaint.id("stamp");
        if (!stamp.equals(context.itemId())) {
            return model;
        }
        // The preview takes the same position in the hand as the icon it replaces, so the icon's model is its base.
        ModelBaker baker = context.bakingContext().blockModelBaker();
        ResolvedModel base = baker.getModel(stamp.withPath("item/" + stamp.getPath()));
        ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, base, base.getTopTextureSlots());
        return new StampItemModel(model, properties, context.transformation());
    }

    @Override
    public void update(
            ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext displayContext,
            @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        // either shift key, like the vanilla screens
        if (minecraft.hasShiftDown() && owner == minecraft.player) {
            preview.update(output, item, resolver, displayContext, level, owner, seed);
        } else {
            icon.update(output, item, resolver, displayContext, level, owner, seed);
        }
    }

    /**
     * Draws the picture in the middle of the unit cube, where the flat icon of the stamp lies, facing the same way as
     * the icon's front.
     */
    private static final class PreviewRenderer implements SpecialModelRenderer<Picture> {
        /**
         * Render type of the preview. Its texture is a single white texel, so the vertex colors show unchanged.
         */
        private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(MCPaint.id("textures/misc/white.png"));
        /**
         * Asks for nothing but having the result put into the shared cache, where the next frame finds it.
         */
        private static final SimpleCallback CACHE_ONLY = new SimpleCallback() {
            @Override
            public void provideFinishedBuffer(OptimizedPicture picture) {
            }
        };

        @Override
        public @Nullable Picture extractArgument(ItemStack stack) {
            Picture picture = stack.get(RegistryObjects.PAINT);
            if (picture == null || picture.isBlank()) {
                return null;
            }
            if (RenderCache.getIfPresent(picture) == null) {
                RenderCache.getOrRequest(picture, CACHE_ONLY);
            }
            return picture;
        }

        @Override
        public void submit(
                @Nullable Picture picture, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor
        ) {
            if (picture == null) {
                return;
            }
            poseStack.pushPose();
            // The flat icon lies in the middle of the unit cube; the picture takes its place exactly.
            poseStack.translate(0F, 0F, 0.5F);
            submitNodeCollector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
                OptimizedPicture optimized = RenderCache.getIfPresent(picture);
                if (optimized != null) {
                    optimized.get(128).renderPicture(pose, buffer, lightCoords, overlayCoords);
                } else {
                    RenderUtil.renderPicture(buffer, pose, picture, lightCoords, overlayCoords);
                }
            });
            poseStack.popPose();
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            for (int x = 0; x <= 1; x++) {
                for (int y = 0; y <= 1; y++) {
                    for (int z = 0; z <= 1; z++) {
                        output.accept(new Vector3f(x, y, z));
                    }
                }
            }
        }
    }
}
