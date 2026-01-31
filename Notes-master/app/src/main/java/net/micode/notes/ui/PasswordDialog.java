package net.micode.notes.ui;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import net.micode.notes.R;

/**
 * A dialog for setting up a password for a note.
 * Encapsulates the UI logic for password input, visibility toggle, and validation.
 */
public class PasswordDialog extends Dialog implements View.OnClickListener {

    private EditText mEtPassword;
    private EditText mEtPasswordConfirm;
    private EditText mEtPasswordHint;
    private ImageView mIvPasswordVisibility;
    private ImageView mIvPasswordConfirmVisibility;
    private Button mBtnConfirm;
    private Button mBtnCancel;

    private boolean mIsPasswordVisible = false;
    private boolean mIsConfirmVisible = false;

    private OnPasswordSetListener mListener;

    public interface OnPasswordSetListener {
        void onPasswordSet(String password, String hint);
    }

    public PasswordDialog(Context context, OnPasswordSetListener listener) {
        super(context);
        mListener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_set_password);

        if (getWindow() != null) {
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            getWindow().setGravity(android.view.Gravity.BOTTOM);
        }

        initViews();
        initEvents();
    }

    private void initViews() {
        mEtPassword = findViewById(R.id.et_password);
        mEtPasswordConfirm = findViewById(R.id.et_password_confirm);
        mEtPasswordHint = findViewById(R.id.et_password_hint);
        mIvPasswordVisibility = findViewById(R.id.iv_password_visibility);
        mIvPasswordConfirmVisibility = findViewById(R.id.iv_password_confirm_visibility);
        mBtnConfirm = findViewById(R.id.btn_confirm);
        mBtnCancel = findViewById(R.id.btn_cancel);
    }

    private void initEvents() {
        mIvPasswordVisibility.setOnClickListener(this);
        mIvPasswordConfirmVisibility.setOnClickListener(this);
        mBtnConfirm.setOnClickListener(this);
        mBtnCancel.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.iv_password_visibility) {
            togglePasswordVisibility(mEtPassword, mIvPasswordVisibility, !mIsPasswordVisible);
            mIsPasswordVisible = !mIsPasswordVisible;
        } else if (id == R.id.iv_password_confirm_visibility) {
            togglePasswordVisibility(mEtPasswordConfirm, mIvPasswordConfirmVisibility, !mIsConfirmVisible);
            mIsConfirmVisible = !mIsConfirmVisible;
        } else if (id == R.id.btn_confirm) {
            validateAndConfirm();
        } else if (id == R.id.btn_cancel) {
            dismiss();
        }
    }

    private void togglePasswordVisibility(EditText editText, ImageView icon, boolean isVisible) {
        if (isVisible) {
            editText.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            icon.setImageResource(R.drawable.ic_visibility);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            icon.setImageResource(R.drawable.ic_visibility_off);
        }
        // Move cursor to end
        editText.setSelection(editText.getText().length());
    }

    private void validateAndConfirm() {
        String password = mEtPassword.getText().toString();
        String confirm = mEtPasswordConfirm.getText().toString();
        String hint = mEtPasswordHint.getText().toString();

        if (TextUtils.isEmpty(password)) {
            Toast.makeText(getContext(), R.string.error_password_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirm)) {
            Toast.makeText(getContext(), R.string.error_password_mismatch, Toast.LENGTH_SHORT).show();
            return;
        }

        if (mListener != null) {
            mListener.onPasswordSet(password, hint);
        }
        dismiss();
    }
}
