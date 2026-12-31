const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const crypto = require('crypto');
const os = require('os');
const { spawnSync, spawn } = require('child_process');
const { pipeline } = require('stream/promises');
const { Readable } = require('stream');
const extract = require('extract-zip');
const { Client, Authenticator } = require('minecraft-launcher-core');
const { Auth } = require('msmc');
const { fabric, forge, neoforge } = require('tomate-loaders');
const { autoUpdater } = require('electron-updater');
const DiscordRPC = require('discord-rpc');
const DISCORD_CLIENT_ID = '1585002680852418733';
DiscordRPC.register(DISCORD_CLIENT_ID);
let discordClient = null, discordReady = false, discordConnecting = false;
let discordStatus = { state:'disabled', message:'Integracja Discord jest wyłączona.' };
let discordPresenceContext = { playing:false, playerName:null, serverName:null, fps:null };
function publishDiscordStatus(state, message) {
  discordStatus = { state, message };
  if (win && !win.isDestroyed()) win.webContents.send('discord-status', discordStatus);
  log('Discord Rich Presence: ' + message);
}
async function stopDiscordPresence() {
  discordReady = false;
  const client = discordClient;
  discordClient = null;
  if (client) { try { await client.clearActivity(); } catch {} try { await client.destroy(); } catch {} }
  publishDiscordStatus('disabled', 'Aktywność Discord jest wyłączona.');
}
async function updateDiscordPresence() {
  const prefs = readSettings();
  if (!prefs.discordPresence) { await stopDiscordPresence(); return; }
  if (discordConnecting) return;
  discordConnecting = true;
  try {
    if (!discordClient) {
      publishDiscordStatus('connecting', 'Łączenie z aplikacją Discord…');
      const client = new DiscordRPC.Client({ transport: 'ipc' });
      discordClient = client;
      client.on('ready', () => {
        if (discordClient !== client) return;
        discordReady = true;
        publishDiscordStatus('connected', 'Połączono z Discordem — aktywność SakuraClient jest wysyłana.');
        updateDiscordPresence().catch(()=>{});
      });
      client.on('disconnected', () => {
        if (discordClient !== client) return;
        discordReady = false;
        discordClient = null;
        publishDiscordStatus('error', 'Discord rozłączył połączenie. Ponawiam próbę…');
      });
      await client.login({ clientId: DISCORD_CLIENT_ID });
    }
    if (discordReady && discordClient) {
      const ctx = discordPresenceContext;
      const activity = {
        details: ctx.playing ? 'Playing Minecraft' : 'Browsing SakuraClient',
        state: ctx.playing ? (prefs.discordShowServer && ctx.serverName ? 'Server: '+ctx.serverName : 'Minecraft Java Edition') : 'Minecraft Launcher',
        instance: false
      };
      if (prefs.discordShowFps && Number.isFinite(ctx.fps)) activity.state += ' · '+ctx.fps+' FPS';
      await discordClient.setActivity(activity);
      publishDiscordStatus('connected', ctx.playing ? 'Połączono — wyświetlam grę Minecraft.' : 'Połączono — wyświetlam SakuraClient.');
    }
  } catch (e) {
    discordReady = false;
    const client = discordClient;
    discordClient = null;
    if (client) { try { await client.destroy(); } catch {} }
    publishDiscordStatus('error', 'Nie udało się połączyć z Discordem: ' + (e.message || String(e)));
  } finally { discordConnecting = false; }
}
ipcMain.handle('discord-presence-context', async (_, context) => {
  discordPresenceContext = { ...discordPresenceContext, ...(context||{}) };
  await updateDiscordPresence(); return true;
});
ipcMain.handle('discord-status-get', () => discordStatus);
ipcMain.handle('discord-retry', async () => { await updateDiscordPresence(); return discordStatus; });

// electron-updater pobiera aktualizację w tle i instaluje ją do istniejącego katalogu
// aplikacji przy zamykaniu launchera — bez pobierania/uruchamiania osobnego Setup.exe.
autoUpdater.autoDownload = true;
autoUpdater.autoInstallOnAppQuit = true;
autoUpdater.autoRunAppAfterInstall = true;
autoUpdater.allowDowngrade = false;
autoUpdater.logger = console;

let win, currentAuthorization = null, currentProfile = null, gameProcess = null, launching = false;

