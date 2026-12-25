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
function showPage(name){document.querySelectorAll('.page').forEach(p=>p.classList.toggle('active',p.id===`page-${name}`));document.querySelectorAll('.nav').forEach(b=>b.classList.toggle('active',b.dataset.page===name));if(name==='cosmetics')cosRender();if(name==='profiles')renderLaunchProfiles();if(name==='shop')refreshShop();if(name==='mods')refreshFiles('mods','modsList');if(name==='packs')refreshFiles('resourcepacks','packsList');if(name==='packs')refreshFiles('shaderpacks','shadersList');if(name==='versions')refreshVersions();if(name==='modrinth'){syncModrinthFilters();loadModrinthPopular();}}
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
$('addPack').addEventListener('click',async()=>{if(launcherPrefs?.warnCIT && !confirm('Niektóre paczki wymagają obsługi CIT (np. OptiFine lub odpowiedniego moda). Sprawdź wymagania paczki przed uruchomieniem gry. Kontynuować?'))return;await window.gazik.addContent('resourcepacks');refreshFiles('resourcepacks','packsList');});
$('addShader').addEventListener('click',async()=>{await window.gazik.addContent('shaderpacks');refreshFiles('shaderpacks','shadersList');});
async function refreshVersions(){const box=$('versionsList');try{const v=await window.gazik.listVersions();box.innerHTML=v.length?v.map(x=>`<div class="file-row"><div><b>${escapeHtml(x)}</b><small>Zainstalowana wersja</small></div><button class="btn mini" data-use="${escapeHtml(x)}">Użyj na ekranie Graj</button></div>`).join(''):'<p class="empty">Nie ma jeszcze zainstalowanych wersji. Uruchom grę, aby pobrać wybraną instalację.</p>';box.querySelectorAll('[data-use]').forEach(b=>b.addEventListener('click',()=>{const v=b.dataset.use;const match=v.match(/\d+\.\d+(?:\.\d+)?/);if(match)$('gameVersion').value=match[0];$('versionBadge').textContent=$('gameVersion').value;showPage('play');}));}catch(e){box.textContent=e.message;}}
$('refreshVersions').addEventListener('click',refreshVersions);
$('openFolder').addEventListener('click',async()=>{const p=await window.gazik.openGameFolder();$('gamePath').textContent=p;});
window.gazik.onLog(addLog);window.gazik.onProfile(p=>{showProfile(p);syncHomeIdentity();});
window.gazik.onLaunchState(s=>{$('launchText').textContent=s.text.toUpperCase();$('play').disabled=s.busy||!profile;});
window.gazik.onProgress(p=>{if(p&&p.task)addLog(`Postęp: ${p.task}`);});


function syncModrinthFilters(){
  $('mrGameVersion').textContent=$('mrVersion').value||'Wszystkie';
  const versionSelect=$('mrVersion');
  if(versionSelect && versionSelect.options.length===1){['1.21.4','1.21.3','1.21.1','1.20.1','1.19.2','1.18.2','1.16.5'].forEach(v=>versionSelect.add(new Option(v,v)));versionSelect.value='';}
  const category=$('mrCategory');
  if(category && category.dataset.type!==$('mrType').value){const currentType=$('mrType').value;const categories={mods:['Adventure','Cursed','Decoration','Economy','Equipment','Food','Game Mechanics','Library','Magic','Mobs','Optimization','Technology','Transportation','Utility','World Generation'],resourcepacks:['16x','32x','64x','128x','256x','Realistic','Simplified','Traditional','Vanilla-like'],shaders:['Fantasy','Realistic','Vanilla-like','Lightweight'],datapacks:['Adventure','Game Mechanics','World Generation','Utility']};category.innerHTML='<option value="">Wszystkie kategorie</option>';(categories[currentType]||[]).forEach(v=>category.add(new Option(v,v.toLowerCase().replaceAll(' ','-'))));category.dataset.type=currentType;}

  $('mrLoader').textContent=$('loader').selectedOptions[0]?.text||'Fabric';
}
$('gameVersion').addEventListener('change',syncModrinthFilters);
$('mrVersion').addEventListener('change',searchModrinth);
$('mrSort').addEventListener('change',searchModrinth);
$('mrCategory').addEventListener('change',searchModrinth);
$('loader').addEventListener('change',syncModrinthFilters);
document.querySelectorAll('[data-mr-type]').forEach(tab=>tab.addEventListener('click',()=>{document.querySelectorAll('[data-mr-type]').forEach(x=>x.classList.toggle('active',x===tab));$('mrType').value=tab.dataset.mrType;syncModrinthFilters();searchModrinth();}));
async function searchModrinth(){
  const button=$('mrSearch'), box=$('mrResults');
  button.disabled=true;button.textContent='Szukam...';box.innerHTML='<p class="empty">Łączenie z Modrinth...</p>';
  const type=$('mrType').value, query=$('mrQuery').value;
  const gameVersion=$('mrVersion').value, installVersion=gameVersion||$('gameVersion').value||'1.21.4', loader=$('loader').value;
  syncModrinthFilters();
  try{
    const hits=await window.gazik.modrinthSearch({type,query,gameVersion,loader,category:$('mrCategory').value,sort:$('mrSort').value});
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
        const result=await window.gazik.modrinthInstall({type,projectId,gameVersion:installVersion,loader});
        install.textContent='Pobrano ✓';addLog(`Modrinth: ${result.filename} zainstalowany w ${result.folder}.`);
      }catch(e){install.disabled=false;install.textContent='Pobierz';alert(`Nie udało się pobrać dodatku:\n${e.message}`);}
    }));
  }catch(e){box.innerHTML=`<p class="empty">Błąd połączenia z Modrinth: ${escapeHtml(e.message)}</p>`;}
  finally{button.disabled=false;button.textContent='Szukaj';}
}
$('mrSearch').addEventListener('click',searchModrinth);
async function loadModrinthPopular(){if($('mrResults').dataset.loaded==='1')return;$('mrResults').dataset.loaded='1';await searchModrinth();}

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


