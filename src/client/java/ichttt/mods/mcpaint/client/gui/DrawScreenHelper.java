package ichttt.mods.mcpaint.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import ichttt.mods.mcpaint.MCPaint;
import ichttt.mods.mcpaint.client.gui.drawutil.EnumDrawType;
import ichttt.mods.mcpaint.client.gui.drawutil.EnumPaintColor;
import ichttt.mods.mcpaint.client.gui.drawutil.PictureState;
import ichttt.mods.mcpaint.common.Picture;
import ichttt.mods.mcpaint.common.block.CanvasBlockEntity;
import ichttt.mods.mcpaint.networking.ClearPaintPayload;
import ichttt.mods.mcpaint.networking.DrawAbortPayload;
import ichttt.mods.mcpaint.networking.PaintPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Deque;
import java.util.List;

/**
 * The editor's logic: the picture with its undo and redo history, the tools, and drawing the picture over the
 * texture of the painted block face into the GUI.
 */
public class DrawScreenHelper {
    private static final DateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss");
    private static final int MAX_UNDO_STATES = 20;
    /**
     * The block face and the picture are shown 128 GUI pixels wide, whatever the picture's resolution is.
     */
    private static final int DISPLAY_SIZE = Picture.TOTAL_PIXELS;

    public final BlockPos pos;
    /**
     * The side the picture belongs to; it is the side opposite to the one that was clicked.
     */
    public final Direction facing;
    /**
     * The block the canvas stands in for; its face is the background of the editor.
     */
    public final BlockState state;
    public final BlockStateModel model;
    public final Deque<PictureState> statesForUndo = new ArrayDeque<>();
    public final Deque<PictureState> statesForRedo = new ArrayDeque<>();
    /**
     * True if the face already had a picture when the editor was opened.
     */
    public final boolean hadPaint;
    private final IDrawGuiCallback callback;

    /**
     * The drawing color as ARGB.
     */
    public int color = EnumPaintColor.BLACK.argb;
    public int toolSize = 1;
    /**
     * Working copy for the stroke that is being drawn; it becomes a state of its own when the mouse is released.
     */
    private @Nullable PictureState paintingState;
    private PictureState currentState;
    private boolean clickStartedInPicture;
    private EnumDrawType activeDrawType = EnumDrawType.PENCIL;
    private boolean hasSizeWindow;
    /**
     * Set when the picture was sent to the server, so that closing the editor does not undo the painting.
     */
    private boolean noRevert;
    private @Nullable DynamicTexture texture;

    public DrawScreenHelper(Picture picture, List<Picture> previousImages, BlockPos pos, Direction facing, BlockState state, IDrawGuiCallback callback) {
        this.pos = pos;
        this.facing = facing;
        this.state = state;
        this.callback = callback;
        this.model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        this.currentState = new PictureState(picture);
        for (Picture previous : previousImages) {
            this.statesForUndo.add(new PictureState(previous));
        }
        this.hadPaint = true;
    }

    public DrawScreenHelper(byte scaleFactor, BlockPos pos, Direction facing, BlockState state, IDrawGuiCallback callback) {
        this.pos = pos;
        this.facing = facing;
        this.state = state;
        this.callback = callback;
        this.model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        int size = Picture.sizeFor(scaleFactor);
        int[][] picture = new int[size][size];
        for (int[] column : picture) {
            Arrays.fill(column, Picture.TRANSPARENT);
        }
        this.currentState = new PictureState(picture, scaleFactor);
        this.hadPaint = false;
    }

    /**
     * Saves the picture as a PNG file, with the block face underneath, and tells the player where.
     */
    public void saveImage() {
        try {
            saveImage(true);
        } catch (IOException | RuntimeException e) {
            MCPaint.LOGGER.error("Could not save image!", e);
            Minecraft.getInstance().getChatListener().handleOverlay(Component.translatable("mcpaint.gui.saveFailed"));
        }
    }

    public void rotateRight() {
        int[][] picture = this.currentState.picture;
        int[][] newData = new int[picture.length][picture[0].length];
        for (int x = 0; x < picture.length; x++) {
            for (int y = 0; y < picture[x].length; y++) {
                newData[picture[x].length - y - 1][x] = picture[x][y];
            }
        }
        newPictureState(new PictureState(newData, this.currentState.scaleFactor));
    }

