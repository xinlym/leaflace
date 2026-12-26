"""Capture release APKs on the workflow's disposable API 30 emulator."""

import hashlib
from pathlib import Path
import re
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET


LOCALES = {"en": "English", "zh-CN": "简体中文", "zh-TW": "繁體中文", "ja": "日本語"}
LANGUAGE = re.compile(r"Language|语言|語言|言語|English|简体中文|繁體中文|日本語", re.I)
APPS = [
    ("rawpick-audit", "v2.2.0", "RawPick-Android.apk", "cn.mccv.rawpick/.MainActivity",
     "d323b3484ae67fd974dfb6b530e5de966cf4e73586fcbe7f4725a07cab9fbf2d",
     ("Check files", "开始核对", "開始核對", "照合開始")),
    ("leaflace", "v1.0.0", "LeafLace-android.apk", "com.xinlym.leaflace/leaflace.MainActivity",
     "2ff35044aa94da58f074029eea6dfb07ac4724eaebfd582ff733523e50fafc54",
     ("Choose fronts", "选择正面", "選取正面", "表面を選択")),
    ("tallyfold", "v1.0.0", "TallyFold-android.apk", "com.xinlym.tallyfold/tallyfold.MainActivity",
     "1fd1424eb4d3cbf1c1279b5e687f32fbb352c2ac2ea394735108aadc68982614",
     ("Compare", "对比", "比對", "照合")),
    ("cueparcel", "v1.0.0", "CueParcel-android.apk", "com.xinlym.cueparcel/cueparcel.MainActivity",
     "5bffa074216e8340464c143a26a6372b57571e7a9f9ff675d4226c56a243c1ae",
     ("Choose SRT files", "选择 SRT 文件", "選擇 SRT 檔案", "SRT を選択")),
    ("packpace", "v1.0.0", "PackPace-android.apk", "com.xinlym.packpace/packpace.MainActivity",
     "dd4d4de5a0f21ce5fe2271be5c2c07071942f2893de1193a402ce4e0730eebf8",
     ("Trip days", "旅行天数", "旅行天數", "旅行日数")),
    ("twinmark", "v1.0.0", "TwinMark-android.apk", "com.xinlym.twinmark/.MainActivity",
     "0e4b922b5b764cc72249933996bab3d575efddb6067912a5ca0bca9eff018faa",
     ("Plan marks", "规划标记", "規劃標記", "位置を計算")),
]


def center(node):
    bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
    if bounds:
        x, y, right, bottom = map(int, bounds.groups())
        if 0 <= x < right <= 1080 and 0 <= y < bottom <= 2160:
            return (x + right) // 2, (y + bottom) // 2


def label(node):
    return (node.get("text", "") + " " + node.get("content-desc", "")).strip()


def language_button(nodes):
    # A Spinner may expose its selected language only through a child TextView.
    candidates = []
    for node in nodes:
        x, y = center(node)
        if y > 720 or node.get("enabled") == "false":
            continue
        spinner = node.get("class", "").endswith("Spinner")
        if spinner or LANGUAGE.search(label(node)):
            priority = 0 if spinner else 1 if node.get("clickable") == "true" else 2
            candidates.append((priority, y, x))
    if not candidates:
        raise ValueError("no language control near the top")
    _, y, x = min(candidates)
    return x, y


def menu_labels(nodes):
    return {n.get("text") for n in nodes} & set(LOCALES.values())


def choice(nodes, locale):
    matches = [n for n in nodes if n.get("text") == LOCALES[locale] and n.get("enabled") != "false"]
    if len(menu_labels(nodes)) < 2 or len(matches) != 1:
        raise ValueError("language menu or exact option missing")
    return center(matches[0])


def verify_page(nodes, locale, marker):
    if len(menu_labels(nodes)) >= 2 or any(
        n.get("resource-id") in {"android:id/alertTitle", "android:id/parentPanel",
                                 "android:id/select_dialog_listview", "android:id/buttonPanel"}
        or re.search(r"PopupWindow|Dialog", n.get("class", "")) for n in nodes
    ):
        raise ValueError("dialog or language menu still visible")
    button = language_button(nodes)
    if not any(marker.casefold() in n.get(field, "").casefold()
               for n in nodes if center(n) != button and not LANGUAGE.search(label(n))
               for field in ("text", "content-desc")):
        raise ValueError(f"missing UI evidence for {locale}")
    return button


def adb(*args, timeout=15):
    return subprocess.check_output(["adb", "-s", "emulator-5554", *args], timeout=timeout)


def shell(*args, timeout=15):
    return adb("shell", *args, timeout=timeout).decode().strip()


