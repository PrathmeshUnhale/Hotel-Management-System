package com.example.hotelmanagement.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.widget.AppCompatSpinner;

import java.util.List;

/**
 * A custom spinner with simplified item selection listener
 */
public class FilterSpinner extends AppCompatSpinner {

    private OnItemSelectedListener itemSelectedListener;

    public FilterSpinner(Context context) {
        super(context);
        setup();
    }

    public FilterSpinner(Context context, AttributeSet attrs) {
        super(context, attrs);
        setup();
    }

    public FilterSpinner(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setup();
    }

    private void setup() {
        // Set up the default adapter selection listener
        super.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (itemSelectedListener != null) {
                    itemSelectedListener.onItemSelected(view, position, id, getSelectedItem().toString());
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }

    /**
     * Set items for the spinner
     * @param items List of items to display
     */
    public void setItems(List<String> items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_spinner_item,
                items
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        setAdapter(adapter);
    }

    /**
     * Simplified interface for item selection
     */
    public interface OnItemSelectedListener {
        boolean onItemSelected(View view, int position, long id, String item);
    }

    /**
     * Set the item selected listener
     * @param listener Listener to call when an item is selected
     */
    public void setOnItemSelectedListener(OnItemSelectedListener listener) {
        this.itemSelectedListener = listener;
    }

    /**
     * Set the selected item by index
     * @param index Index of the item to select
     */
    public void setSelectedIndex(int index) {
        if (index >= 0 && index < getCount()) {
            setSelection(index);
        }
    }

    /**
     * Find position of an item by its text
     * @param text The text to find
     * @return The position of the text in the spinner, or -1 if not found
     */
    public int findPositionByText(String text) {
        if (text == null || getAdapter() == null) {
            return -1;
        }
        
        for (int i = 0; i < getAdapter().getCount(); i++) {
            String item = getAdapter().getItem(i).toString();
            if (text.equalsIgnoreCase(item)) {
                return i;
            }
        }
        
        return -1;
    }
} 