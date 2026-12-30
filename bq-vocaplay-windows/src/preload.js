const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('electronAPI', {
  isElectron: true,
  toggleFullscreen: () => ipcRenderer.send('toggle-fullscreen'),
  openExternal: (url) => ipcRenderer.send('open-external', url),
  onSetZoom: (callback) => ipcRenderer.on('set-zoom', (_event, level) => callback(level)),
  onFullscreenChanged: (callback) => ipcRenderer.on('fullscreen-changed', (_event, state) => callback(state))
});
