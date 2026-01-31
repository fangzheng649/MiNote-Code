package net.micode.notes.search;

import android.text.SpannableString;
import android.util.Log;

import net.micode.notes.search.HighlightUtils.MatchResult;

import java.util.ArrayList;
import java.util.List;

/**
 * 便签内部搜索管理器，实现便签内容的搜索、高亮和跳转功能
 * 遵循抽象、高内聚、低耦合原则，通过接口与外部通信
 */
public class InNoteSearchManager {
    private static final String TAG = "InNoteSearchManager";
    
    // 搜索位置状态数据结构
    public static class SearchPosition {
        public int currentIndex; // 当前匹配位置索引
        public int totalMatches; // 总匹配数量
        public int startPos; // 当前匹配的起始位置
        public int endPos; // 当前匹配的结束位置
        
        public SearchPosition() {
            reset();
        }
        
        public void reset() {
            currentIndex = -1;
            totalMatches = 0;
            startPos = -1;
            endPos = -1;
        }
        
        @Override
        public String toString() {
            return "SearchPosition{currentIndex=" + currentIndex + ", totalMatches=" + totalMatches + ", startPos=" + startPos + ", endPos=" + endPos + "}";
        }
    }
    
    /**
     * 搜索位置监听器接口
     */
    public interface OnSearchPositionListener {
        /**
         * 搜索结果更新时调用
         * @param totalMatches 总匹配数量
         */
        void onSearchResultsUpdated(int totalMatches);
        
        /**
         * 搜索位置变化时调用
         * @param position 当前搜索位置信息
         */
        void onSearchPositionChanged(SearchPosition position);
        
        /**
         * 未找到匹配结果时调用
         */
        void onNoMatchesFound();
    }
    
    private String mTextContent;
    private String mSearchQuery;
    private List<MatchResult> mMatchResults;
    private SearchPosition mCurrentPosition;
    private OnSearchPositionListener mOnSearchPositionListener;
    
    public InNoteSearchManager() {
        mMatchResults = new ArrayList<>();
        mCurrentPosition = new SearchPosition();
    }
    
    /**
     * 设置搜索位置监听器
     * @param listener 监听器实例
     */
    public void setOnSearchPositionListener(OnSearchPositionListener listener) {
        mOnSearchPositionListener = listener;
    }
    
    /**
     * 设置要搜索的文本内容
     * @param text 文本内容
     */
    public void setTextContent(String text) {
        mTextContent = text;
        // 文本内容变化时，重新搜索
        if (!isEmpty(mSearchQuery)) {
            search(mSearchQuery);
        }
    }
    
    /**
     * 执行搜索
     * @param query 搜索关键词
     */
    public void search(String query) {
        mSearchQuery = query;
        mCurrentPosition.reset();
        mMatchResults.clear();
        
        if (isEmpty(mTextContent) || isEmpty(query)) {
            notifyNoMatchesFound();
            return;
        }
        
        // 查找所有匹配结果
        mMatchResults = HighlightUtils.findAllMatches(mTextContent, query);
        mCurrentPosition.totalMatches = mMatchResults.size();
        
        if (mCurrentPosition.totalMatches > 0) {
            // 找到匹配结果，默认定位到第一个
            moveToPosition(0);
            notifySearchResultsUpdated();
        } else {
            // 未找到匹配结果
            notifyNoMatchesFound();
        }
    }
    
    /**
     * 查找下一处匹配位置
     */
    public void findNext() {
        if (mCurrentPosition.totalMatches == 0) {
            return;
        }
        
        // 循环查找：到达末尾后回到开头
        int nextIndex = (mCurrentPosition.currentIndex + 1) % mCurrentPosition.totalMatches;
        moveToPosition(nextIndex);
    }
    
    /**
     * 查找上一处匹配位置
     */
    public void findPrevious() {
        if (mCurrentPosition.totalMatches == 0) {
            return;
        }
        
        // 循环查找：到达开头后回到末尾
        int prevIndex = mCurrentPosition.currentIndex - 1;
        if (prevIndex < 0) {
            prevIndex = mCurrentPosition.totalMatches - 1;
        }
        moveToPosition(prevIndex);
    }
    
    /**
     * 移动到指定匹配位置
     * @param index 匹配位置索引
     */
    private void moveToPosition(int index) {
        if (index < 0 || index >= mCurrentPosition.totalMatches) {
            return;
        }
        
        mCurrentPosition.currentIndex = index;
        MatchResult match = mMatchResults.get(index);
        mCurrentPosition.startPos = match.start;
        mCurrentPosition.endPos = match.end;
        
        notifySearchPositionChanged();
    }
    
    /**
     * 获取带高亮效果的文本
     * @return 带高亮效果的SpannableString
     */
    public SpannableString getHighlightedText() {
        return HighlightUtils.getHighlightedText(mTextContent, mMatchResults);
    }
    
    /**
     * 获取当前搜索位置信息
     * @return 当前搜索位置
     */
    public SearchPosition getCurrentPosition() {
        return mCurrentPosition;
    }
    
    /**
     * 重置搜索状态
     */
    public void reset() {
        mSearchQuery = "";
        mMatchResults.clear();
        mCurrentPosition.reset();
        notifyNoMatchesFound();
    }
    
    /**
     * 通知搜索结果更新
     */
    private void notifySearchResultsUpdated() {
        if (mOnSearchPositionListener != null) {
            mOnSearchPositionListener.onSearchResultsUpdated(mCurrentPosition.totalMatches);
        }
    }
    
    /**
     * 通知搜索位置变化
     */
    private void notifySearchPositionChanged() {
        if (mOnSearchPositionListener != null) {
            mOnSearchPositionListener.onSearchPositionChanged(mCurrentPosition);
        }
    }
    
    /**
     * 通知未找到匹配结果
     */
    private void notifyNoMatchesFound() {
        if (mOnSearchPositionListener != null) {
            mOnSearchPositionListener.onNoMatchesFound();
        }
    }
    
    /**
     * 检查字符串是否为空
     * @param str 字符串
     * @return 是否为空
     */
    private boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }
}