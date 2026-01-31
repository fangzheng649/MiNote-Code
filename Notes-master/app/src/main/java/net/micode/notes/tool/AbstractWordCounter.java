package net.micode.notes.tool;

/**
 * 抽象统计类，提供基础功能
 * 体现代码重用原则，封装公共逻辑
 */
public abstract class AbstractWordCounter implements WordCounter {
    // 缓存机制，避免重复计算
    protected String mLastText;
    protected int mLastCount;
    
    @Override
    public int count(String text) {
        // 缓存检查，优化性能
        if (text != null && text.equals(mLastText)) {
            return mLastCount;
        }
        
        int result = doCount(text);
        mLastText = text;
        mLastCount = result;
        return result;
    }
    
    /**
     * 重置缓存
     */
    public void reset() {
        mLastText = null;
        mLastCount = 0;
    }
    
    /**
     * 子类实现具体统计逻辑
     */
    protected abstract int doCount(String text);
}
