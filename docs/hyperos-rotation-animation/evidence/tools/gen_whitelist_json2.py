import re, json, os

base = r"D:\work\.toolchain\downloads\rot-research"
text = open(os.path.join(base, "framework-ext-res-dump.txt"), encoding="utf-16", errors="replace").read()
lines = text.splitlines()


def arr(name):
    for i, line in enumerate(lines):
        if ("array/" + name) in line and "resource 0x" in line:
            chunk = []
            for line2 in lines[i + 1:]:
                if line2.startswith("    resource 0x"):
                    break
                chunk.append(line2)
            return re.findall(r'"([^"]*)"', "\n".join(chunk))
    raise SystemExit("not found " + name)


pkgs = arr("screen_rotation_animation_package_list")
acts = arr("screen_rotation_animation_activity_list")
print(len(pkgs), len(acts))
type_map = {"topVideo": 1, "centerTopVideo": 2, "centerVideo": 3, "center": 4, "ui": 5}


def parse_pkg(s):
    p = s.split(",")
    typ = p[1] if len(p) == 2 else ""
    return {"raw": s, "package": p[0], "typeName": typ, "type": type_map.get(typ, "default"), "recognized": typ in type_map}


def parse_act(s):
    p = s.split(",")
    typ = ""
    policies = []
    if len(p) == 2:
        parts = p[1].split(":")
        typ = parts[0]
        policies = parts[1:]
    policy_bits = 0
    for pol in policies:
        if pol == "captureScreenShot":
            policy_bits |= 1
    return {"raw": s, "component": p[0], "typeName": typ, "type": type_map.get(typ, "default"),
            "recognized": typ in type_map, "policies": policies, "policyBits": policy_bits, "malformed": len(p) != 2}


data = {
    "meta": {
        "source": "/system_ext/framework/framework-ext-res/framework-ext-res.apk",
        "extractedFrom": "Xiaomi 17 (25113PN0EC / pudding), HyperOS 4.0.8.0.XPCCNXM (OS4.0), Android 17 (SDK 37), build CP2A.260605.016",
        "note": "sw600dp configurations define empty arrays; these local lists apply to phone configuration only. Cloud data (module miuiScreenRotationAnimation) overrides them at runtime."
    },
    "typeMap": {"topVideo": 1, "centerTopVideo": 2, "centerVideo": 3, "center": 4, "ui": 5, "unrecognized": "default"},
    "defaultTypeByDevice": {"normalPhone": 4, "tabletOrUnfoldedFoldOrFoldedFlip": 0, "invalid": -1},
    "policyBits": {"captureScreenShot": 1},
    "resources": {
        "screen_rotation_animation_activity_list": {"id": "0x11030156", "decimal": 285409622},
        "screen_rotation_animation_package_list": {"id": "0x11030157", "decimal": 285409623}
    },
    "cloud": {"module": "miuiScreenRotationAnimation",
              "activityKey": "screen_rotation_animation_activity_list",
              "packageKey": "screen_rotation_animation_package_list",
              "format": ["package,type", "component,type:policy1:policy2"],
              "override": "non-empty JSONArray replaces the whole map; empty/invalid data is ignored"},
    "packageWhitelistRaw": pkgs,
    "packageWhitelist": [parse_pkg(s) for s in pkgs],
    "activityWhitelistRaw": acts,
    "activityWhitelist": [parse_act(s) for s in acts],
    "parserNotes": [
        "Activity entries are split by ','. Only exactly two fields are recognized: [component, type[:policy...]].",
        "Policy tokens are split by ':' from the second field; only 'captureScreenShot' sets bit 0 (value 1).",
        "Two local entries are effectively malformed for this parser and resolve to the device default type: 'com.android.browser/.BrowserSettingsActivity,ui,centerTopVideo' (three comma fields) and 'com.autonavi.minimap/com.autonavi.map.activity.NewMapActivity,fullscreen' (unknown type 'fullscreen')."
    ]
}
out = r"D:\work\bdFun\docs\hyperos-rotation-animation\data\whitelist.json"
os.makedirs(os.path.dirname(out), exist_ok=True)
json.dump(data, open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
print("wrote", out)
