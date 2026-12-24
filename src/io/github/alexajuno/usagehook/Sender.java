package io.github.alexajuno.usagehook;

import android.content.Context;
import android.net.TrafficStats;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

final class Sender {
  private static final int CONNECT_MS = 20_000;
  private static final int READ_MS = 60_000;
  private static final int LONGEST_ANSWER = 64 * 1024;

  static synchronized void send(Context context) {
    Config config = Config.of(context);
    if (!config.hasAddress() || !Usage.allowed(context)) {
      return;
    }
    TrafficStats.setThreadStatsTag(1);
    State state = State.of(context);
    long now = System.currentTimeMillis();
    try {
      Usage usage = Usage.between(context, config.device, state.since(), now);
      HttpURLConnection connection = open(config);
      try {
        connection.setFixedLengthStreamingMode(usage.json.length);
        try (OutputStream out = connection.getOutputStream()) {
          out.write(usage.json);
        }
        int answer = connection.getResponseCode();
        if (answer / 100 == 2) {
          state.sent(now, asked(connection, usage.next));
        } else {
          state.refused(now, answer);
        }
      } finally {
        connection.disconnect();
      }
    } catch (IOException unreachable) {
      state.unreachable(now);
    }
  }

  private static HttpURLConnection open(Config config) throws IOException {
    HttpURLConnection connection = (HttpURLConnection) new URL(config.address).openConnection();
    connection.setRequestMethod("POST");
    connection.setDoOutput(true);
    connection.setConnectTimeout(CONNECT_MS);
    connection.setReadTimeout(READ_MS);
    connection.setInstanceFollowRedirects(false);
    connection.setRequestProperty("Content-Type", "application/json");
    connection.setRequestProperty("User-Agent", "usagehook");
    if (!config.secret.isEmpty()) {
      connection.setRequestProperty("Authorization", "Bearer " + config.secret);
    }
    return connection;
  }

  private static long asked(HttpURLConnection connection, long next) {
    try (InputStream in = connection.getInputStream()) {
      ByteArrayOutputStream text = new ByteArrayOutputStream();
      byte[] part = new byte[4096];
      for (int n = in.read(part); n != -1 && text.size() < LONGEST_ANSWER; n = in.read(part)) {
        text.write(part, 0, n);
      }
      return Math.max(0, new JSONObject(new String(text.toByteArray(), StandardCharsets.UTF_8)).optLong("since", next));
    } catch (IOException | JSONException noWish) {
      return next;
    }
  }

  private Sender() {}
}
