package leaflace;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import leaflace.Words.Key;
import static leaflace.Words.Key.*;

public final class LeafLace extends JPanel {
    private static final Color INK = new Color(0x242424), SUB = new Color(0x606060),
            RULE = new Color(0xdcdad7), RUST = new Color(0x9a4226);
    private static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
    private static final Font SMALL = BODY.deriveFont(14f);
    private static final Font NUMBER = new Font(Font.MONOSPACED, Font.PLAIN, 14);
    private static Path preference() {
        return Paths.get(System.getProperty("user.home"), ".leaflace", "language");
    }

    private static int readChoice() {
        try (BufferedReader file = Files.newBufferedReader(preference())) {
            String code = file.readLine();
            return Math.max(0, Arrays.asList(Words.CODES).indexOf(code));
        } catch (IOException | SecurityException ignored) {
            return 0;
        }
    }

    private static void remember(String choice) {
        try {
            Path file = preference();
            Files.createDirectories(file.getParent());
            Files.write(file, Collections.singleton(choice), StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS);
        } catch (IOException | SecurityException ignored) {
            // The current session can still change language with a read-only home.
        }
    }

    private final int initialChoice = readChoice();
    Words words = new Words(Words.CODES[initialChoice], Locale.getDefault());
    final JCheckBox reverse = new JCheckBox("", true);
    final JButton fronts = new ActionButton(false), backs = new ActionButton(false), export = new ActionButton(true);
    private final class Languages extends AbstractListModel<String> implements ComboBoxModel<String> {
        private String[] labels = words.labels();
        private int selected = initialChoice;
        public int getSize() { return labels.length; }
        public String getElementAt(int index) { return labels[index]; }
        public Object getSelectedItem() { return labels[selected]; }
        public void setSelectedItem(Object next) {
            int index = Arrays.asList(labels).indexOf(next);
            if (index < 0 || index == selected) return;
            selected = index;
            words = new Words(Words.CODES[index], Locale.getDefault());
            labels = words.labels();
            fireContentsChanged(this, -1, -1);
        }
    }
    final JComboBox<String> language = new JComboBox<>(new Languages());
    final JTextArea status = text(), empty = text(), metadata = text();
    final JPanel ledger = new Ledger();
    private final JScrollPane scroll = new JScrollPane(ledger);
    private final JLabel title = label(BODY.deriveFont(Font.BOLD, 24f), INK),
            intro = label(SMALL, SUB), lang = label(SMALL, SUB),
            preview = label(BODY.deriveFont(Font.BOLD), INK), count = label(NUMBER, SUB),
            left = label(SMALL, SUB), right = label(SMALL, SUB);
    private File folder;


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("LeafLace");
            LeafLace view = new LeafLace();
            window.setContentPane(view);
            window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            window.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent event) {
                    if (view.message != WRITING) window.dispose();
                }
            });
            window.setMinimumSize(new Dimension(608, 560));
            Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            window.setSize(Math.min(840, screen.width), Math.min(720, screen.height));
            window.setLocationRelativeTo(null);
            window.setVisible(true);
            view.fronts.requestFocusInWindow();
        });
    }

    LeafLace() {
        super(null);
        setBackground(Color.WHITE);
        title.setText("LeafLace");
        lang.setLabelFor(language);
        styleLanguage(language);
        language.setFont(BODY);
        language.setBackground(Color.WHITE);
        language.setForeground(INK);
        reverse.setFont(BODY);
        reverse.setForeground(INK);
        reverse.setOpaque(false);
        reverse.setIcon(new Check());
        reverse.setIconTextGap(8);
        reverse.setBorder(new ControlBorder(false));
        reverse.setBorderPainted(true);
        reverse.setFocusPainted(false);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, RULE));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        ledger.setBackground(Color.WHITE);
        language.setName("language");
        fronts.setName("fronts");
        backs.setName("backs");
        reverse.setName("reverse");
        export.setName("export");
        status.setName("status");
        ledger.setName("ledger");
        for (Component c : new Component[]{title, intro, lang, language, fronts, backs,
                reverse, preview, count, left, right, empty, scroll, metadata, status, export}) add(c);
        scroll.setFocusable(true);
        scroll.getInputMap().put(KeyStroke.getKeyStroke("PAGE_DOWN"), "scrollDown");
        scroll.getInputMap().put(KeyStroke.getKeyStroke("PAGE_UP"), "scrollUp");
        scroll.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) {
                scroll.setBorder(BorderFactory.createLineBorder(RUST));
            }
            @Override public void focusLost(FocusEvent event) {
                scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, RULE));
            }
        });
        setFocusTraversalPolicyProvider(true);
        setFocusTraversalPolicy(new LayoutFocusTraversalPolicy() {
            @Override public Component getDefaultComponent(Container root) {
                return fronts.isEnabled() ? fronts : language;
            }
        });
        fronts.addActionListener(e -> choose(true));
        backs.addActionListener(e -> choose(false));
        reverse.addActionListener(e -> {
            if (!frontFiles.isEmpty() && !backFiles.isEmpty()) plan();
        });
        export.addActionListener(e -> destination());
        language.addActionListener(e -> {
            int index = language.getSelectedIndex();
            remember(Words.CODES[index]);
            translate();
            showStatus(message);
        });
        translate();
        plan();
    }

    private void translate() {
        fronts.setText(words.get(PICK_FRONTS));
        backs.setText(words.get(PICK_BACKS));
        reverse.setText(words.get(REVERSE));
        export.setText(words.get(EXPORT));
        empty.setText(words.get(EMPTY));
        metadata.setText(words.get(METADATA));
        lang.setText(words.get(LANGUAGE));
        intro.setText(words.get(INTRO));
        preview.setText(words.get(PREVIEW));
        scroll.getAccessibleContext().setAccessibleName(words.get(PREVIEW));
        counts();
    }

    private void counts() {
        count.setText(words.get(PAGES).replace("{n}", String.valueOf(pages.size())));
        left.setText(words.get(FRONTS) + "   " + frontFiles.size());
        right.setText(words.get(BACKS) + "   " + backFiles.size());
    }

    private void choose(boolean front) {
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setDialogTitle(words.get(front ? PICK_FRONTS : PICK_BACKS));
        chooser.setMultiSelectionEnabled(true);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(words.get(IMAGES), "jpeg", "jpg", "png"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            folder = chooser.getCurrentDirectory();
            File[] files = chooser.getSelectedFiles();
            if (files.length == 0 && chooser.getSelectedFile() != null) files = new File[]{chooser.getSelectedFile()};
            select(front, files);
        }
    }

    private void destination() {
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setDialogTitle(words.get(EXPORT));
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(words.get(ZIP), "zip"));
        chooser.setSelectedFile(new File("LeafLace.zip"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = chooser.getSelectedFile();
                if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))
                    file = new File(file.getParentFile(), file.getName() + ".zip");
                save(file.toPath());
            } catch (InvalidPathException e) {
                showStatus(WRITE_ERROR);
            }
        }
    }

    protected void paintChildren(Graphics g) {
        Graphics2D pen = (Graphics2D)g.create();
        pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        super.paintChildren(pen);
        pen.dispose();
    }

    public void doLayout() {
        int x = 24, w = getWidth() - 2*x, half = (w - 16) / 2, foot = getHeight() - 96;
        title.setBounds(x, 20, 200, 32);
        intro.setBounds(x, 64, w, 24);
        lang.setHorizontalAlignment(SwingConstants.RIGHT);
        lang.setBounds(x + w - 256, 16, 88, 48);
        language.setBounds(x + w - 152, 16, 152, 48);
        fronts.setBounds(x, 104, half, 48);
        backs.setBounds(x + half + 16, 104, half, 48);
        reverse.setBounds(x - 12, 160, 272, 48);
        preview.setBounds(x, 224, w - 120, 24);
        count.setHorizontalAlignment(SwingConstants.RIGHT);
        count.setBounds(x + w - 120, 224, 120, 24);
        left.setBounds(x, 256, half, 24);
        right.setBounds(x + half + 16, 256, half, 24);
        scroll.setBounds(x, 288, w, foot - 312);
        empty.setBounds(x, 312, w, 48);
        metadata.setBounds(x, foot, w - 200, 24);
        status.setBounds(x, foot + 24, w - 200, 64);
        export.setBounds(x + w - 184, foot, 184, 48);
    }

    private void displayPages() {
        counts();
        ledger.removeAll();
        empty.setVisible(pages.isEmpty());
        for (int i = 0; i < pages.size(); i += 2)
            ledger.add(new Pair(i, pages.get(i), pages.get(i + 1)));
        scroll.getViewport().setViewPosition(new Point());
        revalidate();
        repaint();
    }

    private static JLabel label(Font font, Color color) {
        JLabel label = new JLabel();
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private static JTextArea text() {
        JTextArea area = new JTextArea();
        area.setFont(SMALL);
        area.setForeground(SUB);
        area.setFocusable(false);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(null);
        return area;
    }

    private static final class Ledger extends JPanel implements Scrollable {
        Ledger() { super(null); }
        public Dimension getPreferredSize() {
            int width = getParent() == null ? 600 : getParent().getWidth();
            int height = 0;
            for (Component item : getComponents()) height += ((Pair)item).height(width);
            return new Dimension(width, height);
        }
        public void doLayout() {
            int y = 0;
            for (Component item : getComponents()) {
                int h = ((Pair)item).height(getWidth());
                item.setBounds(0, y, getWidth(), h);
                y += h;
            }
        }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
        public int getScrollableUnitIncrement(Rectangle r, int axis, int dir) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int axis, int dir) { return Math.max(24, r.height-48); }
    }

    private static final class Pair extends JPanel {
        private final JTextArea front = text(), back = text();
        private final JLabel odd = label(NUMBER, RUST), even = label(NUMBER, RUST);

        Pair(int i, Core.Source a, Core.Source b) {
            super(null);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, RULE));
            odd.setText(Core.number(i + 1));
            even.setText(Core.number(i + 2));
            front.setText(a.name());
            back.setText(b.name());
            front.setForeground(INK);
            back.setForeground(INK);
            add(odd);
            add(front);
            add(even);
            add(back);
        }
        int height(int width) {
            int space = Math.max(8, (width - 16) / 2 - 48);
            return Math.max(48, 24 + Math.max(measure(front, space), measure(back, space)));
        }
        private static int measure(JTextArea text, int space) {
            javax.swing.text.View root = text.getUI().getRootView(text);
            root.setSize(space, Float.MAX_VALUE);
            return (int)Math.ceil(root.getPreferredSpan(javax.swing.text.View.Y_AXIS));
        }
        public void doLayout() {
            int half = (getWidth() - 16) / 2;
            int y = (getHeight() - Math.max(measure(front, half - 48), measure(back, half - 48))) / 2;
            odd.setBounds(0, y, 48, front.getFontMetrics(SMALL).getHeight());
            even.setBounds(half + 16, y, 48, back.getFontMetrics(SMALL).getHeight());
            front.setBounds(48, y, half - 48, getHeight() - y);
            back.setBounds(half + 64, y, half - 48, getHeight() - y);
        }
    }

    private static final class ControlBorder extends javax.swing.border.EmptyBorder {
        private final boolean outline;
        ControlBorder(boolean outline) {
            super(4, 12, 4, 4);
            this.outline = outline;
        }
        public void paintBorder(Component widget, Graphics g, int x, int y, int w, int h) {
            if (!outline && !widget.hasFocus()) return;
            Graphics2D pen = (Graphics2D)g.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(widget.hasFocus() ? RUST : new Color(0xa4a19e));
            int pad = widget.hasFocus() ? 1 : 0;
            pen.setStroke(new BasicStroke(pad + 1));
            pen.drawRoundRect(x + pad, y + pad, w - 1 - 2*pad, h - 1 - 2*pad, 16, 16);
            pen.dispose();
        }
    }

    private static final class Check implements Icon {
        public int getIconWidth() { return 20; }
        public int getIconHeight() { return 20; }
        public void paintIcon(Component widget, Graphics g, int x, int y) {
            Graphics2D pen = (Graphics2D)g.create();
            pen.translate(x, y);
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(widget.isEnabled() ? INK : SUB);
            if (((JCheckBox)widget).isSelected()) {
                pen.fillRoundRect(0, 0, 20, 20, 8, 8);
                pen.setColor(Color.WHITE);
                pen.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                pen.drawPolyline(new int[]{5, 9, 15}, new int[]{10, 14, 6}, 3);
            } else pen.drawRoundRect(0, 0, 19, 19, 8, 8);
            pen.dispose();
        }
    }

    private static void styleLanguage(JComboBox<String> box) {
        box.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    protected void paintComponent(Graphics g) {
                        int x = getWidth()/2, y = getHeight()/2;
                        Graphics2D pen = (Graphics2D)g.create();
                        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        pen.setColor(INK);
                        pen.setStroke(new BasicStroke(1.6f));
                        pen.drawPolyline(new int[]{x-5, x, x+5}, new int[]{y-2, y+3, y-2}, 3);
                        pen.dispose();
                    }
                };
                arrow.setBorder(null);
                arrow.setContentAreaFilled(false);
                return arrow;
            }
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean focus) {}
            public void paintCurrentValue(Graphics g, Rectangle bounds, boolean focus) {
                super.paintCurrentValue(g, bounds, false);
            }
        });
        box.setBorder(new ControlBorder(true));
    }

    private static final class ActionButton extends JButton {
        private final boolean primary;
        ActionButton(boolean primary) {
            this.primary = primary;
            setFont(BODY.deriveFont(Font.BOLD));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressed");
            getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        }
        protected void paintComponent(Graphics g) {
            Graphics2D pen = (Graphics2D)g.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean active = getModel().isPressed() || getModel().isRollover();
            pen.setColor(primary ? (isEnabled() ? (active ? Color.BLACK : INK) : new Color(0xe8e7e5))
                    : active && isEnabled() ? new Color(0xf6f5f4) : Color.WHITE);
            pen.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            if (!primary) {
                pen.setColor(isEnabled() ? new Color(0xa4a19e) : RULE);
                pen.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 16, 16);
            }
            if (hasFocus()) {
                pen.setStroke(new BasicStroke(2));
                pen.setColor(primary ? Color.WHITE : RUST);
                pen.drawRoundRect(3, 3, getWidth()-7, getHeight()-7, 12, 12);
            }
            pen.setColor(!isEnabled() ? SUB : primary ? Color.WHITE : INK);
            FontMetrics fm = pen.getFontMetrics();
            pen.drawString(getText(), (getWidth()-fm.stringWidth(getText())) / 2,
                    (getHeight()-fm.getHeight()) / 2 + fm.getAscent());
            pen.dispose();
        }
    }

    private List<Core.Source> frontFiles = Collections.emptyList(), backFiles = Collections.emptyList();
    List<Core.Source> pages = Collections.emptyList();
    private Key message;
    private boolean busy;

    private static final class Scan implements Core.Source {
        private final File file;
        private final Path path;

        Scan(File file) throws IOException {
            this.file = file;
            path = file.toPath().toRealPath();
            if (!Files.isRegularFile(path)) throw new Core.Failure(INVALID);
        }

        public String id() { return path.toString(); }
        public String name() { return file.getName(); }
        public InputStream open() throws IOException {
            return Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS);
        }
    }

    private void showStatus(Key next) {
        message = next;
        busy = next == CHECKING || next == WRITING;
        fronts.setEnabled(!busy);
        backs.setEnabled(!busy);
        reverse.setEnabled(!busy);
        export.setEnabled(!busy && !pages.isEmpty());
        status.setForeground(message == SAVED || busy ? INK : RUST);
        status.setText(message == null ? "" : words.get(message));
    }

    private static Key error(Exception e, Key fallback) {
        Throwable cause = e.getCause();
        return cause instanceof Core.Failure ? ((Core.Failure) cause).key : fallback;
    }

    private void plan() {
        pages = Collections.emptyList();
        try {
            if (!frontFiles.isEmpty() && !backFiles.isEmpty())
                pages = Core.plan(frontFiles, backFiles, reverse.isSelected());
            showStatus(null);
        } catch (Core.Failure failure) {
            showStatus(failure.key);
        }
        displayPages();
    }

    void select(boolean front, File... files) {
        if (busy || files.length == 0) return;
        showStatus(CHECKING);
        new SwingWorker<List<Core.Source>, Void>() {
            protected List<Core.Source> doInBackground() throws IOException {
                if (files.length > Core.MAX_SIDE) throw new Core.Failure(LIMIT);
                List<Core.Source> scans = new ArrayList<>();
                for (File file : files) scans.add(new Scan(file));
                return Core.check(scans);
            }
            protected void done() {
                try {
                    if (front) frontFiles = get();
                    else backFiles = get();
                    plan();
                } catch (InterruptedException | ExecutionException e) {
                    if (front) frontFiles = Collections.emptyList();
                    else backFiles = Collections.emptyList();
                    plan();
                    showStatus(error(e, READ_ERROR));
                }
            }
        }.execute();
    }

    void save(Path target) {
        if (busy || pages.isEmpty()) return;
        showStatus(WRITING);
        List<Core.Source> order = pages;
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws IOException {
                boolean created = false;
                try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                    created = true;
                    Core.write(order, out);
                } catch (IOException | RuntimeException failure) {
                    if (created) Files.deleteIfExists(target);
                    if (failure instanceof FileAlreadyExistsException) throw new Core.Failure(EXISTS);
                    throw failure;
                }
                return null;
            }
            protected void done() {
                try {
                    get();
                    showStatus(SAVED);
                } catch (InterruptedException | ExecutionException e) {
                    showStatus(error(e, WRITE_ERROR));
                }
            }
        }.execute();
    }
}
