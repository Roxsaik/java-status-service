"""Check release detection over HTTP. Needs Python 3.9+ only."""
import json
import sys
import time
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import urlopen


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def request(route, code):
    try:
        response = urlopen(base + route, timeout=4)
    except HTTPError as exc:
        response = exc
    with response:
        require(response.status == code, f"{route} returned {response.status}, expected {code}")
        require(response.headers.get_content_type() == "application/json", "Expected JSON")
        data = json.load(response)
        print(f"GET {route} -> {response.status}", json.dumps(data, sort_keys=True))
        return data


def check_release():
    for trial in range(30):
        try:
            root = request("/", 200)
            break
        except (URLError, ConnectionError, TimeoutError):
            if trial == 29:
                raise
            time.sleep(1)
    require(root["service"] == "java-status-service", "Wrong service")
    require(root["version"] == "1.1.0", "Unexpected release")
    require(root["status"] == "UP", "Service is down")
    timestamp = datetime.fromisoformat(root["timestamp"].replace("Z", "+00:00"))
    require(abs((datetime.now(timezone.utc) - timestamp).total_seconds()) < 90, "Stale response")

    old = request("/health?expected=1.0.0", 409)
    require(old == {"error": "VERSION_MISMATCH", "actual": root["version"]}, "Missing mismatch")
    current = request("/health?expected=" + root["version"], 200)
    for field in ("version", "service", "status"):
        require(current[field] == root[field], f"Inconsistent {field}")


if __name__ == "__main__":
    base = sys.argv[1].rstrip("/") if len(sys.argv) > 1 else "http://127.0.0.1:8080"
    suite = ET.Element("testsuite", name="api", tests="1", failures="0", errors="0")
    case = ET.SubElement(suite, "testcase", classname="api", name="verify_release")
    start = time.monotonic()
    try:
        check_release()
        print("PASS verify_release")
    except Exception as exc:
        suite.set("failures", "1")
        ET.SubElement(case, "failure", message=str(exc))
        raise
    finally:
        case.set("time", f"{time.monotonic() - start:.3f}")
        Path("reports").mkdir(exist_ok=True)
        ET.ElementTree(suite).write("reports/e2e.xml", encoding="utf-8", xml_declaration=True)
