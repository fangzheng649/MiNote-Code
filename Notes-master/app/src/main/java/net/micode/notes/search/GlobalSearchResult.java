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

package net.micode.notes.search;

import android.text.SpannableString;

/**
 * 全局搜索结果类，用于表示全局搜索的结果
 * 包含便签的ID、标题、内容片段等信息
 * 遵循抽象、高内聚度、低耦合度、信息隐藏、代码重用原则
 */
public class GlobalSearchResult extends SearchResult {
    private long mNoteId;            // 便签ID
    private String mNoteTitle;       // 便签标题
    private String mNoteContent;     // 便签内容片段
    private boolean mMatchInTitle;   // 是否在标题中匹配
    private SpannableString mHighlightedTitle; // 带高亮效果的标题
    private SpannableString mHighlightedContent; // 带高亮效果的内容片段
    
    /**
     * 构造方法
     * @param noteId 便签ID
     * @param noteTitle 便签标题
     * @param noteContent 便签内容片段
     * @param matchInTitle 是否在标题中匹配
     * @param matchText 匹配的文本内容
     */
    public GlobalSearchResult(long noteId, String noteTitle, String noteContent, 
                              boolean matchInTitle, String matchText) {
        super(matchText);
        this.mNoteId = noteId;
        this.mNoteTitle = noteTitle;
        this.mNoteContent = noteContent;
        this.mMatchInTitle = matchInTitle;
        this.mHighlightedTitle = null;
        this.mHighlightedContent = null;
        
        // 初始化匹配数量
        setMatchCount(0);
    }
    
    /**
     * 获取便签ID
     * @return 便签ID
     */
    public long getNoteId() {
        return mNoteId;
    }
    
    /**
     * 设置便签ID
     * @param noteId 便签ID
     */
    public void setNoteId(long noteId) {
        this.mNoteId = noteId;
    }
    
    /**
     * 获取便签标题
     * @return 便签标题
     */
    public String getNoteTitle() {
        return mNoteTitle;
    }
    
    /**
     * 设置便签标题
     * @param noteTitle 便签标题
     */
    public void setNoteTitle(String noteTitle) {
        this.mNoteTitle = noteTitle;
        this.mHighlightedTitle = null;
    }
    
    /**
     * 获取便签内容片段
     * @return 便签内容片段
     */
    public String getNoteContent() {
        return mNoteContent;
    }
    
    /**
     * 设置便签内容片段
     * @param noteContent 便签内容片段
     */
    public void setNoteContent(String noteContent) {
        this.mNoteContent = noteContent;
        this.mHighlightedContent = null;
    }
    
    /**
     * 是否在标题中匹配
     * @return 是否在标题中匹配
     */
    public boolean isMatchInTitle() {
        return mMatchInTitle;
    }
    
    /**
     * 设置是否在标题中匹配
     * @param matchInTitle 是否在标题中匹配
     */
    public void setMatchInTitle(boolean matchInTitle) {
        this.mMatchInTitle = matchInTitle;
    }
    
    /**
     * 获取带高亮效果的标题
     * @return 带高亮效果的标题
     */
    public CharSequence getHighlightedTitle() {
        if (mHighlightedTitle == null) {
            // 如果没有高亮效果，返回原始标题
            mHighlightedTitle = new SpannableString(mNoteTitle);
            if (hasHighlights() && mMatchInTitle) {
                // 如果需要高亮，使用HighlightUtils生成高亮效果
                mHighlightedTitle = HighlightUtils.getHighlightedText(mNoteTitle, getMatchText());
            }
        }
        return mHighlightedTitle;
    }
    
    /**
     * 获取带高亮效果的内容片段
     * @return 带高亮效果的内容片段
     */
    public CharSequence getHighlightedContent() {
        if (mHighlightedContent == null) {
            // 如果没有高亮效果，返回原始内容片段
            mHighlightedContent = new SpannableString(mNoteContent);
            if (hasHighlights() && !mMatchInTitle) {
                // 如果需要高亮，使用HighlightUtils生成高亮效果
                mHighlightedContent = HighlightUtils.getHighlightedText(mNoteContent, getMatchText());
            }
        }
        return mHighlightedContent;
    }
    
    /**
     * 清除高亮内容
     */
    @Override
    public void clearHighlights() {
        mHighlightedTitle = null;
        mHighlightedContent = null;
        setMatchCount(0);
    }
    
    /**
     * 获取带高亮效果的文本
     * @return 带高亮效果的文本
     */
    @Override
    public CharSequence getHighlightedText() {
        if (mMatchInTitle) {
            return getHighlightedTitle();
        } else {
            return getHighlightedContent();
        }
    }
    
    /**
     * 设置匹配数量
     * @param matchCount 匹配数量
     */
    public void setMatchCount(int matchCount) {
        super.setMatchCount(matchCount);
        // 清除之前的高亮效果，以便重新生成
        mHighlightedTitle = null;
        mHighlightedContent = null;
    }
}