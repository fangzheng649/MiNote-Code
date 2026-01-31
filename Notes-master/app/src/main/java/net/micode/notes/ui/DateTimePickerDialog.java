package net.micode.notes.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.DatePicker;
import android.widget.TextView;
import android.widget.TimePicker;

import net.micode.notes.R;

import java.util.Calendar;

public class DateTimePickerDialog extends Dialog {

    private DatePicker mDatePicker;
    private TimePicker mTimePicker;
    private OnDateTimeSetListener mListener;
    private Calendar mDate = Calendar.getInstance();

    public interface OnDateTimeSetListener {
        void onDateTimeSet(long date);
    }

    public DateTimePickerDialog(Context context, OnDateTimeSetListener listener) {
        super(context);
        mListener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_datetime_picker);

        // Make it a bottom sheet
        if (getWindow() != null) {
            getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            getWindow().setGravity(Gravity.BOTTOM);
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        mDatePicker = findViewById(R.id.date_picker);
        mTimePicker = findViewById(R.id.time_picker);
        TextView btnCancel = findViewById(R.id.btn_cancel);
        TextView btnDone = findViewById(R.id.btn_done);

        mTimePicker.setIs24HourView(true);

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });

        btnDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null) {
                    Calendar calendar = Calendar.getInstance();
                    calendar.set(Calendar.YEAR, mDatePicker.getYear());
                    calendar.set(Calendar.MONTH, mDatePicker.getMonth());
                    calendar.set(Calendar.DAY_OF_MONTH, mDatePicker.getDayOfMonth());
                    calendar.set(Calendar.HOUR_OF_DAY, mTimePicker.getCurrentHour());
                    calendar.set(Calendar.MINUTE, mTimePicker.getCurrentMinute());
                    calendar.set(Calendar.SECOND, 0);
                    
                    mListener.onDateTimeSet(calendar.getTimeInMillis());
                }
                dismiss();
            }
        });
    }

    public void setDate(long date) {
        if (date > 0) {
            mDate.setTimeInMillis(date);
        }
    }
    
    @Override
    public void show() {
        super.show();
        if (mDatePicker != null && mTimePicker != null) {
            mDatePicker.init(mDate.get(Calendar.YEAR), mDate.get(Calendar.MONTH), mDate.get(Calendar.DAY_OF_MONTH), null);
            mTimePicker.setCurrentHour(mDate.get(Calendar.HOUR_OF_DAY));
            mTimePicker.setCurrentMinute(mDate.get(Calendar.MINUTE));
        }
    }
}
