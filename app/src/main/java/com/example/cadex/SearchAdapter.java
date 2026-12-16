package com.example.cadex;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public class SearchAdapter extends ArrayAdapter<String> {

    private final Context context;
    private final List<String> items;

    public SearchAdapter(Context context, List<String> items) {
        super(context, android.R.layout.simple_list_item_1, items);
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(20, 10, 20, 10);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(40, 36, 40, 36);
        card.setBackgroundResource(R.drawable.edittext_bg);
        card.setElevation(6f);

        TextView text = new TextView(context);

        String item = items.get(position);
        text.setText(item);
        text.setTextColor(Color.BLACK);
        text.setTextSize(16f);
        text.setMaxLines(3);

        card.addView(text);
        container.addView(card);

        return container;
    }
}