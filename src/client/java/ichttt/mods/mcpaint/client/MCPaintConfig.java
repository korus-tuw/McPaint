package ichttt.mods.mcpaint.client;

import ichttt.mods.mcpaint.MCPaint;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Client settings, stored in {@code config/mcpaint-client.properties}. They are read once when the client starts.
 * <p>
 * The file is created with the default values and their explanations if it does not exist.
 */
public final class MCPaintConfig {
    /**
     * True if stamps should set the picture directly instead of opening the GUI.
     */
    public static volatile boolean directApplyStamp = false;
    /**
     * True to allow McPaint to optimize the draw calls of pictures in the background to improve performance in the long run.
     */
    public static volatile boolean optimizePictures = true;
    /**
     * How far away the paint on blocks is rendered at most. 64 to 256.
     */
    public static volatile int maxPaintRenderDistance = 128;
    /**
     * If enabled, mipmaps (smaller versions of the pictures) are used for far away blocks. Can improve speed and image
     * stability, but could also make images more blurry at a distance or cause micro lags. Somewhat experimental.
     */
    public static volatile boolean enableMipMaps = false;
    /**
     * The fraction of the rectangle count of the next bigger mip level a mip level may have to still be used
     * (it is drawn instead of the bigger one only if it is simpler). 0.0 to 1.0.
     */
    public static volatile double maxMipSize = 0.8D;
    /**
     * How much all color channels may differ in total for rectangles to be merged as one in a mip level; multiplied
     * by the mip level. Higher values improve performance, but reduce color clarity. 0 to 50.
     */
    public static volatile int maxTotalColorDiffPerMip = 6;
    /**
     * How much a single color channel may differ for rectangles to be merged as one in a mip level; multiplied by the
     * mip level. 0 to 20.
     */
    public static volatile int maxSingleColorDiffPerMip = 4;

    private static final String FILE_NAME = "mcpaint-client.properties";

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        Properties properties = new Properties();
        if (!Files.exists(file)) {
            writeDefaults(file);
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            MCPaint.LOGGER.error("Could not read the config file {}", file, e);
        }
        directApplyStamp = bool(properties, "directApplyStamp", directApplyStamp);
        optimizePictures = bool(properties, "optimizePictures", optimizePictures);
        maxPaintRenderDistance = integer(properties, "maxPaintRenderDistance", maxPaintRenderDistance, 64, 256);
        enableMipMaps = bool(properties, "enableMipMaps", enableMipMaps);
        maxMipSize = decimal(properties, "maxMipSize", maxMipSize, 0D, 1D);
        maxTotalColorDiffPerMip = integer(properties, "maxTotalColorDiffPerMip", maxTotalColorDiffPerMip, 0, 50);
        maxSingleColorDiffPerMip = integer(properties, "maxSingleColorDiffPerMip", maxSingleColorDiffPerMip, 0, 20);
        MCPaint.LOGGER.debug("Loaded client config from {}", file);
    }

    private static void writeDefaults(Path file) {
        String text = """
                # Mc Paint - client settings.
                # Changes are applied when the game is started.

                # True if stamps should set the picture directly instead of opening the GUI
                directApplyStamp=false

                # True to allow McPaint to optimize the draw calls of pictures in the background to improve performance in the long run
                optimizePictures=true

                # How far away the paint on blocks is rendered at most (64 to 256)
                maxPaintRenderDistance=128

                # If enabled, mipmaps (smaller versions of the pictures) are used for far away blocks.
                # Can improve speed and image stability, but could also make images more blurry at a distance or cause micro lags.
                # Somewhat experimental
                enableMipMaps=false

                # The fraction of the rectangle count of the next bigger mip level a mip level may have to still be used
                # (it is drawn instead of the bigger one only if it is simpler), 0.0 to 1.0
                maxMipSize=0.8

                # How much all color channels may differ in total for rectangles to be merged as one in a mip level
                # (multiplied by the mip level). Higher values improve performance, but reduce color clarity. 0 to 50
                maxTotalColorDiffPerMip=6

                # How much a single color channel may differ for rectangles to be merged as one in a mip level
                # (multiplied by the mip level). 0 to 20
                maxSingleColorDiffPerMip=4
                """;
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            MCPaint.LOGGER.error("Could not write the default config file {}", file, e);
        }
    }

    private static boolean bool(Properties properties, String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> {
                MCPaint.LOGGER.warn("Invalid value '{}' for config entry '{}', using {}", value, key, defaultValue);
                yield defaultValue;
            }
        };
    }

    private static int integer(Properties properties, String key, int defaultValue, int min, int max) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < min || parsed > max) {
                MCPaint.LOGGER.warn("Value {} for config entry '{}' is out of range ({} to {}), using {}", parsed, key, min, max, defaultValue);
                return defaultValue;
            }
            return parsed;
        } catch (NumberFormatException e) {
            MCPaint.LOGGER.warn("Invalid value '{}' for config entry '{}', using {}", value, key, defaultValue);
            return defaultValue;
        }
    }

    private static double decimal(Properties properties, String key, double defaultValue, double min, double max) {
        String value = properties.getProperty(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            double parsed = Double.parseDouble(value.trim());
            if (parsed < min || parsed > max) {
                MCPaint.LOGGER.warn("Value {} for config entry '{}' is out of range ({} to {}), using {}", parsed, key, min, max, defaultValue);
                return defaultValue;
            }
            return parsed;
        } catch (NumberFormatException e) {
            MCPaint.LOGGER.warn("Invalid value '{}' for config entry '{}', using {}", value, key, defaultValue);
            return defaultValue;
        }
    }

    private MCPaintConfig() {
    }
}
