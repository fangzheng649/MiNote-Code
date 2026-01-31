package net.micode.notes.tool;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 数字统计器
 * 体现高内聚原则，只负责数字统计
 */
public class DigitCounter extends AbstractWordCounter {
    private static final String DIGIT_PATTERN = "\\d";
    private final Pattern mPattern;
    
    public DigitCounter() {
        mPattern = Pattern.compile(DIGIT_PATTERN);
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
