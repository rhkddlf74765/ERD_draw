import json
from http.server import BaseHTTPRequestHandler, HTTPServer

class RealTimeHandler(BaseHTTPRequestHandler):
    def _set_headers(self):
        self.send_response(200)
        self.send_header('Content-type', 'application/json')
        self.send_header('Access-Control-Allow-Origin', '*')
        self.send_header('Access-Control-Allow-Methods', 'POST, OPTIONS')
        self.send_header('Access-Control-Allow-Headers', 'Content-Type')
        self.end_headers()

    def do_OPTIONS(self):
        self._set_headers()

    def do_POST(self):
        content_length = int(self.headers['Content-Length'])
        post_data = self.rfile.read(content_length)
        
        try:
            data = json.loads(post_data.decode('utf-8'))
            
            # 터미널 출력 형식
            time = data.get('timestamp', '')
            content = data.get('content', '')
            
            print(f"[{time}] 📥 수신됨: {content}")

            self._set_headers()
            self.wfile.write(json.dumps({"status": "received"}).encode())
            
        except Exception as e:
            print(f"❌ 에러: {e}")
            self.send_error(500)

if __name__ == "__main__":
    server_address = ('', 8000)
    httpd = HTTPServer(server_address, RealTimeHandler)
    print("🚀 실시간 서버 시작됨 (포트 8000)")
    print("사용자가 입력을 완료할 때마다 아래에 표시됩니다.\n")
    httpd.serve_forever()