package leaflace;

import android.content.SharedPreferences;
import java.util.Arrays;
import java.util.List;
import static java.util.Collections.emptyList;
import static leaflace.Words.Key.*;

/** Main-thread state. Only the language preference is stored on disk. */
final class Session {
    List<Core.Source> fronts = emptyList(), backs = emptyList(), pages = emptyList();
    boolean reverse = true;
    Words.Key message;

    boolean busy() { return message == CHECKING || message == WRITING; }
    void busy(Words.Key progress) { message = progress; }
    boolean canExport() { return !busy() && !pages.isEmpty(); }
    void saved(Words.Key error) { message = error == null ? SAVED : error; }

    void selected(boolean front, List<Core.Source> checked, Words.Key error) {
        if (front) fronts = error == null ? checked : emptyList();
        else backs = error == null ? checked : emptyList();
        pages = emptyList();
        message = error;
        plan();
    }

    void toggle() {
        reverse = !reverse;
        plan();
    }

    private void plan() {
        if (fronts.isEmpty() || backs.isEmpty()) return;
        try {
            pages = Core.plan(fronts, backs, reverse);
            message = null;
        } catch (Core.Failure failure) {
            pages = emptyList();
            message = failure.key;
        }
    }

    static int language(SharedPreferences prefs) {
        return Math.max(0, Arrays.asList(Words.CODES).indexOf(prefs.getString("language", "auto")));
    }

    static void choose(SharedPreferences prefs, int index) {
        prefs.edit().putString("language", Words.CODES[index]).apply();
    }

    static boolean stackHeader(int widthDp, float scale) { return widthDp < 64 + 232 * scale; }
    // Leave room for two touch targets and three-digit counts at large text sizes.
    static boolean stackInputs(int widthDp, float scale) { return widthDp < 72 + 312 * scale; }
    static boolean stackPages(int widthDp, float scale) { return widthDp < 96 + 432 * scale; }
}
