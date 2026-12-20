const $ = id => document.getElementById(id);
let profile = null;
function addLog(line) { const box=$('log'); box.textContent=`[${new Date().toLocaleTimeString('pl-PL')}] ${line}\n`+box.textContent; }
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}

function updatePlayerSkin(p){
  const img=$('playerSkin');
  if(!img)return;
  const name=String(p?.name||'Steve').trim();
  // mc-heads zwraca render 3D aktualnego skina przypisanego do nicku/UUID.
  const raw=String(p?.uuid||'');
  const uuid=raw.replace(/[^a-fA-F0-9]/g,'');
  const lookup=(uuid.length===32)?uuid:encodeURIComponent(name);
  img.onerror=()=>{
    if(img.dataset.fallback==='1')return;
    img.dataset.fallback='1';
    img.src='https://mc-heads.net/body/Steve/300';
    addLog(`Nie znaleziono skina dla ${name}; wyświetlam domyślnego Steve'a.`);
  };
  img.dataset.fallback='0';
  img.alt=`Skin gracza ${name}`;
  img.src=`https://mc-heads.net/body/${lookup}/300`;
}
function showProfile(p){profile=p;updatePlayerSkin(p);$('profile').innerHTML=`<div class="avatar">${escapeHtml(p.name.slice(0,1).toUpperCase())}</div><div><b>${escapeHtml(p.name)}</b><small>${p.mode==='microsoft'?'KONTO MICROSOFT':'PROFIL OFFLINE'}</small></div>`;$('accountStatus').textContent=p.mode==='microsoft'?'ZALOGOWANO':'OFFLINE';$('play').disabled=false;$('launchText').textContent='GOTOWY DO GRY';syncLocalCosmeticsToGame(p);}
function showPage(name){document.querySelectorAll('.page').forEach(p=>p.classList.toggle('active',p.id===`page-${name}`));document.querySelectorAll('.nav').forEach(b=>b.classList.toggle('active',b.dataset.page===name));if(name==='cosmetics')cosRender();if(name==='profiles')renderLaunchProfiles();if(name==='shop')refreshShop();if(name==='mods')refreshFiles('mods','modsList');if(name==='packs')refreshFiles('resourcepacks','packsList');if(name==='packs')refreshFiles('shaderpacks','shadersList');if(name==='versions')refreshVersions();if(name==='modrinth')syncModrinthFilters();}
document.querySelectorAll('.nav').forEach(b=>b.addEventListener('click',()=>showPage(b.dataset.page)));
$('ram').addEventListener('input',()=> $('ramValue').textContent=`${$('ram').value} GB`);
$('loader').addEventListener('change',()=> $('loaderBadge').textContent=$('loader').selectedOptions[0].text.toUpperCase()+' LOADER');
$('gameVersion').addEventListener('input',()=> $('versionBadge').textContent=$('gameVersion').value||'—');
$('msLogin').addEventListener('click',async()=>{const b=$('msLogin');b.disabled=true;addLog('Rozpoczynam logowanie Microsoft...');try{showProfile(await window.gazik.loginMicrosoft());}catch(e){addLog(`Błąd logowania: ${e.message}`);alert(`Logowanie Microsoft nie powiodło się:\n${e.message}\n\nSzczegóły znajdziesz w dzienniku launchera.`);}finally{b.disabled=false;}});
$('offlineLogin').addEventListener('click',async()=>{try{showProfile(await window.gazik.loginOffline($('nickname').value));}catch(e){alert(e.message);}});
$('play').addEventListener('click',async()=>{if(!profile)return;const b=$('play');b.disabled=true;$('launchText').textContent='URUCHAMIANIE...';try{await window.gazik.launchGame({ram:Number($('ram').value),version:$('gameVersion').value,loader:$('loader').value});addLog('Uruchamianie gry przekazane do systemu.');}catch(e){addLog(`Nie udało się uruchomić: ${e.message}`);alert(`Nie udało się uruchomić gry:\n${e.message}`);b.disabled=false;$('launchText').textContent='GOTOWY DO GRY';}});
$('clearLog').addEventListener('click',()=> $('log').textContent='Dziennik wyczyszczony.');
async function refreshFiles(kind,target){const box=$(target);box.innerHTML='<small class="hint">Wczytywanie…</small>';try{const files=await window.gazik.listContent(kind);box.innerHTML=files.length?files.map(f=>`<div class="file-row"><div><b>${escapeHtml(f.name)} ${f.protected?'🔒':''}</b><small>${(f.size/1024/1024).toFixed(2)} MB · ${f.protected?'wymagany mod GazikClient':f.enabled===false?'wyłączony':'aktywny'}</small></div><div class="file-actions">${kind==='mods'?(f.protected?'<span class="hint">Chroniony</span>':`<button class="btn mini" data-toggle="${escapeHtml(f.name)}">${f.enabled===false?'Włącz':'Wyłącz'}</button>`):''}${f.protected?'':`<button class="btn mini danger" data-remove="${escapeHtml(f.name)}">Usuń</button>`}</div></div>`).join(''):'<p class="empty">Brak plików. Kliknij „Dodaj”, aby zainstalować.</p>';
box.querySelectorAll('[data-toggle]').forEach(b=>b.addEventListener('click',async()=>{try{await window.gazik.toggleMod(b.dataset.toggle);refreshFiles(kind,target);}catch(e){alert(e.message);}}));
box.querySelectorAll('[data-remove]').forEach(b=>b.addEventListener('click',async()=>{if(!confirm(`Usunąć ${b.dataset.remove}?`))return;try{await window.gazik.removeContent(kind,b.dataset.remove);refreshFiles(kind,target);}catch(e){alert(e.message);}}));
}catch(e){box.innerHTML=`<p class="empty">Błąd: ${escapeHtml(e.message)}</p>`;}}
$('addMod').addEventListener('click',async()=>{await window.gazik.addContent('mods');refreshFiles('mods','modsList');});
$('addPack').addEventListener('click',async()=>{await window.gazik.addContent('resourcepacks');refreshFiles('resourcepacks','packsList');});
$('addShader').addEventListener('click',async()=>{await window.gazik.addContent('shaderpacks');refreshFiles('shaderpacks','shadersList');});
async function refreshVersions(){const box=$('versionsList');try{const v=await window.gazik.listVersions();box.innerHTML=v.length?v.map(x=>`<div class="file-row"><div><b>${escapeHtml(x)}</b><small>Zainstalowana wersja</small></div><button class="btn mini" data-use="${escapeHtml(x)}">Użyj na ekranie Graj</button></div>`).join(''):'<p class="empty">Nie ma jeszcze zainstalowanych wersji. Uruchom grę, aby pobrać wybraną instalację.</p>';box.querySelectorAll('[data-use]').forEach(b=>b.addEventListener('click',()=>{const v=b.dataset.use;const match=v.match(/\d+\.\d+(?:\.\d+)?/);if(match)$('gameVersion').value=match[0];$('versionBadge').textContent=$('gameVersion').value;showPage('play');}));}catch(e){box.textContent=e.message;}}
$('refreshVersions').addEventListener('click',refreshVersions);
$('openFolder').addEventListener('click',async()=>{const p=await window.gazik.openGameFolder();$('gamePath').textContent=p;});
window.gazik.onLog(addLog);window.gazik.onProfile(p=>{showProfile(p);syncHomeIdentity();});
window.gazik.onLaunchState(s=>{$('launchText').textContent=s.text.toUpperCase();$('play').disabled=s.busy||!profile;});
window.gazik.onProgress(p=>{if(p&&p.task)addLog(`Postęp: ${p.task}`);});


