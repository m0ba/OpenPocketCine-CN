#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Install the OpenPocketCine Vela RPK on a Xiaomi Watch S3 through Mi Fitness.

The script:
  1. finds/downloads the latest release RPK and verifies SHA256;
  2. checks ADB, the phone and Mi Fitness;
  3. launches Mi Fitness's hidden Third App Support page;
  4. automates package entry, file selection and installation;
  5. reports whether installation could be verified.

Requires: Python 3.8+, adb, an unlocked phone, USB debugging, USB debugging
(Security settings), USB installation, and Mi Fitness paired with the watch.
No Android SDK/JDK is required for this installer.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shlex
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path
from typing import Callable, Iterable, Optional

REPO = "m0ba/OpenPocketCine-CN"
ROOT = Path(__file__).resolve().parents[2]
LAUNCH_DEX = Path(__file__).with_name("launch.dex")
WATCH_PACKAGE_HINT = "com.opencapture.openpocketcine.watch"
OLD_POCKETWRIST = "com.haocode.pocketwrist"
MI_FITNESS_PACKAGES = ("com.mi.health", "com.xiaomi.wearable", "com.xiaomi.wearable.chn")
GITHUB_HEADERS = {"User-Agent": "OpenPocketCine-CN-watch-installer"}
RPK_REMOTE_DIR = "/sdcard/Xiaomi-band"
LAUNCH_REMOTE = "/data/local/tmp/opc-watch-launch.dex"


class InstallError(RuntimeError):
    pass


def log(message: str) -> None:
    print(message, flush=True)


def run(
    command: list[str],
    *,
    check: bool = True,
    timeout: int = 90,
    capture: bool = True,
) -> subprocess.CompletedProcess[str]:
    try:
        result = subprocess.run(
            command,
            text=True,
            stdout=subprocess.PIPE if capture else None,
            stderr=subprocess.STDOUT if capture else None,
            timeout=timeout,
            check=False,
        )
    except FileNotFoundError as exc:
        raise InstallError(f"找不到命令：{command[0]}") from exc
    except subprocess.TimeoutExpired as exc:
        raise InstallError(f"命令超时：{' '.join(command)}") from exc
    if check and result.returncode != 0:
        output = (result.stdout or "").strip()
        raise InstallError(f"命令失败：{' '.join(command)}\n{output}")
    return result


def find_adb(explicit: Optional[str]) -> str:
    candidates: list[Optional[str]] = [
        explicit,
        os.environ.get("ADB"),
        shutil.which("adb"),
    ]
    for env_name in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        value = os.environ.get(env_name)
        if value:
            candidates.append(str(Path(value) / "platform-tools" / "adb"))
    candidates.extend(
        [
            str(Path.home() / "Library/Android/sdk/platform-tools/adb"),
            str(Path.home() / "Android/Sdk/platform-tools/adb"),
            str(ROOT.parent / "tools/platform-tools/adb"),
        ]
    )
    for candidate in candidates:
        if candidate and Path(candidate).expanduser().is_file():
            return str(Path(candidate).expanduser())
    raise InstallError(
        "找不到 adb。请安装 Android Platform Tools，或使用 --adb /path/to/adb 指定。"
    )


def adb_devices(adb: str) -> list[tuple[str, str]]:
    output = run([adb, "devices", "-l"]).stdout or ""
    devices: list[tuple[str, str]] = []
    for line in output.splitlines()[1:]:
        line = line.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) >= 2:
            devices.append((parts[0], parts[1]))
    return devices


