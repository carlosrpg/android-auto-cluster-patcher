// Setup panel: talks to the head unit over WebUSB. Every command it runs is shown in the log or under "manual command".
import { Adb, AdbDaemonTransport } from "https://cdn.jsdelivr.net/npm/@yume-chan/adb@2.6.4/+esm";
import { AdbDaemonWebUsbDeviceManager } from "https://cdn.jsdelivr.net/npm/@yume-chan/adb-daemon-webusb@2.3.2/+esm";
import AdbWebCredentialStore from "https://cdn.jsdelivr.net/npm/@yume-chan/adb-credential-web@2.1.0/+esm";

const PKG = "com.carlosrpg.autosink";
const NATIVE = "com.google.android.projection.sink";
const ACTIVITY = `${PKG}/com.desaysv.auto.projection.MainActivity`;
const DETAILS = `/sdcard/Android/data/${PKG}/files/hotspot.properties`;

const STRINGS = {
  pt: {
    location: ["Localização", "O celular recebe a posição do GPS do carro."],
    mic: ["Microfone", "Assistente de voz e chamadas pelo microfone do carro."],
    overlay: ["Sobrepor a outros apps", "Avisos de conexão, e abrir sozinho quando o celular conecta."],
    details: ["Dados do carro", "Lê do carro o nome e a senha do Wi-Fi dele e o modelo, e guarda no próprio carro, na pasta do app. Sem isso não há conexão sem fio. Repita se trocar o nome ou a senha do Wi-Fi do carro."],
    grant: "Conceder", granted: "Concedida", save: "Salvar", saved: "Salvos", manual: "Comando manual",
    notConnected: "Não conectado.", pick: "Escolha a central na janela USB do navegador…", noDevice: "Nenhum aparelho escolhido.",
    accept: "Conectado por USB. Se o carro pedir para permitir a depuração USB, aceite.",
    onCar: (v) => `No carro: ${v}`, notOnCar: "Ainda não está no carro",
    notInstalled: "Conectado. Escolha o APK que você gerou para colocar no carro.",
    reading: "Copiando o app original do carro…", read: "App original salvo na pasta de downloads.", noNative: "O Android Auto original não foi encontrado neste carro.",
    sending: "Enviando o APK para o carro…", installing: "Instalando no carro…", installed: "Instalado. Agora conceda as permissões.",
    copied: "O carro recusou a instalação por ADB. O APK está na pasta Download do carro: abra-o lá com um gerenciador de arquivos.",
    installFailed: "A instalação falhou. O registro abaixo tem os detalhes.",
    missing: (n) => (n > 1 ? `Faltam ${n} itens.` : "Falta 1 item."),
    ready: "Permissões prontas. Falta trocar para o Android Auto no painel, abaixo.", allSet: "Tudo pronto. Conecte o celular.", nativeOn: "O Android Auto original está em uso.",
    both: "Os dois Android Auto estão ativos e vão disputar o celular. Escolha um abaixo.", none: "Os dois Android Auto estão desativados. Escolha um abaixo.",
    hotspotOff: "Dados salvos, mas o Wi-Fi do carro está desligado e parte deles só existe com ele ligado. Ligue-o e salve de novo.",
    detailsFailed: "Não foi possível ler os dados do carro. O registro abaixo tem os detalhes.",
    failed: "Um comando falhou. O registro abaixo tem os detalhes.",
    busy: "A porta USB está presa por outro programa. Num PC com as ferramentas do Android, rode  adb kill-server  e tente de novo.",
    cant: (m) => `Não foi possível conectar: ${m}`, disconnected: "Desconectado.",
    noUsb: "Este navegador não tem WebUSB. Abra esta página no Chrome ou Edge num computador, ou no Chrome de um celular Android.",
  },
  en: {
    location: ["Location", "The phone gets the car's GPS position."],
    mic: ["Microphone", "Voice assistant and calls through the car's microphone."],
    overlay: ["Draw over other apps", "Connection messages, and opening by itself when the phone connects."],
    details: ["Car details", "Reads the car's Wi-Fi name and password and its model, and keeps them on the car, in the app's folder. Wireless does not work without them. Repeat this if the car's Wi-Fi name or password changes."],
    grant: "Grant", granted: "Granted", save: "Save", saved: "Saved", manual: "Manual command",
    notConnected: "Not connected.", pick: "Pick the head unit in the browser's USB dialog…", noDevice: "No device selected.",
    accept: "Connected over USB. If the car asks to allow USB debugging, accept it.",
    onCar: (v) => `On the car: ${v}`, notOnCar: "Not on the car yet",
    notInstalled: "Connected. Choose the APK you built to put it on the car.",
    reading: "Copying the original app from the car…", read: "Original app saved to your downloads folder.", noNative: "The original Android Auto was not found on this car.",
    sending: "Sending the APK to the car…", installing: "Installing on the car…", installed: "Installed. Now grant the permissions.",
    copied: "The car refused the install over ADB. The APK is in the car's Download folder: open it there with a file manager.",
    installFailed: "The install failed. The log below has the details.",
    missing: (n) => (n > 1 ? `${n} items missing.` : "1 item missing."),
    ready: "Permissions done. Switch to Android Auto on the cluster below.", allSet: "All set. Connect the phone.", nativeOn: "The original Android Auto is in use.",
    both: "Both Android Autos are on and will fight over the phone. Pick one below.", none: "Both Android Autos are off. Pick one below.",
    hotspotOff: "Details saved, but the car's Wi-Fi is off and some only exist while it is on. Turn it on and save again.",
    detailsFailed: "Could not read the car's details. The log below has more.",
    failed: "A command failed. The log below has the details.",
    busy: "The USB port is held by another program. On a PC with the Android tools, run  adb kill-server  and try again.",
    cant: (m) => `Couldn't connect: ${m}`, disconnected: "Disconnected.",
    noUsb: "This browser has no WebUSB. Open this page in Chrome or Edge on a computer, or Chrome on an Android phone.",
  },
};
const T = STRINGS[document.documentElement.lang.startsWith("pt") ? "pt" : "en"];

