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

package net.micode.notes.model;

import android.text.Html;
import android.text.Spanned;

/**
 * 样式应用器，负责样式的应用和取消
 */
public class StyleApplicator {
    
    /**
     * 应用样式
     * @param text 要应用样式的文本
     * @param styleType 样式类型
     * @return 应用样式后的文本
     */
    public String applyStyle(String text, StyleType styleType) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        String tag = styleType.getTag();
        return "<" + tag + ">" + text + "</" + tag + ">";
    }
    
    /**
     * 移除样式
     * @param text 要移除样式的文本
     * @param styleType 样式类型
     * @return 移除样式后的文本
     */
    public String removeStyle(String text, StyleType styleType) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        String tag = styleType.getTag();
        String openTag = "<" + tag + ">";
        String closeTag = "</" + tag + ">";
        
        return text.replace(openTag, "").replace(closeTag, "");
    }
    
    /**
     * 切换样式（若已应用则移除，否则应用）
     * @param text 要切换样式的文本
     * @param styleType 样式类型
     * @return 切换样式后的文本
     */
    public String toggleStyle(String text, StyleType styleType) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        if (isStyleApplied(text, styleType)) {
            return removeStyle(text, styleType);
        } else {
            return applyStyle(text, styleType);
        }
    }
    
    /**
     * 检查样式是否已应用
     * @param text 要检查的文本
     * @param styleType 样式类型
     * @return 若已应用则返回true，否则返回false
     */
    public boolean isStyleApplied(String text, StyleType styleType) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        String tag = styleType.getTag();
        String openTag = "<" + tag + ">";
        String closeTag = "</" + tag + ">";
        
        // 检查文本中是否包含指定标签对
        // 这个方法能处理多重样式和嵌套标签的情况
        return text.contains(openTag) && text.contains(closeTag);
    }
    
    /**
     * 将HTML文本转换为Spanned对象，用于在EditText中显示
     * @param html HTML文本
     * @return Spanned对象
     */
    public Spanned fromHtml(String html) {
        if (html == null) {
            return Html.fromHtml("");
        }
        return Html.fromHtml(html);
    }
    
    /**
     * 将Spanned对象转换为HTML文本，用于保存
     * @param spanned Spanned对象
     * @return HTML文本
     */
    public String toHtml(Spanned spanned) {
        if (spanned == null) {
            return "";
        }
        
        // 使用Html.toHtml转换，然后移除所有换行符和不必要的标签
        String html = Html.toHtml(spanned);
        
        // 移除DOCTYPE声明
        html = html.replaceAll("<!DOCTYPE[^>]+>", "");
        // 移除html和body标签
        html = html.replaceAll("<html[^>]*>|<\\/html>|<body[^>]*>|<\\/body>", "");
        // 移除所有换行符、回车符和tab字符
        html = html.replaceAll("[\\n\\r\\t]", "");
        // 移除p标签，保留其内容
        html = html.replaceAll("<p[^>]*>(.*?)<\\/p>", "$1");
        // 移除br标签
        html = html.replaceAll("<br[^>]*>", "");
        // 移除&nbsp;实体
        html = html.replaceAll("&nbsp;", " ");
        // 移除多余的空格
        html = html.replaceAll(" +", " ");
        // 移除首尾空格
        html = html.trim();
        
        return html;
    }
}