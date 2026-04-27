package com.example.myshoppinglist;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private GoogleSignInClient googleSignInClient;
    private FirebaseFirestore db;

    private TextView tvDisplayName, tvEmail, tvNameDetail, tvEmailDetail;
    private TextView tvListsCount, tvItemsCount;
    private ImageView ivProfilePhoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db    = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        tvDisplayName = findViewById(R.id.tv_display_name);
        tvEmail       = findViewById(R.id.tv_email);
        tvNameDetail  = findViewById(R.id.tv_name_detail);
        tvEmailDetail = findViewById(R.id.tv_email_detail);
        tvListsCount  = findViewById(R.id.tv_lists_count);
        tvItemsCount  = findViewById(R.id.tv_items_count);
        ivProfilePhoto = findViewById(R.id.iv_profile_photo);

        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish());

        findViewById(R.id.btn_sign_out).setOnClickListener(v -> confirmSignOut());

        loadUserInfo();
        loadStats();
    }

    // ─── טעינת פרטי משתמש ───

    private void loadUserInfo() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String name  = user.getDisplayName() != null ? user.getDisplayName() : "משתמש";
        String email = user.getEmail() != null ? user.getEmail() : "";

        tvDisplayName.setText(name);
        tvEmail.setText(email);
        tvNameDetail.setText(name);
        tvEmailDetail.setText(email);

        // טעינת תמונה ללא Glide — ב-Thread נפרד
        if (user.getPhotoUrl() != null) {
            String photoUrl = user.getPhotoUrl().toString();
            loadImageFromUrl(photoUrl);
        }
    }

    // טעינת תמונה מה-URL של Google ללא ספריות חיצוניות
    private void loadImageFromUrl(String imageUrl) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            Bitmap bitmap = null;
            try {
                URL url = new URL(imageUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoInput(true);
                connection.connect();
                InputStream input = connection.getInputStream();
                bitmap = BitmapFactory.decodeStream(input);
            } catch (Exception e) {
                e.printStackTrace();
            }

            final Bitmap finalBitmap = bitmap;
            handler.post(() -> {
                if (finalBitmap != null) {
                    ivProfilePhoto.setImageBitmap(finalBitmap);
                }
            });
        });
    }

    // ─── סטטיסטיקות ───

    private void loadStats() {
        String userId = mAuth.getCurrentUser().getUid();

        db.collection("users").document(userId).collection("lists")
                .get()
                .addOnSuccessListener(listsSnapshot -> {
                    int listCount = listsSnapshot.size();
                    tvListsCount.setText(String.valueOf(listCount));

                    if (listCount == 0) {
                        tvItemsCount.setText("0");
                        return;
                    }

                    final int[] totalItems     = {0};
                    final int[] processedLists = {0};

                    for (DocumentSnapshot listDoc : listsSnapshot.getDocuments()) {
                        db.collection("users").document(userId)
                                .collection("lists").document(listDoc.getId())
                                .collection("items")
                                .get()
                                .addOnSuccessListener(itemsSnapshot -> {
                                    totalItems[0] += itemsSnapshot.size();
                                    processedLists[0]++;
                                    if (processedLists[0] == listCount) {
                                        tvItemsCount.setText(String.valueOf(totalItems[0]));
                                    }
                                });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "שגיאה בטעינת סטטיסטיקות", Toast.LENGTH_SHORT).show());
    }

    // ─── התנתקות ───

    private void confirmSignOut() {
        new AlertDialog.Builder(this)
                .setTitle("התנתקות")
                .setMessage("האם להתנתק מהחשבון?")
                .setPositiveButton("התנתק", (dialog, which) -> {
                    mAuth.signOut();
                    googleSignInClient.signOut().addOnCompleteListener(task -> {
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    });
                })
                .setNegativeButton("ביטול", null)
                .show();
    }
}