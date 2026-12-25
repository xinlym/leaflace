package leaflace;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

public final class FixturesTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("sample");
        Fixtures.main(new String[]{root.toString()});
        Set<String> seen = new HashSet<>();
        for (String path : new String[]{"fronts/proof-", "backs/scan-"}) {
            for (int n : new int[]{1, 2, 3, 4, 5, 10}) {
                Path page = root.resolve(path + n + ".png");
                assert Files.isRegularFile(page) : "Missing " + page.getFileName();
                assert ImageIO.read(page.toFile()) != null;
                assert seen.add(Base64.getEncoder().encodeToString(Files.readAllBytes(page))) : "Identical pages";
            }
        }
        Path original = root.resolve("fronts/proof-1.png");
        Files.write(original, new byte[]{42});
        try {
            Fixtures.main(new String[]{root.toString()});
            throw new AssertionError("Fixture generator must refuse existing files");
        } catch (FileAlreadyExistsException expected) {
            assert Files.size(original) == 1;
        }
    }
}
