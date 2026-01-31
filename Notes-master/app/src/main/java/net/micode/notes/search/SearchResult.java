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

/**
 * 搜索结果抽象基类，定义搜索结果的通用属性和行为
 * 遵循抽象、高内聚度、低耦合度、信息隐藏、代码重用原则
 */
public abstract class SearchResult {
    protected String mMatchText;      // 匹配的文本内容
    protected int mMatchCount;        // 匹配数量
    protected boolean mHasHighlights; // 是否包含高亮内容
    
    /**
     * 构造方法
     * @param matchText 匹配的文本内容
     */
    public SearchResult(String matchText) {
        this.mMatchText = matchText;
        this.mMatchCount = 0;
        this.mHasHighlights = false;
    }
    
    /**
     * 获取匹配的文本内容
     * @return 匹配的文本内容
     */
    public String getMatchText() {
        return mMatchText;
    }
    
    /**
     * 设置匹配的文本内容
     * @param matchText 匹配的文本内容
     */
    public void setMatchText(String matchText) {
        this.mMatchText = matchText;
    }
    
    /**
     * 获取匹配数量
     * @return 匹配数量
     */
    public int getMatchCount() {
        return mMatchCount;
    }
    
    /**
     * 设置匹配数量
     * @param matchCount 匹配数量
     */
    protected void setMatchCount(int matchCount) {
        this.mMatchCount = matchCount;
        this.mHasHighlights = matchCount > 0;
    }
    
    /**
     * 是否包含高亮内容
     * @return 是否包含高亮内容
     */
    public boolean hasHighlights() {
        return mHasHighlights;
    }
    
    /**
     * 清除高亮内容
     */
    public abstract void clearHighlights();
    
    /**
     * 获取带高亮效果的文本
     * @return 带高亮效果的文本
     */
    public abstract CharSequence getHighlightedText();
}