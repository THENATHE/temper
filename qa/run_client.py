"""Launch an isolated Minecraft 26.4 test client on a private Xvfb display.

Usage: python3 -I qa/run_client.py <label> [--mod JAR]...

Run ./gradlew qaClientLaunch first: it writes build/qa/client-launch.json. The client has Fabric API, Temper's jar, the
QA driver (src/clientqa) and any jars given with --mod.

Linux only; needs Xvfb, and Java 25 from JAVA_HOME or the PATH.

The client is kept light: a 2 GB heap, render distance 4 and the lowest simulation distance. It starts its own Xvfb on a
free display (:120 and up) with an environment that has no Wayland variables, X11 forced for SDL and GLFW, and a
private empty XDG_RUNTIME_DIR, so no window can open on the desktop session. The first check after launch reads
/proc/<pid>/environ to confirm it. Results go to qa/runs/<label>.
"""
import argparse
import hashlib
import json
import os
import shutil
import subprocess
import time
from pathlib import Path

QA = Path(__file__).resolve().parent
PROJECT = QA.parent
JAVA = Path(os.environ["JAVA_HOME"]) / "bin/java" if "JAVA_HOME" in os.environ else Path(shutil.which("java") or "java")
LOOM_LAUNCH = PROJECT / ".gradle/loom-cache/launch.cfg"
FORBIDDEN = ("WAYLAND_DISPLAY", "WAYLAND_SOCKET", "EGL_PLATFORM")

parser = argparse.ArgumentParser()
parser.add_argument("label")
parser.add_argument("--mod", action="append", default=[], help="another mod's jar to run with")
args = parser.parse_args()

launch = json.loads((PROJECT / "build/qa/client-launch.json").read_text())
classpath = [Path(entry) for entry in launch["classpath"]]
if any(entry.name in ("main", "client") or entry.name.startswith("temper-0") for entry in classpath):
    raise SystemExit("the QA client's classpath already has Temper on it")
classpath.append(Path(launch["temper"]))


def loom_settings():
    """The asset index and folder Loom downloaded, from its launch config."""
    sections, current = {}, None
    for line in LOOM_LAUNCH.read_text().splitlines():
        if not line.startswith("\t"):
            current = line.strip()
            sections[current] = []
        else:
            sections[current].append(line.strip())
    client_args = sections.get("clientArgs", [])
    return client_args[client_args.index("--assetIndex") + 1], client_args[client_args.index("--assetsDir") + 1]


asset_index, assets_dir = loom_settings()
game = QA / "runs" / args.label
for folder in ("config", "saves", "screenshots", "mods", "qa-out", "data", "natives"):
    if (game / folder).exists():
        shutil.rmtree(game / folder)
game.mkdir(parents=True, exist_ok=True)
(game / "natives").mkdir()
(game / "mods").mkdir()
for jar in args.mod:
    shutil.copy(jar, game / "mods")
options = ("guiScale:2\npauseOnLostFocus:false\nrenderDistance:4\nsimulationDistance:5\nmaxFps:60\n"
           "onboardAccessibility:false\nrenderClouds:\"false\"\nfov:0.0\nskipMultiplayerWarning:true\n"
           "joinedFirstServer:true\ntutorialStep:none\n")
(game / "options.txt").write_text(options)
# The QA driver starts a dedicated server in here for a moment.
(game / "eula.txt").write_text("eula=true\n")
for stale in ("qa-result.json", "run-summary.json", "stop", "display.txt"):
    (game / stale).unlink(missing_ok=True)

command = ["choom", "-n", "500", "--", str(JAVA), "-Xmx2G", "-XX:ActiveProcessorCount=4",
           f"-Dorg.lwjgl.system.SharedLibraryExtractPath={game / 'natives'}"]
command += ["-Dfabric.client.gametest", "-Dfabric.client.gametest.timeout=12000", "-Dfabric.development=true",
            "-Dfabric.log.disableAnsi=true"]
command += ["-cp", os.pathsep.join(map(str, classpath)),
            "net.fabricmc.loader.impl.launch.knot.KnotClient",
            "--gameDir", str(game), "--version", "26.4", "--accessToken", "0", "--username", "Smith",
            "--assetsDir", assets_dir, "--assetIndex", asset_index]


