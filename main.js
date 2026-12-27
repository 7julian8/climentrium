const {app,BrowserWindow,ipcMain,shell,dialog}=require('electron'),os=require('os'),net=require('net'),http=require('http'),fs=require('fs'),path=require('path'),{spawn}=require('child_process')
let win,root;const run={},live={}
const UA={'User-Agent':'Climentrium/0.3.0'}
const get=async u=>{const r=await fetch(u,{headers:UA});if(!r.ok)throw Error(`Download failed (${r.status}): ${u}`);return r}
const json=async u=>(await get(u)).json()
const save=async(u,f)=>fs.promises.writeFile(f,Buffer.from(await(await get(u)).arrayBuffer()))
function safe(name,rel=''){const base=path.resolve(root,path.basename(name)),p=path.resolve(base,rel);if(p!==base&&!p.startsWith(base+path.sep))throw Error('Path is outside the server folder');return p}
const meta=n=>JSON.parse(fs.readFileSync(safe(n,'astra.json')))
const F='https://meta.fabricmc.net/v2/versions',P='https://fill.papermc.io/v3/projects/paper',U='https://api.purpurmc.org/v2/purpur',V='https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'
const api={},on=(n,f)=>{api[n]=f;ipcMain.handle(n,(_,...a)=>f(...a))}
const names=()=>fs.readdirSync(root).filter(n=>fs.existsSync(path.join(root,n,'astra.json')))
const portOf=n=>+(props(n).find(l=>l.startsWith('server-port='))||'').split('=')[1]||25565
const free=p=>new Promise(r=>{const x=net.createServer();x.once('error',()=>r(false));x.listen(p,()=>x.close(()=>r(true)))})
const freePort=async self=>{const used=names().filter(n=>n!==self).map(portOf);let p=25565;while(used.includes(p)||!await free(p))p++;return p}
const setProp=(n,k,v)=>fs.writeFileSync(safe(n,'server.properties'),[...props(n).filter(l=>l&&!l.startsWith(k+'=')),k+'='+v].join('\n'))
const lan=()=>Object.values(os.networkInterfaces()).flat().filter(i=>i.family==='IPv4'&&!i.internal).map(i=>i.address).sort((a,b)=>b.startsWith('192.168.')-a.startsWith('192.168.'))[0]||'127.0.0.1'
on('system',()=>{const d=fs.statfsSync(root);return{ram:Math.round(os.totalmem()/2**30),disk:Math.floor(d.bavail*d.bsize/1e9),ip:lan()}})
let picked
on('pick',async()=>{const r=await dialog.showOpenDialog(win,{filters:[{name:'Server jar',extensions:['jar']}],properties:['openFile']});win.webContents.focus();if(r.canceled)return
 picked=r.filePaths[0];const b=fs.readFileSync(picked),has=x=>b.includes(x)
 const kind=has('com/velocitypowered')?'Velocity proxy':has('net/md_5/bungee')?'BungeeCord proxy':has('net/fabricmc')?'Fabric':has('neoforged')||has('minecraftforge/server')?'Forge or NeoForge':has('io/papermc')||has('paperclip')||has('org/bukkit')?'Bukkit-based (Paper, Spigot or similar)':has('net/minecraft')?'Vanilla':'Unknown'
 return{file:path.basename(picked),kind,playit:kind.startsWith('Bukkit')}})
const supports=m=>m.type==='paper'||m.type==='purpur'||!!m.playitOk
on('versions',async t=>{
 if(t==='paper')return Object.values((await json(P)).versions).flat().filter(v=>!v.includes('-'))
 if(t==='purpur')return (await json(U)).versions.reverse()
 if(t==='fabric')return (await json(F+'/game')).filter(v=>v.stable).map(v=>v.version)
 return (await json(V)).versions.filter(v=>v.type==='release').map(v=>v.id)})
