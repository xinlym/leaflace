package leaflace;

import java.io.*;
import java.text.Normalizer;
import java.util.*;
import java.util.zip.*;
import static leaflace.Words.Key.*;

/** One checked batch per input. Sources are reopened when exporting. */
public final class Core {
    private Core() {}
    public static final int MAX_SIDE = 500;
    public interface Source {
        String name();
        String id();
        InputStream open() throws IOException;
    }
    public static final class Failure extends IOException {
        public final Words.Key key;
        public Failure(Words.Key key) { super(key.name()); this.key = key; }
    }
    public static List<Source> check(List<Source> files) throws Failure {
        if (files == null || files.isEmpty()) throw new Failure(INVALID);
        if (files.size() > MAX_SIDE) throw new Failure(LIMIT);
        Map<String,Source> order = new TreeMap<>(Core::natural);
        for (Source file : files) {
            validateName(file);
            if (order.put(key(file), file) != null) throw new Failure(AMBIGUOUS);
        }
        List<Source> sorted = new ArrayList<>(order.values());
        unique(sorted);
        return new Batch(sorted, inspect(sorted, null));
    }

    static final class Batch extends AbstractList<Source> implements RandomAccess {
        private final List<Source> files;
        final long bytes;
        Batch(List<Source> sorted, long bytes) { this.files = sorted; this.bytes = bytes; }
        public Source get(int index) { return files.get(index); }
        public int size() { return files.size(); }
    }

    private static long inspect(List<Source> pages, ZipOutputStream archive) throws Failure {
        long total = 0;
        byte[] buffer = new byte[32768];
        int index = 0;
        for (Source page : pages) {
            if (archive != null) {
                try { archive.putNextEntry(new ZipEntry(entry(++index, page))); }
                catch (IOException error) { throw new Failure(WRITE_ERROR); }
            }
            try (InputStream raw = page.open()) {
                if (raw == null) throw new Failure(READ_ERROR);
                final long previous = total;
                class Copy extends FilterInputStream {
                    long size;
                    Copy() { super(raw); }
                    @Override public int read(byte[] bytes, int offset, int length) throws IOException {
                        int n = super.read(bytes, offset, length);
                        if (n == 0) throw new Failure(READ_ERROR);
                        if (n > 0) size += n;
                        if (size > 100L * 1024 * 1024 || previous + size > 2L * 1024 * 1024 * 1024)
                            throw new Failure(LIMIT);
                        if (n > 0 && archive != null) {
                            try { archive.write(bytes, offset, n); }
                            catch (IOException error) { throw new Failure(WRITE_ERROR); }
                        }
                        return n;
                    }
                }
                Copy copy = new Copy();
                DataInputStream in = new DataInputStream(new BufferedInputStream(copy, buffer.length));
                if (isPng(page)) png(in, buffer);
                else jpeg(in, buffer);
                require(in.read() == -1);
                total += copy.size;
            } catch (Failure failure) {
                throw failure;
            } catch (EOFException truncated) {
                throw new Failure(INVALID);
            } catch (IOException | SecurityException unreadable) {
                throw new Failure(READ_ERROR);
            }
        }
        return total;
    }

    private static void require(boolean condition) throws Failure {
        if (!condition) throw new Failure(INVALID);
    }

    // Check the container without allocating an image or inflating pixel data.
    private static void png(DataInputStream in, byte[] buffer) throws IOException {
        require(in.readLong() == 0x89504e470d0a1a0aL);
        CRC32 crc = new CRC32();
        boolean header = false, data = false;
        while (true) {
            int length = in.readInt();
            int type = in.readInt();
            require(length >= 0);
            boolean ihdr = type == 0x49484452;
            require(ihdr == !header);
            if (ihdr) require(length == 13);
            if (type == 0x49444154 && length > 0) data = true;
            boolean end = type == 0x49454e44;
            if (end) require(data && length == 0);
            crc.reset();
            for (int shift = 24; shift >= 0; shift -= 8) crc.update(type >>> shift);
            while (length > 0) {
                int n = Math.min(length, buffer.length);
                in.readFully(buffer, 0, n);
                crc.update(buffer, 0, n);
                length -= n;
                if (ihdr) {
                    java.nio.ByteBuffer info = java.nio.ByteBuffer.wrap(buffer);
                    require(info.getInt() > 0 && info.getInt() > 0);
                    require(buffer[10] == 0 && buffer[11] == 0 && (buffer[12] & 0xfe) == 0);
                    header = true;
                }
            }
            require((int) crc.getValue() == in.readInt());
            if (end) return;
        }
    }

