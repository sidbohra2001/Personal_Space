package com.sid.project.personal_space.fragment;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.sid.project.personal_space.R;
import com.sid.project.personal_space.model.User;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private static final String ARG_USER = "user";
    private User user;

    public ProfileFragment() {
        // Required empty public constructor
    }

    public static ProfileFragment newInstance(User user) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_USER, user);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            user = (User) getArguments().getSerializable(ARG_USER);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        TextView userIdTextView = view.findViewById(R.id.profile_user_id);
        TextView usernameTextView = view.findViewById(R.id.profile_username);
        TextView emailTextView = view.findViewById(R.id.profile_email);
        TextView mobileTextView = view.findViewById(R.id.profile_mobile);
        TextView dobTextView = view.findViewById(R.id.profile_dob);
        TextView ageTextView = view.findViewById(R.id.profile_age);

        if (user != null) {
            userIdTextView.setText(user.getUserId());
            usernameTextView.setText(user.getName());
            emailTextView.setText(user.getEmail());
            mobileTextView.setText(user.getMobile());

            if (user.getDob() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                dobTextView.setText(sdf.format(user.getDob()));
                ageTextView.setText(getAge(user.getDob()));
            }
        }

        return view;
    }

    private String getAge(Date dob) {
        Calendar dobCal = Calendar.getInstance();
        dobCal.setTime(dob);
        Calendar today = Calendar.getInstance();
        int years = today.get(Calendar.YEAR) - dobCal.get(Calendar.YEAR);
        int months = today.get(Calendar.MONTH) - dobCal.get(Calendar.MONTH);
        int days = today.get(Calendar.DAY_OF_MONTH) - dobCal.get(Calendar.DAY_OF_MONTH);
        if (months < 0 || (months == 0 && days < 0)) {
            years--;
            months = (months + 12) % 12;
        }
        if (days < 0) {
            // Adjust months and days
            Calendar lastMonth = (Calendar) today.clone();
            lastMonth.add(Calendar.MONTH, -1);
            days = lastMonth.getActualMaximum(Calendar.DAY_OF_MONTH) - dobCal.get(Calendar.DAY_OF_MONTH) + today.get(Calendar.DAY_OF_MONTH);
            months--;
        }
        return years + " Years, " + months + " Months, " + days + " Days";
    }
}