on('list',()=>fs.readdirSync(root).filter(n=>fs.existsSync(path.join(root,n,'astra.json'))).map(n=>({name:n,...meta(n),running:!!run[n],players:run[n]?[...live[n].players]:[],since:run[n]&&live[n].since,size:size(path.join(root,n)),port:portOf(n),canPlayit:supports(meta(n))})))
on('create',async({name,type,version,ram,eula,disk,group,kind,playitOk})=>{
 if(!/^[\w-]{1,32}$/.test(name))throw Error('Use letters, numbers, - or _ for the name')
 if(!eula)throw Error('Accept the Minecraft EULA first')
 const d=safe(name);if(fs.existsSync(d))throw Error('A server with that name exists')
 let url
 if(type==='custom'){if(!picked)throw Error('Choose a server jar first')}
 else if(type==='paper'){const b=await json(`${P}/versions/${version}/builds`);url=(b.find(x=>x.channel==='STABLE')||b[0]).downloads['server:default'].url}
 else if(type==='purpur')url=`${U}/${version}/latest/download`
 else if(type==='fabric'){const l=(await json(F+'/loader'))[0].version,i=(await json(F+'/installer'))[0].version;url=`${F}/loader/${version}/${l}/${i}/server/jar`}
 else{const v=(await json(V)).versions.find(x=>x.id===version);url=(await json(v.url)).downloads.server.url}
 fs.mkdirSync(d,{recursive:true})
 try{await(type==='custom'?fs.promises.copyFile(picked,path.join(d,'server.jar')):save(url,path.join(d,'server.jar')))}catch(e){fs.rmSync(d,{recursive:true,force:true});throw e}
 fs.writeFileSync(path.join(d,'eula.txt'),'eula=true\n')
 fs.writeFileSync(path.join(d,'astra.json'),JSON.stringify({type,version,ram:Math.max(1,+ram||2),disk:+disk||10,group:group||'',kind,playitOk}));setProp(name,'server-port',await freePort(name))})
const log=(n,t)=>win&&!win.isDestroyed()&&win.webContents.send('log',n,t)
const hints=[[/UnsupportedClassVersionError/,'Your Java is too old for this version. Install a newer Java (26.x needs Java 25).'],[/Address already in use|FAILED TO BIND/i,'Port is taken. Stop the other server or change server-port in server.properties.'],[/OutOfMemoryError/,'Out of memory. Create the server with more RAM or remove heavy plugins.']]
const starting=new Set()
on('start',async n=>{if(run[n]||starting.has(n))return;starting.add(n)
 try{let port=portOf(n);const busy=Object.keys(run).some(o=>portOf(o)===port)||!await free(port)
 if(busy){port=await freePort(n);setProp(n,'server-port',port);log(n,`[Climentrium] Port was in use, now using ${port}\n`)}
 else setProp(n,'server-port',port)
 const p=run[n]=spawn('java',[`-Xmx${meta(n).ram}G`,`-DgeyserUdpPort=${19132+Math.max(0,port-25565)}`,'-jar','server.jar','nogui'],{cwd:safe(n),windowsHide:true})
 const s=live[n]={since:Date.now(),players:new Set()};let found=false
 const count=setInterval(()=>p.stdin.writable&&p.stdin.write('list\n'),60000)
 p.on('close',()=>clearInterval(count))
 const poll=meta(n).playit&&setInterval(()=>!found&&p.stdin.writable&&p.stdin.write('playit tunnel get-address\n'),20000)
 p.on('close',()=>clearInterval(poll))
 const out=b=>{const t=b.toString().replace(/\x1b\[[0-9;]*m|§./g,'');log(n,t)
  for(const m of t.matchAll(/INFO\]: (\w{3,16}) (joined|left) the game/g))s.players[m[2]==='joined'?'add':'delete'](m[1])
  const c=t.match(/There are \d+ of a max(?: of)? \d+ players online:(.*)/);if(c)s.players=new Set(c[1].split(',').map(x=>x.trim()).filter(Boolean))
  const a=t.match(/playit\.gg:\s+([a-z0-9-]+(?:\.[a-z0-9-]+)+(?::\d+)?)/i);if(a){found=true;patch(n,{address:a[1]})}
for(const[r,h]of hints)if(r.test(t))log(n,`\n[Climentrium] ${h}\n`)}
 p.stdout.on('data',out);p.stderr.on('data',out)
 p.on('error',()=>{delete run[n];log(n,'[Climentrium] Java was not found. Install it from adoptium.net, then restart AstraLauncher.\n')})
 p.on('exit',c=>{delete run[n];if(meta(n).autoBackup)try{backup(n)}catch{}
  log(n,`[Climentrium] Server stopped (code ${c})\n`)})
 }finally{starting.delete(n)}})
