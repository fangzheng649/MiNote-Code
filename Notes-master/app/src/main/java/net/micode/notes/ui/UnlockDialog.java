package net.micode.notes.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.Window;
import android.util.DisplayMetrics;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import net.micode.notes.R;

public class UnlockDialog extends Dialog implements View.OnClickListener {
    public interface OnUnlockListener {
        void onUnlock(String password);
    }

    private EditText etPassword;
    private ImageView ivVisibility;
    private TextView tvHint;
    private Button btnConfirm;
    private Button btnCancel;
    private boolean visible = false;
    private final String hintText;
    private final OnUnlockListener listener;

    public UnlockDialog(Context context, String hint, OnUnlockListener l) {
        super(context);
        hintText = hint == null ? "" : hint;
        listener = l;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_unlock_password);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            getWindow().setGravity(android.view.Gravity.BOTTOM);
        }
        etPassword = findViewById(R.id.et_unlock_password);
        ivVisibility = findViewById(R.id.iv_unlock_visibility);
        tvHint = findViewById(R.id.tv_unlock_hint);
        btnConfirm = findViewById(R.id.btn_unlock_confirm);
        btnCancel = findViewById(R.id.btn_unlock_cancel);

        tvHint.setText(hintText);
        ivVisibility.setOnClickListener(this);
        btnConfirm.setOnClickListener(this);
        btnCancel.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.iv_unlock_visibility) {
            toggleVisibility();
        } else if (id == R.id.btn_unlock_confirm) {
            if (listener != null) {
                listener.onUnlock(etPassword.getText().toString());
            }
            dismiss();
        } else if (id == R.id.btn_unlock_cancel) {
            dismiss();
        }
    }

    private void toggleVisibility() {
        visible = !visible;
        if (visible) {
            etPassword.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            ivVisibility.setImageResource(R.drawable.ic_visibility);
        } else {
            etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            ivVisibility.setImageResource(R.drawable.ic_visibility_off);
        }
        etPassword.setSelection(etPassword.getText().length());
    }
}