function syncModrinthFilters(){
  $('mrGameVersion').textContent=$('gameVersion').value||'1.21.4';
  $('mrLoader').textContent=$('loader').selectedOptions[0]?.text||'Fabric';
}
$('gameVersion').addEventListener('change',syncModrinthFilters);
$('loader').addEventListener('change',syncModrinthFilters);
$('mrType').addEventListener('change',()=>{$('mrResults').innerHTML='<p class="empty">Wpisz nazwę dodatku i wyszukaj.</p>';});
async function searchModrinth(){
  const button=$('mrSearch'), box=$('mrResults');
  button.disabled=true;button.textContent='Szukam...';box.innerHTML='<p class="empty">Łączenie z Modrinth...</p>';
  const type=$('mrType').value, query=$('mrQuery').value;
  const gameVersion=$('gameVersion').value||'1.21.4', loader=$('loader').value;
  syncModrinthFilters();
  try{
    const hits=await window.gazik.modrinthSearch({type,query,gameVersion,loader});
    if(!hits.length){box.innerHTML='<p class="empty">Nie znaleziono dodatków zgodnych z wybraną wersją. Spróbuj innej frazy lub wersji Minecrafta.</p>';return;}
    box.innerHTML=hits.map(p=>`<article class="mr-card">
      ${p.icon?`<img class="mr-icon" src="${escapeHtml(p.icon)}" alt="">`:'<div class="mr-icon"></div>'}
      <div class="mr-info"><b>${escapeHtml(p.title)}</b><p>${escapeHtml(p.description||'')}</p><small>Autor: ${escapeHtml(p.author||'Nieznany')} · ${Number(p.downloads||0).toLocaleString('pl-PL')} pobrań</small></div>
      <div class="mr-actions"><button class="btn mini" data-open="${escapeHtml(p.url)}">Strona</button><button class="btn primary" data-install="${escapeHtml(p.id)}">Pobierz</button></div>
    </article>`).join('');
    box.querySelectorAll('[data-open]').forEach(b=>b.addEventListener('click',()=>window.gazik.openExternal(b.dataset.open)));
    box.querySelectorAll('[data-install]').forEach(b=>b.addEventListener('click',async()=>{
      const install=b, projectId=install.dataset.install;
      install.disabled=true;install.textContent='Pobieram...';
      try{
        const result=await window.gazik.modrinthInstall({type,projectId,gameVersion,loader});
        install.textContent='Pobrano ✓';addLog(`Modrinth: ${result.filename} zainstalowany w ${result.folder}.`);
      }catch(e){install.disabled=false;install.textContent='Pobierz';alert(`Nie udało się pobrać dodatku:\n${e.message}`);}
    }));
  }catch(e){box.innerHTML=`<p class="empty">Błąd połączenia z Modrinth: ${escapeHtml(e.message)}</p>`;}
  finally{button.disabled=false;button.textContent='Szukaj w Modrinth';}
}
$('mrSearch').addEventListener('click',searchModrinth);
$('mrQuery').addEventListener('keydown',e=>{if(e.key==='Enter')searchModrinth();});

