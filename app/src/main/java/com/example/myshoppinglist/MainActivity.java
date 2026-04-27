package com.example.myshoppinglist;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ListsAdapter.OnListActionListener {

    private RecyclerView recyclerMyLists, recyclerSharedLists;
    private ListsAdapter myAdapter, sharedAdapter;
    private List<ShoppingList> myLists, sharedLists;
    
    private TextView tvEmpty, titleMyLists, titleSharedLists;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private GoogleSignInClient googleSignInClient;
    private FirestoreHelper firestoreHelper;
    private ListenerRegistration listsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        firestoreHelper = new FirestoreHelper();

        Toolbar toolbar = findViewById(R.id.toolbar_main);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("");
        }

        // Views
        recyclerMyLists     = findViewById(R.id.recycler_my_lists);
        recyclerSharedLists = findViewById(R.id.recycler_shared_lists);
        tvEmpty            = findViewById(R.id.tv_empty);
        titleMyLists       = findViewById(R.id.title_my_lists);
        titleSharedLists   = findViewById(R.id.title_shared_lists);
        progressBar        = findViewById(R.id.progress_main);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_list);

        // Setup My Lists
        myLists = new ArrayList<>();
        recyclerMyLists.setLayoutManager(new LinearLayoutManager(this));
        myAdapter = new ListsAdapter(this, myLists, this);
        recyclerMyLists.setAdapter(myAdapter);

        // Setup Shared Lists
        sharedLists = new ArrayList<>();
        recyclerSharedLists.setLayoutManager(new LinearLayoutManager(this));
        sharedAdapter = new ListsAdapter(this, sharedLists, this);
        recyclerSharedLists.setAdapter(sharedAdapter);

        fabAdd.setOnClickListener(v -> showAddListDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        startListening();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listsListener != null) {
            listsListener.remove();
        }
    }

    private void startListening() {
        progressBar.setVisibility(View.VISIBLE);
        listsListener = firestoreHelper.listenToLists(new FirestoreHelper.OnListsLoadedListener() {
            @Override
            public void onLoaded(List<ShoppingList> allLists) {
                progressBar.setVisibility(View.GONE);
                
                myLists.clear();
                sharedLists.clear();

                String myUid = mAuth.getUid();

                for (ShoppingList list : allLists) {
                    // אם אני הבעלים - זה רשימה שלי. אחרת - היא שותפה איתי.
                    if (list.getOwnerId() != null && list.getOwnerId().equals(myUid)) {
                        myLists.add(list);
                    } else {
                        sharedLists.add(list);
                    }
                }

                myAdapter.notifyDataSetChanged();
                sharedAdapter.notifyDataSetChanged();
                updateEmptyState();
            }

            @Override
            public void onFailure(String error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(MainActivity.this, "שגיאה בטעינה: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateEmptyState() {
        boolean hasMyLists = !myLists.isEmpty();
        boolean hasSharedLists = !sharedLists.isEmpty();

        titleMyLists.setVisibility(hasMyLists ? View.VISIBLE : View.GONE);
        recyclerMyLists.setVisibility(hasMyLists ? View.VISIBLE : View.GONE);

        titleSharedLists.setVisibility(hasSharedLists ? View.VISIBLE : View.GONE);
        recyclerSharedLists.setVisibility(hasSharedLists ? View.VISIBLE : View.GONE);

        // מציג הודעת "אין רשימות" רק אם שתיהן ריקות
        tvEmpty.setVisibility((!hasMyLists && !hasSharedLists) ? View.VISIBLE : View.GONE);
    }

    private void showAddListDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("שם הרשימה");

        new AlertDialog.Builder(this)
                .setTitle("רשימה חדשה")
                .setView(input)
                .setPositiveButton("צור", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        firestoreHelper.addList(name, new FirestoreHelper.OnCompleteListener() {
                            @Override
                            public void onSuccess(String documentId) {
                                Toast.makeText(MainActivity.this, "הרשימה נוצרה בהצלחה", Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(MainActivity.this, "שגיאה ביצירה: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, 1, 1, "הפרופיל שלי")
                .setIcon(R.drawable.ic_profile)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        menu.add(Menu.NONE, 2, 2, "התנתק")
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        } else if (item.getItemId() == 2) {
            new AlertDialog.Builder(this)
                    .setTitle("התנתקות")
                    .setMessage("האם להתנתק?")
                    .setPositiveButton("התנתק", (d, w) -> signOut())
                    .setNegativeButton("ביטול", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void signOut() {
        mAuth.signOut();
        googleSignInClient.signOut().addOnCompleteListener(task -> goToLogin());
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onListClick(ShoppingList list) {
        Intent intent = new Intent(this, ListDetailActivity.class);
        intent.putExtra("LIST_ID", list.getFirestoreId());
        intent.putExtra("LIST_NAME", list.getName());
        startActivity(intent);
    }

    @Override
    public void onListDelete(ShoppingList list, int position) {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת רשימה")
                .setMessage("האם למחוק את \"" + list.getName() + "\"?")
                .setPositiveButton("מחק", (dialog, which) -> {
                    firestoreHelper.deleteList(list.getFirestoreId(), new FirestoreHelper.OnCompleteListener() {
                        @Override
                        public void onSuccess(String id) {
                            Toast.makeText(MainActivity.this, "הרשימה נמחקה", Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onFailure(String error) {
                            Toast.makeText(MainActivity.this, "שגיאה במחיקה: " + error, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    @Override
    public void onListRename(ShoppingList list, String newName, int position) {
        firestoreHelper.updateListName(list.getFirestoreId(), newName, null);
    }
}
