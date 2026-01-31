package net.micode.notes.search;

import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 高亮工具类，用于处理文本高亮功能
 * 遵循抽象、高内聚、低耦合原则，提供静态方法供外部调用
 */
public class HighlightUtils {
    private static final String TAG = "HighlightUtils";
    
    // 高亮颜色：蓝色
    public static final int HIGHLIGHT_COLOR = 0xFF007AFF;
    
    /**
     * 匹配结果数据结构，封装匹配的起始和结束位置
     */
    public static class MatchResult {
        public int start;
        public int end;
        
        public MatchResult(int start, int end) {
            this.start = start;
            this.end = end;
        }
        
        @Override
        public String toString() {
            return "MatchResult{start=" + start + ", end=" + end + "}";
        }
    }
    
    /**
     * 获取带高亮效果的文本
     * @param text 原始文本
     * @param query 搜索关键词
     * @return 带高亮效果的SpannableString
     */
    public static SpannableString getHighlightedText(String text, String query) {
        if (text == null || query == null || query.trim().isEmpty()) {
            return new SpannableString(text == null ? "" : text);
        }
        
        // 查找所有匹配位置
        List<MatchResult> matches = findAllMatches(text, query);
        return getHighlightedText(text, matches);
    }
    
    /**
     * 获取带高亮效果的文本
     * @param text 原始文本
     * @param matches 匹配结果列表
     * @return 带高亮效果的SpannableString
     */
    public static SpannableString getHighlightedText(String text, List<MatchResult> matches) {
        if (text == null) {
            text = "";
        }
        
        SpannableString spannable = new SpannableString(text);
        
        if (matches != null && !matches.isEmpty()) {
            for (MatchResult match : matches) {
                // 确保匹配位置有效
                if (match.start >= 0 && match.end <= text.length() && match.start < match.end) {
                    spannable.setSpan(
                            new ForegroundColorSpan(HIGHLIGHT_COLOR),
                            match.start,
                            match.end,
                            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                    );
                }
            }
        }
        
        return spannable;
    }
    
    /**
     * 查找文本中所有匹配的位置
     * @param text 原始文本
     * @param query 搜索关键词
     * @return 匹配结果列表
     */
    public static List<MatchResult> findAllMatches(String text, String query) {
        List<MatchResult> matches = new ArrayList<>();
        
        if (text == null || query == null || query.trim().isEmpty()) {
            return matches;
        }
        
        try {
            // 编译正则表达式，忽略大小写
            Pattern pattern = compilePattern(query);
            Matcher matcher = getMatcher(text, pattern);
            
            // 查找所有匹配项
            while (matcher.find()) {
                matches.add(new MatchResult(matcher.start(), matcher.end()));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error finding matches: " + e.getMessage());
        }
        
        return matches;
    }
    
    /**
     * 编译正则表达式
     * @param query 搜索关键词
     * @return 编译后的Pattern对象
     */
    private static Pattern compilePattern(String query) {
        // 转义特殊字符，确保正则表达式安全
        String escapedQuery = Pattern.quote(query);
        // 忽略大小写
        return Pattern.compile(escapedQuery, Pattern.CASE_INSENSITIVE);
    }
    
    /**
     * 获取Matcher对象
     * @param text 原始文本
     * @param pattern 编译后的Pattern对象
     * @return Matcher对象
     */
    private static Matcher getMatcher(String text, Pattern pattern) {
        return pattern.matcher(text);
    }
}