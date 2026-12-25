package leaflace;

import java.util.Arrays;
import java.util.Locale;
import static leaflace.Words.Key.*;

public final class WordsTest {
    public static void main(String[] args) {
        Words english = new Words("en", Locale.JAPAN);
        assert Arrays.equals(Words.CODES, new String[]{"auto", "en", "zh-CN", "zh-TW", "ja"});
        assert Arrays.equals(english.labels(), new String[]{"Auto", "English", "简体中文", "繁體中文", "日本語"});
        assert english.get(EXPORT).equals("Export ZIP");
        String[] exports = {"Export ZIP", "导出 ZIP", "匯出 ZIP", "ZIP を書き出す"};
        for (int i = 1; i < Words.CODES.length; i++) {
            Words words = new Words(Words.CODES[i], Locale.FRANCE);
            assert words.get(EXPORT).equals(exports[i - 1]);
            assert words.labels()[0].equals(words.get(AUTO));
            assert words.get(PAGES).contains("{n}");
            for (Words.Key key : Words.Key.values()) {
                String text = words.get(key);
                assert !text.trim().isEmpty() : key;
                assert key == PAGES || !text.contains("{") : key;
                if (i > 1) assert !text.equals(english.get(key)) : key;
            }
        }
        checkAuto("en", "en-US", "de-CH", "und", "ko-KR", "fr-JP");
        checkAuto("zh-CN", "zh", "zh-CN", "zh-SG");
        checkAuto("zh-TW", "zh-TW", "zh-HK", "zh-MO");
        checkAuto("ja", "ja", "ja-JP");
        checkAuto("zh-TW", "zh-Hant", "zh-Hant-CN", "zh-Hant-SG");
        checkAuto("zh-CN", "zh-Hans", "zh-Hans-TW", "zh-Hans-HK");
        checkAuto("en", "zh-Latn", "zh-Latn-TW", "ko-Hant");
        assert new Words("auto", null).get(EXPORT).equals(english.get(EXPORT));
        assert new Words("es", Locale.JAPAN).get(EXPORT).equals(english.get(EXPORT));
    }

    private static void checkAuto(String expectedCode, String... tags) {
        Words expected = new Words(expectedCode, Locale.ROOT);
        for (String tag : tags) {
            Words actual = new Words("auto", Locale.forLanguageTag(tag));
            for (Words.Key key : Words.Key.values()) {
                assert actual.get(key).equals(expected.get(key)) : tag + " " + key;
            }
        }
    }
}
