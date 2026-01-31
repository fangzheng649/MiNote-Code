package net.micode.notes.tool;

import android.content.Context;
import net.micode.notes.R;
import java.util.ArrayList;
import java.util.List;

public class TemplateManager {

    public static final int TEMPLATE_BLANK = 0;
    public static final int TEMPLATE_DIARY = 1;
    public static final int TEMPLATE_CLASS = 2;
    public static final int TEMPLATE_MEETING = 3;
    public static final int TEMPLATE_WEEKLY = 4;
    public static final int TEMPLATE_MONTHLY = 5;

    public static class TemplateItem {
        public int id;
        public int iconResId;
        public String title;
        public String description;
        public String content;
        public String targetFolderName;
        public int targetFolderColor;

        public TemplateItem(int id, int iconResId, String title, String description, String content, String targetFolderName, int targetFolderColor) {
            this.id = id;
            this.iconResId = iconResId;
            this.title = title;
            this.description = description;
            this.content = content;
            this.targetFolderName = targetFolderName;
            this.targetFolderColor = targetFolderColor;
        }
    }

    public static List<TemplateItem> getTemplates() {
        List<TemplateItem> templates = new ArrayList<>();

        // 1. Blank
        templates.add(new TemplateItem(
                TEMPLATE_BLANK,
                R.drawable.ic_template_blank,
                "空白便签",
                "自由挥洒灵感",
                "",
                null, // No specific folder
                ResourceParser.YELLOW
        ));

        // 2. Diary
        templates.add(new TemplateItem(
                TEMPLATE_DIARY,
                R.drawable.ic_template_diary,
                "日记",
                "按时间线记录每日点滴",
                "%s\n" + // Date placeholder
                "天气：\n\n" +
                "§今日关键词\n\n\n" +
                "§记录\n\n\n" +
                "§心情与感悟\n",
                "日记本",
                ResourceParser.YELLOW
        ));

        // 3. Class Notes
        templates.add(new TemplateItem(
                TEMPLATE_CLASS,
                R.drawable.ic_template_class,
                "课堂笔记",
                "课堂精要与课后复盘",
                "课程：\n" +
                "讲师：\n\n" +
                "§核心要点\n" +
                "1. \n\n" +
                "§疑问与思考\n" +
                "• \n\n" +
                "§课后行动\n" +
                "• ",
                "课程笔记",
                ResourceParser.BLUE
        ));

        // 4. Meeting Minutes
        templates.add(new TemplateItem(
                TEMPLATE_MEETING,
                R.drawable.ic_template_meeting,
                "会议记录",
                "高效记录议程与决议",
                "主题：\n" +
                "时间：%s\n" + // Date placeholder
                "参会人：\n\n" +
                "§议程\n" +
                "1. \n\n" +
                "§决议/结论\n" +
                "> \n\n" +
                "§待办事项\n" +
                "• 负责人：",
                "会议记录",
                ResourceParser.RED
        ));

        // 5. Weekly Plan
        templates.add(new TemplateItem(
                TEMPLATE_WEEKLY,
                R.drawable.ic_template_week,
                "周计划",
                "本周目标与习惯追踪",
                "周期：\n\n" +
                "§本周目标\n" +
                "1. \n\n" +
                "§每日重点\n" +
                "周一：\n" +
                "周二：\n" +
                "周三：\n" +
                "周四：\n" +
                "周五：\n" +
                "周六：\n" +
                "周日：\n\n" +
                "§复盘\n" +
                "完成度：",
                "周计划",
                ResourceParser.GREEN
        ));

        // 6. Monthly Plan
        templates.add(new TemplateItem(
                TEMPLATE_MONTHLY,
                R.drawable.ic_template_month,
                "月计划",
                "月度宏图与进度概览",
                "月份：%s\n\n" + // Date placeholder
                "§本月目标\n" +
                "1. \n\n" +
                "§关键节点\n" +
                "• \n\n" +
                "§月末复盘\n",
                "月计划",
                ResourceParser.WHITE
        ));

        return templates;
    }
}
