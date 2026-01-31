package net.micode.notes.tool;

/**
 * 字数统计核心接口，定义统计行为
 * 体现抽象原则，隐藏具体实现
 */
public interface WordCounter {
    /**
     * 统计文本字数
     * @param text 要统计的文本
     * @return 统计结果
     */
    int count(String text);
}
