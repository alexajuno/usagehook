import hmac
import json
import os
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from threading import Lock

FILE = os.environ.get("EVENTS", "events.jsonl")
SECRET = os.environ.get("SECRET", "")
LARGEST = 32 * 1024 * 1024
writing = Lock()


def key(event):
    return event["device"], event["time"], event["type"], event["app"]


def kept():
    if not os.path.exists(FILE):
        return set()
    with open(FILE) as lines:
        return {key(json.loads(line)) for line in lines}


class Receiver(BaseHTTPRequestHandler):
    def do_POST(self):
        size = int(self.headers.get("Content-Length", 0))
        if SECRET and not hmac.compare_digest(self.headers.get("Authorization", "").encode(), f"Bearer {SECRET}".encode()):
            return self.answer(401)
        if size > LARGEST:
            return self.answer(413)
        try:
            sent = json.loads(self.rfile.read(size))
            events = [{"device": sent["device"], **event} for event in sent["events"]]
            with writing:
                seen = kept()
                fresh = [event for event in events if key(event) not in seen]
                with open(FILE, "a") as out:
                    out.writelines(json.dumps(event) + "\n" for event in fresh)
        except (ValueError, KeyError, TypeError):
            return self.answer(400)
        print(f"{sent['device']}: {len(fresh)} new events", flush=True)
        self.answer(204)

    def answer(self, status):
        self.send_response(status)
        self.send_header("Content-Length", "0")
        self.end_headers()

    def log_message(self, *args):
        pass


host, port = sys.argv[1] if len(sys.argv) > 1 else "127.0.0.1", int(sys.argv[2]) if len(sys.argv) > 2 else 8080
print(f"listening on http://{host}:{port}", flush=True)
ThreadingHTTPServer((host, port), Receiver).serve_forever()
