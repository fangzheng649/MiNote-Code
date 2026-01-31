package net.micode.notes.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import net.micode.notes.R;

/**
 * 搜索栏自定义组件，实现搜索输入、清除、关闭等功能
 * 遵循抽象、高内聚、低耦合原则，通过接口与外部通信
 */
public class SearchBar extends LinearLayout {
    private EditText mSearchEditText;
    private ImageButton mClearButton;
    private ImageButton mNextButton;
    private ImageButton mCloseButton;
    
    private OnSearchListener mOnSearchListener;
    private long mLastSearchTime = 0;
    private static final long DEBOUNCE_DELAY = 300; // 防抖延迟：300ms
    
    /**
     * 搜索栏事件监听器接口
     */
    public interface OnSearchListener {
        /**
         * 搜索关键词变化时调用
         * @param query 搜索关键词
         */
        void onSearch(String query);
        
        /**
         * 清除搜索内容时调用
         */
        void onClear();
        
        /**
         * 跳转到下一处匹配结果时调用
         */
        default void onNext() {
            // 默认实现：什么都不做
        }
        
        /**
         * 关闭搜索栏时调用
         */
        void onClose();
    }
    
    public SearchBar(Context context) {
        this(context, null);
    }
    
    public SearchBar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }
    
    public SearchBar(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initViews();
        setupListeners();
    }
    
    /**
     * 初始化视图组件
     */
    private void initViews() {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View view = inflater.inflate(R.layout.search_bar, this, true);
        
        mSearchEditText = view.findViewById(R.id.search_edit_text);
        mClearButton = view.findViewById(R.id.search_clear_button);
        mNextButton = view.findViewById(R.id.search_next_button);
        mCloseButton = view.findViewById(R.id.search_close_button);
        
        // 初始状态：隐藏清除按钮和下一处按钮
        mClearButton.setVisibility(View.GONE);
        mNextButton.setVisibility(View.GONE);
    }
    
    /**
     * 设置事件监听器
     */
    private void setupListeners() {
        // 文本变化监听器
        mSearchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // 文本变化前不处理
            }
            
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // 根据文本是否为空显示/隐藏清除按钮
                mClearButton.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                // 根据文本是否为空显示/隐藏下一处按钮
                mNextButton.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
            }
            
            @Override
            public void afterTextChanged(Editable s) {
                // 防抖搜索
                debounceSearch(s.toString());
            }
        });
        
        // 清除按钮点击事件
        mClearButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                clearSearch();
            }
        });
        
        // 下一处按钮点击事件
        mNextButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mOnSearchListener != null) {
                    mOnSearchListener.onNext();
                }
            }
        });
        
        // 关闭按钮点击事件
        mCloseButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mOnSearchListener != null) {
                    mOnSearchListener.onClose();
                }
            }
        });
    }
    
    /**
     * 防抖搜索，避免频繁触发搜索
     * @param query 搜索关键词
     */
    private void debounceSearch(final String query) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - mLastSearchTime > DEBOUNCE_DELAY) {
            mLastSearchTime = currentTime;
            if (mOnSearchListener != null) {
                mOnSearchListener.onSearch(query);
            }
        }
    }
    
    /**
     * 设置搜索监听器
     * @param listener 监听器实例
     */
    public void setOnSearchListener(OnSearchListener listener) {
        mOnSearchListener = listener;
    }
    
    /**
     * 设置搜索关键词
     * @param query 搜索关键词
     */
    public void setQuery(String query) {
        mSearchEditText.setText(query);
        if (query != null && !query.isEmpty()) {
            mSearchEditText.setSelection(query.length());
            mClearButton.setVisibility(View.VISIBLE);
        } else {
            mClearButton.setVisibility(View.GONE);
        }
    }
    
    /**
     * 获取当前搜索关键词
     * @return 搜索关键词
     */
    public String getQuery() {
        return mSearchEditText.getText().toString();
    }
    
    /**
     * 清除搜索内容
     */
    public void clear() {
        clearSearch();
    }
    
    /**
     * 清除搜索内容的内部实现
     */
    private void clearSearch() {
        mSearchEditText.setText("");
        mClearButton.setVisibility(View.GONE);
        if (mOnSearchListener != null) {
            mOnSearchListener.onClear();
        }
    }
    
    /**
     * 隐藏搜索栏
     */
    public void hide() {
        setVisibility(View.GONE);
    }
    
    /**
     * 显示搜索栏
     */
    public void show() {
        setVisibility(View.VISIBLE);
        mSearchEditText.requestFocus();
    }
    
    /**
     * 聚焦搜索输入框
     */
    public void focus() {
        mSearchEditText.requestFocus();
    }
}