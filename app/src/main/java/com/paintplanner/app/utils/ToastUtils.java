package com.paintplanner.app.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.paintplanner.app.R;

public class ToastUtils {

    public static void show(Context context, String message) {
        if (context == null) return;
        
        try {
            LayoutInflater inflater = LayoutInflater.from(context);
            View layout = inflater.inflate(R.layout.layout_custom_toast, null);

            TextView text = layout.findViewById(R.id.toast_text);
            text.setText(message);
            
            // Show icon for "sent" or "success" messages
            android.widget.ImageView icon = layout.findViewById(R.id.toast_icon);
            if (message.toLowerCase().contains("sent") || message.toLowerCase().contains("success")) {
                icon.setImageResource(R.drawable.ic_check_circle);
                icon.setVisibility(View.VISIBLE);
            }

            Toast toast = new Toast(context.getApplicationContext());
            toast.setDuration(Toast.LENGTH_SHORT);
            toast.setGravity(android.view.Gravity.BOTTOM, 0, 100);
            toast.setView(layout);
            toast.show();
        } catch (Exception e) {
            // Fallback to standard toast if custom one fails
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        }
    }
}
