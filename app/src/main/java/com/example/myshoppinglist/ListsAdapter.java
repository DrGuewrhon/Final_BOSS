package com.example.myshoppinglist;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ListsAdapter extends RecyclerView.Adapter<ListsAdapter.ListViewHolder> {

    private Context context;
    private List<ShoppingList> lists;
    private OnListActionListener listener;

    public interface OnListActionListener {
        void onListClick(ShoppingList list);
        void onListDelete(ShoppingList list, int position);
        void onListRename(ShoppingList list, String newName, int position);
    }

    public ListsAdapter(Context context, List<ShoppingList> lists, OnListActionListener listener) {
        this.context = context;
        this.lists = lists;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ListViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_list, parent, false);
        return new ListViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ListViewHolder holder, int position) {
        ShoppingList list = lists.get(position);
        holder.tvListName.setText(list.getName());

        int count = list.getItemCount();
        holder.tvItemCount.setText(count == 1 ? "פריט אחד" : count + " פריטים");

        holder.itemView.setOnClickListener(v -> listener.onListClick(list));

        holder.btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(context)
                        .setTitle("מחיקת רשימה")
                        .setMessage("האם למחוק את הרשימה \"" + list.getName() + "\"?")
                        .setPositiveButton("מחק", (dialog, which) ->
                                listener.onListDelete(list, holder.getAdapterPosition()))
                        .setNegativeButton("ביטול", null)
                        .show());

        holder.btnEdit.setOnClickListener(v -> {
            EditText input = new EditText(context);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setText(list.getName());
            input.setSelectAllOnFocus(true);
            new AlertDialog.Builder(context)
                    .setTitle("שינוי שם רשימה")
                    .setView(input)
                    .setPositiveButton("שמור", (dialog, which) -> {
                        String newName = input.getText().toString().trim();
                        if (!newName.isEmpty())
                            listener.onListRename(list, newName, holder.getAdapterPosition());
                    })
                    .setNegativeButton("ביטול", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() { return lists.size(); }

    public void removeItem(int position) {
        lists.remove(position);
        notifyItemRemoved(position);
    }

    public void updateItem(int position, String newName) {
        lists.get(position).setName(newName);
        notifyItemChanged(position);
    }

    static class ListViewHolder extends RecyclerView.ViewHolder {
        TextView tvListName, tvItemCount;
        ImageButton btnDelete, btnEdit;

        ListViewHolder(@NonNull View itemView) {
            super(itemView);
            tvListName  = itemView.findViewById(R.id.tv_list_name);
            tvItemCount = itemView.findViewById(R.id.tv_item_count);
            btnDelete   = itemView.findViewById(R.id.btn_delete_list);
            btnEdit     = itemView.findViewById(R.id.btn_edit_list);
        }
    }
}