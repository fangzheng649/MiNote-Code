package net.micode.notes.tool;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 中文字符统计器
 * 体现高内聚原则，只负责中文字符统计
 */
public class ChineseCharacterCounter extends AbstractWordCounter {
    private static final String CHINESE_PATTERN = "[\\u4e00-\\u9fa5]";
    private final Pattern mPattern;
    
    public ChineseCharacterCounter() {
        mPattern = Pattern.compile(CHINESE_PATTERN);
    }
    
    @Override
    protected int doCount(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        
        Matcher matcher = mPattern.matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }
}