// U: the car's current user, filled in on connect.
let U = "0";
const PERMS = {
  location: ["ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION"],
  mic: ["RECORD_AUDIO"],
};
const GRANTS = [
  ...Object.entries(PERMS).map(([id, names]) => ({
    id,
    check: async () => {
      const dump = await sh(`dumpsys package ${PKG} | grep 'granted=true'`);
      return names.every((n) => dump.includes(`android.permission.${n}: granted=true`));
    },
    commands: () => names.map((n) => `pm grant --user ${U} ${PKG} android.permission.${n}`),
  })),
  {
    id: "overlay",
    check: async () => /SYSTEM_ALERT_WINDOW: allow/.test(await sh(`appops get --user ${U} ${PKG} SYSTEM_ALERT_WINDOW`)),
    commands: () => [`appops set --user ${U} ${PKG} SYSTEM_ALERT_WINDOW allow`],
  },
  { id: "details", check: async () => /bssid=/.test(await sh(`grep -o '^bssid=' ${DETAILS}`)), grant: saveDetails },
];

const $ = (s) => document.querySelector(s);
let adb = null;
let states = null; // grants; null while the app is not on the car
let mode = null; // "cluster", "native", "both" or "none"
let working = false;

const sh = async (cmd) => {
  // The head unit's adbd drops any command line with this word in it.
  if (/install/i.test(cmd)) throw new Error(`the car would refuse: ${cmd}`);
  return (await adb.subprocess.noneProtocol.spawnWaitText(cmd)).trim();
};

function setStatus(text, tone = "") {
  $("#setup-status").textContent = text;
  $("#setup-status").dataset.tone = tone;
}

function log(line) {
  const el = $("#setup-log");
  el.hidden = false;
  el.textContent += line + "\n";
  el.scrollTop = el.scrollHeight;
}

const runLogged = async (cmd) => {
  log(`$ ${cmd}`);
  const out = await sh(cmd);
  if (out) log(out);
  return out;
};

