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
 * 2x尺寸的便签桌面小部件实现类
 * 继承自NoteWidgetProvider，专注于2x尺寸的布局、背景和类型定义
 */
public class NoteWidgetProvider_2x extends NoteWidgetProvider {

    /**
     * 小部件更新回调方法
     * 当小部件需要更新时（如添加到桌面、系统触发更新）调用
     * @param context 上下文对象，提供应用环境信息
     * @param appWidgetManager 小部件管理器，用于更新小部件状态
     * @param appWidgetIds 需要更新的小部件ID数组
     */
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // 调用父类的update方法执行通用更新逻辑（如查询数据、绑定事件）
        super.update(context, appWidgetManager, appWidgetIds);
    }

    /**
     * 实现抽象方法，返回2x尺寸小部件的布局文件ID
     * 布局文件定义了小部件的UI结构（如文本位置、背景容器等）
     * @return 2x小部件布局ID（R.layout.widget_2x）
     */
    @Override
    protected int getLayoutId() {
        return R.layout.widget_2x;
    }

    /**
     * 实现抽象方法，返回2x尺寸小部件的背景资源ID
     * 根据便签的背景色ID（bgId）获取对应的2x尺寸背景图
     * @param bgId 便签背景色ID（如红色、黄色等）
     * @return 2x小部件对应的背景资源ID
     */
    @Override
    protected int getBgResourceId(int bgId) {
        // 通过资源解析工具获取2x尺寸的背景资源
        return ResourceParser.WidgetBgResources.getWidget2xBgResource(bgId);
    }

    /**
     * 实现抽象方法，返回2x尺寸小部件的类型标识
     * 用于系统区分不同尺寸的小部件，关联对应的数据和逻辑
     * @return 2x小部件类型标识（Notes.TYPE_WIDGET_2X）
     */
    @Override
    protected int getWidgetType() {
        return Notes.TYPE_WIDGET_2X;
    }
}