def select_serial(adb: str, requested: Optional[str]) -> str:
    devices = adb_devices(adb)
    if requested:
        state = next((state for serial, state in devices if serial == requested), None)
        if state is None:
            raise InstallError(f"ADB 设备 {requested} 不存在。")
        if state != "device":
            raise InstallError(f"ADB 设备 {requested} 状态为 {state}，请解锁并允许 USB 调试。")
        return requested

    ready = [serial for serial, state in devices if state == "device"]
    if not ready:
        unauthorized = [serial for serial, state in devices if state == "unauthorized"]
        if unauthorized:
            raise InstallError("手机 ADB 未授权。请解锁手机，重新插拔 USB，并在弹窗中允许调试。")
        raise InstallError("没有找到已授权的 ADB 手机。请打开 USB 调试并连接电脑。")
    if len(ready) > 1:
        rendered = "\n".join(f"  - {serial}" for serial in ready)
        raise InstallError(f"检测到多台设备，请用 --serial 指定：\n{rendered}")
    return ready[0]


class Adb:
    def __init__(self, executable: str, serial: str):
        self.executable = executable
        self.serial = serial

    def command(self, *args: str) -> list[str]:
        return [self.executable, "-s", self.serial, *args]

    def shell(self, command: str, *, check: bool = True, timeout: int = 90) -> str:
        result = run(self.command("shell", command), check=check, timeout=timeout)
        return (result.stdout or "").strip()

    def run(self, *args: str, check: bool = True, timeout: int = 90) -> str:
        result = run(self.command(*args), check=check, timeout=timeout)
        return (result.stdout or "").strip()

    def push(self, local: Path, remote: str) -> None:
        run(self.command("push", str(local), remote), timeout=180)


def http_json(url: str) -> dict:
    request = urllib.request.Request(url, headers=GITHUB_HEADERS)
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.load(response)


