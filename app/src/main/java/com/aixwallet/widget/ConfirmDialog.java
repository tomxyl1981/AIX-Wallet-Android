package com.aixwallet.widget;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.aixwallet.R;

public class ConfirmDialog extends Dialog {

    private TextView tvTitle;
    private TextView tvMessage;
    private Button btnCancel;
    private Button btnConfirm;
    private LinearLayout dialogContent;

    private OnConfirmListener confirmListener;
    private OnCancelListener cancelListener;

    private String pendingTitle;
    private String pendingMessage;
    private String pendingConfirmText;
    private String pendingCancelText;

    public interface OnConfirmListener {
        void onConfirm();
    }

    public interface OnCancelListener {
        void onCancel();
    }

    public ConfirmDialog(@NonNull Context context) {
        super(context, R.style.ConfirmDialogStyle);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_confirm);

        initViews();
        setupListeners();
    }

    private void initViews() {
        dialogContent = findViewById(R.id.dialog_content);
        tvTitle = findViewById(R.id.dialog_title);
        tvMessage = findViewById(R.id.dialog_message);
        btnCancel = findViewById(R.id.dialog_cancel);
        btnConfirm = findViewById(R.id.dialog_confirm);

        if (pendingTitle != null) {
            tvTitle.setText(pendingTitle);
            tvTitle.setVisibility(View.VISIBLE);
        } else {
            tvTitle.setVisibility(View.GONE);
        }

        if (pendingMessage != null) {
            tvMessage.setText(pendingMessage);
            tvMessage.setVisibility(View.VISIBLE);
        } else {
            tvMessage.setVisibility(View.GONE);
        }

        if (pendingConfirmText != null) {
            btnConfirm.setText(pendingConfirmText);
        }
        if (pendingCancelText != null) {
            btnCancel.setText(pendingCancelText);
        }

        btnCancel.setTextColor(0xFFFFFFFF);
        btnCancel.setBackgroundColor(0xFF4CAF50);

        btnConfirm.setTextColor(0xFFFFFFFF);
        btnConfirm.setBackgroundColor(0xFFF44336);
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> {
            dismiss();
            if (cancelListener != null) {
                cancelListener.onCancel();
            }
        });

        btnConfirm.setOnClickListener(v -> {
            dismiss();
            if (confirmListener != null) {
                confirmListener.onConfirm();
            }
        });
    }

    public ConfirmDialog setTitle(String title) {
        if (tvTitle != null) {
            tvTitle.setText(title);
            tvTitle.setVisibility(View.VISIBLE);
        } else {
            pendingTitle = title;
        }
        return this;
    }

    public ConfirmDialog setMessage(String message) {
        if (tvMessage != null) {
            tvMessage.setText(message);
            tvMessage.setVisibility(View.VISIBLE);
        } else {
            pendingMessage = message;
        }
        return this;
    }

    public ConfirmDialog setConfirmText(String text) {
        if (btnConfirm != null) {
            btnConfirm.setText(text);
        } else {
            pendingConfirmText = text;
        }
        return this;
    }

    public ConfirmDialog setCancelText(String text) {
        if (btnCancel != null) {
            btnCancel.setText(text);
        } else {
            pendingCancelText = text;
        }
        return this;
    }

    public ConfirmDialog setConfirmListener(OnConfirmListener listener) {
        this.confirmListener = listener;
        return this;
    }

    public ConfirmDialog setCancelListener(OnCancelListener listener) {
        this.cancelListener = listener;
        return this;
    }

    public ConfirmDialog setCancelableOutside(boolean cancelable) {
        setCancelable(cancelable);
        setCanceledOnTouchOutside(cancelable);
        return this;
    }

    public void showDialog() {
        show();
    }
}
