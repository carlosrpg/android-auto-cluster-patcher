"""Turn the car's own Android Auto receiver into an ordinary app that also draws on the instrument cluster.

Usage: python apply.py <decoded APK folder> <versionCode> <versionName>   (a fresh apktool decode; patch.sh runs it)

Privileged calls: `invoke-virtual {regs}, Lcls;->m(args)R` becomes
`invoke-static {regs}, Lcom/carlosrpg/autosink/Safe;->m(Lcls;args)R`, so registers never change. Safe makes the original
call and, if it is refused, logs it (tag AASinkSafe) and returns a default.
Every edit fails the build when it does not find what it expects.
"""
import hashlib
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(sys.argv[1])
SMALI = ROOT / "smali"
HERE = Path(__file__).resolve().parent.parent
def edit(name, *changes):
    """Each change is (old, new); every old must be in the file exactly once."""
    path = ROOT / name
    text = path.read_text(encoding="utf-8")
    for old, new in changes:
        assert text.count(old) == 1, f"{name}: found {text.count(old)} times, expected 1: {old[:90]}"
        text = text.replace(old, new)
    path.write_bytes(text.encode("utf-8"))


# 1. An ordinary app next to the stock one: its own package, no system uid.
edit("AndroidManifest.xml",
     (' package="com.google.android.projection.sink"', ' package="com.carlosrpg.autosink"'),
     (' android:sharedUserId="android.uid.system"', ""),
     ('    <permission android:name="com.desaysv.permission.ACCESS_ANDROID_AUTO_SERVICE" android:protectionLevel="signature"/>\n', ""),
     (' android:permission="com.desaysv.permission.ACCESS_ANDROID_AUTO_SERVICE"', ""),
     ('"com.google.android.projection.sink.androidx-startup"', '"com.carlosrpg.autosink.androidx-startup"'),
     ('android:extractNativeLibs="false"', 'android:extractNativeLibs="true"'),
     ('    <uses-permission android:name="android.permission.VIBRATE"/>',
      '    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>\n    <uses-permission android:name="android.permission.VIBRATE"/>'),
     # else the service, started at boot, gets no microphone or location
     ('<service android:enabled="true" android:exported="true" android:name="com.desaysv.auto.projection.AndroidAutoService"',
      '<service android:foregroundServiceType="connectedDevice|location|microphone" android:enabled="true" android:exported="true" android:name="com.desaysv.auto.projection.AndroidAutoService"'))

# 2. The instrument cluster. The receiver has a complete cluster output that this car's configuration never turns on.
AA = "smali/com/desaysv/auto/projection/"
INFO = "Lcom/desaysv/auto/projection/bean/VideoInfo;"
CONF = "Lcom/desaysv/auto/projection/repository/config/"
shutil.copytree(HERE / "smali", SMALI, dirs_exist_ok=True)
edit(AA + "repository/config/Config.smali", (".method public getWifiChanel()I", f""".method public getClusterVideoInfo(){INFO}
    .locals 1
    new-instance v0, {CONF}ClusterVideoConfig;
    invoke-direct {{v0}}, {CONF}ClusterVideoConfig;-><init>()V
    invoke-virtual {{v0}}, {CONF}DefaultVideoConfig;->getVideoInfo(){INFO}
    move-result-object v0
    invoke-virtual {{v0}}, {INFO}->forceClusterLayout()V
    return-object v0
.end method

.method public getWifiChanel()I"""))
edit(AA + "bean/VideoInfo.smali",  # the view is the whole cluster, 1920x720
     (".field private final viewHeight:I", ".field private viewHeight:I"), (".field private final viewWidth:I", ".field private viewWidth:I"),
     ("# virtual methods\n", f"""# virtual methods
.method public forceClusterLayout()V
    .locals 1
    const/16 v0, 0x780
    iput v0, p0, {INFO}->viewWidth:I
    const/16 v0, 0x2d0
    iput v0, p0, {INFO}->viewHeight:I
    const/high16 v0, 0x3f800000    # 1.0f
    iput v0, p0, {INFO}->scaleFactor:F
    return-void
.end method

"""))
# The cluster picture in an activity of its own (ClusterScreen, ClusterActivity) instead of a Presentation, and a say in
# whether it opens at all.
SCREEN, OLD = "Lcom/carlosrpg/autosink/ClusterScreen;", "Lcom/desaysv/auto/projection/ClusterPresentation;"
MANAGER = AA + "repository/remote/video/ClusterProjectionManager.smali"
path = ROOT / MANAGER
text = path.read_text(encoding="utf-8")
for call in ("show()V", "dismiss()V", "isShowing()Z"):
    assert f"Landroid/app/Presentation;->{call}" in text, call