// Persistent launcher preferences (kept separately from game files).
const settingsFile = () => path.join(app.getPath('userData'), 'launcher-settings.json');
const defaultSettings = {
  language:'pl', theme:'dark', homeCosmetics:true, hideLauncherDuringGame:false,
  cleanupDays:30, warnCIT:true, fullscreen:false, windowWidth:1280, windowHeight:720,
  sharedSaves:'', sharedResourcepacks:'', sharedServers:'', discordPresence:false,
  discordShowServer:true, discordShowFps:true, sessionStorage:'secure'
};
function readSettings() {
  try { return { ...defaultSettings, ...JSON.parse(fs.readFileSync(settingsFile(),'utf8')) }; }
  catch { return { ...defaultSettings }; }
}
function writeSettings(value) {
  const clean={...defaultSettings,...value};
  clean.language=['pl','en'].includes(clean.language)?clean.language:'pl';
  clean.theme=['light','dark'].includes(clean.theme)?clean.theme:'dark';
  clean.cleanupDays=[0,7,30,90].includes(Number(clean.cleanupDays))?Number(clean.cleanupDays):30;
  clean.windowWidth=Math.max(800,Math.min(3840,Number(clean.windowWidth)||1280));
  clean.windowHeight=Math.max(600,Math.min(2160,Number(clean.windowHeight)||720));
  fs.mkdirSync(path.dirname(settingsFile()),{recursive:true});
  fs.writeFileSync(settingsFile(),JSON.stringify(clean,null,2),'utf8');
  return clean;
}
function cleanupOldLogs(days) {
  if (!days) return;
  const cutoff=Date.now()-days*86400000;
  const roots=[path.join(gameDir(),'logs'),path.join(gameDir(),'crash-reports')];
  for (const root of roots) {
    try { for (const name of fs.readdirSync(root)) {
      const file=path.join(root,name); const stat=fs.statSync(file);
      if(stat.isFile() && stat.mtimeMs<cutoff) fs.unlinkSync(file);
    }} catch {}
  }
}
ipcMain.handle('settings-get',()=>readSettings());
ipcMain.handle('settings-save',async(_,value)=>{ const saved=writeSettings(value); await updateDiscordPresence(); return saved; });
ipcMain.handle('settings-pick-folder',async(_,current)=>{
  const result=await dialog.showOpenDialog(win,{properties:['openDirectory','createDirectory'],defaultPath:current||app.getPath('documents')});
  return result.canceled?null:result.filePaths[0];
});

const gameDir = () => path.join(app.getPath('userData'), 'minecraft');
const folders = {
  mods: 'mods',
  resourcepacks: 'resourcepacks',
  shaderpacks: 'shaderpacks',
  plugins: path.join('server-files', 'plugins'),
  datapacks: path.join('server-files', 'datapacks')
};
const MODRINTH = 'https://api.modrinth.com/v2';
const USER_AGENT = 'GazikClient/2.0.0 (launcher; contact: support@gazikclient.local)';

function send(channel, payload) { if (win && !win.isDestroyed()) win.webContents.send(channel, payload); }
function log(message) { send('launcher-log', String(message)); }
function ensureGameFolders() {
  fs.mkdirSync(gameDir(), { recursive: true });
  for (const folder of Object.values(folders)) fs.mkdirSync(path.join(gameDir(), folder), { recursive: true });
  fs.mkdirSync(path.join(gameDir(), 'versions'), { recursive: true });
  fs.mkdirSync(path.join(gameDir(), 'runtimes'), { recursive: true });
}

const protectedModsFile = () => path.join(gameDir(), 'gazikclient-protected-mods.json');
function getProtectedMods() {
  try {
    const data = JSON.parse(fs.readFileSync(protectedModsFile(), 'utf8'));
    return new Set(Array.isArray(data) ? data.map(x => String(x).toLowerCase()) : []);
  } catch { return new Set(); }
}
function saveProtectedMods(names) {
  fs.writeFileSync(protectedModsFile(), JSON.stringify([...new Set(names.map(x => String(x).toLowerCase()))], null, 2), 'utf8');
}
function assertModNotProtected(filename) {
  const clean = String(filename || '').toLowerCase();
  const base = clean.endsWith('.disabled') ? clean.slice(0, -9) : clean;
  if (getProtectedMods().has(base)) {
    throw new Error('Tego moda nie można wyłączyć ani usunąć — jest wymaganym składnikiem GazikClient.');
  }
}
function installBundledGazikMod() {
  ensureGameFolders();
  const targetDir = path.join(gameDir(), 'mods');
  fs.mkdirSync(targetDir, { recursive: true });

  const candidates = [
    path.join(process.resourcesPath || '', 'mods'),
    path.join(process.resourcesPath || '', 'app.asar.unpacked', 'mods'),
    path.join(app.getAppPath(), 'mods'),
    path.join(app.getAppPath(), 'dist-mod', 'mods'),
    path.join(__dirname, '..', 'mods'),
    path.join(__dirname, '..', 'dist-mod', 'mods')
  ];

  log(`Instaluję mody GazikClient do: ${targetDir}`);
  log(`Lokalizacje wbudowanych modów: ${candidates.join(' | ')}`);

  let sourceDir = null;
  for (const dir of candidates) {
    try {
      const jars = fs.existsSync(dir)
        ? fs.readdirSync(dir).filter(name => name.toLowerCase().endsWith('.jar'))
        : [];
      if (jars.length) {
        sourceDir = dir;
        break;
      }
    } catch (e) {
      log(`Nie można odczytać ${dir}: ${e.message}`);
    }
  }

  if (!sourceDir) {
    const message = 'Nie znaleziono modów dołączonych do tej wersji launchera. Zbuduj nowy EXE przez GitHub Actions.';
    log(message);
    throw new Error(message);
  }

  const bundledJars = fs.readdirSync(sourceDir).filter(name => name.toLowerCase().endsWith('.jar'));
  let copied = 0;
  const protectedNames = [...getProtectedMods()];
  for (const file of bundledJars) {
    const source = path.join(sourceDir, file);
    const target = path.join(targetDir, file);
    // Always refresh bundled client/API files so launcher updates repair missing or outdated copies.
    fs.copyFileSync(source, target);
    protectedNames.push(file.toLowerCase());
    copied++;
    log(`Automatycznie zainstalowano/odświeżono: ${file}`);
  }

  saveProtectedMods(protectedNames);
  const installed = fs.readdirSync(targetDir);
  const gazikMod = installed.some(file => /^gazikclient-mod.*\.jar$/i.test(file));
  const fabricApi = installed.some(file => /^fabric-api.*\.jar$/i.test(file));

  if (!gazikMod) throw new Error(`Po kopiowaniu nadal brakuje GazikClient-Mod.jar w ${targetDir}.`);
  if (!fabricApi) throw new Error(`Po kopiowaniu nadal brakuje Fabric API w ${targetDir}.`);
  log(`Automatyczna instalacja modów zakończona. Skopiowano/odświeżono ${copied} plików JAR.`);
  return true;
}