on('cmd',(n,c)=>{if(!run[n])throw Error('Start the server first');run[n].stdin.write(c.replace(/[\r\n]/g,' ')+'\n')})
on('files',(n,rel)=>fs.readdirSync(safe(n,rel),{withFileTypes:true}).map(e=>({name:e.name,dir:e.isDirectory()})))
on('read',(n,rel)=>{const f=safe(n,rel);if(fs.statSync(f).size>5e5||fs.readFileSync(f).includes(0))throw Error('Only small text files can be edited');return fs.readFileSync(f,'utf8')})
on('write',(n,rel,t)=>fs.writeFileSync(safe(n,rel),t))
on('remove',(n,rel)=>{if(run[n])throw Error('Stop the server first');const f=safe(n,rel);if(f===safe(n))throw Error('Pick a file');return shell.trashItem(f)})
on('open',n=>shell.openPath(safe(n)))
const backup=n=>{if(run[n])throw Error('Stop the server first');const d=safe(n,'backups/'+Date.now());let c=0
 for(const w of ['world','world_nether','world_the_end']){const x=safe(n,w);if(fs.existsSync(x)){fs.cpSync(x,path.join(d,w),{recursive:true});c++}}
 if(!c)throw Error('No world yet. Start the server once.')}
on('backup',backup)
const patch=(n,o)=>fs.writeFileSync(safe(n,'astra.json'),JSON.stringify({...meta(n),...o}))
const size=d=>fs.readdirSync(d,{withFileTypes:true}).reduce((t,e)=>{const f=path.join(d,e.name);try{return t+(e.isDirectory()?size(f):fs.statSync(f).size)}catch{return t}},0)
const stopped=n=>{if(run[n])throw Error('Stop the server first')}
on('delete',n=>{stopped(n);return shell.trashItem(safe(n))})
on('copy',(n,to)=>{stopped(n);if(!/^[\w-]{1,32}$/.test(to)||fs.existsSync(safe(to)))throw Error('Pick a new name using letters, numbers, - or _')
 fs.cpSync(safe(n),safe(to),{recursive:true});fs.rmSync(safe(to,'plugins/playit-gg'),{recursive:true,force:true});patch(to,{address:''});setProp(to,'server-port',65535)
 return freePort(to).then(p=>setProp(to,'server-port',p))})
const props=n=>{const f=safe(n,'server.properties');return fs.existsSync(f)?fs.readFileSync(f,'utf8').split(/\r?\n/):[]}
on('props',n=>Object.fromEntries(props(n).filter(l=>l.includes('=')&&l[0]!=='#').map(l=>[l.slice(0,l.indexOf('=')),l.slice(l.indexOf('=')+1)])))
on('options',(n,p,o)=>{stopped(n);if(names().some(x=>x!==n&&portOf(x)===+p['server-port']))throw Error('Another server already uses that port');const l=props(n).filter(x=>x&&!(x.split('=')[0] in p))
 for(const[k,v]of Object.entries(p))l.push(k+'='+String(v).replace(/[\r\n]/g,' '))
 fs.writeFileSync(safe(n,'server.properties'),l.join('\n'));patch(n,{ram:Math.max(1,+o.ram||2),autoBackup:!!o.autoBackup,group:o.group||'',disk:+o.disk||10})})