path.write_bytes(text.replace(OLD, SCREEN).replace("Landroid/app/Presentation;->", SCREEN + "->").encode("utf-8"))
edit(MANAGER, ("""    iget-boolean v0, p0, Lcom/desaysv/auto/projection/repository/remote/video/ClusterProjectionManager;->supportClusterDisplay:Z
    :try_end_0
""", f"""    invoke-static {{p1}}, {SCREEN}->refuse(Z)Z
    move-result v0
    if-eqz v0, :allowed
    const/4 p1, 0x0
    const/4 p2, 0x1
    :allowed
    iget-boolean v0, p0, Lcom/desaysv/auto/projection/repository/remote/video/ClusterProjectionManager;->supportClusterDisplay:Z
    :try_end_0
"""))
edit("AndroidManifest.xml", ("    </application>", """        <activity android:configChanges="density|fontScale|keyboard|keyboardHidden|layoutDirection|locale|navigation|orientation|screenLayout|screenSize|smallestScreenSize|touchscreen|uiMode" android:excludeFromRecents="true" android:exported="false" android:launchMode="singleInstance" android:name="com.carlosrpg.autosink.ClusterActivity" android:resizeableActivity="true" android:taskAffinity="com.carlosrpg.autosink.cluster" android:theme="@android:style/Theme.Black.NoTitleBar.Fullscreen"/>
    </application>"""))

# The two buttons, and the main picture with or without the car's bottom bar (Controls, Options).
OPT = "Lcom/carlosrpg/autosink/Options;"
edit(AA + "AndroidAutoApplication.smali", ("    invoke-super {p0}, Landroid/app/Application;->onCreate()V\n",
     "    invoke-super {p0}, Landroid/app/Application;->onCreate()V\n"
     f"    invoke-static {{p0}}, {OPT}->init(Landroid/content/Context;)V\n"))
path = ROOT / (AA + "MainActivity.smali")
text = path.read_text(encoding="utf-8")
text, n = re.subn(r"(->addView\(Landroid/view/View;ILandroid/view/ViewGroup\$LayoutParams;\)V\n)", lambda m: m[1] +
                  "    iget-object v1, p0, Lcom/desaysv/auto/projection/MainActivity;->root:Landroid/view/ViewGroup;\n"
                  "    invoke-static {v1}, Lcom/carlosrpg/autosink/Controls;->attach(Landroid/view/ViewGroup;)V\n", text)
assert n == 1
path.write_bytes(text.encode("utf-8"))
edit(AA + "repository/config/IUI.smali", ("    const/16 v0, 0x1706\n", f"    invoke-static {{}}, {OPT}->systemUi()I\n    move-result v0\n"))
path = ROOT / (AA + "repository/config/DefaultVideoConfig.smali")
text = path.read_text(encoding="utf-8")
text, n = re.subn(r"(invoke-static \{\w+\}, Lg/g;->a\(Landroid/content/Context;\)I\s+move-result (\w+)\n)",
                  lambda m: m[1] + f"    invoke-static {{{m[2]}}}, {OPT}->height(I)I\n    move-result {m[2]}\n", text)
assert n == 2, n
path.write_bytes(text.encode("utf-8"))
path = ROOT / (AA + "repository/config/T1EJConfig.smali")
text = path.read_text(encoding="utf-8")
m = re.search(r"\.method public getMarginVertical\(\)\[I.*?\.end method", text, re.S)
assert m and m[0].count("    return-object v0\n") == 1
text = text.replace(m[0], m[0].replace("    return-object v0\n", f"    invoke-static {{v0}}, {OPT}->margins([I)[I\n    move-result-object v0\n    return-object v0\n"))
path.write_bytes(text.encode("utf-8"))

