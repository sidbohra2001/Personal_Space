package com.sid.project.personal_space.fragment;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.reflect.TypeToken;
import com.sid.project.personal_space.R;
import com.sid.project.personal_space.cache.CacheManager;
import com.sid.project.personal_space.model.User;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;

public class ProfileFragment extends Fragment {

    private static final String ARG_USER = "user";
    private User user;
    private Calendar selectedDate;
    private MaterialButton editProfileButton;
    private CacheManager cacheManager;

    TextInputEditText newNameView;
    TextInputEditText newEmailView;
    TextInputEditText newPhoneView;
    TextInputEditText newDobView;
    MaterialButton confirmButton;
    MaterialButton cancelButton;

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
        cacheManager = new CacheManager(requireContext());
        if (getArguments() != null) {
            user = (User) getArguments().getSerializable(ARG_USER);
            List<User> userCaches = cacheManager.getData("user_data", new TypeToken<List<User>>() {}.getType());
            user = userCaches.stream().filter(x -> x.getUserId().equals(user.getUserId())).findFirst().orElse(null);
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
        editProfileButton = view.findViewById(R.id.edit_profile_button);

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

        editProfileButton.setOnClickListener((x) -> handleEditProfileDialog());

        return view;
    }

    private void handleEditProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext(), R.style.CustomAlertDialog);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_edit_profile, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();

        //Initialize
        newNameView = dialogView.findViewById(R.id.edit_username);
        newEmailView = dialogView.findViewById(R.id.edit_email);
        newPhoneView = dialogView.findViewById(R.id.edit_mobile);
        newDobView = dialogView.findViewById(R.id.edit_dob);
        confirmButton = dialogView.findViewById(R.id.confirm_button);
        cancelButton = dialogView.findViewById(R.id.cancel_button);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);

        newNameView.setText(user.getName());
        newEmailView.setText(user.getEmail());
        newPhoneView.setText(user.getMobile());
        newDobView.setText(sdf.format(user.getDob()));

        newDobView.setOnClickListener(v -> {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    requireContext(),
                    (view, year1, monthOfYear, dayOfMonth) -> {
                        selectedDate = Calendar.getInstance();
                        selectedDate.set(year1, monthOfYear, dayOfMonth);
                        newDobView.setText(sdf.format(selectedDate.getTime()));
                    },
                    year, month, day);
            datePickerDialog.show();
        });

        confirmButton.setOnClickListener(v -> confirmChanges());
        cancelButton.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void confirmChanges() {
        if(null != newNameView.getText() && newNameView.getText().toString().trim().isEmpty()) newNameView.setText(user.getName());
        if(null != newEmailView.getText() && newEmailView.getText().toString().trim().isEmpty()) newEmailView.setText(user.getEmail());
        if(null != newPhoneView.getText() && newPhoneView.getText().toString().trim().isEmpty()) newPhoneView.setText(user.getMobile());
        if(null != newDobView.getText() && newDobView.getText().toString().trim().isEmpty()) newDobView.setText(String.valueOf(user.getDob()));

        String name = newNameView.getText().toString().trim();
        String email = newEmailView.getText().toString().trim();
        String mobile = newPhoneView.getText().toString().trim();
        String dob = newDobView.getText().toString().trim();

        if(LocalDate.parse(dob, DateTimeFormatter.ofPattern("dd/MM/yyyy")).isAfter(LocalDate.now().minusYears(18))) {
            Toast.makeText(requireContext(), "You must be 18+ to use this app", Toast.LENGTH_SHORT).show();
            return;
        }

        if(!email.matches("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")) {
            newEmailView.setError("Email should follow format xyx@yyy.zzz");
            newEmailView.requestFocus();
            return;
        }

        if(!mobile.matches("\\d{10}")) {
            newPhoneView.setError("Mobile number should be 10 digits");
            newPhoneView.requestFocus();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(requireContext());
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                User updatedUser;
                try {
                    updatedUser = new User(user.getUserId(), name, email, mobile, new SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(dob));
                } catch (ParseException e) {
                    updatedUser = new User(user.getUserId(), name, email, mobile, user.getDob());
                }
                updateProfile(updatedUser);

            }

        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Authenticate Changes")
                .setDescription("Do you confirm the changes?")
                .setNegativeButtonText("Cancel")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void updateProfile(User updatedUser) {
        List<User> userCaches = cacheManager.getData("user_data", new TypeToken<List<User>>() {}.getType());
        userCaches.removeIf(x -> x.getUserId().equals(updatedUser.getUserId()));
        userCaches.add(updatedUser);
        cacheManager.saveData("user_data", userCaches);

        List<String> userEmailsCache = cacheManager.getData("users_email_cache", new TypeToken<List<String>>() {}.getType());
        userEmailsCache.removeIf(x -> x.equals(updatedUser.getEmail()));
        userEmailsCache.add(updatedUser.getEmail());
        cacheManager.saveData("users_email_cache", userEmailsCache);

        requireActivity().recreate();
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
