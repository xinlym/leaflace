package leaflace;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import static leaflace.Words.Key.*;

/** Host-side Android state tests and resource checks. No framework emulation. */
public final class AndroidCheck {
    static String source(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get("android/src/leaflace/" + name + ".java")), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        Document manifest = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse("android/AndroidManifest.xml");
        Element app = manifest.getDocumentElement();
        assert app.getAttribute("package").equals("com.xinlym.leaflace");
        assert app.getAttribute("android:versionName").equals("1.0.0");
        assert manifest.getElementsByTagName("uses-permission").getLength() == 0;
        Element sdk = (Element) manifest.getElementsByTagName("uses-sdk").item(0);
        assert sdk.getAttribute("android:minSdkVersion").equals("26");
        assert sdk.getAttribute("android:targetSdkVersion").equals("35");
        Element application = (Element) manifest.getElementsByTagName("application").item(0);
        assert application.getAttribute("android:allowBackup").equals("false");
        Element activity = (Element) manifest.getElementsByTagName("activity").item(0);
        assert activity.getAttribute("android:name").equals("leaflace.MainActivity");
        String picker = source("Documents");
        assert picker.contains("ACTION_OPEN_DOCUMENT") && picker.contains("CATEGORY_OPENABLE");
        assert picker.contains("image/*") && picker.contains("EXTRA_ALLOW_MULTIPLE, true");
        assert picker.contains("EXTRA_LOCAL_ONLY, true") && picker.contains("EXTRA_INITIAL_URI");
        assert picker.contains("com.android.providers.downloads.documents") && picker.contains("getClipData()");
        assert picker.contains("OpenableColumns.DISPLAY_NAME") && picker.contains("Core.check(");
        assert picker.contains("Core.MAX_SIDE") && !picker.contains("takePersistableUriPermission");
        assert picker.contains("ACTION_CREATE_DOCUMENT") && picker.contains("application/zip");
        assert picker.contains("DocumentsContract.deleteDocument") && picker.contains("Core.write(");
        assert picker.contains("getStatSize()") && !picker.contains("openOutputStream(");
        assert !Documents.accepts("source.zip", "one", 0, Collections.singletonList("one"));
        assert !Documents.accepts("source.jpg", "zip", 0, Collections.emptyList());
        assert !Documents.accepts("pages.zip", "zip", 1, Collections.emptyList());
        assert !Documents.accepts("pages.zip", "zip", -1, Collections.emptyList());
        assert Documents.accepts("pages.ZIP", "zip", 0, Collections.singletonList("one"));
        String code = source("MainActivity");
        assert android.app.Activity.class.isAssignableFrom(Class.forName("leaflace.MainActivity", false,
                AndroidCheck.class.getClassLoader()));
        assert code.contains("setOnApplyWindowInsetsListener") && code.contains("setBackgroundColor(WHITE)");
        assert code.contains("ScrollView") && code.contains("Typeface.MONOSPACE");
        assert code.contains("state_focused") && code.contains("setStateListAnimator(null)");
        assert code.contains("setMinHeight(dp(48))") && code.contains("setCornerRadius(dp(8))");
        assert code.contains("requestRectangleOnScreen") && code.contains("setBreakStrategy");
        assert code.contains("Session.stackInputs(") && code.contains("Session.stackPages(");
        assert Session.stackInputs(320, 1.2f) && Session.stackInputs(400, 1.2f);
        assert !Session.stackInputs(412, 1f) && !Session.stackInputs(600, 1.2f);
        assert Session.stackPages(412, 1f) && !Session.stackPages(800, 1.2f);
        assert code.contains("Core.number(") && code.contains("CHECKING") && code.contains("WRITING");
        assert code.contains("Documents.archive()") && code.contains("Documents.images()");
        assert code.contains("Documents.read(") && code.contains("Documents.save(");
        assert code.contains("onRetainNonConfigurationInstance") && code.contains("getLastNonConfigurationInstance");
        assert code.contains("getSharedPreferences(") && code.contains("Session.language(");
        assert code.contains("Words.CODES") && code.contains(".getLocales().get(0)");
        assert Session.stackInputs(375, 1f); // Reserve three count digits even at 500 scans.
        assert Session.stackHeader(320, 1.2f) && !Session.stackHeader(390, 1f);
        assert code.contains("Session.stackHeader(") && code.contains("setBackgroundTintList(null)");
        Session session = new Session();
        assert session.reverse && !session.canExport() && session.message == null;
        Core.Source a = file("a.png"), b = file("b.png"), c = file("c.png"), d = file("d.png");
        session.selected(true, Arrays.asList(a, b), null);
        assert session.message == null && !session.canExport();
        session.selected(false, Arrays.asList(c), null);
        assert session.message == MISMATCH && !session.canExport();
        session.selected(false, Arrays.asList(c,d), null);
        assert session.canExport() && session.pages.equals(Arrays.asList(a,d,b,c));
        session.toggle();
        assert !session.reverse && session.pages.equals(Arrays.asList(a,c,b,d));
        session.busy(WRITING);
        assert !session.canExport() && session.message == WRITING;
        session.saved(WRITE_ERROR);
        assert session.canExport() && session.message == WRITE_ERROR;
        languageRestart(session);
        session.saved(null);
        assert session.message == SAVED && session.canExport();
        session.selected(false, Arrays.asList(c,a), null);
        assert !session.canExport() && session.message == DUPLICATE;
        session.selected(false, null, INVALID);
        assert session.backs.isEmpty() && session.fronts.size() == 2 && session.message == INVALID;
        session.toggle();
        assert !session.canExport() && session.message == INVALID;
    }

    static Core.Source file(String name) {
        return new Core.Source() {
            public String name() { return name; }
            public String id() { return name; }
            public java.io.InputStream open() { throw new AssertionError(); }
        };
    }

    // Persist through the Android preferences API, substituting just the backing store.
    static void languageRestart(Session session) {
        String[] stored = {null};
        android.content.SharedPreferences settings = (android.content.SharedPreferences)
                java.lang.reflect.Proxy.newProxyInstance(AndroidCheck.class.getClassLoader(),
                        new Class<?>[]{android.content.SharedPreferences.class,
                                android.content.SharedPreferences.Editor.class}, (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "edit": return proxy;
                                case "putString": stored[0] = (String)args[1]; return proxy;
                                case "getString": return stored[0] == null ? args[1] : stored[0];
                                case "apply": return null;
                                default: throw new AssertionError(method);
                            }
                        });
        assert Session.language(settings) == 0;
        List<Core.Source> pages = session.pages;
        for (int index : new int[]{1, 2, 3, 4, 0}) {
            Session.choose(settings, index);
            assert Session.language(settings) == index;
            assert stored[0].equals(Words.CODES[index]);
            Words words = new Words(Words.CODES[Session.language(settings)], Locale.JAPAN);
            assert words.get(session.message).equals(new Words(index == 0 ? "ja" : stored[0], Locale.US).get(WRITE_ERROR));
            assert session.pages == pages;
        }
        stored[0] = "unknown";
        assert Session.language(settings) == 0;
    }
}
