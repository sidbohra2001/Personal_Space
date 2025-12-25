package com.sid.project.personal_space.fragment;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.sid.project.personal_space.R;
import com.sid.project.personal_space.model.User;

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

        if (user != null) {
            userIdTextView.setText(user.getUserId());
            usernameTextView.setText(user.getName());
            emailTextView.setText(user.getEmail());
            mobileTextView.setText(user.getMobile());
        }

        return view;
    }
}
