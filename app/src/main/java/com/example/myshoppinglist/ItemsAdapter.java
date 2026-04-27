package com.example.myshoppinglist;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Paint;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ItemsAdapter extends RecyclerView.Adapter<ItemsAdapter.ItemViewHolder> {

    private Context context;
    private List<ShoppingItem> items;
    private OnItemActionListener listener;

    public interface OnItemActionListener {
        void onItemChecked(ShoppingItem item, boolean isChecked);
        void onItemDelete(ShoppingItem item, int position);
        void onItemEdit(ShoppingItem item, String newName, int newQuantity, int position);
    }

    public ItemsAdapter(Context context, List<ShoppingItem> items, OnItemActionListener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_shopping, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        ShoppingItem item = items.get(position);

        holder.cbItem.setOnCheckedChangeListener(null);
        holder.tvItemName.setText(item.getName());
        holder.tvQuantity.setText("× " + item.getQuantity());
        holder.cbItem.setChecked(item.isChecked());

        // קו חציה על מוצר שנקנה
        if (item.isChecked()) {
            holder.tvItemName.setPaintFlags(holder.tvItemName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvItemName.setAlpha(0.45f);
            holder.tvQuantity.setAlpha(0.45f);
        } else {
            holder.tvItemName.setPaintFlags(holder.tvItemName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvItemName.setAlpha(1.0f);
            holder.tvQuantity.setAlpha(1.0f);
        }

        holder.cbItem.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setChecked(isChecked);
            listener.onItemChecked(item, isChecked);
            notifyItemChanged(holder.getAdapterPosition());
        });

        holder.btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(context)
                        .setTitle("מחיקת פריט")
                        .setMessage("האם למחוק את \"" + item.getName() + "\"?")
                        .setPositiveButton("מחק", (dialog, which) ->
                                listener.onItemDelete(item, holder.getAdapterPosition()))
                        .setNegativeButton("ביטול", null)
                        .show());

        holder.btnEdit.setOnClickListener(v -> showEditDialog(item, holder.getAdapterPosition()));
    }

    private void showEditDialog(ShoppingItem item, int position) {
        // בניית דיאלוג עריכה עם שם + כמות
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding / 2, padding, 0);

        TextView labelName = new TextView(context);
        labelName.setText("שם המוצר");
        labelName.setTextSize(13f);
        labelName.setTextColor(0xFF757575);
        layout.addView(labelName);

        EditText inputName = new EditText(context);
        inputName.setInputType(InputType.TYPE_CLASS_TEXT);
        inputName.setText(item.getName());
        inputName.setSelectAllOnFocus(true);
        layout.addView(inputName);

        TextView labelQty = new TextView(context);
        labelQty.setText("כמות");
        labelQty.setTextSize(13f);
        labelQty.setTextColor(0xFF757575);
        int topMargin = (int) (12 * context.getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = topMargin;
        labelQty.setLayoutParams(params);
        layout.addView(labelQty);

        EditText inputQty = new EditText(context);
        inputQty.setInputType(InputType.TYPE_CLASS_NUMBER);
        inputQty.setText(String.valueOf(item.getQuantity()));
        inputQty.setSelectAllOnFocus(true);
        layout.addView(inputQty);

        new AlertDialog.Builder(context)
                .setTitle("עריכת פריט")
                .setView(layout)
                .setPositiveButton("שמור", (dialog, which) -> {
                    String newName = inputName.getText().toString().trim();
                    String qtyStr  = inputQty.getText().toString().trim();
                    int newQty = qtyStr.isEmpty() ? 1 : Integer.parseInt(qtyStr);
                    if (!newName.isEmpty())
                        listener.onItemEdit(item, newName, newQty, position);
                })
                .setNegativeButton("ביטול", null)
                .show();
    }

    @Override
    public int getItemCount() { return items.size(); }

    public void removeItem(int position) {
        items.remove(position);
        notifyItemRemoved(position);
    }

    public void updateItem(int position, String newName, int newQty) {
        items.get(position).setName(newName);
        items.get(position).setQuantity(newQty);
        notifyItemChanged(position);
    }

    public void addItem(ShoppingItem item) {
        items.add(item);
        notifyItemInserted(items.size() - 1);
    }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbItem;
        TextView tvItemName, tvQuantity;
        ImageButton btnDelete, btnEdit;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            cbItem     = itemView.findViewById(R.id.cb_item);
            tvItemName = itemView.findViewById(R.id.tv_item_name);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            btnDelete  = itemView.findViewById(R.id.btn_delete_item);
            btnEdit    = itemView.findViewById(R.id.btn_edit_item);
        }
    }
}