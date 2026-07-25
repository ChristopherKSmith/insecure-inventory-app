package com.group6.inventory;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Activity to display and manage the list of inventory items.
 * Allows users to add, delete, or update items from their user-scoped Firestore collection.
 */

public class ItemsListActivity extends AppCompatActivity {

    // UI components
    TextView UserName, TotalItems;
    ImageButton AddItemButton, NotificationButton, SignOutButton, DelAllItemsButton;
	ListView ItemsListView;

    // Firestore repository and item list
    FirestoreInventoryRepository repository;
    ListenerRegistration itemsRegistration;
    ArrayList<Item> items;
    CustomItemsList customItemsList;

    // Variables for user and app state
    String userEmail;
    AlertDialog AlertDialog = null;

    private static final int USER_PERMISSIONS_REQUEST_POST_NOTIFICATIONS = 0;
    private static boolean deleteItems = false;
    private final Set<String> notifiedLowItemIds = new HashSet<>();

    /**
     * Initializes the activity when it is created.
     * This method is called automatically when the activity starts.
     * The @Override annotation indicates that this method overrides a method in the superclass (AppCompatActivity).
     *
     * @param savedInstanceState If the activity is being re-initialized after previously being shut down,
     *                           this Bundle contains the most recent data; otherwise, it is null.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser currentUser = AuthGuard.requireVerifiedUser(this);
        if (currentUser == null) {
            return;
        }

        setContentView(R.layout.activity_items);

        // Initiate buttons, textViews, and editText variables
        UserName = findViewById(R.id.textViewUserNameLabel);
        TotalItems = findViewById(R.id.textViewTotalItemsCount);
        AddItemButton = findViewById(R.id.addItemButton);
        NotificationButton = findViewById(R.id.lowInventoryNotification);
        SignOutButton = findViewById(R.id.signOutButton);
        DelAllItemsButton = findViewById(R.id.deleteAllItemsButton);
		ItemsListView = findViewById(R.id.bodyListView);
        repository = new FirestoreInventoryRepository();
        LowInventoryNotification.createChannel(this);

        userEmail = currentUser.getEmail();
        String displayName = currentUser.getDisplayName();
        if (displayName == null || displayName.trim().isEmpty()) {
            displayName = "User";
        }
        UserName.setText(getString(R.string.salutation, displayName.toUpperCase()));

        items = new ArrayList<>();
        customItemsList = new CustomItemsList(this, items, repository);
        ItemsListView.setAdapter(customItemsList);
        TotalItems.setText("0");

        // Set up click listener for adding new items
        AddItemButton.setOnClickListener(view -> {
            // Opening new AddItemActivity using intent on forgotPasswordButton click.
            Intent add = new Intent(this, AddItemActivity.class);
            startActivityForResult(add, 1);
        });
        SignOutButton.setOnClickListener(view -> signOut());

        NotificationButton.setOnClickListener(view -> {
            AlertDialog = LowInventoryNotification.configurationDialog(this);
            AlertDialog.show();
        });
        // Set up click listener for deleting all items
        DelAllItemsButton.setOnClickListener(view -> {
			if (!items.isEmpty()) {
				// Open Delete Alert Dialog
				AlertDialog = DeleteItems.doubleButton(this);
				AlertDialog.show();

				AlertDialog.setCancelable(true);
				AlertDialog.setOnCancelListener(dialog -> NoDeleteItems());
			} else {
				Toast.makeText(this, "Inventory is empty", Toast.LENGTH_LONG).show();
			}
		});
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (AuthGuard.requireVerifiedUser(this) != null && itemsRegistration == null) {
            // Listen only while visible to avoid leaking the Activity after navigation.
            startListeningForItems();
        }
    }

    @Override
    protected void onStop() {
        if (itemsRegistration != null) {
            itemsRegistration.remove();
            itemsRegistration = null;
        }
        super.onStop();
    }

    // Setting sing out menu item in AppBar
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.appbar_items_menu, menu);
        return true;
    }

    /**
     * Handles user interactions with the options menu.
     * This method is triggered whenever a menu item is selected.
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.signoutMenuItem) {
            signOut();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void signOut() {
        // Invalidate the Firebase session and clear protected screens from navigation history.
        FirebaseAuth.getInstance().signOut();
        Intent login = new Intent(this, LoginActivity.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(login);
        finish();
        Toast.makeText(this, "Log Out Successful", Toast.LENGTH_LONG).show();
    }

    /**
     * Receives the result from a previously started activity.
     * This method is called when an activity launched with `startActivityForResult()` finishes and returns a result.
     */
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode == 1 && resultCode != RESULT_OK) {
			Toast.makeText(this, "Action Canceled", Toast.LENGTH_SHORT).show();
		}
	}

    private void startListeningForItems() {
        itemsRegistration = repository.listenToItems(new FirestoreInventoryRepository.ItemsListener() {
            @Override
            public void onItemsChanged(java.util.List<Item> updatedItems) {
                notifyForNewLowInventoryItems(updatedItems);
                // Firestore is the source of truth; replace the adapter data on every snapshot.
                items.clear();
                items.addAll(updatedItems);
                customItemsList.notifyDataSetChanged();
                TotalItems.setText(String.valueOf(items.size()));
            }

            @Override
            public void onError(Exception exception) {
                Toast.makeText(
                        ItemsListActivity.this,
                        "Unable to load inventory. Check your connection and Firestore permissions.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    public void enableLowInventoryNotifications() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            LowInventoryNotification.setEnabled(this, true);
            LowInventoryNotification.show(this, getLowInventoryItems());
            Toast.makeText(this, "Low inventory notifications enabled", Toast.LENGTH_SHORT).show();
        } else {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    USER_PERMISSIONS_REQUEST_POST_NOTIFICATIONS
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == USER_PERMISSIONS_REQUEST_POST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            LowInventoryNotification.setEnabled(this, granted);
            if (granted) {
                LowInventoryNotification.show(this, getLowInventoryItems());
            }
            Toast.makeText(
                    this,
                    granted ? "Low inventory notifications enabled" : "Notification permission denied",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void notifyForNewLowInventoryItems(List<Item> updatedItems) {
        Set<String> currentLowItemIds = new HashSet<>();
        List<Item> newlyLowItems = new ArrayList<>();
        for (Item item : updatedItems) {
            if ("0".equals(item.getQty())) {
                String itemId = item.getDocumentId();
                currentLowItemIds.add(itemId);
                if (!notifiedLowItemIds.contains(itemId)) {
                    newlyLowItems.add(item);
                }
            }
        }
        notifiedLowItemIds.retainAll(currentLowItemIds);
        notifiedLowItemIds.addAll(currentLowItemIds);
        LowInventoryNotification.show(this, newlyLowItems);
    }

    private List<Item> getLowInventoryItems() {
        List<Item> lowItems = new ArrayList<>();
        for (Item item : items) {
            if ("0".equals(item.getQty())) {
                lowItems.add(item);
            }
        }
        return lowItems;
    }

	// Receive and check user response from AlertDialog to delete items
	public static void YesDeleteItems() {
    	deleteItems = true;
	}

	public static void NoDeleteItems() {
		deleteItems = false;
	}

    // Delete only the authenticated user's Firestore items.
	public void DeleteAllItems() {
		if (deleteItems) {
            deleteItems = false;
			repository.deleteAllItems(exception -> {
                if (exception != null) {
                    Toast.makeText(this, "Unable to delete inventory.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "All Items were Deleted", Toast.LENGTH_SHORT).show();
                }
            });
		}
	}

}
