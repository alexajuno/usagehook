package io.github.alexajuno.usagehook;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.os.Process;
import android.util.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

final class Usage {
  final byte[] json;
  final long next;

  static boolean allowed(Context context) {
    AppOpsManager ops = context.getSystemService(AppOpsManager.class);
    return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.getPackageName())
        == AppOpsManager.MODE_ALLOWED;
  }

  static Usage between(Context context, String device, long since, long now) throws IOException {
    UsageEvents events = context.getSystemService(UsageStatsManager.class).queryEvents(since, now);
    if (events == null) {
      throw new IOException("the phone has not been unlocked since it started");
    }
    long next = since;
    ByteArrayOutputStream json = new ByteArrayOutputStream();
    try (JsonWriter out = new JsonWriter(new OutputStreamWriter(json, StandardCharsets.UTF_8))) {
      out.beginObject().name("device").value(device).name("sent").value(now).name("events").beginArray();
      UsageEvents.Event event = new UsageEvents.Event();
      while (events.getNextEvent(event)) {
        String type = typeOf(event.getEventType());
        if (type != null) {
          out.beginObject().name("time").value(event.getTimeStamp()).name("type").value(type)
              .name("app").value(event.getPackageName()).endObject();
          next = Math.max(next, event.getTimeStamp() + 1);
        }
      }
      out.endArray().endObject();
    }
    return new Usage(json.toByteArray(), next);
  }

  private static String typeOf(int type) {
    switch (type) {
      case UsageEvents.Event.ACTIVITY_RESUMED: return "ACTIVITY_RESUMED";
      case UsageEvents.Event.ACTIVITY_PAUSED: return "ACTIVITY_PAUSED";
      case UsageEvents.Event.USER_INTERACTION: return "USER_INTERACTION";
      case UsageEvents.Event.SCREEN_INTERACTIVE: return "SCREEN_INTERACTIVE";
      case UsageEvents.Event.SCREEN_NON_INTERACTIVE: return "SCREEN_NON_INTERACTIVE";
      case UsageEvents.Event.KEYGUARD_SHOWN: return "KEYGUARD_SHOWN";
      case UsageEvents.Event.KEYGUARD_HIDDEN: return "KEYGUARD_HIDDEN";
      case UsageEvents.Event.DEVICE_SHUTDOWN: return "DEVICE_SHUTDOWN";
      case UsageEvents.Event.DEVICE_STARTUP: return "DEVICE_STARTUP";
      default: return null;
    }
  }

  private Usage(byte[] json, long next) {
    this.json = json;
    this.next = next;
  }
}
