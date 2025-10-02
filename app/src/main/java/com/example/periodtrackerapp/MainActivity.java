package com.example.periodtrackerapp;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    CalendarView calendarView;
    Button addCycleBtn;
    TextView tvPeriodInfo;

    FirebaseFirestore db;
    FirebaseAuth mAuth;
    String userId;

    Date cycleStartDate; // Period start
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        calendarView = findViewById(R.id.calendarView);
        addCycleBtn = findViewById(R.id.addCycleBtn);
        tvPeriodInfo = findViewById(R.id.tvMoods); // reuse TextView

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Anonymous login
        mAuth.signInAnonymously().addOnCompleteListener(task -> {
            if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                userId = mAuth.getCurrentUser().getUid();
                loadCycleFromFirestore();
            } else {
                Toast.makeText(this, "Firebase auth failed", Toast.LENGTH_SHORT).show();
            }
        });

        addCycleBtn.setOnClickListener(v -> addCycle());

        // Calendar click
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            Calendar clickedCal = Calendar.getInstance();
            clickedCal.set(year, month, dayOfMonth, 0, 0, 0);
            clickedCal.set(Calendar.MILLISECOND, 0);
            Date clickedDate = clickedCal.getTime();
            showPeriodInfo(clickedDate);
        });
    }

    private void addCycle() {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(calendarView.getDate());
        cal.set(Calendar.HOUR_OF_DAY,0); cal.set(Calendar.MINUTE,0);
        cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0);
        cycleStartDate = cal.getTime();

        Calendar nextCycle = Calendar.getInstance();
        nextCycle.setTime(cycleStartDate);
        nextCycle.add(Calendar.DAY_OF_MONTH, 28);

        Map<String, Object> cycle = new HashMap<>();
        cycle.put("startDate", sdf.format(cycleStartDate));
        cycle.put("predictedNext", sdf.format(nextCycle.getTime()));

        db.collection("users").document(userId)
                .collection("cycles")
                .document(sdf.format(cycleStartDate)) // save by date
                .set(cycle)
                .addOnSuccessListener(d -> Toast.makeText(this,"Cycle added!",Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this,"Error:"+e.getMessage(),Toast.LENGTH_SHORT).show());

        showPeriodInfo(cycleStartDate);
    }

    private void loadCycleFromFirestore() {
        db.collection("users").document(userId).collection("cycles")
                .get().addOnSuccessListener(snapshot -> {
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String startDateStr = doc.getString("startDate");
                        if (startDateStr != null) {
                            try { cycleStartDate = sdf.parse(startDateStr); }
                            catch (Exception ignored) {}
                        }
                    }
                    showPeriodInfo(new Date(calendarView.getDate()));
                });
    }

    private void showPeriodInfo(Date clickedDate) {
        StringBuilder sb = new StringBuilder();

        if (cycleStartDate != null) {
            Calendar startCal = Calendar.getInstance();
            startCal.setTime(cycleStartDate);
            Calendar endCal = Calendar.getInstance();
            endCal.setTime(cycleStartDate);
            endCal.add(Calendar.DAY_OF_MONTH, 4); // 5 days

            if (!clickedDate.before(startCal.getTime()) && !clickedDate.after(endCal.getTime())) {
                sb.append("Period Day");
            } else {
                sb.append("No period");
            }
        } else {
            sb.append("No period set");
        }

        tvPeriodInfo.setText(sb.toString());
    }
}