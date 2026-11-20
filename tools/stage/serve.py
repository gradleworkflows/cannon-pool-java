#!/usr/bin/env python3
"""Cannon Pool Stage: serves the repo and saves scenes.   python3 tools/stage/serve.py [port]   then open http://localhost:8765/tools/stage/stage.html
Scenes live in tools/stage/scenes/*.json (the Save button writes there)."""
import http.server, json, os, re, sys, urllib.parse
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..')); SC = os.path.join(ROOT, 'tools', 'stage', 'scenes'); os.makedirs(SC, exist_ok=True)
def safe(n): return re.sub(r'[^A-Za-z0-9_\-]', '_', n or '') or 'scene'
class H(http.server.SimpleHTTPRequestHandler):
    def __init__(s, *a, **k): super().__init__(*a, directory=ROOT, **k)
    def log_message(s, *a): pass
    def send_json(s, o, code=200):
        b = json.dumps(o).encode(); s.send_response(code); s.send_header('Content-Type', 'application/json'); s.send_header('Content-Length', str(len(b))); s.end_headers(); s.wfile.write(b)
    def do_GET(s):
        u = urllib.parse.urlparse(s.path); q = urllib.parse.parse_qs(u.query)
        if u.path == '/api/list': return s.send_json(sorted(f[:-5] for f in os.listdir(SC) if f.endswith('.json')))
        if u.path == '/api/load':
            p = os.path.join(SC, safe(q.get('name', [''])[0]) + '.json')
            if not os.path.exists(p): return s.send_json({'error': 'no such scene'}, 404)
            return s.send_json(json.load(open(p)))
        return super().do_GET()
    def do_POST(s):
        u = urllib.parse.urlparse(s.path); q = urllib.parse.parse_qs(u.query)
        if u.path == '/api/save':
            n = int(s.headers.get('Content-Length', 0)); d = json.loads(s.rfile.read(n)); open(os.path.join(SC, safe(q.get('name', [''])[0]) + '.json'), 'w').write(json.dumps(d, indent=1)); return s.send_json({'ok': True})
        s.send_json({'error': 'bad'}, 404)
if __name__ == '__main__':
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8765
    print('Stage: http://localhost:%d/tools/stage/stage.html' % port); http.server.ThreadingHTTPServer(('127.0.0.1', port), H).serve_forever()