// Home dashboard bindings
function syncHomeIdentity(){
  const name=profile?.name||'Gość';
  if(profile)updatePlayerSkin(profile);
  const mode=profile?(profile.mode==='microsoft'?'KONTO MICROSOFT':'PROFIL OFFLINE'):'Zaloguj się, aby grać';
  ['homePlayerName','homeProfileName','rightAccountName'].forEach(id=>{const el=$(id);if(el)el.textContent=name;});
  ['homeProfileMode','rightAccountMode'].forEach(id=>{const el=$(id);if(el)el.textContent=mode;});
  const initial=profile?.name?.slice(0,1).toUpperCase()||'G';
  ['miniAvatar','rightAvatar'].forEach(id=>{const el=$(id);if(el)el.textContent=initial;});
}
const originalShowProfile=showProfile;
showProfile=function(p){originalShowProfile(p);syncHomeIdentity();};
$('ram').addEventListener('input',()=>{const el=$('homeRam');if(el)el.textContent=$('ram').value+' GB';});
document.querySelectorAll('[data-goto]').forEach(b=>b.addEventListener('click',()=>showPage(b.dataset.goto)));
document.querySelectorAll('.nav').forEach(b=>b.addEventListener('click',()=>{if(b.dataset.page==='versions')$('launchText').textContent='PROFILE GRY';}));


