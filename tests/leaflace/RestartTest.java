package leaflace;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.swing.SwingUtilities;
import static leaflace.Words.Key.EXPORT;

/** Exercise persistence with a fresh UI process and a changed system language. */
public final class RestartTest {
    private static void launch(Path home, String language, int expected, int select) throws Exception {
        File java = new File(System.getProperty("java.home"), "bin/java");
        Process process = new ProcessBuilder(java.getPath(), "-ea", "-Djava.awt.headless=true", "-Duser.home=" + home,
                "-cp", System.getProperty("java.class.path"), RestartTest.class.getName(),
                language, Integer.toString(expected), Integer.toString(select)).inheritIO().start();
        if (process.waitFor() != 0) throw new AssertionError("Language restart failed");
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            Path home = Files.createTempDirectory("language");
            launch(home, "ja", 0, 3);
            launch(home, "en", 3, 0);
            launch(home, "zh-Hans-TW", 0, 0);
            return;
        }
        Locale.setDefault(Locale.forLanguageTag(args[0]));
        int expected = Integer.parseInt(args[1]);
        SwingUtilities.invokeAndWait(() -> {
            LeafLace app = new LeafLace();
            assert app.language.getSelectedIndex() == expected;
            Words words = new Words(Words.CODES[expected], Locale.getDefault());
            assert app.export.getText().equals(words.get(EXPORT));
            app.language.setSelectedIndex(Integer.parseInt(args[2]));
        });
    }
}
