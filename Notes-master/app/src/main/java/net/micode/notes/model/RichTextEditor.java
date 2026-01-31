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

import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.widget.EditText;

/**
 * 富文本编辑器，负责协调各组件完成富文本编辑功能
 */
public class RichTextEditor {
    
    /**
     * 内容变化监听器接口
     */
    public interface OnContentChangedListener {
        /**
         * 当内容变化时调用
         * @param content 变化后的内容
         */
        void onContentChanged(String content);
    }
    
    private EditText mEditText;
    private StyleApplicator mStyleApplicator;
    private OnContentChangedListener mListener;
    
    /**
     * 构造方法
     * @param editText 关联的EditText
     */
    public RichTextEditor(EditText editText) {
        mEditText = editText;
        mStyleApplicator = new StyleApplicator();
    }
    
    /**
     * 设置内容变化监听器
     * @param listener 监听器
     */
    public void setOnContentChangedListener(OnContentChangedListener listener) {
        mListener = listener;
    }
    
    /**
     * 应用样式
     * @param styleType 样式类型
     */
    public void applyStyle(StyleType styleType) {
        toggleStyle(styleType);
    }
    
    /**
     * 移除样式
     * @param styleType 样式类型
     */
    public void removeStyle(StyleType styleType) {
        toggleStyle(styleType);
    }
    
