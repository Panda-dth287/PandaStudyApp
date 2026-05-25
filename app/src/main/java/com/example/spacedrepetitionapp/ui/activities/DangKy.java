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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.spacedrepetitionapp.R;
import com.example.spacedrepetitionapp.database.DatabaseHelper;
import com.example.spacedrepetitionapp.utils.KeyboardUtils;
import com.example.spacedrepetitionapp.utils.PandaSnackbar;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class DangKy extends AppCompatActivity {
    private TextInputEditText etRegUsername, etRegEmail, etRegPassword, etRegConfirm;
    private Button btnDoRegister;
    private FirebaseAuth mAuth;
    private TextView tvBackToLogin;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dang_ky);

        mAuth = FirebaseAuth.getInstance();
        databaseHelper = DatabaseHelper.getInstance(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.dangky_activity), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViews();
        addEvents();
    }

    private void findViews() {
        etRegUsername = findViewById(R.id.etRegUsername);
        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPassword = findViewById(R.id.etRegPassword);
        etRegConfirm = findViewById(R.id.etRegConfirm);
        btnDoRegister = findViewById(R.id.btnDoRegister);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
    }

    private void addEvents() {
        btnDoRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performRegister();
                KeyboardUtils.hideKeyboard(DangKy.this);
            }
        });

        tvBackToLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(DangKy.this, DangNhap.class);
                startActivity(intent);
                finish();
            }
        });
    }

    private void performRegister() {
        String username = etRegUsername.getText().toString().trim();
        String email = etRegEmail.getText().toString().trim();
        String password = etRegPassword.getText().toString().trim();
        String confirm = etRegConfirm.getText().toString().trim();

        View rootView = findViewById(android.R.id.content);

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            //Toast.makeText(DangKy.this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show();
            PandaSnackbar.show(rootView, "Vui lòng nhập đầy đủ thông tin!", PandaSnackbar.Type.ERROR);
            return;
        }

        if (!password.equals(confirm)) {
            //Toast.makeText(DangKy.this, "Mật khẩu không khớp!", Toast.LENGTH_SHORT).show();
            PandaSnackbar.show(rootView, "Mật khẩu không khớp!", PandaSnackbar.Type.ERROR);
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(DangKy.this, new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(Task<AuthResult> task) {
                if (task.isSuccessful()) {
                    String uid = mAuth.getCurrentUser().getUid();
                    long check = databaseHelper.addUser(uid, username, email);

                    if (check != -1) {
                        Map<String, Object> userMap = new HashMap<>();
                        userMap.put("username", username);
                        userMap.put("email", email);
                        FirebaseFirestore.getInstance().collection("Users").document(uid).set(userMap);


                        //Toast.makeText(DangKy.this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show();
                        View rootView = findViewById(android.R.id.content);
                        PandaSnackbar.show(rootView, "Đăng ký thành công!", PandaSnackbar.Type.SUCCESS);

                        startActivity(new Intent(DangKy.this, DangNhap.class));
                        finish();
                    } else {
                        //Toast.makeText(DangKy.this, "Lỗi khi lưu dữ liệu vào máy!", Toast.LENGTH_SHORT).show();
                        View rootView = findViewById(android.R.id.content);
                        PandaSnackbar.show(rootView, "Lỗi khi lưu dữ liệu vào máy!", PandaSnackbar.Type.ERROR);
                    }
                } else {
                    String error = task.getException() != null ? task.getException().getMessage() : "Lỗi không xác định!";
                    //Toast.makeText(DangKy.this, "Lỗi: " + error, Toast.LENGTH_LONG).show();
                    View rootView = findViewById(android.R.id.content);
                    PandaSnackbar.show(rootView, "Lỗi: " + error, PandaSnackbar.Type.ERROR);
                }
            }
        });
    }
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if(ev.getAction() == MotionEvent.ACTION_DOWN){
            View view = getCurrentFocus();
            if(view instanceof EditText){
                Rect outRect = new Rect();
                view.getGlobalVisibleRect(outRect);
                if(!outRect.contains((int) ev.getRawX(), (int) ev.getRawX())){
                    KeyboardUtils.hideKeyboard(this);
                    view.clearFocus();
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }
}