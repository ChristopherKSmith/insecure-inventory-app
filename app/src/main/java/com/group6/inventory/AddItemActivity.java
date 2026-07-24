package com.group6.inventory;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;

/**
 * AddItemActivity allows the user to add a new inventory item to the database.
 * It provides fields for entering item details (description, quantity, and unit)
 * and includes validation to ensure proper input.
 *
 * <p>Item ownership comes from the verified Firebase session, not an Intent extra supplied
 * by another screen. New records are written to the current user's Firestore collection.</p>
 */
public class AddItemActivity extends AppCompatActivity {
    // Variables to hold item and user details
    String EmailHolder, DescHolder, QtyHolder, UnitHolder;
    TextView UserEmail;
    ImageButton IncreaseQty, DecreaseQty;
    EditText ItemDescValue, ItemQtyValue, ItemUnitValue;
    Button CancelButton, AddItemButton;
	Boolean EmptyHolder;
    FirestoreInventoryRepository repository;

	@Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser currentUser = AuthGuard.requireVerifiedUser(this);
        if (currentUser == null) {
            return;
        }

        setContentView(R.layout.activity_additem);

        // Initialize UI components
        UserEmail = findViewById(R.id.textViewLoggedUser);
        ItemDescValue = findViewById(R.id.editTextItemDescription);
        ItemUnitValue = findViewById(R.id.editTextItemUnit);
        IncreaseQty = findViewById(R.id.itemQtyIncrease);
        DecreaseQty = findViewById(R.id.itemQtyDecrease);
        ItemQtyValue = findViewById(R.id.editTextItemQuantity);
        CancelButton = findViewById(R.id.addCancelButton);
        AddItemButton = findViewById(R.id.addItemButton);
        repository = new FirestoreInventoryRepository();

        // Derive item ownership from the authenticated Firebase user.
        EmailHolder = currentUser.getEmail();

        // Display user email in the TextView
        UserEmail.setText(getString(R.string.logged_user, EmailHolder));

        // Listener to increment item quantity
        IncreaseQty.setOnClickListener(view -> {
            int input = 0, total;

            String value = ItemQtyValue.getText().toString().trim();

            if (!value.isEmpty()) {
                try {
                    input = Integer.parseInt(value);
                } catch (NumberFormatException exception) {
                    ItemQtyValue.setError("Enter a valid quantity");
                    return;
                }
            }
            if (input >= 1000000) {
                ItemQtyValue.setError("Quantity cannot exceed 1,000,000");
                return;
            }

            total = input + 1;
            ItemQtyValue.setText(String.valueOf(total));
        });

        // Listener to decrement item quantity
        DecreaseQty.setOnClickListener(view -> {
            int input, total;

            String qty = ItemQtyValue.getText().toString().trim();

            if (qty.isEmpty() || qty.equals("0")) {
                Toast.makeText(this, "Item Quantity is Zero", Toast.LENGTH_LONG).show();
            } else {
                try {
                    input = Integer.parseInt(qty);
                } catch (NumberFormatException exception) {
                    ItemQtyValue.setError("Enter a valid quantity");
                    return;
                }
                total = input - 1;
                ItemQtyValue.setText(String.valueOf(total));
            }
        });

        // Listener to cancel adding an item and return to ItemsListActivity
        CancelButton.setOnClickListener(view -> {
			Intent add = new Intent();
			setResult(0, add);
            this.finish();
        });

        AddItemButton.setOnClickListener(view -> addItemToFirestore());
    }

    @Override
    protected void onStart() {
        super.onStart();
        AuthGuard.requireVerifiedUser(this);
    }

    private void addItemToFirestore() {
		String message = CheckEditTextNotEmpty();

        if (!EmptyHolder) {
            int quantity = Integer.parseInt(QtyHolder);
            AddItemButton.setEnabled(false);

            // The repository adds the authenticated UID and server timestamps.
            repository.addItem(DescHolder, quantity, UnitHolder, exception -> {
                if (exception != null) {
                    AddItemButton.setEnabled(true);
                    Toast.makeText(
                            this,
                            "Unable to add item. Check your connection and try again.",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                Toast.makeText(this, "Item Added Successfully", Toast.LENGTH_LONG).show();
                setResult(RESULT_OK, new Intent());
                finish();
            });
        } else {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    // Method to validate input fields and check for empty values
    public String CheckEditTextNotEmpty() {
        // Getting value from fields and storing into string variable
		String message = "";
        DescHolder = ItemDescValue.getText().toString().trim();
        UnitHolder = ItemUnitValue.getText().toString().trim();
		QtyHolder = ItemQtyValue.getText().toString().trim();

        // Validate description
        if (DescHolder.isEmpty()) {
			ItemDescValue.requestFocus();
            EmptyHolder = true;
            message = "Item Description is Empty";
        }
        // Validate unit
        else if (UnitHolder.isEmpty()){
			ItemUnitValue.requestFocus();
			EmptyHolder = true;
			message = "Item Unit is Empty";
        }
        else if (QtyHolder.isEmpty()) {
            ItemQtyValue.requestFocus();
            EmptyHolder = true;
            message = "Item Quantity is Empty";
        }
        else {
            try {
                int quantity = Integer.parseInt(QtyHolder);
                if (quantity < 0 || quantity > 1000000) {
                    ItemQtyValue.requestFocus();
                    EmptyHolder = true;
                    message = "Item Quantity must be between 0 and 1,000,000";
                    return message;
                }
            } catch (NumberFormatException exception) {
                ItemQtyValue.requestFocus();
                EmptyHolder = true;
                message = "Item Quantity must be a number";
                return message;
            }
            if (DescHolder.length() > 200) {
                ItemDescValue.requestFocus();
                EmptyHolder = true;
                message = "Item Description cannot exceed 200 characters";
                return message;
            }
            if (UnitHolder.length() > 30) {
                ItemUnitValue.requestFocus();
                EmptyHolder = true;
                message = "Item Unit cannot exceed 30 characters";
                return message;
            }
            EmptyHolder = false;
        }
        // Return validation message
        return message;
    }

}
