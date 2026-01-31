package net.micode.notes.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import net.micode.notes.R;

public class ReminderActionDialog extends Dialog {

    private long mReminderTime;
    private OnReminderActionListener mListener;

    public interface OnReminderActionListener {
        void onRemoveReminder();
        void onResetReminder();
    }

    public ReminderActionDialog(Context context, long reminderTime, OnReminderActionListener listener) {
        super(context);
        mReminderTime = reminderTime;
        mListener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_reminder_actions);

        if (getWindow() != null) {
            getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            getWindow().setGravity(Gravity.BOTTOM);
            // Add transparent background to allow rounded corners to show
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTime = findViewById(R.id.tv_reminder_time);
        
        // Format time similar to "Today 08:10"
        String timeStr = DateUtils.formatDateTime(getContext(), mReminderTime, 
                DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_RELATIVE);
        
        long now = System.currentTimeMillis();
        if (mReminderTime < now) {
            timeStr += " (Expired)"; // Or Chinese "已过期"
        }
        tvTime.setText(timeStr);

        Button btnRemove = findViewById(R.id.btn_remove_reminder);
        Button btnReset = findViewById(R.id.btn_reset_reminder);
        Button btnCancel = findViewById(R.id.btn_cancel);

        btnRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onRemoveReminder();
                }
                dismiss();
            }
        });

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    mListener.onResetReminder();
                }
                dismiss();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });
    }
}