// Simple local cosmetics wardrobe: no separate account or API setup.
const COS_ITEMS = [
 {id:'hat_classic',type:'hat',name:'Czapka klasyczna',icon:'🧢',rarity:'COMMON',color:'#b72d3b'},
 {id:'hat_santa',type:'hat',name:'Czapka Mikołaja',icon:'🎅',rarity:'EPIC',color:'#c91f35'},
 {id:'hat_crown',type:'hat',name:'Korona królewska',icon:'👑',rarity:'EPIC',color:'#b98a35'},
 {id:'hat_ninja',type:'hat',name:'Maska ninja',icon:'🥷',rarity:'RARE',color:'#56627e'},
 {id:'cape_red',type:'cape',name:'Peleryna Gazik Red',icon:'🧣',rarity:'RARE',color:'#e52d3e'},
 {id:'cape_shadow',type:'cape',name:'Peleryna Cienia',icon:'🌑',rarity:'EPIC',color:'#66527f'},
 {id:'cape_flame',type:'cape',name:'Peleryna Ognia',icon:'🔥',rarity:'LEGENDARY',color:'#d75b27'},
 {id:'pet_dragon',type:'pet',name:'Mały smok',icon:'🐉',rarity:'LEGENDARY',color:'#548b65'},
 {id:'pet_slime',type:'pet',name:'Slime',icon:'🟢',rarity:'COMMON',color:'#64a86c'},
 {id:'pet_bee',type:'pet',name:'Pszczółka',icon:'🐝',rarity:'RARE',color:'#c6a33d'},
 {id:'boots_neon',type:'boots',name:'Neonowe buty',icon:'👟',rarity:'RARE',color:'#398b9d'},
 {id:'boots_fire',type:'boots',name:'Ogniste buty',icon:'🥾',rarity:'EPIC',color:'#c85a31'},
 {id:'boots_diamond',type:'boots',name:'Diamentowe buty',icon:'💎',rarity:'LEGENDARY',color:'#4ba7ba'}
];
const COS_LABELS={all:'Wszystkie kosmetyki',hat:'Czapki',cape:'Peleryny',pet:'Pety',boots:'Buty'};
let cosCategory='all'; let cosQuery='';
let cosRemoteItems=null, cosAccount=null;
let cosEquipped={};
function syncLocalCosmeticsToGame(playerProfile){
 const mcName=playerProfile?.name;
 if(!mcName||!window.gazik?.apiLocalEquipment)return;
 window.gazik.apiLocalEquipment({minecraftName:mcName,equipment:cosEquipped})
  .then(()=>addLog('Zestaw kosmetyków zsynchronizowany z Minecraft dla '+mcName+'.'))
  .catch(e=>addLog('Synchronizacja kosmetyków nie powiodła się: '+e.message));
}

try { const saved=JSON.parse(localStorage.getItem('gazikclient.cosmetics.loadout')||'{}'); if(saved&&typeof saved==='object'&&!Array.isArray(saved)) cosEquipped=saved; } catch { localStorage.removeItem('gazikclient.cosmetics.loadout'); }
function cosRender(){
 const source=cosRemoteItems||COS_ITEMS; const items=source.filter(x=>(cosCategory==='all'||x.type===cosCategory)&&(!cosQuery||(x.name+' '+x.rarity).toLowerCase().includes(cosQuery)));
 $('cosCategoryTitle').textContent=COS_LABELS[cosCategory];
 $('cosmeticCatalog').innerHTML=items.map(x=>{const on=cosEquipped[x.type]===x.id;return `<article class="cos-card ${on?'is-equipped':''}"><div class="cos-preview" style="--cos-color:${x.color}"><span>${x.icon}</span>${on?'<b class="cos-check">✓ ZAŁOŻONO</b>':''}</div><div class="cos-card-info"><small>${x.rarity}</small><strong>${x.name}</strong><button class="btn ${on?'secondary':'primary'} cos-equip" data-cos-id="${x.id}">${on?'Zdejmij':'Załóż'}</button></div></article>`}).join('');
 $('cosEquippedCount').textContent=Object.keys(cosEquipped).length+' ZAŁOŻONYCH';
 $('cosEquippedSummary').textContent=Object.entries(cosEquipped).map(([slot,id])=>COS_ITEMS.find(x=>x.id===id)?.name).filter(Boolean).join(' • ')||'Brak kosmetyków';
 document.querySelectorAll('.cos-category').forEach(b=>b.classList.toggle('active',b.dataset.cosCategory===cosCategory));
 document.querySelectorAll('.cos-equip').forEach(b=>b.addEventListener('click',()=>{const item=COS_ITEMS.find(x=>x.id===b.dataset.cosId);if(!item)return;if(cosEquipped[item.type]===item.id)delete cosEquipped[item.type];else cosEquipped[item.type]=item.id;localStorage.setItem('gazikclient.cosmetics.loadout',JSON.stringify(cosEquipped));
    if(cosAccount)window.gazik.apiEquipment(cosEquipped).then(()=>addLog('Wyposażenie zsynchronizowano z kontem GazikClient.')).catch(e=>addLog('Błąd synchronizacji kosmetyków: '+e.message));
    if(profile)syncLocalCosmeticsToGame(profile);
    cosRender();}));
}
document.querySelectorAll('.cos-category').forEach(b=>b.addEventListener('click',()=>{cosCategory=b.dataset.cosCategory;cosRender();})); const cosSearch=$('cosSearch'); if(cosSearch)cosSearch.addEventListener('input',()=>{cosQuery=cosSearch.value.trim().toLowerCase();cosRender();});
$('cosClearAll').addEventListener('click',()=>{cosEquipped={};localStorage.setItem('gazikclient.cosmetics.loadout','{}');if(cosAccount)window.gazik.apiEquipment(cosEquipped).catch(e=>addLog(e.message));if(profile)syncLocalCosmeticsToGame(profile);cosRender();});
cosRender();


