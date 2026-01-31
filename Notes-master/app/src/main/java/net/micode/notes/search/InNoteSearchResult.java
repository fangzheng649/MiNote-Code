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
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 便签内部搜索结果类，用于表示便签内部搜索的结果
 * 包含当前匹配位置、总匹配数、当前匹配索引等信息
 * 遵循抽象、高内聚度、低耦合度、信息隐藏、代码重用原则
 */
public class InNoteSearchResult extends SearchResult {
    private static final String TAG = "InNoteSearchResult";
    
    private String mFullContent;      // 完整的便签内容
    private List<HighlightUtils.MatchResult> mMatchResults; // 所有匹配结果
    private int mCurrentMatchIndex;   // 当前匹配索引
    private int mCurrentStartPos;     // 当前匹配起始位置
    private int mCurrentEndPos;       // 当前匹配结束位置
    private SpannableString mHighlightedContent; // 带高亮效果的完整内容
    
    /**
     * 构造方法
     * @param fullContent 完整的便签内容
     * @param matchText 匹配的文本内容
     */
    public InNoteSearchResult(String fullContent, String matchText) {
        super(matchText);
        this.mFullContent = fullContent;
        this.mMatchResults = new ArrayList<>();
        this.mCurrentMatchIndex = -1;
        this.mCurrentStartPos = -1;
        this.mCurrentEndPos = -1;
        this.mHighlightedContent = null;
        
        // 初始化匹配数量
        setMatchCount(0);
    }
    
    /**
     * 获取完整的便签内容
     * @return 完整的便签内容
     */
    public String getFullContent() {
        return mFullContent;
    }
    
    /**
     * 设置完整的便签内容
     * @param fullContent 完整的便签内容
     */
    public void setFullContent(String fullContent) {
        this.mFullContent = fullContent;
        this.mHighlightedContent = null;
        clearMatchResults();
    }
    
    /**
     * 获取所有匹配结果
     * @return 所有匹配结果
     */
    public List<HighlightUtils.MatchResult> getMatchResults() {
        return mMatchResults;
    }
    
    /**
     * 设置匹配结果
     * @param matchResults 匹配结果列表
     */
    public void setMatchResults(List<HighlightUtils.MatchResult> matchResults) {
        this.mMatchResults.clear();
        if (matchResults != null) {
            this.mMatchResults.addAll(matchResults);
        }
        setMatchCount(this.mMatchResults.size());
        resetCurrentMatchIndex();
        
        // 清除之前的高亮效果，以便重新生成
        this.mHighlightedContent = null;
    }
    
    /**
     * 清除匹配结果
     */
    public void clearMatchResults() {
        this.mMatchResults.clear();
        setMatchCount(0);
        resetCurrentMatchIndex();
        
        // 清除之前的高亮效果
        this.mHighlightedContent = null;
    }
    
    /**
     * 获取当前匹配索引
     * @return 当前匹配索引
     */
    public int getCurrentMatchIndex() {
        return mCurrentMatchIndex;
    }
    
    /**
     * 获取当前匹配起始位置
     * @return 当前匹配起始位置
     */
    public int getCurrentStartPos() {
        return mCurrentStartPos;
    }
    
    /**
     * 获取当前匹配结束位置
     * @return 当前匹配结束位置
     */
    public int getCurrentEndPos() {
        return mCurrentEndPos;
    }
    
    /**
     * 重置当前匹配索引
     */
    public void resetCurrentMatchIndex() {
        this.mCurrentMatchIndex = -1;
        this.mCurrentStartPos = -1;
        this.mCurrentEndPos = -1;
    }
    
    /**
     * 查找下一处匹配位置
     * @return 是否找到下一处匹配
     */
    public boolean findNext() {
        if (mMatchResults.isEmpty()) {
            return false;
        }
        
        // 循环查找：到达末尾后回到开头
        mCurrentMatchIndex = (mCurrentMatchIndex + 1) % mMatchResults.size();
        updateCurrentMatchPosition();
        return true;
    }
    
    /**
     * 查找上一处匹配位置
     * @return 是否找到上一处匹配
     */
    public boolean findPrevious() {
        if (mMatchResults.isEmpty()) {
            return false;
        }
        
        // 循环查找：到达开头后回到末尾
        mCurrentMatchIndex--;
        if (mCurrentMatchIndex < 0) {
            mCurrentMatchIndex = mMatchResults.size() - 1;
        }
        updateCurrentMatchPosition();
        return true;
    }
    
    /**
     * 更新当前匹配位置信息
     */
    private void updateCurrentMatchPosition() {
        if (mCurrentMatchIndex >= 0 && mCurrentMatchIndex < mMatchResults.size()) {
            HighlightUtils.MatchResult match = mMatchResults.get(mCurrentMatchIndex);
            mCurrentStartPos = match.start;
            mCurrentEndPos = match.end;
            Log.d(TAG, "Current match position updated: " + mCurrentStartPos + "-" + mCurrentEndPos);
        } else {
            mCurrentStartPos = -1;
            mCurrentEndPos = -1;
            Log.d(TAG, "No current match position");
        }
    }
    
    /**
     * 清除高亮内容
     */
    @Override
    public void clearHighlights() {
        mHighlightedContent = null;
        clearMatchResults();
    }
    
    /**
     * 获取带高亮效果的文本
     * @return 带高亮效果的文本
     */
    @Override
    public CharSequence getHighlightedText() {
        if (mHighlightedContent == null) {
            // 如果没有高亮效果，返回原始内容
            mHighlightedContent = new SpannableString(mFullContent);
            if (hasHighlights()) {
                // 如果需要高亮，使用HighlightUtils生成高亮效果
                mHighlightedContent = HighlightUtils.getHighlightedText(mFullContent, mMatchResults);
            }
        }
        return mHighlightedContent;
    }
    
    /**
     * 设置匹配数量
     * @param matchCount 匹配数量
     */
    public void setMatchCount(int matchCount) {
        super.setMatchCount(matchCount);
        // 清除之前的高亮效果，以便重新生成
        mHighlightedContent = null;
    }
    
    /**
     * 设置匹配文本
     * @param matchText 匹配文本
     */
    @Override
    public void setMatchText(String matchText) {
        super.setMatchText(matchText);
        clearMatchResults();
    }
}