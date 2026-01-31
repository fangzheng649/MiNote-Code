package net.micode.notes.ui;

import android.app.Activity;
import android.Manifest;
import android.content.pm.PackageManager;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.appwidget.AppWidgetManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.text.style.BackgroundColorSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import android.widget.EditText;
import android.widget.ImageView;
import android.content.ContentValues;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.util.Base64;
import android.view.ContextMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.TextNote;
import net.micode.notes.model.RichTextEditor;
import net.micode.notes.model.StyleType;
import net.micode.notes.model.WorkingNote;
import net.micode.notes.model.WorkingNote.NoteSettingChangedListener;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ImageManager;
import net.micode.notes.tool.ImageRenderer;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.tool.ResourceParser.TextAppearanceResources;
import net.micode.notes.tool.WordCountManager;
import net.micode.notes.ui.FloatingStyleMenu.OnStyleSelectedListener;
import net.micode.notes.ui.FloatingStyleMenu;
import net.micode.notes.ui.NoteEditText.OnTextViewChangeListener;
import net.micode.notes.search.InNoteSearchManager;
import net.micode.notes.widget.NoteWidgetProvider_2x;
import net.micode.notes.widget.NoteWidgetProvider_4x;
import net.micode.notes.tool.LockManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * 笔记编辑活动类，负责笔记的创建、编辑、显示等核心功能
 * 实现了点击事件监听、笔记设置变化监听和文本视图变化监听接口
 */