    public void rotateLeft() {
        int[][] picture = this.currentState.picture;
        int[][] newData = new int[picture.length][picture[0].length];
        for (int x = 0; x < picture.length; x++) {
            for (int y = 0; y < picture[x].length; y++) {
                newData[y][picture.length - x - 1] = picture[x][y];
            }
        }
        newPictureState(new PictureState(newData, this.currentState.scaleFactor));
    }

    /**
     * Sends the picture to the server and closes the editor. An entirely empty picture removes the paint of the face
     * instead, as in the original mod.
     */
    public void saveAndClose() {
        boolean empty = true;
        for (int[] column : this.currentState.picture) {
            for (int value : column) {
                if (value != Picture.TRANSPARENT) {
                    empty = false;
                    break;
                }
            }
            if (!empty) {
                break;
            }
        }
        if (!empty) {
            this.noRevert = true;
            upload(this.currentState, false);
        } else if (this.hadPaint) {
            upload(this.currentState, true);
        }
        Minecraft.getInstance().setScreen(null);
    }

    /**
     * Tells the server that the editor was left without saving, so that a freshly created canvas is turned back into
     * its block.
     */
    public void onClose() {
        if (!this.noRevert) {
            ClientPlayNetworking.send(new DrawAbortPayload(this.pos));
        }
    }

    /**
     * Frees the texture the picture is shown through.
     */
    public void close() {
        if (this.texture != null) {
            this.texture.close();
            this.texture = null;
        }
    }

