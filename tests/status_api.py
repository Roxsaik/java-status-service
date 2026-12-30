import json
import os
import unittest
from datetime import datetime, timezone
from urllib.request import urlopen


class StatusApi(unittest.TestCase):
    def test_operator_reads_current_status(self):
        for route in ("/", "/health"):
            with self.subTest(route=route):
                with urlopen(os.environ["BASE_URL"] + route, timeout=5) as response:
                    self.assertEqual(response.status, 200)
                    self.assertEqual(response.headers.get_content_type(), "application/json")
                    payload = json.load(response)
                self.assertEqual(payload["service"], "java-status-service")
                self.assertEqual(payload["status"], "UP")
                self.assertEqual(payload["version"], "1.0.0")
                timestamp = datetime.fromisoformat(payload["timestamp"].replace("Z", "+00:00"))
                self.assertLess(abs((datetime.now(timezone.utc) - timestamp).total_seconds()), 60)


if __name__ == "__main__":
    unittest.main(verbosity=2)