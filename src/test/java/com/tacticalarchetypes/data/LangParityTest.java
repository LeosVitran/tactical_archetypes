package com.tacticalarchetypes.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacticalarchetypes.TestResources;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Static validation of every shipped language file: identical key sets, identical placeholder sequences,
 * the owner-requested Arknights-style branch names, the mandatory healing sentence and the removal of the
 * former public names.
 */
class LangParityTest {

    private static final String NS = "tactical_archetypes";
    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d+\\$)?[sd]");

    /** Every locale shipped in the jar. Minecraft falls back to en_us only, so all files are complete. */
    private static final List<String> LOCALES = List.of(
            "en_us", "zh_cn", "zh_tw", "ja_jp", "ko_kr",
            "de_de", "fr_fr", "es_es", "es_mx", "pt_br",
            "ru_ru", "uk_ua", "pl_pl", "it_it", "nl_nl",
            "sv_se", "tr_tr", "id_id", "vi_vn", "th_th", "ar_sa");

    private static final Map<String, String> ENGLISH_NAMES = new LinkedHashMap<>();
    private static final Map<String, String> CHINESE_NAMES = new LinkedHashMap<>();
    private static final Map<String, Integer> TOOLTIP_LINES = new LinkedHashMap<>();

    private static final String FIXED_EN = "Cannot receive external healing (including food and natural regeneration); only attacking restores health.";
    private static final String FIXED_ZH = "无法接受外部治疗（含食物与自然恢复），只能靠攻击回复。";

    private static final List<String> RETIRED_PUBLIC_NAMES = List.of(
            "Crimson Toll", "Shacklebreak", "Runerain", "Sigilward", "Twinsever", "Gravebloom",
            "Arcskip", "Succor Verse", "Wardgift",
            "赤血偿", "裂枷", "符雨", "阵纹壁垒", "回锋", "墓华", "弧跃", "慰语", "赐佑");

    static {
        ENGLISH_NAMES.put("musha", "Soloblade");
        ENGLISH_NAMES.put("liberator", "Liberator");
        ENGLISH_NAMES.put("mystic", "Mystic Caster");
        ENGLISH_NAMES.put("phalanx", "Phalanx Caster");
        ENGLISH_NAMES.put("swordmaster", "Swordmaster");
        ENGLISH_NAMES.put("reaper", "Reaper");
        ENGLISH_NAMES.put("chain", "Chain Caster");
        ENGLISH_NAMES.put("incantation", "Incantation Medic");
        ENGLISH_NAMES.put("guardian", "Guardian");

        CHINESE_NAMES.put("musha", "武者");
        CHINESE_NAMES.put("liberator", "解放者");
        CHINESE_NAMES.put("mystic", "秘术师");
        CHINESE_NAMES.put("phalanx", "阵法术师");
        CHINESE_NAMES.put("swordmaster", "剑豪");
        CHINESE_NAMES.put("reaper", "收割者");
        CHINESE_NAMES.put("chain", "链术师");
        CHINESE_NAMES.put("incantation", "咒愈师");
        CHINESE_NAMES.put("guardian", "守护者");

        TOOLTIP_LINES.put("musha", 4);
        TOOLTIP_LINES.put("liberator", 3);
        TOOLTIP_LINES.put("mystic", 3);
        TOOLTIP_LINES.put("phalanx", 3);
        TOOLTIP_LINES.put("swordmaster", 2);
        TOOLTIP_LINES.put("reaper", 4);
        TOOLTIP_LINES.put("chain", 3);
        TOOLTIP_LINES.put("incantation", 3);
        TOOLTIP_LINES.put("guardian", 3);
    }

    private static JsonObject lang(String code) throws Exception {
        return JsonParser.parseString(TestResources.load("assets/" + NS + "/lang/" + code + ".json")).getAsJsonObject();
    }

    private static Map<String, String> flatten(JsonObject object) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            assertTrue(entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString(),
                    "lang value must be a string: " + entry.getKey());
            out.put(entry.getKey(), entry.getValue().getAsString());
        }
        return out;
    }

    private static List<String> placeholders(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    private static Set<String> expectedKeys() {
        Set<String> keys = new TreeSet<>();
        keys.add("itemGroup." + NS);
        for (String id : ENGLISH_NAMES.keySet()) {
            keys.add("enchantment." + NS + "." + id);
            for (int line = 1; line <= TOOLTIP_LINES.get(id); line++) {
                keys.add("tooltip." + NS + "." + id + "." + line);
            }
        }
        keys.add("tooltip." + NS + ".disabled");
        keys.add("actionbar." + NS + ".mystic.charge");
        keys.add("actionbar." + NS + ".liberator.charge");
        keys.add("actionbar." + NS + ".liberator.ready");
        keys.add("actionbar." + NS + ".liberator.active");
        for (String type : List.of("secondary_slash", "phalanx_burst", "reaper_splash", "chain_bounce")) {
            keys.add("death.attack." + NS + "." + type);
        }
        return keys;
    }

    private static Map<String, Map<String, String>> allLocales() throws Exception {
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        for (String code : LOCALES) {
            all.put(code, flatten(lang(code)));
        }
        return all;
    }

    @Test
    void everyLocaleIsCompleteWithSameKeysAndNoBlankValues() throws Exception {
        Map<String, Map<String, String>> all = allLocales();
        assertEquals(21, all.size(), "21 locales must be shipped");
        Set<String> expected = expectedKeys();
        for (Map.Entry<String, Map<String, String>> locale : all.entrySet()) {
            Map<String, String> values = locale.getValue();
            assertEquals(expected, new TreeSet<>(values.keySet()), locale.getKey() + " key set differs from the canonical set");
            assertEquals(47, values.size(), locale.getKey() + " must contain 47 keys");
            for (String key : values.keySet()) {
                assertFalse(values.get(key).isBlank(), "empty " + locale.getKey() + " value: " + key);
                assertFalse(key.equals(values.get(key)),
                        "translation must not fall back to the raw key in " + locale.getKey() + ": " + key);
            }
        }
    }

    @Test
    void placeholdersMatchEnglishPerKeyForEveryLocale() throws Exception {
        Map<String, Map<String, String>> all = allLocales();
        Map<String, String> en = all.get("en_us");
        for (Map.Entry<String, Map<String, String>> locale : all.entrySet()) {
            for (String key : en.keySet()) {
                String expected = en.get(key);
                String actual = locale.getValue().get(key);
                assertEquals(placeholders(expected), placeholders(actual),
                        "placeholder mismatch for " + locale.getKey() + " / " + key + ": [" + actual + "]");
                assertEquals(countChar(expected, '%'), countChar(actual, '%'),
                        "literal percent escaping mismatch for " + locale.getKey() + " / " + key + ": [" + actual + "]");
            }
        }
        // every enchantment interpolates at least one configurable value somewhere in its tooltip
        for (String id : TOOLTIP_LINES.keySet()) {
            boolean anyPlaceholder = false;
            for (int line = 1; line <= TOOLTIP_LINES.get(id); line++) {
                String key = "tooltip." + NS + "." + id + "." + line;
                anyPlaceholder |= !placeholders(en.get(key)).isEmpty();
            }
            assertTrue(anyPlaceholder, id + " tooltip should interpolate config values");
        }
    }

    private static long countChar(String text, char c) {
        return text.chars().filter(ch -> ch == c).count();
    }

    @Test
    void publicNamesAreTheRequestedArchetypeNames() throws Exception {
        Map<String, Map<String, String>> all = allLocales();
        Map<String, String> en = all.get("en_us");
        Map<String, String> zh = all.get("zh_cn");
        for (String id : ENGLISH_NAMES.keySet()) {
            assertEquals(ENGLISH_NAMES.get(id), en.get("enchantment." + NS + "." + id), "en_us name of " + id);
            assertEquals(CHINESE_NAMES.get(id), zh.get("enchantment." + NS + "." + id), "zh_cn name of " + id);
        }
        assertEquals(9, ENGLISH_NAMES.size());
        assertEquals(ENGLISH_NAMES.keySet(), CHINESE_NAMES.keySet());
        assertEquals(ENGLISH_NAMES.keySet(), TOOLTIP_LINES.keySet());
        // Names are localized in every other locale too (never left as the raw translation key).
        for (Map.Entry<String, Map<String, String>> locale : all.entrySet()) {
            for (String id : ENGLISH_NAMES.keySet()) {
                assertFalse(locale.getValue().get("enchantment." + NS + "." + id).isBlank(),
                        locale.getKey() + " has no name for " + id);
            }
        }
    }

    @Test
    void formerPublicNamesAreGoneFromEveryLocale() throws Exception {
        for (Map<String, String> values : allLocales().values()) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                for (String retired : RETIRED_PUBLIC_NAMES) {
                    assertFalse(entry.getValue().contains(retired),
                            "retired public name '" + retired + "' leaked in " + entry.getKey());
                }
            }
        }
        for (String code : LOCALES) {
            String raw = TestResources.load("assets/" + NS + "/lang/" + code + ".json");
            assertFalse(raw.contains("Arknights") || raw.contains("明日方舟"),
                    code + " must not use the reference work's brand name as a value");
        }
    }

    @Test
    void everyEnchantmentHasBetweenTwoAndFourTooltipLines() throws Exception {
        Map<String, String> en = flatten(lang("en_us"));
        for (Map.Entry<String, Integer> entry : TOOLTIP_LINES.entrySet()) {
            int lines = entry.getValue();
            assertTrue(lines >= 2 && lines <= 4, entry.getKey() + " tooltip line count");
            for (int line = 1; line <= lines; line++) {
                String key = "tooltip." + NS + "." + entry.getKey() + "." + line;
                assertTrue(en.containsKey(key), "missing " + key);
            }
            assertFalse(en.containsKey("tooltip." + NS + "." + entry.getKey() + "." + (lines + 1)),
                    "unexpected extra line for " + entry.getKey());
        }
    }

    @Test
    void healingRestrictionIsPresentAndSharedByMushaAndReaperInEveryLanguage() throws Exception {
        Map<String, Map<String, String>> all = allLocales();
        Map<String, String> en = all.get("en_us");
        Map<String, String> zh = all.get("zh_cn");
        for (String id : List.of("musha", "reaper")) {
            StringBuilder enText = new StringBuilder();
            StringBuilder zhText = new StringBuilder();
            for (int line = 1; line <= TOOLTIP_LINES.get(id); line++) {
                enText.append(en.get("tooltip." + NS + "." + id + "." + line)).append('\n');
                zhText.append(zh.get("tooltip." + NS + "." + id + "." + line)).append('\n');
            }
            assertTrue(enText.toString().contains(FIXED_EN), id + " en tooltip lacks the fixed healing sentence");
            assertTrue(zhText.toString().contains(FIXED_ZH), id + " zh tooltip lacks the fixed healing sentence");
        }
        for (Map.Entry<String, Map<String, String>> locale : all.entrySet()) {
            Map<String, String> values = locale.getValue();
            String mushaLine = values.get("tooltip." + NS + ".musha.3");
            String reaperLine = values.get("tooltip." + NS + ".reaper.3");
            assertEquals(mushaLine, reaperLine, locale.getKey() + " must give both fasting archetypes the same restriction");
            assertTrue(mushaLine.length() >= 20, locale.getKey() + " healing restriction looks untranslated");
            for (String id : ENGLISH_NAMES.keySet()) {
                if (id.equals("musha") || id.equals("reaper")) {
                    continue;
                }
                for (int line = 1; line <= TOOLTIP_LINES.get(id); line++) {
                    assertFalse(values.get("tooltip." + NS + "." + id + "." + line).contains(mushaLine),
                            locale.getKey() + " wrongly promises the healing block on " + id);
                }
            }
        }
    }

    @Test
    void actionBarAndDeathMessageKeysArePresentInEveryLocale() throws Exception {
        Set<String> deathKeys = new LinkedHashSet<>();
        for (String type : List.of("secondary_slash", "phalanx_burst", "reaper_splash", "chain_bounce")) {
            deathKeys.add("death.attack." + NS + "." + type);
        }
        for (Map.Entry<String, Map<String, String>> locale : allLocales().entrySet()) {
            Map<String, String> values = locale.getValue();
            assertEquals("%s  %s", values.get("actionbar." + NS + ".mystic.charge"),
                    locale.getKey() + " action bar format");
            assertEquals("%s  +%s%% (%s/%s)", values.get("actionbar." + NS + ".liberator.charge"),
                    locale.getKey() + " liberator charge bar format");
            assertEquals("%s  +%s%% (%s/%s) \u2605", values.get("actionbar." + NS + ".liberator.ready"),
                    locale.getKey() + " liberator ready bar format");
            assertEquals("%s  +%s%% (%ss)", values.get("actionbar." + NS + ".liberator.active"),
                    locale.getKey() + " liberator active bar format");
            for (String key : deathKeys) {
                assertEquals(List.of("%1$s", "%2$s"), placeholders(values.get(key)),
                        locale.getKey() + " death message placeholders for " + key);
                assertFalse(values.get(key).isBlank(), locale.getKey() + " has blank " + key);
            }
        }
    }
}
