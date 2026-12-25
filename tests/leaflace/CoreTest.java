package leaflace;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import static leaflace.Words.Key.*;
import static leaflace.Core.*;

public final class CoreTest {
    private static byte[] sample(String format) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 4, BufferedImage.TYPE_INT_RGB), format, bytes);
        return bytes.toByteArray();
    }
    // Single gray 8x8 block. Both Huffman tables contain one 1-bit code.
    private static byte[] grayJpeg() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeShort(0xffd8);
        out.writeShort(0xfffe); out.writeShort(6); out.writeBytes("memo");
        out.writeShort(0xffdb); out.writeShort(67); out.writeByte(0);
        for (int i=0; i<64; i++) out.writeByte(1);
        out.writeShort(0xffc0); out.writeShort(11);
        out.write(new byte[] {8,0,8,0,8,1,1,17,0});
        for (int id : new int[] {0,16}) {
            out.writeShort(0xffc4); out.writeShort(20); out.writeByte(id);
            out.writeByte(1); out.write(new byte[16]);
        }
        out.writeShort(0xffda); out.writeShort(8);
        out.write(new byte[] {1,1,0,0,63,0,63}); out.writeShort(0xffd9);
        return bytes.toByteArray();
    }
    private static byte[] png, jpeg;
    static class Scan implements Source {
        final String name;
        byte[] data;
        Scan(String name, byte[] data) { this.name = name; this.data = data; }
        Scan(String name) { this(name, png); }
        public String name() { return name; }
        public String id() { return "private/" + name; }
        public InputStream open() throws IOException { return new ByteArrayInputStream(data); }
    }
    private static List<Source> scans(String... names) {
        List<Source> out = new ArrayList<>();
        for (String name : names) out.add(new Scan(name));
        return out;
    }
    interface Action { void run() throws Exception; }
    static void expect(Words.Key key, Action action) throws Exception {
        try { action.run(); }
        catch (Failure error) { assert error.key == key : error.key; return; }
        throw new AssertionError("Expected " + key);
    }
    public static void main(String[] args) throws Exception {
        png = sample("png");
        List<Source> batch = scans("A10.png", "a2.png", "A21.png", "a999999999999999999999.png", "a3.png");
        List<Source> sorted = check(batch);
        assert sorted.equals(Arrays.asList(batch.get(1), batch.get(4), batch.get(0), batch.get(2), batch.get(3))) : "natural order";
        expect(AMBIGUOUS, () -> check(scans("scan2.png", "SCAN02.PNG")));
        expect(AMBIGUOUS, () -> check(scans("a.png", "a.png")));
        expect(AMBIGUOUS, () -> check(scans("café.png", "cafe\u0301.png")));
        expect(AMBIGUOUS, () -> check(scans("f2.jpg", "f2.png")));
        expect(LIMIT, () -> check(Collections.nCopies(MAX_SIDE + 1, new Scan("1.png"))));
        expect(INVALID, () -> check(scans()));
        for (String name : new String[] {".jpg", "a.gif", "a.jpg.exe", "a\nb.png", "x/y.png", "a\\b.jpg", "a\u202eb.jpg"})
            expect(INVALID, () -> check(scans(name)));
        List<Source> f = check(scans("f10.png", "f2.png")), b = check(scans("b10.png", "b2.png"));
        assert plan(f, b, true).equals(Arrays.asList(f.get(0), b.get(1), f.get(1), b.get(0)));
        assert plan(f, b, false).equals(Arrays.asList(f.get(0), b.get(0), f.get(1), b.get(1)));
        expect(MISMATCH, () -> plan(f, b.subList(0, 1), false));
        expect(MISMATCH, () -> plan(scans(), scans(), true));
        expect(DUPLICATE, () -> plan(f, f, true));
        assert entry(1, f.get(1)).equals("0001.png");
        assert entry(12, new Scan("Page.JPEG")).equals("0012.jpg");
        assert number(1000).equals("1000");
        expect(INVALID, () -> check(scans("oops.jpg")));
        expect(INVALID, () -> check(Arrays.asList(new Scan("x.png", new byte[0]))));
        expect(INVALID, () -> check(Arrays.asList(new Scan("x.png", Arrays.copyOf(png, png.length-1)))));
        byte[] corrupt = png.clone();
        corrupt[corrupt.length - 16] ^= 8;
        expect(INVALID, () -> check(Arrays.asList(new Scan("x.png", corrupt))));
        final boolean[] closed = {false};
        Scan broken = new Scan("broken.png") {
            public InputStream open() {
                return new InputStream() {
                    public int read() throws IOException { throw new IOException("not readable"); }
                    public void close() { closed[0] = true; }
                };
            }
        };
        expect(READ_ERROR, () -> check(Arrays.asList(broken)));
        assert closed[0];
        jpeg = grayJpeg();
        Scan photo = new Scan("page.JPeG", jpeg);
        assert check(Arrays.asList(photo)).get(0) == photo;
        expect(INVALID, () -> check(Arrays.asList(new Scan("x.jpg", Arrays.copyOf(jpeg, jpeg.length - 1)))));
        expect(INVALID, () -> check(Arrays.asList(new Scan("x.jpg", new byte[] {-1, -40, -1, -39}))));
        List<Source> pair = plan(check(Arrays.asList(photo)), check(scans("secret.png")), true);
        ByteArrayOutputStream output = new ByteArrayOutputStream() {
            public void close() { throw new AssertionError("caller owns output"); }
        };
        write(pair, output);
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(output.toByteArray()))) {
            for (int i=0; i<2; i++) {
                ZipEntry entry = zip.getNextEntry();
                assert entry.getName().equals(i == 0 ? "0001.jpg" : "0002.png");
                assert entry.getComment() == null;
                ByteArrayOutputStream read = new ByteArrayOutputStream();
                for (int value; (value = zip.read()) >= 0;) read.write(value);
                assert Arrays.equals(read.toByteArray(), i == 0 ? jpeg : png);
            }
            assert zip.getNextEntry() == null;
        }
        String raw = output.toString("ISO-8859-1");
        assert !raw.contains("secret") && !raw.contains("page.JPeG") && !raw.contains("private/");
        photo.data = png;
        expect(INVALID, () -> write(pair, output));
        photo.data = jpeg;
        expect(WRITE_ERROR, () -> write(pair, new OutputStream() {
            public void write(int b) throws IOException { throw new IOException(); }
        }));
        expect(READ_ERROR, () -> write(Arrays.asList(broken, photo), output));
        expect(MISMATCH, () -> write(scans("1.png"), output));
        // A declared oversized PNG chunk with a synthetic body, never held in memory.
        Scan huge = new Scan("huge.png") {
            public InputStream open() {
                byte[] start = Arrays.copyOf(png, 41);
                start[33] = 7;
                return new SequenceInputStream(new ByteArrayInputStream(start), new InputStream() {
                    int remaining = 110 * 1024 * 1024;
                    public int read() { throw new AssertionError("expected block read"); }
                    public int read(byte[] b, int off, int len) {
                        assert len <= 32768;
                        if (remaining == 0) return -1;
                        int n = Math.min(len, remaining);
                        remaining -= n;
                        return n;
                    }
                });
            }
        };
        expect(LIMIT, () -> check(Arrays.asList(huge)));
        List<Source> large = new Core.Batch(f, 1100L * 1024 * 1024);
        List<Source> other = new Core.Batch(b, 949L * 1024 * 1024);
        expect(LIMIT, () -> plan(large, other, false));
        assert plan(large, new Core.Batch(b, 948L * 1024 * 1024), true).size() == 4;
    }
}
