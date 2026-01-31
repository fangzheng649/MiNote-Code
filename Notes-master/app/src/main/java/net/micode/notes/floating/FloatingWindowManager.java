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
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.PixelFormat;
import android.os.Build;
import android.util.Log;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.WindowManager.LayoutParams;

import net.micode.notes.R;

/**
 * 悬浮窗窗口管理器
 * 负责管理所有悬浮窗相关的视图创建、显示和交互
 * 单例模式，确保全局唯一
 */
public class FloatingWindowManager {
    private static final String TAG = "FloatingWindowManager";
    
    /**
     * 视图状态枚举
     */
    public enum ViewState {
        HIDDEN,           // 完全隐藏
        BUTTON_VISIBLE,   // 只显示圆形按钮
        PANEL_EXPANDED,   // 编辑面板展开
        PANEL_COLLAPSING, // 编辑面板收缩中
        PANEL_EXPANDING   // 编辑面板展开中
    }
    
    /**
     * 窗口位置偏好
     */
    public enum WindowPosition {
        BOTTOM_RIGHT,  // 右下角（默认）
        BOTTOM_LEFT,   // 左下角
        TOP_RIGHT,     // 右上角
        TOP_LEFT,      // 左上角
        CENTER_RIGHT   // 右侧中间
    }
    
    // 单例实例
    private static FloatingWindowManager instance;
    
    // 上下文
    private Context context;
    
    // WindowManager实例
    private WindowManager windowManager;
    
    // 视图实例
    private View floatingButtonView;
    private View floatingEditPanelView;
    
    // 布局参数
    private LayoutParams floatingButtonParams;
    private LayoutParams floatingEditPanelParams;
    
    // 当前状态
    private ViewState currentState = ViewState.HIDDEN;
    
    // 编辑器实例
    private NoteEditor noteEditor;
    
    // 窗口位置偏好
    private WindowPosition windowPosition = WindowPosition.BOTTOM_RIGHT;
    
    // 位置坐标
    private int buttonX = 0;
    private int buttonY = 0;
    
    // 偏好设置
    private SharedPreferences prefs;
    
    // 偏好设置键
    private static final String PREF_NAME = "floating_window_prefs";
    private static final String PREF_VISIBLE = "window_visible";
    private static final String PREF_STATE = "window_state";
    private static final String PREF_POSITION = "window_position";
    private static final String PREF_BUTTON_X = "button_x";
    private static final String PREF_BUTTON_Y = "button_y";
    
    /**
     * 私有构造函数，防止外部实例化
     */
    private FloatingWindowManager(Context context) {
        this.context = context.getApplicationContext();
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        
        // 创建编辑器实例
        this.noteEditor = new FloatingNoteEditor(context);
        
        // 从偏好设置中恢复状态
        restoreState();
        
        // 初始化布局参数和视图
        initializeLayoutParams();
        initializeViews();
    }
    
    /**
     * 获取单例实例
     */
    public static synchronized FloatingWindowManager getInstance(Context context) {
        if (instance == null) {
            instance = new FloatingWindowManager(context);
        }
        return instance;
    }
    
