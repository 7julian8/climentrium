const {contextBridge,ipcRenderer:r}=require('electron')
contextBridge.exposeInMainWorld('api',{call:(n,...a)=>r.invoke(n,...a),on:f=>r.on('log',(_,n,t)=>f(n,t))})