# The car's phone app asks the receiver to leave (UI 6) on any Bluetooth call, dictation on the phone included, and to come
# back after it: it takes the call for another phone's, as only the system may set sys.androidauto.phone.btaddr. Stay.
edit(AA + "repository/third/ThirdPartDataManager.smali", ("""    const-class v0, Lcom/desaysv/auto/projection/MainActivity;

    invoke-virtual {p1, v0}, Lg/b;->a(Ljava/lang/Class;)V
""", ""))

# The manufacturer's private keys stay out of the APK: the app reads them from the car's own receiver (src/.../OemKey.java).
KEY = re.compile(r'    const-string(?:/jumbo)? (v\d|v1[0-5]|p\d), "(MIIE[^"]*)"\n')
keys = 0
for path in SMALI.glob("**/*.smali"):
    text = path.read_text(encoding="utf-8")
    new, n = KEY.subn(lambda m: f'    const-string {m[1]}, "{hashlib.sha256(m[2].replace(chr(92) + "n", chr(10)).encode()).hexdigest()}"\n'
                      f"    invoke-static {{{m[1]}}}, Lcom/carlosrpg/autosink/OemKey;->get(Ljava/lang/String;)Ljava/lang/String;\n"
                      f"    move-result-object {m[1]}\n", text)
    keys += n
    if n:
        path.write_bytes(new.encode("utf-8"))
    assert '"MIIE' not in new, path
assert keys == 4, keys

# 3. Privileged calls.
SAFE = "Lcom/carlosrpg/autosink/Safe;"
STATIC = {"Landroid/os/SystemProperties;", "Landroid/provider/Settings$System;", "Lcom/android/internal/util/ArrayUtils;"}
INTERFACE = {"Landroid/view/WindowManager;", "Landroid/view/ViewManager;", "Lcom/desaysv/platform/p;"}
TARGETS = [
    (r"Landroid/car/media/CarAudioManager;", r"\w+"),
    (r"Landroid/net/wifi/WifiManager;", r"getWifiApState|getSoftApConfiguration|setSoftApConfiguration|setWifiEnabled"),
    (r"Landroid/net/wifi/SoftApConfiguration;", r"\w+"),
    (r"Landroid/net/ConnectivityManager;", r"startTethering|stopTethering"),
    (r"Landroid/bluetooth/BluetoothAdapter;", r"setScanMode|enable|getAddress"),
    (r"Landroid/bluetooth/BluetoothDevice;", r"setPairingConfirmation|createBond|removeBond"),
    (r"Landroid/bluetooth/BluetoothHeadsetClient;", r"connect|disconnect|getCurrentCalls"),
    (r"Landroid/bluetooth/BluetoothHeadsetClientCall;", r"getDevice"),
    (r"Landroid/bluetooth/BluetoothA2dpSink;", r"connect|disconnect|getPriority|setPriority"),
    (r"Landroid/hardware/usb/UsbDeviceConnection;", r"resetDevice"),
    (r"Landroid/view/WindowManager;", r"addView|removeView|removeViewImmediate"),
    (r"Landroid/os/SystemProperties;", r"set"),
    (r"Landroid/provider/Settings\$System;", r"putString"),
    (r"Lcom/android/internal/util/ArrayUtils;", r"isEmpty|indexOf"),
    # Start-up steps: one module that needs the system uid must not stop the others.
    (r"Lcom/desaysv/platform/p;", r"b"),
    (r"Lcom/desaysv/auto/projection/(?:repository|test)/[\w/]+;", r"init"),
]
DEFAULTS = {"getWifiApState": 11}  # WIFI_AP_STATE_DISABLED
CALL = re.compile(r"invoke-(?:virtual|interface|static)(/range)? (\{[^}]*\}), (L[^;]+;)->([\w$]+)\(([^)]*)\)(\S+)")


def wanted(cls, name):
    return any(re.fullmatch(c, cls) and re.fullmatch(n, name) for c, n in TARGETS)


def params(sig):
    return re.findall(r"\[*(?:L[^;]+;|[A-Z])", sig)