    /**
     * 切换样式（若已应用则移除，否则应用）
     * @param styleType 样式类型
     */
    public void toggleStyle(StyleType styleType) {
        EditText editText = mEditText;
        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        
        if (start == end) {
            // 没有选中文本，不处理
            return;
        }
        
        // 直接操作Spanned对象，不转换为HTML
        Spannable spannable = editText.getText();
        
        // 检查当前选中区域是否已应用该样式
        boolean isApplied = isStyleApplied(styleType);
        
        // 根据样式类型应用或移除样式
        android.text.style.CharacterStyle[] stylesToRemove = null;
        android.text.style.CharacterStyle styleToAdd = null;
        
        switch (styleType) {
            case BOLD:
                stylesToRemove = spannable.getSpans(start, end, android.text.style.StyleSpan.class);
                for (android.text.style.CharacterStyle style : stylesToRemove) {
                    if (((android.text.style.StyleSpan) style).getStyle() == android.graphics.Typeface.BOLD) {
                        spannable.removeSpan(style);
                    }
                }
                if (!isApplied) {
                    styleToAdd = new android.text.style.StyleSpan(android.graphics.Typeface.BOLD);
                }
                break;
            case ITALIC:
                stylesToRemove = spannable.getSpans(start, end, android.text.style.StyleSpan.class);
                for (android.text.style.CharacterStyle style : stylesToRemove) {
                    if (((android.text.style.StyleSpan) style).getStyle() == android.graphics.Typeface.ITALIC) {
                        spannable.removeSpan(style);
                    }
                }
                if (!isApplied) {
                    styleToAdd = new android.text.style.StyleSpan(android.graphics.Typeface.ITALIC);
                }
                break;
            case UNDERLINE:
                stylesToRemove = spannable.getSpans(start, end, android.text.style.UnderlineSpan.class);
                for (android.text.style.CharacterStyle style : stylesToRemove) {
                    spannable.removeSpan(style);
                }
                if (!isApplied) {
                    styleToAdd = new android.text.style.UnderlineSpan();
                }
                break;
            case STRIKETHROUGH:
                stylesToRemove = spannable.getSpans(start, end, android.text.style.StrikethroughSpan.class);
                for (android.text.style.CharacterStyle style : stylesToRemove) {
                    spannable.removeSpan(style);
                }
                if (!isApplied) {
                    styleToAdd = new android.text.style.StrikethroughSpan();
                }
                break;
        }
        
        // 添加新样式
        if (styleToAdd != null) {
            spannable.setSpan(styleToAdd, start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        
        // 通知内容变化
        if (mListener != null) {
            mListener.onContentChanged(getContent());
        }
    }
    
    /**
     * 检查样式是否已应用于选中的文本
     * @param styleType 样式类型
     * @return 若已应用则返回true，否则返回false
     */
    public boolean isStyleApplied(StyleType styleType) {
        int start = mEditText.getSelectionStart();
        int end = mEditText.getSelectionEnd();
        
        if (start == end) {
            // 没有选中文本，返回false
            return false;
        }
        
        // 获取选中的Spanned文本
        Spanned spannable = mEditText.getText();
        
        switch (styleType) {
            case BOLD:
                // 检查是否有BOLD样式应用于选中区域
                android.text.style.StyleSpan[] boldSpans = spannable.getSpans(start, end, android.text.style.StyleSpan.class);
                for (android.text.style.StyleSpan span : boldSpans) {
                    if (span.getStyle() == android.graphics.Typeface.BOLD) {
                        // 检查span是否完全覆盖选中区域
                        int spanStart = spannable.getSpanStart(span);
                        int spanEnd = spannable.getSpanEnd(span);
                        if (spanStart <= start && spanEnd >= end) {
                            return true;
                        }
                    }
                }
                break;
            case ITALIC:
                // 检查是否有ITALIC样式应用于选中区域
                android.text.style.StyleSpan[] italicSpans = spannable.getSpans(start, end, android.text.style.StyleSpan.class);
                for (android.text.style.StyleSpan span : italicSpans) {
                    if (span.getStyle() == android.graphics.Typeface.ITALIC) {
                        // 检查span是否完全覆盖选中区域
                        int spanStart = spannable.getSpanStart(span);
                        int spanEnd = spannable.getSpanEnd(span);
                        if (spanStart <= start && spanEnd >= end) {
                            return true;
                        }
                    }
                }
                break;
            case UNDERLINE:
                // 检查是否有UNDERLINE样式应用于选中区域
                android.text.style.UnderlineSpan[] underlineSpans = spannable.getSpans(start, end, android.text.style.UnderlineSpan.class);
                for (android.text.style.UnderlineSpan span : underlineSpans) {
                    // 检查span是否完全覆盖选中区域
                    int spanStart = spannable.getSpanStart(span);
                    int spanEnd = spannable.getSpanEnd(span);
                    if (spanStart <= start && spanEnd >= end) {
                        return true;
                    }
                }
                break;
            case STRIKETHROUGH:
                // 检查是否有STRIKETHROUGH样式应用于选中区域
                android.text.style.StrikethroughSpan[] strikeSpans = spannable.getSpans(start, end, android.text.style.StrikethroughSpan.class);
                for (android.text.style.StrikethroughSpan span : strikeSpans) {
                    // 检查span是否完全覆盖选中区域
                    int spanStart = spannable.getSpanStart(span);
                    int spanEnd = spannable.getSpanEnd(span);
                    if (spanStart <= start && spanEnd >= end) {
                        return true;
                    }
                }
                break;
        }
        
        return false;
    }
    
    /**
     * 获取当前选中的文本
     * @return 选中的文本
     */
    public String getSelectedText() {
        int start = mEditText.getSelectionStart();
        int end = mEditText.getSelectionEnd();
        
        if (start == end) {
            return "";
        }
        
        CharSequence selectedText = mEditText.getText().subSequence(start, end);
        return mStyleApplicator.toHtml((Spanned) selectedText);
    }
    
    /**
     * 设置编辑器内容
     * @param content 内容（HTML格式）
     */
    public void setContent(String content) {
        if (TextUtils.isEmpty(content)) {
            mEditText.setText("");
            return;
        }
        
        Spanned spanned = mStyleApplicator.fromHtml(content);
        mEditText.setText(spanned);
    }
    
    /**
     * 获取编辑器内容
     * @return 内容（HTML格式）
     */
    public String getContent() {
        return mStyleApplicator.toHtml((Spanned) mEditText.getText());
    }
}