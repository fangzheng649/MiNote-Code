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
import android.text.SpannableString;
import android.text.format.DateUtils;
import android.text.TextUtils;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.search.HighlightUtils;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.tool.ResourceParser.NoteItemBgResources;


/**
 * 小米便签列表中的单个项视图
 * 负责展示便签、文件夹或通话记录的内容及状态，支持多选模式
 */
public class NotesListItem extends LinearLayout {
    private ImageView mAlert;       // 提醒图标（显示闹钟或通话记录图标）
    private ImageView mPinnedIcon;  // 置顶标识图标
    private ImageView mLockedIcon;  // 加锁标识图标
    private ImageView mItemTypeIcon; // 项类型图标（区分便签和文件夹）
    private TextView mTitle;        // 标题/内容文本（显示便签内容、文件夹名称等）
    private TextView mTime;         // 时间文本（显示最后修改时间）
    private TextView mCallName;     // 通话记录联系人名称（仅通话记录便签显示）
    private NoteItemData mItemData; // 当前项对应的数据模型
    private CheckBox mCheckBox;     // 多选模式下的复选框

    /**
     * 构造方法：初始化布局和控件
     * @param context 上下文对象
     */
    public NotesListItem(Context context) {
        super(context);
        // 加载列表项布局文件
        inflate(context, R.layout.note_item, this);
        // 绑定UI控件
        mAlert = (ImageView) findViewById(R.id.iv_alert_icon);
        mPinnedIcon = (ImageView) findViewById(R.id.iv_pinned_icon);
        mLockedIcon = (ImageView) findViewById(R.id.iv_locked_icon);
        mItemTypeIcon = (ImageView) findViewById(R.id.iv_item_type_icon);
        mTitle = (TextView) findViewById(R.id.tv_title);
        mTime = (TextView) findViewById(R.id.tv_time);
        mCallName = (TextView) findViewById(R.id.tv_name);
        mCheckBox = (CheckBox) findViewById(android.R.id.checkbox);
    }

    /**
     * 绑定数据到当前列表项，根据数据类型和模式展示不同样式
     * @param context 上下文对象
     * @param data 便签数据模型
     * @param choiceMode 是否处于多选模式
     * @param checked 多选模式下是否被选中
     */
    public void bind(Context context, NoteItemData data, boolean choiceMode, boolean checked) {
        bind(context, data, choiceMode, checked, null);
    }
    