OWN = "Lcom/carlosrpg/autosink/"
REPLACED = {
    ("CarAudioManager", "checkAudioFocusState"): [
        f"    invoke-static {{p1}}, {OWN}CarAudio;->focusState(I)I", "    move-result v0", "    return v0"],
    ("CarAudioManager", "getTopFocusSourceID"): [
        f"    invoke-static {{}}, {OWN}CarAudio;->topSource()I", "    move-result v0", "    return v0"],
    ("SystemProperties", "set"): [
        f"    invoke-static {{p0, p1}}, {OWN}Props;->set(Ljava/lang/String;Ljava/lang/String;)V", "    return-void"],
    ("BluetoothHeadsetClientCall", "getDevice"): [
        f"    invoke-static {{p0}}, {OWN}Calls;->device(Landroid/os/Parcelable;)Landroid/bluetooth/BluetoothDevice;",
        "    move-result-object v0", "    return-object v0"],
    # The car's own address reads as a fixed fake one: use the saved one, or none, which makes the receiver skip it.
    ("BluetoothAdapter", "getAddress"): [
        '    const-string v0, "bluetooth"', f"    invoke-static {{v0}}, {OWN}Hotspot;->get(Ljava/lang/String;)Ljava/lang/String;",
        "    move-result-object v0", "    return-object v0"],
}
used = set()
for path in SMALI.glob("com/desaysv/**/*.smali"):
    text = path.read_text(encoding="utf-8")

    def swap(m):
        rng, regs, cls, name, args, ret = m.groups()
        if cls == SAFE and name == "log":
            return m.group(0)
        if cls == SAFE:
            first = params(args)[0]
            if name.startswith("s_"):
                owner, method = m.group(4)[2:].split("__", 1)
                cls2 = next(c for c in STATIC if c.rsplit("/", 1)[1].rstrip(";").replace("$", "_") == owner)
                used.add((cls2, method, args, ret))
            else:
                used.add((first, name, args[len(first):], ret))
            return m.group(0)
        if not wanted(cls, name) or (name == "init" and path.name != "AndroidAutoApplication.smali"):
            return m.group(0)
        used.add((cls, name, args, ret))
        if cls in STATIC:
            owner = cls.rsplit("/", 1)[1].rstrip(";").replace("$", "_")
            return f"invoke-static{rng or ''} {regs}, {SAFE}->s_{owner}__{name}({args}){ret}"
        return f"invoke-static{rng or ''} {regs}, {SAFE}->{name}({cls}{args}){ret}"

    new = CALL.sub(swap, text)
    if new != text:
        path.write_bytes((new).encode("utf-8"))

out = [f".class public final {SAFE}", ".super Ljava/lang/Object;", ""]
for cls, name, args, ret in sorted(used):
    static = cls in STATIC
    owner = cls.rsplit("/", 1)[1].rstrip(";").replace("$", "_")
    full = args if static else cls + args
    out.append(f".method public static {'s_' + owner + '__' + name if static else name}({full}){ret}")
    if cls.endswith("ArrayUtils;"):  # hidden class: reimplemented, not called
        if name == "isEmpty":
            out += ["    .locals 1", "    if-eqz p0, :yes", "    array-length v0, p0", "    if-eqz v0, :yes",
                    "    const/4 v0, 0x0", "    return v0", "    :yes", "    const/4 v0, 0x1", "    return v0"]
        else:
            out += ["    .locals 1", "    if-nez p0, :go", "    const/4 v0, -0x1", "    return v0", "    :go",
                    "    invoke-static {p0}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;",
                    "    move-result-object v0",
                    "    invoke-interface {v0, p1}, Ljava/util/List;->indexOf(Ljava/lang/Object;)I",
                    "    move-result v0", "    return v0"]
        out += [".end method", ""]
        continue
    if (owner, name) in REPLACED:  # an unprivileged way to do the same, in src/
        out += ["    .locals 1"] + REPLACED[owner, name] + [".end method", ""]
        continue
    regs, i = [], 0
    for p in params(full):
        width = 2 if p in "JD" else 1
        regs += [f"p{i + k}" for k in range(width)]
        i += width
    kind = "static" if static else "interface" if cls in INTERFACE else "virtual"
    obj = ret[0] in "L["
    out += ["    .locals 3", "    :try_start_0"]
    if name == "addView":  # system window types are refused to a normal app: use the overlay type
        out += ["    move-object v0, p2", "    instance-of v1, v0, Landroid/view/WindowManager$LayoutParams;",
                "    if-eqz v1, :add", "    check-cast v0, Landroid/view/WindowManager$LayoutParams;",
                "    const/16 v1, 0x7f6", "    iput v1, v0, Landroid/view/WindowManager$LayoutParams;->type:I", "    :add"]
    out.append(f"    invoke-{kind} {{{', '.join(regs)}}}, {cls}->{name}({args}){ret}")
    if ret != "V":
        out.append("    move-result-object v0" if obj else "    move-result v0")
    out += ["    :try_end_0", "    .catch Ljava/lang/Throwable; {:try_start_0 .. :try_end_0} :catch_0"]
    out.append("    return-void" if ret == "V" else "    return-object v0" if obj else "    return v0")
    out += ["    :catch_0", "    move-exception v1", f'    const-string v2, "{name}"',
            f"    invoke-static {{v2, v1}}, {SAFE}->log(Ljava/lang/String;Ljava/lang/Throwable;)V"]
    if ret == "V":
        out.append("    return-void")
    elif ret == "Ljava/util/List;":
        out += ["    invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;",
                "    move-result-object v0", "    return-object v0"]
    else:
        out += [f"    const/16 v0, {DEFAULTS.get(name, 0):#x}", "    return-object v0" if obj else "    return v0"]
    out += [".end method", ""]

