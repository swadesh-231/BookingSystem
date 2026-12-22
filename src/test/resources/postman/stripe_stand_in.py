import json
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qsl, urlparse

sessions = {}
refunds = {}
answers = {}


class StripeStandIn(BaseHTTPRequestHandler):

    def do_GET(self):
        url = urlparse(self.path)
        if url.path == "/v1/refunds":
            payment_intent = dict(parse_qsl(url.query)).get("payment_intent")
            self.answer({"object": "list", "data": refunds.get(payment_intent, [])})
        else:
            self.answer_session(url.path.split("/")[4])

    def do_POST(self):
        length = int(self.headers.get("Content-Length") or 0)
        form = dict(parse_qsl(self.rfile.read(length).decode()))
        key = self.headers.get("Idempotency-Key")
        if key not in answers:
            answers[key] = self.create(form)
        self.answer(answers[key])

    def create(self, form):
        if self.path == "/v1/checkout/sessions":
            session_id = f"cs_test_{len(sessions) + 1}"
            sessions[session_id] = {
                "id": session_id,
                "object": "checkout.session",
                "status": "open",
                "payment_status": "unpaid",
                "url": f"https://checkout.stripe.com/c/pay/{session_id}",
                "client_reference_id": form["client_reference_id"],
            }
            return sessions[session_id]
        if self.path == "/v1/refunds":
            refund = {"id": f"re_{len(refunds) + 1}", "object": "refund", "status": "succeeded"}
            refunds.setdefault(form["payment_intent"], []).append(refund)
            return refund
        session = sessions[self.path.split("/")[4]]
        session["status"] = "expired"
        return session

    def answer_session(self, session_id):
        if session_id in sessions:
            self.answer(sessions[session_id])
        else:
            self.answer({"error": {"type": "invalid_request_error"}}, 404)

    def answer(self, body, status=200):
        content = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(content)))
        self.end_headers()
        self.wfile.write(content)


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 12111
    ThreadingHTTPServer(("127.0.0.1", port), StripeStandIn).serve_forever()