// SakuraClient wardrobe UI
const COS_ITEMS=[{id:'hat_santa',type:'hat',name:'Czapka Mikołaja',icon:'🎅',rarity:'LIMITED',color:'#c91f35'}];
const COS_LABELS={all:'Wszystkie kosmetyki',hat:'Nakrycia głowy'};
let cosCategory='all',cosQuery='',cosAccount=null,cosEquipped={};
try{const saved=JSON.parse(localStorage.getItem('gazikclient.cosmetics.loadout')||'{}');if(saved?.hat==='hat_santa')cosEquipped={hat:'hat_santa'};}catch{}
function syncLocalCosmeticsToGame(){if(window.gazik?.setLocalCosmetics)window.gazik.setLocalCosmetics(cosEquipped).catch(e=>addLog('Nie udało się zsynchronizować szafki: '+e.message));}
let wardrobeViewer=null;
function wardrobeSyncPreview(){
 const stage=$('wardrobePlayerSkin')?.parentElement;
 const source=$('playerSkin')?.src||'https://mc-heads.net/skin/Steve';
 const label=$('wardrobePreviewName');
 if(label)label.textContent=cosEquipped.hat?'Czapka Mikołaja':'Cały zestaw';
 if(!stage)return;
 let canvas=$('wardrobe3dCanvas');
 if(!canvas){canvas=document.createElement('canvas');canvas.id='wardrobe3dCanvas';canvas.style.cssText='width:100%;height:100%;display:block;cursor:grab;';stage.insertBefore(canvas,stage.firstChild);}
 const img=$('wardrobePlayerSkin');if(img)img.style.display='none';
 if(!window.skinview3d){stage.dataset.viewer='fallback';return;}
 try{
  if(!wardrobeViewer){wardrobeViewer=new skinview3d.SkinViewer({canvas,width:stage.clientWidth||300,height:stage.clientHeight||360,skin:source});wardrobeViewer.controls.enableRotate=true;wardrobeViewer.controls.enableZoom=true;wardrobeViewer.controls.enablePan=false;wardrobeViewer.autoResize=true;wardrobeViewer.animation= new skinview3d.IdleAnimation();}
  else wardrobeViewer.loadSkin(source);
  wardrobeViewer.renderPaused=false;
  let hat=$('wardrobeCosmeticHat');
  if(cosEquipped.hat){if(!hat){hat=document.createElement('div');hat.id='wardrobeCosmeticHat';hat.textContent='🎅';hat.style.cssText='position:absolute;z-index:4;top:8%;left:50%;transform:translateX(-50%);font-size:38px;pointer-events:none;filter:drop-shadow(0 3px 4px #000);';stage.appendChild(hat);}}
  else hat?.remove();
 }catch(e){addLog('Podgląd 3D: '+e.message);}
}

