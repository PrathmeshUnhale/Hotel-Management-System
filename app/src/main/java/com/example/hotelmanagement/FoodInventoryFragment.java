package com.example.hotelmanagement;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class FoodInventoryFragment extends Fragment {
    private ListView listViewInventory;
    private EditText editItemName, editQuantity, editUnit;
    private Button btnAddItem;
    private List<HashMap<String, String>> inventoryList;
    private SimpleAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_food_inventory, container, false);
        
        // Initialize views
        listViewInventory = view.findViewById(R.id.listViewInventory);
        editItemName = view.findViewById(R.id.editItemName);
        editQuantity = view.findViewById(R.id.editQuantity);
        editUnit = view.findViewById(R.id.editUnit);
        btnAddItem = view.findViewById(R.id.btnAddItem);
        
        // Setup inventory list
        setupInventoryList();
        
        // Setup button click listener
        btnAddItem.setOnClickListener(v -> addInventoryItem());
        
        return view;
    }
    
    private void setupInventoryList() {
        inventoryList = new ArrayList<>();
        
        // Add sample data
        addSampleData();
        
        // Create adapter
        adapter = new SimpleAdapter(
                requireContext(),
                inventoryList,
                R.layout.item_inventory,
                new String[]{"name", "quantity", "unit"},
                new int[]{R.id.textItemName, R.id.textQuantity, R.id.textUnit}
        );
        
        listViewInventory.setAdapter(adapter);
    }
    
    private void addSampleData() {
        // Add some sample inventory items
        HashMap<String, String> item1 = new HashMap<>();
        item1.put("name", "Rice");
        item1.put("quantity", "50");
        item1.put("unit", "kg");
        inventoryList.add(item1);
        
        HashMap<String, String> item2 = new HashMap<>();
        item2.put("name", "Flour");
        item2.put("quantity", "30");
        item2.put("unit", "kg");
        inventoryList.add(item2);
        
        HashMap<String, String> item3 = new HashMap<>();
        item3.put("name", "Sugar");
        item3.put("quantity", "20");
        item3.put("unit", "kg");
        inventoryList.add(item3);
    }
    
    private void addInventoryItem() {
        String name = editItemName.getText().toString().trim();
        String quantity = editQuantity.getText().toString().trim();
        String unit = editUnit.getText().toString().trim();
        
        if (name.isEmpty() || quantity.isEmpty() || unit.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create new item
        HashMap<String, String> newItem = new HashMap<>();
        newItem.put("name", name);
        newItem.put("quantity", quantity);
        newItem.put("unit", unit);
        
        // Add to list and update adapter
        inventoryList.add(newItem);
        adapter.notifyDataSetChanged();
        
        // Clear input fields
        editItemName.setText("");
        editQuantity.setText("");
        editUnit.setText("");
        
        Toast.makeText(requireContext(), "Item added to inventory", Toast.LENGTH_SHORT).show();
    }
}
