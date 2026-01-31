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

import android.content.Context;
import android.util.Log;

import java.lang.Thread.UncaughtExceptionHandler;

/**
 * 异常恢复管理器
 * 负责处理悬浮窗功能中的各种异常情况
 * 提供恢复策略和错误报告机制
 */
public class RecoveryManager {
    private static final String TAG = "RecoveryManager";
    
    /**
     * 恢复策略枚举
     */
    public enum RecoveryStrategy {
        IMMEDIATE_RETRY,    // 立即重试
        DELAYED_RETRY,      // 延迟重试
        STATE_ROLLBACK,     // 状态回滚
        USER_INTERVENTION,  // 需要用户干预
        CRITICAL_FAILURE    // 严重失败，需要关闭服务
    }
    
    /**
     * 错误类型枚举
     */
    public enum ErrorType {
        PERMISSION_ERROR,    // 权限错误
        WINDOW_ERROR,        // 窗口管理错误
        SERVICE_ERROR,       // 服务错误
        DATABASE_ERROR,      // 数据库错误
        NETWORK_ERROR,       // 网络错误
        UNKNOWN_ERROR        // 未知错误
    }
    
    /**
     * 错误报告接口
     */
    public interface ErrorReporter {
        void reportError(ErrorType errorType, String message, Throwable throwable);
        void reportRecovery(RecoveryStrategy strategy, boolean success, String message);
    }
    
    // 单例实例
    private static RecoveryManager instance;
    
    // 上下文
    private Context context;
    
    // 错误报告器
    private ErrorReporter errorReporter;
    
    // 原始未捕获异常处理器
    private UncaughtExceptionHandler originalHandler;
    
    /**
     * 获取单例实例
     */
    public static synchronized RecoveryManager getInstance(Context context) {
        if (instance == null) {
            instance = new RecoveryManager(context.getApplicationContext());
        }
        return instance;
    }
    
    /**
     * 私有构造函数
     */
    private RecoveryManager(Context context) {
        this.context = context;
        setupGlobalExceptionHandler();
    }
    
