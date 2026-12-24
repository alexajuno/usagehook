package io.github.alexajuno.usagehook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class Setup extends BroadcastReceiver {
  @Override
  public void onReceive(Context context, Intent intent) {
    Config config = Config.of(context);
    if (intent.hasExtra("address")) {
      config.address = text(intent, "address");
    }
    if (intent.hasExtra("secret")) {
      config.secret = text(intent, "secret");
    }
    if (intent.hasExtra("device")) {
      config.device = text(intent, "device");
    }
    config.minutes = intent.getIntExtra("minutes", config.minutes);
    config.wifiOnly = intent.getBooleanExtra("wifi_only", config.wifiOnly);
    String wrong = wrong(config);
    if (wrong == null) {
      config.save(context);
    }
    if (isOrderedBroadcast()) {
      setResultData(wrong == null ? "saved" : wrong);
    }
  }

  private static String wrong(Config config) {
    if (config.hasAddress() && !Config.isAddress(config.address)) {
      return "address has to start with https:// or http:// and name a host";
    }
    if (!Config.isSecret(config.secret)) {
      return "secret has to be plain letters, digits and signs, with no spaces";
    }
    if (config.minutes < Config.SHORTEST) {
      return "minutes has to be " + Config.SHORTEST + " or more";
    }
    return null;
  }

  private static String text(Intent intent, String name) {
    String text = intent.getStringExtra(name);
    return text == null ? "" : text.trim();
  }
}
