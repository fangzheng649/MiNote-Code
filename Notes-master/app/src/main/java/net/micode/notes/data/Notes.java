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

package net.micode.notes.data;

import android.net.Uri;

/**
 * 便签应用的核心数据定义类，包含所有常量、URI和数据列定义
 * <p>
 * 核心职责：
 * <ul>
 *   <li>定义便签和文件夹的类型常量</li>
 *   <li>定义系统文件夹的ID常量</li>
 *   <li>定义Intent传递的额外数据键</li>
 *   <li>定义Widget类型常量</li>
 *   <li>定义Content Provider的URI</li>
 *   <li>定义数据列接口和内部数据类</li>
 * </ul>
 * <p>
 * 设计意图：
 * <ul>
 *   <li>集中管理所有数据相关的常量，提高代码的可维护性</li>
 *   <li>为Content Provider提供统一的数据定义</li>
 *   <li>为应用各组件间的通信提供标准常量</li>
 *   <li>支持多种便签类型（文本便签、通话便签）</li>
 *   <li>支持便签的分类管理（文件夹、回收站）</li>
 *   <li>支持Widget功能</li>
 * </ul>
 * <p>
 * 与其他类的关键关联：
 * <ul>
 *   <li>被{@link NotesProvider}使用，作为Content Provider的数据源定义</li>
 *   <li>被{@link NotesDatabaseHelper}使用，用于数据库表结构定义</li>
 *   <li>被UI组件使用，用于Intent传递和数据查询</li>
 *   <li>被Widget组件使用，用于Widget类型定义和数据传递</li>
 * </ul>
 *

 */
public class Notes {
    /**
     * Content Provider的Authority，用于标识便签应用的Content Provider
     */
    public static final String AUTHORITY = "micode_notes";

    /**
     * 日志标签，用于调试和日志记录
     */
    public static final String TAG = "Notes";

    /**
     * 便签类型常量：普通便签
     */
    public static final int TYPE_NOTE     = 0;

    /**
     * 便签类型常量：文件夹
     */
    public static final int TYPE_FOLDER   = 1;

    /**
     * 便签类型常量：系统类型（保留用于系统内部使用）
     */
    public static final int TYPE_SYSTEM   = 2;

    /**
     * 系统文件夹ID：根文件夹，所有普通便签的默认父文件夹
     */
    public static final int ID_ROOT_FOLDER = 0;

    /**
     * 系统文件夹ID：临时文件夹，用于存放无归属的便签
     */
    public static final int ID_TEMPARAY_FOLDER = -1;

    /**
     * 系统文件夹ID：通话记录文件夹，用于存放自动生成的通话便签
     */
    public static final int ID_CALL_RECORD_FOLDER = -2;

    /**
     * 系统文件夹ID：回收站文件夹，用于存放已删除的便签
     */
    public static final int ID_TRASH_FOLER = -3;

    /**
     * Intent额外数据键：提醒日期，用于传递便签的提醒时间
     */
    public static final String INTENT_EXTRA_ALERT_DATE = "net.micode.notes.alert_date";

    /**
     * Intent额外数据键：背景颜色ID，用于传递便签的背景颜色设置
     */
    public static final String INTENT_EXTRA_BACKGROUND_ID = "net.micode.notes.background_color_id";

    /**
     * Intent额外数据键：Widget ID，用于传递Widget的唯一标识
     */
    public static final String INTENT_EXTRA_WIDGET_ID = "net.micode.notes.widget_id";

    /**
     * Intent额外数据键：Widget类型，用于传递Widget的类型（2x或4x）
     */
    public static final String INTENT_EXTRA_WIDGET_TYPE = "net.micode.notes.widget_type";

    /**
     * Intent额外数据键：文件夹ID，用于传递便签所属的文件夹ID
     */
    public static final String INTENT_EXTRA_FOLDER_ID = "net.micode.notes.folder_id";

    /**
     * Intent额外数据键：通话日期，用于传递通话记录的日期
     */
    public static final String INTENT_EXTRA_CALL_DATE = "net.micode.notes.call_date";