def download(url: str, destination: Path) -> None:
    destination.parent.mkdir(parents=True, exist_ok=True)
    temporary = destination.with_suffix(destination.suffix + ".part")
    last_error: Optional[Exception] = None
    for attempt in range(5):
        try:
            request = urllib.request.Request(url, headers=GITHUB_HEADERS)
            with urllib.request.urlopen(request, timeout=120) as response, temporary.open("wb") as handle:
                shutil.copyfileobj(response, handle, length=1024 * 1024)
            temporary.replace(destination)
            return
        except Exception as exc:
            last_error = exc
            temporary.unlink(missing_ok=True)
            time.sleep(2 + attempt * 2)
    raise InstallError(f"下载失败：{url}\n{last_error}")


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def parse_sums(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.is_file():
        return values
    for line in path.read_text(errors="replace").splitlines():
        parts = line.split()
        if len(parts) >= 2 and re.fullmatch(r"[0-9a-fA-F]{64}", parts[0]):
            values[Path(parts[-1]).name] = parts[0].lower()
    return values


def local_rpk() -> Optional[Path]:
    roots = [ROOT / "watch/dist", ROOT / "release-assets", Path.cwd()]
    candidates: list[Path] = []
    for root in roots:
        if root.is_dir():
            candidates.extend(root.glob("*.rpk"))
    if not candidates:
        return None
    return max(candidates, key=lambda path: path.stat().st_mtime)


def latest_release_tag() -> str:
    latest = f"https://github.com/{REPO}/releases/latest"
    last_error: Optional[Exception] = None
    final_url = ""
    for attempt in range(5):
        try:
            request = urllib.request.Request(latest, headers=GITHUB_HEADERS)
            with urllib.request.urlopen(request, timeout=60) as response:
                final_url = response.geturl().rstrip("/")
            break
        except Exception as exc:
            last_error = exc
            time.sleep(2 + attempt * 2)
    if not final_url:
        raise InstallError(f"无法访问 GitHub 最新 Release：{last_error}")
    match = re.search(r"/releases/tag/([^/?#]+)$", final_url)
    if not match:
        raise InstallError(f"无法识别 GitHub 最新 Release：{final_url}")
    return urllib.parse.unquote(match.group(1))


def latest_release_rpk() -> tuple[Path, str]:
    cache = Path(os.environ.get("XDG_CACHE_HOME", Path.home() / ".cache")) / "OpenPocketCine-CN"
    cache.mkdir(parents=True, exist_ok=True)
    tag = latest_release_tag()
    base = f"https://github.com/{REPO}/releases/download/{urllib.parse.quote(tag)}"
    sums_path = cache / f"SHA256SUMS-{tag}.txt"
    download(f"{base}/SHA256SUMS.txt", sums_path)
    sums = parse_sums(sums_path)
    rpk_name = next((name for name in sums if name.endswith(".rpk")), "")
    if not rpk_name:
        raise InstallError(f"Release {tag} 的 SHA256SUMS.txt 中没有 RPK。")
    rpk_path = cache / rpk_name
    expected = sums[rpk_name]
    if not rpk_path.is_file() or sha256(rpk_path) != expected:
        log(f"==> 下载最新手表中继：{rpk_name}")
        download(f"{base}/{urllib.parse.quote(rpk_name)}", rpk_path)
    actual = sha256(rpk_path)
    if actual != expected:
        raise InstallError("RPK SHA256 校验失败，请重试。")
    log(f"    SHA256 校验通过：{actual}")
    return rpk_path, tag


def rpk_package(rpk: Path) -> tuple[str, str, str]:
    if not zipfile.is_zipfile(rpk):
        raise InstallError(f"不是有效的 RPK/ZIP 文件：{rpk}")
    with zipfile.ZipFile(rpk) as archive:
        for name in ("manifest.json", "manifest-watch.json"):
            try:
                manifest = json.loads(archive.read(name))
            except (KeyError, json.JSONDecodeError):
                continue
            package = str(manifest.get("package", "")).strip()
            app_name = str(manifest.get("name", "OpenPocketCine 手表遥控")).strip()
            version = str(manifest.get("versionName", "")).strip()
            if package:
                return package, app_name, version
    raise InstallError("RPK 内没有找到可用的 manifest.json/package。")


def dump_ui(adb: Adb, timeout: int = 20) -> ET.Element:
    remote = "/sdcard/opc-watch-ui.xml"
    deadline = time.time() + timeout
    last_output = ""
    while time.time() < deadline:
        result = run(adb.command("shell", "uiautomator", "dump", remote), check=False, timeout=25)
        last_output = (result.stdout or "").strip()
        if result.returncode == 0 and "dumped" in last_output.lower():
            with tempfile.NamedTemporaryFile(suffix=".xml", delete=False) as temp:
                local = Path(temp.name)
            try:
                pull = run(adb.command("pull", remote, str(local)), check=False, timeout=25)
                if pull.returncode == 0 and local.is_file():
                    return ET.parse(local).getroot()
            finally:
                local.unlink(missing_ok=True)
        time.sleep(0.8)
    raise InstallError(f"无法读取手机界面结构。最后一次输出：{last_output}")


def node_text(node: ET.Element) -> str:
    return " ".join(
        value for value in (node.attrib.get("text", ""), node.attrib.get("content-desc", "")) if value
    ).strip()


def nodes_matching(root: ET.Element, predicate: Callable[[ET.Element], bool]) -> list[ET.Element]:
    return [node for node in root.iter("node") if predicate(node)]


def center(node: ET.Element) -> tuple[int, int]:
    match = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
    if not match:
        raise InstallError("界面元素没有可点击坐标。")
    left, top, right, bottom = map(int, match.groups())
    return (left + right) // 2, (top + bottom) // 2


def tap(adb: Adb, node: ET.Element) -> None:
    x, y = center(node)
    adb.shell(f"input tap {x} {y}")


def wait_text(
    adb: Adb,
    needles: Iterable[str],
    *,
    timeout: float,
    description: str,
    class_name: Optional[str] = None,
    exact: bool = False,
) -> ET.Element:
    wanted = tuple(value.casefold() for value in needles)
    deadline = time.time() + timeout
    seen: list[str] = []
    while time.time() < deadline:
        root = dump_ui(adb)
        seen = [node_text(node) for node in root.iter("node") if node_text(node)]
        for node in root.iter("node"):
            text = node_text(node).casefold()
            if not text:
                continue
            matched = text in wanted if exact else any(value in text for value in wanted)
            if not matched:
                continue
            if class_name and node.attrib.get("class") != class_name:
                continue
            return node
        time.sleep(0.8)
    sample = " / ".join(seen[:20])
    raise InstallError(f"未找到{description}。当前界面：{sample}")


def tap_text(
    adb: Adb,
    needles: Iterable[str],
    *,
    timeout: float,
    description: str,
    exact: bool = False,
) -> None:
    node = wait_text(adb, needles, timeout=timeout, description=description, exact=exact)
    tap(adb, node)


def wait_class(adb: Adb, class_name: str, *, timeout: float = 10) -> ET.Element:
    deadline = time.time() + timeout
    while time.time() < deadline:
        root = dump_ui(adb)
        for node in root.iter("node"):
            if node.attrib.get("class") == class_name:
                return node
        time.sleep(0.8)
    raise InstallError(f"未找到界面控件 {class_name}。")


def enter_package(adb: Adb, package: str) -> None:
    log(f"==> 输入手表包名：{package}")
    tap_text(
        adb,
        ("click to input package name", "点击输入包名", "输入包名"),
        timeout=20,
        description="包名输入按钮",
    )
    edit = wait_class(adb, "android.widget.EditText", timeout=10)
    tap(adb, edit)
    adb.shell("input keyevent 123")
    adb.shell("input keyevent " + " ".join(["67"] * 100))
    mapping = {chr(ord("a") + i): 29 + i for i in range(26)}
    mapping.update({str(i): 7 + i for i in range(10)})
    mapping.update({".": 56, "_": 69, "-": 70})
    keycodes = [str(mapping[character]) for character in package.lower() if character in mapping]
    if not keycodes:
        raise InstallError("包名中没有可输入的字符。")
    adb.shell("input keyevent " + " ".join(keycodes))
    time.sleep(0.5)
    tap_text(adb, ("OK", "确定"), timeout=10, description="确认包名按钮", exact=True)
    time.sleep(1.2)


def tap_named_button(adb: Adb, texts: Iterable[str], timeout: float = 15) -> bool:
    try:
        tap_text(adb, texts, timeout=timeout, description="按钮 " + "/".join(texts), exact=True)
        return True
    except InstallError:
        return False


def launch_debug_page(adb: Adb, fitness_package: str) -> None:
    log("==> 启动 Mi Fitness Third App Support 调试页")
    adb.push(LAUNCH_DEX, LAUNCH_REMOTE)
    path_output = adb.shell(f"pm path {shlex.quote(fitness_package)}")
    apk = next((line.removeprefix("package:") for line in path_output.splitlines() if line.startswith("package:")), "")
    if not apk:
        raise InstallError("无法找到 Mi Fitness APK 路径。")
    command = (
        f"CLASSPATH={shlex.quote(LAUNCH_REMOTE)} app_process / LaunchFragment "
        f"{shlex.quote(apk)} {shlex.quote(fitness_package)}"
    )
    output = adb.shell(command, check=False)
    if "SUCCESS" not in output:
        raise InstallError(
            "Mi Fitness 调试页启动失败。可能是不兼容的 Mi Fitness 版本。\n" + output
        )
    time.sleep(3)


def select_rpk_in_picker(adb: Adb, rpk_name: str, timeout: float = 30) -> None:
    log("==> 自动选择 RPK 文件")
    deadline = time.time() + timeout
    folder_tapped = False
    while time.time() < deadline:
        root = dump_ui(adb)
        candidates = []
        for node in root.iter("node"):
            text = node_text(node)
            folded = text.casefold()
            if ".rpk" in folded and (rpk_name.casefold() in folded or folded.endswith(".rpk")):
                candidates.append(node)
        if candidates:
            candidates.sort(key=lambda node: (0 if rpk_name.casefold() in node_text(node).casefold() else 1))
            tap(adb, candidates[0])
            time.sleep(1.2)
            # Some DocumentsUI builds need a second confirmation.
            try:
                confirm = wait_text(
                    adb,
                    ("Open", "打开", "Select", "选择", "Done", "完成"),
                    timeout=2,
                    description="文件选择确认按钮",
                    exact=True,
                )
                if confirm is not None:
                    tap(adb, confirm)
            except InstallError:
                pass
            return
        if not folder_tapped:
            try:
                folder = wait_text(adb, ("Xiaomi-band", "Xiaomi band"), timeout=2, description="RPK 文件夹")
                tap(adb, folder)
                folder_tapped = True
                time.sleep(1)
                continue
            except InstallError:
                folder_tapped = True
        time.sleep(1)
    raise InstallError(
        f"文件选择器中没有自动找到 {rpk_name}。请在手机上打开 Xiaomi-band 文件夹并选择该 RPK。"
    )


def verify_install(adb: Adb, package: str, timeout: float = 120) -> bool:
    log("==> 等待安装结果")
    deadline = time.time() + timeout
    while time.time() < deadline:
        root = dump_ui(adb)
        text = "\n".join(node_text(node) for node in root.iter("node")).casefold()
        if any(value in text for value in ("install success", "installed successfully", "安装成功", "安装完成")):
            return True
        if any(value in text for value in ("install failed", "installation failed", "安装失败", "not found")):
            return False
        if any(value in text for value in ("go third app list", "第三方应用列表")):
            if tap_named_button(adb, ("go third app list", "第三方应用列表"), timeout=2):
                time.sleep(3)
                listing = dump_ui(adb)
                listing_text = "\n".join(node_text(node) for node in listing.iter("node"))
                if package in listing_text or "OpenPocketCine" in listing_text:
                    return True
        time.sleep(2)
    return False


def check_phone(adb: Adb) -> tuple[str, str]:
    model = adb.shell("getprop ro.product.model", check=False) or "未知机型"
    log(f"==> 手机：{model} ({adb.serial})")
    adb.shell("svc power stayon usb", check=False)
    adb.shell("input keyevent KEYCODE_WAKEUP", check=False)
    adb.shell("wm dismiss-keyguard", check=False)
    window = adb.shell("dumpsys window", check=False)
    if "mDreamingLockscreen=true" in window:
        raise InstallError("手机仍处于锁屏状态。请先解锁手机。")
    security_probe = adb.shell("input keyevent 0", check=False)
    if "SecurityException" in security_probe or "INJECT_EVENTS" in security_probe:
        raise InstallError(
            "ADB 无法注入触控。请在开发者选项打开“USB 调试（安全设置）”和“USB 安装”。"
        )
    fitness = ""
    for package in MI_FITNESS_PACKAGES:
        path = adb.shell(f"pm path {shlex.quote(package)}", check=False)
        if path.startswith("package:"):
            fitness = package
            break
    if not fitness:
        raise InstallError("手机中没有找到 Mi Fitness（com.mi.health / com.xiaomi.wearable）。")
    log(f"==> Mi Fitness：{fitness}")
    return model, fitness


def main() -> int:
    parser = argparse.ArgumentParser(description="通过 ADB 一键安装 OpenPocketCine 手表 RPK")
    parser.add_argument("--rpk", type=Path, help="指定本地 RPK；省略时自动下载最新 Release")
    parser.add_argument("--serial", help="ADB 设备序列号；只有一台设备时可省略")
    parser.add_argument("--adb", help="adb 可执行文件路径")
    parser.add_argument("--uninstall", action="store_true", help="安装前卸载当前手表应用")
    parser.add_argument("--remove-pocketwrist", action="store_true", help="尝试卸载旧 PocketWrist")
    parser.add_argument("--no-download", action="store_true", help="只使用本地 RPK，不访问 GitHub")
    parser.add_argument("--dry-run", action="store_true", help="只检查环境、RPK 和包名，不修改手机")
    parser.add_argument("--timeout", type=int, default=120, help="等待安装结果的最长秒数")
    args = parser.parse_args()

    adb_path = find_adb(args.adb)
    serial = select_serial(adb_path, args.serial)
    adb = Adb(adb_path, serial)
    model, fitness = check_phone(adb)

    if args.rpk:
        rpk = args.rpk.expanduser().resolve()
        source = "用户指定"
    elif args.no_download:
        rpk = local_rpk()
        if rpk is None:
            raise InstallError("仓库中没有找到本地 RPK，请去掉 --no-download 或指定 --rpk。")
        source = "本地文件"
    else:
        local = local_rpk()
        if local is not None:
            rpk = local
            source = "仓库本地文件"
        else:
            rpk, release_tag = latest_release_rpk()
            source = f"GitHub Release {release_tag}"
    if not rpk.is_file():
        raise InstallError(f"RPK 不存在：{rpk}")
    package, app_name, version = rpk_package(rpk)
    log(f"==> RPK：{rpk.name}")
    log(f"==> 手表应用：{app_name} {version}")
    log(f"==> 包名：{package}")
    log(f"==> 来源：{source}")

    if args.dry_run:
        log("==> dry-run 检查通过，未修改手机。")
        return 0

    device_rpk = f"{RPK_REMOTE_DIR}/{rpk.name}"
    adb.shell(f"mkdir -p {shlex.quote(RPK_REMOTE_DIR)}", check=False)
    adb.shell(f"rm -f {RPK_REMOTE_DIR}/*.rpk", check=False)
    adb.push(rpk, device_rpk)
    # A second copy in Download makes the file visible in Recent/Downloads pickers.
    adb.push(rpk, f"/sdcard/Download/{rpk.name}")

    launch_debug_page(adb, fitness)

    if args.remove_pocketwrist:
        enter_package(adb, OLD_POCKETWRIST)
        log("==> 尝试卸载旧 PocketWrist")
        if tap_named_button(adb, ("uninstall third app", "卸载第三方应用")):
            tap_named_button(adb, ("OK", "确定", "Uninstall", "卸载"), timeout=5)
            time.sleep(3)

    enter_package(adb, package)
    if args.uninstall:
        log("==> 卸载旧版 OpenPocketCine 手表应用")
        if tap_named_button(adb, ("uninstall third app", "卸载第三方应用")):
            tap_named_button(adb, ("OK", "确定", "Uninstall", "卸载"), timeout=5)
            time.sleep(3)

    log("==> 打开安装文件选择器")
    if not tap_named_button(adb, ("install third app", "安装第三方应用")):
        # Re-enter the package if the debug page reset after uninstall.
        enter_package(adb, package)
        if not tap_named_button(adb, ("install third app", "安装第三方应用"), timeout=20):
            raise InstallError("没有找到“install third app”按钮。")
    time.sleep(2)
    select_rpk_in_picker(adb, rpk.name)

    if verify_install(adb, package, timeout=max(30, args.timeout)):
        log("")
        log("✅ 安装成功，已确认手表应用出现在 Third App 列表中。")
        log("   请在手表应用列表打开“OpenPocketCine 手表遥控”。")
        return 0

    log("")
    log("⚠️ RPK 已提交，但脚本没有自动确认安装结果。")
    log("   请在 Mi Fitness 的 Third App Support 页面查看状态，")
    log("   然后在手表应用列表确认是否出现“OpenPocketCine 手表遥控”。")
    return 4


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except InstallError as exc:
        print(f"\n❌ {exc}", file=sys.stderr)
        raise SystemExit(2)
