"""Creates the wanted simulator and prints UDID=... and DEVICE=... (for $GITHUB_ENV).
Usage: python3 scripts/ios/create_sim.py "<model>" <iOS major>
Falls back to the closest model of the same family / newest runtime, and says so."""
import json
import re
import subprocess
import sys


def simctl(*a):
    return subprocess.run(["xcrun", "simctl", *a], capture_output=True, text=True, check=True).stdout


def _version_key(runtime):
    return [int(x) for x in re.findall(r"\d+", runtime.get("version", ""))]


def select_simulator(data, wanted, major):
    rts = sorted(
        (
            r for r in data.get("runtimes", [])
            if r.get("isAvailable") and ".SimRuntime.iOS" in r.get("identifier", "")
        ),
        key=_version_key,
    )
    if not rts:
        sys.exit("No iOS runtime on this Mac")
    major_str = str(major)
    rt = (
        [r for r in rts if (_version_key(r) and str(_version_key(r)[0]) == major_str)]
        or rts
    )[-1]
    types = {t["name"]: t for t in rt.get("supportedDeviceTypes") or data.get("devicetypes", [])}
    if not types:
        sys.exit(f"No iOS simulator device types available for iOS {rt.get('version', '')}")
    if wanted in types:
        model = wanted
    else:
        family = "iPad" if wanted.startswith("iPad") else "iPhone"
        candidates = [n for n in types if n.startswith(family)] or list(types)
        model = candidates[-1]
    return model, types[model], rt


def main(argv=None):
    args = sys.argv[1:] if argv is None else argv
    wanted, major = args[0], args[1]
    data = json.loads(simctl("list", "-j", "devicetypes", "runtimes"))
    model, device_type, rt = select_simulator(data, wanted, major)
    if model != wanted:
        print(f"{wanted} not available for iOS {rt['version']}: using {model}", file=sys.stderr)
    print("UDID=" + simctl("create", "Tester", device_type["identifier"], rt["identifier"]).strip())
    print(f"DEVICE={model}, iOS {rt['version']}")


if __name__ == "__main__":
    main()