    /**
     * Widget类型常量：无效Widget类型
     */
    public static final int TYPE_WIDGET_INVALIDE      = -1;

    /**
     * Widget类型常量：2x尺寸Widget（2x2网格）
     */
    public static final int TYPE_WIDGET_2X            = 0;

    /**
     * Widget类型常量：4x尺寸Widget（4x4网格）
     */
    public static final int TYPE_WIDGET_4X            = 1;

    /**
     * 数据类型常量类，定义不同类型便签的MIME类型
     * <p>
     * 核心职责：
     * <ul>
     *   <li>提供统一的数据类型访问入口</li>
     *   <li>封装不同类型便签的MIME类型定义</li>
     * </ul>
     */
    public static class DataConstants {
        /**
         * 文本便签的MIME类型
         */
        public static final String NOTE = TextNote.CONTENT_ITEM_TYPE;

        /**
         * 通话便签的MIME类型
         */
        public static final String CALL_NOTE = CallNote.CONTENT_ITEM_TYPE;

        /**
         * 图片便签的MIME类型
         */
        public static final String IMAGE_NOTE = ImageNote.CONTENT_ITEM_TYPE;
    }

    /**
     * Content Provider URI：用于查询所有便签和文件夹
     * <p>
     * 该URI指向Content Provider的note表，返回所有便签和文件夹的列表
     */
    public static final Uri CONTENT_NOTE_URI = Uri.parse("content://" + AUTHORITY + "/note");

    /**
     * Content Provider URI：用于查询便签详细数据
     * <p>
     * 该URI指向Content Provider的data表，返回便签的具体内容数据
     */
    public static final Uri CONTENT_DATA_URI = Uri.parse("content://" + AUTHORITY + "/data");

    /**
     * 便签和文件夹的通用列定义接口
     * <p>
     * 核心职责：
     * <ul>
     *   <li>定义便签和文件夹表的通用字段</li>
     *   <li>为Content Provider提供统一的列名定义</li>
     *   <li>支持便签和文件夹的基本属性存储</li>
     * </ul>
     * <p>
     * 设计意图：
     * <ul>
     *   <li>使用接口定义列名，便于在不同组件间共享</li>
     *   <li>支持便签和文件夹的统一管理</li>
     *   <li>包含基本的元数据字段（创建时间、修改时间、ID等）</li>
     *   <li>支持便签的提醒功能</li>
     *   <li>支持便签的Widget关联</li>
     *   <li>支持便签的背景颜色设置</li>
     *   <li>支持便签的同步功能</li>
     * </ul>
     * <p>
     * 与其他类的关联：
     * <ul>
     *   <li>被{@link NotesProvider}使用，作为查询和操作的列名</li>
     *   <li>被{@link NotesDatabaseHelper}使用，用于创建数据库表</li>
     *   <li>被UI组件使用，用于构建查询条件和显示数据</li>
     * </ul>
     */
    public interface NoteColumns {
        /**
         * 行的唯一标识符
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 主键，自增长</p>
         */
        public static final String ID = "_id";

        /**
         * 便签或文件夹的父级ID
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 指向同一表中的ID字段</p>
         * <p>用途: 用于构建便签和文件夹的层级结构</p>
         */
        public static final String PARENT_ID = "parent_id";

        /**
         * 便签或文件夹的创建时间
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级</p>
         * <p>用途: 记录创建时间，用于排序和显示</p>
         */
        public static final String CREATED_DATE = "created_date";

        /**
         * 最近修改时间
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级</p>
         * <p>用途: 记录最后修改时间，用于排序、同步和显示</p>
         */
        public static final String MODIFIED_DATE = "modified_date";

        /**
         * 提醒日期
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级；0表示无提醒</p>
         * <p>用途: 用于便签的提醒功能，指定提醒时间</p>
         */
        public static final String ALERTED_DATE = "alert_date";

        /**
         * 文件夹名称或便签文本内容的摘要
         * <p>类型: TEXT</p>
         * <p>约束: 最大长度根据数据库配置而定</p>
         * <p>用途: 快速显示便签或文件夹的基本信息</p>
         */
        public static final String SNIPPET = "snippet";

