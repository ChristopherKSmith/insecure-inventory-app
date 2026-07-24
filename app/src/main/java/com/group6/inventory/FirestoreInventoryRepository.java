package com.group6.inventory;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides user-scoped Firestore CRUD operations for inventory items.
 *
 * <p>Every document is stored under {@code users/{firebaseUid}/items/{itemId}}. Using the
 * authenticated UID in the path allows Firestore Security Rules to enforce ownership even if
 * a modified client attempts to access another user's data.</p>
 */
public class FirestoreInventoryRepository {

    public interface ItemsListener {
        void onItemsChanged(List<Item> items);

        void onError(Exception exception);
    }

    public interface CompletionListener {
        void onComplete(Exception exception);
    }

    private final FirebaseFirestore firestore;

    public FirestoreInventoryRepository() {
        firestore = FirebaseFirestore.getInstance();
    }

    public ListenerRegistration listenToItems(ItemsListener listener) {
        CollectionReference items = currentUserItems();
        if (items == null) {
            listener.onError(new IllegalStateException("No authenticated user."));
            return null;
        }

        // Snapshot listeners keep the list synchronized across devices without manual refreshes.
        return items.orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(error);
                        return;
                    }

                    List<Item> inventory = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot document : snapshot.getDocuments()) {
                            String ownerUid = document.getString("ownerUid");
                            String description = document.getString("description");
                            Long quantity = document.getLong("quantity");
                            String unit = document.getString("unit");

                            if (ownerUid != null && description != null && quantity != null && unit != null) {
                                inventory.add(new Item(
                                        document.getId(),
                                        ownerUid,
                                        description,
                                        quantity.intValue(),
                                        unit
                                ));
                            }
                        }
                    }
                    listener.onItemsChanged(inventory);
                });
    }

    public void addItem(String description, int quantity, String unit, CompletionListener listener) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        CollectionReference items = currentUserItems();
        if (user == null || items == null) {
            listener.onComplete(new IllegalStateException("No authenticated user."));
            return;
        }

        // ownerUid is derived from FirebaseAuth; callers cannot choose another item's owner.
        Map<String, Object> data = new HashMap<>();
        data.put("ownerUid", user.getUid());
        data.put("description", description);
        data.put("quantity", quantity);
        data.put("unit", unit);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        items.add(data).addOnCompleteListener(task ->
                listener.onComplete(task.isSuccessful() ? null : task.getException()));
    }

    public void updateItem(Item item, CompletionListener listener) {
        CollectionReference items = currentUserItems();
        if (items == null || item.getDocumentId() == null) {
            listener.onComplete(new IllegalStateException("Item or authenticated user is missing."));
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(item.getQty());
        } catch (NumberFormatException exception) {
            listener.onComplete(exception);
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("description", item.getDesc());
        updates.put("quantity", quantity);
        updates.put("unit", item.getUnit());
        updates.put("updatedAt", FieldValue.serverTimestamp());

        items.document(item.getDocumentId()).update(updates).addOnCompleteListener(task ->
                listener.onComplete(task.isSuccessful() ? null : task.getException()));
    }

    public void deleteItem(Item item, CompletionListener listener) {
        CollectionReference items = currentUserItems();
        if (items == null || item.getDocumentId() == null) {
            listener.onComplete(new IllegalStateException("Item or authenticated user is missing."));
            return;
        }

        items.document(item.getDocumentId()).delete().addOnCompleteListener(task ->
                listener.onComplete(task.isSuccessful() ? null : task.getException()));
    }

    public void deleteAllItems(CompletionListener listener) {
        CollectionReference items = currentUserItems();
        if (items == null) {
            listener.onComplete(new IllegalStateException("No authenticated user."));
            return;
        }

        // Firestore has no client-side "delete collection" operation, so delete in a batch.
        items.get().addOnCompleteListener(queryTask -> {
            if (!queryTask.isSuccessful() || queryTask.getResult() == null) {
                listener.onComplete(queryTask.getException());
                return;
            }

            WriteBatch batch = firestore.batch();
            for (DocumentSnapshot document : queryTask.getResult().getDocuments()) {
                batch.delete(document.getReference());
            }
            batch.commit().addOnCompleteListener(batchTask ->
                    listener.onComplete(batchTask.isSuccessful() ? null : batchTask.getException()));
        });
    }

    private CollectionReference currentUserItems() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return null;
        }

        // Keep each user's inventory in a separate, rule-protected subcollection.
        return firestore.collection("users")
                .document(user.getUid())
                .collection("items");
    }
}