on('playit',async n=>{await save('https://github.com/playit-cloud/playit-minecraft-plugin/releases/latest/download/playit-minecraft-plugin.jar',path.join(plugins(n),'playit.jar'));patch(n,{playit:true})})
on('link',u=>{if(!/^https:\/\/playit\.gg\/claim\/[\w-]+$/.test(u))throw Error('Not a playit claim link');return shell.openExternal(u)})
const plugins=n=>{if(!supports(meta(n)))throw Error('Plugins need Paper or Purpur');const d=safe(n,'plugins');fs.mkdirSync(d,{recursive:true});return d}
on('search',q=>json('https://api.modrinth.com/v2/search?limit=24&'+(q?'':'index=downloads&')+'facets='+encodeURIComponent('[["project_type:plugin"],["categories:paper","categories:spigot","categories:bukkit"]]')+'&query='+encodeURIComponent(q)).then(r=>r.hits))
on('plugin',async(n,id)=>{const d=plugins(n),q=encodeURIComponent
 const v=(await json(`https://api.modrinth.com/v2/project/${q(id)}/version?loaders=${q('["paper","spigot","bukkit"]')}${meta(n).version?'&game_versions='+q(JSON.stringify([meta(n).version])):''}`))[0]
 if(!v)throw Error('No build of this plugin for your Minecraft version')
 const f=v.files.find(x=>x.primary)||v.files[0];await save(f.url,path.join(d,path.basename(f.filename)))})
on('bedrock',async(n,enable)=>{if(run[n])throw Error('Stop the server first');const d=plugins(n)
 for(const x of ['geyser','floodgate']){const f=path.join(d,`astra-${x}.jar`)
  if(enable)await save(`https://download.geysermc.org/v2/projects/${x}/versions/latest/builds/latest/downloads/spigot`,f);else fs.rmSync(f,{force:true})}
 fs.writeFileSync(safe(n,'astra.json'),JSON.stringify({...meta(n),bedrock:enable}))})
let remote,pin,fails=0
on('remote',enable=>{if(!enable){remote?.close();remote=null;return}
 if(!remote){pin=require('crypto').randomBytes(4).toString('hex');fails=0
  remote=http.createServer(async(q,r)=>{const u=new URL(q.url,'http://x'),a=u.searchParams.get('a'),n=u.searchParams.get('n')
   if(u.pathname!=='/api'){r.setHeader('content-type','text/html');return r.end(fs.readFileSync(path.join(__dirname,'remote.html')))}
   if(fails>=10||q.headers['x-pin']!==pin){fails++;r.statusCode=403;return r.end()}
   try{if(q.method==='POST'&&names().includes(n)){if(a==='start')await api.start(n);if(a==='stop'&&run[n])api.cmd(n,'stop')}
    r.end(JSON.stringify(api.list().map(s=>({name:s.name,running:s.running,players:s.players,address:s.address||lan()+':'+s.port}))))}catch{r.statusCode=500;r.end()}}).listen(8723)
  remote.on('error',()=>{remote=null})}
 return{url:`http://${lan()}:8723`,pin}})
app.whenReady().then(()=>{root=path.join(app.getPath('userData'),'servers');const old=path.join(app.getPath('appData'),'astralauncher','servers');if(!fs.existsSync(root)&&fs.existsSync(old))fs.cpSync(old,root,{recursive:true});
 const taken=new Set();for(const n of names()){let p=portOf(n);if(taken.has(p)){while(taken.has(p))p++;setProp(n,'server-port',p)}taken.add(p)}
fs.mkdirSync(root,{recursive:true})
 win=new BrowserWindow({width:1100,height:720,autoHideMenuBar:true,icon:path.join(__dirname,'icon.png'),title:'Climentrium',webPreferences:{preload:path.join(__dirname,'preload.js')}})
 win.on('focus',()=>win.webContents.focus());win.webContents.setWindowOpenHandler(()=>({action:'deny'}));win.loadFile('index.html')})
app.on('window-all-closed',()=>{const l=Object.values(run);if(!l.length)return app.quit();let left=l.length;for(const p of l){p.on('exit',()=>--left||app.quit());p.stdin.write('stop\n')}setTimeout(()=>{l.forEach(p=>p.kill());app.quit()},20000)})