function cosRender(){
 const item=COS_ITEMS[0],equipped=cosEquipped.hat===item.id,show=cosCategory==='all'||cosCategory==='hat';
 $('cosCategoryTitle').textContent=COS_LABELS[cosCategory]||'Wszystkie kosmetyki';
 $('cosmeticCatalog').innerHTML=show&&(!cosQuery||'czapka mikołaja limited sakuraclient'.includes(cosQuery))?`<article class="cos-card ${equipped?'is-equipped':''}"><div class="cos-preview" style="--cos-color:#c91f35"><span>🎅</span><small class="cos-expiry">Wygasa za 8 dni</small>${equipped?'<b class="cos-check">✓ Założone</b>':''}</div><div class="cos-card-info"><strong>Czapka Mikołaja</strong><button class="btn ${equipped?'secondary':'primary'} cos-equip" data-cos-id="hat_santa">${equipped?'✕ Zdejmij':'✓ Załóż'}</button></div></article>`:'<p class="empty">Brak kosmetyków w tej kategorii.</p>';
 $('cosEquippedCount').textContent=equipped?'1':'0';$('cosEquippedSummary').textContent=equipped?'Czapka Mikołaja':'Brak kosmetyków';
 document.querySelectorAll('[data-cos-category]').forEach(b=>b.classList.toggle('active',b.dataset.cosCategory===cosCategory));
 document.querySelectorAll('.cos-equip').forEach(b=>b.addEventListener('click',async()=>{cosEquipped=equipped?{}:{hat:item.id};localStorage.setItem('gazikclient.cosmetics.loadout',JSON.stringify(cosEquipped));cosRender();wardrobeSyncPreview();try{await window.gazik.setLocalCosmetics(cosEquipped);if(cosAccount)await window.gazik.apiEquipment(cosEquipped);}catch(e){addLog('Błąd zapisu wyposażenia: '+e.message);}}));
}
document.querySelectorAll('[data-cos-category]').forEach(b=>b.addEventListener('click',()=>{cosCategory=b.dataset.cosCategory;cosRender();}));
const cosSearch=$('cosSearch');if(cosSearch)cosSearch.addEventListener('input',()=>{cosQuery=cosSearch.value.trim().toLowerCase();cosRender();});
$('cosClearAll').addEventListener('click',async()=>{cosEquipped={};localStorage.setItem('gazikclient.cosmetics.loadout','{}');cosRender();wardrobeSyncPreview();try{await window.gazik.setLocalCosmetics({});if(cosAccount)await window.gazik.apiEquipment({});}catch(e){addLog('Nie udało się zdjąć kosmetyków: '+e.message);}});
document.querySelectorAll('[data-wardrobe-tab]').forEach(b=>b.addEventListener('click',()=>{document.querySelectorAll('[data-wardrobe-tab]').forEach(x=>x.classList.toggle('active',x===b));document.querySelectorAll('.wardrobe-pane').forEach(x=>x.classList.toggle('active',x.id==='wardrobe-pane-'+b.dataset.wardrobeTab));}));
document.querySelectorAll('[data-preview-mode]').forEach(b=>b.addEventListener('click',()=>{document.querySelectorAll('[data-preview-mode]').forEach(x=>x.classList.toggle('active',x===b));}));
let wardrobeZoom=1,wardrobeRotation=0;
new ResizeObserver(()=>{if(wardrobeViewer){const s=$('wardrobePlayerSkin').parentElement;wardrobeViewer.setSize(s.clientWidth,s.clientHeight);}}).observe($('wardrobePlayerSkin').parentElement);
function updateWardrobeTransform(){if(wardrobeViewer){wardrobeViewer.zoom=wardrobeZoom;wardrobeViewer.controls.enableRotate=true;}else{const img=$('wardrobePlayerSkin');img.style.transform=`scale(${wardrobeZoom}) rotateY(${wardrobeRotation}deg)`;}}
$('wardrobeZoomIn').addEventListener('click',()=>{wardrobeZoom=Math.min(1.45,wardrobeZoom+.1);updateWardrobeTransform();});
$('wardrobeZoomOut').addEventListener('click',()=>{wardrobeZoom=Math.max(.65,wardrobeZoom-.1);updateWardrobeTransform();});
$('wardrobeRotateLeft').addEventListener('click',()=>{wardrobeRotation-=15;updateWardrobeTransform();});
$('wardrobeRotateRight').addEventListener('click',()=>{wardrobeRotation+=15;updateWardrobeTransform();});
$('wardrobeReset').addEventListener('click',()=>{wardrobeZoom=1;wardrobeRotation=0;updateWardrobeTransform();});
const EMOTES=[{name:'Dab',id:'DAB',key:'2',duration:'2.4 s',icon:'🕺'},{name:'Machanie',id:'MACHANIE',key:'',duration:'3.2 s',icon:'👋'},{name:'67',id:'67',key:'3',duration:'3.0 s',icon:'🙌'},{name:'Twerk',id:'TWERK',key:'',duration:'4.0 s',icon:'🍑'}];
function readEmoteKeys(){try{return JSON.parse(localStorage.getItem('sakura.emoteKeys')||'{}')}catch{return {}}}
function renderEmotes(){
 const keys=readEmoteKeys();
 $('emoteAssigned').innerHTML=Array.from({length:8},(_,i)=>{
  const key=String(i+1),emote=EMOTES.find(e=>(keys[e.id]||keys[e.name]||e.key)===key);
  return `<div class="emote-slot"><b>${key}</b><span>${emote?escapeHtml(emote.name):'Puste'}</span><button type="button" data-emote-clear="${key}" ${emote?'':'disabled'} aria-label="Wyczyść klawisz ${key}">×</button></div>`;
 }).join('');
 const query=($('emoteSearch')?.value||'').trim().toLocaleLowerCase('pl');
 $('emoteList').innerHTML=EMOTES.filter(e=>e.name.toLocaleLowerCase('pl').includes(query)).map(e=>{
  const selected=keys[e.id]||keys[e.name]||e.key||'';
  return `<article class="emote-card"><div class="emote-art"><span aria-hidden="true">${e.icon}</span><small>${e.duration}</small></div><b>${escapeHtml(e.name)}</b><label class="emote-key-label">Przypisz do klawisza<select data-emote-key="${e.id}"><option value="">Nieprzypisane</option>${Array.from({length:8},(_,i)=>{const k=String(i+1);return `<option value="${k}" ${selected===k?'selected':''}>${k}</option>`}).join('')}</select></label></article>`;
 }).join('')||'<p class="empty">Nie znaleziono emotek.</p>';
 $('emoteAssigned').querySelectorAll('[data-emote-clear]').forEach(btn=>btn.addEventListener('click',()=>{
  const map=readEmoteKeys();for(const name of Object.keys(map))if(String(map[name])===btn.dataset.emoteClear)delete map[name];
  localStorage.setItem('sakura.emoteKeys',JSON.stringify(map));renderEmotes();
 }));
 $('emoteList').querySelectorAll('[data-emote-key]').forEach(select=>select.addEventListener('change',()=>{
  const map=readEmoteKeys(),name=select.dataset.emoteKey,key=select.value;
  for(const other of Object.keys(map))if(key&&String(map[other])===key)delete map[other];
  if(key)map[name]=key;else delete map[name];
  localStorage.setItem('sakura.emoteKeys',JSON.stringify(map));renderEmotes();
 }));
}
if($('emoteSearch'))$('emoteSearch').addEventListener('input',renderEmotes);
function renderWardrobeSkins(){const current=profile?.name||'Steve';$('wardrobeSkinGrid').innerHTML=`<article class="skin-card active"><img src="https://mc-heads.net/avatar/${encodeURIComponent(current)}/96" alt=""><b>${escapeHtml(current)}</b><small>Aktywny skin konta</small><button class="btn secondary" disabled>✓ Aktywny</button></article><article class="skin-card"><img src="https://mc-heads.net/avatar/Steve/96" alt=""><b>Steve</b><small>Domyślny skin</small><button class="btn secondary" data-default-skin>Podgląd Steve</button></article>`;const btn=document.querySelector('[data-default-skin]');if(btn)btn.addEventListener('click',()=>{$('wardrobePlayerSkin').src='https://mc-heads.net/body/Steve/300';$('wardrobePreviewName').textContent='Steve';});}
$('wardrobeAddSkin').addEventListener('click',()=>$('wardrobeSkinFile').click());
$('wardrobeSkinFile').addEventListener('change',async()=>{const file=$('wardrobeSkinFile').files[0];if(!file)return;if(file.type!=='image/png'||file.size>36*1024){alert('Skin musi być PNG 64x64 lub 64x32 i mieć maksymalnie 36 KB.');return;}const image=new Image(),url=URL.createObjectURL(file);image.onload=async()=>{try{if(image.width!==64||(image.height!==64&&image.height!==32))throw new Error('Skin musi mieć dokładnie 64x64 lub 64x32 piksele.');$('wardrobePlayerSkin').src=url;if(!cosAccount)throw new Error('Zaloguj się na konto SakuraClient, aby przesłać skin i udostępnić go innym.');const dataUrl=await new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result);reader.onerror=()=>reject(new Error('Nie udało się odczytać pliku.'));reader.readAsDataURL(file);});const base64=String(dataUrl).split(',')[1];await window.gazik.apiUploadSkin(base64);addLog('Skin przesłany na konto SakuraClient. Inni gracze będą mogli go pobrać po wdrożeniu API.');alert('Skin zapisany na koncie.');}catch(e){alert('Nie udało się przesłać skina: '+e.message);addLog('Błąd przesyłania skina: '+e.message);}finally{URL.revokeObjectURL(url);}};image.onerror=()=>{URL.revokeObjectURL(url);alert('Nieprawidłowy plik PNG.');};image.src=url;});
function wardrobeRender(){cosRender();renderEmotes();renderWardrobeSkins();wardrobeSyncPreview();}
wardrobeRender();


