package leaflace;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;
import javax.swing.*;
import static leaflace.Words.Key.*;

public final class SwingTest {
    private static LeafLace view;
    private static File image(Path dir, String name) throws Exception {
        File file = dir.resolve(name + ".png").toFile();
        ImageIO.write(new BufferedImage(2, 3, BufferedImage.TYPE_INT_RGB), "png", file);
        return file;
    }

    private static void complete(Runnable task) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            task.run();
            assert !view.fronts.isEnabled() && !view.backs.isEnabled();
            assert !view.export.isEnabled() && !view.reverse.isEnabled();
        });
        AtomicBoolean ready = new AtomicBoolean();
        for (int i = 0; i < 500; i++) {
            SwingUtilities.invokeAndWait(() -> ready.set(view.fronts.isEnabled()));
            if (ready.get()) return;
            Thread.sleep(10);
        }
        throw new AssertionError("Worker did not finish");
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("swing");
        File first = image(dir, "front2"), second = image(dir, "front10");
        File early = image(dir, "back2"), late = image(dir, "back10");
        SwingUtilities.invokeAndWait(() -> {
            view = new LeafLace();
            assert view.reverse.isSelected();
            assert view.fronts.isEnabled() && view.backs.isEnabled();
            assert !view.export.isEnabled();
            assert view.status.getText().isEmpty();
            assert view.empty.getText().equals(view.words.get(EMPTY));
            view.setSize(840, 720);
            layout(view);
            assert view.findComponentAt(36, 320) == view.empty;
            assert view.language.getBorder().getBorderInsets(view.language).left >= 8;
            assert view.reverse.getIcon() != null && view.reverse.getIcon().getIconHeight() >= 16;
            assert view.metadata.getText().equals(view.words.get(METADATA));
            assert view.language.getItemCount() == 5;
            ComboBoxModel<String> choices = view.language.getModel();
            view.language.setSelectedIndex(2);
            assert view.language.getModel() == choices : "Avoid replacing a live popup model";
            assert view.language.getItemAt(0).equals(view.words.get(AUTO));
            view.language.setSelectedIndex(0);
            assert view.getFocusTraversalPolicy().getDefaultComponent(view) == view.fronts;
            JScrollPane scroll = (JScrollPane)SwingUtilities.getAncestorOfClass(JScrollPane.class, view.ledger);
            assert scroll.getInputMap(JComponent.WHEN_FOCUSED).get(KeyStroke.getKeyStroke("PAGE_DOWN")) != null;
            assert scroll.getActionMap().get("scrollDown") != null;
            assert scroll.getFocusListeners().length > 0;
            BufferedImage paper = new BufferedImage(840, 720, BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D pen = paper.createGraphics();
            pen.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            view.printAll(pen);
            pen.dispose();
            boolean smooth = false;
            for (int y = 20; y < 52; y++) for (int x = 24; x < 200; x++) {
                int gray = paper.getRGB(x, y) & 255;
                if (gray > 40 && gray < 250) smooth = true;
            }
            assert smooth : "No antialiasing on title";
        });
        complete(() -> view.select(true, first, second));
        SwingUtilities.invokeAndWait(() -> { assert !view.export.isEnabled(); });
        complete(() -> view.select(false, early, late));
        SwingUtilities.invokeAndWait(() -> {
            assert view.export.isEnabled();
            assert view.pages.size() == 4;
            assert view.pages.get(1).name().equals(late.getName());
            view.reverse.doClick();
            assert view.pages.get(1).name().equals(early.getName());
        });
        complete(() -> view.select(false, early));
        SwingUtilities.invokeAndWait(() -> {
            assert !view.export.isEnabled();
            assert view.status.getText().equals(view.words.get(MISMATCH));
        });
        File bad = Files.createFile(dir.resolve("bad.png")).toFile();
        complete(() -> view.select(false, bad));
        SwingUtilities.invokeAndWait(() -> {
            assert view.pages.isEmpty() && !view.export.isEnabled();
            assert view.status.getText().equals(view.words.get(INVALID));
            view.reverse.doClick();
            assert view.status.getText().equals(view.words.get(INVALID)) : "Toggling erased an input error";
            view.reverse.doClick();
        });
        complete(() -> view.select(false, early, late));
        SwingUtilities.invokeAndWait(() -> {
            assert view.export.isEnabled() && view.status.getText().isEmpty();
        });
        Path target = dir.resolve("output.zip");
        byte[] before = Files.readAllBytes(first.toPath());
        complete(() -> view.save(first.toPath()));
        assert java.util.Arrays.equals(before, Files.readAllBytes(first.toPath()));
        SwingUtilities.invokeAndWait(() -> {
            assert view.status.getText().equals(view.words.get(EXISTS));
            view.language.setSelectedIndex(4);
            assert view.status.getText().equals(new Words("ja", null).get(EXISTS));
            assert view.pages.size() == 4 && !view.reverse.isSelected();
        });
        complete(() -> view.save(target));
        assert Files.size(target) > 0;
        SwingUtilities.invokeAndWait(() -> {
            assert view.status.getText().equals(view.words.get(SAVED));
            java.awt.Rectangle toggle = view.reverse.getBounds();
            for (int index : new int[]{1, 2, 3, 4, 0}) {
                view.language.setSelectedIndex(index);
                Words expected = new Words(Words.CODES[index], java.util.Locale.getDefault());
                assert view.export.getText().equals(expected.get(EXPORT));
                layout(view);
                assert view.reverse.getBounds().equals(toggle);
                assert view.reverse.getWidth() >= view.reverse.getPreferredSize().width;
                assert view.status.getText().equals(expected.get(SAVED));
                assert view.pages.size() == 4 && !view.reverse.isSelected();
            }
            assert view.export.isEnabled();
        });
        SwingUtilities.invokeAndWait(() -> {
            view.setSize(840, 720);
            layout(view);
            assert view.fronts.getHeight() == 48;
            assert view.backs.getHeight() == 48 && view.export.getHeight() == 48;
            assert view.language.getHeight() == 48 && view.reverse.getHeight() == 48;
            assert view.fronts.getActionListeners().length > 0;
            assert view.backs.getActionListeners().length > 0;
            assert view.export.getActionListeners().length > 0;
            assert view.fronts.getInputMap().get(KeyStroke.getKeyStroke("ENTER")) != null;
            assert view.ledger.getComponentCount() == 2;
            assert view.ledger.getWidth() > 400;
        });
        Files.delete(second.toPath());
        Path incomplete = dir.resolve("incomplete.zip");
        complete(() -> view.save(incomplete));
        assert Files.notExists(incomplete);
        SwingUtilities.invokeAndWait(() -> {
            assert view.status.getText().equals(view.words.get(READ_ERROR));
        });
        File longName = image(dir, String.join("", java.util.Collections.nCopies(184, "m")));
        complete(() -> view.select(true, first, longName));
        SwingUtilities.invokeAndWait(() -> {
            view.setSize(586, 512);
            layout(view);
            layout(view);
            java.awt.Container row = (java.awt.Container) view.ledger.getComponent(1);
            JTextArea name = (JTextArea) row.getComponent(1);
            assert name.getText().equals(longName.getName());
            assert name.getHeight() >= name.getPreferredSize().height;
            assert row.getHeight() > 96;
            int actual = name.getHeight();
            view.ledger.getPreferredSize();
            assert actual == name.getHeight() : "Measurement changed visible layout";
            assert view.ledger.getHeight() > view.ledger.getParent().getHeight();
            assert view.metadata.getBounds().intersection(view.status.getBounds()).isEmpty();
            assert view.status.getY() + view.status.getHeight() <= view.getHeight() - 8;
        });
    }

    private static void layout(java.awt.Container component) {
        component.doLayout();
        for (java.awt.Component child : component.getComponents())
            if (child instanceof java.awt.Container) layout((java.awt.Container) child);
    }
}