    /**
     * 设置全局异常处理器
     */
    private void setupGlobalExceptionHandler() {
        originalHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable ex) {
                handleUncaughtException(thread, ex);
                
                // 调用原始处理器，确保应用正常崩溃
                if (originalHandler != null) {
                    originalHandler.uncaughtException(thread, ex);
                }
            }
        });
    }
    
    /**
     * 处理未捕获异常
     */
    private void handleUncaughtException(Thread thread, Throwable ex) {
        Log.e(TAG, "未捕获异常: " + ex.getMessage(), ex);
        
        // 报告错误
        if (errorReporter != null) {
            errorReporter.reportError(ErrorType.UNKNOWN_ERROR, ex.getMessage(), ex);
        }
        
        // 这里可以添加额外的处理逻辑，如保存状态、清理资源等
    }
    
    /**
     * 处理异常并选择恢复策略
     */
    public RecoveryStrategy handleException(Exception e, Context context, String operation) {
        Log.e(TAG, "操作 '" + operation + "' 失败: " + e.getMessage(), e);
        
        // 报告错误
        if (errorReporter != null) {
            ErrorType errorType = determineErrorType(e);
            errorReporter.reportError(errorType, operation + " 失败: " + e.getMessage(), e);
        }
        
        // 根据异常类型选择恢复策略
        if (e instanceof SecurityException) {
            // 权限异常
            return RecoveryStrategy.USER_INTERVENTION;
        } else if (e instanceof android.view.WindowManager.BadTokenException) {
            // 窗口令牌异常
            return RecoveryStrategy.IMMEDIATE_RETRY;
        } else if (e instanceof android.database.SQLException) {
            // 数据库异常
            return RecoveryStrategy.DELAYED_RETRY;
        } else if (e instanceof java.net.SocketException || e instanceof java.io.IOException) {
            // 网络或IO异常
            return RecoveryStrategy.DELAYED_RETRY;
        } else if (e instanceof IllegalStateException) {
            // 状态异常
            return RecoveryStrategy.STATE_ROLLBACK;
        } else {
            // 未知异常
            return RecoveryStrategy.CRITICAL_FAILURE;
        }
    }
    
    /**
     * 执行恢复操作
     */
    public boolean executeRecovery(RecoveryStrategy strategy, Bundle recoveryData, String operation) {
        Log.i(TAG, "执行恢复策略: " + strategy + " for operation: " + operation);
        
        boolean success = false;
        String message = "";
        
        try {
            switch (strategy) {
                case IMMEDIATE_RETRY:
                    // 立即重试
                    message = "立即重试操作: " + operation;
                    // 这里可以添加重试逻辑，如延迟一段时间后重试
                    success = true;
                    break;
                    
                case DELAYED_RETRY:
                    // 延迟重试
                    message = "延迟重试操作: " + operation;
                    // 这里可以添加延迟重试逻辑，如使用Handler.postDelayed
                    success = true;
                    break;
                    
                case STATE_ROLLBACK:
                    // 状态回滚
                    message = "回滚操作: " + operation;
                    // 这里可以添加状态回滚逻辑
                    success = true;
                    break;
                    
                case USER_INTERVENTION:
                    // 需要用户干预
                    message = "需要用户干预: " + operation;
                    // 这里可以添加用户提示逻辑
                    success = false;
                    break;
                    
                case CRITICAL_FAILURE:
                    // 严重失败
                    message = "严重失败，无法恢复: " + operation;
                    // 这里可以添加清理资源逻辑
                    success = false;
                    break;
            }
        } catch (Exception e) {
            Log.e(TAG, "恢复操作失败: " + e.getMessage(), e);
            success = false;
            message = "恢复操作失败: " + e.getMessage();
        }
        
        // 报告恢复结果
        if (errorReporter != null) {
            errorReporter.reportRecovery(strategy, success, message);
        }
        
        return success;
    }
    
    /**
     * 确定错误类型
     */
    private ErrorType determineErrorType(Throwable throwable) {
        if (throwable instanceof SecurityException) {
            return ErrorType.PERMISSION_ERROR;
        } else if (throwable instanceof android.view.WindowManager.BadTokenException || 
                   throwable instanceof android.view.WindowManager.InvalidDisplayException) {
            return ErrorType.WINDOW_ERROR;
        } else if (throwable instanceof android.database.SQLException) {
            return ErrorType.DATABASE_ERROR;
        } else if (throwable instanceof java.net.SocketException || 
                   throwable instanceof java.net.UnknownHostException || 
                   throwable instanceof java.io.IOException) {
            return ErrorType.NETWORK_ERROR;
        } else if (throwable instanceof IllegalStateException) {
            return ErrorType.SERVICE_ERROR;
        } else {
            return ErrorType.UNKNOWN_ERROR;
        }
    }
    
    /**
     * 设置错误报告器
     */
    public void setErrorReporter(ErrorReporter reporter) {
        this.errorReporter = reporter;
    }
    
    /**
     * 清理资源
     */
    public void cleanup() {
        // 恢复原始异常处理器
        if (originalHandler != null) {
            Thread.setDefaultUncaughtExceptionHandler(originalHandler);
        }
    }
    
    /**
     * 简化的恢复策略执行方法
     */
    public boolean recoverFromException(Exception e, Context context, String operation) {
        RecoveryStrategy strategy = handleException(e, context, operation);
        return executeRecovery(strategy, null, operation);
    }
    
    /**
     * 内部Bundle类，用于传递恢复数据
     */
    public static class Bundle {
        private java.util.HashMap<String, Object> data = new java.util.HashMap<>();
        
        public void putString(String key, String value) {
            data.put(key, value);
        }
        
        public void putInt(String key, int value) {
            data.put(key, value);
        }
        
        public void putLong(String key, long value) {
            data.put(key, value);
        }
        
        public void putBoolean(String key, boolean value) {
            data.put(key, value);
        }
        
        public String getString(String key, String defaultValue) {
            Object value = data.get(key);
            return value instanceof String ? (String) value : defaultValue;
        }
        
        public int getInt(String key, int defaultValue) {
            Object value = data.get(key);
            return value instanceof Integer ? (Integer) value : defaultValue;
        }
        
        public long getLong(String key, long defaultValue) {
            Object value = data.get(key);
            return value instanceof Long ? (Long) value : defaultValue;
        }
        
        public boolean getBoolean(String key, boolean defaultValue) {
            Object value = data.get(key);
            return value instanceof Boolean ? (Boolean) value : defaultValue;
        }
    }
}