// Profile cards: reliable local profile management with inline forms and delegated actions.
const PROFILE_STORE='gazikclient.launchProfiles.v1';
let editingLaunchProfileId=null;
let pendingDeleteProfileId=null;
function readLaunchProfiles(){
  try {
    const value=JSON.parse(localStorage.getItem(PROFILE_STORE)||'[]');
    return Array.isArray(value)?value.filter(p=>p&&typeof p==='object'&&p.id):[];
  } catch { return []; }
}
function saveLaunchProfiles(items){
  localStorage.setItem(PROFILE_STORE,JSON.stringify(items));
}
function profileFormMarkup(p=null){
  const value=p||{name:'',version:$('gameVersion')?.value||'1.21.4',ram:Number($('ram')?.value)||4,loader:$('loader')?.value||'fabric',javaPath:'',javaArgs:'',worldMode:'shared',resourceMode:'shared',serverMode:'shared'};
  const tab=window.profileEditorTab||'general';
  const tabs=[['general','☷','Ogólne'],['mods','⬡','Mody'],['worlds','◉','Światy'],['packs','▧','Texturpacki'],['servers','▤','Serwery'],['console','›_','Konsola']];
  const body=tab==='general'? `
    <div class="pe-section"><h3>Ustawienia profilu</h3>
      <label>Nazwa profilu<input name="name" maxlength="40" required value="${escapeHtml(value.name)}" placeholder="Np. Survival"></label>
      <label>Wersja Minecrafta<input name="version" required pattern="[0-9]{1,2}[.][0-9]{1,2}([.][0-9]{1,2})?" value="${escapeHtml(value.version)}" placeholder="1.21.4"></label>
      <div class="pe-two"><label>Mod loader<select name="loader">${['fabric','forge','neoforge','vanilla'].map(n=>`<option value="${n}" ${value.loader===n?'selected':''}>${n.toUpperCase()}</option>`).join('')}</select></label>
      <label>Pamięć RAM<select name="ram">${[2,3,4,5,6,7,8,10,12,16].map(n=>`<option value="${n}" ${Number(value.ram)===n?'selected':''}>${n} GB</option>`).join('')}</select></label></div>
      <label>Argumenty Java<textarea name="javaArgs" rows="4" placeholder="Jeden argument w wierszu">${escapeHtml(value.javaArgs||'')}</textarea><small class="hint">Opcjonalne argumenty uruchomieniowe dla tego profilu.</small></label>
      <label>Ścieżka do Java / java.exe<input name="javaPath" value="${escapeHtml(value.javaPath||'')}" placeholder="Wybór automatyczny"></label>
    </div>
    <div class="pe-section"><h3>Światy, texturpacki i serwery</h3>
      ${[['worldMode','Zapisy światów'],['resourceMode','Paczki zasobów'],['serverMode','Lista serwerów']].map(([n,l])=>`<div class="pe-sharing"><b>${l}</b><div class="pe-segment"><label><input type="radio" name="${n}" value="shared" ${(value[n]||'shared')==='shared'?'checked':''}> Wspólne dla wszystkich</label><label><input type="radio" name="${n}" value="profile" ${value[n]==='profile'?'checked':''}> Osobne dla tego profilu</label></div></div>`).join('')}
    </div>
    <div class="pe-section"><h3>Java</h3><p>Minecraft ${escapeHtml(value.version)} · ${value.version.startsWith('1.21')?'wymaga Java 21 lub nowszej.':'launcher dobierze zgodną wersję Java.'}</p><button class="btn secondary" type="button" data-profile-detect-java>⟳ Wykryj Javę</button><small class="hint">Puste pole ścieżki włącza automatyczny wybór.</small></div>`
  : tab==='mods'?'<div class="pe-section"><h3>Mody tego profilu</h3><p>Mody dodane do profilu będą widoczne po włączeniu osobnego katalogu profilu. Obecna instalacja przechowuje listę modów we wspólnym folderze gry.</p><button class="btn secondary" type="button" data-open-mods>Otwórz zarządzanie modami</button></div>'
  : tab==='worlds'?'<div class="pe-section"><h3>Światy</h3><p>Wybierz w zakładce Ogólne, czy zapisy mają być wspólne, czy osobne dla tego profilu. Oddzielny katalog światów wymaga jeszcze migracji danych.</p></div>'
  : tab==='packs'?'<div class="pe-section"><h3>Texturpacki</h3><p>Ustaw tryb wspólny lub osobny w zakładce Ogólne. Aktualna lista paczek jest zarządzana w sekcji Texturpacki launchera.</p><button class="btn secondary" type="button" data-open-packs>Otwórz texturpacki</button></div>'
  : tab==='servers'?'<div class="pe-section"><h3>Serwery</h3><p>Lista serwerów jest obecnie wspólna dla instalacji. Wybierz tryb osobny w ustawieniach profilu, aby zaznaczyć docelowy sposób organizacji.</p><button class="btn secondary" type="button" data-open-servers>Otwórz serwery</button></div>'
  : '<div class="pe-section"><h3>Konsola profilu</h3><p>Logi ostatniego uruchomienia gry są dostępne w zakładce Konsola po uruchomieniu profilu.</p><button class="btn secondary" type="button" data-open-console>Otwórz konsolę</button></div>';
  return `<div class="profile-editor-shell">
    <div class="pe-top"><button class="btn secondary" type="button" data-profile-back>←</button><div class="pe-profile-chip"><span>🌸</span><div><b>${escapeHtml(value.name||'Nowy profil')}</b><small>${escapeHtml(value.loader||'fabric')} ${escapeHtml(value.version||'1.21.4')}</small></div></div><button class="btn primary" type="button" data-profile-play-editor="${escapeHtml(p?.id||'')}">▶ GRAJ</button></div>
    <nav class="pe-tabs">${tabs.map(([id,ico,label])=>`<button type="button" data-profile-tab="${id}" class="${tab===id?'active':''}">${ico} ${label}</button>`).join('')}</nav>
    <div class="pe-layout"><form class="launch-profile-card pe-main" id="launchProfileForm" data-edit-id="${escapeHtml(p?.id||'')}">
      <input type="hidden" name="editorTab" value="${tab}">
      ${body}
      <div class="profile-card-actions"><button class="btn primary" type="submit">Zapisz profil</button><button class="btn secondary" type="button" data-profile-back>Anuluj</button></div><p class="hint" id="profileFormError" role="alert"></p>
    </form><aside class="pe-aside"><div class="pe-info"><small>SAKURACLIENT</small><b>${escapeHtml(value.version||'1.21.4')}</b><span>Wersja Minecrafta</span><hr><b>${Number(value.ram)||4} GB</b><span>Pamięć RAM</span><hr><b>${escapeHtml((value.loader||'fabric').toUpperCase())}</b><span>Mod loader</span><hr><b>${p?.lastPlayed?new Date(p.lastPlayed).toLocaleString('pl-PL'):'Jeszcze nie uruchomiono'}</b><span>Ostatnie uruchomienie</span></div><button class="btn secondary" type="button" data-profile-back>← Wróć do profili</button></aside></div>
  </div>`;
}
function renderLaunchProfiles(){
  const box=$('profileCards'); if(!box)return;
  const profiles=readLaunchProfiles();
  const q=($('profileSearch')?.value||'').trim().toLowerCase();
  const visible=profiles.filter(p=>(String(p.name||'')+' '+String(p.version||'')+' '+String(p.loader||'')).toLowerCase().includes(q));
  const cards=visible.map(p=>`<article class="launch-profile-card">
    <div class="launch-profile-head"><div class="profile-fire">♨</div><div><h3>${escapeHtml(p.name||'Profil')}</h3><small>${escapeHtml(p.version||'1.21.4')} · ${escapeHtml(p.loader||'fabric')}</small></div><span class="profile-state">${p.lastPlayed?'Ostatnio uruchomiono':'Nowy profil'}</span></div>
    <div class="profile-stat"><span>RAM</span><b>${Number(p.ram)||4} GB</b></div>
    <div class="profile-stat"><span>Mod loader</span><b>${escapeHtml(p.loader||'fabric')}</b></div>
    <div class="profile-card-actions"><button class="btn primary" type="button" data-profile-play="${escapeHtml(p.id)}">▶ GRAJ</button><button class="btn secondary" type="button" data-profile-edit="${escapeHtml(p.id)}">⚙ Edytuj</button><button class="btn mini danger" type="button" data-profile-delete="${escapeHtml(p.id)}">Usuń</button></div>
    ${pendingDeleteProfileId===p.id?`<div class="profile-delete-confirm"><span>Usunąć profil „${escapeHtml(p.name)}”?</span><button class="btn mini danger" type="button" data-profile-confirm-delete="${escapeHtml(p.id)}">Tak, usuń</button><button class="btn mini secondary" type="button" data-profile-cancel-delete>Anuluj</button></div>`:''}
  </article>`).join('');
  const form=editingLaunchProfileId!==null?profileFormMarkup(editingLaunchProfileId?profiles.find(p=>p.id===editingLaunchProfileId)||null:null):'';
  box.innerHTML=form+cards+(!cards&&!form?'<div class="empty profile-empty">Nie ma jeszcze profili. Kliknij „Nowy profil”.</div>':'');
}
function openLaunchProfileForm(id=null){
  window.profileEditorTab='general';
  editingLaunchProfileId=id===null?'':id;
  pendingDeleteProfileId=null;
  renderLaunchProfiles();
  const form=$('launchProfileForm');
  form?.scrollIntoView({behavior:'smooth',block:'nearest'});
  form?.querySelector('[name="name"]')?.focus();
}
function handleLaunchProfileSubmit(form){
  const data=new FormData(form);
  const name=String(data.get('name')||'').trim();
  const version=String(data.get('version')||'').trim();
  const ram=Number(data.get('ram'));
  const loader=String(data.get('loader')||'fabric');
  const javaPath=String(data.get('javaPath')||'').trim();
  const javaArgs=String(data.get('javaArgs')||'');
  const worldMode=String(data.get('worldMode')||'shared'),resourceMode=String(data.get('resourceMode')||'shared'),serverMode=String(data.get('serverMode')||'shared');
  const error=$('profileFormError');
  if(!name||name.length>40){if(error)error.textContent='Podaj nazwę profilu (1–40 znaków).';return;}
  if(!/^[0-9]{1,2}[.][0-9]{1,2}(?:[.][0-9]{1,2})?$/.test(version)){if(error)error.textContent='Podaj poprawną wersję, np. 1.21.4.';return;}
  if(!Number.isFinite(ram)||ram<2||ram>16){if(error)error.textContent='Pamięć RAM musi wynosić od 2 do 16 GB.';return;}
  if(!['fabric','forge','neoforge','vanilla'].includes(loader)){if(error)error.textContent='Wybierz prawidłowy mod loader.';return;}
  const profiles=readLaunchProfiles();
  if(editingLaunchProfileId){
    const index=profiles.findIndex(p=>p.id===editingLaunchProfileId);
    if(index<0){if(error)error.textContent='Nie znaleziono edytowanego profilu.';return;}
    profiles[index]={...profiles[index],name,version,ram,loader,javaPath,javaArgs,worldMode,resourceMode,serverMode};
  }else{
    profiles.push({id:'p_'+Date.now().toString(36)+'_'+Math.random().toString(36).slice(2,7),name,version,ram,loader,javaPath,javaArgs,worldMode,resourceMode,serverMode,lastPlayed:0});
  }
  saveLaunchProfiles(profiles);
  editingLaunchProfileId=null;
  pendingDeleteProfileId=null;
  renderLaunchProfiles();
}
function onProfileCardsClick(event){
  const button=event.target.closest('button');
  if(!button)return;
  if(button.hasAttribute('data-profile-back')||button.hasAttribute('data-profile-cancel')){editingLaunchProfileId=null;renderLaunchProfiles();return;}
  if(button.hasAttribute('data-profile-tab')){window.profileEditorTab=button.dataset.profileTab;renderLaunchProfiles();return;}
  if(button.hasAttribute('data-open-mods')){showPage('mods');return;}
  if(button.hasAttribute('data-open-packs')){showPage('packs');return;}
  if(button.hasAttribute('data-open-servers')){showPage('servers');return;}
  if(button.hasAttribute('data-open-console')){showPage('console');return;}
  if(button.hasAttribute('data-profile-detect-java')){alert('Automatyczne wykrywanie Java jest dostępne w Ustawieniach launchera.');return;}
  if(button.hasAttribute('data-profile-play-editor')){const id=button.dataset.profilePlayEditor;const p=readLaunchProfiles().find(x=>x.id===id);if(p){editingLaunchProfileId=null;renderLaunchProfiles();const playButton=document.querySelector('[data-profile-play="'+CSS.escape(id)+'"]');if(playButton)playButton.click();}return;}
  if(button.hasAttribute('data-profile-cancel-delete')){pendingDeleteProfileId=null;renderLaunchProfiles();return;}
  if(button.hasAttribute('data-profile-edit')){openLaunchProfileForm(button.dataset.profileEdit);return;}
  if(button.hasAttribute('data-profile-delete')){pendingDeleteProfileId=button.dataset.profileDelete;renderLaunchProfiles();return;}
  if(button.hasAttribute('data-profile-confirm-delete')){
    const id=button.dataset.profileConfirmDelete;
    saveLaunchProfiles(readLaunchProfiles().filter(p=>p.id!==id));
    pendingDeleteProfileId=null;
    renderLaunchProfiles();
    return;
  }
  if(button.hasAttribute('data-profile-play')){
    const p=readLaunchProfiles().find(x=>x.id===button.dataset.profilePlay);
    if(!p)return;
    $('gameVersion').value=p.version;
    $('loader').value=p.loader;
    $('ram').value=String(p.ram);
    $('ramValue').textContent=p.ram+' GB';
    $('versionBadge').textContent=p.version;
    $('loaderBadge').textContent=p.loader.toUpperCase()+' LOADER';
    $('homeRam').textContent=p.ram+' GB';
    showPage('play');
    if(!profile){alert('Najpierw zaloguj się na konto Microsoft lub ustaw nick offline.');return;}
    window.gazik.launchGame({ram:Number(p.ram),version:p.version,loader:p.loader})
      .then(()=>{p.lastPlayed=Date.now();saveLaunchProfiles(readLaunchProfiles().map(x=>x.id===p.id?p:x));})
      .catch(e=>alert('Nie udało się uruchomić profilu: '+e.message));
  }
}
function initLaunchProfiles(){
  const box=$('profileCards');
  if(!box||box.dataset.profileActionsReady==='1')return;
  box.dataset.profileActionsReady='1';
  box.addEventListener('click',onProfileCardsClick);
  box.addEventListener('submit',event=>{
    if(event.target?.id!=='launchProfileForm')return;
    event.preventDefault();
    handleLaunchProfileSubmit(event.target);
  });
  $('newProfile')?.addEventListener('click',()=>openLaunchProfileForm());
  $('refreshProfileCards')?.addEventListener('click',renderLaunchProfiles);
  $('profileSearch')?.addEventListener('input',renderLaunchProfiles);
  renderLaunchProfiles();
}
initLaunchProfiles();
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
  cosAccount=null;title.textContent='KONTO GAZIKCLIENT';status.textContent='Tryb lokalny aktywny — czapka działa bez logowania.';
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