out += [".method public static log(Ljava/lang/String;Ljava/lang/Throwable;)V", "    .locals 1",
        '    const-string v0, "AASinkSafe"',
        "    invoke-static {v0, p0, p1}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I",
        "    return-void", ".end method", ""]
safe = SMALI / "com/carlosrpg/autosink/Safe.smali"
safe.parent.mkdir(parents=True, exist_ok=True)
safe.write_bytes(("\n".join(out)).encode("utf-8"))

# h1.j builds a hidden SoftApConfiguration, s0.j uses the vendor GNSS HAL: keep the original as jRaw, call it guarded.
U = "Lcom/desaysv/platform/u;"
for cls in ("h1", "s0"):
    path = SMALI / f"com/desaysv/platform/{cls}.smali"
    text = path.read_text(encoding="utf-8")
    if "jRaw" in text:
        continue
    head = f".method public final j({U}){U}"
    assert text.count(head) == 1
    guarded = f"""{head}
    .locals 2
    :try_start_0
    invoke-virtual {{p0, p1}}, Lcom/desaysv/platform/{cls};->jRaw({U}){U}
    move-result-object v0
    :try_end_0
    .catch Ljava/lang/Throwable; {{:try_start_0 .. :try_end_0}} :catch_0
    return-object v0
    :catch_0
    move-exception v1
    const-string v0, "{cls} request"
    invoke-static {{v0, v1}}, {SAFE}->log(Ljava/lang/String;Ljava/lang/Throwable;)V
    iget-object v0, p0, Lcom/desaysv/platform/w;->c:{U}
    return-object v0
.end method

.method public final jRaw({U}){U}"""
    path.write_bytes(text.replace(head, guarded).encode("utf-8"))

# The vendor GNSS callback class is hidden from apps: do not create it (dead-reckoning location is lost).
path = SMALI / "com/desaysv/platform/s0.smali"
text = path.read_text(encoding="utf-8")
text = re.sub(r"    new-instance v0, Lcom/desaysv/platform/s0\$a;\s+invoke-direct \{v0, p0\}, Lcom/desaysv/platform/s0\$a;-><init>\(Lcom/desaysv/platform/s0;\)V\n",
              "    const/4 v0, 0x0\n", text)
path.write_bytes(text.encode("utf-8"))

# Factory configuration: answered by src/.../CarConfig.java, the `vdev` VDBus service is out of reach for an app.
CFG, EVENT, BUS = "Lcom/carlosrpg/autosink/CarConfig;", "Lcom/desaysv/ivi/vdb/event/VDEvent;", "Lcom/desaysv/ivi/vdb/client/VDBus;"
for path in SMALI.glob("com/desaysv/ivi/extra/project/carconfig/*.smali"):
    text = path.read_text(encoding="utf-8")
    new = re.sub(r"invoke-virtual(/range)? (\{[^}]*\}), " + re.escape(f"{BUS}->getOnce({EVENT}){EVENT}"),
                 lambda m: f"invoke-static{m[1] or ''} {m[2]}, {CFG}->getOnce({BUS}{EVENT}){EVENT}", text)
    if path.name == "CarConfigUtil.smali" and "# autosink: load now" not in new:  # vdev never connects: load at once
        pat = re.compile(r"(    invoke-virtual \{p1, v1\}, " + re.escape(BUS) + r"->bindService\()")
        assert len(pat.findall(new)) == 1
        load = "".join(f"    invoke-static {{}}, Lcom/desaysv/ivi/extra/project/carconfig/{c};->{f}()V\n"
                       for c, f in (("EolConfig", "loadConfig"), ("EigenvalueConfig", "loadEigenvalueConfig")))
        new = pat.sub(lambda m: "    # autosink: load now\n" + load + m[1], new)
    if new != text:
        path.write_bytes(new.encode("utf-8"))