function render(version) {
  $("#grant-list").replaceChildren(...GRANTS.map((g) => {
    const state = states?.[g.id];
    const [title, why] = T[g.id];
    const li = document.createElement("li");
    li.className = "grant";
    li.dataset.state = state === undefined ? "unknown" : state ? "ok" : "missing";
    const manual = g.commands ? `<details><summary>${T.manual}</summary>${g.commands().map((c) => `<pre><code>adb shell ${c}</code></pre>`).join("")}</details>` : "";
    li.innerHTML = `<span class="grant-dot" aria-hidden="true"></span>
      <div class="grant-body"><div class="grant-title">${title}</div><p>${why}</p>${manual}</div>`;
    const btn = document.createElement("button");
    btn.className = "btn small";
    btn.textContent = g.grant ? (state ? T.saved : T.save) : state ? T.granted : T.grant;
    // The car's details can be saved again: its Wi-Fi name or password may have changed.
    btn.disabled = working || !states || (state === true && !g.grant);
    btn.onclick = () => work(() => apply([g]));
    li.append(btn);
    return li;
  }));
  $("#grant-all").disabled = working || !states || GRANTS.every((g) => states[g.id]);
  $("#save-original").disabled = $("#choose-apk").disabled = working || !adb;
  for (const m of ["native", "cluster"]) {
    const b = $(`#mode-${m}`);
    b.setAttribute("aria-pressed", String(mode === m));
    b.disabled = working || !adb || mode === m || (m === "cluster" && !states); // nothing to switch to before the app is there
  }
  if (version !== undefined) {
    $("#app-row").dataset.state = version === null ? "unknown" : version ? "ok" : "missing";
    $("#app-version").textContent = version === null ? "" : version ? T.onCar(version) : T.notOnCar;
  }
}

async function refresh() {
  const listed = async (flag, pkg) => (await sh(`pm list packages ${flag} --user ${U} ${pkg}`)).split("\n").some((l) => l.trim() === `package:${pkg}`);
  const [here, native] = [await listed("", PKG), await listed("-e", NATIVE)];
  let version = "";
  states = null;
  if (here) {
    version = /versionName=(\S+)/.exec(await sh(`dumpsys package ${PKG} | grep versionName`))?.[1] ?? "?";
    states = {};
    for (const g of GRANTS) states[g.id] = await g.check();
  }
  const ours = here && await listed("-e", PKG);
  mode = ours ? (native ? "both" : "cluster") : native ? "native" : "none";
  render(version);
  if (!here) return setStatus(T.notInstalled, "warn");
  const missing = GRANTS.filter((g) => !states[g.id]).length;
  if (missing) return setStatus(T.missing(missing), "warn");
  if (mode === "cluster") return setStatus(T.allSet, "ok");
  setStatus(mode === "both" ? (T.both) : mode === "none" ? T.none : T.nativeOn, mode === "native" ? "" : "warn");
}

/** One thing at a time; shows a failure and always ends with the car's real state on screen. */
async function work(task) {
  if (working || !adb) return;
  working = true;
  render();
  let last = null;
  try {
    last = await task();
  } catch (e) {
    log(`! ${e.message ?? e}`);
    last = [T.failed, "error"];
  }
  working = false;
  try { await refresh(); } catch (e) { log(`! ${e.message ?? e}`); render(); last ??= [T.failed, "error"]; }
  if (last) setStatus(...last);
}

async function push(path, blob, permission) {
  const sync = await adb.sync();
  try { await sync.write({ filename: path, file: blob.stream(), permission }); } finally { await sync.dispose(); }
}

async function carScript(args) {
  const script = await fetch(new URL("car-setup.sh", import.meta.url));
  if (!script.ok) throw new Error(`car-setup.sh: ${script.status}`);
  await push("/data/local/tmp/aac_r.sh", await script.blob(), 0o755);
  return runLogged(`sh /data/local/tmp/aac_r.sh ${args}`);
}

