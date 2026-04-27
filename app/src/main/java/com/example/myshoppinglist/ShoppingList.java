package com.example.myshoppinglist;

import java.util.ArrayList;
import java.util.List;

public class ShoppingList {
    private String firestoreId;
    private String name;
    private int itemCount;
    private String ownerId;
    private List<String> sharedWith; // רשימת מזהי משתמשים (UIDs)

    public ShoppingList() {
        this.sharedWith = new ArrayList<>();
    }

    public ShoppingList(String firestoreId, String name, int itemCount, String ownerId) {
        this.firestoreId = firestoreId;
        this.name = name;
        this.itemCount = itemCount;
        this.ownerId = ownerId;
        this.sharedWith = new ArrayList<>();
    }

    public String getFirestoreId() { return firestoreId; }
    public void setFirestoreId(String firestoreId) { this.firestoreId = firestoreId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }

    public String getOwnerId() { return ownerId; }
    public void setOwnerId(String ownerId) { this.ownerId = ownerId; }

    public List<String> getSharedWith() { return sharedWith; }
    public void setSharedWith(List<String> sharedWith) { this.sharedWith = sharedWith; }
}
