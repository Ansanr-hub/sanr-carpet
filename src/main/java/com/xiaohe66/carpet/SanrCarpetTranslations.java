package com.xiaohe66.carpet;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 把 assets/sanr-carpet/lang/*.json 提供给 Carpet。
 *
 * Carpet 不读 Minecraft 的标准语言文件，而是通过
 * CarpetExtension.canHasTranslations(lang) 拿规则名/描述。
 * 不实现这个接口，parseSettingsClass 会抛
 *   NullPointerException: No language key provided for carpet.rule.xxx.desc
 */
public final class SanrCarpetTranslations {

    private static final String LANGUAGE_ROOT = "/assets/sanr-carpet/lang/";
    private static final Map<String, String> ENGLISH = load("en_us.json");
    private static final Map<String, String> CHINESE = load("zh_cn.json");

    private SanrCarpetTranslations() {
    }

    public static Map<String, String> get(String lang) {
        String value = lang == null ? "" : lang.toLowerCase(Locale.ROOT);
        if (value.equals("zh_cn") || value.equals("zh_ch") || value.startsWith("zh_")) {
            return CHINESE;
        }
        return ENGLISH;
    }

    private static Map<String, String> load(String file) {
        Map<String, String> result = new LinkedHashMap<>();
        try (InputStream in = SanrCarpetTranslations.class.getResourceAsStream(LANGUAGE_ROOT + file)) {
            if (in == null) {
                return result;
            }
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                JsonElement v = entry.getValue();
                if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) {
                    result.put(entry.getKey(), v.getAsString());
                }
            }
        } catch (Throwable ignored) {
            // 语言文件缺失时返回空表，Carpet 会退回规则名本身，不至于崩游戏
        }
        return result;
    }
}