// Start the bundled GazikClient API automatically. Users do not enter a URL or start Node manually.
let gazikApiProcess = null;
const gazikApiPort = 18787;
const gazikApiData = () => path.join(app.getPath('userData'), 'gazikclient-api-data');
const gazikSecretFile = () => path.join(app.getPath('userData'), 'gazikclient-secret');
function getGazikSecret() {
  try {
    const saved = fs.readFileSync(gazikSecretFile(), 'utf8').trim();
    if (saved.length >= 32) return saved;
  } catch {}
  const secret = crypto.randomBytes(48).toString('hex');
  fs.mkdirSync(app.getPath('userData'), { recursive: true });
  fs.writeFileSync(gazikSecretFile(), secret, { encoding: 'utf8', mode: 0o600 });
  return secret;
}
function bundledApiPath() {
  const candidates = [
    path.join(process.resourcesPath || '', 'gazikclient-backend', 'server.js'),
    path.join(app.getAppPath(), 'gazikclient-backend', 'server.js'),
    path.join(__dirname, '..', 'gazikclient-backend', 'server.js')
  ];
  return candidates.find(p => fs.existsSync(p));
}
async function startBundledGazikApi() {
  gazikApiBase = `http://127.0.0.1:${gazikApiPort}`;
  saveGazikSession();
  const healthUrl = `${gazikApiBase}/health`;
  try {
    const response = await fetch(healthUrl);
    if (response.ok) { log('Wbudowany serwer kont GazikClient jest gotowy.'); return true; }
  } catch {}
  const script = bundledApiPath();
  if (!script) {
    log('Nie znaleziono wbudowanego serwera kont. Funkcje online będą niedostępne.');
    return false;
  }
  gazikApiProcess = spawn(process.execPath, [script], {
    env: { ...process.env, ELECTRON_RUN_AS_NODE: '1', HOST: '127.0.0.1',
      PORT: String(gazikApiPort), GAZIK_DATA_DIR: gazikApiData(), GAZIK_SECRET: getGazikSecret() },
    windowsHide: true, stdio: 'ignore'
  });
  gazikApiProcess.on('error', e => log(`Nie udało się uruchomić serwera kont: ${e.message}`));
  gazikApiProcess.on('exit', code => { gazikApiProcess = null; log(`Serwer kont zakończył pracę (${code}).`); });
  for (let i=0;i<40;i++) {
    try {
      const response = await fetch(healthUrl);
      if (response.ok) { log('Serwer kont GazikClient uruchomiony automatycznie.'); return true; }
    } catch {}
    await new Promise(resolve => setTimeout(resolve, 250));
  }
  log('Nie udało się uruchomić lokalnego serwera kont. Sprawdź log launchera.');
  return false;
}
function stopBundledGazikApi() {
  if (gazikApiProcess && !gazikApiProcess.killed) {
    try { gazikApiProcess.kill(); } catch {}
  }
}

function makeWindow() {
  win = new BrowserWindow({
    width: 1240, height: 850, minWidth: 980, minHeight: 680,
    backgroundColor: '#00000000', transparent: true, title: 'SakuraClient', autoHideMenuBar: true,
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: false }
  });
  win.loadFile(path.join(__dirname, 'index.html'));
}