        /**
         * 便签关联的Widget ID
         * <p>类型: INTEGER (long)</p>
         * <p>约束: -1表示无关联Widget</p>
         * <p>用途: 用于关联便签和对应的Widget组件</p>
         */
        public static final String WIDGET_ID = "widget_id";

        /**
         * 便签关联的Widget类型
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 取值范围为{@link Notes#TYPE_WIDGET_INVALIDE}、{@link Notes#TYPE_WIDGET_2X}、{@link Notes#TYPE_WIDGET_4X}</p>
         * <p>用途: 用于标识关联Widget的尺寸类型</p>
         */
        public static final String WIDGET_TYPE = "widget_type";

        /**
         * 便签背景颜色的ID
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 指向预定义的颜色资源ID</p>
         * <p>用途: 用于设置和显示便签的背景颜色</p>
         */
        public static final String BG_COLOR_ID = "bg_color_id";

        /**
         * 是否包含附件
         * <p>类型: INTEGER</p>
         * <p>约束: 0表示无附件，1表示有附件</p>
         * <p>用途: 用于标识便签是否包含多媒体附件</p>
         */
        public static final String HAS_ATTACHMENT = "has_attachment";

        /**
         * 文件夹包含的便签数量
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 非负数</p>
         * <p>用途: 用于快速显示文件夹中的便签数量</p>
         */
        public static final String NOTES_COUNT = "notes_count";

        /**
         * 类型：文件夹或便签
         * <p>类型: INTEGER</p>
         * <p>约束: 取值范围为{@link Notes#TYPE_NOTE}、{@link Notes#TYPE_FOLDER}、{@link Notes#TYPE_SYSTEM}</p>
         * <p>用途: 用于区分便签和文件夹</p>
         */
        public static final String TYPE = "type";

        /**
         * 最后同步ID
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 用于同步机制，标识同步状态</p>
         * <p>用途: 用于便签的云同步功能，跟踪同步进度</p>
         */
        public static final String SYNC_ID = "sync_id";

        /**
         * 本地修改标记
         * <p>类型: INTEGER</p>
         * <p>约束: 0表示未修改，1表示已修改</p>
         * <p>用途: 用于同步机制，标识本地是否有未同步的修改</p>
         */
        public static final String LOCAL_MODIFIED = "local_modified";

        /**
         * 移动到临时文件夹前的原始父ID
         * <p>类型: INTEGER</p>
         * <p>约束: 指向原父文件夹的ID</p>
         * <p>用途: 用于临时文件夹中的便签，便于恢复到原位置</p>
         */
        public static final String ORIGIN_PARENT_ID = "origin_parent_id";

        /**
         * Google Task ID
         * <p>类型: TEXT</p>
         * <p>约束: 与Google Task服务同步时使用</p>
         * <p>用途: 用于便签与Google Task的同步功能</p>
         */
        public static final String GTASK_ID = "gtask_id";

        /**
         * 版本号
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 用于乐观锁机制，防止并发修改冲突</p>
         * <p>用途: 用于同步和并发控制，确保数据一致性</p>
         */
        public static final String VERSION = "version";
        
        /**
         * 是否置顶标识
         * <p>类型: INTEGER</p>
         * <p>约束: 0表示未置顶，1表示已置顶</p>
         * <p>用途: 用于标识便签是否处于置顶状态</p>
         */
        public static final String IS_PINNED = "is_pinned"; // 是否置顶标识
        public static final String PINNED_ORDER = "pinned_order"; // 置顶顺序
        
        /**
         * 便签标题
         * <p>类型: TEXT</p>
         * <p>约束: 存储便签的独立标题</p>
         * <p>用途: 用于显示便签的标题，替代原来使用内容第一行作为标题的方式</p>
         */
        public static final String TITLE = "title"; // 便签标题
        
        /**
         * 标题颜色
         * <p>类型: INTEGER</p>
         * <p>约束: 0-5表示不同的标题颜色</p>
         * <p>用途: 用于设置和显示便签标题的颜色</p>
         */
        public static final String TITLE_COLOR_ID = "title_color_id"; // 标题颜色ID

