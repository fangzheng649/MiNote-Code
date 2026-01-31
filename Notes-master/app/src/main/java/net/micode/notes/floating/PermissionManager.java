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

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * 悬浮窗权限管理类
 * 负责处理所有与悬浮窗相关的权限检查、请求和管理
 * 遵循单一职责原则，隔离权限逻辑与业务逻辑
 */
public class PermissionManager {
    private static final String TAG = "PermissionManager";
    
    /**
     * 悬浮窗权限类型枚举
     */
    public enum FloatingPermission {
        SYSTEM_ALERT_WINDOW,  // 悬浮窗权限
        OVERLAY,              // 叠加层权限 (API 23+)
        FOREGROUND_SERVICE    // 前台服务权限 (API 34+)
    }
    
    /**
     * 权限回调接口
     */
    public interface PermissionCallback {
        void onPermissionGranted(FloatingPermission permission);
        void onPermissionDenied(FloatingPermission permission);
        void onPermissionPermanentlyDenied(FloatingPermission permission);
    }
    
    /**
     * 权限变更监听器接口
     */
    public interface PermissionChangeListener {
        void onPermissionChanged(FloatingPermission permission, boolean granted);
    }
    
    private static PermissionManager instance;
    private Context applicationContext;
    private final List<PermissionChangeListener> listeners = new ArrayList<>();
    
    /**
     * 获取单例实例
     */
    public static synchronized PermissionManager getInstance(Context context) {
        if (instance == null) {
            instance = new PermissionManager(context.getApplicationContext());
        }
        return instance;
    }
    
    private PermissionManager(Context context) {
        this.applicationContext = context;
    }
    
    /**
     * 检查是否拥有指定权限
     */
    public boolean hasPermission(FloatingPermission permission) {
        switch (permission) {
            case SYSTEM_ALERT_WINDOW:
                return hasSystemAlertWindowPermission();
            case OVERLAY:
                return hasOverlayPermission();
            case FOREGROUND_SERVICE:
                return hasForegroundServicePermission();
            default:
                return false;
        }
    }
    
    /**
     * 请求权限
     */
    public void requestPermission(Activity activity, FloatingPermission permission, PermissionCallback callback) {
        if (hasPermission(permission)) {
            callback.onPermissionGranted(permission);
            return;
        }
        
        switch (permission) {
            case SYSTEM_ALERT_WINDOW:
                requestSystemAlertWindowPermission(activity, callback);
                break;
            case OVERLAY:
                requestOverlayPermission(activity, callback);
                break;
            case FOREGROUND_SERVICE:
                // 前台服务权限在AndroidManifest中声明即可
                callback.onPermissionGranted(permission);
                break;
            default:
                callback.onPermissionDenied(permission);
                break;
        }
    }
    
    /**
     * 导航到设置页面
     */
    public void navigateToSettings(Context context, FloatingPermission permission) {
        Intent intent = new Intent();
        
        switch (permission) {
            case SYSTEM_ALERT_WINDOW:
            case OVERLAY:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    intent.setAction(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
                    intent.setData(Uri.parse("package:" + context.getPackageName()));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                break;
            default:
                intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                break;
        }
        
        try {
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "无法打开设置页面: " + e.getMessage());
            // 降级处理：打开应用详情页面
            try {
                Intent fallbackIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                fallbackIntent.setData(Uri.parse("package:" + context.getPackageName()));
                fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(fallbackIntent);
            } catch (Exception ex) {
                Log.e(TAG, "无法打开应用详情页面: " + ex.getMessage());
            }
        }
    }
    
    /**
     * 注册权限变更监听器
     */
    public void registerPermissionChangeListener(PermissionChangeListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }
    
    /**
     * 取消注册权限变更监听器
     */
    public void unregisterPermissionChangeListener(PermissionChangeListener listener) {
        listeners.remove(listener);
    }
    
    /**
     * 通知权限变更
     */
    private void notifyPermissionChanged(FloatingPermission permission, boolean granted) {
        for (PermissionChangeListener listener : listeners) {
            try {
                listener.onPermissionChanged(permission, granted);
            } catch (Exception e) {
                Log.e(TAG, "权限变更监听器异常: " + e.getMessage());
            }
        }
    }
    