// SakuraClient update panel: status and progress are visible in the right sidebar.
function renderUpdateStatus(status) {
  const state=$('updateState'), version=$('updateVersion'), detail=$('updateDetail');
  const progress=$('updateProgress'), install=$('installUpdate');
  if(!state)return;
  install.hidden=true;
  if(status.status==='checking'){state.textContent='Sprawdzanie aktualizacji…';detail.textContent='Łączenie z serwerem wydań SakuraClient.';}
  else if(status.status==='available'){state.textContent='Dostępna aktualizacja';version.textContent='Wersja '+(status.version||'');detail.textContent='Pobieranie rozpocznie się automatycznie.';}
  else if(status.status==='downloading'){state.textContent='Pobieranie aktualizacji · '+(status.percent||0)+'%';detail.textContent='Nie zamykaj launchera podczas pobierania.';progress.style.width=(status.percent||0)+'%';}
  else if(status.status==='downloaded'){state.textContent='Aktualizacja gotowa do instalacji';version.textContent='Wersja '+(status.version||'');detail.textContent='Aktualizacja zastąpi obecną instalację SakuraClient. Kliknij, aby zamknąć launcher i dokończyć instalację — bez osobnego Setup.exe.';progress.style.width='100%';install.hidden=false;}
  else if(status.status==='not-available'){state.textContent='Masz najnowszą wersję';version.textContent='SakuraClient '+(status.version||'');detail.textContent='Nie znaleziono nowszej wersji.';progress.style.width='0%';}
  else if(status.status==='error'){state.textContent='Nie udało się sprawdzić aktualizacji';detail.textContent=status.message||'Spróbuj ponownie później.';}
  else if(status.status==='manual'){state.textContent='Aktualizacje dostępne tylko w instalacji';detail.textContent='Zainstaluj wersję pobraną z oficjalnego instalatora.';}
}
if (window.gazik?.onUpdateStatus) window.gazik.onUpdateStatus(status=>{
  renderUpdateStatus(status);
  if(status.status==='checking')addLog('Sprawdzam aktualizacje SakuraClient...');
  else if(status.status==='available')addLog('Dostępna aktualizacja '+status.version+'; pobieranie w tle.');
  else if(status.status==='downloading')addLog('Pobieranie aktualizacji: '+status.percent+'%');
  else if(status.status==='downloaded')addLog('Aktualizacja '+status.version+' pobrana. Zostanie zastosowana w tej instalacji po zamknięciu launchera.');
  else if(status.status==='error')addLog('Aktualizator: '+status.message);
});
if($('checkUpdates'))$('checkUpdates').addEventListener('click',async()=>{
  renderUpdateStatus({status:'checking'});
  try{const result=await window.gazik.checkForUpdates();if(result?.skipped)renderUpdateStatus({status:'manual'});}
  catch(e){renderUpdateStatus({status:'error',message:e.message});}
});
if($('installUpdate'))$('installUpdate').addEventListener('click',()=>window.gazik.installUpdate());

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


