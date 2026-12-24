package io.github.alexajuno.usagehook;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public final class StatusScreen extends Activity {
  private TextView last;
  private TextView problem;
  private TextView address;
  private Button action;
  private Button settings;
  private final SharedPreferences.OnSharedPreferenceChangeListener changed = (saved, name) -> draw();
  private boolean sending;

  @Override
  protected void onCreate(Bundle saved) {
    super.onCreate(saved);
    Page page = new Page(this);
    last = page.text(0, 28, R.color.text);
    address = page.text(4, 15, R.color.muted);
    problem = page.text(12, 15, R.color.text);
    page.text(12, 15, R.color.muted).setText(R.string.about);
    action = page.primary(28);
    settings = page.quiet(8);
    settings.setText(R.string.settings);
    settings.setOnClickListener(this::openSettings);
    SendJob.schedule(this);
  }

  @Override
  protected void onResume() {
    super.onResume();
    State.of(this).watch(changed);
    draw();
  }

  @Override
  protected void onPause() {
    State.of(this).unwatch(changed);
    super.onPause();
  }

  private void draw() {
    Config config = Config.of(this);
    State state = State.of(this);
    boolean allowed = Usage.allowed(this);
    last.setText(state.sentAt() == 0 ? getString(R.string.never) : getString(R.string.sent, when(state.sentAt())));
    Page.show(address, config.hasAddress() ? config.address : null);
    Page.show(problem, problem(config, state, allowed));
    settings.setVisibility(config.hasAddress() ? View.VISIBLE : View.GONE);
    action.setEnabled(!sending);
    action.setAlpha(sending ? 0.6f : 1f);
    if (!config.hasAddress()) {
      act(R.string.set_up, this::openSettings);
    } else if (!allowed) {
      act(R.string.allow, pressed -> startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
    } else {
      act(sending ? R.string.sending : R.string.send, this::send);
    }
  }

  private void act(int label, View.OnClickListener pressed) {
    action.setText(label);
    action.setOnClickListener(pressed);
  }

  private String problem(Config config, State state, boolean allowed) {
    if (!config.hasAddress()) {
      return getString(R.string.no_address);
    }
    if (!allowed) {
      return getString(R.string.denied);
    }
    if (state.failedAt() == 0) {
      return null;
    }
    return state.refusedWith() == 0
        ? getString(R.string.unreachable, when(state.failedAt()))
        : getString(R.string.refused, state.refusedWith());
  }

  private void send(View pressed) {
    sending = true;
    draw();
    new Thread(() -> {
      Sender.send(this);
      runOnUiThread(() -> {
        sending = false;
        draw();
      });
    }).start();
  }

  private void openSettings(View pressed) {
    startActivity(new Intent(this, ConfigScreen.class));
  }

  private String when(long moment) {
    if (DateUtils.isToday(moment)) {
      return getString(R.string.at, DateUtils.formatDateTime(this, moment, DateUtils.FORMAT_SHOW_TIME));
    }
    return getString(R.string.on, DateUtils.formatDateTime(this, moment,
        DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH));
  }
}
