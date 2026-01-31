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

package net.micode.notes.tool;

import android.content.Context;
import android.database.Cursor;
import android.os.Environment;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.Log;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.DataConstants;
import net.micode.notes.data.Notes.NoteColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;


/**
 * 小米便签的备份工具类，用于将便签数据导出为文本文件存储在SD卡，支持文件夹、普通便签、通话记录便签的备份
 * 采用单例模式，确保全局唯一实例（只有当BackupUtils不存在时才创建）
 */
public class BackupUtils {
    private static final String TAG = "BackupUtils"; // 日志标签
    // 单例实例
    private static BackupUtils sInstance;

    /**
     * 获取单例实例
     * @param context 应用上下文，用于访问资源和数据库，Context让备份工具能够访问便签数据、读取格式模板、写入SD卡，是连接应用逻辑和Android系统的特殊类
     * @return 全局唯一的BackupUtils实例（只有当BackupUtils不存在时才创建）
     */
    public static synchronized BackupUtils getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new BackupUtils(context);
        }
        return sInstance;
    }

    /**
     * 备份/恢复状态常量，用于标识操作结果
     */
    // SD卡未挂载（无法读写）
    public static final int STATE_SD_CARD_UNMOUONTED           = 0;
    // 备份文件不存在（恢复时使用）
    public static final int STATE_BACKUP_FILE_NOT_EXIST        = 1;
    // 数据格式损坏（可能被其他程序修改）
    public static final int STATE_DATA_DESTROIED               = 2;
    // 运行时异常导致操作失败
    public static final int STATE_SYSTEM_ERROR                 = 3;
    // 备份/恢复成功
    public static final int STATE_SUCCESS                      = 4;

    // 文本导出的具体实现类
    private TextExport mTextExport;

    /**
     * 私有构造方法，初始化文本导出工具
     * @param context 应用上下文
     */
    private BackupUtils(Context context) {
        mTextExport = new TextExport(context);
    }

    /**
     * 检查外部存储（SD卡）是否可用（已挂载且可读写）
     * @return 可用返回true，否则false
     */
    private static boolean externalStorageAvailable() {
        return Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());// 返回存储状态
    }

    /**
     * 对外提供的文本导出入口方法
     * @return 备份状态（如STATE_SUCCESS、STATE_SD_CARD_UNMOUONTED等）
     */
    public int exportToText() {
        return mTextExport.exportToText();
    }

    /**
     * 获取导出的文本文件名
     * @return 文件名（如notes_20240520.txt）
     */
    public String getExportedTextFileName() {
        return mTextExport.mFileName;
    }

    /**
     * 获取导出的文本文件所在目录
     * @return 目录路径（如/sdcard/NotesBackup/）
     */
    public String getExportedTextFileDir() {
        return mTextExport.mFileDirectory;
    }

    /**
     * 静态内部类，封装文本导出的具体逻辑：查询数据库、格式化数据、写入文件
     */
    private static class TextExport {
        // 查询便签时需要的字段投影（只查询需要的列，优化性能）
        private static final String[] NOTE_PROJECTION = {
                NoteColumns.ID,           // 便签/文件夹ID
                NoteColumns.MODIFIED_DATE,// 最后修改时间
                NoteColumns.SNIPPET,      // 文件夹名或便签摘要
                NoteColumns.TYPE          // 类型（文件夹/便签）
        };

        // 字段索引常量，用于从Cursor中快速获取对应值
        private static final int NOTE_COLUMN_ID = 0;
        private static final int NOTE_COLUMN_MODIFIED_DATE = 1;
        private static final int NOTE_COLUMN_SNIPPET = 2;

        // 查询便签详情数据时的字段投影
        private static final String[] DATA_PROJECTION = {
                DataColumns.CONTENT,      // 内容（文本/位置）
                DataColumns.MIME_TYPE,    // 类型（普通便签/通话便签）
                DataColumns.DATA1,        // 通话便签的通话时间，getFormat函数定义的
                DataColumns.DATA2,
                DataColumns.DATA3,        // 通话便签的电话号码，getFormat函数定义的
                DataColumns.DATA4,
        };

        /*
        * private String getFormat(int id) {
            return TEXT_FORMAT[id];
        }*/
        // 数据字段索引常量
        private static final int DATA_COLUMN_CONTENT = 0;
        private static final int DATA_COLUMN_MIME_TYPE = 1;
        private static final int DATA_COLUMN_CALL_DATE = 2; // 通话时间在DATA1中，getFormat函数定义的
        private static final int DATA_COLUMN_PHONE_NUMBER = 4; // 电话号码在DATA3中，getFormat函数定义的

        // 文本格式化模板（从资源文件读取，如文件夹名、时间、内容的格式）
        private final String [] TEXT_FORMAT;
        // 格式化模板的索引常量
        private static final int FORMAT_FOLDER_NAME          = 0; // 文件夹名格式
        private static final int FORMAT_NOTE_DATE            = 1; // 便签时间格式
        private static final int FORMAT_NOTE_CONTENT         = 2; // 便签内容格式

        private Context mContext;       // 上下文
        private String mFileName;       // 导出的文件名
        private String mFileDirectory;  // 导出的文件目录

        /**
         * 初始化文本导出工具
         * @param context 上下文，用于获取资源和查询数据库
         */
        public TextExport(Context context) {
            // 从资源文件读取格式化模板（如strings.xml中的format_for_exported_note数组）
            TEXT_FORMAT = context.getResources().getStringArray(R.array.format_for_exported_note);
            mContext = context;
            mFileName = "";
            mFileDirectory = "";
        }

        /**
         * 获取指定索引的格式化模板
         * @param id 模板索引（如FORMAT_FOLDER_NAME）
         * @return 模板字符串
         */
        private String getFormat(int id) {
            return TEXT_FORMAT[id];
        }

        /**
         * 导出指定文件夹下的所有便签到输出流
         * @param folderId 文件夹ID
         * @param ps 输出流（指向备份文件）
         */
        private void exportFolderToText(String folderId, PrintStream ps) {
            // 查询该文件夹下的所有便签（通过parent_id关联）
            Cursor notesCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,       // 便签数据库的URI
                    NOTE_PROJECTION,              // 要查询的字段
                    NoteColumns.PARENT_ID + "=?", // 查询条件：parent_id=folderId
                    new String[] {folderId},      // 条件参数
                    null);                        // 排序方式（默认）

            if (notesCursor != null) {
                if (notesCursor.moveToFirst()) { // 遍历所有便签
                    do {
                        // 打印便签的最后修改时间（格式化显示）
                        ps.println(String.format(
                                getFormat(FORMAT_NOTE_DATE),
                                DateFormat.format(
                                        mContext.getString(R.string.format_datetime_mdhm), // 时间格式（月日时分）
                                        notesCursor.getLong(NOTE_COLUMN_MODIFIED_DATE)
                                )
                        ));
                        // 导出该便签的详细内容
                        String noteId = notesCursor.getString(NOTE_COLUMN_ID);
                        exportNoteToText(noteId, ps);
                    } while (notesCursor.moveToNext());
                }
                notesCursor.close(); // 关闭游标，释放资源
            }
        }

        /**
         * 导出单个便签的详细内容到输出流
         * 区分普通便签和通话便签，分别格式化内容
         * @param noteId 便签ID
         * @param ps 输出流（指向备份文件）
         */
        private void exportNoteToText(String noteId, PrintStream ps) {
            // 查询该便签的详细数据（如文本内容、通话记录信息）
            Cursor dataCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_DATA_URI,       // 便签数据的URI
                    DATA_PROJECTION,              // 要查询的字段
                    DataColumns.NOTE_ID + "=?",   // 查询条件：note_id=noteId
                    new String[] {noteId},        // 条件参数
                    null);                        // 排序方式

            if (dataCursor != null) {
                if (dataCursor.moveToFirst()) { // 遍历便签的所有数据
                    do {
                        String mimeType = dataCursor.getString(DATA_COLUMN_MIME_TYPE);
                        if (DataConstants.CALL_NOTE.equals(mimeType)) { // 通话记录便签
                            // 提取电话号码、通话时间、位置信息
                            String phoneNumber = dataCursor.getString(DATA_COLUMN_PHONE_NUMBER);
                            long callDate = dataCursor.getLong(DATA_COLUMN_CALL_DATE);
                            String location = dataCursor.getString(DATA_COLUMN_CONTENT);

                            // 打印电话号码（非空时）
                            if (!TextUtils.isEmpty(phoneNumber)) {
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), phoneNumber));
                            }
                            // 打印通话时间（格式化）
                            ps.println(String.format(
                                    getFormat(FORMAT_NOTE_CONTENT),
                                    DateFormat.format(
                                            mContext.getString(R.string.format_datetime_mdhm),
                                            callDate
                                    )
                            ));
                            // 打印位置信息（非空时）
                            if (!TextUtils.isEmpty(location)) {
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), location));
                            }
                        } else if (DataConstants.NOTE.equals(mimeType)) { // 普通文本便签
                            String content = dataCursor.getString(DATA_COLUMN_CONTENT);
                            if (!TextUtils.isEmpty(content)) { // 打印文本内容
                                ps.println(String.format(getFormat(FORMAT_NOTE_CONTENT), content));
                            }
                        }
                    } while (dataCursor.moveToNext());
                }
                dataCursor.close(); // 关闭游标，释放资源
            }
            // 便签之间添加分隔符（换行）
            try {
                ps.write(new byte[] {Character.LINE_SEPARATOR, Character.LINE_SEPARATOR});
            } catch (IOException e) {
                Log.e(TAG, "写入分隔符失败：" + e.toString());
            }
        }

        /**
         * 执行文本导出的主逻辑：检查SD卡→创建文件→查询数据→写入文件
         * @return 备份状态（如STATE_SUCCESS）
         */
        public int exportToText() {
            // 检查SD卡是否可用
            if (!externalStorageAvailable()) {
                Log.d(TAG, "SD卡未挂载，无法导出");
                return STATE_SD_CARD_UNMOUONTED;
            }

            // 获取指向备份文件的输出流
            PrintStream ps = getExportToTextPrintStream();
            if (ps == null) {
                Log.e(TAG, "创建输出流失败");
                return STATE_SYSTEM_ERROR;
            }

            // 1. 导出所有文件夹及其包含的便签（排除回收站，包含通话记录文件夹）
            Cursor folderCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    NOTE_PROJECTION,
                    // 查询条件：文件夹类型且不在回收站，或通话记录文件夹
                    "(" + NoteColumns.TYPE + "=" + Notes.TYPE_FOLDER + " AND "
                            + NoteColumns.PARENT_ID + "<>" + Notes.ID_TRASH_FOLER + ") OR "
                            + NoteColumns.ID + "=" + Notes.ID_CALL_RECORD_FOLDER,
                    null,
                    null);

            if (folderCursor != null) {
                if (folderCursor.moveToFirst()) { // 遍历所有文件夹
                    do {
                        // 获取文件夹名（通话记录文件夹使用固定名称）
                        String folderName = "";
                        if (folderCursor.getLong(NOTE_COLUMN_ID) == Notes.ID_CALL_RECORD_FOLDER) {
                            folderName = mContext.getString(R.string.call_record_folder_name); // 从资源获取“通话记录”
                        } else {
                            folderName = folderCursor.getString(NOTE_COLUMN_SNIPPET); // 普通文件夹名
                        }
                        // 打印文件夹名（非空时）
                        if (!TextUtils.isEmpty(folderName)) {
                            ps.println(String.format(getFormat(FORMAT_FOLDER_NAME), folderName));
                        }
                        // 导出该文件夹下的所有便签
                        String folderId = folderCursor.getString(NOTE_COLUMN_ID);
                        exportFolderToText(folderId, ps);
                    } while (folderCursor.moveToNext());
                }
                folderCursor.close(); // 关闭游标
            }

            // 2. 导出根目录下的便签（无文件夹归属的便签，parent_id=0）
            Cursor noteCursor = mContext.getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    NOTE_PROJECTION,
                    NoteColumns.TYPE + "=" + Notes.TYPE_NOTE + " AND " + NoteColumns.PARENT_ID + "=0",
                    null,
                    null);

            if (noteCursor != null) {
                if (noteCursor.moveToFirst()) { // 遍历根目录便签
                    do {
                        // 打印修改时间
                        ps.println(String.format(
                                getFormat(FORMAT_NOTE_DATE),
                                DateFormat.format(
                                        mContext.getString(R.string.format_datetime_mdhm),
                                        noteCursor.getLong(NOTE_COLUMN_MODIFIED_DATE)
                                )
                        ));
                        // 导出便签内容
                        String noteId = noteCursor.getString(NOTE_COLUMN_ID);
                        exportNoteToText(noteId, ps);
                    } while (noteCursor.moveToNext());
                }
                noteCursor.close(); // 关闭游标
            }

            ps.close(); // 关闭输出流
            return STATE_SUCCESS; // 导出成功
        }

        /**
         * 创建SD卡上的备份文件，并返回指向该文件的PrintStream
         * @return 输出流（PrintStream），失败返回null
         */
        private PrintStream getExportToTextPrintStream() {
            // 在SD卡上生成备份文件（路径和名称从资源获取，包含当前日期）
            File file = generateFileMountedOnSDcard(
                    mContext,
                    R.string.file_path,         // 目录路径（如/sdcard/NotesBackup/）
                    R.string.file_name_txt_format // 文件名格式（如notes_%s.txt，%s为日期）
            );
            if (file == null) {
                Log.e(TAG, "创建备份文件失败");
                return null;
            }
            // 记录文件名和目录
            mFileName = file.getName();
            mFileDirectory = mContext.getString(R.string.file_path);

            // 创建输出流
            PrintStream ps = null;
            try {
                FileOutputStream fos = new FileOutputStream(file);
                ps = new PrintStream(fos);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                return null;
            } catch (NullPointerException e) {
                e.printStackTrace();
                return null;
            }
            return ps;
        }
    }

    /**
     * 在SD卡上创建备份文件（含目录）
     * @param context 上下文
     * @param filePathResId 目录路径的资源ID（如R.string.file_path）
     * @param fileNameFormatResId 文件名格式的资源ID（如R.string.file_name_txt_format）
     * @return 创建的文件，失败返回null
     */
    private static File generateFileMountedOnSDcard(Context context, int filePathResId, int fileNameFormatResId) {
        StringBuilder sb = new StringBuilder();
        // 拼接路径：SD卡根目录 + 应用备份目录（如/sdcard/NotesBackup/）
        sb.append(Environment.getExternalStorageDirectory());
        sb.append(context.getString(filePathResId));
        File filedir = new File(sb.toString());

        // 拼接文件名：目录 + 格式化名称（含当前日期，如notes_20240520.txt）
        sb.append(context.getString(
                fileNameFormatResId,
                DateFormat.format(
                        context.getString(R.string.format_date_ymd), // 日期格式（年月日）
                        System.currentTimeMillis()
                )
        ));
        File file = new File(sb.toString());

        // 创建目录和文件
        try {
            if (!filedir.exists()) {
                filedir.mkdir(); // 目录不存在则创建
            }
            if (!file.exists()) {
                file.createNewFile(); // 文件不存在则创建
            }
            return file;
        } catch (SecurityException e) {
            e.printStackTrace(); // 权限不足
        } catch (IOException e) {
            e.printStackTrace(); // 创建文件失败
        }
        return null;
    }
}