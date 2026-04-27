package com.example.myshoppinglist;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ListDetailActivity extends AppCompatActivity implements ItemsAdapter.OnItemActionListener {

    private RecyclerView recyclerView;
    private ItemsAdapter adapter;
    private List<ShoppingItem> items;
    private LinearLayout tvEmpty;
    private ProgressBar progressBar;
    private String listId, listName;

    private FirestoreHelper firestoreHelper;
    private ListenerRegistration itemsListener;
    private CountDownTimer countDownTimer;
    private boolean timerRunning = false;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_detail);

        listId   = getIntent().getStringExtra("LIST_ID");
        listName = getIntent().getStringExtra("LIST_NAME");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(listName);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreHelper = new FirestoreHelper();

        recyclerView = findViewById(R.id.recycler_items);
        tvEmpty      = findViewById(R.id.tv_empty_items);
        progressBar  = findViewById(R.id.progress_items);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_item);

        items = new ArrayList<>();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ItemsAdapter(this, items, this);
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> showAddItemDialog());
        initTts();
    }

    @Override
    protected void onStart() {
        super.onStart();
        startListening();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (itemsListener != null) {
            itemsListener.remove();
        }
    }

    private void startListening() {
        progressBar.setVisibility(View.VISIBLE);
        itemsListener = firestoreHelper.listenToItems(listId, new FirestoreHelper.OnItemsLoadedListener() {
            @Override
            public void onLoaded(List<ShoppingItem> loadedItems) {
                progressBar.setVisibility(View.GONE);
                items.clear();
                items.addAll(loadedItems);
                adapter.notifyDataSetChanged();
                updateEmptyState();
            }

            @Override
            public void onFailure(String error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(ListDetailActivity.this, "שגיאה בטעינה: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showAddItemDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int p = (int)(16 * getResources().getDisplayMetrics().density);
        layout.setPadding(p, p/2, p, 0);

        TextView labelName = new TextView(this);
        labelName.setText("שם המוצר");
        labelName.setTextSize(13f);
        labelName.setTextColor(0xFF757575);
        layout.addView(labelName);

        EditText inputName = new EditText(this);
        inputName.setInputType(InputType.TYPE_CLASS_TEXT);
        inputName.setHint("לדוגמה: חלב, לחם...");
        layout.addView(inputName);

        TextView labelQty = new TextView(this);
        labelQty.setText("כמות");
        labelQty.setTextSize(13f);
        labelQty.setTextColor(0xFF757575);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int)(12 * getResources().getDisplayMetrics().density);
        labelQty.setLayoutParams(params);
        layout.addView(labelQty);

        EditText inputQty = new EditText(this);
        inputQty.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputQty.setText("1");
        inputQty.setSelectAllOnFocus(true);
        layout.addView(inputQty);

        new AlertDialog.Builder(this)
                .setTitle("פריט חדש")
                .setView(layout)
                .setPositiveButton("הוסף", (dialog, which) -> {
                    String name   = inputName.getText().toString().trim();
                    String qtyStr = inputQty.getText().toString().trim();
                    int qty = qtyStr.isEmpty() ? 1 : Integer.parseInt(qtyStr);
                    if (!name.isEmpty()) {
                        firestoreHelper.addItem(listId, name, qty, new FirestoreHelper.OnCompleteListener() {
                            @Override
                            public void onSuccess(String documentId) { }
                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(ListDetailActivity.this, "שגיאה: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    private void showShareDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setHint("אימייל של חבר");

        new AlertDialog.Builder(this)
                .setTitle("שיתוף רשימה")
                .setMessage("הזן אימייל של חבר כדי לשתף איתו את הרשימה:")
                .setView(input)
                .setPositiveButton("שתף", (dialog, which) -> {
                    String email = input.getText().toString().trim();
                    if (!email.isEmpty()) {
                        firestoreHelper.shareList(listId, email, new FirestoreHelper.OnCompleteListener() {
                            @Override
                            public void onSuccess(String id) {
                                // הצגת הודעת הצלחה ברורה כפי שביקשת
                                new AlertDialog.Builder(ListDetailActivity.this)
                                        .setTitle("השיתוף בוצע!")
                                        .setMessage("הרשימה שותפה בהצלחה עם " + email)
                                        .setPositiveButton("מעולה", null)
                                        .show();
                            }

                            @Override
                            public void onFailure(String error) {
                                Toast.makeText(ListDetailActivity.this, "שגיאה בשיתוף: " + error, Toast.LENGTH_SHORT).show();
                            }
                        });
                    }
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    @Override
    public void onItemChecked(ShoppingItem item, boolean isChecked) {
        firestoreHelper.updateItemChecked(listId, item.getFirestoreId(), isChecked, null);
    }

    @Override
    public void onItemDelete(ShoppingItem item, int position) {
        firestoreHelper.deleteItem(listId, item.getFirestoreId(), null);
    }

    @Override
    public void onItemEdit(ShoppingItem item, String newName, int newQuantity, int position) {
        firestoreHelper.updateItem(listId, item.getFirestoreId(), newName, newQuantity, null);
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("iw", "IL"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                    tts.setLanguage(Locale.ENGLISH);
                ttsReady = true;
            }
        });
    }

    private void readListAloud() {
        if (!ttsReady) { Toast.makeText(this, "מנוע הקול לא מוכן", Toast.LENGTH_SHORT).show(); return; }
        if (items.isEmpty()) { Toast.makeText(this, "הרשימה ריקה", Toast.LENGTH_SHORT).show(); return; }
        StringBuilder sb = new StringBuilder("הרשימה " + listName + ". ");
        for (ShoppingItem item : items)
            if (!item.isChecked())
                sb.append(item.getName()).append(", כמות ").append(item.getQuantity()).append(". ");
        tts.speak(sb.toString(), TextToSpeech.QUEUE_FLUSH, null, "tts_list");
        Toast.makeText(this, "קורא את הרשימה...", Toast.LENGTH_SHORT).show();
    }

    private void showTimerDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_timer, null);
        TextView tvDisplay = dialogView.findViewById(R.id.tv_timer_display);
        TextView tvStatus  = dialogView.findViewById(R.id.tv_timer_status);
        TextView tvMinVal  = dialogView.findViewById(R.id.tv_minutes_value);
        SeekBar seekBar    = dialogView.findViewById(R.id.seekbar_minutes);
        Button btnStart    = dialogView.findViewById(R.id.btn_timer_start);
        Button btnStop     = dialogView.findViewById(R.id.btn_timer_stop);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean f) {
                tvMinVal.setText(Math.max(1, p) + " דקות");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("⏱ טיימר קנייה")
                .setView(dialogView)
                .setNegativeButton("סגור", null)
                .create();

        btnStart.setOnClickListener(v -> {
            if (timerRunning) return;
            int minutes = Math.max(1, seekBar.getProgress());
            btnStart.setEnabled(false); btnStop.setEnabled(true);
            tvStatus.setText("הטיימר פועל..."); timerRunning = true;
            countDownTimer = new CountDownTimer((long) minutes * 60 * 1000, 1000) {
                @Override public void onTick(long ms) {
                    long s = ms / 1000;
                    tvDisplay.setText(String.format(Locale.getDefault(), "%02d:%02d", s/60, s%60));
                }
                @Override public void onFinish() {
                    tvDisplay.setText("00:00"); tvStatus.setText("הזמן נגמר! 🛒");
                    btnStart.setEnabled(true); btnStop.setEnabled(false); timerRunning = false;
                    Toast.makeText(ListDetailActivity.this, "הטיימר הסתיים!", Toast.LENGTH_LONG).show();
                }
            }.start();
        });

        btnStop.setOnClickListener(v -> {
            if (countDownTimer != null) countDownTimer.cancel();
            timerRunning = false; tvDisplay.setText("00:00"); tvStatus.setText("הטיימר נעצר");
            btnStart.setEnabled(true); btnStop.setEnabled(false);
        });

        dialog.show();
    }

    private void showReminderDialog() {
        String[] options = {"בעוד 30 דקות", "בעוד שעה", "בעוד 3 שעות", "מחר בבוקר (9:00)"};
        new AlertDialog.Builder(this)
                .setTitle("תזכורת עבור: " + listName)
                .setItems(options, (dialog, which) -> {
                    long delayMs;
                    if (which == 0) delayMs = 30 * 60 * 1000L;
                    else if (which == 1) delayMs = 60 * 60 * 1000L;
                    else if (which == 2) delayMs = 3 * 60 * 60 * 1000L;
                    else {
                        java.util.Calendar cal = java.util.Calendar.getInstance();
                        cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 9);
                        cal.set(java.util.Calendar.MINUTE, 0);
                        delayMs = cal.getTimeInMillis() - System.currentTimeMillis();
                    }
                    scheduleReminder(delayMs, options[which]);
                })
                .setNegativeButton("ביטול", null).show();
    }

    private void scheduleReminder(long delayMs, String label) {
        try {
            Intent intent = new Intent(this, ReminderReceiver.class);
            intent.putExtra("LIST_NAME", listName);
            PendingIntent pi = PendingIntent.getBroadcast(this, listId.hashCode(), intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null) {
                long trigger = System.currentTimeMillis() + delayMs;
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
                Toast.makeText(this, "תזכורת נקבעה: " + label, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "שגיאה בקביעת תזכורת", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_list_detail, menu);
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) { onBackPressed(); return true; }
        else if (id == R.id.action_share) { showShareDialog(); return true; }
        else if (id == R.id.action_timer) { showTimerDialog(); return true; }
        else if (id == R.id.action_tts) { readListAloud(); return true; }
        else if (id == R.id.action_reminder) { showReminderDialog(); return true; }
        else if (id == R.id.action_clear_checked) { clearCheckedItems(); return true; }
        return super.onOptionsItemSelected(item);
    }

    private void clearCheckedItems() {
        new AlertDialog.Builder(this)
                .setTitle("מחיקת פריטים שנקנו")
                .setMessage("האם למחוק את כל הפריטים המסומנים?")
                .setPositiveButton("מחק", (dialog, which) -> {
                    for (int i = 0; i < items.size(); i++) {
                        if (items.get(i).isChecked()) {
                            firestoreHelper.deleteItem(listId, items.get(i).getFirestoreId(), null);
                        }
                    }
                })
                .setNegativeButton("ביטול", null).show();
    }

    private void updateEmptyState() {
        tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override protected void onDestroy() {
        if (countDownTimer != null) countDownTimer.cancel();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
