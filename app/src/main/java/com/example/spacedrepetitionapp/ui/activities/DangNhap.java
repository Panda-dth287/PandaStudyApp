package com.example.spacedrepetitionapp.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.services.SyncService;
import com.example.spacedrepetitionapp.ui.fragments.HomeFragment;
import com.example.spacedrepetitionapp.utils.KeyboardUtils;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class DangNhap extends AppCompatActivity {
    private TextInputEditText etLoginEmail, etLoginPassword;
    private Button btnLoginSubmit;
    private TextView tvGoToRegister, tvQuenPass;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dang_nhap);
        //Auto login
        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() != null) {
            Intent intent = new Intent(DangNhap.this, MainActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dangnhap_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        addEvents();
    }

    private void findViews() {
        etLoginEmail = findViewById(R.id.etLoginEmail);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        btnLoginSubmit = findViewById(R.id.btnLoginSubmit);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
        tvQuenPass = findViewById(R.id.tvQuenPass);
    }

    private void addEvents() {
        btnLoginSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin();
                KeyboardUtils.hideKeyboard(DangNhap.this);
            }
        });

        tvGoToRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DangNhap.this, DangKy.class);
                startActivity(intent);
            }
        });
        tvQuenPass.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showForgotPass();
            }
        });
    }

    private void performLogin() {
        String email = etLoginEmail.getText().toString().trim();
        String pass = etLoginPassword.getText().toString().trim();

        if (email.isEmpty() || pass.isEmpty()) {
            //Toast.makeText(this, "Vui lòng nhập đủ Email và Mật khẩu!", Toast.LENGTH_SHORT).show();
            View rootView = findViewById(android.R.id.content);
            PandaSnackbar.show(rootView, "Vui lòng nhập đủ Email và Mật khẩu!", PandaSnackbar.Type.ERROR);
            return;
        }

        mAuth.signInWithEmailAndPassword(email, pass).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                String uid = mAuth.getCurrentUser().getUid();
                DatabaseHelper db = DatabaseHelper.getInstance(this);

                if (!db.isUserExists(uid)) {
                    FirebaseFirestore.getInstance().collection("Users").document(uid).
                            get().addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String userName = documentSnapshot.getString("username");
                            String userEmail = documentSnapshot.getString("email");
                            db.addUser(uid, userName, userEmail);
                        }
                        finishLogin(uid);
                    }).addOnFailureListener(e -> finishLogin(uid));
                } else {
                    finishLogin(uid);
                }
            } else {
                //Toast.makeText(DangNhap.this, "Tài khoản hoặc mật khẩu không chính xác!", Toast.LENGTH_SHORT).show();
                View rootView = findViewById(android.R.id.content);
                PandaSnackbar.show(rootView, "Tài khoản hoặc mật khẩu không chính xác!", PandaSnackbar.Type.ERROR);
            }
        });
    }
    private void showForgotPass(){
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);
        builder.setView(view);

        TextInputEditText etForgotEmail = view.findViewById(R.id.etForgotEmail);
        builder.setPositiveButton("Gửi Email", null);
        builder.setNegativeButton("Hủy", ((dialog, which) -> dialog.dismiss()));

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = etForgotEmail.getText().toString().trim();
                if(email.isEmpty()){
                    etForgotEmail.setError("Vui lòng nhập Email!");
                    return;
                }
                mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
                    if(task.isSuccessful()){
                        dialog.dismiss();
                        View rootView = findViewById(R.id.dangnhap_activity);
                        PandaSnackbar.show(rootView, "Liên kết đặt lại mật khẩu đã được gửi vào Email của bạn!",
                                PandaSnackbar.Type.INFO);
                    }
                    else{
                        String errorMsg = task.getException() != null ? task.getException().
                                getMessage() : "Đã xảy ra lỗi không xác định";
                        etForgotEmail.setError("Lỗi: " + errorMsg);
                    }
                });
            }
        });
    }
    private void finishLogin(String userId) {
        //Toast.makeText(DangNhap.this, "Đang đồng bộ dữ liệu học tập...", Toast.LENGTH_SHORT).show();
        View rootView = findViewById(android.R.id.content);
        PandaSnackbar.show(rootView, "Đang đồng bộ dữ liệu học tập...", PandaSnackbar.Type.INFO);
        HomeFragment.isFirstSyncOnLaunch = true;
        SyncService.pullAllDataFromCloud(userId, DangNhap.this, false, () -> {
            //Toast.makeText(DangNhap.this, "Chào mừng bạn trở lại!", Toast.LENGTH_SHORT).show();
            PandaSnackbar.show(rootView, "Chào mừng bạn trở lại!", PandaSnackbar.Type.INFO);
            Intent intent = new Intent(DangNhap.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if(ev.getAction() == MotionEvent.ACTION_DOWN){
            View view = getCurrentFocus();
            if(view instanceof EditText){
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if(!outRect.contains((int) ev.getRawX(), (int) ev.getRawY())){
                    KeyboardUtils.hideKeyboard(this);
                    view.clearFocus();
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }
}