// Profile cards: local configurations. Use an in-app dialog (window.prompt is unreliable in Electron).
const PROFILE_STORE='gazikclient.launchProfiles.v1';
function readLaunchProfiles(){
  try {
    const value=JSON.parse(localStorage.getItem(PROFILE_STORE)||'[]');
    return Array.isArray(value)?value.filter(p=>p&&typeof p==='object'&&p.id&&p.name):[];
  } catch { return []; }
}
function saveLaunchProfiles(items){
  localStorage.setItem(PROFILE_STORE,JSON.stringify(items));
}
function openProfileDialog(existing=null){
  const current=existing||{name:'Mój profil',version:$('gameVersion')?.value||'1.21.4',ram:Number($('ram')?.value)||4,loader:$('loader')?.value||'fabric'};
  document.getElementById('profileDialog')?.remove();
  const overlay=document.createElement('div');
  overlay.id='profileDialog';
  overlay.className='profile-dialog-overlay';
  overlay.innerHTML=`
    <form class="profile-dialog" id="profileDialogForm" role="dialog" aria-modal="true" aria-labelledby="profileDialogTitle">
      <div class="eyebrow">USTAWIENIA INSTALACJI</div>
      <h2 id="profileDialogTitle">${existing?'Edytuj profil':'Nowy profil'}</h2>
      <label>Nazwa profilu<input name="name" maxlength="32" required value="${escapeHtml(current.name)}" placeholder="np. Survival"></label>
      <label>Wersja Minecraft<input name="version" required pattern="\\d+\\.\\d+(\\.\\d+)?" value="${escapeHtml(current.version)}" placeholder="1.21.4"></label>
      <label>Mod loader<select name="loader">
        <option value="fabric" ${current.loader==='fabric'?'selected':''}>Fabric</option>
        <option value="forge" ${current.loader==='forge'?'selected':''}>Forge</option>
        <option value="neoforge" ${current.loader==='neoforge'?'selected':''}>NeoForge</option>
        <option value="vanilla" ${current.loader==='vanilla'?'selected':''}>Vanilla</option>
      </select></label>
      <label>Pamięć RAM <span class="profile-ram-value">${Number(current.ram)||4} GB</span><input name="ram" type="range" min="2" max="16" step="1" value="${Math.max(2,Math.min(16,Number(current.ram)||4))}"></label>
      <p class="profile-dialog-error" id="profileDialogError" aria-live="polite"></p>
      <div class="profile-dialog-actions"><button type="button" class="btn secondary" id="profileDialogCancel">Anuluj</button><button type="submit" class="btn primary">${existing?'Zapisz zmiany':'Utwórz profil'}</button></div>
    </form>`;
  document.body.appendChild(overlay);
  const form=overlay.querySelector('form'),ram=form.elements.ram,ramText=overlay.querySelector('.profile-ram-value');
  ram.addEventListener('input',()=>ramText.textContent=ram.value+' GB');
  const close=()=>overlay.remove();
  overlay.querySelector('#profileDialogCancel').addEventListener('click',close);
  overlay.addEventListener('click',e=>{if(e.target===overlay)close();});
  form.addEventListener('submit',e=>{
    e.preventDefault();
    const data=new FormData(form);
    const name=String(data.get('name')||'').trim();
    const version=String(data.get('version')||'').trim();
    const memory=Number(data.get('ram'));
    const loader=String(data.get('loader'));
    if(!name||!/^[0-9]+\\.[0-9]+(?:\\.[0-9]+)?$/.test(version)||!Number.isInteger(memory)||memory<2||memory>16){
      overlay.querySelector('#profileDialogError').textContent='Sprawdź nazwę, wersję Minecraft i RAM (2–16 GB).';return;
    }
    const items=readLaunchProfiles();
    if(existing){
      const updated={...existing,name,version,ram:memory,loader};
      saveLaunchProfiles(items.map(p=>p.id===existing.id?updated:p));
    }else{
      items.push({id:'profile_'+Date.now().toString(36)+'_'+Math.random().toString(36).slice(2,7),name,version,ram:memory,loader,lastPlayed:0});
      saveLaunchProfiles(items);
    }
    close();renderLaunchProfiles();
  });
  form.elements.name.focus();
}
function renderLaunchProfiles(){
  const box=$('profileCards');if(!box)return;
  const profiles=readLaunchProfiles();
  const q=($('profileSearch')?.value||'').trim().toLowerCase();
  const visible=profiles.filter(p=>(String(p.name)+' '+String(p.version)+' '+String(p.loader)).toLowerCase().includes(q));
  box.innerHTML=visible.length?visible.map(p=>`<article class="launch-profile-card">
    <div class="launch-profile-head"><div class="profile-fire">✿</div><div><h3>${escapeHtml(p.name)}</h3><small>${escapeHtml(p.version)} · ${escapeHtml(p.loader)}</small></div><span class="profile-state">${p.lastPlayed?'Ostatnio uruchomiono':'Nowy profil'}</span></div>
    <div class="profile-stat"><span>RAM</span><b>${Number(p.ram)||4} GB</b></div>
    <div class="profile-stat"><span>Mod loader</span><b>${escapeHtml(p.loader)}</b></div>
    <div class="profile-card-actions"><button class="btn primary" data-profile-play="${escapeHtml(p.id)}">▶ GRAJ</button><button class="btn secondary" data-profile-edit="${escapeHtml(p.id)}">⚙ EDYTUJ</button><button class="btn mini danger" data-profile-delete="${escapeHtml(p.id)}">Usuń</button></div>
  </article>`).join(''):'<div class="empty profile-empty">Nie ma jeszcze profili. Kliknij „Nowy profil”.</div>';
  box.querySelectorAll('[data-profile-play]').forEach(button=>button.addEventListener('click',async()=>{
    const p=readLaunchProfiles().find(x=>x.id===button.dataset.profilePlay);if(!p)return;
    $('gameVersion').value=p.version;$('loader').value=p.loader;$('ram').value=String(p.ram);
    $('ramValue').textContent=p.ram+' GB';$('versionBadge').textContent=p.version;
    $('loaderBadge').textContent=p.loader.toUpperCase()+' LOADER';if($('homeRam'))$('homeRam').textContent=p.ram+' GB';
    showPage('play');
    if(!profile){alert('Najpierw zaloguj się na konto Microsoft lub ustaw nick offline.');return;}
    button.disabled=true;
    try{
      await window.gazik.launchGame({ram:Number(p.ram),version:p.version,loader:p.loader});
      saveLaunchProfiles(readLaunchProfiles().map(x=>x.id===p.id?{...x,lastPlayed:Date.now()}:x));
    }catch(error){alert('Nie udało się uruchomić profilu: '+error.message);}
    finally{button.disabled=false;}
  }));
  box.querySelectorAll('[data-profile-edit]').forEach(button=>button.addEventListener('click',()=>{
    const p=readLaunchProfiles().find(x=>x.id===button.dataset.profileEdit);if(p)openProfileDialog(p);
  }));
  box.querySelectorAll('[data-profile-delete]').forEach(button=>button.addEventListener('click',()=>{
    const p=readLaunchProfiles().find(x=>x.id===button.dataset.profileDelete);if(!p)return;
    if(confirm('Usunąć profil „'+p.name+'”?')){saveLaunchProfiles(readLaunchProfiles().filter(x=>x.id!==p.id));renderLaunchProfiles();}
  }));
}
function createLaunchProfile(){openProfileDialog();}
if($('newProfile'))$('newProfile').addEventListener('click',createLaunchProfile);
if($('refreshProfileCards'))$('refreshProfileCards').addEventListener('click',renderLaunchProfiles);
if($('profileSearch'))$('profileSearch').addEventListener('input',renderLaunchProfiles);
if($('page-profiles'))renderLaunchProfiles();
function renderLocalFriends(){
  const box=$('localFriends');if(!box)return;
  let friends=[];try{friends=JSON.parse(localStorage.getItem('gazikclient.localFriends')||'[]')}catch{}
  box.innerHTML=friends.map(n=>`<span class="friend-pill">${escapeHtml(n)}</span>`).join('')||'';
}
renderLocalFriends();
if($('rewardDiscord'))$('rewardDiscord').addEventListener('click',()=>window.gazik.openExternal('https://discord.com/app'));