    /**
     * 检查系统悬浮窗权限
     */
    private boolean hasSystemAlertWindowPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(applicationContext);
        }
        // Android 6.0以下默认有权限
        return true;
    }
    
    /**
     * 检查叠加层权限（Android 6.0+）
     */
    private boolean hasOverlayPermission() {
        return hasSystemAlertWindowPermission();
    }
    
    /**
     * 检查前台服务权限
     */
    private boolean hasForegroundServicePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+需要前台服务权限
            return ContextCompat.checkSelfPermission(applicationContext, 
                    "android.permission.FOREGROUND_SERVICE") == 
                    android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        // Android 10以下不需要特殊权限
        return true;
    }
    
    /**
     * 请求系统悬浮窗权限
     */
    private void requestSystemAlertWindowPermission(Activity activity, PermissionCallback callback) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // 检查是否已经可以绘制悬浮窗
            if (Settings.canDrawOverlays(activity)) {
                callback.onPermissionGranted(FloatingPermission.SYSTEM_ALERT_WINDOW);
                return;
            }
            
            // 跳转到设置页面
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            
            // 使用startActivityForResult以便在返回时检查权限状态
            activity.startActivityForResult(intent, 
                    getRequestCode(FloatingPermission.SYSTEM_ALERT_WINDOW));
            
            // 由于无法直接获取结果，我们需要在onActivityResult中处理
            // 这里我们假设用户会处理，回调将在适当的时候调用
            Log.i(TAG, "已请求悬浮窗权限，请用户在设置页面授权");
            
            // 在实际应用中，应该在onActivityResult中检查权限状态
            // 这里简化处理，假设应用会在适当的时候重新检查权限
        } else {
            // Android 6.0以下不需要请求权限
            callback.onPermissionGranted(FloatingPermission.SYSTEM_ALERT_WINDOW);
        }
    }
    
    /**
     * 请求叠加层权限
     */
    private void requestOverlayPermission(Activity activity, PermissionCallback callback) {
        // 叠加层权限与系统悬浮窗权限相同
        requestSystemAlertWindowPermission(activity, callback);
    }
    
    /**
     * 获取权限请求代码
     */
    private int getRequestCode(FloatingPermission permission) {
        switch (permission) {
            case SYSTEM_ALERT_WINDOW:
                return 1001;
            case OVERLAY:
                return 1002;
            case FOREGROUND_SERVICE:
                return 1003;
            default:
                return 1000;
        }
    }
    
    /**
     * 处理Activity返回结果
     * 应该在Activity的onActivityResult中调用此方法
     */
    public void onActivityResult(int requestCode, int resultCode, PermissionCallback callback) {
        FloatingPermission permission = getPermissionFromRequestCode(requestCode);
        if (permission == null) {
            return;
        }
        
        boolean granted = hasPermission(permission);
        if (granted) {
            callback.onPermissionGranted(permission);
            notifyPermissionChanged(permission, true);
        } else {
            // 检查是否永久拒绝
            if (isPermissionPermanentlyDenied(permission)) {
                callback.onPermissionPermanentlyDenied(permission);
            } else {
                callback.onPermissionDenied(permission);
            }
            notifyPermissionChanged(permission, false);
        }
    }
    
    /**
     * 根据请求代码获取权限类型
     */
    private FloatingPermission getPermissionFromRequestCode(int requestCode) {
        switch (requestCode) {
            case 1001:
                return FloatingPermission.SYSTEM_ALERT_WINDOW;
            case 1002:
                return FloatingPermission.OVERLAY;
            case 1003:
                return FloatingPermission.FOREGROUND_SERVICE;
            default:
                return null;
        }
    }
    
    /**
     * 检查权限是否被永久拒绝
     */
    private boolean isPermissionPermanentlyDenied(FloatingPermission permission) {
        // 对于悬浮窗权限，如果用户拒绝并勾选"不再询问"，需要特殊处理
        // 在实际应用中，可能需要更复杂的逻辑来判断
        return false;
    }
    
    /**
     * 检查所有必要的悬浮窗权限
     */
    public boolean hasAllRequiredPermissions() {
        return hasPermission(FloatingPermission.SYSTEM_ALERT_WINDOW) &&
               hasPermission(FloatingPermission.FOREGROUND_SERVICE);
    }
    
    /**
     * 请求所有必要的悬浮窗权限
     */
    public void requestAllRequiredPermissions(Activity activity, PermissionCallback callback) {
        if (hasAllRequiredPermissions()) {
            callback.onPermissionGranted(FloatingPermission.SYSTEM_ALERT_WINDOW);
            return;
        }
        
        // 先请求悬浮窗权限
        requestPermission(activity, FloatingPermission.SYSTEM_ALERT_WINDOW, callback);
    }
}