    // Length-delimited segments can themselves contain marker bytes (e.g. EXIF thumbnails).
    private static void jpeg(DataInputStream in, byte[] buffer) throws IOException {
        require(in.readUnsignedShort() == 0xffd8);
        boolean frame = false, scan = false, entropy = false;
        while (true) {
            int marker = in.readUnsignedByte();
            if (scan && marker != 255) { entropy = true; continue; }
            require(marker == 255);
            do { marker = in.readUnsignedByte(); } while (marker == 255);
            if (scan && (marker == 0 || (marker >= 0xd0 && marker <= 0xd7))) {
                if (marker == 0) entropy = true;
                continue;
            }
            if (scan) require(entropy);
            scan = false;
            if (marker == 0xd9) { require(entropy); return; }
            require(marker >= 0xc0 && (marker < 0xd0 || marker >= 0xda));
            int length = in.readUnsignedShort() - 2;
            require(length >= 0);
            if (marker < 0xd0 && marker != 0xc4 && marker != 0xc8 && marker != 0xcc) {
                require(length >= 9 && in.readUnsignedByte() > 0);
                require(in.readUnsignedShort() > 0 && in.readUnsignedShort() > 0);
                require(length == 6 + 3 * in.readUnsignedByte());
                length -= 6;
                frame = true;
            } else if (marker == 0xda) {
                require(frame && length >= 6 && length == 4 + 2 * in.readUnsignedByte());
                length--;
                scan = true;
                entropy = false;
            }
            while (length > 0) {
                int n = Math.min(buffer.length, length);
                in.readFully(buffer, 0, n);
                length -= n;
            }
        }
    }

    private static void validateName(Source file) throws Failure {
        if (file == null || file.name() == null || file.id() == null || file.id().isEmpty()) throw new Failure(INVALID);
        String name = file.name();
        if (name.length() > 1024) throw new Failure(LIMIT);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '/' || c == '\\' || Character.isISOControl(c) || Character.getType(c) == Character.FORMAT
                    || c == '\u2028' || c == '\u2029') throw new Failure(INVALID);
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))
                || key(file).isEmpty()) throw new Failure(INVALID);
    }

    private static String key(Source file) {
        String stem = file.name().substring(0, file.name().lastIndexOf('.')).trim();
        return Normalizer.normalize(stem.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
    }

    private static boolean digit(char c) { return c >= '0' && c <= '9'; }

    // Compare significant digit counts first. Even very long runs never overflow.
    private static int natural(String a, String b) {
        int i = 0, j = 0;
        while (i < a.length() && j < b.length()) {
            if (digit(a.charAt(i)) && digit(b.charAt(j))) {
                while (i < a.length() && a.charAt(i) == '0') i++;
                while (j < b.length() && b.charAt(j) == '0') j++;
                int x = i, y = j;
                while (i < a.length() && digit(a.charAt(i))) i++;
                while (j < b.length() && digit(b.charAt(j))) j++;
                int lengths = (i - x) - (j - y);
                if (lengths != 0) return lengths;
                while (x < i) {
                    int d = a.charAt(x++) - b.charAt(y++);
                    if (d != 0) return d;
                }
            } else {
                int d = a.charAt(i++) - b.charAt(j++);
                if (d != 0) return d;
            }
        }
        return (a.length() - i) - (b.length() - j);
    }
    public static List<Source> plan(List<Source> fronts, List<Source> backs, boolean reverse) throws Failure {
        int count = fronts.size();
        if (count == 0 || count != backs.size()) throw new Failure(MISMATCH);
        if (count > MAX_SIDE) throw new Failure(LIMIT);
        if (fronts instanceof Batch && backs instanceof Batch
                && ((Batch) fronts).bytes + ((Batch) backs).bytes > 2L * 1024 * 1024 * 1024)
            throw new Failure(LIMIT);
        List<Source> pages = new ArrayList<>(2 * count);
        for (int i = 0; i < count; i++) {
            pages.add(fronts.get(i));
            pages.add(backs.get(reverse ? count - 1 - i : i));
        }
        unique(pages);
        return Collections.unmodifiableList(pages);
    }

    private static void unique(List<Source> files) throws Failure {
        Set<String> ids = new HashSet<>();
        for (Source file : files) if (!ids.add(file.id())) throw new Failure(DUPLICATE);
    }

    public static String number(int page) {
        String digits = Integer.toString(page);
        return "0000".substring(digits.length()) + digits;
    }

    public static String entry(int page, Source file) {
        return number(page) + (isPng(file) ? ".png" : ".jpg");
    }

    private static boolean isPng(Source file) {
        return file.name().toLowerCase(Locale.ROOT).endsWith(".png");
    }

    public static void write(List<Source> pages, OutputStream output) throws Failure {
        if (pages.isEmpty() || pages.size() % 2 != 0) throw new Failure(MISMATCH);
        if (pages.size() > MAX_SIDE * 2) throw new Failure(LIMIT);
        for (Source page : pages) validateName(page);
        unique(pages);
        OutputStream borrowed = new BufferedOutputStream(output, 32768) {
            @Override public void close() throws IOException { flush(); }
        };
        try (ZipOutputStream zip = new ZipOutputStream(borrowed)) {
            zip.setLevel(Deflater.NO_COMPRESSION);
            inspect(pages, zip);
        } catch (Failure failure) {
            throw failure;
        } catch (IOException error) {
            throw new Failure(WRITE_ERROR);
        }
    }
}
