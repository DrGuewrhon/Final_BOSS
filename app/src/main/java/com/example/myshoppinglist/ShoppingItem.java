package com.example.myshoppinglist;

public class ShoppingItem {
    private String firestoreId;
    private String listId;
    private String name;
    private int quantity;
    private boolean isChecked;

    public ShoppingItem() {}

    public ShoppingItem(String firestoreId, String listId, String name, int quantity, boolean isChecked) {
        this.firestoreId = firestoreId;
        this.listId = listId;
        this.name = name;
        this.quantity = quantity;
        this.isChecked = isChecked;
    }

    public String getFirestoreId() { return firestoreId; }
    public void setFirestoreId(String id) { this.firestoreId = id; }

    public String getListId() { return listId; }
    public void setListId(String listId) { this.listId = listId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public boolean isChecked() { return isChecked; }
    public void setChecked(boolean checked) { isChecked = checked; }
}