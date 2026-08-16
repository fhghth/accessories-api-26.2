package yuboobo.accessories.api.config;

import java.util.List;
import java.util.Objects;

/**
 * Lightweight typed configuration value backed by a JSON config file.
 *
 * <p>Values are read once when the owning {@link ConfigFile} is loaded and can be
 * changed at runtime through {@link #set(Object)}.
 *
 * @param <T> the value type (Boolean, Integer, String or List&lt;String&gt;)
 */
public final class ConfigValue<T> {

	private final String key;
	private final T defaultValue;
	private final ValueType type;
	private final int min;
	private final int max;
	private final List<String> allowed;
	private T value;

	ConfigValue(String key, T defaultValue, ValueType type, int min, int max,
				List<String> allowed) {
		this.key = key;
		this.defaultValue = Objects.requireNonNull(defaultValue);
		this.type = type;
		this.min = min;
		this.max = max;
		this.allowed = allowed;
		this.value = this.defaultValue;
	}

	public T get() {
		return this.value;
	}

	public void set(T value) {
		this.value = value;
	}

	public T getDefault() {
		return this.defaultValue;
	}

	public String getKey() {
		return this.key;
	}

	ValueType getType() {
		return this.type;
	}

	int getMin() {
		return this.min;
	}

	int getMax() {
		return this.max;
	}

	List<String> getAllowed() {
		return this.allowed;
	}

	enum ValueType {
		BOOLEAN,
		INTEGER,
		STRING,
		STRING_LIST
	}
}