def screen(package):
    # A failed dump must never reuse the previous hierarchy.
    path = "/sdcard/docs-locales.xml"
    shell("rm", "-f", path)
    shell("uiautomator", "dump", path)
    root = ET.fromstring(adb("exec-out", "cat", path))
    nodes = [n for n in root.iter("node") if center(n)]
    if not nodes or any(n.get("package") != package for n in nodes):
        raise ValueError("unexpected active window")
    return nodes


def foreground(activity):
    package, cls = activity.split("/")
    if cls.startswith(package + "."):
        cls = cls[len(package):]
    prefix = rf"(?:{re.escape(package)})?" if cls.startswith(".") else ""
    component = re.escape(package) + "/" + prefix + re.escape(cls) + r"(?=[ }])"
    if not re.search(r"ResumedActivity[^\n]*\s" + component, shell("dumpsys", "activity", "activities")):
        raise ValueError("activity is not resumed")
    windows = shell("dumpsys", "window")
    if not re.search(r"mCurrentFocus=Window\{\S+ u0 " + component, windows):
        raise ValueError("activity does not have window focus")
    for window in re.split(r"Window #\d+ Window\{", windows)[1:]:
        if re.search(r"ty=(TOAST|APPLICATION_OVERLAY|SYSTEM_ALERT|SYSTEM_ERROR)\b", window) and "isOnScreen=true" in window:
            raise ValueError("visible overlay")


def wait_ui(activity, check, *, menu=False):
    package = activity.split("/")[0]
    nodes = []
    for attempt in range(5):
        time.sleep(0.7)
        try:
            if "mInputShown=true" in shell("dumpsys", "input_method"):
                shell("input", "keyevent", "KEYCODE_BACK")
                raise ValueError("keyboard visible")
            nodes = screen(package)
            if not menu:
                foreground(activity)
            return check(nodes)
        except (ValueError, ET.ParseError, subprocess.SubprocessError) as exc:
            if attempt == 4:
                sample = " | ".join(label(n)[:50] for n in nodes if label(n))
                raise RuntimeError(f"{exc}; UI {sample[:320]!r}") from exc


def tap(point):
    shell("input", "tap", *map(str, point))


def screenshot():
    png = adb("exec-out", "screencap", "-p")
    if (not png.startswith(b"\x89PNG\r\n\x1a\n") or not png.endswith(b"IEND\xaeB`\x82")
            or png[16:24] != (1080).to_bytes(4) + (2160).to_bytes(4)):
        raise ValueError("incomplete PNG or incorrect screen size")
    return png


def install(repo, version, filename, digest):
    url = f"https://github.com/xinlym/{repo}/releases/download/{version}/{filename}"
    with tempfile.TemporaryDirectory() as temp:
        apk = Path(temp) / filename
        subprocess.run(["curl", "-fsSL", "--proto", "=https", "--proto-redir", "=https",
                        "--retry", "2", "--max-time", "60", "-o", apk, url], check=True, timeout=100)
        with apk.open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != digest:
                raise ValueError("APK SHA256 mismatch")
        if b"Success" not in adb("install", str(apk), timeout=60):
            raise ValueError("installation failed")


def main():
    failed = []
    for repo, version, filename, activity, digest, markers in APPS:
        package = activity.split("/")[0]
        folder = Path("shots") / repo
        stage = "install"
        try:
            print(f"Installing {repo} {version}", flush=True)
            install(repo, version, filename, digest)
            stage = "launch"
            if "Status: ok" not in shell("am", "start", "-W", "-n", activity, timeout=30):
                raise ValueError("launch failed")
            for locale, marker in zip(LOCALES, markers, strict=True):
                stage = locale
                if locale != "en":
                    tap(button)
                    tap(wait_ui(activity, lambda nodes: choice(nodes, locale), menu=True))
                check = lambda nodes: verify_page(nodes, locale, marker)
                button = wait_ui(activity, check)
                png = screenshot()
                # Discard a frame if focus or the translated page changed during capture.
                foreground(activity)
                check(screen(package))
                target = folder / locale / "android.png"
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(png)
                print(f"Verified {target}", flush=True)
        except Exception as exc:
            failed.append(repo)
            print(f"{repo} {stage} failed: {exc}", flush=True)
            if stage != "install":
                try:
                    foreground(activity)
                    png = screenshot()
                    folder.mkdir(parents=True, exist_ok=True)
                    (folder / f"debug-{stage}.png").write_bytes(png)
                except (ValueError, subprocess.SubprocessError, OSError):
                    print("No safe debug frame available")
        finally:
            try:
                shell("am", "force-stop", package)
            except subprocess.SubprocessError:
                print(f"Could not stop {repo}")
    if failed:
        raise SystemExit("Failed apps: " + ", ".join(failed))


if __name__ == "__main__":
    main()
