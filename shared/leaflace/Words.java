package leaflace;

import java.util.Locale;

/** Keep message keys in UI state so changing the language also translates pending feedback. */
public final class Words {
    public enum Key {
        AUTO("Auto", "自动", "自動", "自動"),
        LANGUAGE("Language", "语言", "語言", "言語"),
        INTRO("Pair front and back scans in page order.", "将正反面扫描件按页配对。",
                "將正反面掃描檔依頁序配對。", "表面と裏面のスキャンをページ順に組み合わせます。"),
        PICK_FRONTS("Choose fronts", "选择正面", "選取正面", "表面を選択"),
        PICK_BACKS("Choose backs", "选择反面", "選取反面", "裏面を選択"),
        FRONTS("Fronts", "正面", "正面", "表面"),
        BACKS("Backs", "反面", "反面", "裏面"),
        REVERSE("Reverse order of backs", "反面倒序排列", "反面倒序排列", "裏面を逆順にする"),
        PREVIEW("Page order", "页序预览", "頁序預覽", "ページ順"),
        EMPTY("Choose both sets of scans to preview the pairs.", "选好正反面扫描件后，即可预览配对结果。",
                "選好正反面掃描檔後，即可預覽配對結果。", "表面と裏面を選ぶと、組み合わせを確認できます。"),
        PAGES("{n} pages", "{n} 页", "{n} 頁", "{n} ページ"),
        EXPORT("Export ZIP", "导出 ZIP", "匯出 ZIP", "ZIP を書き出す"),
        METADATA("The ZIP keeps embedded image metadata.", "ZIP 中的图片会保留内嵌元数据。",
                "ZIP 中的圖片會保留內嵌的中繼資料。", "画像に埋め込まれたメタデータも ZIP に残ります。"),
        CHECKING("Checking scans…", "正在检查扫描件…", "正在檢查掃描檔…", "スキャンを確認中…"),
        WRITING("Writing ZIP…", "正在写入 ZIP…", "正在寫入 ZIP…", "ZIP を書き出し中…"),
        SAVED("ZIP saved.", "ZIP 已保存。", "ZIP 已儲存。", "ZIP を保存しました。"),
        MISMATCH("Choose the same number of fronts and backs.", "请选择相同数量的正面和反面。",
                "請選取相同數量的正面和反面。", "表面と裏面の枚数を揃えてください。"),
        AMBIGUOUS("Some filenames have the same sort order. Rename them and choose again.",
                "部分文件名排序相同，请改名后重新选择。", "部分檔名排序相同，請重新命名後再選取。",
                "順序を判別できないファイルがあります。名前を変えて選び直してください。"),
        INVALID("Choose valid JPEG or PNG files with matching extensions.",
                "请选择扩展名与内容相符的有效 JPEG 或 PNG 文件。", "請選取副檔名與內容相符的有效 JPEG 或 PNG 檔案。",
                "拡張子と内容が一致する有効な JPEG または PNG を選んでください。"),
        LIMIT("Limit of 500 files per side, 100 MiB per file and 2 GiB total.",
                "正反面各限 500 个文件，单个不超过 100 MiB，合计不超过 2 GiB。",
                "正反面各限 500 個檔案，單檔上限 100 MiB，合計上限 2 GiB。",
                "表裏それぞれ 500 枚、1 ファイル 100 MiB、合計 2 GiB までです。"),
        READ_ERROR("Couldn’t read a scan. Choose the files again.", "无法读取扫描件，请重新选择文件。",
                "無法讀取掃描檔，請重新選取檔案。", "読み込めません。ファイルを選び直してください。"),
        WRITE_ERROR("Couldn’t save the ZIP. Check free space or choose another folder.",
                "无法保存 ZIP，请检查剩余空间或选择其他文件夹。", "無法儲存 ZIP，請檢查可用空間或選取其他資料夾。",
                "ZIP を保存できません。空き容量を確認するか、保存先を変えてください。"),
        EXISTS("File already exists. Choose a new name.", "文件已存在，请换个名称。",
                "檔案已存在，請改用其他名稱。", "同名のファイルがあります。別の名前を指定してください。"),
        DUPLICATE("A scan was selected twice. Choose each file only once.", "扫描件重复，每个文件只能选择一次。",
                "掃描檔重複，每個檔案只能選取一次。", "ファイルが重複しています。一度だけ選んでください。"),
        ZIP("ZIP archive", "ZIP 压缩包", "ZIP 壓縮檔", "ZIP ファイル"),
        IMAGES("JPEG and PNG images", "JPEG 和 PNG 图片", "JPEG 與 PNG 圖片", "JPEG と PNG 画像");

        private final String[] text;

        Key(String en, String simplified, String traditional, String ja) {
            text = new String[]{en, simplified, traditional, ja};
        }
    }

    public static final String[] CODES = {"auto", "en", "zh-CN", "zh-TW", "ja"};
    private final int language;

    public Words(String choice, Locale system) {
        String code = "auto".equals(choice) ? systemCode(system) : choice;
        int index = 0;
        for (int i = 1; i < CODES.length; i++) {
            if (CODES[i].equals(code)) index = i - 1;
        }
        language = index;
    }

    private static String systemCode(Locale locale) {
        if (locale == null) return "en";
        if ("ja".equals(locale.getLanguage())) return "ja";
        if (!"zh".equals(locale.getLanguage())) return "en";
        String script = locale.getScript();
        if ("Hant".equals(script)) return "zh-TW";
        if ("Hans".equals(script)) return "zh-CN";
        if (!script.isEmpty()) return "en";
        String region = locale.getCountry();
        return "TW".equals(region) || "HK".equals(region) || "MO".equals(region) ? "zh-TW" : "zh-CN";
    }

    public String get(Key key) { return key.text[language]; }

    public String[] labels() {
        return new String[]{get(Key.AUTO), "English", "简体中文", "繁體中文", "日本語"};
    }
}
