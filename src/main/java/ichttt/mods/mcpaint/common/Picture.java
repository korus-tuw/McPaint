package ichttt.mods.mcpaint.common;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;

/**
 * A picture painted onto a single block face, or stored on a stamp.
 * <p>
 * Immutable value type. Pixels are indexed {@code [x][y]} as ARGB ints and are always square, with
 * {@code size * scaleFactor == 128}: a block face is always 128 "pixels" wide, a bigger scale factor simply
 * means every picture pixel covers more of the face. A color with an alpha of 2 or less is treated as transparent.
 * <p>
 * Replaces upstream's {@code IPaintable} / {@code Paint} / {@code CapabilityPaintable} trio.
 */
public final class Picture {
    public static final int TOTAL_PIXELS = 128;
    /**
     * Same value as upstream's {@code DrawScreenHelper.ZERO_ALPHA}, i.e. {@code new Color(255, 255, 255, 0).getRGB()}.
     */
    public static final int TRANSPARENT = 0x00FFFFFF;
    private static final byte[] ALLOWED_SCALES = {1, 2, 4, 8, 16};
    private static final int MAX_PALETTE_SIZE = 256;

    /**
     * NBT codec, used for the stamp's item component. Block entities go through {@link #toTag()} directly.
     */
    public static final Codec<Picture> CODEC = CompoundTag.CODEC.comapFlatMap(tag -> {
        Picture picture = fromTag(tag);
        return picture == null ? DataResult.error(() -> "Invalid mcpaint picture") : DataResult.success(picture);
    }, Picture::toTag);

    public static final StreamCodec<RegistryFriendlyByteBuf, Picture> STREAM_CODEC = StreamCodec.ofMember(Picture::write, Picture::read);

    public final byte scaleFactor;
    public final int size;
    public final int[][] pixels;
    private final int hash;

    private Picture(byte scaleFactor, int[][] pixels) {
        this.scaleFactor = scaleFactor;
        this.size = pixels.length;
        this.pixels = pixels;
        this.hash = 31 * scaleFactor + Arrays.deepHashCode(pixels);
    }

    /**
     * Creates a picture that takes ownership of the given array. The caller must not modify it afterwards.
     *
     * @throws IllegalArgumentException if the array does not form a valid picture at the given scale
     */
    public static Picture of(byte scaleFactor, int[][] pixels) {
        int size = sizeFor(scaleFactor);
        if (pixels.length != size) {
            throw new IllegalArgumentException("Picture has " + pixels.length + " columns, expected " + size);
        }
        for (int[] column : pixels) {
            if (column.length != size) {
                throw new IllegalArgumentException("Picture column has " + column.length + " rows, expected " + size);
            }
        }
        return new Picture(scaleFactor, pixels);
    }

    /**
     * Creates a picture from a copy of the given array.
     */
    public static Picture copyOf(byte scaleFactor, int[][] pixels) {
        return of(scaleFactor, MCPaintUtil.copyOf(pixels));
    }

    /**
     * Creates a fully transparent picture at the given scale.
     */
    public static Picture blank(byte scaleFactor) {
        int size = sizeFor(scaleFactor);
        int[][] pixels = new int[size][size];
        for (int[] column : pixels) {
            Arrays.fill(column, TRANSPARENT);
        }
        return new Picture(scaleFactor, pixels);
    }

    public static int sizeFor(byte scaleFactor) {
        for (byte allowed : ALLOWED_SCALES) {
            if (allowed == scaleFactor) {
                return TOTAL_PIXELS / scaleFactor;
            }
        }
        throw new IllegalArgumentException("Invalid scale factor " + scaleFactor);
    }

    public int color(int x, int y) {
        return pixels[x][y];
    }

    /**
     * Returns a copy of the pixel array that can be modified freely.
     */
    public int[][] copyPixels() {
        return MCPaintUtil.copyOf(pixels);
    }