    /**
     * Draws the texture of the painted block face into the editor.
     */
    public void renderBackgroundBlock(GuiGraphicsExtractor graphics, int startLeft, int startTop) {
        for (BakedQuad quad : getFaceQuads()) {
            BakedQuad.MaterialInfo material = quad.materialInfo();
            int tint = material.isTinted() ? getTint(material.tintIndex()) : -1;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, material.sprite(), startLeft, startTop, DISPLAY_SIZE, DISPLAY_SIZE, tint | 0xFF000000);
        }
    }

    /**
     * Draws a picture into the editor, enlarged to the size of the block face.
     *
     * @param toDraw the pixels to show, indexed {@code [x][y]}; usually the current state, plus the preview of the tool
     */
    public void renderImage(GuiGraphicsExtractor graphics, int startLeft, int startTop, int[][] toDraw) {
        if (this.texture == null) {
            this.texture = new DynamicTexture("mcpaint editor picture", DISPLAY_SIZE, DISPLAY_SIZE, true);
        }
        NativeImage pixels = this.texture.getPixels();
        int scale = this.currentState.scaleFactor;
        int size = toDraw.length;
        if (size * scale != DISPLAY_SIZE) {
            throw new IllegalArgumentException("Picture does not fit the display: " + size + " * " + scale);
        }
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                int argb = toDraw[x][y];
                for (int dx = 0; dx < scale; dx++) {
                    for (int dy = 0; dy < scale; dy++) {
                        pixels.setPixel(x * scale + dx, y * scale + dy, argb);
                    }
                }
            }
        }
        this.texture.upload();
        graphics.blit(this.texture.getTextureView(), this.texture.getSampler(),
                startLeft, startTop, startLeft + DISPLAY_SIZE, startTop + DISPLAY_SIZE, 0F, 1F, 0F, 1F);
    }

    /**
     * @return whether the size window was shown before the switch
     */
    public boolean switchToolButton(EnumDrawType newDrawType) {
        this.activeDrawType = newDrawType;
        boolean hadSizeWindow = this.hasSizeWindow;
        this.hasSizeWindow = newDrawType.hasSizeRegulator;
        return hadSizeWindow;
    }

    public boolean handleMouseClick(double mouseX, double mouseY, int mouseButton) {
        if (handleMouse(mouseX, mouseY, mouseButton)) {
            this.clickStartedInPicture = true;
            return true;
        }
        return false;
    }

    public boolean handleMouseDragged(double mouseX, double mouseY, int mouseButton) {
        return this.clickStartedInPicture && handleMouse(mouseX, mouseY, mouseButton);
    }

    public void handleMouseReleased(double mouseX, double mouseY, int mouseButton) {
        this.clickStartedInPicture = false;
        if (this.paintingState != null) {
            newPictureState(this.paintingState);
            this.paintingState = null;
        }
    }

    private void newPictureState(PictureState state) {
        if (state.isSame(this.currentState)) {
            return;
        }
        this.statesForRedo.clear();
        this.statesForUndo.addLast(this.currentState);
        this.currentState = state;
        if (this.statesForUndo.size() > MAX_UNDO_STATES) {
            this.statesForUndo.removeFirst();
        }
        this.callback.updateUndoRedoButton(!this.statesForUndo.isEmpty(), !this.statesForRedo.isEmpty());
    }

    public void undo() {
        if (!this.statesForUndo.isEmpty()) {
            this.statesForRedo.addLast(this.currentState);
            this.currentState = this.statesForUndo.removeLast();
        }
        this.callback.updateUndoRedoButton(!this.statesForUndo.isEmpty(), !this.statesForRedo.isEmpty());
    }

    public void redo() {
        if (!this.statesForRedo.isEmpty()) {
            this.statesForUndo.addLast(this.currentState);
            this.currentState = this.statesForRedo.removeLast();
        }
        this.callback.updateUndoRedoButton(!this.statesForUndo.isEmpty(), !this.statesForRedo.isEmpty());
    }

    private boolean handleMouse(double mouseXD, double mouseYD, int mouseButton) {
        if (mouseButton != 0) {
            return false;
        }
        int offsetMouseX = this.callback.offsetMouseX((int) Math.round(mouseXD));
        int offsetMouseY = this.callback.offsetMouseY((int) Math.round(mouseYD));
        if (!this.callback.isInPicture(offsetMouseX, offsetMouseY)) {
            return false;
        }
        int pixelX = offsetMouseX / this.currentState.scaleFactor;
        int pixelY = offsetMouseY / this.currentState.scaleFactor;
        if (this.paintingState == null) {
            this.paintingState = new PictureState(this.currentState);
        }
        if (pixelX < this.paintingState.picture.length && pixelY < this.paintingState.picture.length) {
            this.color = this.activeDrawType.draw(this.paintingState.picture, this.color, pixelX, pixelY, this.toolSize);
            this.callback.updateSliders();
            return true;
        }
        return false;
    }

    private void upload(PictureState state, boolean clear) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !(level.getBlockEntity(this.pos) instanceof CanvasBlockEntity canvas)) {
            MCPaint.LOGGER.error("Could not set paint! There is no canvas at {}", this.pos);
            minecraft.getChatListener().handleOverlay(Component.translatable("mcpaint.gui.setPaintFailed"));
            return;
        }
        if (clear) {
            ClientPlayNetworking.send(new ClearPaintPayload(this.pos, this.facing));
            canvas.setPaint(this.facing, null);
        } else {
            Picture picture = state.toPicture();
            ClientPlayNetworking.send(new PaintPayload(this.pos, this.facing, picture));
            // Already show it; the server confirms it with its own message to everyone watching.
            canvas.setPaint(this.facing, picture);
        }
    }

    private List<BakedQuad> getFaceQuads() {
        List<BlockStateModelPart> parts = new ArrayList<>();
        this.model.collectParts(RandomSource.create(0L), parts);
        List<BakedQuad> quads = new ArrayList<>();
        // The paint key is the side opposite to the one that was clicked, and that clicked side is the one to show.
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(this.facing.getOpposite()));
        }
        return quads;
    }

    private int getTint(int tintIndex) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return -1;
        }
        BlockTintSource source = Minecraft.getInstance().getBlockColors().getTintSource(this.state, tintIndex);
        return source == null ? -1 : source.colorInWorld(this.state, level, this.pos);
    }

    private void saveImage(boolean withBackground) throws IOException {
        Minecraft minecraft = Minecraft.getInstance();
        PictureState current = this.currentState;
        int size = current.picture.length;
        NativeImage output = new NativeImage(size, size, true);
        try {
            if (withBackground) {
                for (BakedQuad quad : getFaceQuads()) {
                    NativeImage faceTexture = readTexture(quad.materialInfo().sprite());
                    if (faceTexture == null) {
                        continue;
                    }
                    SpriteContents contents = quad.materialInfo().sprite().contents();
                    try (faceTexture) {
                        int tint = quad.materialInfo().isTinted() ? getTint(quad.materialInfo().tintIndex()) : -1;
                        drawScaled(faceTexture, contents.width(), contents.height(), output, tint);
                    }
                }
            }
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    output.setPixel(x, y, blend(output.getPixel(x, y), current.picture[x][y]));
                }
            }
            Path folder = minecraft.gameDirectory.toPath().resolve("paintings");
            Files.createDirectories(folder);
            Path file = getTimestampedFile(folder);
            output.writeToFile(file);
            MutableComponent name = Component.literal(file.getFileName().toString())
                    .withStyle(ChatFormatting.UNDERLINE)
                    .withStyle(style -> style.withClickEvent(new ClickEvent.OpenFile(file.toFile())));
            minecraft.getChatListener().handleSystemMessage(Component.translatable("mcpaint.gui.saved", name), false);
        } finally {
            output.close();
        }
    }

    /**
     * @return the texture file the sprite was stitched from, or null if it cannot be read
     */
    private static @Nullable NativeImage readTexture(TextureAtlasSprite sprite) {
        SpriteContents contents = sprite.contents();
        // The atlas only exists on the GPU. Vanilla loads its block sprites from files named like the sprites.
        Identifier name = contents.name();
        Identifier location = Identifier.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png");
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(location)) {
            NativeImage image = NativeImage.read(stream);
            if (image.getWidth() >= contents.width() && image.getHeight() >= contents.height()) {
                return image;
            }
            image.close();
        } catch (IOException e) {
            MCPaint.LOGGER.warn("Could not read the texture {} for the picture export", location);
        }
        return null;
    }

    /**
     * Draws the first frame of the texture over the whole image, enlarged with nearest neighbor sampling and
     * multiplied with the tint.
     */
    private static void drawScaled(NativeImage source, int frameWidth, int frameHeight, NativeImage target, int tint) {
        int width = target.getWidth();
        int height = target.getHeight();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int color = source.getPixel(x * frameWidth / width, y * frameHeight / height);
                if (tint != -1) {
                    color = (color & 0xFF000000)
                            | Math.round((color >> 16 & 255) * (tint >> 16 & 255) / 255F) << 16
                            | Math.round((color >> 8 & 255) * (tint >> 8 & 255) / 255F) << 8
                            | Math.round((color & 255) * (tint & 255) / 255F);
                }
                target.setPixel(x, y, blend(target.getPixel(x, y), color));
            }
        }
    }

    /**
     * @return {@code over} drawn on top of {@code under}, both ARGB
     */
    private static int blend(int under, int over) {
        int overAlpha = over >>> 24;
        if (overAlpha == 255) {
            return over;
        }
        if (overAlpha == 0) {
            return under;
        }
        int underAlpha = under >>> 24;
        int alpha = overAlpha + underAlpha * (255 - overAlpha) / 255;
        int red = ((over >> 16 & 255) * overAlpha + (under >> 16 & 255) * underAlpha * (255 - overAlpha) / 255) / alpha;
        int green = ((over >> 8 & 255) * overAlpha + (under >> 8 & 255) * underAlpha * (255 - overAlpha) / 255) / alpha;
        int blue = ((over & 255) * overAlpha + (under & 255) * underAlpha * (255 - overAlpha) / 255) / alpha;
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static Path getTimestampedFile(Path folder) {
        String date = DATE_FORMAT.format(new Date());
        int i = 1;
        while (true) {
            Path file = folder.resolve(date + (i == 1 ? "" : "_" + i) + ".png");
            if (!Files.exists(file)) {
                return file;
            }
            i++;
        }
    }

    public EnumDrawType activeDrawType() {
        return this.activeDrawType;
    }

    public boolean hasSizeWindow() {
        return this.hasSizeWindow;
    }

    public PictureState currentState() {
        return this.currentState;
    }

    /**
     * @return the pixels to show: those of the stroke in progress, or of the current state
     */
    public int[][] getBasePicture() {
        return this.paintingState == null ? this.currentState.picture : this.paintingState.picture;
    }
}
