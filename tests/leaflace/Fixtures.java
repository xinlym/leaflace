package leaflace;

import java.awt.image.BufferedImage;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import javax.imageio.ImageIO;

/** Generate two portable, synthetic batches for the desktop and Android file pickers. */
public final class Fixtures {
    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args[0]);
        Path fronts = Files.createDirectories(root.resolve("fronts"));
        Path backs = Files.createDirectories(root.resolve("backs"));
        int[] suffixes = {1, 2, 3, 4, 5, 10};
        for (int i = 0; i < suffixes.length; i++) {
            write(fronts.resolve("proof-" + suffixes[i] + ".png"), 2 * i + 1);
            write(backs.resolve("scan-" + suffixes[i] + ".png"), 2 * (suffixes.length - i));
        }
    }

    // Count the horizontal lines to check page order without depending on installed fonts.
    private static void write(Path file, int page) throws Exception {
        BufferedImage image = new BufferedImage(240, 320, BufferedImage.TYPE_INT_RGB);
        int ink = page % 2 == 0 ? 0x99462b : 0x242424;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                boolean mark = x >= 32 && x < 208 && y >= 32 && y < 32 + 20 * page && (y - 32) % 20 < 8;
                image.setRGB(x, y, mark ? ink : 0xffffff);
            }
        }
        try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE_NEW)) {
            ImageIO.write(image, "png", out);
        }
    }
}
