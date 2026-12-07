const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('myschool', {
  minimize: () => ipcRenderer.send('window:minimize'),
  maximize: () => ipcRenderer.send('window:maximize'),
  close: () => ipcRenderer.send('window:close'),
  readStore: (name) => ipcRenderer.invoke('storage:read', name),
  writeStore: (name, data) => ipcRenderer.invoke('storage:write', name, data),
  setProxy: (cfg) => ipcRenderer.invoke('net:set-proxy', cfg),
  apiRequest: (opts) => ipcRenderer.invoke('api:request', opts),
  openOAuth: (diary) => ipcRenderer.invoke('auth:open-oauth', diary)
});