/* Launcher preferences */
let launcherPrefs = null;
function applyLauncherPrefs(p) {
  document.body.classList.toggle('theme-light-brown', p.theme === 'light');
  const skin=$('playerSkin'), name=$('playerName');
  if(skin) skin.hidden = !p.homeCosmetics;
  if(name) name.hidden = !p.homeCosmetics;
  document.documentElement.lang=p.language==='en'?'en':'pl';
}
async function loadLauncherPrefs() {
  try {
    launcherPrefs=await window.gazik.getSettings();
    $('prefLanguage').value=launcherPrefs.language;
    document.querySelectorAll('input[name="prefTheme"]').forEach(x=>x.checked=x.value===launcherPrefs.theme);
    $('prefHomeCosmetics').checked=!!launcherPrefs.homeCosmetics;
    $('prefHideLauncher').checked=!!launcherPrefs.hideLauncherDuringGame;
    $('prefCleanup').value=String(launcherPrefs.cleanupDays);
    $('prefCIT').checked=!!launcherPrefs.warnCIT;
    $('prefFullscreen').checked=!!launcherPrefs.fullscreen;
    $('prefWidth').value=launcherPrefs.windowWidth;
    $('prefHeight').value=launcherPrefs.windowHeight;
    $('prefSaves').value=launcherPrefs.sharedSaves||'';
    $('prefPacks').value=launcherPrefs.sharedResourcepacks||'';
    $('prefServers').value=launcherPrefs.sharedServers||'';
    $('prefDiscord').checked=!!launcherPrefs.discordPresence;
    $('prefDiscordServer').checked=!!launcherPrefs.discordShowServer;
    $('prefDiscordFps').checked=!!launcherPrefs.discordShowFps;
    applyLauncherPrefs(launcherPrefs);
  } catch(e) { addLog('Nie udało się wczytać ustawień: '+e.message); }
}
async function saveLauncherPrefs() {
  const theme=document.querySelector('input[name="prefTheme"]:checked')?.value||'dark';
  const next={
    ...launcherPrefs,
    language:$('prefLanguage').value, theme,
    homeCosmetics:$('prefHomeCosmetics').checked,
    hideLauncherDuringGame:$('prefHideLauncher').checked,
    cleanupDays:Number($('prefCleanup').value),
    warnCIT:$('prefCIT').checked,
    fullscreen:$('prefFullscreen').checked,
    windowWidth:Number($('prefWidth').value)||1280,
    windowHeight:Number($('prefHeight').value)||720,
    sharedSaves:$('prefSaves').value,
    sharedResourcepacks:$('prefPacks').value,
    sharedServers:$('prefServers').value,
    discordPresence:$('prefDiscord').checked,
    discordShowServer:$('prefDiscordServer').checked,
    discordShowFps:$('prefDiscordFps').checked
  };
  try {
    launcherPrefs=await window.gazik.saveSettings(next);
    applyLauncherPrefs(launcherPrefs);
    await window.gazik.setDiscordPresenceContext({playing:false,playerName:profile?.name||null});
    $('settingsSaved').textContent='Ustawienia zapisane.';
  } catch(e) { $('settingsSaved').textContent='Błąd zapisu: '+e.message; }
}
if($('savePreferences')) $('savePreferences').addEventListener('click',saveLauncherPrefs);
if($('prefLanguage')) {
  ['prefLanguage','prefHomeCosmetics','prefHideLauncher','prefCleanup','prefCIT','prefFullscreen','prefWidth','prefHeight','prefDiscord','prefDiscordServer','prefDiscordFps'].forEach(id=>$(id).addEventListener('change',()=>{applyLauncherPrefs({...launcherPrefs,language:$('prefLanguage').value,homeCosmetics:$('prefHomeCosmetics').checked});}));
  document.querySelectorAll('input[name="prefTheme"]').forEach(x=>x.addEventListener('change',()=>applyLauncherPrefs({...launcherPrefs,theme:x.value})));
  document.querySelectorAll('[data-pick]').forEach(button=>button.addEventListener('click',async()=>{
    const id=button.dataset.pick;
    try { const selected=await window.gazik.pickSettingsFolder($(id).value); if(selected)$(id).value=selected; }
    catch(e){alert('Nie udało się wybrać folderu: '+e.message);}
  }));
  loadLauncherPrefs();
}