        /**
         * 是否已加锁
         * <p>类型: INTEGER</p>
         * <p>约束: 0表示未加锁，1表示已加锁</p>
         * <p>用途: 用于标识便签是否处于加锁状态</p>
         */
        public static final String IS_LOCKED = "is_locked";

        /**
         * 便签密码
         * <p>类型: TEXT</p>
         * <p>约束: 存储哈希后的密码</p>
         * <p>用途: 用于验证便签访问权限</p>
         */
        public static final String PASSWORD = "password";

        /**
         * 密码提示
         * <p>类型: TEXT</p>
         * <p>约束: 用户设置的密码提示信息</p>
         * <p>用途: 在用户忘记密码时提供提示</p>
         */
        public static final String PASSWORD_HINT = "password_hint";
    }

    /**
     * 便签详细数据的列定义接口
     * <p>
     * 核心职责：
     * <ul>
     *   <li>定义便签详细数据表的通用字段</li>
     *   <li>为不同类型的便签数据提供统一的存储结构</li>
     *   <li>支持便签内容的扩展存储</li>
     * </ul>
     * <p>
     * 设计意图：
     * <ul>
     *   <li>使用接口定义列名，便于在不同组件间共享</li>
     *   <li>支持多种类型的便签数据存储（文本便签、通话便签等）</li>
     *   <li>采用通用字段设计，便于扩展新的便签类型</li>
     *   <li>包含基本的元数据字段（创建时间、修改时间、ID等）</li>
     *   <li>支持便签内容的灵活存储</li>
     * </ul>
     * <p>
     * 与其他类的关联：
     * <ul>
     *   <li>被{@link NotesProvider}使用，作为查询和操作的列名</li>
     *   <li>被{@link NotesDatabaseHelper}使用，用于创建数据库表</li>
     *   <li>被{@link TextNote}和{@link CallNote}内部类继承，用于定义特定类型便签的字段映射</li>
     * </ul>
     */
    public interface DataColumns {
        /**
         * 行的唯一标识符
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 主键，自增长</p>
         */
        public static final String ID = "_id";

        /**
         * 该行数据表示的项目的MIME类型
         * <p>类型: TEXT</p>
         * <p>约束: 唯一标识数据类型，如"text_note"、"call_note"等</p>
         * <p>用途: 用于区分不同类型的便签数据</p>
         */
        public static final String MIME_TYPE = "mime_type";

        /**
         * 该数据所属的便签ID
         * <p>类型: INTEGER (long)</p>
         * <p>约束: 外键，指向note表的ID字段</p>
         * <p>用途: 建立便签基本信息与详细数据的关联关系</p>
         */
        public static final String NOTE_ID = "note_id";

        /**
         * 数据的创建时间
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级</p>
         * <p>用途: 记录创建时间，用于排序和显示</p>
         */
        public static final String CREATED_DATE = "created_date";

        /**
         * 数据的最近修改时间
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级</p>
         * <p>用途: 记录最后修改时间，用于排序、同步和显示</p>
         */
        public static final String MODIFIED_DATE = "modified_date";

        /**
         * 数据的内容
         * <p>类型: TEXT</p>
         * <p>约束: 可变长度，存储便签的实际内容</p>
         * <p>用途: 存储便签的文本内容或其他主要数据</p>
         */
        public static final String CONTENT = "content";

        /**
         * 通用数据列1，含义由{@link #MIME_TYPE}决定，用于整数数据类型
         * <p>类型: INTEGER</p>
         * <p>约束: 含义取决于具体的MIME类型</p>
         * <p>用途: 用于存储特定类型便签的额外整数数据</p>
         * <p>例如: 文本便签用于存储模式（普通模式/ checklist模式）</p>
         */
        public static final String DATA1 = "data1";

        /**
         * 通用数据列2，含义由{@link #MIME_TYPE}决定，用于整数数据类型
         * <p>类型: INTEGER</p>
         * <p>约束: 含义取决于具体的MIME类型</p>
         * <p>用途: 用于存储特定类型便签的额外整数数据</p>
         */
        public static final String DATA2 = "data2";