// Real account/API integration. The API base defaults to localhost for local testing.
async function refreshGazikAccount(){
 const status=$('apiAccountStatus'),title=$('apiAccountTitle'),logout=$('apiLogout');
 try{
  const result=await window.gazik.apiMe();cosAccount=result.user;
  title.textContent='KONTO: '+cosAccount.username+' · '+cosAccount.coins+' MONET';
  status.textContent='Połączono · nick Minecraft: '+cosAccount.minecraftName;
  logout.hidden=false;
  cosEquipped=cosAccount.equipment||{};
  localStorage.setItem('gazikclient.cosmetics.loadout',JSON.stringify(cosEquipped));
  const owned=new Set(cosAccount.owned||[]);
  const catalog=await window.gazik.apiCatalog();
  cosRemoteItems=(catalog.items||[]).filter(x=>owned.has(x.id));
  cosRender();await refreshFriendsRemote();await refreshShop();
 }catch(e){
  cosAccount=null;title.textContent='KONTO GAZIKCLIENT';status.textContent='Serwer lokalny działa automatycznie · zaloguj się lub utwórz konto GazikClient.';
  logout.hidden=true;cosRemoteItems=null;
 }
}
async function accountRegister(){
 const username=prompt('Nazwa konta GazikClient (3–16 znaków):');if(!username)return;
 const password=prompt('Hasło (minimum 10 znaków):');if(!password)return;
 const minecraftName=prompt('Nick Minecraft przypisany do konta:',$('nickname')?.value||profile?.name||'');if(!minecraftName)return;
 try{await window.gazik.apiRegister({username,password,minecraftName});await refreshGazikAccount();alert('Konto GazikClient utworzone.');}
 catch(e){alert('Nie udało się utworzyć konta: '+e.message);}
}
async function accountLogin(){
 const username=prompt('Nazwa konta GazikClient:');if(!username)return;
 const password=prompt('Hasło:');if(!password)return;
 try{await window.gazik.apiLogin({username,password});await refreshGazikAccount();alert('Zalogowano do konta GazikClient.');}
 catch(e){alert('Logowanie nie powiodło się: '+e.message);}
}
if($('apiRegister'))$('apiRegister').addEventListener('click',accountRegister);
if($('apiLogin'))$('apiLogin').addEventListener('click',accountLogin);
if($('apiLogout'))$('apiLogout').addEventListener('click',async()=>{await window.gazik.apiLogout();cosAccount=null;cosRemoteItems=null;await refreshGazikAccount();});
async function refreshFriendsRemote(){
  const box=$('localFriends');if(!box)return;
  try{
   const [f,r]=await Promise.all([window.gazik.apiFriends(),window.gazik.apiFriendRequests()]);
   const accepted=(f.friends||[]).map(x=>'<span class="friend-pill">'+escapeHtml(x.minecraftName)+' <b>[Friend]</b></span>').join('');
   const incoming=(r.incoming||[]).map(x=>'<div class="friend-request"><span>'+escapeHtml(x.from.minecraftName)+'</span><button class="btn mini" data-friend-accept="'+escapeHtml(x.id)+'">Przyjmij</button><button class="btn mini danger" data-friend-decline="'+escapeHtml(x.id)+'">Odrzuć</button></div>').join('');
   const outgoing=(r.outgoing||[]).map(x=>'<div class="friend-request pending">Zaproszenie do '+escapeHtml(x.to.minecraftName)+' · oczekuje</div>').join('');
   box.innerHTML=(accepted||'<small>Brak zaakceptowanych znajomych.</small>')+(incoming?'<h4>Otrzymane zaproszenia</h4>'+incoming:'')+(outgoing?'<h4>Wysłane zaproszenia</h4>'+outgoing:'');
   box.querySelectorAll('[data-friend-accept]').forEach(b=>b.addEventListener('click',async()=>{b.disabled=true;try{await window.gazik.apiFriendResponse(b.dataset.friendAccept,'accept');await refreshFriendsRemote();}catch(e){alert(e.message);b.disabled=false;}}));
   box.querySelectorAll('[data-friend-decline]').forEach(b=>b.addEventListener('click',async()=>{b.disabled=true;try{await window.gazik.apiFriendResponse(b.dataset.friendDecline,'decline');await refreshFriendsRemote();}catch(e){alert(e.message);b.disabled=false;}}));
   $('friendsSyncStatus').textContent='Znajomi zsynchronizowani · tag [Friend] oznacza zaakceptowaną relację.';
  }catch(e){$('friendsSyncStatus').textContent='Zaloguj się do konta SakuraClient, aby wysyłać i odbierać zaproszenia.';}
}
if($('addFriendLocal'))$('addFriendLocal').addEventListener('click',async()=>{
  const name=prompt('Nick Minecraft osoby, do której wysłać zaproszenie:');if(!name)return;
  if(!cosAccount){alert('Najpierw zaloguj się do konta SakuraClient w zakładce Szafka.');return;}
  try{await window.gazik.apiAddFriend(name);await refreshFriendsRemote();alert('Wysłano zaproszenie. Druga osoba musi je zaakceptować.');}
  catch(e){alert('Nie udało się wysłać zaproszenia: '+e.message);}
});
async function refreshShop(){
 const box=$('shopCatalog');if(!box)return;
 try{
  const r=await window.gazik.apiShop();
  box.innerHTML=(r.items||[]).map(x=>`<article class="shop-item"><div class="shop-item-icon">${x.icon||'✦'}</div><b>${escapeHtml(x.name)}</b><small>${escapeHtml(x.rarity)} · ${x.price} monet</small><button class="btn primary" data-buy="${escapeHtml(x.id)}">Kup za ${x.price}</button></article>`).join('');
  box.querySelectorAll('[data-buy]').forEach(b=>b.addEventListener('click',async()=>{
   if(!cosAccount){alert('Najpierw zaloguj się do konta GazikClient w zakładce Szafka.');return;}
   b.disabled=true;try{await window.gazik.apiPurchase(b.dataset.buy);await refreshGazikAccount();await refreshShop();alert('Kosmetyk dodany do Twojej szafki.');}
   catch(e){alert('Zakup nieudany: '+e.message);b.disabled=false;}
  }));
 }catch(e){box.innerHTML=`<p class="hint">Nie można wczytać sklepu: ${escapeHtml(e.message)}. Uruchom backend GazikClient i ustaw jego adres.</p>`;}
}
if($('page-shop'))refreshShop();
refreshGazikAccount();


