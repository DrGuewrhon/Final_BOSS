package com.example.myshoppinglist;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirestoreHelper {

    private final FirebaseFirestore db;
    private final String userId;
    private final String userEmail;

    public interface OnCompleteListener {
        void onSuccess(String documentId);
        void onFailure(String error);
    }

    public interface OnListsLoadedListener {
        void onLoaded(List<ShoppingList> lists);
        void onFailure(String error);
    }

    public interface OnItemsLoadedListener {
        void onLoaded(List<ShoppingItem> items);
        void onFailure(String error);
    }

    public FirestoreHelper() {
        db = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        userEmail = (email != null) ? email.toLowerCase().trim() : null;
    }

    private CollectionReference listsRef() {
        return db.collection("shared_lists");
    }

    private CollectionReference itemsRef(String listId) {
        return listsRef().document(listId).collection("items");
    }

    public void addList(String name, OnCompleteListener listener) {
        List<String> sharedWith = new ArrayList<>();
        if (userEmail != null) sharedWith.add(userEmail);

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("ownerId", userId);
        data.put("ownerEmail", userEmail);
        data.put("sharedWith", sharedWith);
        data.put("createdAt", FieldValue.serverTimestamp());

        listsRef().add(data)
                .addOnSuccessListener(ref -> listener.onSuccess(ref.getId()))
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    public ListenerRegistration listenToLists(OnListsLoadedListener listener) {
        if (userEmail == null) return null;
        return listsRef()
                .whereArrayContains("sharedWith", userEmail)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        listener.onFailure(e.getMessage());
                        return;
                    }
                    if (snapshot != null) {
                        List<ShoppingList> lists = new ArrayList<>();
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            ShoppingList sl = new ShoppingList(doc.getId(), doc.getString("name"), 0, doc.getString("ownerId"));
                            sl.setSharedWith((List<String>) doc.get("sharedWith"));
                            lists.add(sl);
                        }
                        listener.onLoaded(lists);
                    }
                });
    }

    public void shareList(String listId, String targetEmail, OnCompleteListener listener) {
        String cleanEmail = targetEmail.toLowerCase().trim();
        listsRef().document(listId).update("sharedWith", FieldValue.arrayUnion(cleanEmail))
                .addOnSuccessListener(v -> listener.onSuccess(listId))
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    public void updateListName(String listId, String newName, OnCompleteListener listener) {
        listsRef().document(listId).update("name", newName)
                .addOnSuccessListener(v -> { if(listener!=null) listener.onSuccess(listId); })
                .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
    }

    public void deleteList(String listId, OnCompleteListener listener) {
        itemsRef(listId).get().addOnSuccessListener(snapshot -> {
            WriteBatch batch = db.batch();
            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                batch.delete(doc.getReference());
            }
            batch.delete(listsRef().document(listId));
            batch.commit()
                    .addOnSuccessListener(v -> { if(listener!=null) listener.onSuccess(listId); })
                    .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
        }).addOnFailureListener(e -> {
            if(listener != null) listener.onFailure(e.getMessage());
        });
    }

    // ─── פריטים ───

    public void addItem(String listId, String name, int quantity, OnCompleteListener listener) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("quantity", quantity);
        data.put("isChecked", false);
        data.put("createdAt", FieldValue.serverTimestamp());
        itemsRef(listId).add(data)
                .addOnSuccessListener(ref -> { if(listener!=null) listener.onSuccess(ref.getId()); })
                .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
    }

    public ListenerRegistration listenToItems(String listId, OnItemsLoadedListener listener) {
        return itemsRef(listId).orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) {
                        listener.onFailure(e.getMessage());
                        return;
                    }
                    if (snapshot != null) {
                        List<ShoppingItem> items = new ArrayList<>();
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            Long qtyLong = doc.getLong("quantity");
                            Boolean checked = doc.getBoolean("isChecked");
                            items.add(new ShoppingItem(
                                    doc.getId(), listId, doc.getString("name"),
                                    qtyLong != null ? qtyLong.intValue() : 1,
                                    checked != null && checked));
                        }
                        listener.onLoaded(items);
                    }
                });
    }

    public void updateItemChecked(String listId, String itemId, boolean isChecked, OnCompleteListener listener) {
        itemsRef(listId).document(itemId).update("isChecked", isChecked)
                .addOnSuccessListener(v -> { if(listener!=null) listener.onSuccess(itemId); })
                .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
    }

    public void deleteItem(String listId, String itemId, OnCompleteListener listener) {
        itemsRef(listId).document(itemId).delete()
                .addOnSuccessListener(v -> { if(listener!=null) listener.onSuccess(itemId); })
                .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
    }

    public void updateItem(String listId, String itemId, String newName, int newQty, OnCompleteListener listener) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", newName);
        data.put("quantity", newQty);
        itemsRef(listId).document(itemId).update(data)
                .addOnSuccessListener(v -> { if(listener!=null) listener.onSuccess(itemId); })
                .addOnFailureListener(e -> { if(listener!=null) listener.onFailure(e.getMessage()); });
    }

    public String getCurrentUserEmail() {
        return userEmail;
    }
}