    /**
     * @return true if every pixel is the transparent "nothing painted" color
     */
    public boolean isBlank() {
        for (int[] column : pixels) {
            for (int color : column) {
                if (color != TRANSPARENT) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean isTransparent(int color) {
        return (color >>> 24) <= 2;
    }

    // ---------- NBT: block entity storage and item component ----------

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("scale", scaleFactor);
        tag.putInt("size", size);
        int[] palette = buildPalette();
        if (palette != null) {
            tag.putIntArray("palette", palette);
            tag.putByteArray("picture", packIndices(palette));
        } else {
            tag.putIntArray("picture", flatten());
        }
        return tag;
    }

    /**
     * Reads a picture written by {@link #toTag()}.
     *
     * @return the picture, or null if the tag does not describe a valid picture
     */
    public static @Nullable Picture fromTag(CompoundTag tag) {
        Optional<Byte> scale = tag.getByte("scale");
        if (scale.isEmpty()) {
            return null;
        }
        byte scaleFactor = scale.get();
        int size;
        try {
            size = sizeFor(scaleFactor);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (tag.getIntOr("size", size) != size) {
            return null;
        }

        Optional<byte[]> indices = tag.getByteArray("picture");
        Optional<int[]> paletteTag = tag.getIntArray("palette");
        if (indices.isPresent() && paletteTag.isPresent()) {
            byte[] data = indices.get();
            int[] palette = paletteTag.get();
            if (data.length != size * size || palette.length > MAX_PALETTE_SIZE) {
                return null;
            }
            int[][] pixels = new int[size][size];
            for (int i = 0; i < data.length; i++) {
                int index = data[i] & 0xFF;
                if (index >= palette.length) {
                    return null;
                }
                pixels[i % size][i / size] = palette[index];
            }
            return new Picture(scaleFactor, pixels);
        }

        Optional<int[]> flat = tag.getIntArray("picture");
        if (flat.isPresent()) {
            int[] data = flat.get();
            if (data.length != size * size) {
                return null;
            }
            int[][] pixels = new int[size][size];
            for (int i = 0; i < data.length; i++) {
                pixels[i % size][i / size] = data[i];
            }
            return new Picture(scaleFactor, pixels);
        }
        return null;
    }

    /**
     * @return the distinct colors of this picture in order of first appearance, or null if there are too many to be indexed by a byte
     */
    private int @Nullable [] buildPalette() {
        Int2IntOpenHashMap map = new Int2IntOpenHashMap(64);
        map.defaultReturnValue(-1);
        for (int[] column : pixels) {
            for (int color : column) {
                if (map.putIfAbsent(color, map.size()) < 0 && map.size() > MAX_PALETTE_SIZE) {
                    return null;
                }
            }
        }
        int[] palette = new int[map.size()];
        for (Int2IntMap.Entry entry : map.int2IntEntrySet()) {
            palette[entry.getIntValue()] = entry.getIntKey();
        }
        return palette;
    }

    private byte[] packIndices(int[] palette) {
        Int2IntOpenHashMap map = new Int2IntOpenHashMap(palette.length);
        map.defaultReturnValue(-1);
        for (int i = 0; i < palette.length; i++) {
            map.put(palette[i], i);
        }
        byte[] data = new byte[size * size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                data[x + y * size] = (byte) map.get(pixels[x][y]);
            }
        }
        return data;
    }

    private int[] flatten() {
        int[] data = new int[size * size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                data[x + y * size] = pixels[x][y];
            }
        }
        return data;
    }

    // ---------- network ----------

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeByte(scaleFactor);
        int[] palette = buildPalette();
        buf.writeBoolean(palette != null);
        if (palette != null) {
            buf.writeVarInt(palette.length);
            for (int color : palette) {
                buf.writeInt(color);
            }
            buf.writeByteArray(packIndices(palette));
        } else {
            buf.writeVarInt(size * size);
            for (int[] column : pixels) {
                for (int color : column) {
                    buf.writeInt(color);
                }
            }
        }
    }

    private static Picture read(RegistryFriendlyByteBuf buf) {
        byte scaleFactor = buf.readByte();
        int size;
        try {
            size = sizeFor(scaleFactor);
        } catch (IllegalArgumentException e) {
            throw new DecoderException("Invalid picture scale " + scaleFactor);
        }
        int[][] pixels = new int[size][size];
        if (buf.readBoolean()) {
            int paletteSize = buf.readVarInt();
            if (paletteSize < 0 || paletteSize > MAX_PALETTE_SIZE) {
                throw new DecoderException("Invalid picture palette size " + paletteSize);
            }
            int[] palette = new int[paletteSize];
            for (int i = 0; i < paletteSize; i++) {
                palette[i] = buf.readInt();
            }
            byte[] data = buf.readByteArray(size * size);
            if (data.length != size * size) {
                throw new DecoderException("Invalid picture data length " + data.length + ", expected " + size * size);
            }
            for (int i = 0; i < data.length; i++) {
                int index = data[i] & 0xFF;
                if (index >= palette.length) {
                    throw new DecoderException("Invalid picture palette index " + index);
                }
                pixels[i % size][i / size] = palette[index];
            }
        } else {
            int count = buf.readVarInt();
            if (count != size * size) {
                throw new DecoderException("Invalid picture data length " + count + ", expected " + size * size);
            }
            for (int i = 0; i < count; i++) {
                pixels[i % size][i / size] = buf.readInt();
            }
        }
        return new Picture(scaleFactor, pixels);
    }

    @Override
    public boolean equals(Object obj) {
        return obj == this || (obj instanceof Picture other && other.scaleFactor == this.scaleFactor && Arrays.deepEquals(other.pixels, this.pixels));
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public String toString() {
        return "Picture[scale=" + scaleFactor + ",size=" + size + "]";
    }
}
