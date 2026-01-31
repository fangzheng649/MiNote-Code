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
import android.database.Cursor;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;

import net.micode.notes.R;
import net.micode.notes.data.Notes;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;


/**
 * 便签列表适配器，用于将便签数据与列表视图绑定，支持多选操作
 * 继承自CursorAdapter，通过Cursor获取数据库中的便签数据
 */
public class NotesListAdapter extends CursorAdapter {
    private static final String TAG = "NotesListAdapter";
    private Context mContext; // 上下文对象
    private HashMap<Integer, Boolean> mSelectedIndex; // 存储选中项的位置和状态
    private int mNotesCount; // 便签总数（不包含文件夹）
    private boolean mChoiceMode; // 是否处于选择模式
    private String mSearchQuery; // 搜索关键词，用于高亮显示匹配内容

    /**
     * 桌面插件属性封装类
     * 用于存储选中项中包含的桌面插件信息
     */
    public static class AppWidgetAttribute {
        public int widgetId; // 插件ID
        public int widgetType; // 插件类型
    };

    /**
     * 构造方法
     * @param context 上下文对象
     */
    public NotesListAdapter(Context context) {
        super(context, null);
        mSelectedIndex = new HashMap<Integer, Boolean>();
        mContext = context;
        mNotesCount = 0;
    }

    /**
     * 创建新的列表项视图
     * @param context 上下文
     * @param cursor 数据游标
     * @param parent 父容器
     * @return 新创建的NotesListItem视图
     */
    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return new NotesListItem(context);
    }

    /**
     * 设置搜索关键词，用于高亮显示匹配内容
     * @param searchQuery 搜索关键词
     */
    public void setSearchQuery(String searchQuery) {
        mSearchQuery = searchQuery;
        notifyDataSetChanged();
    }
    
    /**
     * 绑定数据到列表项视图
     * @param view 列表项视图
     * @param context 上下文
     * @param cursor 数据游标
     */
    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        if (view instanceof NotesListItem) {
            // 从游标中解析便签数据
            NoteItemData itemData = new NoteItemData(context, cursor);
            // 绑定数据到视图，设置选择模式和选中状态，并传递搜索关键词用于高亮
            ((NotesListItem) view).bind(context, itemData, mChoiceMode,
                    isSelectedItem(cursor.getPosition()), mSearchQuery);
        }
    }

    /**
     * 设置指定位置的选中状态
     * @param position 列表项位置
     * @param checked 是否选中
     */
    public void setCheckedItem(final int position, final boolean checked) {
        mSelectedIndex.put(position, checked);
        notifyDataSetChanged(); // 通知列表刷新
    }

    /**
     * 判断是否处于选择模式
     * @return 是否为选择模式
     */
    public boolean isInChoiceMode() {
        return mChoiceMode;
    }

    /**
     * 设置选择模式
     * @param mode 选择模式开关
     */
    public void setChoiceMode(boolean mode) {
        mSelectedIndex.clear(); // 清除选中状态
        mChoiceMode = mode;
        notifyDataSetChanged();
    }

    /**
     * 全选或取消全选所有便签（仅对普通便签有效）
     * @param checked 是否选中
     */
    public void selectAll(boolean checked) {
        Cursor cursor = getCursor();
        for (int i = 0; i < getCount(); i++) {
            if (cursor.moveToPosition(i)) {
                // 处理类型为普通便签和文件夹的项
                if (NoteItemData.getNoteType(cursor) == Notes.TYPE_NOTE || NoteItemData.getNoteType(cursor) == Notes.TYPE_FOLDER) {
                    setCheckedItem(i, checked);
                }
            }
        }
    }

    /**
     * 获取所有选中项的ID集合
     * @return 选中项ID的HashSet
     */
    public HashSet<Long> getSelectedItemIds() {
        HashSet<Long> itemSet = new HashSet<Long>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Long id = getItemId(position);
                // 过滤根文件夹ID（不应被选中）
                if (id == Notes.ID_ROOT_FOLDER) {
                    Log.d(TAG, "Wrong item id, should not happen");
                } else {
                    itemSet.add(id);
                }
            }
        }
        return itemSet;
    }

    /**
     * 获取所有选中项中的桌面插件属性
     * @return 插件属性的HashSet
     */
    public HashSet<AppWidgetAttribute> getSelectedWidget() {
        HashSet<AppWidgetAttribute> itemSet = new HashSet<AppWidgetAttribute>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Cursor c = (Cursor) getItem(position);
                if (c != null) {
                    AppWidgetAttribute widget = new AppWidgetAttribute();
                    NoteItemData item = new NoteItemData(mContext, c);
                    widget.widgetId = item.getWidgetId();
                    widget.widgetType = item.getWidgetType();
                    itemSet.add(widget);
                    // 注意：此处不关闭游标，游标由适配器管理
                } else {
                    Log.e(TAG, "Invalid cursor");
                    return null;
                }
            }
        }
        return itemSet;
    }

    /**
     * 获取选中项的数量
     * @return 选中项数量
     */
    public int getSelectedCount() {
        Collection<Boolean> values = mSelectedIndex.values();
        if (null == values) {
            return 0;
        }
        Iterator<Boolean> iter = values.iterator();
        int count = 0;
        while (iter.hasNext()) {
            if (true == iter.next()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 判断是否所有便签都被选中
     * @return 是否全选
     */
    public boolean isAllSelected() {
        int checkedCount = getSelectedCount();
        return (checkedCount != 0 && checkedCount == mNotesCount);
    }

    /**
     * 判断指定位置的项是否被选中
     * @param position 列表项位置
     * @return 是否选中
     */
    public boolean isSelectedItem(final int position) {
        if (null == mSelectedIndex.get(position)) {
            return false;
        }
        return mSelectedIndex.get(position);
    }

    /**
     * 当数据发生变化时回调，重新计算便签数量
     */
    @Override
    protected void onContentChanged() {
        super.onContentChanged();
        calcNotesCount();
    }

    /**
     * 更换游标时回调，重新计算便签数量
     * @param cursor 新游标
     */
    @Override
    public void changeCursor(Cursor cursor) {
        super.changeCursor(cursor);
        calcNotesCount();
    }

    /**
     * 判断是否选中了文件夹
     */
    public boolean isFolderSelected() {
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Cursor c = (Cursor) getItem(position);
                if (c != null) {
                    if (NoteItemData.getNoteType(c) == Notes.TYPE_FOLDER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 计算普通便签的总数（排除文件夹）
     */
    private void calcNotesCount() {
        mNotesCount = 0;
        for (int i = 0; i < getCount(); i++) {
            Cursor c = (Cursor) getItem(i);
            if (c != null) {
                // 统计类型为普通便签和文件夹的项
                if (NoteItemData.getNoteType(c) == Notes.TYPE_NOTE || NoteItemData.getNoteType(c) == Notes.TYPE_FOLDER) {
                    mNotesCount++;
                }
            } else {
                Log.e(TAG, "Invalid cursor");
                return;
            }
        }
    }
}