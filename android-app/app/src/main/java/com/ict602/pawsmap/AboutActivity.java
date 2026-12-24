package com.ict602.pawsmap;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class AboutActivity extends AppCompatActivity {

    private static final String GITHUB_URL =
            "https://github.com/yusyosuf/PawsMap";

    private LinearLayout teamContainer;

    // Development team information
    private final String[][] teamMembers = {

            {
                    "AHMAD ZARUL SYAFIQ BIN MOHAMAD ZAKI",
                    "2024284082"
            },

            {
                    "MUHAMMAD ARIF RUSYAIDI BIN ROSLAN",
                    "2024420384"
            },

            {
                    "MUHAMMAD SYAKIRIN BIN AMBRAN",
                    "2025156711"
            },

            {
                    "MUHAMMAD YUS HAFIZI BIN YOSUF",
                    "2024245088"
            }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_about);

        // Handle system bars
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Back button
        findViewById(R.id.btnBackAbout)
                .setOnClickListener(v -> finish());

        // Team members
        teamContainer = findViewById(
                R.id.teamContainer
        );

        displayTeamMembers();

        // GitHub button
        findViewById(R.id.btnGithub)
                .setOnClickListener(v -> openGithub());

    }

    // Display development team
    private void displayTeamMembers() {

        teamContainer.removeAllViews();

        for (int i = 0; i < teamMembers.length; i++) {

            View memberView = getLayoutInflater()
                    .inflate(
                            R.layout.item_team_member,
                            teamContainer,
                            false
                    );

            TextView number =
                    memberView.findViewById(
                            R.id.tvMemberNumber
                    );

            TextView name =
                    memberView.findViewById(
                            R.id.tvMemberName
                    );

            TextView studentId =
                    memberView.findViewById(
                            R.id.tvStudentId
                    );

            number.setText(
                    String.format(
                            Locale.US,
                            "%02d",
                            i + 1
                    )
            );

            name.setText(teamMembers[i][0]);

            studentId.setText(
                    "Student ID: " + teamMembers[i][1]
            );

            teamContainer.addView(memberView);
        }
    }

    // Open GitHub repository
    private void openGithub() {

        try {

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(GITHUB_URL)
            );

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "Unable to open the website.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}