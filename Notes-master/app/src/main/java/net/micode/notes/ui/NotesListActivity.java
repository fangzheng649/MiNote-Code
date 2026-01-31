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

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.AsyncQueryHandler;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.content.ContentUris;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ActionMode;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MenuItem.OnMenuItemClickListener;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnCreateContextMenuListener;
import android.view.View.OnTouchListener;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.AdapterView.OnItemLongClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Stack;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.NotesDatabaseHelper;
import net.micode.notes.gtask.remote.GTaskSyncService;
import net.micode.notes.model.WorkingNote;
import net.micode.notes.tool.BackupUtils;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.ui.NotesListAdapter.AppWidgetAttribute;
import net.micode.notes.widget.NoteWidgetProvider_2x;
import net.micode.notes.widget.NoteWidgetProvider_4x;
import net.micode.notes.tool.TemplateManager;
import java.text.SimpleDateFormat;
import java.util.Date;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;

import androidx.viewpager.widget.ViewPager;
import androidx.viewpager.widget.PagerAdapter;
import android.view.ViewGroup;

import net.micode.notes.ai.data.Message;
import net.micode.notes.ai.service.DeepSeekClient;
import net.micode.notes.ai.ui.ChatAdapter;
import net.micode.notes.ai.tool.NoteTool;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

/**
 * 笔记列表主界面，负责展示笔记列表、处理用户交互（新建/删除/移动笔记等）
 */
public class NotesListActivity extends Activity implements OnClickListener, OnItemLongClickListener {
    // ... existing members ...
    
    // AI Chat Members
    private RecyclerView mChatRecyclerView;
    private ChatAdapter mChatAdapter;
    private EditText mChatInput;
    private android.widget.ImageButton mChatSendBtn;
    private List<Message> mChatMessages = new ArrayList<>();
    private static final String DEEPSEEK_API_KEY = "Bearer sk-27b2d63e58bf493dbd4fdd6971d116d2"; // User provided key
    private android.os.AsyncTask mCurrentAiTask;
    private boolean mIsGenerating = false;
    private LinearLayout mQuickPromptsContainer;
    private android.widget.CheckBox mRagSwitch;

    // ... existing code ...



