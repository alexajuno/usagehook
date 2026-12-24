package io.github.alexajuno.usagehook;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import java.net.URI;
import java.net.URISyntaxException;

final class Config {
  static final int[] MINUTES = {15, 60, 360, 1440};
  static final int SHORTEST = 15;

  String address;
  String secret;
  String device;
  int minutes;
  boolean wifiOnly;

  static Config of(Context context) {
    SharedPreferences saved = saved(context);
    Config config = new Config();
    config.address = saved.getString("address", "");
    config.secret = saved.getString("secret", "");
    config.device = saved.getString("device", Build.MODEL);
    config.minutes = saved.getInt("minutes", 60);
    config.wifiOnly = saved.getBoolean("wifi_only", false);
    return config;
  }

  void save(Context context) {
    if (!address.equals(of(context).address)) {
      State.of(context).forget();
    }
    saved(context).edit()
        .putString("address", address)
        .putString("secret", secret)
        .putString("device", device.isEmpty() ? Build.MODEL : device)
        .putInt("minutes", minutes)
        .putBoolean("wifi_only", wifiOnly)
        .commit();
    SendJob.schedule(context);
  }

  boolean hasAddress() {
    return !address.isEmpty();
  }

  static boolean isAddress(String text) {
    try {
      URI uri = new URI(text);
      return uri.getHost() != null && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
    } catch (URISyntaxException wrong) {
      return false;
    }
  }

  static boolean isSecret(String text) {
    return text.chars().allMatch(c -> c > ' ' && c < 127);
  }

  private static SharedPreferences saved(Context context) {
    return context.getSharedPreferences("config", Context.MODE_PRIVATE);
  }

  private Config() {}
}
