package yuboobo.accessories.api.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;

import net.fabricmc.loader.api.FabricLoader;

import yuboobo.accessories.api.AccessoriesConstants;

/**
 * Minimal JSON-backed config file written to {@code config/accessories-api/<name>.json}.
 *
 * <p>On first load the file is created with all default values. Later loads merge
 * existing entries with defaults, so newly added keys are back-filled automatically.
 * Values out of range or not in the allowed set fall back to their defaults.
 */
public final class ConfigFile {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type STRING_LIST_TYPE = new TypeToken<List<String>>() {
	}.getType();

	private final String name;
	private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();
	private JsonObject data;
	private boolean missing = true;

	private ConfigFile(String name) {
		this.name = name;
	}

	/**
	 * Creates (or loads) the config file {@code config/accessories-api/<name>.json}.
	 */
	public static ConfigFile of(String name) {
		ConfigFile file = new ConfigFile(name);
		file.load();
		return file;
	}

	public ConfigValue<Boolean> bool(String key, boolean defaultValue) {
		return this.register(
			new ConfigValue<>(key, defaultValue, ConfigValue.ValueType.BOOLEAN, 0, 0, List.of()));
	}

	public ConfigValue<Integer> integer(String key, int defaultValue, int min, int max) {
		return this.register(
			new ConfigValue<>(key, defaultValue, ConfigValue.ValueType.INTEGER, min, max, List.of()));
	}

	public ConfigValue<String> string(String key, String defaultValue, List<String> allowed) {
		return this.register(
			new ConfigValue<>(key, defaultValue, ConfigValue.ValueType.STRING, 0, 0, allowed));
	}

	public ConfigValue<String> string(String key, String defaultValue) {
		return this.string(key, defaultValue, List.of());
	}

	public ConfigValue<List<String>> stringList(String key, List<String> defaultValue) {
		return this.register(
			new ConfigValue<>(key, defaultValue, ConfigValue.ValueType.STRING_LIST, 0, 0, List.of()));
	}

	/**
	 * Saves the current values back to disk. Only writes the file when it is missing
	 * or contained unknown/invalid entries that were corrected.
	 */
	public void save() {
		if (!this.missing && this.data != null) {
			for (ConfigValue<?> value : this.values.values()) {
				if (!this.data.has(value.getKey())) {
					this.missing = true;
					break;
				}
			}
		}

		if (!this.missing) {
			return;
		}

		JsonObject out = new JsonObject();

		for (ConfigValue<?> value : this.values.values()) {
			Object current = value.get();

			switch (value.getType()) {
				case BOOLEAN -> out.addProperty(value.getKey(), (Boolean) current);
				case INTEGER -> out.addProperty(value.getKey(), (Integer) current);
				case STRING -> out.addProperty(value.getKey(), (String) current);
				case STRING_LIST -> {
					JsonArray array = new JsonArray();
					((List<?>) current).forEach(entry -> array.add(new JsonPrimitive((String) entry)));
					out.add(value.getKey(), array);
				}
			}
		}

		try {
			Files.createDirectories(this.path().getParent());
			Writer writer = Files.newBufferedWriter(this.path(), StandardCharsets.UTF_8);
			GSON.toJson(out, writer);
			writer.close();
			this.missing = false;
		} catch (IOException exception) {
			AccessoriesConstants.LOGGER.error("Failed to save config file {}",
				this.path(), exception);
		}
	}

	private <T> ConfigValue<T> register(ConfigValue<T> value) {
		this.values.put(value.getKey(), value);

		if (this.data != null && this.data.has(value.getKey())) {
			JsonElement element = this.data.get(value.getKey());
			readElement(value, element);
		}
		return value;
	}

	@SuppressWarnings("unchecked")
	private static <T> void readElement(ConfigValue<T> value, JsonElement element) {
		try {
			switch (value.getType()) {
				case BOOLEAN -> {
					if (element.isJsonPrimitive()) {
						value.set((T) Boolean.valueOf(element.getAsBoolean()));
					}
				}
				case INTEGER -> {
					if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
						int read = element.getAsInt();
						value.set((T) Integer.valueOf(
							Math.max(value.getMin(), Math.min(value.getMax(), read))));
					}
				}
				case STRING -> {
					if (element.isJsonPrimitive()) {
						String read = element.getAsString();
						value.set((T) (value.getAllowed().isEmpty() || value.getAllowed().contains(read)
							? read : value.getDefault()));
					}
				}
				case STRING_LIST -> {
					if (element.isJsonArray()) {
						List<String> read = GSON.fromJson(element, STRING_LIST_TYPE);
						value.set((T) (read == null ? value.getDefault() : read));
					}
				}
			}
		} catch (IllegalStateException | NumberFormatException exception) {
			value.set(value.getDefault());
		}
	}

	private void load() {
		Path path = this.path();

		if (!Files.isRegularFile(path)) {
			return;
		}

		try {
			Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
			JsonElement element = GSON.fromJson(reader, JsonElement.class);
			reader.close();
			this.data = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
			this.missing = this.data == null;
		} catch (IOException | JsonParseException exception) {
			AccessoriesConstants.LOGGER.error("Failed to load config file {}, using defaults",
				path, exception);
			this.data = null;
			this.missing = true;
		}
	}

	private Path path() {
		return FabricLoader.getInstance().getConfigDir()
			.resolve(AccessoriesConstants.MOD_ID).resolve(this.name + ".json");
	}
}
