package io.github.alexajuno.usagehook;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

final class Choices extends LinearLayout {
  private int chosen;

  Choices(Context context, List<String> names, int chosen) {
    super(context);
    float density = getResources().getDisplayMetrics().density;
    for (int i = 0; i < names.size(); i++) {
      TextView choice = new TextView(context);
      choice.setText(names.get(i));
      choice.setTextSize(15);
      choice.setTextColor(context.getColorStateList(R.color.choice));
      choice.setBackgroundResource(R.drawable.choice);
      choice.setGravity(Gravity.CENTER);
      choice.setFocusable(true);
      LayoutParams place = new LayoutParams(0, Math.round(44 * density), 1);
      place.setMarginStart(i == 0 ? 0 : Math.round(6 * density));
      addView(choice, place);
      int index = i;
      choice.setOnClickListener(pressed -> choose(index));
    }
    choose(chosen);
  }

  int chosen() {
    return chosen;
  }

  private void choose(int index) {
    chosen = index;
    for (int i = 0; i < getChildCount(); i++) {
      getChildAt(i).setSelected(i == index);
    }
  }
}
