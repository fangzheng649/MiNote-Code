package net.micode.notes.tool;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

/**
 * 字数统计管理器，协调各类统计器
 * 体现高内聚原则，封装业务逻辑
 */
public class WordCountManager {
    private final List<WordCounter> mCounters;
    private final Handler mHandler;
    private final long mDebounceDelay;
    private Runnable mCountRunnable;
    
    /**
     * 统计结果监听器
     */
    public interface OnWordCountListener {
        void onWordCountUpdated(int count);
    }
    
    private OnWordCountListener mListener;
    
    public WordCountManager() {
        this(300); // 默认300ms防抖延迟
    }
    
    public WordCountManager(long debounceDelay) {
        mCounters = new ArrayList<>();
        mHandler = new Handler(Looper.getMainLooper());
        mDebounceDelay = debounceDelay;
        
        // 初始化统计器
        initCounters();
    }
    
    /**
     * 初始化统计器，可扩展添加更多统计类型
     */
    private void initCounters() {
        mCounters.add(new ChineseCharacterCounter());
        mCounters.add(new DigitCounter());
        mCounters.add(new EnglishWordCounter());
    }
    
    /**
     * 设置统计结果监听器
     */
    public void setOnWordCountListener(OnWordCountListener listener) {
        mListener = listener;
    }
    
    /**
     * 异步统计文本字数，带防抖机制
     */
    public void countWordsAsync(String text) {
        // 取消之前的任务
        if (mCountRunnable != null) {
            mHandler.removeCallbacks(mCountRunnable);
        }
        
        // 创建新任务
        final String finalText = text;
        mCountRunnable = new Runnable() {
            @Override
            public void run() {
                int totalCount = countWordsSync(finalText);
                if (mListener != null) {
                    mListener.onWordCountUpdated(totalCount);
                }
            }
        };
        
        // 延迟执行
        mHandler.postDelayed(mCountRunnable, mDebounceDelay);
    }
    
    /**
     * 同步统计文本字数
     */
    public int countWordsSync(String text) {
        int totalCount = 0;
        for (WordCounter counter : mCounters) {
            totalCount += counter.count(text);
        }
        return totalCount;
    }
    
    /**
     * 添加自定义统计器
     */
    public void addCounter(WordCounter counter) {
        mCounters.add(counter);
    }
    
    /**
     * 移除统计器
     */
    public void removeCounter(WordCounter counter) {
        mCounters.remove(counter);
    }
    
    /**
     * 重置统计器，清除缓存
     */
    public void reset() {
        for (WordCounter counter : mCounters) {
            if (counter instanceof AbstractWordCounter) {
                ((AbstractWordCounter) counter).reset();
            }
        }
    }
}