// Keep Discord Rich Presence informed about the signed-in profile and launcher state.
if(window.gazik?.setDiscordPresenceContext){
  window.gazik.setDiscordPresenceContext({playing:false,playerName:profile?.name||null}).catch(()=>{});
}


/* Discord connection status — visible in Settings, no log hunting required. */
function showDiscordStatus(status) {
  const el=$('discordConnectionStatus');
  if(!el)return;
  const value=status||{state:'error',message:'Brak odpowiedzi z launchera.'};
  el.textContent=value.message||'Nieznany stan Discord.';
  el.dataset.state=value.state||'unknown';
}
if(window.gazik?.onDiscordStatus) window.gazik.onDiscordStatus(showDiscordStatus);
if($('discordRetry')) $('discordRetry').addEventListener('click',async()=>{
  $('discordRetry').disabled=true;
  showDiscordStatus({state:'connecting',message:'Ponawiam połączenie z Discordem…'});
  try { showDiscordStatus(await window.gazik.retryDiscord()); }
  catch(e) { showDiscordStatus({state:'error',message:'Błąd: '+e.message}); }
  finally { $('discordRetry').disabled=false; }
});
if(window.gazik?.getDiscordStatus) window.gazik.getDiscordStatus().then(showDiscordStatus).catch(e=>showDiscordStatus({state:'error',message:e.message}));


