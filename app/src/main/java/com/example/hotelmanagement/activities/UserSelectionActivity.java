package com.example.hotelmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.hotelmanagement.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;

public class UserSelectionActivity extends AppCompatActivity {

    private CardView cardCustomer, cardStaff;
    private Button btnCustomer, btnStaff;
    private ImageView imgLogo;
    private TextView tvWelcome, tvInstructions;
    private Handler animationHandler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_selection);

        // Initialize Firebase
        try {
            FirebaseApp.initializeApp(this);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Initialize views
        cardCustomer = findViewById(R.id.cardCustomer);
        cardStaff = findViewById(R.id.cardStaff);
        btnCustomer = findViewById(R.id.btnCustomer);
        btnStaff = findViewById(R.id.btnStaff);
        imgLogo = findViewById(R.id.imgLogo);
        tvWelcome = findViewById(R.id.tvWelcome);
        tvInstructions = findViewById(R.id.tvInstructions);
        
        // Hide elements initially
        imgLogo.setVisibility(View.INVISIBLE);
        tvWelcome.setVisibility(View.INVISIBLE);
        tvInstructions.setVisibility(View.INVISIBLE);
        cardCustomer.setVisibility(View.INVISIBLE);
        cardStaff.setVisibility(View.INVISIBLE);
        
        // Start the animation sequence
        startAnimationSequence();

        // Set click listeners
        btnCustomer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start MainNavigationActivity as customer
                Intent intent = new Intent(UserSelectionActivity.this, MainNavigationActivity.class);
                intent.putExtra("isCustomer", true);
                intent.putExtra("isAdmin", false);
                startActivity(intent);
            }
        });

        btnStaff.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start StaffLoginActivity instead of MainNavigationActivity
                Intent intent = new Intent(UserSelectionActivity.this, StaffLoginActivity.class);
                startActivity(intent);
            }
        });
    }
    
    private void startAnimationSequence() {
        // Load animations
        final Animation zoomIn = AnimationUtils.loadAnimation(this, R.anim.zoom_in);
        final Animation rotate = AnimationUtils.loadAnimation(this, R.anim.rotate);
        final Animation bounce = AnimationUtils.loadAnimation(this, R.anim.bounce);
        final Animation fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
        final Animation slideInLeft = AnimationUtils.loadAnimation(this, R.anim.slide_in_left);
        final Animation slideInRight = AnimationUtils.loadAnimation(this, R.anim.slide_in_right);
        
        // Set animation listeners
        zoomIn.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {
                imgLogo.setVisibility(View.VISIBLE);
            }

            @Override
            public void onAnimationEnd(Animation animation) {
                // Start rotation after zoom in completes
                imgLogo.startAnimation(rotate);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {}
        });
        
        rotate.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {}

            @Override
            public void onAnimationEnd(Animation animation) {
                // Start bounce after rotation completes
                imgLogo.startAnimation(bounce);
                
                // Show and animate the welcome text
                tvWelcome.setVisibility(View.VISIBLE);
                tvWelcome.startAnimation(fadeIn);
                
                // Schedule the next animation
                animationHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        tvInstructions.setVisibility(View.VISIBLE);
                        tvInstructions.startAnimation(fadeIn);
                    }
                }, 300);
                
                // Schedule showing the cards
                animationHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        cardCustomer.setVisibility(View.VISIBLE);
                        cardCustomer.startAnimation(slideInLeft);
                        
                        // Delay the second card slightly for better visual effect
                        animationHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                cardStaff.setVisibility(View.VISIBLE);
                                cardStaff.startAnimation(slideInRight);
                            }
                        }, 200);
                    }
                }, 800);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {}
        });
        
        // Start the sequence with zoom in
        imgLogo.startAnimation(zoomIn);
    }
} 