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

package net.micode.notes.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupWindow;

import net.micode.notes.R;
import net.micode.notes.model.RichTextEditor;
import net.micode.notes.model.StyleType;

/**
 * 浮动样式菜单，用于显示和处理富文本样式选项
 */
public class FloatingStyleMenu extends PopupWindow {
    
    /**
     * 样式选择监听器接口
     */
    public interface OnStyleSelectedListener {
        /**
         * 当样式被选择时调用
         * @param styleType 选中的样式类型
         */
        void onStyleSelected(StyleType styleType);
    }
    
    private Context mContext;
    private LinearLayout mContainer;
    private Button mBtnBold;
    private Button mBtnItalic;
    private Button mBtnUnderline;
    private Button mBtnStrikethrough;
    private OnStyleSelectedListener mListener;
    
    /**
     * 构造方法
     * @param context 上下文
     */
    public FloatingStyleMenu(Context context) {
        super(context);
        mContext = context;
        init();
    }
    
    /**
     * 构造方法
     * @param context 上下文
     * @param attrs 属性集
     */
    public FloatingStyleMenu(Context context, AttributeSet attrs) {
        super(context, attrs);
        mContext = context;
        init();
    }
    
    /**
     * 初始化方法
     */
    private void init() {
        // 加载布局
        View view = LayoutInflater.from(mContext).inflate(R.layout.floating_style_menu, null);
        setContentView(view);
        
        // 设置宽高
        setWidth(ViewGroup.LayoutParams.WRAP_CONTENT);
        setHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
        
        // 设置可聚焦
        setFocusable(true);
        
        // 设置背景为透明
        setBackgroundDrawable(null);
        
        // 设置外部可点击
        setOutsideTouchable(true);
        
        // 初始化控件
        mContainer = view.findViewById(R.id.floating_menu_container);
        mBtnBold = view.findViewById(R.id.btn_bold);
        mBtnItalic = view.findViewById(R.id.btn_italic);
        mBtnUnderline = view.findViewById(R.id.btn_underline);
        mBtnStrikethrough = view.findViewById(R.id.btn_strikethrough);
        
        // 设置点击事件
        mBtnBold.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onStyleSelected(StyleType.BOLD);
                }
            }
        });
        
        mBtnItalic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onStyleSelected(StyleType.ITALIC);
                }
            }
        });
        
        mBtnUnderline.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onStyleSelected(StyleType.UNDERLINE);
                }
            }
        });
        
        mBtnStrikethrough.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onStyleSelected(StyleType.STRIKETHROUGH);
                }
            }
        });
    }
    
    /**
     * 设置样式选择监听器
     * @param listener 监听器
     */
    public void setOnStyleSelectedListener(OnStyleSelectedListener listener) {
        mListener = listener;
    }
    
    /**
     * 显示菜单
     * @param anchorView 锚点视图
     * @param x 相对锚点的X坐标
     * @param y 相对锚点的Y坐标
     */
    public void show(View anchorView, int x, int y) {
        showAsDropDown(anchorView, x, y);
    }
    
    /**
     * 更新菜单位置
     * @param anchorView 锚点视图
     * @param x 相对锚点的X坐标
     * @param y 相对锚点的Y坐标
     */
    public void updatePosition(View anchorView, int x, int y) {
        update(anchorView, x, y, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    
    /**
     * 更新按钮状态
     * @param editor 富文本编辑器
     */
    public void updateButtonStates(RichTextEditor editor) {
        // 检查每个样式是否已应用，并更新对应的按钮状态
        boolean isBoldApplied = editor.isStyleApplied(StyleType.BOLD);
        boolean isItalicApplied = editor.isStyleApplied(StyleType.ITALIC);
        boolean isUnderlineApplied = editor.isStyleApplied(StyleType.UNDERLINE);
        boolean isStrikethroughApplied = editor.isStyleApplied(StyleType.STRIKETHROUGH);
        
        mBtnBold.setSelected(isBoldApplied);
        mBtnItalic.setSelected(isItalicApplied);
        mBtnUnderline.setSelected(isUnderlineApplied);
        mBtnStrikethrough.setSelected(isStrikethroughApplied);
    }
    
    /**
     * 重置按钮状态
     */
    private void resetButtonStates() {
        mBtnBold.setSelected(false);
        mBtnItalic.setSelected(false);
        mBtnUnderline.setSelected(false);
        mBtnStrikethrough.setSelected(false);
    }
    
    /**
     * 高亮按钮
     * @param styleType 样式类型
     */
    private void highlightButton(StyleType styleType) {
        switch (styleType) {
            case BOLD:
                mBtnBold.setSelected(true);
                break;
            case ITALIC:
                mBtnItalic.setSelected(true);
                break;
            case UNDERLINE:
                mBtnUnderline.setSelected(true);
                break;
            case STRIKETHROUGH:
                mBtnStrikethrough.setSelected(true);
                break;
            default:
                break;
        }
    }
}