        /**
         * 通用数据列3，含义由{@link #MIME_TYPE}决定，用于文本数据类型
         * <p>类型: TEXT</p>
         * <p>约束: 含义取决于具体的MIME类型</p>
         * <p>用途: 用于存储特定类型便签的额外文本数据</p>
         * <p>例如: 通话便签用于存储电话号码</p>
         */
        public static final String DATA3 = "data3";

        /**
         * 通用数据列4，含义由{@link #MIME_TYPE}决定，用于文本数据类型
         * <p>类型: TEXT</p>
         * <p>约束: 含义取决于具体的MIME类型</p>
         * <p>用途: 用于存储特定类型便签的额外文本数据</p>
         */
        public static final String DATA4 = "data4";

        /**
         * 通用数据列5，含义由{@link #MIME_TYPE}决定，用于文本数据类型
         * <p>类型: TEXT</p>
         * <p>约束: 含义取决于具体的MIME类型</p>
         * <p>用途: 用于存储特定类型便签的额外文本数据</p>
         */
        public static final String DATA5 = "data5";
    }

    /**
     * 文本便签的数据定义类，实现了{@link DataColumns}接口
     * <p>
     * 核心职责：
     * <ul>
     *   <li>定义文本便签的特定字段映射</li>
     *   <li>定义文本便签的MIME类型</li>
     *   <li>定义文本便签的Content Provider URI</li>
     *   <li>支持普通文本模式和Checklist模式</li>
     * </ul>
     * <p>
     * 设计意图：
     * <ul>
     *   <li>扩展{@link DataColumns}接口，为文本便签提供特定的字段映射</li>
     *   <li>使用DATA1列存储文本便签的模式（普通模式/Checklist模式）</li>
     *   <li>为Content Provider提供文本便签的访问入口</li>
     *   <li>支持多种文本便签显示模式</li>
     * </ul>
     * <p>
     * 与其他类的关联：
     * <ul>
     *   <li>实现{@link DataColumns}接口，继承通用数据列定义</li>
     *   <li>被{@link NotesProvider}使用，作为文本便签的数据源定义</li>
     *   <li>被UI组件使用，用于查询和显示文本便签</li>
     * </ul>
     */
    public static final class TextNote implements DataColumns {
        /**
         * 文本便签的模式字段，映射到通用数据列DATA1
         * <p>类型: INTEGER</p>
         * <p>约束: 0表示普通文本模式，1表示Checklist模式</p>
         * <p>用途: 用于标识文本便签的显示和编辑模式</p>
         */
        public static final String MODE = DATA1;

        /**
         * Checklist模式常量，表示文本便签处于Checklist编辑模式
         */
        public static final int MODE_CHECK_LIST = 1;

        /**
         * 文本便签集合的MIME类型，用于Content Provider返回多个文本便签时使用
         */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/text_note";

        /**
         * 单个文本便签的MIME类型，用于Content Provider返回单个文本便签时使用
         */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/text_note";

        /**
         * 文本便签的Content Provider URI，用于查询和操作文本便签数据
         */
        public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/text_note");
    }

    /**
     * 通话便签的数据定义类，实现了{@link DataColumns}接口
     * <p>
     * 核心职责：
     * <ul>
     *   <li>定义通话便签的特定字段映射</li>
     *   <li>定义通话便签的MIME类型</li>
     *   <li>定义通话便签的Content Provider URI</li>
     *   <li>支持通话记录的自动关联和存储</li>
     * </ul>
     * <p>
     * 设计意图：
     * <ul>
     *   <li>扩展{@link DataColumns}接口，为通话便签提供特定的字段映射</li>
     *   <li>使用DATA1列存储通话日期</li>
     *   <li>使用DATA3列存储电话号码</li>
     *   <li>为Content Provider提供通话便签的访问入口</li>
     *   <li>支持通话记录的自动生成和关联</li>
     * </ul>
     * <p>
     * 与其他类的关联：
     * <ul>
     *   <li>实现{@link DataColumns}接口，继承通用数据列定义</li>
     *   <li>被{@link NotesProvider}使用，作为通话便签的数据源定义</li>
     *   <li>被通话记录相关组件使用，用于自动生成通话便签</li>
     *   <li>被UI组件使用，用于查询和显示通话便签</li>
     * </ul>
     */
    public static final class CallNote implements DataColumns {
        /**
         * 通话日期字段，映射到通用数据列DATA1
         * <p>类型: INTEGER (long)</p>
         * <p>约束: Unix时间戳，毫秒级</p>
         * <p>用途: 存储通话发生的日期和时间</p>
         */
        public static final String CALL_DATE = DATA1;

