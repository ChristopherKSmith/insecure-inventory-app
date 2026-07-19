package com.group6.inventory;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.atomic.AtomicReference;

/**
 * AddItemActivity allows the user to add a new inventory item to the database.
 * It provides fields for entering item details (description, quantity, and unit)
 * and includes validation to ensure proper input.
 */
public class AddItemActivity extends AppCompatActivity {
    // Variables to hold item and user details
    String EmailHolder, DescHolder, QtyHolder, UnitHolder;
    TextView UserEmail;
    ImageButton IncreaseQty, DecreaseQty;
    EditText ItemDescValue, ItemQtyValue, ItemUnitValue;
    Button CancelButton, AddItemButton;
	Boolean EmptyHolder;
    ItemsSQLiteHandler db;

	@Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
		db = new ItemsSQLiteHandler(this);

        // Retrieve user email passed from ItemsListActivity
        AtomicReference<Intent> intent = new AtomicReference<>(getIntent());
        EmailHolder = intent.get().getStringExtra(ItemsListActivity.UserEmail);

        // Display user email in the TextView
        UserEmail.setText(getString(R.string.logged_user, EmailHolder));

        // Listener to increment item quantity
        IncreaseQty.setOnClickListener(view -> {
            int input = 0, total;

            String value = ItemQtyValue.getText().toString().trim();

            if (!value.isEmpty()) {
                input = Integer.parseInt(value);
            }

            total = input + 1;
            ItemQtyValue.setText(String.valueOf(total));
        });

        // Listener to decrement item quantity
        DecreaseQty.setOnClickListener(view -> {
            int input, total;

            String qty = ItemQtyValue.getText().toString().trim();

            if (qty.equals("0")) {
                Toast.makeText(this, "Item Quantity is Zero", Toast.LENGTH_LONG).show();
            } else {
                input = Integer.parseInt(qty);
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

        // Adding click listener to addItemButton and pass data to ItemsListActivity
        AddItemButton.setOnClickListener(view -> InsertItemIntoDatabase());
    }

    // Method to insert item data into the database
    public void InsertItemIntoDatabase() {
		String message = CheckEditTextNotEmpty();

        if (!EmptyHolder) {
       	  	String email = EmailHolder;
        	String desc = DescHolder;
        	String qty = QtyHolder;
        	String unit = UnitHolder;

            // Create and insert a new item
        	Item item = new Item(email, desc, qty, unit);
        	db.createItem(item);

            // Notify user of success
            Toast.makeText(this,"Item Added Successfully", Toast.LENGTH_LONG).show();

            // Close activity and send result back
			Intent add = new Intent();
			setResult(RESULT_OK, add);
            this.finish();
        } else {
            // Notify user of validation error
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
        // Validation passed
        else {
        	EmptyHolder = false;
		}
        // Return validation message
        return message;
    }

}