    private void sendMessage() {
        String content = mChatInput.getText().toString().trim();
        if (TextUtils.isEmpty(content)) return;

        // Add user message
        Message userMsg = new Message("user", content);
        mChatAdapter.addMessage(userMsg);
        mChatMessages.add(userMsg);
        mChatInput.setText("");
        
        // Scroll to bottom
        mChatRecyclerView.scrollToPosition(mChatAdapter.getItemCount() - 1);

        // Update UI to generating state
        mIsGenerating = true;
        mChatSendBtn.setImageResource(R.drawable.ic_stop_square);
        mChatSendBtn.setBackgroundResource(R.drawable.btn_circle_red);

        // Prepare RAG Context if enabled
        final boolean isRagEnabled = mRagSwitch != null && mRagSwitch.isChecked();
        if (isRagEnabled) {
            new AsyncTask<Void, Void, List<net.micode.notes.ai.tool.NoteTool.NoteSource>>() {
                @Override
                protected List<net.micode.notes.ai.tool.NoteTool.NoteSource> doInBackground(Void... voids) {
                    return NoteTool.searchNotes(NotesListActivity.this, content);
                }

                @Override
                protected void onPostExecute(List<net.micode.notes.ai.tool.NoteTool.NoteSource> results) {
                    if (results != null && !results.isEmpty()) {
                        Toast.makeText(NotesListActivity.this, "找到 " + results.size() + " 条相关便签", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(NotesListActivity.this, "未找到相关便签，将使用通用知识回答", Toast.LENGTH_SHORT).show();
                    }
                    performAiRequest(content, results);
                }
            }.execute();
        } else {
            performAiRequest(content, null);
        }
    }

    private void performAiRequest(String userQuery, List<net.micode.notes.ai.tool.NoteTool.NoteSource> ragContext) {
        // Construct System Prompt with RAG
        ensureSystemMessage();
        
        // Inject current time into system message
        String currentTime = new java.text.SimpleDateFormat("yyyy年MM月dd日 EEEE", java.util.Locale.CHINA).format(new java.util.Date());
        String timeContext = "当前时间是：" + currentTime + "。";
        
        List<Message> apiMessages = new ArrayList<>(mChatMessages);
        
        // Strategy: We want the AI to always know the time, but only see RAG context if it exists.
        // We can prepend the time context to the system message or the first user message.
        // Let's prepend it to the last user message along with RAG context.
        
        StringBuilder contextSb = new StringBuilder();
        contextSb.append("\n\n[环境信息 (Environment)]:\n").append(timeContext).append("\n");
        
        if (ragContext != null && !ragContext.isEmpty()) {
            contextSb.append("\n[参考资料 (Reference Notes)]:\n");
            for (int i = 0; i < ragContext.size(); i++) {
                net.micode.notes.ai.tool.NoteTool.NoteSource source = ragContext.get(i);
                contextSb.append(i + 1).append(". ").append(source.content).append("\n");
            }
            contextSb.append("\n请根据以上参考资料回答用户问题。如果参考资料中没有相关信息，请根据你的通用知识回答但需声明未在笔记中找到。");
        } else if (mRagSwitch != null && mRagSwitch.isChecked()) {
            // This happens during fallback (recent 10 notes) if NoteTool.searchNotes returns them
            // The NoteTool already handles the "recent 10" fallback logic now.
        }

        // Replace the last user message with context-enhanced version for API only
        int lastIdx = apiMessages.size() - 1;
        Message lastMsg = apiMessages.get(lastIdx);
        apiMessages.set(lastIdx, new Message(lastMsg.getRole(), lastMsg.getContent() + contextSb.toString()));

        // Call API
        mCurrentAiTask = DeepSeekClient.getInstance().chatCompletions(DEEPSEEK_API_KEY, apiMessages, getTools(), new DeepSeekClient.Callback() {
            @Override
            public void onSuccess(Message message) {
                if (!isFinishing()) {
                    if (ragContext != null && !ragContext.isEmpty()) {
                        message.setSources(ragContext);
                    }
                    
                    if (!TextUtils.isEmpty(message.getContent())) {
                        mChatAdapter.addMessage(message);
                        mChatMessages.add(message);
                        mChatRecyclerView.scrollToPosition(mChatAdapter.getItemCount() - 1);
                    }
                    
                    if (message.hasToolCalls()) {
                        handleToolCalls(message.getToolCalls());
                    } else {
                        resetSendButton();
                    }
                }
            }

            @Override
            public void onFailure(Throwable t) {
                if (!isFinishing()) {
                    Toast.makeText(NotesListActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "AI API Error", t);
                    resetSendButton();
                }
            }
        });
    }

    private void ensureSystemMessage() {
        String systemPrompt = getSystemPrompt();
        if (mChatMessages.isEmpty()) {
            mChatMessages.add(new Message("system", systemPrompt));
        } else {
            Message first = mChatMessages.get(0);
            if ("system".equals(first.getRole())) {
                mChatMessages.set(0, new Message("system", systemPrompt));
            } else {
                mChatMessages.add(0, new Message("system", systemPrompt));
            }
        }
    }

    private String getSystemPrompt() {
        List<String> folders = NoteTool.getFolderList(this);
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个智能便签助手，可以帮用户管理便签。你可以直接回复文本，也可以调用工具来操作便签。");
        sb.append("当前已有的文件夹：");
        if (folders.isEmpty()) {
            sb.append("无 (默认都在根目录)");
        } else {
            sb.append(TextUtils.join(", ", folders));
        }
        sb.append("。如果用户要求润色或分类，请先生成内容，然后调用create_note工具。");
        return sb.toString();
    }

    private JSONArray getTools() {
        try {
            JSONArray tools = new JSONArray();
            
            // create_note
            JSONObject createNote = new JSONObject();
            createNote.put("type", "function");
            JSONObject cnFunc = new JSONObject();
            cnFunc.put("name", "create_note");
            cnFunc.put("description", "Create a new note. If the user asks to polish/rewrite, put the rewritten content here.");
            JSONObject cnParams = new JSONObject();
            cnParams.put("type", "object");
            JSONObject cnProps = new JSONObject();
            cnProps.put("title", new JSONObject().put("type", "string").put("description", "The title of the note"));
            cnProps.put("content", new JSONObject().put("type", "string").put("description", "The body content of the note"));
            cnProps.put("folder_name", new JSONObject().put("type", "string").put("description", "The target folder name. Choose from existing folders or create a new one if suitable."));
            cnParams.put("properties", cnProps);
            cnParams.put("required", new JSONArray().put("content"));
            cnFunc.put("parameters", cnParams);
            createNote.put("function", cnFunc);
            tools.put(createNote);
            
            // create_folder
            JSONObject createFolder = new JSONObject();
            createFolder.put("type", "function");
            JSONObject cfFunc = new JSONObject();
            cfFunc.put("name", "create_folder");
            cfFunc.put("description", "Create a new folder.");
            JSONObject cfParams = new JSONObject();
            cfParams.put("type", "object");
            JSONObject cfProps = new JSONObject();
            cfProps.put("name", new JSONObject().put("type", "string").put("description", "The folder name"));
            cfParams.put("properties", cfProps);
            cfParams.put("required", new JSONArray().put("name"));
            cfFunc.put("parameters", cfParams);
            createFolder.put("function", cfFunc);
            tools.put(createFolder);
            
            // delete_empty_notes
            JSONObject delEmpty = new JSONObject();
            delEmpty.put("type", "function");
            JSONObject deFunc = new JSONObject();
            deFunc.put("name", "delete_empty_notes");
            deFunc.put("description", "Delete all empty notes in the app.");
            deFunc.put("parameters", new JSONObject().put("type", "object").put("properties", new JSONObject()));
            delEmpty.put("function", deFunc);
            tools.put(delEmpty);
            
            return tools;
        } catch (JSONException e) {
            Log.e(TAG, "Error creating tools", e);
            return null;
        }
    }

    private void handleToolCalls(String toolCallsJson) {
        try {
            JSONArray tools = new JSONArray(toolCallsJson);
            for (int i = 0; i < tools.length(); i++) {
                JSONObject tool = tools.getJSONObject(i);
                JSONObject function = tool.getJSONObject("function");
                String name = function.getString("name");
                String argsStr = function.getString("arguments");
                JSONObject args = new JSONObject(argsStr);
                
                String result = "";
                if ("create_note".equals(name)) {
                    String title = args.optString("title", null);
                    String content = args.optString("content", "");
                    String folder = args.optString("folder_name", null);
                    result = NoteTool.createNote(this, title, content, folder);
                    
                    // Refresh list
                    startAsyncNotesListQuery();
                } else if ("create_folder".equals(name)) {
                    String folderName = args.optString("name", "");
                    long id = NoteTool.createFolder(this, folderName);
                    result = id != -1 ? "Folder created: " + folderName : "Failed to create folder";
                    
                    startAsyncNotesListQuery();
                } else if ("delete_empty_notes".equals(name)) {
                    result = NoteTool.deleteEmptyNotes(this);
                    startAsyncNotesListQuery();
                }
                
                // Show result
                Message resultMsg = new Message("assistant", "✅ " + result);
                mChatAdapter.addMessage(resultMsg);
                mChatMessages.add(resultMsg);
                mChatRecyclerView.scrollToPosition(mChatAdapter.getItemCount() - 1);
            }
        } catch (Exception e) {
            Log.e(TAG, "Tool execution failed", e);
            Toast.makeText(this, "Tool execution failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            resetSendButton();
        }
    }

    private void stopGeneration() {
        if (mCurrentAiTask != null) {
            mCurrentAiTask.cancel(true);
            mCurrentAiTask = null;
        }
        resetSendButton();
        Toast.makeText(this, "Stopped", Toast.LENGTH_SHORT).show();
    }

    private void resetSendButton() {
        mIsGenerating = false;
        mChatSendBtn.setImageResource(R.drawable.ic_send_arrow);
        mChatSendBtn.setBackgroundResource(R.drawable.btn_circle_blue);
    }

    // Dual Pane UI Members
    private ViewPager mViewPager;
    private View mNoteListPageView;
    private View mAiPageView;
    private TextView mTabAi;
    private TextView mTabNotes;

    // 查询标记：文件夹下的笔记列表查询
    private static final int FOLDER_NOTE_LIST_QUERY_TOKEN = 0;
    // 查询标记：文件夹列表查询（用于移动笔记时选择目标文件夹）
    private static final int FOLDER_LIST_QUERY_TOKEN      = 1;

    // 上下文菜单选项：删除文件夹
    private static final int MENU_FOLDER_DELETE = 0;
    // 上下文菜单选项：查看文件夹
    private static final int MENU_FOLDER_VIEW = 1;
    // 上下文菜单选项：重命名文件夹
    private static final int MENU_FOLDER_CHANGE_NAME = 2;

    // SharedPreferences键：记录是否已添加应用介绍笔记
    private static final String PREFERENCE_ADD_INTRODUCTION = "net.micode.notes.introduction";

    /**
     * 列表状态枚举：
     * - NOTE_LIST：显示普通笔记列表（根目录）
     * - SUB_FOLDER：显示子文件夹内容
     * - CALL_RECORD_FOLDER：显示通话记录文件夹内容
     */
    private enum ListEditState {
        NOTE_LIST, SUB_FOLDER, CALL_RECORD_FOLDER
    };

    // 当前列表状态
    private ListEditState mState;
    // 异步查询处理器，用于处理ContentProvider的查询操作（避免主线程阻塞）
    private BackgroundQueryHandler mBackgroundQueryHandler;
    // 笔记列表适配器，负责将数据绑定到ListView
    private NotesListAdapter mNotesListAdapter;
    // 笔记列表视图
    private ListView mNotesListView;
    // 新建笔记按钮
    private View mAddNewNote;
    // 触摸事件分发标记：是否将事件分发给ListView
    private boolean mDispatch;
    // 触摸起始Y坐标（用于处理新建按钮的透明区域点击）
    private int mOriginY;
    // 分发给ListView的Y坐标（修正偏移后的坐标）
    private int mDispatchY;
    // 标题栏文本视图
    private TextView mTitleBar;
    // 当前所在文件夹ID（默认根目录）
    private long mCurrentFolderId;
    // 内容解析器，用于操作ContentProvider
    private ContentResolver mContentResolver;
    // 多选模式回调，处理列表多选状态的逻辑
    private ModeCallback mModeCallBack;
    // 日志标记
    private static final String TAG = "NotesListActivity";
    // 列表滚动速率
    public static final int NOTES_LISTVIEW_SCROLL_RATE = 30;
    // 当前聚焦的笔记数据项（用于上下文操作）
    private NoteItemData mFocusNoteDataItem;
    // 单个便签移动相关变量
    private boolean mIsSingleNoteMove = false;
    private NoteItemData mSingleNoteItemData;
    
    // 搜索相关成员变量
    private SearchBar mSearchBar;
    private boolean mIsSearching = false;
    private String mCurrentSearchQuery = "";
    
    // Selection Mode UI
    private View mSelectionBottomPanel;
    private View mBottomBarGroup;
    
    // 文件夹导航栈，用于支持多级文件夹导航
    private Stack<Long> mNavigationStack = new Stack<>();
    
    // 普通文件夹查询条件：按父文件夹ID筛选
    private static final String NORMAL_SELECTION = NoteColumns.PARENT_ID + "=?";
    // 根目录查询条件：
    // 1. 非系统类型且父ID为根目录的项
    // 2. 通话记录文件夹且包含笔记的项
    // 3. 文件夹类型且父ID为根目录的项
    private static final String ROOT_FOLDER_SELECTION = "(" + NoteColumns.TYPE + "<>"
            + Notes.TYPE_SYSTEM + " AND " + NoteColumns.PARENT_ID + "=?) OR ("
            + NoteColumns.ID + "=" + Notes.ID_CALL_RECORD_FOLDER + " AND "
            + NoteColumns.NOTES_COUNT + ">0) OR ("
            + NoteColumns.TYPE + "=" + Notes.TYPE_FOLDER + " AND " + NoteColumns.PARENT_ID + "=?)";
    
    // 搜索查询条件：匹配标题或内容，支持便签和文件夹
    private static final String SEARCH_SELECTION = "((" + NoteColumns.TITLE + " LIKE ?) OR (" + NoteColumns.SNIPPET + " LIKE ?) OR EXISTS (SELECT 1 FROM data WHERE data." + DataColumns.NOTE_ID + "=note." + NoteColumns.ID + " AND " + DataColumns.MIME_TYPE + "=\"" + Notes.TextNote.CONTENT_ITEM_TYPE + "\" AND " + DataColumns.CONTENT + " LIKE ?)) AND (" + NoteColumns.TYPE + "=" + Notes.TYPE_NOTE + " OR " + NoteColumns.TYPE + "=" + Notes.TYPE_FOLDER + ")";

    // 请求码：打开笔记详情
    private final static int REQUEST_CODE_OPEN_NODE = 102;
    // 请求码：新建笔记
    private final static int REQUEST_CODE_NEW_NODE  = 103;
    @Override
    /**
     *  Activity创建时调用的生命周期方法，用于初始化界面和数据
     *  @param savedInstanceState 保存的实例状态，用于恢复数据（如屏幕旋转时）
     */
    /*Bundle 是一个专门用于存储和传递键值对数据的核心类，设计初衷是为了解决组件间的数据交互问题，尤其适合在生命周期变化时暂存和传递数据*/
    protected void onCreate(Bundle savedInstanceState) {
        // 调用父类Activity的onCreate方法，完成基础初始化
        super.onCreate(savedInstanceState);
        // 设置当前Activity的布局文件为note_list.xml
        // (布局文件定义了便签列表的UI结构，如ListView、添加按钮等)
        setContentView(R.layout.note_list);

        // Initialize Dual Pane UI
        mViewPager = findViewById(R.id.view_pager);
        mTabAi = findViewById(R.id.tab_ai);
        mTabNotes = findViewById(R.id.tab_notes);

        LayoutInflater inflater = LayoutInflater.from(this);
        mNoteListPageView = inflater.inflate(R.layout.page_note_list, null);
        mAiPageView = inflater.inflate(R.layout.page_ai_note, null);

        mViewPager.setAdapter(new MainPagerAdapter());
        mViewPager.setCurrentItem(1); // Default to Notes List
        updateBottomBar(1);

        mViewPager.addOnPageChangeListener(new androidx.viewpager.widget.ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {}

            @Override
            public void onPageSelected(int position) {
                updateBottomBar(position);
            }

            @Override
            public void onPageScrollStateChanged(int state) {}
        });

        mTabAi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mViewPager.setCurrentItem(0);
            }
        });
        mTabNotes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mViewPager.setCurrentItem(1);
            }
        });

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            handleBackPress();
                        }
                    }
            );
        }
        // 初始化界面资源和成员变量（如列表视图、适配器、事件监听器等）
        initResources();

        /**
         * 当用户首次使用应用时，插入一条介绍性便签
         * （引导用户了解应用功能，仅在首次启动时执行）
         */
        setAppInfoFromRawRes();
        
        // 注册便签更新广播接收器
        registerNoteUpdateReceiver();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 取消注册便签更新广播接收器
        unregisterNoteUpdateReceiver();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == 101 || requestCode == 1001) {
            // 处理悬浮窗权限请求返回
            net.micode.notes.floating.PermissionManager.getInstance(this).onActivityResult(requestCode, resultCode, 
                new net.micode.notes.floating.PermissionManager.PermissionCallback() {
                    @Override
                    public void onPermissionGranted(net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                        startFloatingWindowService();
                    }

                    @Override
                    public void onPermissionDenied(net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                        Toast.makeText(NotesListActivity.this, "权限未授予，无法开启悬浮窗", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onPermissionPermanentlyDenied(net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                        showPermissionDeniedDialog();
                    }
                });
        } else if (resultCode == RESULT_OK
                && (requestCode == REQUEST_CODE_OPEN_NODE || requestCode == REQUEST_CODE_NEW_NODE)) {
            mNotesListAdapter.changeCursor(null);
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    /**
     * 首次启动应用时，从raw资源读取引导文本并创建引导便签
     * 仅在用户第一次打开应用时执行，通过SharedPreferences标记避免重复创建
     */
    private void setAppInfoFromRawRes() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);

        // 检查是否已添加过引导便签（通过PREFERENCE_ADD_INTRODUCTION标记判断）
        // 若为false，说明是首次使用，需要创建引导便签
        if (!sp.getBoolean(PREFERENCE_ADD_INTRODUCTION, false)) {
            // 用于拼接读取到的引导文本内容
            /*StringBuilder 是 Java 中用于动态拼接字符串的类，属于 java.lang 包*/
            StringBuilder sb = new StringBuilder();
            // 输入流，用于读取raw资源文件，InputStream 是 Java 中处理字节输入流的抽象类，属于 java.io 包
            InputStream in = null;

            try {
                // 打开raw目录下的introduction文件（引导文本内容）
                in = getResources().openRawResource(R.raw.introduction);

                // 若文件打开成功
                if (in != null) {
                    // 构建字符输入流（指定默认编码）
                    InputStreamReader isr = new InputStreamReader(in);
                    // 缓冲字符流，提高读取效率
                    BufferedReader br = new BufferedReader(isr);
                    // 缓冲区，每次读取1024个字符
                    char [] buf = new char[1024];
                    // 记录每次读取的字符长度
                    int len = 0;

                    // 循环读取文件内容，直到末尾（len=-1时结束）
                    while ((len = br.read(buf)) > 0) {
                        // 将读取到的字符追加到字符串构建器
                        sb.append(buf, 0, len);
                    }
                } else {
                    // 文件打开失败时记录错误日志并返回
                    Log.e(TAG, "Read introduction file error");
                    return;
                }
            } catch (IOException e) {
                // 读取过程中发生IO异常时，打印堆栈信息并返回
                e.printStackTrace();
                return;
            } finally {
                // 确保输入流最终被关闭，释放资源
                if(in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        // 关闭流时发生异常，打印堆栈信息
                        e.printStackTrace();
                    }
                }
            }

            // 创建一个空便签对象
            // 参数说明：
            // - 上下文：当前Activity
            // - 父文件夹ID：根目录（Notes.ID_ROOT_FOLDER）
            // - 桌面部件ID：无效（因为不是桌面部件生成的便签）
            // - 部件类型：无效
            // - 背景色：红色（ResourceParser.RED）
            WorkingNote note = WorkingNote.createEmptyNote(this, Notes.ID_ROOT_FOLDER,
                    AppWidgetManager.INVALID_APPWIDGET_ID, Notes.TYPE_WIDGET_INVALIDE,
                    ResourceParser.RED);

            // 将读取到的引导文本设置为便签内容
            note.setWorkingText(sb.toString());

            // 保存便签到数据库
            if (note.saveNote()) {
                // 保存成功后，更新偏好设置：标记为已添加引导便签
                sp.edit().putBoolean(PREFERENCE_ADD_INTRODUCTION, true).commit();
            } else {
                // 保存失败时记录错误日志
                Log.e(TAG, "Save introduction note error");
                return;
            }
        }
    }

    @Override

    protected void onStart() {
        // 调用父类的onStart()方法，确保Activity生命周期的正常执行
        super.onStart();
        // 启动异步查询笔记列表数据的操作
        startAsyncNotesListQuery();
    }
    /**
     * 初始化视图资源和监听器
     */
    private void initResources() {
        mContentResolver = this.getContentResolver();
        mBackgroundQueryHandler = new BackgroundQueryHandler(this.getContentResolver());
        mCurrentFolderId = Notes.ID_ROOT_FOLDER; // 默认根目录

        // Find views from the inflated Note List Page
        mNotesListView = (ListView) mNoteListPageView.findViewById(R.id.notes_list);
        // 添加列表底部视图
        mNotesListView.addFooterView(LayoutInflater.from(this).inflate(R.layout.note_list_footer, null),
                null, false);
        // 设置列表项点击监听器
        mNotesListView.setOnItemClickListener(new OnListItemClickListener());
        // 设置列表项长按监听器
        mNotesListView.setOnItemLongClickListener(this);

        mNotesListAdapter = new NotesListAdapter(this);
        mNotesListView.setAdapter(mNotesListAdapter);

        mSelectionBottomPanel = mNoteListPageView.findViewById(R.id.selection_bottom_panel);
        mBottomBarGroup = findViewById(R.id.bottom_bar_group);

        mAddNewNote = mNoteListPageView.findViewById(R.id.btn_new_note);
        mAddNewNote.setOnClickListener(this); // 新建笔记按钮点击事件
        
        mNoteListPageView.findViewById(R.id.btn_search_list).setOnClickListener(this);
        mNoteListPageView.findViewById(R.id.btn_menu_list).setOnClickListener(this);

        // mAddNewNote.setOnTouchListener(new NewNoteOnTouchListener()); // 移除旧的触摸监听
        mAddNewNote.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showTemplateSelectionDialog();
                return true;
            }
        });

        // 初始化触摸事件相关变量
        mDispatch = false;
        mDispatchY = 0;
        mOriginY = 0;

        mTitleBar = (TextView) mNoteListPageView.findViewById(R.id.tv_title_bar);
        mState = ListEditState.NOTE_LIST; // 默认状态为普通笔记列表
        mModeCallBack = new ModeCallback(); // 初始化多选模式回调
        
        // 初始化搜索栏
        mSearchBar = (SearchBar) mNoteListPageView.findViewById(R.id.global_search_bar);
        mSearchBar.setOnSearchListener(new SearchBar.OnSearchListener() {
            @Override
            public void onSearch(String query) {
                performSearch(query);
            }
            
            @Override
            public void onClear() {
                clearSearch();
            }
            
            @Override
            public void onClose() {
                closeSearch();
            }
        });

        // Initialize AI Chat UI
        mChatRecyclerView = mAiPageView.findViewById(R.id.chat_recycler_view);
        mChatInput = mAiPageView.findViewById(R.id.chat_input_edit_text);
        mChatSendBtn = mAiPageView.findViewById(R.id.chat_send_button);
        mQuickPromptsContainer = mAiPageView.findViewById(R.id.quick_prompts_container);
        mRagSwitch = mAiPageView.findViewById(R.id.rag_toggle_switch);

        if (mChatRecyclerView != null) {
            mChatAdapter = new ChatAdapter();
            mChatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            mChatRecyclerView.setAdapter(mChatAdapter);
            
            // Add initial greeting
            mChatAdapter.addMessage(new Message("assistant", "你好！我是你的智能便签助手，有什么可以帮你的吗？"));
        }

        if (mChatSendBtn != null) {
            mChatSendBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mIsGenerating) {
                        stopGeneration();
                    } else {
                        sendMessage();
                    }
                }
            });
        }
        
        if (mQuickPromptsContainer != null) {
            for (int i = 0; i < mQuickPromptsContainer.getChildCount(); i++) {
                View child = mQuickPromptsContainer.getChildAt(i);
                if (child instanceof TextView && !(child instanceof android.widget.CheckBox)) {
                    child.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String prompt = (String) v.getTag();
                            if (prompt != null) {
                                mChatInput.setText(prompt);
                                sendMessage();
                            }
                        }
                    });
                }
            }
        }
    }

    /**
     * 多选模式回调类，实现列表项的批量操作（删除、移动等）
     */
    private class ModeCallback implements ListView.MultiChoiceModeListener, View.OnClickListener {
        private View mCustomView;
        private TextView mSelectAllView;
        private TextView mTitleView;
        private TextView mCancelView;
        private ActionMode mActionMode;

        // Bottom Menu Buttons
        private View mPinBtn;
        private View mEncryptBtn;
        private View mDeleteBtn;
        private View mMoveBtn;

        /**
         * 创建动作模式时调用，初始化菜单
         */
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            // We are using a fake action mode via layout visibility toggling, so this might not be used if we switch to manual control.
            // But let's keep it compatible or if we decide to use it.
            // However, the user wants to remove the back button which is hard with system ActionMode.
            // So we will ignore this and use enterSelectionMode/exitSelectionMode manually.
            return false;
        }

        public boolean onPrepareActionMode(ActionMode mode, Menu menu) { return false; }
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) { return false; }
        public void onDestroyActionMode(ActionMode mode) { }
        public void onItemCheckedStateChanged(ActionMode mode, int position, long id, boolean checked) {
            mNotesListAdapter.setCheckedItem(position, checked);
            updateMenu();
        }

        // ... onClick implementation ...
        @Override
        public void onClick(View v) {
             switch (v.getId()) {
                case R.id.selection_select_all:
                    mNotesListAdapter.selectAll(!mNotesListAdapter.isAllSelected());
                    updateMenu();
                    break;
                case R.id.selection_cancel:
                    exitSelectionMode();
                    break;
                case R.id.selection_menu_pin:
                     batchPin();
                     break;
                case R.id.selection_menu_encrypt:
                     batchLock();
                     break;
                case R.id.selection_menu_delete:
                     if (mNotesListAdapter.getSelectedCount() == 0) {
                         Toast.makeText(NotesListActivity.this, getString(R.string.menu_select_none), Toast.LENGTH_SHORT).show();
                         return;
                     }
                     // Check if delete is disabled (should happen in updateMenu but double check here)
                     if (!mDeleteBtn.isEnabled()) return;

                     AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                     builder.setTitle(getString(R.string.alert_title_delete));
                     builder.setIcon(android.R.drawable.ic_dialog_alert);
                     builder.setMessage(getString(R.string.alert_message_delete_notes, mNotesListAdapter.getSelectedCount()));
                     builder.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                         public void onClick(DialogInterface dialog, int which) {
                             batchDelete();
                         }
                     });
                     builder.setNegativeButton(android.R.string.cancel, null);
                     builder.show();
                     break;
                case R.id.selection_menu_move:
                     if (mNotesListAdapter.getSelectedCount() == 0) {
                         Toast.makeText(NotesListActivity.this, getString(R.string.menu_select_none), Toast.LENGTH_SHORT).show();
                         return;
                     }
                     if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                        restoreNotesFromTrash();
                     } else {
                        startQueryDestinationFolders();
                     }
                     break;
             }
        }
        
        public void finishActionMode() {
            exitSelectionMode();
        }
    }

    private void enterSelectionMode() {
        if (mNotesListAdapter.isInChoiceMode()) return;

        // Hide Normal Top Bar
        View normalTopBar = mNoteListPageView.findViewById(R.id.normal_top_bar);
        if (normalTopBar != null) normalTopBar.setVisibility(View.GONE);

        // Show Selection Panels
        View selectionTopPanel = mNoteListPageView.findViewById(R.id.selection_top_panel);
        if (selectionTopPanel != null) selectionTopPanel.setVisibility(View.VISIBLE);
        if (mSelectionBottomPanel != null) mSelectionBottomPanel.setVisibility(View.VISIBLE);
        
        // Hide Bottom Bar Group (Tabs)
        if (mBottomBarGroup != null) mBottomBarGroup.setVisibility(View.GONE);

        // Hide Add Button
        if (mAddNewNote != null) mAddNewNote.setVisibility(View.GONE);

        // Init Selection Views
        if (selectionTopPanel != null) {
            selectionTopPanel.findViewById(R.id.selection_select_all).setOnClickListener(mModeCallBack);
            selectionTopPanel.findViewById(R.id.selection_cancel).setOnClickListener(mModeCallBack);
        }
        
        if (mSelectionBottomPanel != null) {
            ModeCallback callback = mModeCallBack;
            mModeCallBack.mPinBtn = mSelectionBottomPanel.findViewById(R.id.selection_menu_pin);
            mModeCallBack.mEncryptBtn = mSelectionBottomPanel.findViewById(R.id.selection_menu_encrypt);
            mModeCallBack.mDeleteBtn = mSelectionBottomPanel.findViewById(R.id.selection_menu_delete);
            mModeCallBack.mMoveBtn = mSelectionBottomPanel.findViewById(R.id.selection_menu_move);

            if (mModeCallBack.mPinBtn != null) mModeCallBack.mPinBtn.setOnClickListener(callback);
            if (mModeCallBack.mEncryptBtn != null) mModeCallBack.mEncryptBtn.setOnClickListener(callback);
            if (mModeCallBack.mDeleteBtn != null) mModeCallBack.mDeleteBtn.setOnClickListener(callback);
            if (mModeCallBack.mMoveBtn != null) mModeCallBack.mMoveBtn.setOnClickListener(callback);
        }

        mNotesListAdapter.setChoiceMode(true);
        mNotesListView.setLongClickable(false);
    }

    private void exitSelectionMode() {
        if (!mNotesListAdapter.isInChoiceMode()) return;

        // Show Normal Top Bar
        View normalTopBar = mNoteListPageView.findViewById(R.id.normal_top_bar);
        if (normalTopBar != null) normalTopBar.setVisibility(View.VISIBLE);

        // Hide Selection Panels
        View selectionTopPanel = mNoteListPageView.findViewById(R.id.selection_top_panel);
        if (selectionTopPanel != null) selectionTopPanel.setVisibility(View.GONE);
        if (mSelectionBottomPanel != null) mSelectionBottomPanel.setVisibility(View.GONE);

        // Show Bottom Bar Group (Tabs)
        if (mBottomBarGroup != null) mBottomBarGroup.setVisibility(View.VISIBLE);

        // Show Add Button
        if (mAddNewNote != null) mAddNewNote.setVisibility(View.VISIBLE);

        mNotesListAdapter.setChoiceMode(false);
        mNotesListView.setLongClickable(true);
    }

    private void updateMenu() {
        int selectedCount = mNotesListAdapter.getSelectedCount();
        View selectionTopPanel = mNoteListPageView.findViewById(R.id.selection_top_panel);
        if (selectionTopPanel != null) {
            TextView titleView = (TextView) selectionTopPanel.findViewById(R.id.selection_title);
            TextView selectAllView = (TextView) selectionTopPanel.findViewById(R.id.selection_select_all);
            
            String format = getResources().getString(R.string.menu_select_title, selectedCount);
            titleView.setText(format);
            
            if (mNotesListAdapter.isAllSelected()) {
                selectAllView.setText(R.string.menu_deselect_all);
            } else {
                selectAllView.setText(R.string.menu_select_all);
            }
        }
        
        // Update Bottom Buttons State based on Selection Type and Folder
        if (mSelectionBottomPanel != null) {
            TextView pinBtn = (TextView) mModeCallBack.mPinBtn;
            TextView encryptBtn = (TextView) mModeCallBack.mEncryptBtn;
            TextView deleteBtn = (TextView) mModeCallBack.mDeleteBtn;
            TextView moveBtn = (TextView) mModeCallBack.mMoveBtn;

            if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                // In Trash: Show Restore and Delete
                if (pinBtn != null) pinBtn.setVisibility(View.GONE);
                if (encryptBtn != null) encryptBtn.setVisibility(View.GONE);
                
                if (moveBtn != null) {
                    moveBtn.setVisibility(View.VISIBLE);
                    moveBtn.setText(R.string.menu_restore);
                    moveBtn.setCompoundDrawablesWithIntrinsicBounds(0, android.R.drawable.ic_menu_revert, 0, 0);
                }
                
                if (deleteBtn != null) {
                    deleteBtn.setText(R.string.menu_delete);
                    deleteBtn.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_menu_delete, 0, 0);
                }
            } else {
                // Normal Folder: Show Pin, Encrypt, Delete, Move
                if (pinBtn != null) {
                    pinBtn.setVisibility(View.VISIBLE);
                    pinBtn.setText(R.string.menu_pin);
                    pinBtn.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_menu_pin, 0, 0);
                }
                if (encryptBtn != null) {
                    encryptBtn.setVisibility(View.VISIBLE);
                    encryptBtn.setText(R.string.menu_lock);
                    encryptBtn.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_lock_outline, 0, 0);
                }
                if (moveBtn != null) {
                    moveBtn.setVisibility(View.VISIBLE);
                    moveBtn.setText(R.string.menu_move);
                    moveBtn.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.menu_move, 0, 0);
                }
                if (deleteBtn != null) {
                    deleteBtn.setText(R.string.menu_delete);
                    deleteBtn.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_menu_delete, 0, 0);
                }
            }
        }
    }

    /**
     * 批量置顶便签
     */
    private void batchPin() {
        try {
            HashSet<Long> selectedIds = mNotesListAdapter.getSelectedItemIds();
            if (selectedIds.size() == 0) {
                Toast.makeText(this, getString(R.string.menu_select_none), Toast.LENGTH_SHORT).show();
                return;
            }

            StringBuilder selection = new StringBuilder(NoteColumns.ID + " IN (");
            for (Long id : selectedIds) {
                selection.append(id).append(",");
            }
            selection.deleteCharAt(selection.length() - 1);
            selection.append(")");

            // Check if any selected item is pinned
            boolean hasPinned = false;
            Cursor cursor = getContentResolver().query(Notes.CONTENT_NOTE_URI, new String[]{NoteColumns.IS_PINNED}, selection.toString(), null, null);
            if (cursor != null) {
                try {
                    while (cursor.moveToNext()) {
                        if (cursor.getInt(0) == 1) {
                            hasPinned = true;
                            break;
                        }
                    }
                } finally {
                    cursor.close();
                }
            }

            ContentValues values = new ContentValues();
            values.put(NoteColumns.IS_PINNED, hasPinned ? 0 : 1);
            values.put(NoteColumns.LOCAL_MODIFIED, 1);

            getContentResolver().update(Notes.CONTENT_NOTE_URI, values, selection.toString(), new String[]{});

            int toastResId = hasPinned ? R.string.menu_unpin : R.string.menu_pin;
            Toast.makeText(this, getString(toastResId) + " " + getString(R.string.ticker_success), Toast.LENGTH_SHORT).show();
            startAsyncNotesListQuery();
            mModeCallBack.finishActionMode();
        } catch (Exception e) {
            Log.e(TAG, "Batch pin error", e);
            Toast.makeText(this, "Operation failed", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 批量加密便签
     */
    private void batchLock() {
        final HashSet<Long> selectedIds = mNotesListAdapter.getSelectedItemIds();
        if (selectedIds.size() == 0) {
            Toast.makeText(this, getString(R.string.menu_select_none), Toast.LENGTH_SHORT).show();
            return;
        }
        
        showBatchLockDialog(selectedIds);
    }

    private void showBatchLockDialog(final HashSet<Long> selectedIds) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_set_password, null);
        final EditText etPassword = dialogView.findViewById(R.id.et_password);
        final EditText etPasswordConfirm = dialogView.findViewById(R.id.et_password_confirm);
        final EditText etHint = dialogView.findViewById(R.id.et_password_hint);
        final ImageView ivVisibility = dialogView.findViewById(R.id.iv_password_visibility);
        final ImageView ivConfirmVisibility = dialogView.findViewById(R.id.iv_password_confirm_visibility);
        
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        // Visibility Toggles
        View.OnClickListener toggleListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditText et = (v.getId() == R.id.iv_password_visibility) ? etPassword : etPasswordConfirm;
                ImageView iv = (ImageView) v;
                
                if (et.getInputType() == (android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD)) {
                    et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    iv.setImageResource(R.drawable.ic_visibility);
                } else {
                    et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    iv.setImageResource(R.drawable.ic_visibility_off);
                }
                et.setSelection(et.getText().length());
            }
        };
        ivVisibility.setOnClickListener(toggleListener);
        ivConfirmVisibility.setOnClickListener(toggleListener);
        
        dialogView.findViewById(R.id.btn_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        
        dialogView.findViewById(R.id.btn_confirm).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String password = etPassword.getText().toString();
                String confirm = etPasswordConfirm.getText().toString();
                String hint = etHint.getText().toString();
                
                if (TextUtils.isEmpty(password)) {
                    Toast.makeText(NotesListActivity.this, R.string.error_password_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                
                if (!password.equals(confirm)) {
                    Toast.makeText(NotesListActivity.this, R.string.error_password_mismatch, Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Apply Lock
                net.micode.notes.tool.LockManager lockManager = net.micode.notes.tool.LockManager.getInstance(NotesListActivity.this);
                for (Long id : selectedIds) {
                    lockManager.setLock(id, password, hint);
                }
                
                Toast.makeText(NotesListActivity.this, R.string.success_locked, Toast.LENGTH_SHORT).show();
                startAsyncNotesListQuery();
                mModeCallBack.finishActionMode();
                dialog.dismiss();
            }
        });
        
        dialog.show();
    }

    /**
     * 新建笔记按钮的触摸事件监听器，处理透明区域点击穿透到列表的逻辑
     */
    private class NewNoteOnTouchListener implements OnTouchListener {

        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN: {
                    Display display = getWindowManager().getDefaultDisplay();
                    int screenHeight = display.getHeight();
                    int newNoteViewHeight = mAddNewNote.getHeight();
                    int start = screenHeight - newNoteViewHeight; // 按钮在屏幕中的起始Y坐标
                    int eventY = start + (int) event.getY(); // 转换为屏幕坐标

                    // 子文件夹状态下，减去标题栏高度修正坐标
                    if (mState == ListEditState.SUB_FOLDER) {
                        eventY -= mTitleBar.getHeight();
                        start -= mTitleBar.getHeight();
                    }

                    /**
                     * 特殊处理：新建按钮的透明区域点击需要穿透到下方列表
                     * 透明区域由公式 y = -0.12x + 94 界定（基于按钮局部坐标）
                     * 若点击位置在透明区域内，则将事件分发给ListView
                     */
                    if (event.getY() < (event.getX() * (-0.12) + 94)) {
                        // 获取列表最后一个可见项
                        View view = mNotesListView.getChildAt(mNotesListView.getChildCount() - 1
                                - mNotesListView.getFooterViewsCount());
                        // 检查点击位置是否在列表项范围内
                        if (view != null && view.getBottom() > start
                                && (view.getTop() < (start + 94))) {
                            mOriginY = (int) event.getY();
                            mDispatchY = eventY;
                            // 修正事件坐标为列表坐标系
                            event.setLocation(event.getX(), mDispatchY);
                            mDispatch = true; // 标记需要分发事件
                            return mNotesListView.dispatchTouchEvent(event); // 分发事件到列表
                        }
                    }
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    // 移动时持续分发事件
                    if (mDispatch) {
                        mDispatchY += (int) event.getY() - mOriginY;
                        event.setLocation(event.getX(), mDispatchY);
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }
                default: {
                    // 事件结束时分发最后一次事件并重置标记
                    if (mDispatch) {
                        event.setLocation(event.getX(), mDispatchY);
                        mDispatch = false;
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }
            }
            return false;
        }

    };

    /**
     * 启动异步查询加载笔记列表数据
     */
    private void startAsyncNotesListQuery() {
        if (mIsSearching && !TextUtils.isEmpty(mCurrentSearchQuery)) {
            // 搜索模式：使用搜索查询条件
            String searchQuery = "%" + mCurrentSearchQuery + "%";
            String[] selectionArgs = {searchQuery, searchQuery, searchQuery}; // 三个参数，分别用于标题、摘要和内容匹配
            
            mBackgroundQueryHandler.startQuery(FOLDER_NOTE_LIST_QUERY_TOKEN, null,
                    Notes.CONTENT_NOTE_URI, NoteItemData.PROJECTION, SEARCH_SELECTION, selectionArgs,
                    NoteColumns.TYPE + " DESC, " + NoteColumns.IS_PINNED + " DESC, " + NoteColumns.PINNED_ORDER + " ASC, " + NoteColumns.MODIFIED_DATE + " DESC");
        } else {
            // 普通模式：根据当前文件夹ID选择查询条件（根目录或普通文件夹）
            String selection = (mCurrentFolderId == Notes.ID_ROOT_FOLDER) ? ROOT_FOLDER_SELECTION
                    : NORMAL_SELECTION;
            String[] selectionArgs;
            
            // 根目录查询需要两个参数，普通文件夹查询需要一个参数
            if (mCurrentFolderId == Notes.ID_ROOT_FOLDER) {
                selectionArgs = new String[] {
                        String.valueOf(mCurrentFolderId),
                        String.valueOf(mCurrentFolderId)
                };
            } else {
                selectionArgs = new String[] {
                        String.valueOf(mCurrentFolderId)
                };
            }
            
            // 发起异步查询，排序规则：文件夹优先，然后置顶便签在前，按置顶顺序排列，未置顶便签按修改时间排序
            mBackgroundQueryHandler.startQuery(FOLDER_NOTE_LIST_QUERY_TOKEN, null,
                    Notes.CONTENT_NOTE_URI, NoteItemData.PROJECTION, selection, selectionArgs,
                    NoteColumns.TYPE + " DESC, " + NoteColumns.IS_PINNED + " DESC, " + NoteColumns.PINNED_ORDER + " ASC, " + NoteColumns.MODIFIED_DATE + " DESC");
        }
    }
    
    /**
     * 执行搜索操作
     * @param query 搜索关键词
     */
    private void performSearch(String query) {
        mCurrentSearchQuery = query;
        mIsSearching = !TextUtils.isEmpty(query);
        // 将搜索关键词传递给适配器，用于高亮显示匹配内容
        mNotesListAdapter.setSearchQuery(query);
        startAsyncNotesListQuery();
    }
    
    /**
     * 清除搜索内容
     */
    private void clearSearch() {
        mCurrentSearchQuery = "";
        mIsSearching = false;
        // 清除搜索关键词，取消高亮显示
        mNotesListAdapter.setSearchQuery(null);
        startAsyncNotesListQuery();
    }
    
    /**
     * 关闭搜索栏
     */
    private void closeSearch() {
        clearSearch();
        mSearchBar.clear();
        mSearchBar.hide();
        // Restore right-side icons and spacer
        View searchIcon = mNoteListPageView.findViewById(R.id.btn_search_list);
        View addBtn = mNoteListPageView.findViewById(R.id.btn_new_note);
        View menuBtn = mNoteListPageView.findViewById(R.id.btn_menu_list);
        View spacer = mNoteListPageView.findViewById(R.id.spacer_right);
        if (searchIcon != null) searchIcon.setVisibility(View.VISIBLE);
        if (addBtn != null) addBtn.setVisibility(View.VISIBLE);
        if (menuBtn != null) menuBtn.setVisibility(View.VISIBLE);
        if (spacer != null) spacer.setVisibility(View.VISIBLE);
    }

    /**
     * 异步查询处理器，继承自AsyncQueryHandler，处理ContentProvider查询
     */
    private final class BackgroundQueryHandler extends AsyncQueryHandler {
        public BackgroundQueryHandler(ContentResolver contentResolver) {
            super(contentResolver);
        }

        /**
         * 查询完成时回调
         */
        @Override
        protected void onQueryComplete(int token, Object cookie, Cursor cursor) {
            switch (token) {
                case FOLDER_NOTE_LIST_QUERY_TOKEN:
                    // 笔记列表查询完成，更新适配器数据
                    mNotesListAdapter.changeCursor(cursor);
                    break;
                case FOLDER_LIST_QUERY_TOKEN:
                    // 文件夹列表查询完成，显示文件夹选择菜单
                    if (cursor != null && cursor.getCount() > 0) {
                        if (mIsSingleNoteMove) {
                            showFolderListMenuForSingleNote(cursor, mSingleNoteItemData);
                            // 重置标志
                            mIsSingleNoteMove = false;
                            mSingleNoteItemData = null;
                        } else {
                            showFolderListMenu(cursor);
                        }
                    } else {
                        Log.e(TAG, "Query folder failed");
                    }
                    break;
                default:
                    return;
            }
        }
    }

    /**
     * 显示文件夹列表菜单（用于移动笔记时选择目标文件夹）
     */
    private void showFolderListMenu(Cursor cursor) {
        AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
        builder.setTitle(R.string.menu_title_select_folder);
        final FoldersListAdapter adapter = new FoldersListAdapter(this, cursor);
        // 设置适配器并处理选择事件
        builder.setAdapter(adapter, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                // 批量移动笔记到选中文件夹
                DataUtils.batchMoveToFolder(mContentResolver,
                        mNotesListAdapter.getSelectedItemIds(), adapter.getItemId(which));
                // 显示移动成功提示
                Toast.makeText(
                        NotesListActivity.this,
                        getString(R.string.format_move_notes_to_folder,
                                mNotesListAdapter.getSelectedCount(),
                                adapter.getFolderName(NotesListActivity.this, which)),
                        Toast.LENGTH_SHORT).show();
                mModeCallBack.finishActionMode(); // 结束多选模式
            }
        });
        builder.show();
    }

    /**
     * 显示文件夹列表菜单（用于移动单个便签时选择目标文件夹）
     * @param cursor 文件夹列表游标
     * @param itemData 要移动的便签数据
     */
    private void showFolderListMenuForSingleNote(Cursor cursor, final NoteItemData itemData) {
        AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
        builder.setTitle(R.string.menu_title_select_folder);
        final FoldersListAdapter adapter = new FoldersListAdapter(this, cursor);
        // 设置适配器并处理选择事件
        builder.setAdapter(adapter, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                // 移动单个便签到选中文件夹
                HashSet<Long> selectedIds = new HashSet<Long>();
                selectedIds.add(itemData.getId());
                DataUtils.batchMoveToFolder(mContentResolver, selectedIds, adapter.getItemId(which));
                // 显示移动成功提示
                Toast.makeText(
                        NotesListActivity.this,
                        getString(R.string.format_move_notes_to_folder,
                                1,
                                adapter.getFolderName(NotesListActivity.this, which)),
                        Toast.LENGTH_SHORT).show();
                // 重新查询数据，更新列表
                startAsyncNotesListQuery();
                // 清除适配器中的选中状态（避免影响后续操作）
                mNotesListAdapter.getSelectedItemIds().clear();
            }
        });
        builder.show();
    }
    
    /**
     * 新建笔记，跳转到编辑界面
     */
    private void createNewNote() {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, mCurrentFolderId); // 传递当前文件夹ID
        this.startActivityForResult(intent, REQUEST_CODE_NEW_NODE);
    }

    /**
     * 从回收站恢复笔记到原来的文件夹
     */
    private void restoreNotesFromTrash() {
        new AsyncTask<Void, Void, Integer>() {
            protected Integer doInBackground(Void... unused) {
                // 获取选中项的ID集合
                HashSet<Long> selectedIds = mNotesListAdapter.getSelectedItemIds();
                
                // 查询每个便签的ORIGIN_PARENT_ID，恢复到原来的文件夹
                for (long id : selectedIds) {
                    // 查询便签的原始文件夹ID
                    Cursor cursor = getContentResolver().query(
                            ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, id),
                            new String[]{NoteColumns.ORIGIN_PARENT_ID},
                            null, null, null);
                    
                    if (cursor != null && cursor.moveToFirst()) {
                        long originParentId = cursor.getLong(0);
                        cursor.close();
                        
                        // 检查ORIGIN_PARENT_ID是否有效
                        if (originParentId <= 0) {
                            // 如果ORIGIN_PARENT_ID无效，恢复到根文件夹
                            originParentId = Notes.ID_ROOT_FOLDER;
                            Log.w(TAG, "批量恢复便签时发现无效的ORIGIN_PARENT_ID，将恢复到根文件夹: " + id);
                        }
                        
                        // 调用moveNoteToFoler方法恢复便签，该方法会自动处理ORIGIN_PARENT_ID
                        DataUtils.moveNoteToFoler(mContentResolver, id, Notes.ID_TRASH_FOLER, originParentId);
                    } else if (cursor != null) {
                        cursor.close();
                        Log.e(TAG, "批量恢复便签时查询ORIGIN_PARENT_ID失败: " + id);
                    }
                }
                
                return selectedIds.size();
            }

            @Override
            protected void onPostExecute(Integer count) {
                // 显示恢复成功提示
                Toast.makeText(
                        NotesListActivity.this,
                        getString(R.string.format_move_notes_to_folder, count, getString(R.string.menu_move_parent_folder)),
                        Toast.LENGTH_SHORT).show();
                // 结束动作模式
                mModeCallBack.finishActionMode();
            }
        }.execute();
    }

    /**
     * 批量删除笔记
     */
    private void batchDelete() {
        new AsyncTask<Void, Void, HashSet<AppWidgetAttribute>>() {
            protected HashSet<AppWidgetAttribute> doInBackground(Void... unused) {
                // 获取选中项关联的 widget 信息
                HashSet<AppWidgetAttribute> widgets = mNotesListAdapter.getSelectedWidget();
                
                // 根据当前文件夹判断是否在回收站中
                if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                    // 在回收站中：执行永久删除操作
                    if (!DataUtils.batchDeleteNotesPermanently(mContentResolver, mNotesListAdapter.getSelectedItemIds())) {
                        Log.e(TAG, "Delete notes permanently error, should not happens");
                    }
                } else if (!isSyncMode()) {
                    // 非同步模式：直接删除笔记（移动到回收站）
                    if (DataUtils.batchDeleteNotes(mContentResolver, mNotesListAdapter
                            .getSelectedItemIds())) {
                    } else {
                        Log.e(TAG, "Delete notes error, should not happens");
                    }
                } else {
                    // 同步模式：将笔记移动到回收站
                    if (!DataUtils.batchMoveToFolder(mContentResolver, mNotesListAdapter
                            .getSelectedItemIds(), Notes.ID_TRASH_FOLER)) {
                        Log.e(TAG, "Move notes to trash folder error, should not happens");
                    }
                }
                return widgets;
            }

            @Override
            protected void onPostExecute(HashSet<AppWidgetAttribute> widgets) {
                // 批量删除操作执行完成后回调
                if (widgets != null) {
                    // 遍历相关小部件并更新
                    for (AppWidgetAttribute widget : widgets) {
                        // 校验小部件ID和类型有效性
                        if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                                && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                            updateWidget(widget.widgetId, widget.widgetType);
                        }
                    }
                }
                // 结束动作模式（如批量选择模式）
                mModeCallBack.finishActionMode();
            }
        }.execute();
    }

    /**
     * 删除文件夹（移动到回收站）
     * @param folderId 要删除的文件夹ID
     */
    private void deleteFolder(long folderId) {
        // 根文件夹不允许删除
        if (folderId == Notes.ID_ROOT_FOLDER) {
            Log.e(TAG, "Wrong folder id, should not happen " + folderId);
            return;
        }

        // 构建要删除的文件夹ID集合
        HashSet<Long> ids = new HashSet<Long>();
        ids.add(folderId);
        // 获取该文件夹关联的小部件信息
        HashSet<AppWidgetAttribute> widgets = DataUtils.getFolderNoteWidget(mContentResolver,
                folderId);

        if (!isSyncMode()) {
            // 非同步模式下直接删除文件夹（移动到回收站）
            DataUtils.batchDeleteNotes(mContentResolver, ids);
        } else {
            // 同步模式下将文件夹移到回收站
            DataUtils.batchMoveToFolder(mContentResolver, ids, Notes.ID_TRASH_FOLER);
        }

        // 更新关联的小部件
        if (widgets != null) {
            for (AppWidgetAttribute widget : widgets) {
                if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                        && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                    updateWidget(widget.widgetId, widget.widgetType);
                }
            }
        }
        
        // 刷新列表
        startAsyncNotesListQuery();
    }
    
    /**
     * 从回收站恢复文件夹
     * @param folderId 要恢复的文件夹ID
     */
    private void restoreFolderFromTrash(long folderId) {
        // 根文件夹不需要恢复
        if (folderId == Notes.ID_ROOT_FOLDER) {
            Log.e(TAG, "Wrong folder id, should not happen " + folderId);
            return;
        }
        
        try {
            // 查询文件夹的原始父文件夹ID
            Cursor cursor = getContentResolver().query(
                    ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, folderId),
                    new String[]{NoteColumns.ORIGIN_PARENT_ID},
                    null, null, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                long originParentId = cursor.getLong(0);
                cursor.close();
                
                // 如果原始父文件夹ID无效，恢复到根文件夹
                if (originParentId <= 0) {
                    originParentId = Notes.ID_ROOT_FOLDER;
                    Log.w(TAG, "恢复文件夹时发现无效的ORIGIN_PARENT_ID，将恢复到根文件夹: " + folderId);
                }
                
                // 从回收站恢复文件夹
                DataUtils.moveNoteToFoler(mContentResolver, folderId, Notes.ID_TRASH_FOLER, originParentId);
                
                // 刷新列表
                startAsyncNotesListQuery();
            } else if (cursor != null) {
                cursor.close();
                Log.e(TAG, "恢复文件夹时查询ORIGIN_PARENT_ID失败: " + folderId);
            }
        } catch (Exception e) {
            Log.e(TAG, "恢复文件夹时发生异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 永久删除文件夹
     * @param folderId 要永久删除的文件夹ID
     */
    private void permanentDeleteFolder(long folderId) {
        // 根文件夹不允许删除
        if (folderId == Notes.ID_ROOT_FOLDER) {
            Log.e(TAG, "Wrong folder id, should not happen " + folderId);
            return;
        }
        
        // 构建要永久删除的文件夹ID集合
        HashSet<Long> ids = new HashSet<Long>();
        ids.add(folderId);
        
        // 永久删除文件夹
        DataUtils.batchDeleteNotesPermanently(mContentResolver, ids);
        
        // 刷新列表
        startAsyncNotesListQuery();
    }

    /**
     * 打开笔记进行查看/编辑
     * @param data 笔记数据对象
     */
    private void openNode(NoteItemData data) {
        if (data.isLocked()) {
            long noteId = data.getId();
            String hint = net.micode.notes.tool.LockManager.getInstance(this).getPasswordHint(noteId);
            UnlockDialog dialog = new UnlockDialog(this, hint, new UnlockDialog.OnUnlockListener() {
                @Override
                public void onUnlock(String password) {
                    boolean ok = net.micode.notes.tool.LockManager.getInstance(NotesListActivity.this).checkPassword(noteId, password);
                    if (ok) {
                        Intent intent = new Intent(NotesListActivity.this, NoteEditActivity.class);
                        intent.setAction(Intent.ACTION_VIEW);
                        intent.putExtra(Intent.EXTRA_UID, noteId);
                        NotesListActivity.this.startActivityForResult(intent, REQUEST_CODE_OPEN_NODE);
                    } else {
                        Toast.makeText(NotesListActivity.this, "Password incorrect", Toast.LENGTH_SHORT).show();
                    }
                }
            });
            dialog.show();
            return;
        }
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_VIEW);
        intent.putExtra(Intent.EXTRA_UID, data.getId());
        this.startActivityForResult(intent, REQUEST_CODE_OPEN_NODE);
    }

    /**
     * 打开文件夹，显示文件夹内的笔记
     * @param data 文件夹数据对象
     */
    private void openFolder(NoteItemData data) {
        // 将当前文件夹ID入栈，记录导航历史
        mNavigationStack.push(mCurrentFolderId);
        
        // 设置新的当前文件夹ID
        mCurrentFolderId = data.getId();
        // 异步查询文件夹内的笔记列表
        startAsyncNotesListQuery();

        // 根据文件夹类型设置界面状态
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mState = ListEditState.CALL_RECORD_FOLDER;
            mAddNewNote.setVisibility(View.GONE); // 通话记录文件夹隐藏新建笔记按钮
        } else {
            mState = ListEditState.SUB_FOLDER;
        }

        // 设置标题栏文本
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mTitleBar.setText(R.string.call_record_folder_name);
        } else {
            mTitleBar.setText(data.getSnippet());
        }
        mTitleBar.setVisibility(View.VISIBLE);
    }

    /**
     * 点击事件处理
     */
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.btn_new_note:
                // 点击新建笔记按钮
                createNewNote();
                break;
            case R.id.btn_menu_list:
                Log.d(TAG, "Menu button clicked");
                showPopupMenu(v);
                break;
            case R.id.btn_search_list:
                // Show search bar
                mSearchBar.show();
                // Expand search bar by hiding right-side icons and spacer
                View searchIcon = mNoteListPageView.findViewById(R.id.btn_search_list);
                View addBtn = mNoteListPageView.findViewById(R.id.btn_new_note);
                View menuBtn = mNoteListPageView.findViewById(R.id.btn_menu_list);
                View spacer = mNoteListPageView.findViewById(R.id.spacer_right);
                if (searchIcon != null) searchIcon.setVisibility(View.GONE);
                if (addBtn != null) addBtn.setVisibility(View.GONE);
                if (menuBtn != null) menuBtn.setVisibility(View.GONE);
                if (spacer != null) spacer.setVisibility(View.GONE);
                break;
            case R.id.tab_ai:
                mViewPager.setCurrentItem(0);
                break;
            case R.id.tab_notes:
                mViewPager.setCurrentItem(1);
                break;
            default:
                break;
        }
    }

    private void checkAndRequestFloatWindowPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请开启悬浮窗权限以使用该功能", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, 101);
            } else {
                Toast.makeText(this, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPopupMenu(View anchor) {
        android.content.Context wrapper = new android.view.ContextThemeWrapper(this, R.style.RoundedPopupMenuTheme);
        PopupMenu popup = new PopupMenu(wrapper, anchor);
        Menu menu = popup.getMenu();
        
        // Inflate based on state
        if (mState == ListEditState.NOTE_LIST) {
            popup.getMenuInflater().inflate(R.menu.note_list, menu);
            MenuItem syncItem = menu.findItem(R.id.menu_sync);
            if (syncItem != null) {
                syncItem.setTitle(GTaskSyncService.isSyncing() ? R.string.menu_sync_cancel : R.string.menu_sync);
            }
        } else if (mState == ListEditState.SUB_FOLDER) {
            popup.getMenuInflater().inflate(R.menu.sub_folder, menu);
        } else if (mState == ListEditState.CALL_RECORD_FOLDER) {
            popup.getMenuInflater().inflate(R.menu.call_record_folder, menu);
        }
        
        // Hide Search item from menu as we have a button
        MenuItem searchItem = menu.findItem(R.id.menu_search);
        if (searchItem != null) searchItem.setVisible(false);

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                return onOptionsItemSelected(item);
            }
        });
        
        setForceShowIcon(popup);
        popup.show();
    }

    private void setForceShowIcon(PopupMenu popupMenu) {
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
     * 显示软键盘
     */
    private void showSoftInput() {
        InputMethodManager inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
        }
    }

    /**
     * 隐藏软键盘
     * @param view 触发隐藏的视图
     */
    private void hideSoftInput(View view) {
        InputMethodManager inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    /**
     * 显示创建或修改文件夹的对话框
     * @param create true-创建文件夹，false-修改文件夹
     */
    private void showCreateOrModifyFolderDialog(final boolean create) {
        final AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_text, null);
        final EditText etName = (EditText) view.findViewById(R.id.et_foler_name);
        showSoftInput(); // 显示软键盘

        // 根据操作类型（创建/修改）初始化对话框
        if (!create) {
            // 修改文件夹：设置当前文件夹名称
            if (mFocusNoteDataItem != null) {
                etName.setText(mFocusNoteDataItem.getSnippet());
                builder.setTitle(getString(R.string.menu_folder_change_name));
            } else {
                Log.e(TAG, "The long click data item is null");
                return;
            }
        } else {
            // 创建文件夹：清空输入框
            etName.setText("");
            builder.setTitle(this.getString(R.string.menu_create_folder));
        }

        builder.setPositiveButton(android.R.string.ok, null);
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                hideSoftInput(etName); // 取消时隐藏软键盘
            }
        });

        final Dialog dialog = builder.setView(view).show();
        final Button positive = (Button)dialog.findViewById(android.R.id.button1);
        positive.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                hideSoftInput(etName); // 点击确定时隐藏软键盘
                String name = etName.getText().toString();

                // 检查文件夹名称是否已存在
                if (DataUtils.checkVisibleFolderName(mContentResolver, name)) {
                    Toast.makeText(NotesListActivity.this, getString(R.string.folder_exist, name),
                            Toast.LENGTH_LONG).show();
                    etName.setSelection(0, etName.length()); // 选中输入框文本便于修改
                    return;
                }

                if (!create) {
                    // 修改文件夹名称
                    if (!TextUtils.isEmpty(name)) {
                        ContentValues values = new ContentValues();
                        values.put(NoteColumns.SNIPPET, name);
                        values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
                        values.put(NoteColumns.LOCAL_MODIFIED, 1); // 标记为本地已修改
                        mContentResolver.update(Notes.CONTENT_NOTE_URI, values, NoteColumns.ID
                                + "=?", new String[] {
                                String.valueOf(mFocusNoteDataItem.getId())
                        });
                    }
                } else if (!TextUtils.isEmpty(name)) {
                    // 创建新文件夹，设置父文件夹为当前文件夹
                    ContentValues values = new ContentValues();
                    values.put(NoteColumns.SNIPPET, name);
                    values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
                    values.put(NoteColumns.PARENT_ID, mCurrentFolderId); // 设置父文件夹ID为当前文件夹
                    mContentResolver.insert(Notes.CONTENT_NOTE_URI, values);
                }
                dialog.dismiss();
            }
        });

        // 初始状态：输入框为空时禁用确定按钮
        if (TextUtils.isEmpty(etName.getText())) {
            positive.setEnabled(false);
        }

        // 监听输入框文本变化，控制确定按钮状态
        etName.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // 文本变化前回调（未实现）
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 文本变化时：为空则禁用按钮，否则启用
                if (TextUtils.isEmpty(etName.getText())) {
                    positive.setEnabled(false);
                } else {
                    positive.setEnabled(true);
                }
            }

            public void afterTextChanged(Editable s) {
                // 文本变化后回调（未实现）
            }
        });
    }

    /**
     * 处理返回键事件
     */
    private void handleBackPress() {
        // Check if current folder is Trash
        if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
            mCurrentFolderId = Notes.ID_ROOT_FOLDER;
            mState = ListEditState.NOTE_LIST;
            startAsyncNotesListQuery();
            return;
        }

        switch (mState) {
            case SUB_FOLDER:
                // 从子文件夹返回上一级文件夹
                if (!mNavigationStack.isEmpty()) {
                    // 从导航栈中弹出上一级文件夹ID
                    mCurrentFolderId = mNavigationStack.pop();
                    // 重新查询数据
                    startAsyncNotesListQuery();
                    
                    // 如果返回后是根目录，恢复根目录状态
                    if (mCurrentFolderId == Notes.ID_ROOT_FOLDER) {
                        mState = ListEditState.NOTE_LIST;
                        mTitleBar.setVisibility(View.GONE);
                    } else {
                        // 否则保持子文件夹状态，并更新标题栏
                        mState = ListEditState.SUB_FOLDER;
                        // 查询当前文件夹信息，更新标题
                        updateTitleBarForCurrentFolder();
                    }
                } else {
                    // 导航栈为空，返回根目录
                    mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                    mState = ListEditState.NOTE_LIST;
                    startAsyncNotesListQuery();
                    mTitleBar.setVisibility(View.GONE);
                }
                break;
            case CALL_RECORD_FOLDER:
                // 从通话记录文件夹返回根目录
                mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                mState = ListEditState.NOTE_LIST;
                mAddNewNote.setVisibility(View.VISIBLE); // 显示新建笔记按钮
                mTitleBar.setVisibility(View.GONE);
                startAsyncNotesListQuery(); // 重新查询数据
                break;
            case NOTE_LIST:
                // 根目录下直接返回
                super.onBackPressed();
                break;
            default:
                break;
        }
    }
    
    /**
     * 处理返回键事件（兼容传统方式）
     */
    @Override
    public void onBackPressed() {
        if (mNotesListAdapter.isInChoiceMode()) {
            exitSelectionMode();
            return;
        }
        handleBackPress();
    }
    
    /**
     * 更新标题栏文本为当前文件夹名称
     */
    private void updateTitleBarForCurrentFolder() {
        // 查询当前文件夹信息
        Cursor cursor = mContentResolver.query(
                Notes.CONTENT_NOTE_URI,
                new String[]{NoteColumns.SNIPPET},
                NoteColumns.ID + "=?",
                new String[]{String.valueOf(mCurrentFolderId)},
                null);
        
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                String folderName = cursor.getString(0);
                mTitleBar.setText(folderName);
            }
            cursor.close();
        }
    }

    /**
     * 更新桌面小部件
     * @param appWidgetId 小部件ID
     * @param appWidgetType 小部件类型
     */
    private void updateWidget(int appWidgetId, int appWidgetType) {
        Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        // 根据小部件类型设置对应的广播接收器
        if (appWidgetType == Notes.TYPE_WIDGET_2X) {
            intent.setClass(this, NoteWidgetProvider_2x.class);
        } else if (appWidgetType == Notes.TYPE_WIDGET_4X) {
            intent.setClass(this, NoteWidgetProvider_4x.class);
        } else {
            Log.e(TAG, "Unspported widget type");
            return;
        }

        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[] {
                appWidgetId
        });

        sendBroadcast(intent); // 发送广播更新小部件
        setResult(RESULT_OK, intent);
    }

    /**
     * 文件夹长按菜单创建监听器
     */
    private final OnCreateContextMenuListener mFolderOnCreateContextMenuListener = new OnCreateContextMenuListener() {
        public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
            if (mFocusNoteDataItem != null) {
                menu.setHeaderTitle(mFocusNoteDataItem.getSnippet()); // 菜单标题设为文件夹名称
                
                // 根据当前是否在回收站中显示不同的菜单选项
                if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                    // 在回收站中：显示永久删除和恢复选项
                    menu.add(0, MENU_FOLDER_DELETE, 0, R.string.menu_permanent_delete); // 永久删除
                    menu.add(0, MENU_FOLDER_VIEW, 0, R.string.menu_restore); // 恢复
                } else {
                    // 不在回收站中：显示查看、删除和重命名选项
                    menu.add(0, MENU_FOLDER_VIEW, 0, R.string.menu_folder_view); // 查看
                    menu.add(0, MENU_FOLDER_DELETE, 0, R.string.menu_folder_delete); // 删除
                    menu.add(0, MENU_FOLDER_CHANGE_NAME, 0, R.string.menu_folder_change_name); // 重命名
                }
            }
        }
    };

    /**
     * 上下文菜单关闭时回调
     */
    @Override
    public void onContextMenuClosed(Menu menu) {
        if (mNotesListView != null) {
            // 清除列表的上下文菜单监听器，避免重复触发
            mNotesListView.setOnCreateContextMenuListener(null);
        }
        super.onContextMenuClosed(menu);
    }

    /**
     * 上下文菜单项选择事件处理
     */
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (mFocusNoteDataItem == null) {
            Log.e(TAG, "The long click data item is null");
            return false;
        }
        switch (item.getItemId()) {
            case MENU_FOLDER_VIEW:
                if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                    // 在回收站中：恢复文件夹
                    restoreFolderFromTrash(mFocusNoteDataItem.getId());
                } else {
                    // 不在回收站中：查看文件夹
                    openFolder(mFocusNoteDataItem);
                }
                break;
            case MENU_FOLDER_DELETE:
                // 显示删除确认对话框
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(getString(R.string.alert_title_delete));
                builder.setIcon(android.R.drawable.ic_dialog_alert);
                if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                    // 在回收站中：永久删除
                    builder.setMessage(getString(R.string.alert_message_permanent_delete_folder));
                    builder.setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface dialog, int which) {
                                    permanentDeleteFolder(mFocusNoteDataItem.getId()); // 确认永久删除文件夹
                                }
                            });
                } else {
                    // 不在回收站中：移动到回收站
                    builder.setMessage(getString(R.string.alert_message_delete_folder));
                    builder.setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface dialog, int which) {
                                    deleteFolder(mFocusNoteDataItem.getId()); // 确认删除文件夹
                                }
                            });
                }
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.show();
                break;
            case MENU_FOLDER_CHANGE_NAME:
                // 修改文件夹名称
                showCreateOrModifyFolderDialog(false);
                break;
            default:
                break;
        }

        return true;
    }

    /**
     * 准备选项菜单（根据当前状态动态调整菜单）
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menu.clear(); // 清空现有菜单
        // 根据当前界面状态加载对应的菜单资源
        if (mState == ListEditState.NOTE_LIST) {
            getMenuInflater().inflate(R.menu.note_list, menu);
            // 根据同步状态更新同步菜单的文本
            menu.findItem(R.id.menu_sync).setTitle(
                    GTaskSyncService.isSyncing() ? R.string.menu_sync_cancel : R.string.menu_sync);
        } else if (mState == ListEditState.SUB_FOLDER) {
            getMenuInflater().inflate(R.menu.sub_folder, menu);
        } else if (mState == ListEditState.CALL_RECORD_FOLDER) {
            getMenuInflater().inflate(R.menu.call_record_folder, menu);
        } else {
            Log.e(TAG, "Wrong state:" + mState);
        }
        return true;
    }

    /**
     * 选项菜单项选择事件处理
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_new_folder: {
                // 新建文件夹
                showCreateOrModifyFolderDialog(true);
                break;
            }
            case R.id.menu_export_text: {
                // 导出笔记为文本
                exportNoteToText();
                break;
            }
            case R.id.menu_sync: {
                // 同步相关操作
                if (isSyncMode()) {
                    // 已开启同步模式：根据菜单文本判断是开始还是取消同步
                    if (TextUtils.equals(item.getTitle(), getString(R.string.menu_sync))) {                    // 开始同步
                        GTaskSyncService.startSync(this);
                    } else {
                        // 取消同步
                        GTaskSyncService.cancelSync(this);
                    }
                } else {
                    // 未开启同步模式：跳转到设置页面
                    startPreferenceActivity();
                }
                break;
            }
            case R.id.menu_setting: {
                // 跳转到设置页面
                startPreferenceActivity();
                break;
            }
            case R.id.menu_new_note: {
                // 新建笔记
                createNewNote();
                break;
            }
            case R.id.menu_search:
                // 触发搜索功能
                onSearchRequested();
                break;
            case R.id.menu_trash: {
                // 显示回收站
                mCurrentFolderId = Notes.ID_TRASH_FOLER;
                mNavigationStack.clear();
                mNavigationStack.push(mCurrentFolderId);
                startAsyncNotesListQuery();
                break;
            }
            case R.id.menu_floating_window: {
                // 处理悬浮窗菜单点击
                handleFloatingWindowMenuClick();
                break;
            }
            default:
                break;
        }
        return true;
    }

    /**
     * 处理搜索请求
     */
    @Override
    public boolean onSearchRequested() {
        // 启动搜索功能，参数分别为：搜索内容、是否显示搜索框、额外数据、是否全局搜索
        startSearch(null, false, null /* appData */, false);
        return true;
    }
    
    /**
     * 处理悬浮窗菜单点击
     */
    private void handleFloatingWindowMenuClick() {
        Log.d(TAG, "handleFloatingWindowMenuClick called");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                // 原生系统的请求方式，能解决大部分权限获取不到的问题
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle("需要悬浮窗权限");
                builder.setMessage("悬浮窗功能需要“显示在其他应用上层”权限，请在设置中开启。");
                builder.setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, 101);
                    }
                });
                builder.setNegativeButton("取消", null);
                builder.show();
                return;
            }
        }
        
        // 1. 检查悬浮窗权限 (兼容旧逻辑)
        net.micode.notes.floating.PermissionManager permissionManager = 
                net.micode.notes.floating.PermissionManager.getInstance(this);
        
        if (!permissionManager.hasPermission(
                net.micode.notes.floating.PermissionManager.FloatingPermission.SYSTEM_ALERT_WINDOW)) {
            // 2. 请求权限
            permissionManager.requestPermission(this,
                    net.micode.notes.floating.PermissionManager.FloatingPermission.SYSTEM_ALERT_WINDOW,
                    new net.micode.notes.floating.PermissionManager.PermissionCallback() {
                        @Override
                        public void onPermissionGranted(
                                net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                            // 权限授予，启动悬浮窗服务
                            startFloatingWindowService();
                        }
                        
                        @Override
                        public void onPermissionDenied(
                                net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                            // 权限拒绝，显示提示
                            showPermissionDeniedDialog();
                        }
                        
                        @Override
                        public void onPermissionPermanentlyDenied(
                                net.micode.notes.floating.PermissionManager.FloatingPermission permission) {
                            // 权限永久拒绝，引导到设置
                            permissionManager.navigateToSettings(
                                    NotesListActivity.this, permission);
                        }
                    });
        } else {
            // 3. 已有权限，直接启动服务
            startFloatingWindowService();
        }
    }
    
    /**
     * 启动悬浮窗服务
     */
    private void startFloatingWindowService() {
        Intent intent = new Intent(this, net.micode.notes.floating.FloatingWindowService.class);
        intent.putExtra("command", 
                net.micode.notes.floating.FloatingWindowService.ServiceCommands.CMD_SHOW_FLOATING_WINDOW);
        
        // 使用普通服务启动方式，因为悬浮窗服务不需要前台服务
        startService(intent);
    }
    
    /**
     * 显示权限拒绝对话框
     */
    private void showPermissionDeniedDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.app_name));
        builder.setMessage("需要悬浮窗权限才能使用此功能");
        builder.setPositiveButton("去设置", new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                // 导航到设置页面
                net.micode.notes.floating.PermissionManager permissionManager = 
                        net.micode.notes.floating.PermissionManager.getInstance(NotesListActivity.this);
                permissionManager.navigateToSettings(
                        NotesListActivity.this,
                        net.micode.notes.floating.PermissionManager.FloatingPermission.SYSTEM_ALERT_WINDOW);
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }
    
    /**
     * 便签数据变化广播接收器
     */
    private class NoteUpdateReceiver extends android.content.BroadcastReceiver {
        @Override
        public void onReceive(android.content.Context context, android.content.Intent intent) {
            String action = intent.getAction();
            if ("net.micode.notes.action.NOTE_UPDATED".equals(action)) {
                // 便签数据更新，重新查询列表
                startAsyncNotesListQuery();
                Log.i(TAG, "收到便签更新广播，重新查询列表");
            }
        }
    }
    
    private NoteUpdateReceiver noteUpdateReceiver;
    
    /**
     * 注册广播接收器
     */
    private void registerNoteUpdateReceiver() {
        noteUpdateReceiver = new NoteUpdateReceiver();
        android.content.IntentFilter filter = new android.content.IntentFilter();
        filter.addAction("net.micode.notes.action.NOTE_UPDATED");
        
        // Android 13+ 需要指定 RECEIVER_EXPORTED 或 RECEIVER_NOT_EXPORTED 标志
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(noteUpdateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(noteUpdateReceiver, filter);
        }
    }
    
    /**
     * 取消注册广播接收器
     */
    private void unregisterNoteUpdateReceiver() {
        if (noteUpdateReceiver != null) {
            unregisterReceiver(noteUpdateReceiver);
            noteUpdateReceiver = null;
        }
    }

    /**
     * 将笔记导出为文本文件
     */
    private void exportNoteToText() {
        // 获取备份工具实例
        final BackupUtils backup = BackupUtils.getInstance(NotesListActivity.this);
        // 异步执行导出操作
        new AsyncTask<Void, Void, Integer>() {

            @Override
            protected Integer doInBackground(Void... unused) {
                // 后台执行导出逻辑
                return backup.exportToText();
            }

            @Override
            protected void onPostExecute(Integer result) {
                // 导出完成后根据结果显示对应对话框
                if (result == BackupUtils.STATE_SD_CARD_UNMOUONTED) {
                    // SD卡未挂载
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.failed_sdcard_export));
                    builder.setMessage(NotesListActivity.this
                            .getString(R.string.error_sdcard_unmounted));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                } else if (result == BackupUtils.STATE_SUCCESS) {
                    // 导出成功
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.success_sdcard_export));
                    builder.setMessage(NotesListActivity.this.getString(
                            R.string.format_exported_file_location, backup
                                    .getExportedTextFileName(), backup.getExportedTextFileDir()));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                } else if (result == BackupUtils.STATE_SYSTEM_ERROR) {
                    // 系统错误导致导出失败
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.failed_sdcard_export));
                    builder.setMessage(NotesListActivity.this
                            .getString(R.string.error_sdcard_export));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                }
            }

        }.execute();
    }

    /**
     * 判断是否处于同步模式（已设置同步账户）
     * @return true-同步模式，false-非同步模式
     */
    private boolean isSyncMode() {
        return NotesPreferenceActivity.getSyncAccountName(this).trim().length() > 0;
    }

    /**
     * 启动设置页面
     */
    private void startPreferenceActivity() {
        // 确定启动上下文（父Activity或当前Activity）
        Activity from = getParent() != null ? getParent() : this;
        Intent intent = new Intent(from, NotesPreferenceActivity.class);
        // 启动设置页面
        from.startActivityIfNeeded(intent, -1);
    }

    /**
     * 列表项点击事件监听器
     */
    private class OnListItemClickListener implements OnItemClickListener {

        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            if (view instanceof NotesListItem) {
                // 获取点击的列表项数据
                NoteItemData item = ((NotesListItem) view).getItemData();
                // 如果处于选择模式
                if (mNotesListAdapter.isInChoiceMode()) {
                    // 处理笔记和文件夹类型的项
                    if (item.getType() == Notes.TYPE_NOTE || item.getType() == Notes.TYPE_FOLDER) {
                        // 计算实际位置（减去头部视图数量）
                        position = position - mNotesListView.getHeaderViewsCount();
                        // 通知动作模式回调更新选择状态
                        mModeCallBack.onItemCheckedStateChanged(null, position, id,
                                !mNotesListAdapter.isSelectedItem(position));
                    }
                    return;
                }

                // 根据当前界面状态处理点击
                switch (mState) {
                    case NOTE_LIST:
                        // 根目录下：点击文件夹则打开文件夹，点击笔记则打开笔记
                        if (item.getType() == Notes.TYPE_FOLDER
                                || item.getType() == Notes.TYPE_SYSTEM) {
                            openFolder(item);
                        } else if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in NOTE_LIST");
                        }
                        break;
                    case SUB_FOLDER:
                        // 子文件夹下：点击文件夹则打开文件夹，点击笔记则打开笔记
                        if (item.getType() == Notes.TYPE_FOLDER
                                || item.getType() == Notes.TYPE_SYSTEM) {
                            openFolder(item);
                        } else if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in SUB_FOLDER");
                        }
                        break;
                    case CALL_RECORD_FOLDER:
                        // 通话记录文件夹下：点击笔记则打开笔记
                        if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in CALL_RECORD_FOLDER");
                        }
                        break;
                    default:
                        break;
                }
            }
        }

    }

    /**
     * 异步查询目标文件夹列表（用于移动笔记等操作）
     */
    private void startQueryDestinationFolders() {
        // 构建查询条件：文件夹类型、非回收站、非当前文件夹
        String selection = NoteColumns.TYPE + "=? AND " + NoteColumns.PARENT_ID + "<>? AND " + NoteColumns.ID + "<>?";
        // 如果当前处于子文件夹，添加根目录作为可选目标
        selection = (mState == ListEditState.NOTE_LIST) ? selection:
                "(" + selection + ") OR (" + NoteColumns.ID + "=" + Notes.ID_ROOT_FOLDER + ")";

        // 执行异步查询
        mBackgroundQueryHandler.startQuery(FOLDER_LIST_QUERY_TOKEN,
                null,
                Notes.CONTENT_NOTE_URI,
                FoldersListAdapter.PROJECTION,
                selection,
                new String[] {
                        String.valueOf(Notes.TYPE_FOLDER),
                        String.valueOf(Notes.ID_TRASH_FOLER),
                        String.valueOf(mCurrentFolderId)
                },
                NoteColumns.MODIFIED_DATE + " DESC");
    }

    /**
     * 列表项长按事件处理
     */
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        if (view instanceof NotesListItem) {
            // 获取长按的列表项数据
            mFocusNoteDataItem = ((NotesListItem) view).getItemData();
            // 如果是笔记，进入多选模式
            if (mFocusNoteDataItem.getType() == Notes.TYPE_NOTE || mFocusNoteDataItem.getType() == Notes.TYPE_FOLDER) {
                enterSelectionMode();
                // 计算实际位置（减去头部视图数量）
                int actualPosition = position - mNotesListView.getHeaderViewsCount();
                // 选中当前项
                mModeCallBack.onItemCheckedStateChanged(null, actualPosition, id, true);
                return true;
            }
        }
        return false;
    }
    
    /**
     * 显示便签操作选项菜单
     * @param itemData 便签数据
     */
    private void showNoteOptionsDialog(final NoteItemData itemData) {
        // 根据当前文件夹决定选项文本
        boolean isInTrash = (mCurrentFolderId == Notes.ID_TRASH_FOLER);
        String secondOptionText = isInTrash ? getString(R.string.menu_restore) : getString(R.string.menu_move);
        String deleteOptionText = getString(R.string.menu_delete); // 删除/永久删除
        
        // 构建选项列表
        String[] options = new String[] {
                getString(R.string.modify_note_title),  // 修改标题
                secondOptionText,                       // 移动到文件夹/恢复
                deleteOptionText                        // 删除/永久删除
        };
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.note_options));
        builder.setItems(options, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                switch (which) {
                    case 0: // 修改标题
                        showModifyTitleDialog(itemData);
                        break;
                    case 1: // 移动到文件夹/恢复
                        if (isInTrash) {
                            restoreSingleNoteFromTrash(itemData);
                        } else {
                            moveSingleNote(itemData);
                        }
                        break;
                    case 2: // 删除/永久删除
                        deleteSingleNote(itemData);
                        break;
                }
            }
        });
        builder.show();
    }
    
    /**
     * 移动单个便签到其他文件夹
     * @param itemData 便签数据
     */
    private void moveSingleNote(final NoteItemData itemData) {
        // 设置单个便签移动标志
        mIsSingleNoteMove = true;
        mSingleNoteItemData = itemData;
        
        // 保存当前选中的便签ID，用于移动操作
        HashSet<Long> selectedIds = new HashSet<Long>();
        selectedIds.add(itemData.getId());
        
        // 创建一个临时的适配器来模拟选中状态，以便复用现有的移动逻辑
        mNotesListAdapter.getSelectedItemIds().clear();
        mNotesListAdapter.getSelectedItemIds().addAll(selectedIds);
        
        // 启动文件夹选择查询
        startQueryDestinationFolders();
    }
    
    /**
     * 从回收站恢复单个便签
     * @param itemData 便签数据
     */
    private void restoreSingleNoteFromTrash(final NoteItemData itemData) {
        // 查询便签的原始文件夹ID
        Cursor cursor = getContentResolver().query(
                ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, itemData.getId()),
                new String[]{NoteColumns.ORIGIN_PARENT_ID},
                null, null, null);
        
        if (cursor != null && cursor.moveToFirst()) {
            long originParentId = cursor.getLong(0);
            cursor.close();
            
            // 检查ORIGIN_PARENT_ID是否有效
            if (originParentId <= 0) {
                // 如果ORIGIN_PARENT_ID无效，恢复到根文件夹
                originParentId = Notes.ID_ROOT_FOLDER;
                Log.w(TAG, "恢复便签时发现无效的ORIGIN_PARENT_ID，将恢复到根文件夹: " + itemData.getId());
            }
            
            // 调用moveNoteToFoler方法恢复便签，该方法会自动处理ORIGIN_PARENT_ID
            DataUtils.moveNoteToFoler(getContentResolver(), itemData.getId(), Notes.ID_TRASH_FOLER, originParentId);
            
            // 显示恢复成功提示
            Toast.makeText(
                    this,
                    getString(R.string.format_move_notes_to_folder, 1, getString(R.string.menu_move_parent_folder)),
                    Toast.LENGTH_SHORT).show();
            
            // 重新查询数据，更新列表
            startAsyncNotesListQuery();
        } else if (cursor != null) {
            cursor.close();
            Log.e(TAG, "恢复便签时查询ORIGIN_PARENT_ID失败: " + itemData.getId());
        }
    }
    
    /**
     * 删除单个便签
     * @param itemData 便签数据
     */
    private void deleteSingleNote(final NoteItemData itemData) {
        // 显示删除确认对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.alert_title_delete));
        builder.setIcon(android.R.drawable.ic_dialog_alert);
        
        // 根据当前文件夹决定删除提示信息
        String message;
        if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
            message = getString(R.string.alert_message_delete_note_permanently); // 永久删除确认
        } else {
            message = getString(R.string.alert_message_delete_note); // 移动到回收站确认
        }
        
        builder.setMessage(message);
        builder.setPositiveButton(android.R.string.ok,
                new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        // 执行单个便签删除
                        HashSet<Long> selectedIds = new HashSet<Long>();
                        selectedIds.add(itemData.getId());
                        
                        if (mCurrentFolderId == Notes.ID_TRASH_FOLER) {
                            // 在回收站中：执行永久删除
                            DataUtils.batchDeleteNotesPermanently(getContentResolver(), selectedIds);
                        } else {
                            // 不在回收站中：移动到回收站
                            DataUtils.batchDeleteNotes(getContentResolver(), selectedIds);
                        }
                        
                        // 重新查询数据，更新列表
                        startAsyncNotesListQuery();
                    }
                });
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.show();
    }
    
    /**
     * 显示修改便签标题对话框
     * @param itemData 便签数据
     */
    private void showModifyTitleDialog(final NoteItemData itemData) {
        // 加载标题修改对话框布局
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_modify_title, null);
        final EditText titleEditText = dialogView.findViewById(R.id.et_title);
        final ImageView colorPicker = dialogView.findViewById(R.id.iv_color_picker);
        
        // 设置初始标题
        titleEditText.setText(itemData.getTitle());
        
        // 设置当前标题颜色
        colorPicker.setImageResource(ResourceParser.getNoteTitleColorRes(itemData.getTitleColorId()));
        
        // 保存当前选中的标题颜色ID
        final int[] selectedTitleColorId = new int[]{itemData.getTitleColorId()};
        
        // 颜色选择点击事件
        colorPicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 显示颜色选择对话框
                final String[] colorNames = getResources().getStringArray(R.array.note_title_color_names);
                final int[] colorIds = getResources().getIntArray(R.array.note_title_color_ids);
                
                AlertDialog.Builder colorDialogBuilder = new AlertDialog.Builder(NotesListActivity.this);
                colorDialogBuilder.setTitle(R.string.select_title_color);
                colorDialogBuilder.setItems(colorNames, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // 更新颜色选择器图标
                        colorPicker.setImageResource(ResourceParser.getNoteTitleColorRes(colorIds[which]));
                        // 保存选中的颜色ID
                        selectedTitleColorId[0] = colorIds[which];
                    }
                });
                colorDialogBuilder.show();
            }
        });
        
        // 创建并显示标题修改对话框
        AlertDialog.Builder dialogBuilder = new AlertDialog.Builder(this);
        dialogBuilder.setTitle(R.string.modify_note_title);
        dialogBuilder.setView(dialogView);
        dialogBuilder.setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // 保存修改后的标题
                String newTitle = titleEditText.getText().toString().trim();
                
                // 更新便签标题和颜色
                updateNoteTitle(itemData.getId(), newTitle, selectedTitleColorId[0]);
            }
        });
        dialogBuilder.setNegativeButton(R.string.cancel, null);
        dialogBuilder.show();
    }
    
    /**
     * 更新便签标题和颜色
     * @param noteId 便签ID
     * @param title 新标题
     * @param titleColorId 新标题颜色ID
     */
    private void updateNoteTitle(long noteId, String title, int titleColorId) {
        ContentValues values = new ContentValues();
        values.put(NoteColumns.TITLE, title);
        values.put(NoteColumns.TITLE_COLOR_ID, titleColorId);
        
        // 更新数据库
        getContentResolver().update(
                Notes.CONTENT_NOTE_URI,
                values,
                NoteColumns.ID + " = ?",
                new String[]{String.valueOf(noteId)});
        
        // 重新查询数据，更新列表
        // 直接调用现有的startAsyncNotesListQuery方法，使用正确的查询参数
        startAsyncNotesListQuery();
    }

    private void showTemplateSelectionDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_template_selection);
        
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            // Bottom sheet style
            dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
        }

        android.widget.LinearLayout container = (android.widget.LinearLayout) dialog.findViewById(R.id.ll_template_container);
        java.util.List<TemplateManager.TemplateItem> templates = TemplateManager.getTemplates();
        
        // Create rows (2 rows: 3 items, 3 items)
        int margin = (int) (8 * getResources().getDisplayMetrics().density);
        
        android.widget.LinearLayout row1 = new android.widget.LinearLayout(this);
        row1.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row1.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        row1.setWeightSum(3);
        
        android.widget.LinearLayout row2 = new android.widget.LinearLayout(this);
        row2.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row2.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        row2.setWeightSum(3);
        
        for (int i = 0; i < templates.size(); i++) {
            final TemplateManager.TemplateItem item = templates.get(i);
            android.widget.LinearLayout parentRow = (i < 3) ? row1 : row2;
            View card = LayoutInflater.from(this).inflate(R.layout.item_template_card, parentRow, false);
            
            ImageView icon = (ImageView) card.findViewById(R.id.iv_template_icon);
            TextView title = (TextView) card.findViewById(R.id.tv_template_title);
            TextView desc = (TextView) card.findViewById(R.id.tv_template_desc);
            
            icon.setImageResource(item.iconResId);
            title.setText(item.title);
            desc.setText(item.description);
            
            android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1);
            params.setMargins(margin, margin, margin, margin);
            card.setLayoutParams(params);
            
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    createNoteWithTemplate(item);
                }
            });
            
            parentRow.addView(card);
        }
        
        container.addView(row1);
        container.addView(row2);
        
        dialog.show();
    }

    private void createNoteWithTemplate(TemplateManager.TemplateItem item) {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        
        long targetFolderId = mCurrentFolderId;
        
        // Check if template has a specific target folder
        if (item.targetFolderName != null) {
            targetFolderId = getOrCreateFolder(item.targetFolderName, item.targetFolderColor);
        }
        
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, targetFolderId);
        
        if (!TextUtils.isEmpty(item.content)) {
            String content = item.content;
            String title = "";
            SimpleDateFormat sdf;
            String dateStr;
            
            // Process content and title based on template type
            switch (item.id) {
                case TemplateManager.TEMPLATE_DIARY:
                    // Diary: Inject Date and WeekDay
                    sdf = new SimpleDateFormat("yyyy年MM月dd日 EEEE");
                    dateStr = sdf.format(new Date());
                    content = String.format(content, dateStr);
                    
                    sdf = new SimpleDateFormat("yyyy.MM.dd");
                    title = "[日记] " + sdf.format(new Date());
                    break;
                    
                case TemplateManager.TEMPLATE_MONTHLY:
                    // Monthly: Inject Month
                    sdf = new SimpleDateFormat("yyyy年MM月");
                    dateStr = sdf.format(new Date());
                    content = String.format(content, dateStr);
                    
                    title = "[月计划] " + dateStr;
                    break;
                    
                case TemplateManager.TEMPLATE_MEETING:
                    // Meeting: Inject Date
                    sdf = new SimpleDateFormat("yyyy-MM-dd");
                    dateStr = sdf.format(new Date());
                    content = String.format(content, dateStr);
                    title = "[会议记录]";
                    break;
                    
                default:
                    title = "[" + item.title + "]";
                    break;
            }
            
            // Apply styling (Bold headers marked with §)
            android.text.SpannableStringBuilder ssb = new android.text.SpannableStringBuilder(content);
            String text = ssb.toString();
            int index = text.indexOf("§");
            while (index >= 0) {
                int lineEnd = text.indexOf("\n", index);
                if (lineEnd == -1) {
                    lineEnd = text.length();
                }
                
                // Remove §
                ssb.delete(index, index + 1);
                // Adjust lineEnd because of deletion
                lineEnd--; 
                
                // Apply Bold Span
                ssb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 
                           index, lineEnd, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                
                // Update text to search for next occurrence
                text = ssb.toString();
                index = text.indexOf("§", lineEnd);
            }
            
            intent.putExtra(Intent.EXTRA_TEXT, ssb);
            intent.putExtra(Intent.EXTRA_TITLE, title);
        }
        
        this.startActivityForResult(intent, REQUEST_CODE_NEW_NODE);
    }
    
    /**
     * Get or create a folder with specific name and color
     */
    private long getOrCreateFolder(String name, int colorId) {
        // 1. Check if folder exists
        String selection = NoteColumns.TYPE + "=? AND " + NoteColumns.SNIPPET + "=? AND " + NoteColumns.PARENT_ID + "=?";
        String[] selectionArgs = new String[] {
            String.valueOf(Notes.TYPE_FOLDER),
            name,
            String.valueOf(Notes.ID_ROOT_FOLDER)
        };
        
        Cursor cursor = getContentResolver().query(
            Notes.CONTENT_NOTE_URI,
            new String[] { NoteColumns.ID },
            selection,
            selectionArgs,
            null
        );
        
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    return cursor.getLong(0);
                }
            } finally {
                cursor.close();
            }
        }
        
        // 2. Create new folder if not exists
        ContentValues values = new ContentValues();
        values.put(NoteColumns.SNIPPET, name);
        values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
        values.put(NoteColumns.PARENT_ID, Notes.ID_ROOT_FOLDER);
        values.put(NoteColumns.BG_COLOR_ID, colorId);
        
        Uri uri = getContentResolver().insert(Notes.CONTENT_NOTE_URI, values);
        if (uri != null) {
            return ContentUris.parseId(uri);
        }
        
        return Notes.ID_ROOT_FOLDER; // Fallback
    }

    private void updateBottomBar(int position) {
        if (position == 0) {
            // AI Page Active
            mTabAi.setTextColor(getResources().getColor(R.color.bottom_bar_text_active));
            mTabNotes.setTextColor(getResources().getColor(R.color.bottom_bar_text_inactive));
        } else {
            // Notes Page Active
            mTabAi.setTextColor(getResources().getColor(R.color.bottom_bar_text_inactive));
            mTabNotes.setTextColor(getResources().getColor(R.color.bottom_bar_text_active));
        }
    }

    class MainPagerAdapter extends androidx.viewpager.widget.PagerAdapter {
        @Override
        public int getCount() {
            return 2;
        }

        @Override
        public boolean isViewFromObject(View view, Object object) {
            return view == object;
        }

        @Override
        public Object instantiateItem(ViewGroup container, int position) {
            View view = (position == 0) ? mAiPageView : mNoteListPageView;
            // Check if already added
            if (view.getParent() != null) {
                ((ViewGroup) view.getParent()).removeView(view);
            }
            container.addView(view);
            return view;
        }

        @Override
        public void destroyItem(ViewGroup container, int position, Object object) {
            container.removeView((View) object);
        }
    }
}