// GazikClient account and cosmetics API bridge.
let gazikApiBase = process.env.GAZIK_API_URL || 'http://127.0.0.1:8787';
let gazikApiToken = null;
const gazikSessionFile = () => path.join(app.getPath('userData'), 'gazikclient-session.json');
try {
  const saved = JSON.parse(fs.readFileSync(gazikSessionFile(), 'utf8'));
  if (saved && typeof saved.apiBase === 'string') gazikApiBase = saved.apiBase;
  if (saved && typeof saved.token === 'string') gazikApiToken = saved.token;
} catch {}
function saveGazikSession() {
  fs.mkdirSync(app.getPath('userData'), { recursive: true });
  fs.writeFileSync(gazikSessionFile(), JSON.stringify({apiBase:gazikApiBase,token:gazikApiToken}, null, 2), 'utf8');
}
function writeModApiConfig() {
  const configDir = path.join(gameDir(), 'config');
  fs.mkdirSync(configDir, { recursive: true });
  fs.writeFileSync(path.join(configDir, 'gazikclient-api.txt'), gazikApiBase.replace(/\/+$/, ''), 'utf8');
}
function writeLocalCosmetics(equipment) {
  const configDir = path.join(gameDir(), 'config');
  fs.mkdirSync(configDir, { recursive: true });
  const hat = equipment && equipment.hat === 'hat_santa' ? 'hat_santa' : null;
  fs.writeFileSync(path.join(configDir, 'sakuraclient-cosmetics.json'), JSON.stringify({ hat }), 'utf8');
  return { hat };
}
ipcMain.handle('gazik-local-cosmetics', async (_, equipment) => writeLocalCosmetics(equipment));
async function gazikApi(route, options={}) {
  const headers={'content-type':'application/json',...(options.headers||{})};
  if(gazikApiToken)headers.authorization=`Bearer ${gazikApiToken}`;
  const response=await fetch(gazikApiBase.replace(/\/+$/,'')+route,{...options,headers});
  const data=await response.json().catch(()=>({error:'Nieprawidłowa odpowiedź API.'}));
  if(!response.ok)throw new Error(data.error||`API HTTP ${response.status}`);
  return data;
}
ipcMain.handle('gazik-api-config', async () => ({apiBase:gazikApiBase}));
ipcMain.handle('gazik-api-register', async (_, data) => {
  const result=await gazikApi('/v1/register',{method:'POST',body:JSON.stringify(data||{})});
  gazikApiToken=result.token;saveGazikSession();return result.user;
});
ipcMain.handle('gazik-api-login', async (_, data) => {
  const result=await gazikApi('/v1/login',{method:'POST',body:JSON.stringify(data||{})});
  gazikApiToken=result.token;saveGazikSession();return result.user;
});
ipcMain.handle('gazik-api-logout', async () => {gazikApiToken=null;saveGazikSession();return true;});
ipcMain.handle('gazik-api-me', async () => gazikApi('/v1/me'));
ipcMain.handle('gazik-api-catalog', async () => gazikApi('/v1/catalog'));
ipcMain.handle('gazik-api-equipment', async (_, equipment) => gazikApi('/v1/me/equipped',{method:'PUT',body:JSON.stringify({equipped:equipment})}));
ipcMain.handle('gazik-api-skin-upload', async (_, skinPngBase64) => {
  if(typeof skinPngBase64 !== 'string' || skinPngBase64.length > 48 * 1024) throw new Error('Nieprawidłowy plik skina.');
  return gazikApi('/v1/me/skin',{method:'PUT',body:JSON.stringify({skinPngBase64})});
});
ipcMain.handle('gazik-api-local-equipment', async (_, data) => gazikApi('/v1/local/equipment',{method:'POST',body:JSON.stringify(data||{})}));
ipcMain.handle('gazik-api-friends', async () => gazikApi('/v1/me/friends'));
ipcMain.handle('gazik-api-friend-requests', async () => gazikApi('/v1/me/friend-requests'));
ipcMain.handle('gazik-api-add-friend', async (_, minecraftName) => gazikApi('/v1/me/friend-requests',{method:'POST',body:JSON.stringify({minecraftName})}));
ipcMain.handle('gazik-api-friend-response', async (_, requestId, action) => {
  if(!/^[0-9a-f-]{36}$/i.test(String(requestId)) || !['accept','decline'].includes(action)) throw new Error('Nieprawidłowe zaproszenie.');
  return gazikApi('/v1/me/friend-requests/'+requestId+'/'+action,{method:'POST',body:'{}'});
});
ipcMain.handle('gazik-api-shop', async () => gazikApi('/v1/shop/catalog'));
ipcMain.handle('gazik-api-purchase', async (_, itemId) => gazikApi('/v1/shop/purchase',{method:'POST',body:JSON.stringify({itemId})}));


// GazikClient self-updater: downloads signed/published GitHub Releases in the background.
function updateStatus(status, detail = {}) {
  send('app-update-status', { status, ...detail });
}
autoUpdater.on('checking-for-update', () => updateStatus('checking'));
autoUpdater.on('update-available', info => {
  log(`Dostępna aktualizacja SakuraClient ${info.version}. Pobieram ją w tle.`);
  updateStatus('available', { version: info.version });
});
autoUpdater.on('update-not-available', info => updateStatus('not-available', { version: info?.version }));
autoUpdater.on('download-progress', progress => updateStatus('downloading', {
  percent: Math.round(progress.percent || 0),
  transferred: progress.transferred || 0,
  total: progress.total || 0
}));
autoUpdater.on('update-downloaded', info => {
  log(`Aktualizacja SakuraClient ${info.version} została pobrana. Zostanie automatycznie zainstalowana w tej instalacji po zamknięciu launchera.`);
  updateStatus('downloaded', { version: info.version });
});
autoUpdater.on('error', error => {
  log(`Aktualizator GazikClient: ${error?.message || error}`);
  updateStatus('error', { message: error?.message || String(error) });
});
ipcMain.handle('app-check-updates', async () => {
  if (!app.isPackaged) return { skipped: true, reason: 'dev' };
  return await autoUpdater.checkForUpdates();
});
ipcMain.handle('app-install-update', () => {
  if (!app.isPackaged) return false;
  autoUpdater.quitAndInstall();
  return true;
});