// SakuraClient in-app updater controls
const updateStateEl = $('updateState');
const updateVersionEl = $('updateVersion');
const updateDetailEl = $('updateDetail');
const updateProgressEl = $('updateProgress');
const installUpdateBtn = $('installUpdate');
const checkUpdatesBtn = $('checkUpdates');
function renderAppUpdate(s) {
  if (!s) return;
  if (s.status === 'checking') {
    updateStateEl.textContent = 'Sprawdzam dostępność aktualizacji…';
    updateDetailEl.textContent = 'Łączenie z serwerem wydań SakuraClient.';
  } else if (s.status === 'available') {
    updateStateEl.textContent = 'Znaleziono aktualizację!';
    updateVersionEl.textContent = 'Wersja ' + (s.version || '—');
    updateDetailEl.textContent = 'Pobieranie aktualizacji w tle…';
  } else if (s.status === 'downloading') {
    updateStateEl.textContent = 'Pobieranie aktualizacji…';
    updateProgressEl.style.width = Math.max(0, Math.min(100, Number(s.percent)||0)) + '%';
    updateDetailEl.textContent = Math.round(Number(s.percent)||0) + '% pobrano';
  } else if (s.status === 'downloaded') {
    updateStateEl.textContent = 'Aktualizacja gotowa do instalacji';
    updateVersionEl.textContent = 'Wersja ' + (s.version || '—');
    updateProgressEl.style.width = '100%';
    updateDetailEl.textContent = 'Uruchom ponownie launcher, aby zastosować aktualizację.';
    installUpdateBtn.hidden = false;
  } else if (s.status === 'not-available') {
    updateStateEl.textContent = 'Masz najnowszą wersję';
    updateDetailEl.textContent = 'Brak dostępnych aktualizacji.';
  } else if (s.status === 'error') {
    updateStateEl.textContent = 'Nie udało się sprawdzić aktualizacji';
    updateDetailEl.textContent = s.message || 'Spróbuj ponownie później.';
  }
}
if (window.gazik?.onUpdateStatus) window.gazik.onUpdateStatus(renderAppUpdate);
if (checkUpdatesBtn) checkUpdatesBtn.addEventListener('click', async () => {
  checkUpdatesBtn.disabled = true;
  renderAppUpdate({status:'checking'});
  try { await window.gazik.checkForUpdates(); }
  catch (e) { renderAppUpdate({status:'error', message:e.message}); }
  finally { checkUpdatesBtn.disabled = false; }
});
if (installUpdateBtn) installUpdateBtn.addEventListener('click', async () => {
  installUpdateBtn.disabled = true;
  try { await window.gazik.installUpdate(); }
  catch (e) { installUpdateBtn.disabled = false; renderAppUpdate({status:'error',message:e.message}); }
});
