package leaflace;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.InputEvent;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.imageio.ImageIO;
import javax.swing.*;
import static java.awt.event.KeyEvent.*;
import static leaflace.Words.Key.*;

/** Run on an isolated Xvfb desktop. All user input goes through Robot. */
public final class RobotTest {
    private static Robot robot;
    private static LeafLace app;
    private static JFrame frame;

    private static <T> T ui(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private static void await(Callable<Boolean> condition, String description) throws Exception {
        for (int i = 0; i < 160; i++) {
            robot.waitForIdle();
            if (ui(condition)) return;
            robot.delay(40);
        }
        throw new AssertionError(description);
    }

    private static void shot(Path file) throws Exception {
        robot.waitForIdle();
        robot.delay(180);
        ImageIO.write(robot.createScreenCapture(ui(frame::getBounds)), "png", file.toFile());
    }

    private static void click(Component control) throws Exception {
        Point center = ui(() -> {
            Point p = control.getLocationOnScreen();
            p.translate(control.getWidth() / 2, control.getHeight() / 2);
            return p;
        });
        robot.mouseMove(center.x, center.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    private static void key(int code) {
        robot.keyPress(code);
        robot.keyRelease(code);
    }

    private static void shortcut(int code) {
        robot.keyPress(VK_CONTROL);
        key(code);
        robot.keyRelease(VK_CONTROL);
    }

    private static String batch(Path fixtures, String prefix) {
        StringJoiner paths = new StringJoiner(" ");
        for (int n : new int[]{10, 4, 1, 3, 5, 2}) {
            paths.add("\"" + fixtures.resolve(prefix + n + ".png") + "\"");
        }
        return paths.toString();
    }

    private static JTextField fileNameIn(Container parent) {
        for (Component c : parent.getComponents()) {
            if (!c.isShowing()) continue;
            if (c instanceof JTextField && ((JTextField) c).isEditable()) return (JTextField) c;
            if (c instanceof Container) {
                JTextField editor = fileNameIn((Container) c);
                if (editor != null) return editor;
            }
        }
        return null;
    }

    // Use the chooser's own file-name editor and multi-file syntax, including paths with spaces.
    private static void choose(String paths, boolean multi) throws Exception {
        KeyboardFocusManager keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        await(() -> keyboard.getActiveWindow() instanceof JDialog && fileNameIn(keyboard.getActiveWindow()) != null,
                "No file chooser");
        JTextField editor = ui(() -> fileNameIn(keyboard.getActiveWindow()));
        click(editor);
        await(editor::isFocusOwner, "File name field did not gain focus");
        JFileChooser picker = ui(() -> (JFileChooser) SwingUtilities.getAncestorOfClass(JFileChooser.class, editor));
        assert picker != null && ui(picker::isMultiSelectionEnabled) == multi;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(paths), null);
        shortcut(VK_A);
        shortcut(VK_V);
        await(() -> editor.getText().equals(paths), "File names not pasted");
        key(VK_ENTER);
        await(() -> !picker.isShowing() && frame.isActive() && app.fronts.isEnabled(), "Chooser or worker still open");
    }

    private static void language(int selection) throws Exception {
        click(app.language);
        await(app.language::isPopupVisible, "Language menu missing");
        key(VK_HOME);
        for (int i = 0; i < selection; i++) key(VK_DOWN);
        key(VK_ENTER);
        await(() -> !app.language.isPopupVisible() && app.language.getSelectedIndex() == selection,
                "Cannot choose " + Words.CODES[selection]);
    }

    private static void verify(Path archive, Path fixtures) throws Exception {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            int[] suffixes = {1, 2, 3, 4, 5, 10};
            for (int page = 1; page <= 12; page++) {
                ZipEntry entry = zip.getNextEntry();
                assert entry != null && String.format(Locale.ROOT, "%04d.png", page).equals(entry.getName());
                boolean front = page % 2 == 1;
                int index = front ? (page - 1) / 2 : 6 - page / 2;
                Path original = fixtures.resolve((front ? "fronts/proof-" : "backs/scan-") + suffixes[index] + ".png");
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buf = new byte[1024];
                for (int n; (n = zip.read(buf)) >= 0;) bytes.write(buf, 0, n);
                assert Arrays.equals(Files.readAllBytes(original), bytes.toByteArray()) : "Wrong content at " + page;
            }
            assert zip.getNextEntry() == null;
        }
    }

    public static void main(String[] args) throws Exception {
        Path shots = Files.createDirectories(Paths.get(args[0]).toAbsolutePath());
        Path work = Files.createTempDirectory("robot-");
        System.setProperty("user.home", work.toString());
        System.setProperty("java.util.prefs.userRoot", work.toString());
        Path fixtures = work.resolve("sample scans");
        Fixtures.main(new String[]{fixtures.toString()});
        Locale.setDefault(Locale.US);
        robot = new Robot();
        robot.setAutoDelay(35);
        try {
            LeafLace.main(new String[0]);
            await(() -> {
                for (Frame f : Frame.getFrames()) {
                    if (f instanceof JFrame && f.isShowing() && "LeafLace".equals(f.getTitle())) {
                        frame = (JFrame) f;
                        app = (LeafLace) frame.getContentPane();
                        return frame.isActive();
                    }
                }
                return false;
            }, "Application window did not open");
            await(() -> app.fronts.isShowing() && app.reverse.isSelected() && !app.export.isEnabled(), "Startup controls");
            shot(shots.resolve("desktop-empty.png"));

            await(app.fronts::isFocusOwner, "Initial keyboard focus");
            key(VK_TAB);
            await(app.backs::isFocusOwner, "Tab to backs");
            robot.keyPress(VK_SHIFT);
            key(VK_TAB);
            robot.keyRelease(VK_SHIFT);
            await(app.fronts::isFocusOwner, "Shift-Tab to fronts");
            key(VK_ENTER);
            choose(batch(fixtures, "fronts/proof-"), true);
            assert !ui(app.export::isEnabled);
            click(app.backs);
            choose(fixtures.resolve("backs/scan-1.png").toString(), true);
            await(() -> !app.export.isEnabled() && app.status.getText().equals(app.words.get(MISMATCH)), "Mismatch");
            language(2);
            await(() -> app.status.getText().equals(new Words("zh-CN", Locale.US).get(MISMATCH)), "Error translation");
            language(0);

            click(app.backs);
            choose(batch(fixtures, "backs/scan-"), true);
            await(() -> app.export.isEnabled() && app.pages.size() == 12, "Corrected selection");
            shot(shots.resolve("desktop.png"));
            click(app.reverse);
            await(() -> app.reverse.isFocusOwner() && app.pages.get(1).name().equals("scan-1.png"), "Forward order");
            key(VK_SPACE);
            await(() -> app.pages.get(1).name().equals("scan-10.png"), "Reverse order");

            Path existing = Files.write(work.resolve("existing.zip"), new byte[]{42});
            click(app.export);
            choose(existing.toString(), false);
            await(() -> app.export.isEnabled() && app.status.getText().equals(app.words.get(EXISTS)), "Name collision");
            assert Files.size(existing) == 1;

            Path target = work.resolve("sample export.zip");
            click(app.export);
            choose(target.toString(), false);
            await(() -> app.status.getText().equals(app.words.get(SAVED)), "ZIP export");
            verify(target, fixtures);
            for (int index : new int[]{1, 2, 3, 4, 0}) {
                language(index);
                Words words = new Words(Words.CODES[index], Locale.US);
                await(() -> app.pages.size() == 12 && app.export.isEnabled() && app.status.getText().equals(words.get(SAVED)),
                        "Lost result on language change");
            }
            System.out.println("RobotTest passed");
        } finally {
            ui(() -> { for (Window window : Window.getWindows()) window.dispose(); return null; });
        }
    }
}
