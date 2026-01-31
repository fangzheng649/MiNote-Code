/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.floating;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import net.micode.notes.R;

/**
 * 悬浮窗服务
 * 负责管理悬浮窗的生命周期，确保悬浮窗在应用退出后仍然存在
 * 使用前台服务以确保在后台持续运行
 */
public class FloatingWindowService extends Service {
    private static final String TAG = "FloatingWindowService";
    
    /**
     * 服务状态枚举
     */
    public enum ServiceState {
        STOPPED,     // 服务未运行
        STARTING,    // 服务启动中
        RUNNING,     // 服务运行中
        STOPPING,    // 服务停止中
        ERROR        // 服务错误
    }
    
    /**
     * 服务事件类型
     */
    public enum ServiceEvent {
        SERVICE_STARTED,
        SERVICE_STOPPED,
        PERMISSION_CHANGED,
        BATTERY_OPTIMIZATION_CHANGED
    }
    
    /**
     * 服务命令
     */
    public static class ServiceCommands {
        public static final int CMD_SHOW_FLOATING_WINDOW = 1;
        public static final int CMD_HIDE_FLOATING_WINDOW = 2;
        public static final int CMD_TOGGLE_FLOATING_WINDOW = 3;
        public static final int CMD_UPDATE_WINDOW_POSITION = 4;
        public static final int CMD_SAVE_CURRENT_NOTE = 5;
        public static final int CMD_LOAD_NOTE = 6;
        public static final int CMD_CLOSE_EDIT_PANEL = 7;
    }
    
    // 服务状态
    private ServiceState currentState = ServiceState.STOPPED;
    private FloatingWindowManager windowManager;
    private PermissionManager permissionManager;
    
    /**
     * 服务Binder，用于Activity与服务通信
     */
    public class FloatingWindowBinder extends Binder {
        public FloatingWindowService getService() {
            return FloatingWindowService.this;
        }
        
        public ServiceState getServiceState() {
            return currentState;
        }
        
        public boolean isFloatingWindowVisible() {
            return windowManager != null && windowManager.isWindowVisible();
        }
        
        public void showFloatingWindow() {
            if (windowManager != null) {
                windowManager.showFloatingButton();
            }
        }
        
        public void hideFloatingWindow() {
            if (windowManager != null) {
                windowManager.hideAllWindows();
            }
        }
        
        public void toggleFloatingWindow() {
            if (windowManager != null) {
                if (windowManager.isWindowVisible()) {
                    windowManager.hideAllWindows();
                } else {
                    windowManager.showFloatingButton();
                }
            }
        }
    }
    
    private final IBinder binder = new FloatingWindowBinder();
    
    @Override
    public void onCreate() {
        super.onCreate();
        Log.i(TAG, "悬浮窗服务创建");
        
        // 初始化权限管理器
        permissionManager = PermissionManager.getInstance(this);
        
        // 初始化窗口管理器
        windowManager = FloatingWindowManager.getInstance(this);
        
        currentState = ServiceState.STARTING;
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.i(TAG, "悬浮窗服务启动命令");
        
        if (intent != null) {
            int command = intent.getIntExtra("command", -1);
            handleCommand(command, intent.getExtras());
        }
        
        // 检查权限
        checkAndSetupPermissions();
        
        currentState = ServiceState.RUNNING;
        
        // 使用START_STICKY，确保服务被系统杀死后会自动重启
        return START_STICKY;
    }
    
    @Override
    public IBinder onBind(Intent intent) {
        Log.i(TAG, "悬浮窗服务绑定");
        return binder;
    }
    
    @Override
    public boolean onUnbind(Intent intent) {
        Log.i(TAG, "悬浮窗服务解绑");
        return super.onUnbind(intent);
    }
    
    @Override
    public void onDestroy() {
        Log.i(TAG, "悬浮窗服务销毁");
        
        currentState = ServiceState.STOPPING;
        
        // 清理窗口
        if (windowManager != null) {
            windowManager.cleanup();
        }
        
        currentState = ServiceState.STOPPED;
        
        super.onDestroy();
    }
    

    
    /**
     * 检查并设置权限
     */
    private void checkAndSetupPermissions() {
        if (!permissionManager.hasPermission(PermissionManager.FloatingPermission.SYSTEM_ALERT_WINDOW)) {
            Log.w(TAG, "缺少悬浮窗权限，无法显示悬浮窗");
            // 这里可以发送广播通知Activity请求权限
            sendPermissionMissingBroadcast();
            return;
        }
        
        // 权限已获得，显示悬浮窗
        if (windowManager != null) {
            windowManager.showFloatingButton();
        }
    }
    
    /**
     * 发送权限缺失广播
     */
    private void sendPermissionMissingBroadcast() {
        Intent intent = new Intent();
        intent.setAction("net.micode.notes.action.FLOATING_WINDOW_PERMISSION_MISSING");
        sendBroadcast(intent);
    }
    
    /**
     * 处理命令
     */
    private void handleCommand(int command, android.os.Bundle data) {
        if (windowManager == null) {
            return;
        }
        
        switch (command) {
            case ServiceCommands.CMD_SHOW_FLOATING_WINDOW:
                windowManager.showFloatingButton();
                break;
                
            case ServiceCommands.CMD_HIDE_FLOATING_WINDOW:
                windowManager.hideAllWindows();
                break;
                
            case ServiceCommands.CMD_TOGGLE_FLOATING_WINDOW:
                if (windowManager.isWindowVisible()) {
                    windowManager.hideAllWindows();
                } else {
                    windowManager.showFloatingButton();
                }
                break;
                
            case ServiceCommands.CMD_UPDATE_WINDOW_POSITION:
                if (data != null) {
                    int x = data.getInt("x", 0);
                    int y = data.getInt("y", 0);
                    windowManager.updateButtonPosition(x, y);
                }
                break;
                
            case ServiceCommands.CMD_SAVE_CURRENT_NOTE:
                windowManager.saveCurrentNote();
                break;
                
            case ServiceCommands.CMD_LOAD_NOTE:
                if (data != null) {
                    long noteId = data.getLong("note_id", 0);
                    windowManager.loadNote(noteId);
                }
                break;
                
            case ServiceCommands.CMD_CLOSE_EDIT_PANEL:
                windowManager.hideEditPanel();
                break;
                
            default:
                Log.w(TAG, "未知命令: " + command);
                break;
        }
    }
    
    /**
     * 获取当前服务状态
     */
    public ServiceState getCurrentState() {
        return currentState;
    }
    
    /**
     * 检查服务是否正在运行
     */
    public boolean isRunning() {
        return currentState == ServiceState.RUNNING;
    }
    
    /**
     * 重启服务（用于权限变更后）
     */
    public void restartService() {
        Log.i(TAG, "重启悬浮窗服务");
        
        // 停止当前服务
        if (windowManager != null) {
            windowManager.cleanup();
        }
        
        // 重新检查权限并设置
        checkAndSetupPermissions();
    }
}