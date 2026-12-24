package io.github.alexajuno.usagehook;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Page {
  private final Activity activity;
  private final LinearLayout column;

  Page(Activity activity) {
    this.activity = activity;
    column = new LinearLayout(activity);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setGravity(Gravity.CENTER_VERTICAL);
    column.setPadding(dp(24), dp(24), dp(24), dp(24));
    ScrollView scroll = new ScrollView(activity);
    scroll.setFillViewport(true);
    scroll.setFitsSystemWindows(true);
    scroll.addView(column);
    activity.setContentView(scroll);
  }

  <V extends View> V add(int gap, V view) {
    LinearLayout.LayoutParams place =
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    place.topMargin = dp(gap);
    column.addView(view, place);
    return view;
  }

  TextView text(int gap, int size, int color) {
    return add(gap, styled(new TextView(activity), size, color));
  }

  <T extends TextView> T styled(T view, int size, int color) {
    view.setTextSize(size);
    view.setTextColor(activity.getColor(color));
    view.setLineSpacing(0, 1.15f);
    return view;
  }

  Button primary(int gap) {
    Button button = new Button(activity);
    button.setAllCaps(false);
    button.setTextSize(16);
    button.setTextColor(0xffffffff);
    button.setBackgroundResource(R.drawable.button);
    button.setStateListAnimator(null);
    return add(gap, button);
  }

  Button quiet(int gap) {
    Button button = new Button(activity, null, android.R.attr.borderlessButtonStyle);
    button.setAllCaps(false);
    button.setTextSize(16);
    button.setTextColor(activity.getColor(R.color.muted));
    return add(gap, button);
  }

  static void show(TextView view, String text) {
    view.setText(text);
    view.setVisibility(text == null ? View.GONE : View.VISIBLE);
  }

  private int dp(int size) {
    return Math.round(size * activity.getResources().getDisplayMetrics().density);
  }
}
