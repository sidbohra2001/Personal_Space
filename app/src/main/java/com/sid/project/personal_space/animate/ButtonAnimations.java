package com.sid.project.personal_space.animate;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.view.View;

import com.google.android.material.button.MaterialButton;

public class ButtonAnimations {
    public static void animateButtonClick(View view) {
        Context context = view.getContext();
        if (view instanceof MaterialButton button) {
            AnimatorSet animate = new AnimatorSet();
            AnimatorSet zoomOutButton = scaleButton(button, 0.9f, 0.9f);
            AnimatorSet zoomInButton = scaleButton(button, 1f, 1f);
            animate.play(zoomOutButton).before(zoomInButton);
            animate.start();
        }
    }

    private static AnimatorSet scaleButton(View view, float scaleX, float scaleY) {
        ObjectAnimator scaleXAnimator = ObjectAnimator.ofFloat(view, "scaleX", scaleX).setDuration(200);
        ObjectAnimator scaleYAnimator = ObjectAnimator.ofFloat(view, "scaleY", scaleY).setDuration(200);
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(scaleXAnimator, scaleYAnimator);
        return animatorSet;
    }
}
