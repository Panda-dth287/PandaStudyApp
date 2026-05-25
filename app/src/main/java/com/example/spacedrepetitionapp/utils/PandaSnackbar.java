package com.example.spacedrepetitionapp.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.spacedrepetitionapp.R;
import com.google.android.material.snackbar.Snackbar;

public class PandaSnackbar {
    public enum Type{
        SUCCESS,
        ERROR,
        INFO
    }

    public static void show(View anchorView, String message, Type type){
        if(anchorView == null)
            return;

        Context context = anchorView.getContext();
        Snackbar snackbar = Snackbar.make(anchorView, message, Snackbar.LENGTH_LONG);
        View snackbarView = snackbar.getView();

        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setMaxLines(5);
        textView.setTextSize(15f);
        textView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        textView.setTextColor(ContextCompat.getColor(context, R.color.white));

        int backgroundColor = R.color.grey_900;
        if (type == Type.SUCCESS) {
            backgroundColor = R.color.primary; // Xanh lá
        } else if (type == Type.ERROR) {
            backgroundColor = R.color.color_again; // Đỏ cảnh báo
        } else if (type == Type.INFO) {
            backgroundColor = R.color.grey_900;
        }
        snackbarView.setBackgroundTintList(null);

        // 3. TẠO NỀN BO GÓC TRÒN (Hình viên thuốc)
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);

        // Bo góc 24dp (Quy đổi từ dp sang pixel của thiết bị)
        float radius = 24 * context.getResources().getDisplayMetrics().density;
        shape.setCornerRadius(radius);

        shape.setColor(ContextCompat.getColor(context, backgroundColor));
        snackbarView.setBackground(shape); // Gắn nền đã bo tròn vào Snackbar

        // 4. THÊM LỀ (MARGIN) ĐỂ SNACKBAR LƠ LỬNG TRÊN MÀN HÌNH
        if (snackbarView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) snackbarView.getLayoutParams();
            // Cách lề 2 bên và ở dưới 16dp
            int margin_x = (int) (16 * context.getResources().getDisplayMetrics().density);
            int margin_bottom = (int) (120 * context.getResources().getDisplayMetrics().density);
            params.setMargins(margin_x, margin_x, margin_x, margin_bottom);
            snackbarView.setLayoutParams(params);
        }

        snackbar.setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE);

        snackbar.show();
    }

    public static void showInShortTime(View anchorView, String message, Type type){
        if(anchorView == null)
            return;

        Context context = anchorView.getContext();
        Snackbar snackbar = Snackbar.make(anchorView, message, Snackbar.LENGTH_SHORT);
        View snackbarView = snackbar.getView();

        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setMaxLines(5);
        textView.setTextSize(15f);
        textView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        textView.setTextColor(ContextCompat.getColor(context, R.color.white));

        int backgroundColor = R.color.grey_900;
        if (type == Type.SUCCESS) {
            backgroundColor = R.color.primary; // Xanh lá
        } else if (type == Type.ERROR) {
            backgroundColor = R.color.color_again; // Đỏ cảnh báo
        } else if (type == Type.INFO) {
            backgroundColor = R.color.grey_900;
        }
        snackbarView.setBackgroundTintList(null);

        // 3. TẠO NỀN BO GÓC TRÒN (Hình viên thuốc)
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);

        // Bo góc 24dp (Quy đổi từ dp sang pixel của thiết bị)
        float radius = 24 * context.getResources().getDisplayMetrics().density;
        shape.setCornerRadius(radius);

        shape.setColor(ContextCompat.getColor(context, backgroundColor));
        snackbarView.setBackground(shape); // Gắn nền đã bo tròn vào Snackbar

        // 4. THÊM LỀ (MARGIN) ĐỂ SNACKBAR LƠ LỬNG TRÊN MÀN HÌNH
        if (snackbarView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) snackbarView.getLayoutParams();
            // Cách lề 2 bên và ở dưới 16dp
            int margin_x = (int) (16 * context.getResources().getDisplayMetrics().density);
            int margin_bottom = (int) (120 * context.getResources().getDisplayMetrics().density);
            params.setMargins(margin_x, margin_x, margin_x, margin_bottom);
            snackbarView.setLayoutParams(params);
        }

        snackbar.setAnimationMode(Snackbar.ANIMATION_MODE_SLIDE);

        snackbar.show();
    }
}