def free_display():
    for number in range(120, 200):
        if not Path(f"/tmp/.X{number}-lock").exists() and not Path(f"/tmp/.X11-unix/X{number}").exists():
            return number
    raise SystemExit("no free X display between :120 and :199")


def client_environment(display):
    """Only what the client needs: X11 on our Xvfb and nothing that reaches the desktop session."""
    env = {key: value for key, value in os.environ.items()
           if key not in FORBIDDEN + ("QT_QPA_PLATFORM", "GDK_BACKEND", "SDL_VIDEODRIVER", "SDL_VIDEO_DRIVER",
                                      "XAUTHORITY", "DISPLAY")
           and not key.startswith("QT_WAYLAND")}
    env["DISPLAY"] = f":{display}"
    env["XDG_SESSION_TYPE"] = "x11"
    runtime = game / "runtime"
    if runtime.exists():
        shutil.rmtree(runtime)
    runtime.mkdir(mode=0o700)
    env["XDG_RUNTIME_DIR"] = str(runtime)
    env["SDL_VIDEO_DRIVER"] = "x11"
    env["SDL_VIDEODRIVER"] = "x11"
    return env


display = free_display()
xvfb = subprocess.Popen(["Xvfb", f":{display}", "-screen", "0", "1280x800x24", "-nolisten", "tcp"],
                        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
for _ in range(100):
    if Path(f"/tmp/.X11-unix/X{display}").exists():
        break
    time.sleep(0.1)
else:
    xvfb.terminate()
    raise SystemExit(f"Xvfb :{display} didn't start")
(game / "display.txt").write_text(f":{display}\n")
env = client_environment(display)
if any(key in env for key in FORBIDDEN) or env["DISPLAY"] != f":{display}" or any(Path(env["XDG_RUNTIME_DIR"]).iterdir()):
    xvfb.terminate()
    raise SystemExit("refusing to launch: the client environment could reach the desktop session")

environ_check = {}
outcome = None
try:
    with (game / "console.log").open("w") as log:
        client = subprocess.Popen(command, cwd=game, env=env, stdout=log, stderr=subprocess.STDOUT)
        # Confirm from the running Java process itself (choom execs into it) that it has no Wayland variables.
        time.sleep(3)
        environ = Path(f"/proc/{client.pid}/environ")
        if environ.exists():
            entries = environ.read_bytes().split(b"\0")
            names = {entry.split(b"=", 1)[0].decode(errors="replace") for entry in entries if entry}
            found = sorted(name for name in names if name in FORBIDDEN or name.startswith("WAYLAND"))
            display_entry = next((entry.decode() for entry in entries if entry.startswith(b"DISPLAY=")), None)
            exe = os.readlink(f"/proc/{client.pid}/exe")
            environ_check = {"pid": client.pid, "exe": exe, "waylandEntries": found, "display": display_entry}
            if found:
                client.kill()
                raise SystemExit(f"client environment has Wayland entries {found}; killed it")
        try:
            deadline = time.monotonic() + 1800
            while client.poll() is None and not (game / "stop").exists():
                if time.monotonic() > deadline:
                    raise subprocess.TimeoutExpired(command, 1800)
                time.sleep(1)
            if client.poll() is None:
                client.terminate()
            outcome = client.wait(timeout=60)
        except subprocess.TimeoutExpired:
            client.kill()
            outcome = client.wait()
finally:
    xvfb.terminate()
    xvfb.wait(timeout=30)

summary = {"label": args.label, "display": f":{display}", 
           "exit": outcome, "environCheck": environ_check,
           "mods": [{"file": entry.name, "sha256": hashlib.sha256(entry.read_bytes()).hexdigest()}
                    for entry in classpath if entry.name.startswith(("fabric-api-0", "temper-"))]
                   + [{"file": Path(jar).name} for jar in args.mod]}
result = game / "qa-result.json"
if result.exists():
    data = json.loads(result.read_text())
    summary["passed"] = data.get("passed")
    summary["failed"] = [check for check in data.get("checks", []) if not check["passed"]]
    summary["checks"] = len(data.get("checks", []))
(game / "run-summary.json").write_text(json.dumps(summary, indent=2))
print(json.dumps(summary, indent=1))
