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

/**
 * 便签编辑器抽象接口
 * 遵循抽象原则，隐藏具体实现细节
 */
public interface NoteEditor {
    
    /**
     * 同步策略枚举
     */
    enum SyncStrategy {
        IMMEDIATE,     // 立即同步 (内容变化时)
        DELAYED,       // 延迟同步 (定时或退出时)
        MANUAL         // 手动同步 (用户触发)
    }
    
    /**
     * 内容变化监听器接口
     */
    interface ContentChangeListener {
        void onContentChanged(NoteEditor editor);
        void onTitleChanged(NoteEditor editor);
    }
    
    /**
     * 保存监听器接口
     */
    interface SaveListener {
        void onSaveStarted(NoteEditor editor);
        void onSaveCompleted(NoteEditor editor, boolean success, long noteId);
        void onSaveFailed(NoteEditor editor, String error);
    }
    
    /**
     * 加载便签内容
     * @param noteId 便签ID，为0表示新建便签
     * @return 加载是否成功
     */
    boolean loadNote(long noteId);
    
    /**
     * 保存便签内容
     * @param syncStrategy 同步策略
     * @return 保存是否成功
     */
    boolean saveNote(SyncStrategy syncStrategy);
    
    /**
     * 获取便签标题
     */
    String getTitle();
    
    /**
     * 设置便签标题
     */
    void setTitle(String title);
    
    /**
     * 获取便签内容
     */
    String getContent();
    
    /**
     * 设置便签内容
     */
    void setContent(String content);
    
    /**
     * 获取当前便签ID
     */
    long getCurrentNoteId();
    
    /**
     * 检查内容是否已修改
     */
    boolean isModified();
    
    /**
     * 重置修改状态
     */
    void resetModifiedStatus();
    
    /**
     * 注册内容变化监听器
     */
    void registerContentChangeListener(ContentChangeListener listener);
    
    /**
     * 取消注册内容变化监听器
     */
    void unregisterContentChangeListener(ContentChangeListener listener);
    
    /**
     * 注册保存监听器
     */
    void registerSaveListener(SaveListener listener);
    
    /**
     * 取消注册保存监听器
     */
    void unregisterSaveListener(SaveListener listener);
    
    /**
     * 关闭编辑器，释放资源
     */
    void close();
}