async function saveOriginal() {
  setStatus(T.reading);
  const path = /^package:(\/\S+)/m.exec(await sh(`pm path ${NATIVE}`))?.[1];
  if (!path) return [T.noNative, "error"];
  log(path);
  const sync = await adb.sync();
  try {
    const link = document.createElement("a");
    link.href = URL.createObjectURL(await new Response(sync.read(path)).blob());
    link.download = "SVAndroidAuto.apk";
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 60000);
  } finally { await sync.dispose(); }
  return [T.read, "ok"];
}

async function putApk(apk) {
  setStatus(T.sending);
  await push("/data/local/tmp/aac.apk", apk, 0o644);
  setStatus(T.installing);
  const result = /AAC_RESULT:(\w+)/.exec(await carScript("put"))?.[1];
  if (result === "ok") return GRANTS.every((g) => states?.[g.id]) ? null : [T.installed, "ok"];
  return result === "copied" ? [T.copied, "warn"] : [T.installFailed, "error"];
}

async function saveDetails() {
  const out = await carScript("details");
  if (/hotspot=off/.test(out)) return [T.hotspotOff, "warn"];
  return /hotspot=ok/.test(out) ? null : [T.detailsFailed, "error"];
}

async function apply(grants) {
  let last = null;
  for (const g of grants) {
    if (g.grant) last = await g.grant();
    else for (const c of g.commands()) await runLogged(c);
  }
  // The app reads these when it starts, and is refused location the first time it runs after an install.
  if (mode === "cluster" || mode === "both") await restart();
  return last;
}

const restart = () => runLogged(`am force-stop ${PKG}; am start --user ${U} -n ${ACTIVITY}`);

/** One on, the other off: together they fight over the phone and the car's Wi-Fi. */
async function useMode(next) {
  const [on, off] = next === "cluster" ? [PKG, NATIVE] : [NATIVE, PKG];
  await runLogged(`pm enable --user ${U} ${on}`);
  if (off === NATIVE || states) await runLogged(`pm disable-user --user ${U} ${off}`);
  if (next === "cluster") await restart();
}

async function connect() {
  try {
    setStatus(T.pick);
    const device = await AdbDaemonWebUsbDeviceManager.BROWSER.requestDevice();
    if (!device) return setStatus(T.noDevice);
    const connection = await device.connect();
    setStatus(T.accept);
    adb = new Adb(await AdbDaemonTransport.authenticate({
      serial: device.serial, connection, credentialStore: new AdbWebCredentialStore("Android Auto no painel"),
    }));
    $("#connect").hidden = true;
    $("#disconnect").hidden = false;
    U = /^\d+/.exec(await sh("am get-current-user"))?.[0] ?? "0";
    $("#device").textContent = `${await sh("getprop ro.product.model")} · Android ${await sh("getprop ro.build.version.release")}`;
    await refresh();
  } catch (e) {
    await disconnect();
    const msg = String(e?.message ?? e);
    setStatus(/claim|busy|in use|access denied/i.test(msg) ? T.busy : T.cant(msg), "error");
  }
}

async function disconnect() {
  try { await adb?.close(); } catch { /* already gone */ }
  adb = states = mode = null;
  $("#connect").hidden = false;
  $("#disconnect").hidden = true;
  $("#device").textContent = "";
  setStatus(T.disconnected);
  render(null);
}

if (AdbDaemonWebUsbDeviceManager.BROWSER) setStatus(T.notConnected);
else {
  setStatus(T.noUsb, "error");
  $("#connect").disabled = true;
}
render(null);
$("#connect").onclick = connect;
$("#disconnect").onclick = disconnect;
$("#save-original").onclick = () => work(saveOriginal);
$("#grant-all").onclick = () => work(() => apply(GRANTS.filter((g) => !states[g.id])));
$("#mode-native").onclick = () => work(() => useMode("native"));
$("#mode-cluster").onclick = () => work(() => useMode("cluster"));
$("#choose-apk").onclick = () => $("#apk-file").click();
$("#apk-file").onchange = (e) => {
  const file = e.target.files[0];
  e.target.value = "";
  if (file) work(() => putApk(file));
};