app.whenReady().then(async () => {
  ensureGameFolders();
  await startBundledGazikApi();
  makeWindow();
  setTimeout(() => updateDiscordPresence().catch(()=>{}), 2500);
  setInterval(() => { if (readSettings().discordPresence && !discordReady && !discordConnecting) updateDiscordPresence().catch(()=>{}); }, 12000);
  if (app.isPackaged) {
    const checkSilently = () => autoUpdater.checkForUpdates().catch(e => log(`Nie udało się sprawdzić aktualizacji: ${e.message}`));
    setTimeout(checkSilently, 4000);
    // Keep an already-open launcher up to date too; downloads stay silent in the background.
    setInterval(checkSilently, 30 * 60 * 1000);
  }
  try { installBundledGazikMod(); }
  catch (e) { log(`AUTOMATYCZNA INSTALACJA MODÓW: ${e.message}`); }
});
app.on('before-quit', () => { stopBundledGazikApi(); stopDiscordPresence(); });
app.on('window-all-closed', () => { if (process.platform !== 'darwin') app.quit(); });

ipcMain.handle('open-external', async (_, url) => {
  if (typeof url === 'string' && /^https:\/\/(www\.)?(modrinth\.com|curseforge\.com|fabricmc\.net|minecraft\.net|adoptium\.net|discord\.com|discord\.gg)/i.test(url)) await shell.openExternal(url);
});
ipcMain.handle('open-game-folder', async () => { ensureGameFolders(); await shell.openPath(gameDir()); return gameDir(); });

ipcMain.handle('login-offline', async (_, username) => {
  const name = String(username || '').trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) throw new Error('Nick musi mieć 3–16 znaków: litery, cyfry lub _.');
  currentAuthorization = Authenticator.getAuth(name);
  currentProfile = { name, mode: 'offline' };
  send('profile', currentProfile);
  log(`Profil offline ustawiony: ${name}. Serwery premium wymagają konta Microsoft.`);
  return currentProfile;
});

ipcMain.handle('login-microsoft', async () => {
  log('Uruchamiam okno autoryzacji Microsoft...');
  try {
    const authManager = new Auth('select_account');
    const xboxManager = await authManager.launch('electron', { width: 520, height: 720, resizable: true });
    const token = await xboxManager.getMinecraft();
    const mcToken = token.mclc();
    if (!mcToken || !token.profile?.name) throw new Error('Konto nie ma profilu Minecraft Java Edition lub Microsoft nie zwrócił profilu.');
    currentAuthorization = mcToken;
    currentProfile = { name: token.profile.name, uuid: token.profile.id || token.profile.uuid || null, mode: 'microsoft' };
    send('profile', currentProfile);
    log(`Zalogowano jako ${token.profile.name}.`);
    return currentProfile;
  } catch (e) {
    log(`BŁĄD MICROSOFT AUTH: ${e?.stack || e?.message || String(e)}`);
    throw new Error(e?.message || String(e));
  }
});