// GazikClient automatic update notifications.
if (window.gazik?.onUpdateStatus) {
  window.gazik.onUpdateStatus(status => {
    if (status.status === 'checking') addLog('Sprawdzam aktualizacje GazikClient...');
    else if (status.status === 'available') addLog(`Dostępna wersja ${status.version}; pobieranie w tle.`);
    else if (status.status === 'downloading') addLog(`Pobieranie aktualizacji: ${status.percent}%`);
    else if (status.status === 'downloaded') {
      addLog(`Aktualizacja ${status.version} gotowa. Zostanie zainstalowana po zamknięciu launchera.`);
      if (confirm(`GazikClient ${status.version} został pobrany. Uruchomić ponownie i zainstalować aktualizację teraz?`)) {
        window.gazik.installUpdate();
      }
    } else if (status.status === 'error') addLog(`Aktualizator: ${status.message}`);
  });
}


// Account Center: visible shortcuts to the existing authentication flows.
function syncAccountsCenter(){
 const current=$('accountsCurrentProfile');
 if(current)current.textContent=profile?profile.name+' · '+(profile.mode==='microsoft'?'Konto Microsoft':'Profil offline'):'Nie zalogowano do Minecrafta.';
 const apiStatus=$('accountsApiStatus');
 if(apiStatus)apiStatus.textContent=cosAccount?'Zalogowano jako '+cosAccount.username+' · '+cosAccount.minecraftName:'Brak aktywnej sesji konta GazikClient.';
 const logout=$('accountsLogout');if(logout)logout.hidden=!cosAccount;
}
if($('accountsMicrosoft'))$('accountsMicrosoft').addEventListener('click',()=>$('msLogin')?.click());
if($('accountsOffline'))$('accountsOffline').addEventListener('click',()=>{
 const name=$('accountsNickname').value.trim();$('nickname').value=name;$('offlineLogin')?.click();
});
if($('accountsRegister'))$('accountsRegister').addEventListener('click',()=>$('apiRegister')?.click());
if($('accountsLogin'))$('accountsLogin').addEventListener('click',()=>$('apiLogin')?.click());
if($('accountsLogout'))$('accountsLogout').addEventListener('click',()=>$('apiLogout')?.click());
const accountOriginalShowProfile=showProfile;
showProfile=function(p){accountOriginalShowProfile(p);syncAccountsCenter();};
const accountOriginalRefresh=refreshGazikAccount;
refreshGazikAccount=async function(){await accountOriginalRefresh();syncAccountsCenter();};
refreshGazikAccount();
syncAccountsCenter();
