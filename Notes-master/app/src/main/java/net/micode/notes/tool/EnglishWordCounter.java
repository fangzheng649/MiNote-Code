package net.micode.notes.tool;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 英文单词统计器
 * 体现高内聚原则，只负责英文单词统计
 * 标准英文单词为前后是空格或者标点符号的连续英文字符串
 */
public class EnglishWordCounter extends AbstractWordCounter {
    // 匹配单词边界的英文单词，使用\b匹配单词边界
    private static final String ENGLISH_WORD_PATTERN = "\\b[a-zA-Z]+\\b";
    private final Pattern mPattern;
    
    public EnglishWordCounter() {
        mPattern = Pattern.compile(ENGLISH_WORD_PATTERN);
    }
    
    @Override
    protected int doCount(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        
        Matcher matcher = mPattern.matcher(text);
        int count = 0;
        while (matcher.find()) {
            // 匹配到的就是完整的英文单词
            count++;
        }
        return count;
    }
}