    /**
     * 初始化视图
     */
    private void initializeViews() {
        LayoutInflater inflater = LayoutInflater.from(context);
        
        // 初始化圆形按钮视图
        if (floatingButtonView == null) {
            floatingButtonView = inflater.inflate(R.layout.floating_button, null);
            
            // 添加点击事件
            floatingButtonView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toggleEditPanel();
                }
            });
            
            // 添加触摸事件，实现拖动功能
            floatingButtonView.setOnTouchListener(new View.OnTouchListener() {
                private int lastX, lastY;
                private int initialX, initialY;
                private long downTime;
                private boolean isDragging = false;
                
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    int x = (int) event.getRawX();
                    int y = (int) event.getRawY();
                    
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            // 记录初始位置和时间
                            lastX = x;
                            lastY = y;
                            initialX = x;
                            initialY = y;
                            downTime = event.getDownTime();
                            isDragging = false;
                            return true; // 消费触摸事件，确保后续事件能被接收
                            
                        case MotionEvent.ACTION_MOVE:
                            // 计算移动距离
                            int offsetX = x - lastX;
                            int offsetY = y - lastY;
                            
                            // 判断是否为拖动操作
                            if (Math.abs(x - initialX) > 5 || Math.abs(y - initialY) > 5) {
                                isDragging = true;
                                
                                // 更新按钮位置
                                buttonX += offsetX;
                                buttonY += offsetY;
                                
                                // 限制按钮在屏幕范围内
                                int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
                                int screenHeight = Resources.getSystem().getDisplayMetrics().heightPixels;
                                buttonX = Math.max(0, Math.min(buttonX, screenWidth - floatingButtonParams.width));
                                buttonY = Math.max(0, Math.min(buttonY, screenHeight - floatingButtonParams.height));
                                
                                // 更新视图位置
                                floatingButtonParams.x = buttonX;
                                floatingButtonParams.y = buttonY;
                                windowManager.updateViewLayout(floatingButtonView, floatingButtonParams);
                                
                                // 更新lastX和lastY
                                lastX = x;
                                lastY = y;
                            }
                            return true; // 消费触摸事件，防止触发点击
                            
                        case MotionEvent.ACTION_UP:
                            // 保存最终位置
                            saveState();
                            
                            // 如果是点击操作，触发点击事件
                            long upTime = event.getEventTime();
                            if (!isDragging && (upTime - downTime) < 500) {
                                v.performClick();
                            }
                            return true;
                    }
                    return false;
                }
            });
        }
        
        // 初始化编辑面板视图
        if (floatingEditPanelView == null) {
            floatingEditPanelView = inflater.inflate(R.layout.floating_edit_panel, null);
            
            // 初始化编辑面板的控件和事件
            initializeEditPanelControls();
        }
    }
    
    /**
     * 初始化编辑面板控件
     */
    private void initializeEditPanelControls() {
        // 1. 缩小按钮
        View minimizeButton = floatingEditPanelView.findViewById(R.id.minimize_button);
        if (minimizeButton != null) {
            minimizeButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hideEditPanel();
                }
            });
        }
        
        // 2. 关闭按钮
        View closeButton = floatingEditPanelView.findViewById(R.id.close_button);
        if (closeButton != null) {
            closeButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveCurrentNote();
                    hideAllWindows();
                }
            });
        }
        
        // 3. 保存按钮
        View saveButton = floatingEditPanelView.findViewById(R.id.save_button);
        if (saveButton != null) {
            saveButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveCurrentNote();
                }
            });
        }
        
        // 4. 初始化编辑控件（标题、内容等）
        // 获取标题和内容编辑框
        final android.widget.EditText titleEdit = floatingEditPanelView.findViewById(R.id.note_title_edit);
        final android.widget.EditText contentEdit = floatingEditPanelView.findViewById(R.id.note_content_edit);
        
        // 设置初始内容
        if (noteEditor != null) {
            titleEdit.setText(noteEditor.getTitle());
            contentEdit.setText(noteEditor.getContent());
        }
        
        // 添加文本变化监听器，实时更新noteEditor
        if (titleEdit != null) {
            titleEdit.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (noteEditor != null) {
                        noteEditor.setTitle(s.toString());
                    }
                }
                
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        }
        
        if (contentEdit != null) {
            contentEdit.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (noteEditor != null) {
                        noteEditor.setContent(s.toString());
                    }
                }
                
                @Override
                public void afterTextChanged(android.text.Editable s) {}
            });
        }
        
        // 5. 初始化保存状态显示
        final android.widget.TextView saveStatus = floatingEditPanelView.findViewById(R.id.save_status);
        if (saveStatus != null) {
            // 注册保存监听器
            noteEditor.registerSaveListener(new NoteEditor.SaveListener() {
                @Override
                public void onSaveStarted(NoteEditor editor) {
                    saveStatus.setText("保存中...");
                }
                
                @Override
                public void onSaveCompleted(NoteEditor editor, boolean success, long noteId) {
                    if (success) {
                        saveStatus.setText("已保存");
                    } else {
                        saveStatus.setText("保存失败");
                    }
                }
                
                @Override
                public void onSaveFailed(NoteEditor editor, String error) {
                    saveStatus.setText("保存失败: " + error);
                }
            });
        }
    }
    
    /**
     * 初始化布局参数
     */
    private void initializeLayoutParams() {
        // 圆形按钮布局参数
        floatingButtonParams = new LayoutParams();
        
        // 设置窗口类型
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            floatingButtonParams.type = LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            floatingButtonParams.type = LayoutParams.TYPE_PHONE;
        }
        
        // 设置窗口行为
        floatingButtonParams.flags = LayoutParams.FLAG_NOT_FOCUSABLE
                | LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | LayoutParams.FLAG_NOT_TOUCH_MODAL;
        
        // 设置格式
        floatingButtonParams.format = PixelFormat.RGBA_8888;
        
        // 设置大小
        floatingButtonParams.width = dpToPx(60);
        floatingButtonParams.height = dpToPx(60);
        
        // 设置对齐方式
        floatingButtonParams.gravity = Gravity.LEFT | Gravity.TOP;
        
        // 设置位置
        floatingButtonParams.x = buttonX;
        floatingButtonParams.y = buttonY;
        
        // 编辑面板布局参数
        floatingEditPanelParams = new LayoutParams();
        
        // 设置窗口类型
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            floatingEditPanelParams.type = LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            floatingEditPanelParams.type = LayoutParams.TYPE_PHONE;
        }
        
        // 设置窗口行为（编辑面板需要焦点）
        floatingEditPanelParams.flags = LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | LayoutParams.FLAG_NOT_TOUCH_MODAL;
        
        // 设置格式
        floatingEditPanelParams.format = PixelFormat.RGBA_8888;
        
        // 设置大小（占屏幕1/3）
        int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
        int screenHeight = Resources.getSystem().getDisplayMetrics().heightPixels;
        floatingEditPanelParams.width = screenWidth / 3 * 2; // 屏幕宽度的2/3
        floatingEditPanelParams.height = screenHeight / 3;  // 屏幕高度的1/3
        
        // 设置对齐方式
        floatingEditPanelParams.gravity = Gravity.CENTER;
    }
    
    /**
     * 显示圆形按钮
     */
    public void showFloatingButton() {
        if (currentState == ViewState.BUTTON_VISIBLE) {
            return; // 已经显示
        }
        
        try {
            // 如果编辑面板可见，先隐藏
            if (currentState == ViewState.PANEL_EXPANDED || 
                currentState == ViewState.PANEL_EXPANDING || 
                currentState == ViewState.PANEL_COLLAPSING) {
                hideEditPanel();
            }
            
            // 添加圆形按钮到窗口
            if (floatingButtonView.getParent() == null) {
                windowManager.addView(floatingButtonView, floatingButtonParams);
            }
            
            // 更新状态
            currentState = ViewState.BUTTON_VISIBLE;
            saveState();
            
            Log.i(TAG, "圆形按钮已显示");
        } catch (Exception e) {
            Log.e(TAG, "显示圆形按钮失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 显示编辑面板
     */
    public void showEditPanel() {
        if (currentState == ViewState.PANEL_EXPANDED || 
            currentState == ViewState.PANEL_EXPANDING) {
            return; // 已经显示或正在显示
        }
        
        try {
            // 如果圆形按钮不可见，先显示
            if (currentState == ViewState.HIDDEN) {
                showFloatingButton();
            }
            
            // 更新状态为展开中
            currentState = ViewState.PANEL_EXPANDING;
            
            // 添加编辑面板到窗口
            if (floatingEditPanelView.getParent() == null) {
                windowManager.addView(floatingEditPanelView, floatingEditPanelParams);
            }
            
            // 更新状态为已展开
            currentState = ViewState.PANEL_EXPANDED;
            saveState();
            
            Log.i(TAG, "编辑面板已显示");
        } catch (Exception e) {
            Log.e(TAG, "显示编辑面板失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 隐藏编辑面板
     */
    public void hideEditPanel() {
        if (currentState == ViewState.HIDDEN || 
            currentState == ViewState.BUTTON_VISIBLE || 
            currentState == ViewState.PANEL_COLLAPSING) {
            return; // 已经隐藏或正在隐藏
        }
        
        try {
            // 保存当前便签
            saveCurrentNote();
            
            // 更新状态为收缩中
            currentState = ViewState.PANEL_COLLAPSING;
            
            // 移除编辑面板
            if (floatingEditPanelView.getParent() != null) {
                windowManager.removeView(floatingEditPanelView);
            }
            
            // 更新状态为只显示按钮
            currentState = ViewState.BUTTON_VISIBLE;
            saveState();
            
            Log.i(TAG, "编辑面板已隐藏");
        } catch (Exception e) {
            Log.e(TAG, "隐藏编辑面板失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 隐藏所有窗口
     */
    public void hideAllWindows() {
        if (currentState == ViewState.HIDDEN) {
            return; // 已经隐藏
        }
        
        try {
            // 移除编辑面板
            if (floatingEditPanelView.getParent() != null) {
                windowManager.removeView(floatingEditPanelView);
            }
            
            // 移除圆形按钮
            if (floatingButtonView.getParent() != null) {
                windowManager.removeView(floatingButtonView);
            }
            
            // 更新状态
            currentState = ViewState.HIDDEN;
            saveState();
            
            Log.i(TAG, "所有悬浮窗已隐藏");
        } catch (Exception e) {
            Log.e(TAG, "隐藏所有窗口失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 切换编辑面板显示状态
     */
    public void toggleEditPanel() {
        if (currentState == ViewState.PANEL_EXPANDED) {
            hideEditPanel();
        } else {
            showEditPanel();
        }
    }
    
    /**
     * 更新圆形按钮位置
     */
    public void updateButtonPosition(int x, int y) {
        buttonX = x;
        buttonY = y;
        
        if (floatingButtonParams != null && floatingButtonView.getParent() != null) {
            floatingButtonParams.x = x;
            floatingButtonParams.y = y;
            windowManager.updateViewLayout(floatingButtonView, floatingButtonParams);
            saveState();
        }
    }
    
    /**
     * 保存当前笔记
     */
    public void saveCurrentNote() {
        Log.i(TAG, "保存当前笔记");
        
        if (noteEditor != null && noteEditor.isModified()) {
            // 保存笔记，使用延迟同步策略
            noteEditor.saveNote(NoteEditor.SyncStrategy.DELAYED);
        }
    }
    
    /**
     * 加载指定笔记
     */
    public void loadNote(long noteId) {
        // TODO: 实现加载指定笔记的逻辑
        Log.i(TAG, "加载笔记: " + noteId);
        
        // 1. 从数据库获取笔记内容
        // 2. 更新编辑面板
        // 3. 显示编辑面板
    }
    
    /**
     * 检查窗口是否可见
     */
    public boolean isWindowVisible() {
        return currentState != ViewState.HIDDEN;
    }
    
    /**
     * 获取当前视图状态
     */
    public ViewState getCurrentState() {
        return currentState;
    }
    
    /**
     * 设置窗口位置偏好
     */
    public void setWindowPosition(WindowPosition position) {
        this.windowPosition = position;
        saveState();
        
        // 更新按钮位置
        updateButtonPositionByPreference();
    }
    
    /**
     * 根据位置偏好更新按钮位置
     */
    private void updateButtonPositionByPreference() {
        // TODO: 根据windowPosition更新按钮位置
        Log.i(TAG, "更新按钮位置: " + windowPosition);
    }
    
    /**
     * 保存状态到偏好设置
     */
    private void saveState() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(PREF_VISIBLE, currentState != ViewState.HIDDEN);
        editor.putString(PREF_STATE, currentState.name());
        editor.putString(PREF_POSITION, windowPosition.name());
        editor.putInt(PREF_BUTTON_X, buttonX);
        editor.putInt(PREF_BUTTON_Y, buttonY);
        editor.apply();
    }
    
    /**
     * 从偏好设置恢复状态
     */
    private void restoreState() {
        boolean visible = prefs.getBoolean(PREF_VISIBLE, false);
        String stateStr = prefs.getString(PREF_STATE, ViewState.HIDDEN.name());
        String positionStr = prefs.getString(PREF_POSITION, WindowPosition.BOTTOM_RIGHT.name());
        buttonX = prefs.getInt(PREF_BUTTON_X, 0);
        buttonY = prefs.getInt(PREF_BUTTON_Y, 0);
        
        try {
            currentState = ViewState.valueOf(stateStr);
        } catch (Exception e) {
            currentState = ViewState.HIDDEN;
        }
        
        try {
            windowPosition = WindowPosition.valueOf(positionStr);
        } catch (Exception e) {
            windowPosition = WindowPosition.BOTTOM_RIGHT;
        }
        
        Log.i(TAG, "恢复状态: visible=" + visible + ", state=" + currentState + ", position=" + windowPosition);
    }
    
    /**
     * 清理资源
     */
    public void cleanup() {
        try {
            // 隐藏所有窗口
            hideAllWindows();
            
            // 保存最终状态
            saveState();
            
            // 释放资源
            floatingButtonView = null;
            floatingEditPanelView = null;
            windowManager = null;
            
            Log.i(TAG, "资源已清理");
        } catch (Exception e) {
            Log.e(TAG, "清理资源失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * dp转px
     */
    private int dpToPx(int dp) {
        return (int) (dp * Resources.getSystem().getDisplayMetrics().density);
    }
    
    /**
     * px转dp
     */
    private int pxToDp(int px) {
        return (int) (px / Resources.getSystem().getDisplayMetrics().density);
    }
}