function safeFilename(name) {
  const cleaned = path.basename(String(name || '').replace(/[<>:"/\\|?*\x00-\x1F]/g, '_'));
  if (!cleaned || cleaned === '.' || cleaned === '..') throw new Error('Nieprawidłowa nazwa pliku.');
  return cleaned;
}
ipcMain.handle('list-content', async (_, kind) => {
  if (!folders[kind]) throw new Error('Nieznany typ plików.');
  ensureGameFolders();
  const dir = path.join(gameDir(), folders[kind]);
  return fs.readdirSync(dir, { withFileTypes: true }).filter(x => x.isFile()).map(x => {
    const full = path.join(dir, x.name);
    return { name: x.name, enabled: !x.name.endsWith('.disabled'), size: fs.statSync(full).size, protected: kind === 'mods' && getProtectedMods().has(x.name.toLowerCase().endsWith('.disabled') ? x.name.toLowerCase().slice(0, -9) : x.name.toLowerCase()) };
  });
});
ipcMain.handle('add-content', async (_, kind) => {
  if (!folders[kind]) throw new Error('Nieznany typ plików.');
  const filters = kind === 'mods' || kind === 'plugins'
    ? [{ name: 'Pliki Java', extensions: ['jar'] }]
    : [{ name: 'Paczki ZIP', extensions: ['zip'] }, { name: 'Wszystkie pliki', extensions: ['*'] }];
  const picked = await dialog.showOpenDialog(win, { title: 'Wybierz pliki do dodania', properties: ['openFile', 'multiSelections'], filters });
  if (picked.canceled) return [];
  ensureGameFolders();
  const dir = path.join(gameDir(), folders[kind]);
  for (const src of picked.filePaths) {
    const dest = path.join(dir, safeFilename(path.basename(src)));
    if (path.resolve(src) !== path.resolve(dest)) fs.copyFileSync(src, dest);
  }
  log(`Dodano ${picked.filePaths.length} plik(ów) do ${folders[kind]}.`);
  return fs.readdirSync(dir);
});
ipcMain.handle('toggle-mod', async (_, filename) => {
  assertModNotProtected(filename);
  if (typeof filename !== 'string' || path.basename(filename) !== filename) throw new Error('Nieprawidłowa nazwa pliku.');
  const dir = path.join(gameDir(), 'mods');
  const from = path.join(dir, filename);
  const to = filename.endsWith('.disabled') ? path.join(dir, filename.slice(0, -9)) : path.join(dir, filename + '.disabled');
  if (!fs.existsSync(from)) throw new Error('Nie znaleziono moda.');
  fs.renameSync(from, to);
  return true;
});
ipcMain.handle('remove-content', async (_, kind, filename) => {
  if (kind === 'mods') assertModNotProtected(filename);
  if (!folders[kind] || typeof filename !== 'string' || path.basename(filename) !== filename) throw new Error('Nieprawidłowy plik.');
  const target = path.join(gameDir(), folders[kind], filename);
  if (fs.existsSync(target)) fs.unlinkSync(target);
  return true;
});
ipcMain.handle('list-versions', async () => {
  ensureGameFolders();
  const dir = path.join(gameDir(), 'versions');
  return fs.readdirSync(dir, { withFileTypes: true }).filter(x => x.isDirectory()).map(x => x.name).sort().reverse();
});

function modrinthType(type) {
  const map = {
    mods: { facet: 'project_type:mod', folder: 'mods', ext: '.jar' },
    plugins: { facet: 'all_project_types:plugin', folder: folders.plugins, ext: '.jar' },
    resourcepacks: { facet: 'project_type:resourcepack', folder: 'resourcepacks', ext: '.zip' },
    shaders: { facet: 'project_type:shader', folder: 'shaderpacks', ext: '.zip' },
    datapacks: { facet: 'all_project_types:datapack', folder: folders.datapacks, ext: '.zip' }
  };
  if (!map[type]) throw new Error('Nieobsługiwany typ projektu Modrinth.');
  return map[type];
}
async function mrFetch(url, options = {}) {
  const response = await fetch(url, { ...options, headers: { 'User-Agent': USER_AGENT, ...(options.headers || {}) } });
  if (!response.ok) {
    const body = await response.text().catch(() => '');
    throw new Error(`Modrinth zwrócił HTTP ${response.status}${body ? `: ${body.slice(0, 180)}` : ''}`);
  }
  return response;
}
ipcMain.handle('modrinth-search', async (_, params) => {
  const type = String(params?.type || 'mods');
  const spec = modrinthType(type);
  const query = String(params?.query || '').trim().slice(0, 100);
  const mcVersion = String(params?.gameVersion || '').trim();
  const loader = String(params?.loader || 'fabric').toLowerCase();
  const category = String(params?.category || '').trim();
  const sort = ['relevance','downloads','updated','newest'].includes(params?.sort) ? params.sort : 'downloads';
  const facets = [[spec.facet]];
  if (mcVersion) facets.push([`versions:${mcVersion}`]);
  if (type === 'mods' && ['fabric', 'forge', 'neoforge', 'quilt'].includes(loader)) facets.push([`categories:${loader}`]);
  if (category) facets.push([`categories:${category}`]);
  const url = new URL(`${MODRINTH}/search`);
  url.searchParams.set('query', query);
  url.searchParams.set('facets', JSON.stringify(facets));
  url.searchParams.set('limit', '20');
  url.searchParams.set('index', sort);
  const data = await (await mrFetch(url)).json();
  return (data.hits || []).map(p => ({
    id: p.project_id, slug: p.slug, title: p.title, author: p.author,
    description: p.description, downloads: p.downloads, icon: p.icon_url || null,
    url: `https://modrinth.com/${type === 'mods' ? 'mod' : type === 'plugins' ? 'plugin' : type === 'resourcepacks' ? 'resourcepack' : type === 'shaders' ? 'shader' : 'datapack'}/${p.slug}`
  }));
});
ipcMain.handle('modrinth-install', async (_, payload) => {
  const type = String(payload?.type || 'mods');
  const spec = modrinthType(type);
  const projectId = String(payload?.projectId || '');
  if (!/^[A-Za-z0-9]{5,12}$/.test(projectId)) throw new Error('Nieprawidłowy identyfikator projektu.');
  const gameVersion = String(payload?.gameVersion || '1.21.4');
  const loader = String(payload?.loader || 'fabric').toLowerCase();
  const url = new URL(`${MODRINTH}/project/${encodeURIComponent(projectId)}/version`);
  url.searchParams.set('game_versions', JSON.stringify([gameVersion]));
  if (type === 'mods') url.searchParams.set('loaders', JSON.stringify([loader]));
  if (type === 'plugins') url.searchParams.set('loaders', JSON.stringify(['paper', 'purpur', 'spigot', 'folia']));
  const versions = await (await mrFetch(url)).json();
  if (!Array.isArray(versions) || !versions.length) throw new Error(`Brak wersji zgodnej z Minecraft ${gameVersion}${type === 'mods' ? ` i loaderem ${loader}` : ''}.`);
  const version = versions.find(v => v.files?.some(f => f.primary)) || versions[0];
  const file = version.files?.find(f => f.primary) || version.files?.[0];
  if (!file?.url || !/^https:\/\/cdn\.modrinth\.com\//i.test(file.url)) throw new Error('Modrinth nie zwrócił prawidłowego adresu pliku.');
  const filename = safeFilename(file.filename || `${projectId}${spec.ext}`);
  if (!filename.toLowerCase().endsWith(spec.ext)) throw new Error(`Nieoczekiwany typ pliku: ${filename}`);
  ensureGameFolders();
  const destDir = path.join(gameDir(), spec.folder);
  fs.mkdirSync(destDir, { recursive: true });
  const dest = path.join(destDir, filename);
  const response = await mrFetch(file.url);
  const buffer = Buffer.from(await response.arrayBuffer());
  if (!buffer.length || buffer.length > 1024 * 1024 * 1024) throw new Error('Plik jest pusty lub przekracza limit 1 GB.');
  fs.writeFileSync(dest, buffer);
  log(`Pobrano z Modrinth: ${filename} → ${spec.folder}`);
  return { filename, folder: spec.folder, version: version.name || version.version_number };
});

function requiredJavaMajor(version) {
  const m = version.match(/^(\d+)\.(\d+)(?:\.(\d+))?/);
  if (!m) return 21;
  const major = Number(m[1]), minor = Number(m[2]), patch = Number(m[3] || 0);
  if (major === 1 && minor <= 16) return 8;
  if (major === 1 && minor <= 20 && minor >= 17) return 17;
  return 21;
}
function findJavaExecutable(dir) {
  const wanted = process.platform === 'win32' ? 'java.exe' : 'java';
  const stack = [dir];
  while (stack.length) {
    const current = stack.pop();
    let entries = [];
    try { entries = fs.readdirSync(current, { withFileTypes: true }); } catch { continue; }
    for (const entry of entries) {
      const full = path.join(current, entry.name);
      if (entry.isFile() && entry.name.toLowerCase() === wanted.toLowerCase() && full.toLowerCase().includes(`${path.sep}bin${path.sep}`)) return full;
      if (entry.isDirectory() && stack.length < 200) stack.push(full);
    }
  }
  return null;
}
async function getJavaPath(mcVersion) {
  const major = requiredJavaMajor(mcVersion);
  const runtimeDir = path.join(gameDir(), 'runtimes', `temurin-${major}`);
  const existing = findJavaExecutable(runtimeDir);
  if (existing) return existing;
  const systemJava = process.platform === 'win32' ? 'java.exe' : 'java';
  const check = spawnSync(systemJava, ['-version'], { encoding: 'utf8', windowsHide: true });
  const javaText = `${check.stdout || ''} ${check.stderr || ''}`;
  const versionMatch = javaText.match(/version\s+["']?(\d+)/i);
  const detectedMajor = versionMatch ? Number(versionMatch[1]) : 0;
  if (!check.error && check.status === 0 && detectedMajor === major) {
    log(`Używam Javy ${detectedMajor} z systemu.`);
    return systemJava;
  }
  if (detectedMajor && detectedMajor !== major) log(`Wykryto Javę ${detectedMajor}, ale Minecraft ${mcVersion} wymaga Javy ${major}. Pobieram właściwą wersję.`);
  if (process.platform !== 'win32' || process.arch !== 'x64') {
    throw new Error(`Nie znaleziono Javy ${major}. Automatyczne pobieranie jest obecnie przygotowane dla Windows 64-bit. Zainstaluj Temurin ${major} lub użyj Windows x64.`);
  }
  log(`Nie znaleziono Javy ${major}. Pobieram prywatne środowisko Java do GazikClient...`);
  send('launch-state', { busy: true, text: `POBIERANIE JAVA ${major}...` });
  const downloadUrls = [
    `https://api.adoptium.net/v3/binary/latest/${major}/ga/windows/x64/jre/hotspot/normal/eclipse`,
    ...(major === 21 ? ['https://aka.ms/download-jdk/microsoft-jdk-21-windows-x64.zip'] : [])
  ];
  let response = null;
  let lastDownloadError = null;
  for (const downloadUrl of downloadUrls) {
    try {
      const candidate = await fetch(downloadUrl, {
        redirect: 'follow',
        headers: { 'User-Agent': 'SakuraClient/2.11.10 (Windows Java runtime installer)' }
      });
      if (!candidate.ok) {
        lastDownloadError = new Error(`HTTP ${candidate.status} z ${new URL(candidate.url || downloadUrl).hostname}`);
        continue;
      }
      response = candidate;
      break;
    } catch (error) {
      lastDownloadError = error;
    }
  }
  if (!response) throw new Error(`Nie udało się automatycznie pobrać Javy. ${lastDownloadError?.message || ''}`);
  const zipPath = path.join(gameDir(), 'runtimes', `temurin-${major}.zip`);
  await pipeline(Readable.fromWeb(response.body), fs.createWriteStream(zipPath));
  fs.mkdirSync(runtimeDir, { recursive: true });
  try {
    await extract(zipPath, { dir: runtimeDir });
  } finally {
    try { fs.unlinkSync(zipPath); } catch {}
  }
  const javaPath = findJavaExecutable(runtimeDir);
  if (!javaPath) throw new Error('Java została pobrana, ale nie znaleziono pliku bin/java.exe.');
  const verify = spawnSync(javaPath, ['-version'], { encoding: 'utf8', windowsHide: true });
  if (verify.error || verify.status !== 0) throw new Error('Pobrana Java nie uruchamia się poprawnie.');
  log(`Java ${major} gotowa: ${javaPath}`);
  return javaPath;
}
ipcMain.handle('java-status', async (_, version) => {
  const major = requiredJavaMajor(String(version || '1.21.4'));
  const runtime = findJavaExecutable(path.join(gameDir(), 'runtimes', `temurin-${major}`));
  const check = spawnSync(process.platform === 'win32' ? 'java.exe' : 'java', ['-version'], { encoding: 'utf8', windowsHide: true });
  return { major, installed: !!runtime || (!check.error && check.status === 0), bundled: !!runtime };
});

ipcMain.handle('launch-game', async (_, settings) => {
  if (launching) throw new Error('Minecraft jest już uruchamiany.');
  if (!currentAuthorization || !currentProfile) throw new Error('Najpierw zaloguj się albo wybierz profil offline.');
  const ram = Math.max(2, Math.min(16, Number(settings?.ram) || 4));
  const version = String(settings?.version || '1.21.4').trim();
  if (!/^\d{1,2}\.\d{1,2}(?:\.\d{1,2})?$/.test(version)) throw new Error('Wpisz poprawną wersję, np. 1.21.4.');
  const loaderName = ['vanilla', 'fabric', 'forge', 'neoforge'].includes(settings?.loader) ? settings.loader : 'fabric';
  ensureGameFolders();
  writeModApiConfig();
  launching = true;
  send('launch-state', { busy: true, text: 'SPRAWDZANIE JAVY...' });
  log(`Przygotowuję Minecraft ${version} / ${loaderName}, RAM: ${ram} GB.`);
  try {
    if (loaderName === 'fabric') installBundledGazikMod();
    const javaPath = await getJavaPath(version);
    const launcher = new Client();
    let config = {};
    if (loaderName !== 'vanilla') {
      const loaders = { fabric, forge, neoforge };
      config = await loaders[loaderName].getMCLCLaunchConfig({ gameVersion: version, rootPath: gameDir() });
    }
    launcher.on('debug', e => log(e));
    launcher.on('data', e => log(e));
    launcher.on('download', e => log(`Pobrano: ${e}`));
    launcher.on('progress', e => { if (e && typeof e === 'object') send('launch-progress', e); });
    launcher.on('close', code => {
      log(`Minecraft zakończył działanie (kod ${code}).`);
      launching = false; gameProcess = null;
      discordPresenceContext = { ...discordPresenceContext, playing:false, serverName:null, fps:null };
      updateDiscordPresence().catch(()=>{});
      send('launch-state', { busy: false, text: 'Minecraft został zamknięty.' });
      if(win && !win.isDestroyed()) win.show();
    });
    launcher.on('error', e => log(`BŁĄD GRY: ${e?.message || e}`));
    const options = {
      ...config, authorization: currentAuthorization, root: gameDir(), javaPath,
      ...(loaderName === 'vanilla' ? { version: { number: version, type: 'release' } } : {}),
      memory: { min: '2G', max: `${ram}G` },
      window: (() => { const prefs=readSettings(); return { width:prefs.windowWidth, height:prefs.windowHeight, fullscreen:prefs.fullscreen }; })()
    };
    const prefs=readSettings();
    if(prefs.cleanupDays) cleanupOldLogs(prefs.cleanupDays);
    if(prefs.hideLauncherDuringGame && win) win.hide();
    gameProcess = await launcher.launch(options);
    discordPresenceContext = { ...discordPresenceContext, playing:true, playerName:currentProfile?.name||null };
    updateDiscordPresence().catch(()=>{});
    log('Polecenie uruchomienia gry zostało przekazane.');
    return { started: true };
  } catch (e) {
    launching = false;
    if(win && !win.isDestroyed()) win.show();
    send('launch-state', { busy: false, text: 'NIE UDAŁO SIĘ URUCHOMIĆ GRY.' });
    log(`BŁĄD STARTU: ${e?.stack || e?.message || e}`);
    throw new Error(e?.message || String(e));
  }
});
