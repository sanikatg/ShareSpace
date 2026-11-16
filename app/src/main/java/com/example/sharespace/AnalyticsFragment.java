package com.example.sharespace;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.progressindicator.LinearProgressIndicator;

public class AnalyticsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);

        // Dummy workload numbers (later: calculated from TASKS)
        String[] names = {"Sanika", "Rahul", "Priya"};
        int[] counts = {8, 5, 7};
        int max = 8;

        LinearLayout list = view.findViewById(R.id.workloadList);
        for (int i = 0; i < names.length; i++) {
            View row = inflater.inflate(R.layout.item_workload, list, false);

            ((TextView) row.findViewById(R.id.tvName)).setText(names[i]);
            ((TextView) row.findViewById(R.id.tvCount)).setText(counts[i] + " tasks");

            LinearProgressIndicator bar = row.findViewById(R.id.progress);
            bar.setProgress(counts[i] * 100 / max);

            // FairWork highlight: Rahul has the lightest load
            if (names[i].equals("Rahul")) {
                bar.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.accent));
            }
            list.addView(row);
        }

        return view;
    }
}