public class NoteEditActivity extends Activity implements OnClickListener,
        NoteSettingChangedListener, OnTextViewChangeListener {
        
    /**
     * 头部视图持有者类，用于缓存头部视图中的控件，优化性能
     */
    private class HeadViewHolder {
        public TextView tvModified; // 显示笔记修改时间的文本视图
        public ImageView ibSetBgColor; // 设置背景颜色的按钮
        public TextView tvAlertDate;
        public ImageView ivAlertIcon;
    }

    /**
     * 背景颜色选择按钮映射表
     * 键：按钮资源ID，值：对应的背景颜色资源ID（来自ResourceParser）
     */
    private static final Map<Integer, Integer> sBgSelectorBtnsMap = new HashMap<Integer, Integer>();
    static {
        sBgSelectorBtnsMap.put(R.id.iv_bg_yellow, ResourceParser.YELLOW);
        sBgSelectorBtnsMap.put(R.id.iv_bg_red, ResourceParser.RED);
        sBgSelectorBtnsMap.put(R.id.iv_bg_blue, ResourceParser.BLUE);
        sBgSelectorBtnsMap.put(R.id.iv_bg_green, ResourceParser.GREEN);
        sBgSelectorBtnsMap.put(R.id.iv_bg_white, ResourceParser.WHITE);
    }

    /**
     * 背景颜色选择状态映射表
     * 键：背景颜色资源ID（来自ResourceParser），值：对应的选中状态图标资源ID
     */
    private static final Map<Integer, Integer> sBgSelectorSelectionMap = new HashMap<Integer, Integer>();
    static {
        sBgSelectorSelectionMap.put(ResourceParser.YELLOW, R.id.iv_bg_yellow_select);
        sBgSelectorSelectionMap.put(ResourceParser.RED, R.id.iv_bg_red_select);
        sBgSelectorSelectionMap.put(ResourceParser.BLUE, R.id.iv_bg_blue_select);
        sBgSelectorSelectionMap.put(ResourceParser.GREEN, R.id.iv_bg_green_select);
        sBgSelectorSelectionMap.put(ResourceParser.WHITE, R.id.iv_bg_white_select);
    }

    /**
     * 字体大小选择按钮映射表
     * 键：按钮资源ID，值：对应的字体大小资源ID（来自ResourceParser）
     */
    private static final Map<Integer, Integer> sFontSizeBtnsMap = new HashMap<Integer, Integer>();
    static {
        sFontSizeBtnsMap.put(R.id.ll_font_large, ResourceParser.TEXT_LARGE);
        sFontSizeBtnsMap.put(R.id.ll_font_small, ResourceParser.TEXT_SMALL);
        sFontSizeBtnsMap.put(R.id.ll_font_normal, ResourceParser.TEXT_MEDIUM);
        sFontSizeBtnsMap.put(R.id.ll_font_super, ResourceParser.TEXT_SUPER);
    }

    /**
     * 字体大小选择状态映射表
     * 键：字体大小资源ID（来自ResourceParser），值：对应的选中状态图标资源ID
     */
    private static final Map<Integer, Integer> sFontSelectorSelectionMap = new HashMap<Integer, Integer>();
    static {
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_LARGE, R.id.iv_large_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_SMALL, R.id.iv_small_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_MEDIUM, R.id.iv_medium_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_SUPER, R.id.iv_super_select);
    }

    private static final String TAG = "NoteEditActivity"; // 日志标签

    private HeadViewHolder mNoteHeaderHolder; // 头部视图持有者实例

    private View mHeadViewPanel; // 头部视图面板

    private View mNoteBgColorSelector; // 背景颜色选择器视图

    private View mFontSizeSelector; // 字体大小选择器视图

    private NoteEditText mNoteEditor; // 笔记编辑文本框

    private View mNoteEditorPanel; // 笔记编辑面板

    private WorkingNote mWorkingNote; // 当前正在编辑的笔记对象

    private SharedPreferences mSharedPrefs; // 共享偏好设置，用于存储用户配置
    private int mFontSizeId; // 当前字体大小ID

    private static final String PREFERENCE_FONT_SIZE = "pref_font_size"; // 字体大小偏好设置的键

    private static final int SHORTCUT_ICON_TITLE_MAX_LEN = 10; // 快捷图标标题的最大长度

    public static final String TAG_CHECKED = String.valueOf('\u221A'); // 勾选状态标记（√）
    public static final String TAG_UNCHECKED = String.valueOf('\u25A1'); // 未勾选状态标记（□）

    private LinearLayout mEditTextList; // 列表模式下的编辑框列表

    private String mUserQuery; // 用户查询文本（用于搜索高亮）
    private Pattern mPattern; // 正则表达式模式（用于查询文本高亮）
    
    // 搜索相关成员变量
    private SearchBar mInNoteSearchBar;
    private boolean mIsInSearchMode = false;
    private InNoteSearchManager mInNoteSearchManager;
    private MenuItem mSearchMenuItem;
    
    // 字数统计相关成员变量
    private WordCountManager mWordCountManager;
    private TextView mWordCountText;
    private boolean mWordCountEnabled = true;
    
    // 图片插入相关成员变量
    private static final int REQUEST_PICK_IMAGE = 1001;
    private ImageManager mImageManager;
    private ImageRenderer mImageRenderer;
    private View mLongClickedView; // 保存当前长按的视图，用于上下文菜单操作
    
    // 富文本编辑相关成员变量
    private RichTextEditor mRichTextEditor;
    private FloatingStyleMenu mFloatingStyleMenu;
    private boolean mIsFloatingMenuVisible = false;
    
    // Initial styled content from template
    private CharSequence mInitialContent = null;

    /**
     * 活动创建时调用的方法
     * 初始化布局和活动状态
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.setContentView(R.layout.note_edit); // 设置布局文件

        // 如果没有保存的状态，且初始化活动状态失败，则结束活动
        if (savedInstanceState == null && !initActivityState(getIntent())) {
            finish();
            return;
        }
        initResources(); // 初始化资源和视图
    }

    /**
     * 当活动从保存的状态恢复时调用
     * 用于在内存不足导致活动被销毁后，恢复之前的状态
     */
    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        // 如果保存的状态中包含笔记ID，则恢复对应的笔记
        if (savedInstanceState != null && savedInstanceState.containsKey(Intent.EXTRA_UID)) {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.putExtra(Intent.EXTRA_UID, savedInstanceState.getLong(Intent.EXTRA_UID));
            // 如果恢复状态失败，则结束活动
            if (!initActivityState(intent)) {
                finish();
                return;
            }
            Log.d(TAG, "Restoring from killed activity");
        }
    }

    /**
     * 初始化活动状态，根据传入的意图处理笔记的加载或创建
     * @param intent 传入的意图，包含操作类型和相关数据
     * @return 初始化成功返回true，否则返回false
     */
    private boolean initActivityState(Intent intent) {
        /**
         * 如果用户指定了查看操作（ACTION_VIEW）但未提供笔记ID，
         * 则跳转到笔记列表活动
         */
        mWorkingNote = null;
        // 处理查看已有笔记的操作
        if (TextUtils.equals(Intent.ACTION_VIEW, intent.getAction())) {
            long noteId = intent.getLongExtra(Intent.EXTRA_UID, 0);
            mUserQuery = "";

            /**
             * 从搜索结果启动的情况
             */
            if (intent.hasExtra(SearchManager.EXTRA_DATA_KEY)) {
                noteId = Long.parseLong(intent.getStringExtra(SearchManager.EXTRA_DATA_KEY));
                mUserQuery = intent.getStringExtra(SearchManager.USER_QUERY);
            }

            // 检查笔记是否存在于数据库中
            if (!DataUtils.visibleInNoteDatabase(getContentResolver(), noteId, Notes.TYPE_NOTE)) {
                Intent jump = new Intent(this, NotesListActivity.class);
                startActivity(jump);
                showToast(R.string.error_note_not_exist);
                finish();
                return false;
            } else {
                // 加载笔记
                mWorkingNote = WorkingNote.load(this, noteId);
                if (mWorkingNote == null) {
                    Log.e(TAG, "load note failed with note id" + noteId);
                    finish();
                    return false;
                }
            }
            // 设置软键盘状态：隐藏且调整布局大小
            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        // 处理创建或编辑新笔记的操作
        else if(TextUtils.equals(Intent.ACTION_INSERT_OR_EDIT, intent.getAction())) {
            // 新笔记
            long folderId = intent.getLongExtra(Notes.INTENT_EXTRA_FOLDER_ID, 0);
            int widgetId = intent.getIntExtra(Notes.INTENT_EXTRA_WIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
            int widgetType = intent.getIntExtra(Notes.INTENT_EXTRA_WIDGET_TYPE,
                    Notes.TYPE_WIDGET_INVALIDE);
            int bgResId = intent.getIntExtra(Notes.INTENT_EXTRA_BACKGROUND_ID,
                    ResourceParser.getDefaultBgId(this));

            // 解析通话记录笔记
            String phoneNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
            long callDate = intent.getLongExtra(Notes.INTENT_EXTRA_CALL_DATE, 0);
            if (callDate != 0 && phoneNumber != null) {
                if (TextUtils.isEmpty(phoneNumber)) {
                    Log.w(TAG, "The call record number is null");
                }
                long noteId = 0;
                // 检查是否已存在该通话记录对应的笔记
                if ((noteId = DataUtils.getNoteIdByPhoneNumberAndCallDate(getContentResolver(),
                        phoneNumber, callDate)) > 0) {
                    mWorkingNote = WorkingNote.load(this, noteId);
                    if (mWorkingNote == null) {
                        Log.e(TAG, "load call note failed with note id" + noteId);
                        finish();
                        return false;
                    }
                } else {
                    // 创建新的通话记录笔记
                    mWorkingNote = WorkingNote.createEmptyNote(this, folderId, widgetId,
                            widgetType, bgResId);
                    mWorkingNote.convertToCallNote(phoneNumber, callDate);
                }
            } else {
                // 创建普通空笔记
                mWorkingNote = WorkingNote.createEmptyNote(this, folderId, widgetId, widgetType,
                        bgResId);
            }

            // Handle template content
            if (intent.hasExtra(Intent.EXTRA_TEXT)) {
                CharSequence content = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
                if (!TextUtils.isEmpty(content)) {
                    mWorkingNote.setWorkingText(content.toString());
                    mInitialContent = content;
                }
            }
            // Handle template title
            if (intent.hasExtra(Intent.EXTRA_TITLE)) {
                String title = intent.getStringExtra(Intent.EXTRA_TITLE);
                if (!TextUtils.isEmpty(title)) {
                    mWorkingNote.setTitle(title);
                }
            }

            // 设置软键盘状态：可见且调整布局大小
            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        } else {
            Log.e(TAG, "Intent not specified action, should not support");
            finish();
            return false;
        }
        // 设置笔记设置变化监听器
        mWorkingNote.setOnSettingStatusChangedListener(this);
        return true;
    }

    /**
     * 活动恢复时调用的方法
     * 初始化笔记显示界面
     */
    @Override
    protected void onResume() {
        super.onResume();
        initNoteScreen();
        showAlertHeader();
    }

    /**
     * 初始化笔记显示界面
     * 设置字体样式、笔记内容、背景颜色等
     */
    private void initNoteScreen() {
        // 设置编辑器的字体样式
        mNoteEditor.setTextAppearance(this, TextAppearanceResources
                .getTexAppearanceResource(mFontSizeId));
        // 根据笔记模式（列表模式/普通模式）显示内容
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(mWorkingNote.getContent());
        } else {
            // 直接设置文本，不经过HTML转换，确保换行符被正确显示
            if (mInitialContent != null) {
                mNoteEditor.setText(mInitialContent);
                mInitialContent = null;
            } else {
                mNoteEditor.setText(mWorkingNote.getContent());
            }
            mNoteEditor.setSelection(mNoteEditor.getText().length());
        }
        // 隐藏所有背景颜色选择的选中状态图标
        for (Integer id : sBgSelectorSelectionMap.keySet()) {
            findViewById(sBgSelectorSelectionMap.get(id)).setVisibility(View.GONE);
        }
        
        // Force White Background
        mNoteEditorPanel.setBackgroundColor(getResources().getColor(android.R.color.white));
        // mHeadViewPanel.setBackgroundResource(mWorkingNote.getTitleBgResId()); // Removed header panel

        // 设置修改时间的显示格式
        mNoteHeaderHolder.tvModified.setText(DateUtils.formatDateTime(this,
                mWorkingNote.getModifiedDate(), DateUtils.FORMAT_SHOW_DATE
                        | DateUtils.FORMAT_NUMERIC_DATE | DateUtils.FORMAT_SHOW_TIME
                        | DateUtils.FORMAT_SHOW_YEAR));

        // 加载并显示笔记中的图片
        loadAndDisplayImages();
    }
    
    /**
     * 加载并显示笔记中的图片
     */
    private void loadAndDisplayImages() {
        Log.d(TAG, "Loading images for note: " + mWorkingNote.getNoteId());
        
        // 只有当笔记已经保存到数据库时才加载图片
        if (mWorkingNote.existInDatabase()) {
            // 使用直接的字段名来查询图片数据
            String[] projection = {
                DataColumns.ID,
                DataColumns.CONTENT,   // Base64编码的图片数据
                DataColumns.DATA1,      // 图片宽度
                DataColumns.DATA2,      // 图片高度 
                DataColumns.DATA3       // 图片格式
            };
            
            String selection = DataColumns.NOTE_ID + "=? AND " + DataColumns.MIME_TYPE + "=?";
            String[] selectionArgs = {
                String.valueOf(mWorkingNote.getNoteId()), 
                Notes.ImageNote.CONTENT_ITEM_TYPE
            };
            
            Cursor cursor = getContentResolver().query(
                    Notes.CONTENT_DATA_URI,
                    projection,
                    selection,
                    selectionArgs,
                    null);
            
            if (cursor != null) {
                Log.d(TAG, "Found " + cursor.getCount() + " image records");
                
                // 查找正确的容器来添加图片
                LinearLayout svNoteEdit = findViewById(R.id.sv_note_edit);
                
                if (cursor.moveToFirst()) {
                    do {
                        try {
                            long dataId = cursor.getLong(0);
                            String base64Image = cursor.getString(1);
                            int width = cursor.getInt(2);
                            int height = cursor.getInt(3);
                            String format = cursor.getString(4);
                            
                            Log.d(TAG, "Processing image data ID: " + dataId);
                            Log.d(TAG, "Image dimensions: " + width + "x" + height + ", format: " + format);
                            
                            if (TextUtils.isEmpty(base64Image)) {
                                Log.e(TAG, "Base64 image data is empty for ID: " + dataId);
                                continue;
                            }
                            
                            Log.d(TAG, "Base64 image length: " + base64Image.length() + " characters");
                            
                            // 显示Base64编码的前20个字符，以便调试
                            String preview = base64Image.substring(0, Math.min(20, base64Image.length()));
                            Log.d(TAG, "Base64 image preview: " + preview + "...");
                            
                            // 解码并显示图片
                            Bitmap bitmap = mImageManager.base64ToBitmap(base64Image);
                            if (bitmap != null) {
                                Log.d(TAG, "Successfully decoded bitmap, size: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                                
                                // 直接创建ImageView并显示
                            ImageView imageView = new ImageView(this);
                            imageView.setImageBitmap(bitmap);
                            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                            
                            // 设置布局参数
                            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT);
                            params.gravity = Gravity.CENTER;
                            params.setMargins(0, 16, 0, 16);
                            imageView.setLayoutParams(params);
                            
                            // 保存图片数据ID到ImageView的tag中，用于后续操作
                            imageView.setTag(dataId);
                            
                            // 添加长按事件，显示上下文菜单
            imageView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    // 保存当前长按的视图，以便在onContextItemSelected中使用
                    mLongClickedView = v;
                    registerForContextMenu(v);
                    openContextMenu(v);
                    unregisterForContextMenu(v);
                    return true;
                }
            });
                            
                            // 添加到sv_note_edit中
                            svNoteEdit.addView(imageView);
                            Log.d(TAG, "Successfully added image view to sv_note_edit with data ID: " + dataId);
                            } else {
                                Log.e(TAG, "Failed to decode bitmap for ID: " + dataId);
                                // 显示错误信息
                                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error loading image from database", e);
                            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                        }
                    } while (cursor.moveToNext());
                }
                cursor.close();
            } else {
                Log.e(TAG, "Failed to query image data");
            }
        } else {
            Log.d(TAG, "Note does not exist in database yet, skipping image loading");
        }
    }

    /**
     * 显示提醒头部信息
     * 根据提醒时间是否过期显示不同内容
     */
    private void showAlertHeader() {
        if (mWorkingNote.hasClockAlert()) {
            long time = System.currentTimeMillis();
            if (time > mWorkingNote.getAlertDate()) {
                mNoteHeaderHolder.tvAlertDate.setText(R.string.note_alert_expired); // 提醒已过期
            } else {
                // 显示相对时间（如"30分钟后"）
                mNoteHeaderHolder.tvAlertDate.setText(DateUtils.getRelativeTimeSpanString(
                        mWorkingNote.getAlertDate(), time, DateUtils.MINUTE_IN_MILLIS));
            }
            mNoteHeaderHolder.tvAlertDate.setVisibility(View.VISIBLE);
            mNoteHeaderHolder.ivAlertIcon.setVisibility(View.VISIBLE);
        } else {
            // 没有提醒时隐藏相关视图
            mNoteHeaderHolder.tvAlertDate.setVisibility(View.GONE);
            mNoteHeaderHolder.ivAlertIcon.setVisibility(View.GONE);
        };
    }

    /**
     * 当活动收到新的意图时调用
     * 重新初始化活动状态
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        initActivityState(intent);
    }

    /**
     * 当活动状态需要保存时调用
     * 保存当前正在编辑的笔记ID
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        /**
         * 对于没有ID的新笔记，应先保存以生成ID。
         * 如果编辑的笔记不值得保存，则没有ID，相当于创建新笔记
         */
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        outState.putLong(Intent.EXTRA_UID, mWorkingNote.getNoteId());
        Log.d(TAG, "Save working note id: " + mWorkingNote.getNoteId() + " onSaveInstanceState");
    }

    /**
     * 分发触摸事件
     * 用于处理背景颜色选择器和字体大小选择器的点击外部关闭逻辑
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        // 如果背景颜色选择器可见且触摸点不在其范围内，则隐藏它
        if (mNoteBgColorSelector.getVisibility() == View.VISIBLE
                && !inRangeOfView(mNoteBgColorSelector, ev)) {
            mNoteBgColorSelector.setVisibility(View.GONE);
            return true;
        }

        // 如果字体大小选择器可见且触摸点不在其范围内，则隐藏它
        if (mFontSizeSelector.getVisibility() == View.VISIBLE
                && !inRangeOfView(mFontSizeSelector, ev)) {
            mFontSizeSelector.setVisibility(View.GONE);
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    /**
     * 判断触摸事件是否在指定视图范围内
     * @param view 目标视图
     * @param ev 触摸事件
     * @return 触摸点在视图范围内返回true，否则返回false
     */
    private boolean inRangeOfView(View view, MotionEvent ev) {
        int []location = new int[2];
        view.getLocationOnScreen(location); // 获取视图在屏幕上的位置
        int x = location[0];
        int y = location[1];
        // 判断触摸点是否在视图的边界内
        if (ev.getX() < x
                || ev.getX() > (x + view.getWidth())
                || ev.getY() < y
                || ev.getY() > (y + view.getHeight())) {
            return false;
        }
        return true;
    }
    /**
     * 初始化界面资源和视图组件
     * 包括标题栏、编辑器、背景颜色选择器、字体大小选择器等
     */
    private void initResources() {
        // 获取标题栏面板视图 (Removed in new layout)
        mHeadViewPanel = null; 
        
        // Setup new Top Bar Buttons (Moved to content header)
        // findViewById(R.id.btn_back).setOnClickListener(this); // Back button is gone
        View searchBtn = findViewById(R.id.btn_search);
        if (searchBtn != null) searchBtn.setOnClickListener(this);
        
        View alertBtn = findViewById(R.id.btn_alert);
        if (alertBtn != null) alertBtn.setOnClickListener(this);
        
        View lockBtn = findViewById(R.id.btn_lock);
        if (lockBtn != null) lockBtn.setOnClickListener(this);

        View menuBtn = findViewById(R.id.btn_menu_edit);
        if (menuBtn != null) menuBtn.setOnClickListener(this);

        View bgColorBtn = findViewById(R.id.btn_set_bg_color);
        if (bgColorBtn != null) bgColorBtn.setOnClickListener(this);

        // 初始化标题栏视图持有者
        mNoteHeaderHolder = new HeadViewHolder();
        mNoteHeaderHolder.tvModified = (TextView) findViewById(R.id.tv_modified_date); 
        mNoteHeaderHolder.ibSetBgColor = new ImageView(this); // Dummy
        
        mNoteHeaderHolder.tvAlertDate = new TextView(this); // Dummy
        mNoteHeaderHolder.ivAlertIcon = new ImageView(this); // Dummy

        // 获取笔记编辑器和其容器
        mNoteEditor = (NoteEditText) findViewById(R.id.note_edit_view);
        mNoteEditorPanel = findViewById(R.id.sv_note_edit);

        // 初始化背景颜色选择器
        mNoteBgColorSelector = findViewById(R.id.note_bg_color_selector);
        // 为所有背景颜色选择按钮绑定点击事件
        for (int id : sBgSelectorBtnsMap.keySet()) {
            ImageView iv = (ImageView) findViewById(id);
            iv.setOnClickListener(this);
        }

        // 初始化字体大小选择器
        mFontSizeSelector = findViewById(R.id.font_size_selector);
        // 为所有字体大小选择按钮绑定点击事件
        for (int id : sFontSizeBtnsMap.keySet()) {
            View view = findViewById(id);
            view.setOnClickListener(this);
        };

        // 获取SharedPreferences用于存储字体大小设置
        mSharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        // 从SharedPreferences读取保存的字体大小ID，默认使用默认字体大小
        mFontSizeId = mSharedPrefs.getInt(PREFERENCE_FONT_SIZE, ResourceParser.BG_DEFAULT_FONT_SIZE);
        /**
         * 修复SharedPreferences中存储的资源ID可能超出资源长度的问题
         * 若超出则使用默认字体大小
         */
        if(mFontSizeId >= TextAppearanceResources.getResourcesSize()) {
            mFontSizeId = ResourceParser.BG_DEFAULT_FONT_SIZE;
        }

        // 获取清单模式下的编辑框列表容器
        mEditTextList = (LinearLayout) findViewById(R.id.note_edit_list);
        
        // 初始化图片相关管理器
        mImageManager = ImageManager.getInstance(this);
        mImageRenderer = ImageRenderer.getInstance(this);
        
        // 初始化内部搜索功能
        initInNoteSearch();
        
        // 初始化字数统计功能
        initWordCount();
        
        // 初始化富文本编辑功能
        initRichTextEditing();
    }
    
    /**
     * 初始化便签内部搜索功能
     */
    private void initInNoteSearch() {
        // 初始化内部搜索管理器
        mInNoteSearchManager = new InNoteSearchManager();
        mInNoteSearchManager.setOnSearchPositionListener(new InNoteSearchManager.OnSearchPositionListener() {
            @Override
            public void onSearchResultsUpdated(int totalMatches) {
                // 搜索结果更新时，更新编辑器文本
                updateEditorWithHighlight();
            }
            
            @Override
            public void onSearchPositionChanged(InNoteSearchManager.SearchPosition position) {
                // 搜索位置变化时，滚动到对应位置
                scrollToMatchPosition(position);
            }
            
            @Override
            public void onNoMatchesFound() {
                // 未找到匹配结果时，恢复正常文本显示
                updateEditorWithHighlight();
            }
        });
        
        // 初始化内部搜索栏
        mInNoteSearchBar = findViewById(R.id.in_note_search_bar);
        mInNoteSearchBar.setOnSearchListener(new SearchBar.OnSearchListener() {
            @Override
            public void onSearch(String query) {
                // 执行内部搜索
                performInNoteSearch(query);
            }
            
            @Override
            public void onClear() {
                // 清除搜索内容
                clearInNoteSearch();
            }
            
            @Override
            public void onNext() {
                // 跳转到下一处匹配结果
                mInNoteSearchManager.findNext();
            }
            
            @Override
            public void onClose() {
                // 关闭搜索模式
                exitInNoteSearchMode();
            }
        });
    }
    
    /**
     * 初始化字数统计功能
     */
    private void initWordCount() {
        // 创建字数统计管理器
        mWordCountManager = new WordCountManager();
        
        // 初始化字数显示控件
        mWordCountText = new TextView(this);
        mWordCountText.setText("（字数：0）");
        mWordCountText.setTextSize(12);
        mWordCountText.setTextColor(0x88000000); // 半透明黑色
        
        // 设置布局参数，将控件添加到右下角
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        params.setMargins(0, 0, 16, 16); // 右边和底部边距
        
        // 获取编辑面板容器并添加字数统计控件
        LinearLayout editPanel = findViewById(R.id.sv_note_edit);
        editPanel.addView(mWordCountText, params);
        
        // 设置统计结果监听器
        mWordCountManager.setOnWordCountListener(new WordCountManager.OnWordCountListener() {
            @Override
            public void onWordCountUpdated(int count) {
                if (mWordCountEnabled) {
                    mWordCountText.setText(String.format("（字数：%d）", count));
                }
            }
        });
        
        // 监听文本变化，实时更新字数
        setupTextChangeListener();
        
        // 初始统计现有文本
        updateWordCount();
    }

    /**
     * 设置文本变化监听器，实时更新字数统计
     */
    private void setupTextChangeListener() {
        // 普通编辑模式下的文本变化监听
        mNoteEditor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // 无需处理
            }
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 实时更新字数统计
                updateWordCount();
            }
            
            @Override
            public void afterTextChanged(Editable s) {
                // 无需处理
            }
        });
        
        // 清单模式下的文本变化监听会在switchToListMode方法中设置
    }
    
    /**
     * 更新字数统计
     */
    private void updateWordCount() {
        if (mWordCountEnabled && mWordCountManager != null) {
            String content = "";
            if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
                // 清单模式下，获取所有编辑框的内容
                content = getWorkingTextForCount();
            } else {
                // 普通模式下，直接获取编辑器内容
                content = mNoteEditor.getText().toString();
            }
            mWordCountManager.countWordsAsync(content);
        }
    }
    
    /**
     * 获取清单模式下的所有文本内容，用于字数统计
     */
    private String getWorkingTextForCount() {
        StringBuilder content = new StringBuilder();
        // 在清单模式下，遍历所有编辑框获取内容
        for (int i = 0; i < mEditTextList.getChildCount(); i++) {
            View view = mEditTextList.getChildAt(i);
            NoteEditText editText = view.findViewById(R.id.et_edit_text);
            if (editText != null) {
                String text = editText.getText().toString();
                if (!TextUtils.isEmpty(text)) {
                    content.append(text);
                    content.append("\n");
                }
            }
        }
        return content.toString();
    }

    /**
     * 活动暂停时调用
     * 保存当前笔记内容并清除设置面板状态
     */
    @Override
    protected void onPause() {
        super.onPause();
        // 保存笔记并打印日志
        if(saveNote()) {
            Log.d(TAG, "Note data was saved with length:" + mWorkingNote.getContent().length());
        }
        // 清除设置面板（如背景选择器、字体选择器）的显示状态
        clearSettingState();
    }

    /**
     * 更新桌面小部件
     * 根据笔记关联的小部件类型发送更新广播
     */
    private void updateWidget() {
        Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        // 根据小部件类型设置对应的广播接收者
        if (mWorkingNote.getWidgetType() == Notes.TYPE_WIDGET_2X) {
            intent.setClass(this, NoteWidgetProvider_2x.class);
        } else if (mWorkingNote.getWidgetType() == Notes.TYPE_WIDGET_4X) {
            intent.setClass(this, NoteWidgetProvider_4x.class);
        } else {
            Log.e(TAG, "Unspported widget type");
            return;
        }

        // 传入小部件ID并发送广播
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[] {
                mWorkingNote.getWidgetId()
        });

        sendBroadcast(intent);
        setResult(RESULT_OK, intent);
    }

    /**
     * 初始化富文本编辑功能
     */
    private void initRichTextEditing() {
        // 创建RichTextEditor实例
        mRichTextEditor = new RichTextEditor(mNoteEditor);
        
        // 创建FloatingStyleMenu实例
        mFloatingStyleMenu = new FloatingStyleMenu(this);
        
        // 设置样式选择监听器
        mFloatingStyleMenu.setOnStyleSelectedListener(new OnStyleSelectedListener() {
            @Override
            public void onStyleSelected(StyleType styleType) {
                // 应用或切换样式
                mRichTextEditor.toggleStyle(styleType);
                // 立即更新按钮状态，实现实时反馈
                mFloatingStyleMenu.updateButtonStates(mRichTextEditor);
                // 保存笔记内容
                saveNote();
            }
        });
        
        // 设置文本选择监听器，当选择文本时显示浮动样式菜单
        mNoteEditor.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                // 显示浮动样式菜单
                showFloatingStyleMenu();
                return false;
            }
        });
        
        // 设置文本选择变化监听器
        mNoteEditor.setOnSelectionChangedListener(new NoteEditText.OnSelectionChangedListener() {
            @Override
            public void onSelectionChanged(View v, int selStart, int selEnd) {
                // 只有当文本被选中且长度大于0时显示浮动菜单
                if (selStart != selEnd && selEnd > selStart) {
                    showFloatingStyleMenu();
                    // 更新按钮状态
                    mFloatingStyleMenu.updateButtonStates(mRichTextEditor);
                } else {
                    // 没有文本被选中时隐藏浮动菜单
                    hideFloatingStyleMenu();
                }
            }
        });
        
        // 设置内容变化监听器，自动保存内容
        mRichTextEditor.setOnContentChangedListener(new RichTextEditor.OnContentChangedListener() {
            @Override
            public void onContentChanged(String content) {
                // 自动保存内容
                saveNote();
            }
        });
    }
    
    /**
     * 显示浮动样式菜单
     */
    private void showFloatingStyleMenu() {
        if (mFloatingStyleMenu != null && !mIsFloatingMenuVisible) {
            // 更新按钮状态
            mFloatingStyleMenu.updateButtonStates(mRichTextEditor);
            
            // 固定菜单显示位置：屏幕底部中央，距离底部20dp
            int y = mNoteEditor.getHeight() - 100;
            int screenWidth = getWindowManager().getDefaultDisplay().getWidth();
            
            // 先显示菜单，然后将其位置调整到屏幕底部中央
            mFloatingStyleMenu.show(mNoteEditor, 0, y);
            
            // 测量菜单宽度后重新定位
            mFloatingStyleMenu.getContentView().measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            int menuWidth = mFloatingStyleMenu.getContentView().getMeasuredWidth();
            int x = (screenWidth - menuWidth) / 2;
            
            // 更新菜单位置
            mFloatingStyleMenu.update(mNoteEditor, x, y, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            
            mIsFloatingMenuVisible = true;
        }
    }
    
    /**
     * 隐藏浮动样式菜单
     */
    private void hideFloatingStyleMenu() {
        if (mFloatingStyleMenu != null && mIsFloatingMenuVisible) {
            mFloatingStyleMenu.dismiss();
            mIsFloatingMenuVisible = false;
        }
    }
    
    /**
     * Move current note to a folder
     */
    private void moveToFolder() {
        // Query for folders
        String selection = NoteColumns.TYPE + "=? AND " + NoteColumns.PARENT_ID + "<>? AND " + NoteColumns.ID + "<>?";
        // If current folder is not root, allow moving to root
        if (mWorkingNote.getFolderId() != Notes.ID_ROOT_FOLDER) {
             selection = "(" + selection + ") OR (" + NoteColumns.ID + "=" + Notes.ID_ROOT_FOLDER + ")";
        }

        final String finalSelection = selection;
        final String[] selectionArgs = new String[] {
                String.valueOf(Notes.TYPE_FOLDER),
                String.valueOf(Notes.ID_TRASH_FOLER),
                String.valueOf(mWorkingNote.getFolderId())
        };
        
        new android.os.AsyncTask<Void, Void, Cursor>() {
            @Override
            protected Cursor doInBackground(Void... params) {
                return getContentResolver().query(
                    Notes.CONTENT_NOTE_URI,
                    FoldersListAdapter.PROJECTION,
                    finalSelection,
                    selectionArgs,
                    NoteColumns.MODIFIED_DATE + " DESC");
            }
            
            @Override
            protected void onPostExecute(Cursor cursor) {
                if (cursor != null) {
                    showFolderListMenu(cursor);
                } else {
                    Toast.makeText(NoteEditActivity.this, "Failed to query folders", Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }

    private void showFolderListMenu(Cursor cursor) {
        if (cursor.getCount() == 0) {
            Toast.makeText(this, "No other folders available", Toast.LENGTH_SHORT).show();
            cursor.close();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.menu_title_select_folder);
        final FoldersListAdapter adapter = new FoldersListAdapter(this, cursor);
        builder.setAdapter(adapter, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                long newFolderId = adapter.getItemId(which);
                mWorkingNote.setFolderId(newFolderId);
                saveNote();
                Toast.makeText(NoteEditActivity.this, R.string.menu_move, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        builder.show();
    }

    /**
     * Show popup menu for edit activity
     */
    private void showPopupMenu(View anchor) {
        android.content.Context wrapper = new android.view.ContextThemeWrapper(this, R.style.RoundedPopupMenuTheme);
        android.widget.PopupMenu popup = new android.widget.PopupMenu(wrapper, anchor);
        // Inflate the same menu as the activity options menu
        if (mWorkingNote.getFolderId() == Notes.ID_CALL_RECORD_FOLDER) {
            popup.getMenuInflater().inflate(R.menu.call_note_edit, popup.getMenu());
        } else {
            popup.getMenuInflater().inflate(R.menu.note_edit, popup.getMenu());
        }
        
        Menu menu = popup.getMenu();
        
        // Update menu items based on state (similar to onPrepareOptionsMenu)
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            MenuItem item = menu.findItem(R.id.menu_list_mode);
            if (item != null) item.setTitle(R.string.menu_normal_mode);
        } else {
            MenuItem item = menu.findItem(R.id.menu_list_mode);
            if (item != null) item.setTitle(R.string.menu_list_mode);
        }
        
        if (mWorkingNote.isPinned()) {
            MenuItem item = menu.findItem(R.id.menu_pin);
            if (item != null) item.setVisible(false);
        } else {
            MenuItem item = menu.findItem(R.id.menu_unpin);
            if (item != null) item.setVisible(false);
        }
        
        // Hide items already available on the top bar to avoid clutter
        MenuItem searchItem = menu.findItem(R.id.menu_search);
        if (searchItem != null) searchItem.setVisible(false);

        MenuItem alertItem = menu.findItem(R.id.menu_alert);
        if (alertItem != null) alertItem.setVisible(false);
        
        MenuItem lockItem = menu.findItem(R.id.menu_lock);
        if (lockItem != null) lockItem.setVisible(false);
        
        MenuItem unlockItem = menu.findItem(R.id.menu_unlock);
        if (unlockItem != null) unlockItem.setVisible(false);

        popup.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                return onOptionsItemSelected(item);
            }
        });
        setForceShowIcon(popup);
        popup.show();
    }

    private void setForceShowIcon(android.widget.PopupMenu popupMenu) {
        try {
            java.lang.reflect.Field field = popupMenu.getClass().getDeclaredField("mPopup");
            field.setAccessible(true);
            Object menuPopupHelper = field.get(popupMenu);
            Class<?> classPopupHelper = Class.forName(menuPopupHelper.getClass().getName());
            java.lang.reflect.Method setForceIcons = classPopupHelper.getMethod("setForceShowIcon", boolean.class);
            setForceIcons.invoke(menuPopupHelper, true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 处理视图点击事件
     * 包括背景颜色设置、字体大小设置等按钮的点击逻辑
     */
    public void onClick(View v) {
        int id = v.getId();
        // Top Bar Actions
        /* 
        if (id == R.id.btn_back) {
            onBackPressed();
            return;
        } else 
        */
        if (id == R.id.btn_search) {
            enterInNoteSearchMode();
            return;
        } else if (id == R.id.btn_alert) {
             if (mWorkingNote.hasClockAlert()) {
                showReminderActionDialog();
            } else {
                setReminder();
            }
            return;
        } else if (id == R.id.btn_lock) {
            boolean locked = LockManager.getInstance(this).isLocked(mWorkingNote.getNoteId());
            if (locked) {
                 // Unlock logic
                 final android.app.Dialog unlockDialog = new android.app.Dialog(this);
                unlockDialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
                unlockDialog.setContentView(R.layout.dialog_confirm_unlock);
                // ... (existing unlock dialog setup code simplified for brevity, assume layout exists or reuse logic)
                 // For now, let's reuse the logic from onOptionsItemSelected by simulating or extracting
                 // But since we are here, let's just show unlock dialog
                 // (Reusing the code block from menu_unlock)
                 if (unlockDialog.getWindow() != null) {
                    unlockDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                    unlockDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                    unlockDialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
                }
                unlockDialog.findViewById(R.id.btn_yes).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        LockManager.getInstance(NoteEditActivity.this).unlock(mWorkingNote.getNoteId());
                        Toast.makeText(NoteEditActivity.this, R.string.success_unlocked, Toast.LENGTH_SHORT).show();
                        updateLockButtonState();
                        unlockDialog.dismiss();
                    }
                });
                unlockDialog.findViewById(R.id.btn_no).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        unlockDialog.dismiss();
                    }
                });
                unlockDialog.show();
            } else {
                showSetPasswordDialog();
            }
            return;
        } else if (id == R.id.btn_menu_edit) {
            Log.d(TAG, "Edit Menu button clicked");
            showPopupMenu(v);
            return;
        }

        // 处理背景颜色选择按钮点击
        if (id == R.id.btn_set_bg_color) {
            // 显示背景颜色选择器
            mNoteBgColorSelector.setVisibility(View.VISIBLE);
            // 显示当前选中的背景颜色对应的指示器
            findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                    View.VISIBLE);
        }
        // 处理背景颜色选择器中的按钮点击
        else if (sBgSelectorBtnsMap.containsKey(id)) {
            // 隐藏之前选中的背景颜色指示器
            findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                    View.GONE);
            // 更新笔记的背景颜色ID
            mWorkingNote.setBgColorId(sBgSelectorBtnsMap.get(id));
            // 隐藏背景颜色选择器
            mNoteBgColorSelector.setVisibility(View.GONE);
        }
        // 处理字体大小选择器中的按钮点击
        else if (sFontSizeBtnsMap.containsKey(id)) {
            // 隐藏之前选中的字体大小指示器
            findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.GONE);
            // 更新字体大小ID并保存到SharedPreferences
            mFontSizeId = sFontSizeBtnsMap.get(id);
            mSharedPrefs.edit().putInt(PREFERENCE_FONT_SIZE, mFontSizeId).commit();
            // 显示新选中的字体大小指示器
            findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.VISIBLE);

            // 根据当前模式（清单/普通）更新字体样式
            if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
                getWorkingText();
                switchToListMode(mWorkingNote.getContent());
            } else {
                mNoteEditor.setTextAppearance(this,
                        TextAppearanceResources.getTexAppearanceResource(mFontSizeId));
            }
            // 隐藏字体大小选择器
            mFontSizeSelector.setVisibility(View.GONE);
        }
    }

    /**
     * 处理返回键点击事件
     * 优先关闭设置面板，否则保存笔记并返回
     */
    @Override
    public void onBackPressed() {
        // 若关闭了设置面板则直接返回
        if(clearSettingState()) {
            return;
        }

        // 保存笔记并执行默认返回操作
        saveNote();
        super.onBackPressed();
    }

    /**
     * 清除设置面板的显示状态
     * 隐藏背景颜色选择器和字体大小选择器
     * @return 若有面板被隐藏则返回true，否则返回false
     */
    private boolean clearSettingState() {
        if (mNoteBgColorSelector.getVisibility() == View.VISIBLE) {
            mNoteBgColorSelector.setVisibility(View.GONE);
            return true;
        } else if (mFontSizeSelector.getVisibility() == View.VISIBLE) {
            mFontSizeSelector.setVisibility(View.GONE);
            return true;
        }
        return false;
    }

    /**
     * 背景颜色改变时调用
     * 更新背景颜色指示器和相关面板的背景资源
     */
    public void onBackgroundColorChanged() {
        // 显示当前选中的背景颜色指示器
        findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                View.VISIBLE);
        // 更新编辑器面板和标题栏的背景资源
        mNoteEditorPanel.setBackgroundResource(mWorkingNote.getBgColorResId());
        // mHeadViewPanel.setBackgroundResource(mWorkingNote.getTitleBgResId()); // Removed
    }

    /**
     * 准备菜单时调用
     * 根据笔记状态动态调整菜单选项
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (isFinishing()) {
            return true;
        }
        // 清除设置面板状态
        clearSettingState();
        // 清空现有菜单
        menu.clear();
        // 根据笔记所在文件夹加载对应的菜单资源
        if (mWorkingNote.getFolderId() == Notes.ID_CALL_RECORD_FOLDER) {
            getMenuInflater().inflate(R.menu.call_note_edit, menu);
        } else {
            getMenuInflater().inflate(R.menu.note_edit, menu);
        }
        // 根据当前模式（清单/普通）更新菜单文字
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            menu.findItem(R.id.menu_list_mode).setTitle(R.string.menu_normal_mode);
        } else {
            menu.findItem(R.id.menu_list_mode).setTitle(R.string.menu_list_mode);
        }
        
        // 根据笔记置顶状态显示对应的菜单选项
        if (mWorkingNote.isPinned()) {
            menu.findItem(R.id.menu_pin).setVisible(false);
        } else {
            menu.findItem(R.id.menu_unpin).setVisible(false);
        }
        
        // 添加搜索菜单项
        mSearchMenuItem = menu.findItem(R.id.menu_search);
        if (mSearchMenuItem != null) {
            mSearchMenuItem.setVisible(true);
        }
        
        boolean locked = net.micode.notes.tool.LockManager.getInstance(this)
                .isLocked(mWorkingNote.getNoteId());
        MenuItem lockItem = menu.findItem(R.id.menu_lock);
        MenuItem unlockItem = menu.findItem(R.id.menu_unlock);
        if (unlockItem != null && lockItem != null) {
            if (locked) {
                unlockItem.setVisible(true);
                lockItem.setVisible(false);
            } else {
                unlockItem.setVisible(false);
                lockItem.setVisible(true);
            }
        }
        return true;
    }

    /**
     * 处理菜单选项点击事件
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_new_note:
                // 创建新笔记
                createNewNote();
                break;
            case R.id.menu_delete:
                // 显示删除确认对话框
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(getString(R.string.alert_title_delete));
                builder.setIcon(android.R.drawable.ic_dialog_alert);
                builder.setMessage(getString(R.string.alert_message_delete_note));
                builder.setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                // 确认删除当前笔记并关闭活动
                                deleteCurrentNote();
                                finish();
                            }
                        });
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.show();
                break;
            case R.id.menu_font_size:
                // 显示字体大小选择器并高亮当前选中项
                mFontSizeSelector.setVisibility(View.VISIBLE);
                findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.VISIBLE);
                break;
            case R.id.menu_list_mode:
                // 切换清单模式和普通模式
                mWorkingNote.setCheckListMode(mWorkingNote.getCheckListMode() == 0 ?
                        TextNote.MODE_CHECK_LIST : 0);
                break;
            case R.id.menu_share:
                // 分享笔记内容
                getWorkingText();
                sendTo(this, mWorkingNote.getContent());
                break;
            case R.id.menu_send_to_desktop:
                // 将笔记发送到桌面（创建快捷方式）
                sendToDesktop();
                break;
            case R.id.menu_alert:
                if (mWorkingNote.hasClockAlert()) {
                    showReminderActionDialog();
                } else {
                    setReminder();
                }
                break;
            case R.id.menu_pin:
                // 置顶笔记
                mWorkingNote.setPinned(true);
                break;
            case R.id.menu_unpin:
                // 取消置顶笔记
                mWorkingNote.setPinned(false);
                break;
            case R.id.menu_search:
                // 进入便签内部搜索模式
                enterInNoteSearchMode();
                break;
            case R.id.menu_insert_image:
                // 处理插入图片操作
                pickImageFromGallery();
                break;
            case R.id.menu_unlock:
                final android.app.Dialog unlockDialog = new android.app.Dialog(this);
                unlockDialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
                unlockDialog.setContentView(R.layout.dialog_confirm_unlock);
                if (unlockDialog.getWindow() != null) {
                    unlockDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                    unlockDialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                    unlockDialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
                }
                
                unlockDialog.findViewById(R.id.btn_yes).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        net.micode.notes.tool.LockManager.getInstance(NoteEditActivity.this)
                                .unlock(mWorkingNote.getNoteId());
                        Toast.makeText(NoteEditActivity.this, R.string.success_unlocked, Toast.LENGTH_SHORT).show();
                        invalidateOptionsMenu();
                        unlockDialog.dismiss();
                    }
                });
                
                unlockDialog.findViewById(R.id.btn_no).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        unlockDialog.dismiss();
                    }
                });
                
                unlockDialog.show();
                break;
            case R.id.menu_lock:
                // 处理加锁操作
                showSetPasswordDialog();
                break;
            default:
                break;
        }
        return true;
    }

    private void updateLockButtonState() {
        ImageView lockBtn = findViewById(R.id.btn_lock);
        if (lockBtn == null) return;
        
        boolean locked = LockManager.getInstance(this).isLocked(mWorkingNote.getNoteId());
        if (locked) {
            lockBtn.setImageResource(R.drawable.ic_menu_lock); // Or unlock icon if you have one
        } else {
            lockBtn.setImageResource(R.drawable.ic_lock);
        }
    }

    /**
     * 显示设置密码对话框
     */
    private void showSetPasswordDialog() {
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        
        if (mWorkingNote.getNoteId() > 0) {
            PasswordDialog dialog = new PasswordDialog(this, new PasswordDialog.OnPasswordSetListener() {
                @Override
                public void onPasswordSet(String password, String hint) {
                    LockManager.getInstance(NoteEditActivity.this).setLock(mWorkingNote.getNoteId(), password, hint);
                    Toast.makeText(NoteEditActivity.this, R.string.success_locked, Toast.LENGTH_SHORT).show();
                    updateLockButtonState();
                }
            });
            dialog.show();
        } else {
            showToast(R.string.error_note_empty_for_clock); // Reuse empty note error or add new one
        }
    }
    
    /**
     * 从图库选择图片
     */
    private void pickImageFromGallery() {
        Intent intent = mImageManager.createPickImageIntent();
        startActivityForResult(intent, REQUEST_PICK_IMAGE);
    }
    
    /**
     * 处理图片选择结果
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == REQUEST_PICK_IMAGE && resultCode == RESULT_OK && data != null) {
            Uri selectedImageUri = data.getData();
            if (selectedImageUri != null) {
                try {
                    // 直接从Uri加载图片，不再依赖文件路径
                    Bitmap bitmap = mImageManager.loadImageFromUri(selectedImageUri);
                    if (bitmap != null) {
                        // 插入图片到笔记中
                        insertImageToNote(bitmap);
                    } else {
                        Toast.makeText(this, R.string.failed_load_image, Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error loading image from Uri", e);
                    Toast.makeText(this, R.string.failed_load_image, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }
    
    /**
     * 将图片插入到笔记中
     * @param bitmap 图片Bitmap
     */
    private void insertImageToNote(Bitmap bitmap) {
        // 将图片转换为Base64编码
        String base64Image = mImageManager.bitmapToBase64(bitmap, ImageManager.FORMAT_JPG);
        
        // 验证Base64编码结果
        if (TextUtils.isEmpty(base64Image)) {
            Log.e(TAG, "Failed to convert bitmap to base64");
            Toast.makeText(this, R.string.failed_insert_image, Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d(TAG, "Generated base64 image length: " + base64Image.length());
        
        // 1. 确保笔记已保存到数据库
        if (!mWorkingNote.existInDatabase()) {
            if (!saveNote()) {
                Log.e(TAG, "Failed to save note before inserting image");
                Toast.makeText(this, R.string.failed_insert_image, Toast.LENGTH_SHORT).show();
                return;
            }
        }
        
        // 2. 插入图片数据到DATA表
        ContentValues values = new ContentValues();
        values.put(Notes.DataColumns.NOTE_ID, mWorkingNote.getNoteId());
        values.put(Notes.DataColumns.MIME_TYPE, Notes.ImageNote.CONTENT_ITEM_TYPE);
        values.put(Notes.DataColumns.CONTENT, base64Image);
        values.put(Notes.DataColumns.DATA1, bitmap.getWidth()); // 图片宽度
        values.put(Notes.DataColumns.DATA2, bitmap.getHeight()); // 图片高度
        values.put(Notes.DataColumns.DATA3, ImageManager.FORMAT_JPG); // 图片格式
        
        Log.d(TAG, "Inserting image data with note id: " + mWorkingNote.getNoteId());
        Log.d(TAG, "Image width: " + bitmap.getWidth() + ", height: " + bitmap.getHeight() + ", format: " + ImageManager.FORMAT_JPG);
        
        Uri imageDataUri = getContentResolver().insert(Notes.CONTENT_DATA_URI, values);
        
        if (imageDataUri == null) {
            Log.e(TAG, "Failed to insert image data into database");
            Toast.makeText(this, R.string.failed_insert_image, Toast.LENGTH_SHORT).show();
            return;
        }
        
        Log.d(TAG, "Successfully inserted image data, uri: " + imageDataUri.toString());
        
        // 3. 更新NOTE表中的HAS_ATTACHMENT字段为1，表示该笔记有附件
        ContentValues noteValues = new ContentValues();
        noteValues.put(Notes.NoteColumns.HAS_ATTACHMENT, 1);
        int rowsUpdated = getContentResolver().update(
            ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, mWorkingNote.getNoteId()),
            noteValues,
            null,
            null
        );
        
        Log.d(TAG, "Updated note's has_attachment field, rows updated: " + rowsUpdated);
        
        // 4. 直接创建ImageView并添加到sv_note_edit中
            LinearLayout svNoteEdit = findViewById(R.id.sv_note_edit);
            
            ImageView imageView = new ImageView(this);
            imageView.setImageBitmap(bitmap);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            
            // 设置布局参数
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.gravity = Gravity.CENTER;
            params.setMargins(0, 16, 0, 16);
            imageView.setLayoutParams(params);
            
            // 保存图片数据ID到ImageView的tag中，用于后续操作
            long imageDataId = ContentUris.parseId(imageDataUri);
            imageView.setTag(imageDataId);
            
            // 添加长按事件，显示上下文菜单
            imageView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    // 保存当前长按的视图，以便在onContextItemSelected中使用
                    mLongClickedView = v;
                    registerForContextMenu(v);
                    openContextMenu(v);
                    unregisterForContextMenu(v);
                    return true;
                }
            });
            
            // 添加到sv_note_edit中
            svNoteEdit.addView(imageView);
            Log.d(TAG, "Successfully added image view to sv_note_edit with data ID: " + imageDataId);
        
        Toast.makeText(this, R.string.success_insert_image, Toast.LENGTH_SHORT).show();
    }

    /**
     * 分享笔记内容到其他应用
     * 通过ACTION_SEND意图分享纯文本内容
     * @param context 上下文
     * @param info 要分享的文本内容
     */
    private void sendTo(Context context, String info) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_TEXT, info);
        intent.setType("text/plain");
        context.startActivity(intent);
    }

    /**
     * 创建上下文菜单
     */
    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        
        // 只对ImageView显示上下文菜单
        if (v instanceof ImageView) {
            menu.setHeaderTitle("图片操作");
            menu.add(Menu.NONE, 0, Menu.NONE, "删除图片");
            menu.add(Menu.NONE, 1, Menu.NONE, "修改大小");
        }
    }
    
    /**
     * 处理上下文菜单选择
     */
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        // 使用之前保存的长按视图
        View v = mLongClickedView;
        
        if (v instanceof ImageView) {
            ImageView imageView = (ImageView) v;
            long imageDataId = (long) imageView.getTag();
            
            switch (item.getItemId()) {
                case 0: // 删除图片
                    deleteImage(imageDataId, imageView);
                    // 清除保存的视图引用
                    mLongClickedView = null;
                    return true;
                case 1: // 修改大小
                    resizeImage(imageDataId, imageView);
                    // 清除保存的视图引用
                    mLongClickedView = null;
                    return true;
                default:
                    // 清除保存的视图引用
                    mLongClickedView = null;
                    return super.onContextItemSelected(item);
            }
        }
        
        // 清除保存的视图引用
        mLongClickedView = null;
        return super.onContextItemSelected(item);
    }
    
    /**
     * 删除图片
     * @param imageDataId 图片数据ID
     * @param imageView 对应的ImageView
     */
    private void deleteImage(long imageDataId, ImageView imageView) {
        // 1. 从数据库中删除图片数据
        Uri imageDataUri = ContentUris.withAppendedId(Notes.CONTENT_DATA_URI, imageDataId);
        int rowsDeleted = getContentResolver().delete(imageDataUri, null, null);
        
        if (rowsDeleted > 0) {
            Log.d(TAG, "Successfully deleted image data with ID: " + imageDataId);
            
            // 2. 从UI中移除ImageView
            ViewGroup parent = (ViewGroup) imageView.getParent();
            if (parent != null) {
                parent.removeView(imageView);
                Log.d(TAG, "Successfully removed image view from UI");
            }
            
            // 3. 检查是否还有其他图片，如果没有，更新NOTE表中的HAS_ATTACHMENT字段为0
            String[] projection = {DataColumns.ID};
            String selection = DataColumns.NOTE_ID + "=? AND " + DataColumns.MIME_TYPE + "=?";
            String[] selectionArgs = {
                    String.valueOf(mWorkingNote.getNoteId()), 
                    Notes.ImageNote.CONTENT_ITEM_TYPE
            };
            
            Cursor cursor = getContentResolver().query(
                    Notes.CONTENT_DATA_URI,
                    projection,
                    selection,
                    selectionArgs,
                    null);
            
            if (cursor != null) {
                int imageCount = cursor.getCount();
                cursor.close();
                
                if (imageCount == 0) {
                    // 更新NOTE表中的HAS_ATTACHMENT字段为0
                    ContentValues noteValues = new ContentValues();
                    noteValues.put(Notes.NoteColumns.HAS_ATTACHMENT, 0);
                    
                    int rowsUpdated = getContentResolver().update(
                            ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, mWorkingNote.getNoteId()),
                            noteValues,
                            null,
                            null
                    );
                    
                    Log.d(TAG, "Updated note's has_attachment field to 0, rows updated: " + rowsUpdated);
                }
            }
            
            Toast.makeText(this, "图片已删除", Toast.LENGTH_SHORT).show();
        } else {
            Log.e(TAG, "Failed to delete image data with ID: " + imageDataId);
            Toast.makeText(this, "删除图片失败", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 修改图片大小
     * @param imageDataId 图片数据ID
     * @param imageView 对应的ImageView
     */
    private void resizeImage(long imageDataId, ImageView imageView) {
        // 创建一个简单的对话框，提供几种预设的图片大小选项
        String[] sizeOptions = {"原始大小", "大 (800px)", "中 (600px)", "小 (400px)"};
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("选择图片大小")
               .setItems(sizeOptions, new DialogInterface.OnClickListener() {
                   @Override
                   public void onClick(DialogInterface dialog, int which) {
                       // 根据选择调整图片大小
                       int maxWidth = 0;
                       switch (which) {
                           case 0: // 原始大小
                               maxWidth = Integer.MAX_VALUE;
                               break;
                           case 1: // 大 (800px)
                               maxWidth = 800;
                               break;
                           case 2: // 中 (600px)
                               maxWidth = 600;
                               break;
                           case 3: // 小 (400px)
                               maxWidth = 400;
                               break;
                       }
                       
                       // 调整图片大小并更新UI
                       adjustImageSize(imageView, maxWidth);
                   }
               });
        
        builder.create().show();
    }
    
    /**
     * 调整图片大小
     * @param imageView 要调整大小的ImageView
     * @param maxWidth 最大宽度
     */
    private void adjustImageSize(ImageView imageView, int maxWidth) {
        // 获取当前图片
        Bitmap originalBitmap = ((BitmapDrawable) imageView.getDrawable()).getBitmap();
        
        if (originalBitmap != null) {
            // 计算缩放比例
            int originalWidth = originalBitmap.getWidth();
            int originalHeight = originalBitmap.getHeight();
            
            float scale = 1.0f;
            if (maxWidth < Integer.MAX_VALUE && originalWidth > maxWidth) {
                scale = (float) maxWidth / originalWidth;
            }
            
            // 计算新的尺寸
            int newWidth = (int) (originalWidth * scale);
            int newHeight = (int) (originalHeight * scale);
            
            // 创建缩放后的图片
            Bitmap resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true);
            
            // 更新ImageView
            imageView.setImageBitmap(resizedBitmap);
            
            // 更新布局参数，确保图片正确显示
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) imageView.getLayoutParams();
            params.width = newWidth;
            params.height = newHeight;
            imageView.setLayoutParams(params);
            
            Log.d(TAG, "Image resized from " + originalWidth + "x" + originalHeight + " to " + newWidth + "x" + newHeight);
            Toast.makeText(this, "图片大小已调整", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 创建新笔记
     * 先保存当前笔记，再启动新的编辑活动
     */
    private void createNewNote() {
        // 保存当前编辑的笔记
        saveNote();

        // 安全起见，关闭当前活动并启动新的NoteEditActivity
        finish();
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, mWorkingNote.getFolderId());
        startActivity(intent);
    }

    /**
     * 删除当前笔记
     * 非同步模式下直接删除，同步模式下移动到回收站
     */
    private void deleteCurrentNote() {
        if (mWorkingNote.existInDatabase()) {
            HashSet<Long> ids = new HashSet<Long>();
            long id = mWorkingNote.getNoteId();
            // 检查笔记ID是否有效
            if (id != Notes.ID_ROOT_FOLDER) {
                ids.add(id);
            } else {
                Log.d(TAG, "Wrong note id, should not happen");
            }
            // 根据同步模式执行不同操作
            if (!isSyncMode()) {
                if (!DataUtils.batchDeleteNotes(getContentResolver(), ids)) {
                    Log.e(TAG, "Delete Note error");
                }
            } else {
                if (!DataUtils.batchMoveToFolder(getContentResolver(), ids, Notes.ID_TRASH_FOLER)) {
                    Log.e(TAG, "Move notes to trash folder error, should not happens");
                }
            }
        }
        // 标记笔记为已删除
        mWorkingNote.markDeleted(true);
    }

    /**
     * 判断是否处于同步模式
     * @return 若设置了同步账户则返回true，否则返回false
     */
    private boolean isSyncMode() {
        return NotesPreferenceActivity.getSyncAccountName(this).trim().length() > 0;
    }

    /**
     * 提醒时间改变时调用
     */
    public void onClockAlertChanged(long date, boolean set) {
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        if (mWorkingNote.getNoteId() > 0) {
            Intent intent = new Intent(this, NoteAlarmReceiver.class);
            intent.setAction(NoteAlarmReceiver.ACTION_ALARM_TRIGGER);
            intent.putExtra(NoteAlarmReceiver.EXTRA_NOTE_ID, mWorkingNote.getNoteId());
            // Pass content snippet for notification
            String snippet = mWorkingNote.getContent();
            if (snippet.length() > 50) snippet = snippet.substring(0, 50);
            intent.putExtra(NoteAlarmReceiver.EXTRA_NOTE_CONTENT, snippet);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(this, (int) mWorkingNote.getNoteId(), intent, 
                PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S ? PendingIntent.FLAG_IMMUTABLE : 0));

            AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
            
            if (!set) {
                alarmManager.cancel(pendingIntent);
            } else {
                if (date <= System.currentTimeMillis()) {
                    showToast(R.string.note_alert_expired);
                }

                // Check POST_NOTIFICATIONS permission (Android 13+)
                if (Build.VERSION.SDK_INT >= 33) {
                    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
                    }
                }

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date, pendingIntent);
                    } else {
                        // Fallback or request permission
                        // For now, use setAndAllowWhileIdle which is less exact but works without permission
                         alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date, pendingIntent);
                         Log.w(TAG, "Cannot schedule exact alarm, using inexact fallback");
                    }
                } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                     alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, date, pendingIntent);
                } else {
                     alarmManager.set(AlarmManager.RTC_WAKEUP, date, pendingIntent);
                }
            }
            showAlertHeader();
            invalidateOptionsMenu();
        } else {
            showToast(R.string.error_note_empty_for_clock);
        }
    }

    private void setReminder() {
        showDateTimePickerDialog();
    }

    private void showReminderActionDialog() {
        new ReminderActionDialog(this, mWorkingNote.getAlertDate(), new ReminderActionDialog.OnReminderActionListener() {
            @Override
            public void onRemoveReminder() {
                mWorkingNote.setAlertDate(0, false);
            }

            @Override
            public void onResetReminder() {
                showDateTimePickerDialog();
            }
        }).show();
    }
    
    private void showDateTimePickerDialog() {
        DateTimePickerDialog dialog = new DateTimePickerDialog(this, new DateTimePickerDialog.OnDateTimeSetListener() {
            @Override
            public void onDateTimeSet(long date) {
                mWorkingNote.setAlertDate(date, true);
            }
        });
        
        if (mWorkingNote.hasClockAlert()) {
            dialog.setDate(mWorkingNote.getAlertDate());
        }
        
        dialog.show();
    }

    /**
     * 小部件改变时调用
     * 触发小部件更新
     */
    public void onWidgetChanged() {
        updateWidget();
    }
    
    /**
     * 笔记置顶状态改变时调用
     * 处理置顶状态变更事件
     */
    public void onPinnedStatusChanged(boolean isPinned) {
        // 置顶状态变更时不需要特殊处理，保存操作会在onPause中自动执行
    }
    
    /**
     * 进入便签内部搜索模式
     */
    private void enterInNoteSearchMode() {
        mIsInSearchMode = true;
        mInNoteSearchBar.show();
        mInNoteSearchBar.focus();
        
        // 保存当前编辑器内容到搜索管理器
        String content = mWorkingNote.getContent();
        mInNoteSearchManager.setTextContent(content);
        
        // 更新搜索菜单状态
        if (mSearchMenuItem != null) {
            mSearchMenuItem.setVisible(false);
        }
    }
    
    /**
     * 退出便签内部搜索模式
     */
    private void exitInNoteSearchMode() {
        mIsInSearchMode = false;
        mInNoteSearchBar.hide();
        mInNoteSearchManager.reset();
        
        // 恢复正常文本显示
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(mWorkingNote.getContent());
        } else {
            mNoteEditor.setText(mWorkingNote.getContent());
            mNoteEditor.setSelection(mNoteEditor.getText().length());
        }
        
        // 恢复搜索菜单显示
        if (mSearchMenuItem != null) {
            mSearchMenuItem.setVisible(true);
        }
    }
    
    /**
     * 执行便签内部搜索
     * @param query 搜索关键词
     */
    private void performInNoteSearch(String query) {
        // 获取当前编辑的内容
        String content = mWorkingNote.getContent();
        
        // 设置搜索内容并执行搜索
        mInNoteSearchManager.setTextContent(content);
        mInNoteSearchManager.search(query);
        
        // 更新编辑器显示高亮内容
        updateEditorWithHighlight();
    }
    
    /**
     * 清除搜索内容
     */
    private void clearInNoteSearch() {
        // 重置搜索管理器
        mInNoteSearchManager.reset();
        
        // 恢复正常文本显示
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(mWorkingNote.getContent());
        } else {
            mNoteEditor.setText(mWorkingNote.getContent());
        }
    }
    
    /**
     * 更新编辑器文本并高亮匹配内容
     */
    private void updateEditorWithHighlight() {
        // 获取原始内容
        String originalContent = mWorkingNote.getContent();
        
        // 更新编辑器显示
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            // 清单模式下暂不支持高亮
            switchToListMode(originalContent);
        } else {
            // 先设置原始文本，然后再应用高亮，避免乱码问题
            mNoteEditor.setText(originalContent);
            // 获取高亮文本
            SpannableString highlightedText = mInNoteSearchManager.getHighlightedText();
            // 设置高亮文本
            mNoteEditor.setText(highlightedText);
        }
    }
    
    /**
     * 滚动到匹配位置
     * @param position 匹配位置信息
     */
    private void scrollToMatchPosition(InNoteSearchManager.SearchPosition position) {
        if (position.startPos >= 0 && position.endPos > 0) {
            // 获取当前文本的实际长度，避免索引越界
            int textLength = mNoteEditor.getText().length();
            // 确保位置不超出文本长度
            int startPos = Math.min(position.startPos, textLength);
            int endPos = Math.min(position.endPos, textLength);
            // 确保startPos < endPos
            if (startPos < endPos) {
                // 滚动到匹配位置
                mNoteEditor.setSelection(startPos, endPos);
                
                // 确保匹配位置可见
                mNoteEditor.requestFocus();
            }
        }
    }

    /**
     * 处理编辑框删除事件（清单模式下）
     * @param index 要删除的编辑框索引
     * @param text 被删除的文本内容
     */
    public void onEditTextDelete(int index, String text) {
        int childCount = mEditTextList.getChildCount();
        // 若只剩一个编辑框则不删除
        if (childCount == 1) {
            return;
        }

        // 更新后续编辑框的索引
        for (int i = index + 1; i < childCount; i++) {
            ((NoteEditText) mEditTextList.getChildAt(i).findViewById(R.id.et_edit_text))
                    .setIndex(i - 1);
        }

        // 移除指定索引的编辑框
        mEditTextList.removeViewAt(index);
        NoteEditText edit = null;
        // 获取上一个编辑框并将删除的文本追加进去
        if(index == 0) {
            edit = (NoteEditText) mEditTextList.getChildAt(0).findViewById(
                    R.id.et_edit_text);
        } else {
            edit = (NoteEditText) mEditTextList.getChildAt(index - 1).findViewById(
                    R.id.et_edit_text);
        }
        int length = edit.length();
        edit.append(text);
        edit.requestFocus();
        edit.setSelection(length);
    }

    /**
     * 处理编辑框回车事件（清单模式下）
     * 在当前位置插入新的编辑框
     * @param index 当前编辑框索引
     * @param text 编辑框中的文本内容
     */
    public void onEditTextEnter(int index, String text) {
        /**
         * 理论上不会发生，用于调试检查
         */
        if(index > mEditTextList.getChildCount()) {
            Log.e(TAG, "Index out of mEditTextList boundrary, should not happen");
        }

        // 创建新的列表项并插入到指定位置
        View view = getListItem(text, index);
        mEditTextList.addView(view, index);
        NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
        edit.requestFocus();
        edit.setSelection(0);
        // 更新后续编辑框的索引
        for (int i = index + 1; i < mEditTextList.getChildCount(); i++) {
            ((NoteEditText) mEditTextList.getChildAt(i).findViewById(R.id.et_edit_text))
                    .setIndex(i);
        }
    }

    /**
     * 切换到清单模式
     * 将普通文本按换行分割为多个清单项
     * @param text 要转换的文本内容
     */
    private void switchToListMode(String text) {
        mEditTextList.removeAllViews();
        String[] items = text.split("\n");
        int index = 0;
        // 为每个非空文本项创建清单项
        for (String item : items) {
            if(!TextUtils.isEmpty(item)) {
                mEditTextList.addView(getListItem(item, index));
                index++;
            }
        }
        // 添加一个空的清单项用于继续输入
        mEditTextList.addView(getListItem("", index));
        mEditTextList.getChildAt(index).findViewById(R.id.et_edit_text).requestFocus();

        // 切换显示模式（隐藏普通编辑器，显示清单编辑框列表）
        mNoteEditor.setVisibility(View.GONE);
        mEditTextList.setVisibility(View.VISIBLE);
        
        // 为清单模式下的所有编辑框添加文本变化监听
        setupListModeTextListeners();
    }
    
    /**
     * 为清单模式下的所有编辑框添加文本变化监听
     */
    private void setupListModeTextListeners() {
        for (int i = 0; i < mEditTextList.getChildCount(); i++) {
            View view = mEditTextList.getChildAt(i);
            NoteEditText editText = view.findViewById(R.id.et_edit_text);
            if (editText != null) {
                // 移除旧的监听器，避免重复监听
                Object tag = editText.getTag();
                if (tag instanceof TextWatcher) {
                    editText.removeTextChangedListener((TextWatcher) tag);
                }
                
                // 添加新的监听器
                TextWatcher watcher = new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                        // 无需处理
                    }
                    
                    @Override
                    public void onTextChanged(CharSequence s, int start, int before, int count) {
                        // 实时更新字数统计
                        updateWordCount();
                    }
                    
                    @Override
                    public void afterTextChanged(Editable s) {
                        // 无需处理
                    }
                };
                
                editText.addTextChangedListener(watcher);
                // 将监听器保存到tag中，以便后续移除
                editText.setTag(watcher);
            }
        }
    }

    /**
     * 高亮显示查询结果
     * 对文本中与查询词匹配的部分设置背景色
     * @param fullText 完整文本
     * @param userQuery 用户查询词
     * @return 处理后的带高亮效果的文本
     */
    private Spannable getHighlightQueryResult(String fullText, String userQuery) {
        SpannableString spannable = new SpannableString(fullText == null ? "" : fullText);
        if (!TextUtils.isEmpty(userQuery)) {
            mPattern = Pattern.compile(userQuery);
            Matcher m = mPattern.matcher(fullText);
            int start = 0;
            // 查找所有匹配项并设置背景高亮
            while (m.find(start)) {
                spannable.setSpan(
                        new BackgroundColorSpan(this.getResources().getColor(
                                R.color.user_query_highlight)), m.start(), m.end(),
                        Spannable.SPAN_INCLUSIVE_EXCLUSIVE);
                start = m.end();
            }
        }
        return spannable;
    }
    /**
     * 创建并返回列表模式下的列表项视图
     * @param item 列表项的文本内容
     * @param index 列表项的索引位置
     * @return 构建好的列表项视图
     */
    private View getListItem(String item, int index) {
        // 从布局文件加载列表项视图
        View view = LayoutInflater.from(this).inflate(R.layout.note_edit_list_item, null);
        // 获取列表项中的编辑文本框
        final NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
        // 设置文本外观（字体大小等）
        edit.setTextAppearance(this, TextAppearanceResources.getTexAppearanceResource(mFontSizeId));
        // 获取列表项中的复选框
        CheckBox cb = ((CheckBox) view.findViewById(R.id.cb_edit_item));
        // 设置复选框状态变化监听器
        cb.setOnCheckedChangeListener(new OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    // 选中状态：添加删除线
                    edit.setPaintFlags(edit.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                } else {
                    // 未选中状态：移除删除线，保留抗锯齿和字符间距标志
                    edit.setPaintFlags(Paint.ANTI_ALIAS_FLAG | Paint.DEV_KERN_TEXT_FLAG);
                }
            }
        });

        // 根据文本前缀判断复选框初始状态
        if (item.startsWith(TAG_CHECKED)) {
            // 带已选前缀：勾选复选框并添加删除线
            cb.setChecked(true);
            edit.setPaintFlags(edit.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            // 截取前缀后的文本内容
            item = item.substring(TAG_CHECKED.length(), item.length()).trim();
        } else if (item.startsWith(TAG_UNCHECKED)) {
            // 带未选前缀：取消勾选并移除删除线
            cb.setChecked(false);
            edit.setPaintFlags(Paint.ANTI_ALIAS_FLAG | Paint.DEV_KERN_TEXT_FLAG);
            // 截取前缀后的文本内容
            item = item.substring(TAG_UNCHECKED.length(), item.length()).trim();
        }

        // 设置文本变化监听器
        edit.setOnTextViewChangeListener(this);
        // 设置列表项索引
        edit.setIndex(index);
        // 设置文本内容（支持查询高亮）
        edit.setText(getHighlightQueryResult(item, mUserQuery));
        return view;
    }

    /**
     * 文本内容变化时回调（控制复选框显示/隐藏）
     * @param index 列表项索引
     * @param hasText 文本是否有内容
     */
    public void onTextChange(int index, boolean hasText) {
        // 索引越界检查
        if (index >= mEditTextList.getChildCount()) {
            Log.e(TAG, "Wrong index, should not happen");
            return;
        }
        // 根据文本是否有内容控制复选框显示状态
        if(hasText) {
            mEditTextList.getChildAt(index).findViewById(R.id.cb_edit_item).setVisibility(View.VISIBLE);
        } else {
            mEditTextList.getChildAt(index).findViewById(R.id.cb_edit_item).setVisibility(View.GONE);
        }
    }

    /**
     * 检查列表模式切换时的处理
     * @param oldMode 旧模式
     * @param newMode 新模式
     */
    public void onCheckListModeChanged(int oldMode, int newMode) {
        if (newMode == TextNote.MODE_CHECK_LIST) {
            // 切换到列表模式：将普通文本转换为列表项
            switchToListMode(mNoteEditor.getText().toString());
        } else {
            // 切换到普通模式：获取列表内容并转换为普通文本
            if (!getWorkingText()) {
                // 无选中项时，移除未选前缀
                mWorkingNote.setWorkingText(mWorkingNote.getContent().replace(TAG_UNCHECKED + " ",
                        ""));
            }
            // 显示普通编辑框，隐藏列表
            mNoteEditor.setText(getHighlightQueryResult(mWorkingNote.getContent(), mUserQuery));
            mEditTextList.setVisibility(View.GONE);
            mNoteEditor.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 获取当前编辑的文本内容（根据模式处理）
     * @return 是否包含已勾选的列表项
     */
    private boolean getWorkingText() {
        boolean hasChecked = false;
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            // 列表模式：拼接所有列表项内容（带勾选状态前缀）
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mEditTextList.getChildCount(); i++) {
                View view = mEditTextList.getChildAt(i);
                NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
                if (!TextUtils.isEmpty(edit.getText())) {
                    // 根据复选框状态添加对应前缀
                    if (((CheckBox) view.findViewById(R.id.cb_edit_item)).isChecked()) {
                        sb.append(TAG_CHECKED).append(" ").append(edit.getText()).append("\n");
                        hasChecked = true;
                    } else {
                        sb.append(TAG_UNCHECKED).append(" ").append(edit.getText()).append("\n");
                    }
                }
            }
            mWorkingNote.setWorkingText(sb.toString());
        } else {
            // 普通模式：直接从NoteEditText获取原始文本，不经过HTML转换，确保换行符被正确保存
            String content = mNoteEditor.getText().toString();
            mWorkingNote.setWorkingText(content);
        }
        return hasChecked;
    }

    /**
     * 保存笔记内容
     * @return 是否保存成功
     */
    private boolean saveNote() {
        // 先获取当前编辑的内容
        getWorkingText();
        
        // Smart Title Update Logic
        String content = mWorkingNote.getContent();
        String currentTitle = mWorkingNote.getTitle();
        if (!TextUtils.isEmpty(content) && !TextUtils.isEmpty(currentTitle)) {
            String newTitle = null;
            
            // Class Notes: Extract "课程："
            if (currentTitle.startsWith("[课堂笔记]")) {
                newTitle = extractTitleFromContent(content, "课程：", "[课堂笔记]");
            }
            // Meeting Notes: Extract "主题："
            else if (currentTitle.startsWith("[会议记录]")) {
                newTitle = extractTitleFromContent(content, "主题：", "[会议记录]");
            }
            // Weekly Plan: Extract "周期："
            else if (currentTitle.startsWith("[周计划]")) {
                newTitle = extractTitleFromContent(content, "周期：", "[周计划]");
            }
            
            if (newTitle != null && !newTitle.equals(currentTitle)) {
                mWorkingNote.setTitle(newTitle);
            }
        }
        
        // 保存笔记
        boolean saved = mWorkingNote.saveNote();
        if (saved) {
            /**
             * 从列表页进入编辑页有两种模式：
             * 1. 打开已有笔记：返回时需要定位到原位置
             * 2. 创建新笔记：返回时需要定位到列表顶部
             * 通过设置RESULT_OK标识当前是创建/编辑状态
             */
            setResult(RESULT_OK);
        }
        return saved;
    }

    private String extractTitleFromContent(String content, String prefix, String titlePrefix) {
        // Simple line-by-line check
        String[] lines = content.split("\n");
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                String extracted = line.substring(prefix.length()).trim();
                if (!TextUtils.isEmpty(extracted)) {
                    return titlePrefix + " " + extracted;
                }
            }
        }
        return null;
    }

    /**
     * 将笔记发送到桌面（创建快捷方式）
     */
    private void sendToDesktop() {
        /**
         * 发送到桌面之前确保笔记已保存到数据库
         * 对于新笔记，先执行保存操作
         */
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }

        // 笔记ID有效时创建快捷方式
        if (mWorkingNote.getNoteId() > 0) {
            Intent sender = new Intent();
            // 快捷方式点击后打开笔记编辑页
            Intent shortcutIntent = new Intent(this, NoteEditActivity.class);
            shortcutIntent.setAction(Intent.ACTION_VIEW);
            shortcutIntent.putExtra(Intent.EXTRA_UID, mWorkingNote.getNoteId());

            // 设置快捷方式信息
            sender.putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcutIntent);
            sender.putExtra(Intent.EXTRA_SHORTCUT_NAME,
                    makeShortcutIconTitle(mWorkingNote.getContent())); // 快捷方式名称
            sender.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                    Intent.ShortcutIconResource.fromContext(this, R.drawable.icon_app)); // 快捷方式图标
            sender.putExtra("duplicate", true); // 允许重复创建
            sender.setAction("com.android.launcher.action.INSTALL_SHORTCUT"); // 启动器安装快捷方式动作

            // 显示提示并发送广播创建快捷方式
            showToast(R.string.info_note_enter_desktop);
            sendBroadcast(sender);
        } else {
            /**
             * 处理异常情况：用户未输入内容（笔记未保存）
             * 此时无有效笔记ID，提示用户输入内容
             */
            Log.e(TAG, "Send to desktop error");
            showToast(R.string.error_note_empty_for_send_to_desktop);
        }
    }

    /**
     * 生成快捷方式图标标题（处理特殊前缀并限制长度）
     * @param content 笔记内容
     * @return 处理后的标题
     */
    private String makeShortcutIconTitle(String content) {
        // 移除勾选状态前缀
        content = content.replace(TAG_CHECKED, "");
        content = content.replace(TAG_UNCHECKED, "");
        // 限制标题最大长度
        return content.length() > SHORTCUT_ICON_TITLE_MAX_LEN ? content.substring(0,
                SHORTCUT_ICON_TITLE_MAX_LEN) : content;
    }

    /**
     * 显示短时长提示信息
     * @param resId 字符串资源ID
     */
    private void showToast(int resId) {
        showToast(resId, Toast.LENGTH_SHORT);
    }

    /**
     * 显示指定时长的提示信息
     * @param resId 字符串资源ID
     * @param duration 时长（Toast.LENGTH_SHORT/Toast.LENGTH_LONG）
     */
    private void showToast(int resId, int duration) {
        Toast.makeText(this, resId, duration).show();
    }
}
