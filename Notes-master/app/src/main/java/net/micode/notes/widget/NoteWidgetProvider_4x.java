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

package net.micode.notes.widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.tool.ResourceParser;


/**
 * 小米便签4x尺寸桌面小部件的实现类，继承自NoteWidgetProvider，负责4x小部件的布局、背景和类型管理
 */
public class NoteWidgetProvider_4x extends NoteWidgetProvider {
    /**
     * 当系统触发小部件更新时调用（如小部件添加到桌面、定时刷新）
     * 调用父类的update方法，触发通用更新逻辑（查询便签数据、渲染视图等）
     * @param context 应用上下文，用于访问资源和数据库
     * @param appWidgetManager 系统小部件管理器，负责更新小部件视图
     * @param appWidgetIds 需要更新的小部件ID数组
     */
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        super.update(context, appWidgetManager, appWidgetIds);
    }

    /**
     * 提供4x尺寸小部件的布局文件ID
     * 布局文件widget_4x.xml定义了该小部件的UI结构（如文本区域、背景容器等）
     * @return 4x小部件的布局资源ID
     */
    protected int getLayoutId() {
        return R.layout.widget_4x;
    }

    /**
     * 根据背景ID（bgId）获取4x小部件对应的背景资源
     * 通过ResourceParser工具类解析，确保背景与便签设置的颜色一致
     * @param bgId 背景标识ID（如红色、蓝色等）
     * @return 4x小部件的背景资源ID
     */
    @Override
    protected int getBgResourceId(int bgId) {
        return ResourceParser.WidgetBgResources.getWidget4xBgResource(bgId);
    }

    /**
     * 返回4x小部件的类型标识，用于父类逻辑中区分小部件尺寸
     * 与Notes类中定义的TYPE_WIDGET_4X常量对应，确保数据关联正确
     * @return 4x小部件的类型标识
     */
    @Override
    protected int getWidgetType() {
        return Notes.TYPE_WIDGET_4X;
    }
}