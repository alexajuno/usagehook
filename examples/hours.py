import json
import sys
from collections import defaultdict
from datetime import datetime

SCREEN_OFF = {"SCREEN_NON_INTERACTIVE", "KEYGUARD_SHOWN", "DEVICE_SHUTDOWN", "DEVICE_STARTUP"}


def stretches(events):
    app = start = None
    for event in sorted(events, key=lambda e: e["time"]):
        opened = event["type"] == "ACTIVITY_RESUMED"
        if opened and event["app"] == app:
            continue
        closed = event["type"] == "ACTIVITY_PAUSED" and event["app"] == app
        if app and (opened or closed or event["type"] in SCREEN_OFF):
            yield app, start, event["time"]
            app = None
        if opened:
            app, start = event["app"], event["time"]


with open(sys.argv[1] if len(sys.argv) > 1 else "events.jsonl") as lines:
    phones = defaultdict(list)
    for line in lines:
        event = json.loads(line)
        phones[event["device"]].append(event)

for device, events in phones.items():
    days = defaultdict(lambda: defaultdict(int))
    for app, start, end in stretches(events):
        days[datetime.fromtimestamp(start / 1000).date()][app] += end - start
    for day, apps in sorted(days.items()):
        print(f"\n{device}, {day}")
        for app, spent in sorted(apps.items(), key=lambda pair: -pair[1])[:10]:
            minutes = spent // 60_000
            print(f"  {minutes // 60}h {minutes % 60:02}m  {app}")