        /**
         * 电话号码字段，映射到通用数据列DATA3
         * <p>类型: TEXT</p>
         * <p>约束: 存储通话记录的电话号码</p>
         * <p>用途: 存储通话记录的电话号码，便于用户查看和回拨</p>
         */
        public static final String PHONE_NUMBER = DATA3;

        /**
         * 通话便签集合的MIME类型，用于Content Provider返回多个通话便签时使用
         */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/call_note";

        /**
         * 单个通话便签的MIME类型，用于Content Provider返回单个通话便签时使用
         */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/call_note";

        /**
         * 通话便签的Content Provider URI，用于查询和操作通话便签数据
         */
        public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/call_note");
    }

    /**
     * 图片便签的数据定义类，实现了{@link DataColumns}接口
     * <p>
     * 核心职责：
     * <ul>
     *   <li>定义图片便签的特定字段映射</li>
     *   <li>定义图片便签的MIME类型</li>
     *   <li>定义图片便签的Content Provider URI</li>
     *   <li>支持图片的存储和管理</li>
     * </ul>
     * <p>
     * 设计意图：
     * <ul>
     *   <li>扩展{@link DataColumns}接口，为图片便签提供特定的字段映射</li>
     *   <li>使用CONTENT列存储Base64编码的图片数据</li>
     *   <li>使用DATA1列存储图片宽度</li>
     *   <li>使用DATA2列存储图片高度</li>
     *   <li>使用DATA3列存储图片格式</li>
     *   <li>为Content Provider提供图片便签的访问入口</li>
     *   <li>支持图片的持久化存储</li>
     * </ul>
     * <p>
     * 与其他类的关联：
     * <ul>
     *   <li>实现{@link DataColumns}接口，继承通用数据列定义</li>
     *   <li>被{@link NotesProvider}使用，作为图片便签的数据源定义</li>
     *   <li>被ImageManager使用，用于图片数据的存储和读取</li>
     *   <li>被UI组件使用，用于查询和显示图片便签</li>
     * </ul>
     */
    public static final class ImageNote implements DataColumns {
        /**
         * 图片宽度字段，映射到通用数据列DATA1
         * <p>类型: INTEGER</p>
         * <p>约束: 图片的原始宽度，单位为像素</p>
         * <p>用途: 存储图片的原始宽度，用于图片渲染和缩放</p>
         */
        public static final String WIDTH = DATA1;

        /**
         * 图片高度字段，映射到通用数据列DATA2
         * <p>类型: INTEGER</p>
         * <p>约束: 图片的原始高度，单位为像素</p>
         * <p>用途: 存储图片的原始高度，用于图片渲染和缩放</p>
         */
        public static final String HEIGHT = DATA2;

        /**
         * 图片格式字段，映射到通用数据列DATA3
         * <p>类型: TEXT</p>
         * <p>约束: 图片的格式，如"jpg"、"png"等</p>
         * <p>用途: 存储图片的格式，用于图片解码和渲染</p>
         */
        public static final String FORMAT = DATA3;

        /**
         * 图片便签集合的MIME类型，用于Content Provider返回多个图片便签时使用
         */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/image_note";

        /**
         * 单个图片便签的MIME类型，用于Content Provider返回单个图片便签时使用
         */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/image_note";

        /**
         * 图片便签的Content Provider URI，用于查询和操作图片便签数据
         */
        public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/image_note");
    }
}
