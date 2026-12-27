package com.model90.metronome;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The texts of the user interface in one language. The English text doubles as the key, except for a few that have a
 * name. Only English and the language in use are loaded.
 */
public final class Texts {

    /** Code, own name and English name of every language, in the order of the language list. */
    public static final String[][] LANGUAGES = {
        {"en", "English", "English"},
        {"es", "Español", "Spanish"},
        {"pt", "Português", "Portuguese"},
        {"hi", "हिन्दी", "Hindi"},
        {"id", "Bahasa Indonesia", "Indonesian"},
        {"ar", "العربية", "Arabic"},
        {"fr", "Français", "French"},
        {"ru", "Русский", "Russian"},
        {"tr", "Türkçe", "Turkish"},
        {"vi", "Tiếng Việt", "Vietnamese"},
        {"de", "Deutsch", "German"},
        {"fil", "Filipino", "Filipino"},
        {"bn", "বাংলা", "Bengali"},
        {"th", "ไทย", "Thai"},
        {"ja", "日本語", "Japanese"},
        {"ko", "한국어", "Korean"},
        {"it", "Italiano", "Italian"},
        {"ur", "اردو", "Urdu"},
        {"pl", "Polski", "Polish"},
        {"zh-Hant", "繁體中文", "Chinese (Traditional)"},
        {"fa", "فارسی", "Persian"},
        {"ms", "Bahasa Melayu", "Malay"},
        {"uk", "Українська", "Ukrainian"},
        {"zh-Hans", "简体中文", "Chinese (Simplified)"},
        {"mr", "मराठी", "Marathi"},
        {"te", "తెలుగు", "Telugu"},
        {"ta", "தமிழ்", "Tamil"},
        {"nl", "Nederlands", "Dutch"},
        {"ro", "Română", "Romanian"},
        {"sw", "Kiswahili", "Swahili"},
        {"gu", "ગુજરાતી", "Gujarati"},
        {"kn", "ಕನ್ನಡ", "Kannada"},
        {"pa", "ਪੰਜਾਬੀ", "Punjabi"},
        {"ml", "മലയാളം", "Malayalam"},
        {"my", "မြန်မာ", "Burmese"},
        {"el", "Ελληνικά", "Greek"},
        {"cs", "Čeština", "Czech"},
        {"hu", "Magyar", "Hungarian"},
        {"sv", "Svenska", "Swedish"},
        {"am", "አማርኛ", "Amharic"},
        {"ne", "नेपाली", "Nepali"},
        {"kk", "Қазақ тілі", "Kazakh"},
        {"he", "עברית", "Hebrew"},
        {"az", "Azərbaycan", "Azerbaijani"},
        {"si", "සිංහල", "Sinhala"},
        {"km", "ខ្មែរ", "Khmer"},
        {"sr", "Српски", "Serbian"},
        {"bg", "Български", "Bulgarian"},
        {"da", "Dansk", "Danish"},
        {"fi", "Suomi", "Finnish"},
        {"sk", "Slovenčina", "Slovak"},
        {"no", "Norsk", "Norwegian"},
        {"hr", "Hrvatski", "Croatian"},
        {"ca", "Català", "Catalan"},
        {"zu", "isiZulu", "Zulu"},
        {"af", "Afrikaans", "Afrikaans"},
        {"ka", "ქართული", "Georgian"},
        {"sq", "Shqip", "Albanian"},
        {"ky", "Кыргызча", "Kyrgyz"},
        {"lo", "ລາວ", "Lao"},
        {"lt", "Lietuvių", "Lithuanian"},
        {"mn", "Монгол", "Mongolian"},
        {"hy", "Հայերեն", "Armenian"},
        {"sl", "Slovenščina", "Slovenian"},
        {"be", "Беларуская", "Belarusian"},
        {"lv", "Latviešu", "Latvian"},
        {"mk", "Македонски", "Macedonian"},
        {"gl", "Galego", "Galician"},
        {"et", "Eesti", "Estonian"},
        {"eu", "Euskara", "Basque"},
        {"is", "Íslenska", "Icelandic"},
        {"rm", "Rumantsch", "Romansh"},
    };

    private static final String TAG = "Texts";
    private static final List<String> RIGHT_TO_LEFT = Arrays.asList("ar", "ur", "fa", "he");

    public final String language;
    public final boolean rightToLeft;
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, String> help = new HashMap<>();
    private final Map<String, String> privacy = new HashMap<>();

    /** Loads a language; anything it lacks stays English. */
    public Texts(Context context, String language) {
        this.language = language;
        rightToLeft = RIGHT_TO_LEFT.contains(language);
        try {
            JSONObject keys = read(context, "keys");
            add(keys, read(context, "en"));
            if (!language.equals("en")) add(keys, read(context, language));
        } catch (IOException | JSONException e) {
            Log.e(TAG, "Cannot read the texts for " + language, e);
        }
    }

    private static JSONObject read(Context context, String name) throws IOException, JSONException {
        try (InputStream in = context.getAssets().open("texts/" + name + ".json")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(32768);
            byte[] buffer = new byte[8192];
            for (int count = in.read(buffer); count > 0; count = in.read(buffer)) out.write(buffer, 0, count);
            return new JSONObject(out.toString("UTF-8"));
        }
    }

    private void add(JSONObject keys, JSONObject values) throws JSONException {
        add(texts, keys.getJSONArray("text"), values.getJSONArray("text"));
        add(help, keys.getJSONArray("help"), values.getJSONArray("help"));
        add(privacy, keys.getJSONArray("privacy"), values.getJSONArray("privacy"));
    }

    private static void add(Map<String, String> target, JSONArray keys, JSONArray values) throws JSONException {
        for (int i = 0; i < keys.length(); i++) {
            String value = values.getString(i);
            if (!value.isEmpty()) target.put(keys.getString(i), value);
        }
    }

    public String get(String key) {
        String text = texts.get(key);
        return text != null ? text : key;
    }

    /** The text with the placeholder {@code {name}} replaced. */
    public String get(String key, String name, Object value) {
        return get(key).replace("{" + name + "}", String.valueOf(value));
    }

    /** An item of the help pages; may contain {@code <strong>} tags. */
    public String help(String item) {
        return help.get(item);
    }

    /** A paragraph of the privacy policy; may contain {@code <strong>} tags. */
    public String privacy(String item) {
        return privacy.get(item);
    }

    /* ---------------------------------------------------------------------- choosing a language */

    /** The chosen language if there is one, otherwise the first language of the system the app speaks. */
    public static String resolve(String chosen, Iterable<Locale> system) {
        if (chosen != null && isAvailable(chosen)) return chosen;
        for (Locale locale : system) {
            String code = codeOf(locale);
            if (isAvailable(code)) return code;
        }
        return "en";
    }

    private static boolean isAvailable(String code) {
        for (String[] language : LANGUAGES) {
            if (language[0].equals(code)) return true;
        }
        return false;
    }

    private static String codeOf(Locale locale) {
        String code = locale.getLanguage();
        switch (code) {
            case "zh": {
                String script = locale.getScript();
                String country = locale.getCountry();
                boolean traditional = script.equals("Hant")
                    || (script.isEmpty() && Arrays.asList("TW", "HK", "MO").contains(country));
                return traditional ? "zh-Hant" : "zh-Hans";
            }
            // Locale reports some languages under their former codes
            case "iw": return "he";
            case "in": return "id";
            case "tl": return "fil";
            case "nb":
            case "nn": return "no";
            default: return code;
        }
    }
}
