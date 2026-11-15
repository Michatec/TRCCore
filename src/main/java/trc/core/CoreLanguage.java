package trc.core;

import trc.core.platform.TRCPlatform;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.jetbrains.annotations.NotNull;

public final class CoreLanguage {
    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private static final String FALLBACK_LANGUAGE = "en_us";

    private static final Pattern LANGUAGE_CODE = Pattern.compile("[a-z0-9_]{2,16}");

    private static final Map<String, Map<String, String>> files = new ConcurrentHashMap<>();

    public static @NotNull String get(String language, @NotNull String key, @NotNull String fallback) {
        String translated = file(language).get(key);
        if (translated != null) return translated;

        translated = file(FALLBACK_LANGUAGE).get(key);
        return translated != null ? translated : fallback;
    }

    private static @NotNull Map<String, String> file(String language) {
        if (language == null) return Map.of();

        String code = language.toLowerCase(java.util.Locale.ROOT);

        if (!LANGUAGE_CODE.matcher(code).matches()) return Map.of();

        Map<String, String> known = files.get(code);
        if (known != null) return known;

        Optional<Map<String, String>> read = read(code);
        read.ifPresent(map -> files.put(code, map));

        return read.orElse(Map.of());
    }

    private static @NotNull Optional<Map<String, String>> read(@NotNull String code) {
        try {
            Optional<InputStream> resource = TRCPlatform.services().openResource(
                    TRCCore.MOD_ID, "assets/" + TRCCore.MOD_ID + "/lang/" + code + ".json");
            if (resource.isEmpty()) return Optional.empty();

            try (InputStream stream = resource.get(); Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                Map<String, String> map = GSON.fromJson(reader, MAP_TYPE);
                return Optional.of(map == null ? Map.of() : Map.copyOf(map));
            }
        } catch (Exception e) {
            TRCLog.CORE.warn("Could not read Core's lang file {}: {}", code, e.getMessage());
            return Optional.of(Map.of());
        }
    }

    private CoreLanguage() {}
}