package io.github.alexajuno.usagehook;

import android.content.Context;
import android.content.SharedPreferences;

final class State {
  private final SharedPreferences saved;

  static State of(Context context) {
    return new State(context.getSharedPreferences("state", Context.MODE_PRIVATE));
  }

  long since() {
    return saved.getLong("since", 0);
  }

  long sentAt() {
    return saved.getLong("sent_at", 0);
  }

  long failedAt() {
    return saved.getLong("failed_at", 0);
  }

  int refusedWith() {
    return saved.getInt("refused_with", 0);
  }

  void sent(long at, long since) {
    saved.edit().putLong("sent_at", at).putLong("since", since).remove("failed_at").remove("refused_with").commit();
  }

  void refused(long at, int answer) {
    saved.edit().putLong("failed_at", at).putInt("refused_with", answer).commit();
  }

  void unreachable(long at) {
    saved.edit().putLong("failed_at", at).remove("refused_with").commit();
  }

  void forget() {
    saved.edit().clear().commit();
  }

  void watch(SharedPreferences.OnSharedPreferenceChangeListener changed) {
    saved.registerOnSharedPreferenceChangeListener(changed);
  }

  void unwatch(SharedPreferences.OnSharedPreferenceChangeListener changed) {
    saved.unregisterOnSharedPreferenceChangeListener(changed);
  }

  private State(SharedPreferences saved) {
    this.saved = saved;
  }
}