    /**
     * 绑定数据到当前列表项，根据数据类型和模式展示不同样式
     * @param context 上下文对象
     * @param data 便签数据模型
     * @param choiceMode 是否处于多选模式
     * @param checked 多选模式下是否被选中
     * @param searchQuery 搜索关键词，用于高亮显示匹配内容
     */
    public void bind(Context context, NoteItemData data, boolean choiceMode, boolean checked, String searchQuery) {
        // 处理多选模式：便签和文件夹都显示复选框
        if (choiceMode && (data.getType() == Notes.TYPE_NOTE || data.getType() == Notes.TYPE_FOLDER)) {
            mCheckBox.setVisibility(View.VISIBLE);
            mCheckBox.setChecked(checked);
        } else {
            mCheckBox.setVisibility(View.GONE);
        }

        mItemData = data;
        
        // 处理置顶标识：如果便签是置顶状态，则显示置顶图标，否则隐藏
        if (data.isPinned()) {
            mPinnedIcon.setVisibility(View.VISIBLE);
        } else {
            mPinnedIcon.setVisibility(View.GONE);
        }

        // 处理加锁标识：如果便签是加锁状态，则显示加锁图标
        if (data.isLocked()) {
            mLockedIcon.setVisibility(View.VISIBLE);
        } else {
            mLockedIcon.setVisibility(View.GONE);
        }

        // 处理通话记录文件夹（特殊系统文件夹）
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mCallName.setVisibility(View.GONE);
            mAlert.setVisibility(View.VISIBLE);
            mTitle.setTextAppearance(context, R.style.TextAppearancePrimaryItem);
            // 显示文件夹名称和包含的便签数量
            String folderText = context.getString(R.string.call_record_folder_name)
                    + context.getString(R.string.format_folder_files_count, data.getNotesCount());
            mTitle.setText(TextUtils.isEmpty(searchQuery) ? folderText : HighlightUtils.getHighlightedText(folderText, searchQuery));
            mAlert.setImageResource(R.drawable.call_record); // 显示通话记录图标

            // 处理通话记录文件夹下的便签
        } else if (data.getParentId() == Notes.ID_CALL_RECORD_FOLDER) {
            mCallName.setVisibility(View.VISIBLE);
            mCallName.setText(data.getCallName()); // 显示联系人名称
            mTitle.setTextAppearance(context, R.style.TextAppearanceSecondaryItem);
            String snippetText = DataUtils.getFormattedSnippet(data.getSnippet());
            mTitle.setText(TextUtils.isEmpty(searchQuery) ? snippetText : HighlightUtils.getHighlightedText(snippetText, searchQuery));
            // 显示提醒图标（如有）
            if (data.hasAlert()) {
                mAlert.setImageResource(R.drawable.ic_menu_bell);
                mAlert.setVisibility(View.VISIBLE);
            } else {
                mAlert.setVisibility(View.GONE);
            }

            // 处理普通文件夹和普通便签
        } else {
            mCallName.setVisibility(View.GONE);
            mTitle.setTextAppearance(context, R.style.TextAppearancePrimaryItem);

            // 普通文件夹和普通便签
            if (data.getType() == Notes.TYPE_FOLDER) {
                // 文件夹：显示名称和包含的便签数量
                String folderText = data.getSnippet()
                        + context.getString(R.string.format_folder_files_count,
                        data.getNotesCount());
                mTitle.setText(TextUtils.isEmpty(searchQuery) ? folderText : HighlightUtils.getHighlightedText(folderText, searchQuery));
                mAlert.setVisibility(View.GONE); // 文件夹不显示提醒图标
                mItemTypeIcon.setImageResource(R.drawable.folder_white); // 显示白色文件夹图标
                mItemTypeIcon.setVisibility(View.VISIBLE);
            } else {
                // 便签：显示标题或内容片段和提醒状态
                String displayTitle = data.getTitle();
                if (TextUtils.isEmpty(displayTitle)) {
                    displayTitle = DataUtils.getFormattedSnippet(data.getSnippet());
                }
                // 高亮显示匹配的搜索关键词
                if (!TextUtils.isEmpty(searchQuery)) {
                    SpannableString highlightedText = HighlightUtils.getHighlightedText(displayTitle, searchQuery);
                    mTitle.setText(highlightedText);
                } else {
                    mTitle.setText(displayTitle);
                }
                // 设置标题颜色
                mTitle.setTextColor(ResourceParser.getNoteTitleColorValue(data.getTitleColorId()));
                if (data.hasAlert()) {
                    mAlert.setImageResource(R.drawable.ic_menu_bell);
                    mAlert.setVisibility(View.VISIBLE);
                } else {
                    mAlert.setVisibility(View.GONE);
                }
                mItemTypeIcon.setImageResource(R.drawable.note_icon); // 显示便签图标
                mItemTypeIcon.setVisibility(View.VISIBLE);
            }
        }

        // 显示最后修改时间（相对时间格式，如"1小时前"）
        mTime.setText(DateUtils.getRelativeTimeSpanString(data.getModifiedDate()));

        // 根据层级深度设置标题缩进
        if (data.getType() == Notes.TYPE_FOLDER) {
            int indentSize = data.getLevel() * 20; // 每层缩进20dp
            mTitle.setPadding(indentSize, mTitle.getPaddingTop(), 
                             mTitle.getPaddingRight(), mTitle.getPaddingBottom());
        } else {
            // 便签使用默认缩进
            mTitle.setPadding(0, mTitle.getPaddingTop(), 
                             mTitle.getPaddingRight(), mTitle.getPaddingBottom());
        }

        // 设置项背景样式
        setBackground(data);
    }

    /**
     * 根据便签类型和位置设置背景样式
     * @param data 便签数据模型
     */
    private void setBackground(NoteItemData data) {
        // Minimalist Style: Always white/transparent background, no colorful cards
        setBackgroundColor(getResources().getColor(android.R.color.white));
    }

    /**
     * 获取当前项的数据模型
     * @return 便签数据模型
     */
    public NoteItemData getItemData() {
        return mItemData;
    }

    // Removed duplicate bindView method that was accidentally added at the end
}