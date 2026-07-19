package com.group6.inventory;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

/**
 * CustomItemsList is a custom adapter for displaying a list of inventory items.
 * It provides functionalities to edit or delete items, and visually highlights items with zero quantity.
 */
public class CustomItemsList extends BaseAdapter {

    private final Activity context;
    private PopupWindow popwindow;
    ArrayList<Item> items;
    ItemsSQLiteHandler db;

	// Constructor to initialize the custom list adapter
	public CustomItemsList(Activity context, ArrayList<Item> items, ItemsSQLiteHandler db) {
        this.context = context;
        this.items = items;
        this.db = db;
    }

	// ViewHolder pattern to improve performance by reusing views
    public static class ViewHolder {
        TextView textViewItemId;
		TextView textViewUserEmail;
        TextView textViewItemDesc;
        TextView textViewItemQty;
		TextView textViewItemUnit;
        ImageButton editBtn;
        ImageButton deleteBtn;
    }

	// Method to generate or reuse the view for each item in the list
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView;
        LayoutInflater inflater = context.getLayoutInflater();
        ViewHolder vh;

		// If the view is being created for the first time
		if (convertView == null) {
			vh = new ViewHolder();
			row = inflater.inflate(R.layout.item_row_template, null, true);

			vh.editBtn = row.findViewById(R.id.editButton);
			vh.textViewItemId = row.findViewById(R.id.textViewItemId);
			vh.textViewUserEmail = row.findViewById(R.id.textViewUserEmail);
			vh.textViewItemDesc = row.findViewById(R.id.textViewItemDesc);
			vh.textViewItemQty = row.findViewById(R.id.textViewItemQty);
			vh.textViewItemUnit = row.findViewById(R.id.textViewItemUnit);
			vh.deleteBtn = row.findViewById(R.id.deleteButton);

			row.setTag(vh);
		} else {
			// Retrieve the existing ViewHolder
			vh = (ViewHolder) convertView.getTag();
		}
		// Populate the row with item details
		vh.textViewItemId.setText("" + items.get(position).getId());
		vh.textViewUserEmail.setText(items.get(position).getUserEmail());
		vh.textViewItemDesc.setText(items.get(position).getDesc());
		vh.textViewItemQty.setText(items.get(position).getQty());
		vh.textViewItemUnit.setText(items.get(position).getUnit());

		// Change background color and send SMS if the quantity is zero
		String value = vh.textViewItemQty.getText().toString().trim();
		if (value.equals("0")) {
			vh.textViewItemQty.setBackgroundColor(Color.RED);
			vh.textViewItemQty.setTextColor(Color.WHITE);
			ItemsListActivity.SendSMSMessage(context.getApplicationContext());
		} else {
			// Change background color and text color of item qty cell to default
			vh.textViewItemQty.setBackgroundColor(Color.parseColor("#E6E6E6"));
			vh.textViewItemQty.setTextColor(Color.BLACK);
		}

		final int positionPopup = position;

		vh.editBtn.setOnClickListener(view -> editPopup(positionPopup));

		vh.deleteBtn.setOnClickListener(view -> {
			//Integer index = (Integer) view.getTag();
			db.deleteItem(items.get(positionPopup));

			//items.remove(index.intValue());
			items = (ArrayList<Item>) db.getAllItems();
			notifyDataSetChanged();

			Toast.makeText(context, "Item Deleted", Toast.LENGTH_SHORT).show();

			int itemsCount = db.getItemsCount();
			TextView TotalItems = context.findViewById(R.id.textViewTotalItemsCount);
			TotalItems.setText(String.valueOf(itemsCount));
		});

        return  row;
    }

    public Object getItem(int position) {
        return position;
    }

	public long getItemId(int position) {
		return position;
	}

	public int getCount() {
        return items.size();
    }

	// Method to display the edit popup for an item
	public void editPopup(final int positionPopup) {
		LayoutInflater inflater = context.getLayoutInflater();
		View layout = inflater.inflate(R.layout.edit_item_popup, context.findViewById(R.id.popup_element));

		// Initialize popup window with custom size and position
		popwindow = new PopupWindow(layout, 800, 1000, true);
		popwindow.showAtLocation(layout, Gravity.CENTER, 0, 0);

		// Retrieve input fields and populate them with current item details
		final EditText editItemDesc = layout.findViewById(R.id.editTextItemDescriptionPopup);
		final EditText editItemQty = layout.findViewById(R.id.editTextItemQtyPopup);
		final EditText editItemUnit = layout.findViewById(R.id.editTextItemUnitPopup);

		editItemDesc.setText(items.get(positionPopup).getDesc());
		editItemQty.setText(items.get(positionPopup).getQty());
		editItemUnit.setText(items.get(positionPopup).getUnit());

		// Initialize save and cancel buttons in the popup
		Button save = layout.findViewById(R.id.editSaveButton);
		Button cancel = layout.findViewById(R.id.editCancelButton);

		// Save button updates the item in the database and UI
		save.setOnClickListener(view -> {
			String itemDesc = editItemDesc.getText().toString();
			String itemQty = editItemQty.getText().toString();
			String itemUnit = editItemUnit.getText().toString();

			// Update the item details
			Item item = items.get(positionPopup);
			item.setDesc(itemDesc);
			item.setQty(itemQty);
			item.setUnit(itemUnit);

			db.updateItem(item);
			items = (ArrayList<Item>) db.getAllItems();
			notifyDataSetChanged();

			Toast.makeText(context, "Item Updated", Toast.LENGTH_SHORT).show();

			popwindow.dismiss();
		});
		// Cancel button closes the popup without saving
		cancel.setOnClickListener(view -> {
			Toast.makeText(context, "Action Canceled", Toast.LENGTH_SHORT).show();
			popwindow.dismiss();
		});
	}

}