# Wireless: use the car's own hotspot (src/.../Hotspot.java): switched on when it is off, never reconfigured.
HOT = "Lcom/carlosrpg/autosink/Hotspot;"
path = SMALI / "com/desaysv/auto/projection/repository/local/WifiManager.smali"
text = path.read_text(encoding="utf-8")
if HOT not in text:
    for name, sig, key, ret in (("getSsid", "Ljava/lang/String;", "ssid", None), ("getPassword", "Ljava/lang/String;", "password", None),
                                ("getHostBssid", "Ljava/lang/String;", "bssid", None), ("getHostIp", "Ljava/lang/String;", None, None),
                                ("shouldConfigApInfo", "Z", "ssid", "    const/4 v0, 0x0\n    return v0\n")):
        call = (f'    const-string v0, "{key}"\n    invoke-static {{v0}}, {HOT}->get(Ljava/lang/String;)Ljava/lang/String;\n' if key
                else f"    invoke-static {{}}, {HOT}->ip()Ljava/lang/String;\n")
        code = call + "    move-result-object v0\n    if-eqz v0, :stock\n" + (ret or "    return-object v0\n") + "    :stock\n"
        text, n = re.subn(r"(\.method public " + name + r"\(\)" + re.escape(sig) + r"\n    \.locals \d+\n)", lambda m: m[1] + code, text)
        assert n == 1, name
    # Called when a phone asks for Android Auto and the hotspot is off; the receiver then waits for it to come on.
    text, n = re.subn(r"(\.method public openAp\(\)V\n    \.locals 1\n)", lambda m: m[1] + f"    invoke-static {{}}, {HOT}->open()V\n    return-void\n", text)
    assert n == 1, "openAp"
    path.write_bytes(text.encode("utf-8"))

# Vehicle data: read instead of subscribed (src/.../Vehicle.java).
path = SMALI / "com/desaysv/platform/f1.smali"
text = path.read_text(encoding="utf-8")
if "Vehicle;->start" not in text:
    a = text.index(".method public final b()V")
    b = text.index("    return-void", a)
    text = text[:b] + ("    iget-object v0, p0, Lcom/desaysv/platform/j;->n:Lcom/desaysv/platform/j$a;\n"
        f"    invoke-static {{p0, v0}}, {OWN}Vehicle;->start(Lcom/desaysv/platform/f1;Lcom/desaysv/ivi/vdb/IVDBusNotify;)V\n") + text[b:]
    path.write_bytes(text.encode("utf-8"))
# The phone's address the receiver saves as a system property: read back from memory.
path = SMALI / "com/desaysv/auto/projection/repository/DeviceStatusManager.smali"
text = path.read_text(encoding="utf-8")
new = text.replace("Landroid/os/SystemProperties;->get(Ljava/lang/String;Ljava/lang/String;)", OWN + "Props;->get(Ljava/lang/String;Ljava/lang/String;)")
assert "Props;->get" in new
path.write_bytes(new.encode("utf-8"))
path = ROOT / "res/values/strings.xml"
text = path.read_text(encoding="utf-8")
path.write_bytes(re.sub(r'(name="app_name">)[^<]*', r"\1Android Auto", text).encode("utf-8"))

yml = ROOT / "apktool.yml"
text = yml.read_text(encoding="utf-8")
text = re.sub(r"versionCode: \d+", f"versionCode: {sys.argv[2]}", text)
yml.write_bytes(re.sub(r"versionName: \S+", f"versionName: {sys.argv[3]}", text).encode("utf-8"))
print(f"   {len(used)} privileged calls rerouted")
