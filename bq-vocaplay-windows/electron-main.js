const { app, BrowserWindow, Menu, shell, ipcMain, session } = require('electron');
const { spawn } = require('child_process');
const fs = require('fs');
const path = require('path');

let mainWindow = null;
let bridgeProcess = null;

function startNativeDuelBridge() {
  try {
    const srcExe = path.join(__dirname, 'src', 'native-bridge', 'BQ_DuelBridge.exe');
    if (!fs.existsSync(srcExe)) return;

    const userDataDir = app.getPath('userData');
    const targetExe = path.join(userDataDir, 'BQ_DuelBridge.exe');
    let shouldCopy = !fs.existsSync(targetExe);
    if (!shouldCopy) {
      try {
        shouldCopy = fs.statSync(srcExe).size !== fs.statSync(targetExe).size;
      } catch {
        shouldCopy = true;
      }
    }
    if (shouldCopy) {
      fs.mkdirSync(userDataDir, { recursive: true });
      fs.writeFileSync(targetExe, fs.readFileSync(srcExe));
    }

    bridgeProcess = spawn(targetExe, ['--parent-pid', String(process.pid)], {
      detached: false,
      windowsHide: true,
      stdio: 'ignore'
    });
    bridgeProcess.on('error', () => {});
  } catch (e) {
    console.warn('NativeDuelBridge launch skipped:', e && e.message);
  }
}

function stopNativeDuelBridge() {
  if (bridgeProcess && !bridgeProcess.killed) {
    try { bridgeProcess.kill(); } catch {}
  }
  bridgeProcess = null;
}

function createWindow() {
  // Cấp quyền Micro / Media tự động cho chế độ Luyện nói & Phòng Giao tiếp AI
  try {
    session.defaultSession.setPermissionCheckHandler((_wc, permission) => {
      return ['media', 'microphone', 'audioCapture', 'notifications'].includes(permission) || true;
    });
    session.defaultSession.setPermissionRequestHandler((_wc, permission, callback) => {
      const allowed = ['media', 'microphone', 'audioCapture', 'notifications', 'fullscreen'].includes(permission);
      callback(allowed);
    });
  } catch {}
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 960,
    minHeight: 640,
    title: 'BQ VocaPlay — Học Từ Vựng & Giao Tiếp AI',
    icon: path.join(__dirname, 'build', 'icon.ico'),
    backgroundColor: '#F8F9FA',
    autoHideMenuBar: false,
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      preload: path.join(__dirname, 'src', 'preload.js')
    }
  });

  mainWindow.loadFile(path.join(__dirname, 'src', 'index.html'));

  // Mở các liên kết ngoài (như Google AI Studio) bằng trình duyệt mặc định của Windows
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith('http://') || url.startsWith('https://')) {
      shell.openExternal(url);
    }
    return { action: 'deny' };
  });

  // Hỗ trợ phím tắt trình chiếu F11 và phóng to/thu nhỏ
  mainWindow.webContents.on('before-input-event', (event, input) => {
    if (input.type === 'keyDown' && input.key === 'F11') {
      event.preventDefault();
      mainWindow.setFullScreen(!mainWindow.isFullScreen());
    }
  });

  buildAppMenu();
}

function buildAppMenu() {
  const template = [
    {
      label: 'Ứng dụng',
      submenu: [
        {
          label: 'Tải lại giao diện',
          accelerator: 'Ctrl+R',
          click: () => mainWindow && mainWindow.reload()
        },
        { type: 'separator' },
        {
          label: 'Thoát',
          accelerator: 'Alt+F4',
          click: () => app.quit()
        }
      ]
    },
    {
      label: 'Trình chiếu & Hiển thị',
      submenu: [
        {
          label: 'Toàn màn hình (Máy chiếu)',
          accelerator: 'F11',
          click: () => {
            if (mainWindow) mainWindow.setFullScreen(!mainWindow.isFullScreen());
          }
        },
        { type: 'separator' },
        {
          label: 'Thu phóng 100% (Mặc định)',
          accelerator: 'Ctrl+0',
          click: () => mainWindow && mainWindow.webContents.send('set-zoom', 1.0)
        },
        {
          label: 'Thu phóng 115% (Màn hình lớn)',
          click: () => mainWindow && mainWindow.webContents.send('set-zoom', 1.15)
        },
        {
          label: 'Thu phóng 130% (Máy chiếu lớp học)',
          click: () => mainWindow && mainWindow.webContents.send('set-zoom', 1.3)
        }
      ]
    },
    {
      label: 'Trợ giúp',
      submenu: [
        {
          label: 'Lấy Gemini API Key miễn phí (Google AI Studio)',
          click: () => shell.openExternal('https://aistudio.google.com/')
        },
        {
          label: 'Mở công cụ kiểm tra (DevTools)',
          accelerator: 'F12',
          click: () => mainWindow && mainWindow.webContents.toggleDevTools()
        }
      ]
    }
  ];
  const menu = Menu.buildFromTemplate(template);
  Menu.setApplicationMenu(menu);
}

ipcMain.on('toggle-fullscreen', () => {
  if (mainWindow) {
    mainWindow.setFullScreen(!mainWindow.isFullScreen());
    mainWindow.webContents.send('fullscreen-changed', mainWindow.isFullScreen());
  }
});

ipcMain.on('open-external', (_event, url) => {
  if (typeof url === 'string' && (url.startsWith('https://') || url.startsWith('http://'))) {
    shell.openExternal(url);
  }
});

app.whenReady().then(() => {
  startNativeDuelBridge();
  createWindow();
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('before-quit', () => {
  stopNativeDuelBridge();
});

app.on('window-all-closed', () => {
  stopNativeDuelBridge();
  if (process.platform !== 'darwin') app.quit();
});
