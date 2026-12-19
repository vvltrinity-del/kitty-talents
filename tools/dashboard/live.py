"""Live view of a running Claude workflow swarm and the code it changes.

    python tools/dashboard/live.py [--repo ../KittyTalentsDMZ] [--wf <workflow transcript dir>] [--port 8765]

Open http://127.0.0.1:8765. It shows:
  * every agent in the newest workflow run: phase, status, and its tool calls as they happen;
  * a play-by-play of file changes in the repo: each time a file changes on disk, the diff of just that change;
  * the overall diff against git HEAD, per file.
Binds to localhost only. Reads files; writes nothing.
"""
import argparse, difflib, glob, json, os, subprocess, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse, parse_qs

HERE = os.path.dirname(os.path.abspath(__file__))
TEXT_EXT = {'.java', '.json', '.toml', '.gradle', '.properties', '.mcmeta', '.md', '.txt', '.lang', '.py', '.cfg', '.yml', '.yaml'}
MAX_EVENTS = 400


def git(repo, *args):
    r = subprocess.run(['git', '-C', repo, *args], capture_output=True, text=True, encoding='utf-8', errors='replace')
    return r.stdout


def newest_workflow_dir():
    root = os.path.join(os.path.expanduser('~'), '.claude', 'projects')
    dirs = glob.glob(os.path.join(root, '*', '*', 'subagents', 'workflows', 'wf_*'))
    return max(dirs, key=os.path.getmtime) if dirs else None


class RepoWatcher:
    """Polls the repo; whenever a text file's content changes, records the diff of that change."""

    def __init__(self, repo):
        self.repo = repo
        self.snap = {}      # path -> last seen text
        self.events = []    # newest last
        self.lock = threading.Lock()
        self.started = time.time()

    def files(self):
        out = git(self.repo, 'ls-files', '-m', '-o', '--exclude-standard')
        tracked_changed = [p for p in out.splitlines() if p]
        deleted = [p for p in git(self.repo, 'ls-files', '-d').splitlines() if p]
        return sorted(set(tracked_changed) | set(deleted)), set(deleted)

    def head_text(self, path):
        r = subprocess.run(['git', '-C', self.repo, 'show', f'HEAD:{path}'], capture_output=True)
        return r.stdout.decode('utf-8', 'replace') if r.returncode == 0 else ''

    def read(self, path):
        try:
            with open(os.path.join(self.repo, path), encoding='utf-8', errors='replace') as f:
                return f.read()
        except OSError:
            return ''

    def poll(self):
        changed, deleted = self.files()
        for path in changed:
            if os.path.splitext(path)[1].lower() not in TEXT_EXT and path not in deleted:
                try:
                    stamp = os.path.getmtime(os.path.join(self.repo, path))
                except OSError:
                    continue
                if self.snap.get(path) != stamp:
                    is_png = path.lower().endswith('.png')
                    self.add(path, 'image' if is_png else 'binary',
                             '' if is_png else '(binary file added or changed)', 0, 0)
                    self.snap[path] = stamp
                continue
            new = '' if path in deleted else self.read(path)
            old = self.snap.get(path)
            if old is None:
                old = self.head_text(path)
            if new == old:
                self.snap[path] = new
                continue
            diff = list(difflib.unified_diff(old.splitlines(), new.splitlines(), 'before', 'after', n=2, lineterm=''))[2:]
            add = sum(1 for l in diff if l.startswith('+'))
            rem = sum(1 for l in diff if l.startswith('-'))
            kind = 'deleted' if path in deleted else ('new' if not self.head_text(path) and path not in self.snap else 'edit')
            self.snap[path] = new
            self.add(path, kind, '\n'.join(diff[:400]), add, rem)

    def add(self, path, kind, diff, add, rem):
        with self.lock:
            self.events.append({'t': time.time(), 'file': path, 'kind': kind, 'diff': diff, 'add': add, 'rem': rem})
            del self.events[:-MAX_EVENTS]

    def run(self):
        # First pass seeds the snapshot with what is already changed, so it shows up once as "before the viewer started".
        while True:
            try:
                self.poll()
            except Exception as e:  # keep the viewer alive
                self.add('(viewer)', 'error', str(e), 0, 0)
            time.sleep(2)


SHORTEN = []  # (long path prefix, short name), filled in main()


def short(v, n=160):
    s = v if isinstance(v, str) else json.dumps(v, ensure_ascii=False)
    s = ' '.join(s.split())
    for long, name in SHORTEN:
        for variant in (long, long.replace('\\', '/'), long.replace('/', '\\')):
            s = s.replace(variant + '/', name + '/').replace(variant + '\\', name + '/').replace(variant, name)
    s = s.replace('cd ' + SHORTEN[0][1] + ' && ', '') if SHORTEN else s
    return s if len(s) <= n else s[:n - 1] + '…'


def describe_tool(name, inp):
    if not isinstance(inp, dict):
        return short(inp)
    for key in ('command', 'file_path', 'pattern', 'path', 'query', 'url', 'description'):
        if key in inp:
            extra = f"  ({short(inp.get('description'), 80)})" if key == 'command' and inp.get('description') else ''
            return short(inp[key]) + extra
    return short(inp)


def workflow_state(wf):
    if not wf or not os.path.isdir(wf):
        return {'dir': wf, 'agents': [], 'log': []}
    agents, order, log = {}, [], []
    jpath = os.path.join(wf, 'journal.jsonl')
    if os.path.exists(jpath):
        for line in open(jpath, encoding='utf-8', errors='replace'):
            try:
                e = json.loads(line)
            except ValueError:
                continue
            aid = e.get('agentId')
            if e.get('type') == 'started' and aid:
                agents[aid] = {'id': aid, 'label': e.get('label') or aid, 'phase': e.get('phase') or '', 'status': 'running', 'actions': []}
                order.append(aid)
            elif aid in agents and e.get('type') in ('completed', 'finished', 'result', 'done'):
                agents[aid]['status'] = 'done'
            elif aid in agents and e.get('type') in ('failed', 'error'):
                agents[aid]['status'] = 'failed'
            elif e.get('type') == 'log':
                log.append(e.get('message', ''))
    for path in glob.glob(os.path.join(wf, 'agent-*.jsonl')):
        aid = os.path.basename(path)[6:-6]
        a = agents.setdefault(aid, {'id': aid, 'label': aid, 'phase': '', 'status': 'running', 'actions': []})
        if aid not in order:
            order.append(aid)
        acts = []
        for line in open(path, encoding='utf-8', errors='replace'):
            if '"assistant"' not in line:
                continue
            try:
                e = json.loads(line)
            except ValueError:
                continue
            if e.get('type') != 'assistant':
                continue
            ts = e.get('timestamp', '')
            for c in (e.get('message') or {}).get('content') or []:
                if c.get('type') == 'tool_use':
                    name = c.get('name', '')
                    if name == 'StructuredOutput':
                        a['status'] = 'done'
                        acts.append({'ts': ts, 'tool': 'Result', 'what': 'returned its result'})
                    else:
                        acts.append({'ts': ts, 'tool': name, 'what': describe_tool(name, c.get('input'))})
                elif c.get('type') == 'text' and c.get('text', '').strip():
                    acts.append({'ts': ts, 'tool': 'Note', 'what': short(c['text'], 300)})
        a['actions'] = acts[-60:]
        a['count'] = len(acts)
        a['last'] = acts[-1]['ts'] if acts else ''
    return {'dir': wf, 'agents': [agents[i] for i in order], 'log': log[-30:]}


SKIP_DIRS = {'.git', '.gradle', 'build', 'run', 'libs', 'node_modules', 'src'}


def blender_processes():
    """Running blender.exe processes with their command lines (Windows), so the page can say what is rendering."""
    try:
        r = subprocess.run(['powershell', '-NoProfile', '-Command',
                            "Get-CimInstance Win32_Process -Filter \"Name='blender.exe'\" | "
                            "Select-Object ProcessId,CreationDate,CommandLine | ConvertTo-Json -Compress"],
                           capture_output=True, text=True, timeout=8)
        data = json.loads(r.stdout) if r.stdout.strip() else []
    except Exception:
        return []
    if isinstance(data, dict):
        data = [data]
    out = []
    for p in data:
        cmd = p.get('CommandLine') or ''
        tail = cmd.split(' -- ', 1)[1] if ' -- ' in cmd else ''
        script = ''
        for part in cmd.replace('"', ' ').split():
            if part.endswith('.py'):
                script = os.path.basename(part)
        out.append({'pid': p.get('ProcessId'), 'script': script, 'args': short(tail, 200)})
    return out


def blender_state(args):
    """Every PNG outside source folders (renders, galleries), newest first, plus running Blender jobs
    and the Blender commands agents issued."""
    renders = []
    for root, dirs, files in os.walk(args.repo):
        rel_root = os.path.relpath(root, args.repo)
        if rel_root == '.':
            dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
        for f in files:
            if f.lower().endswith('.png'):
                full = os.path.join(root, f)
                rel = os.path.relpath(full, args.repo).replace('\\', '/')
                try:
                    st = os.stat(full)
                except OSError:
                    continue
                parts = rel.split('/')
                group = parts[-2] if len(parts) > 1 else '.'
                if len(parts) > 2 and parts[-2].startswith('critic_'):
                    group = parts[-3] + ' · ' + parts[-2].replace('critic_', 'critic ')
                renders.append({'file': rel, 'name': f, 'group': group, 't': st.st_mtime, 'bytes': st.st_size})
    tex_root = os.path.join(args.repo, 'src', 'main', 'resources', 'assets')
    for root, _, files in os.walk(tex_root):
        if os.sep + 'race' not in root:
            continue
        for f in files:
            if f.lower().endswith('.png'):
                full = os.path.join(root, f)
                rel = os.path.relpath(full, args.repo).replace('\\', '/')
                st = os.stat(full)
                renders.append({'file': rel, 'name': f, 'group': 'texture · ' + os.path.basename(root),
                                't': st.st_mtime, 'bytes': st.st_size, 'texture': True})
    renders.sort(key=lambda r: -r['t'])
    wf = args.wf or newest_workflow_dir()
    cmds = []
    for a in workflow_state(wf)['agents']:
        for x in a['actions']:
            if x['tool'] == 'Bash' and 'blender' in x['what'].lower():
                cmds.append({'agent': a['label'], 'ts': x['ts'], 'what': x['what']})
    cmds.sort(key=lambda c: c['ts'], reverse=True)
    return {'now': time.time(), 'running': blender_processes(), 'commands': cmds[:15], 'renders': renders[:600]}


def make_handler(args, watcher):
    class H(BaseHTTPRequestHandler):
        def log_message(self, *a):
            pass

        def send(self, code, body, ctype):
            data = body.encode('utf-8') if isinstance(body, str) else body
            self.send_response(code)
            self.send_header('Content-Type', ctype)
            self.send_header('Cache-Control', 'no-store')
            self.end_headers()
            self.wfile.write(data)

        def do_GET(self):
            u = urlparse(self.path)
            if u.path == '/':
                return self.send(200, open(os.path.join(HERE, 'live.html'), encoding='utf-8').read(), 'text/html; charset=utf-8')
            if u.path == '/api/state':
                since = float(parse_qs(u.query).get('since', ['0'])[0] or 0)
                wf = args.wf or newest_workflow_dir()
                with watcher.lock:
                    events = [e for e in watcher.events if e['t'] > since]
                stat = []
                for line in git(args.repo, 'diff', 'HEAD', '--numstat').splitlines():
                    p = line.split('\t')
                    if len(p) == 3:
                        stat.append({'file': p[2], 'add': p[0], 'rem': p[1]})
                for p in git(args.repo, 'ls-files', '-o', '--exclude-standard').splitlines():
                    stat.append({'file': p, 'add': 'new', 'rem': ''})
                body = {'now': time.time(), 'repo': os.path.abspath(args.repo), 'workflow': workflow_state(wf),
                        'events': events, 'diffstat': stat,
                        'commits': git(args.repo, 'log', '--oneline', '-8').splitlines()}
                return self.send(200, json.dumps(body), 'application/json')
            if u.path == '/api/blender':
                return self.send(200, json.dumps(blender_state(args)), 'application/json')
            if u.path == '/api/file':
                f = parse_qs(u.query).get('file', [''])[0]
                full = os.path.abspath(os.path.join(args.repo, f))
                if not f.lower().endswith('.png') or not full.startswith(args.repo + os.sep) or not os.path.isfile(full):
                    return self.send(404, 'not found', 'text/plain')
                with open(full, 'rb') as fh:
                    return self.send(200, fh.read(), 'image/png')
            if u.path == '/api/diff':
                f = parse_qs(u.query).get('file', [''])[0]
                if not f or '..' in f.replace('\\', '/').split('/'):
                    return self.send(400, 'bad file', 'text/plain')
                d = git(args.repo, 'diff', 'HEAD', '--', f)
                if not d and os.path.isfile(os.path.join(args.repo, f)):
                    d = '\n'.join('+' + l for l in watcher.read(f).splitlines()[:2000])
                return self.send(200, d, 'text/plain; charset=utf-8')
            self.send(404, 'not found', 'text/plain')
    return H


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--repo', default=os.path.join(HERE, '..', '..', '..', 'KittyTalentsDMZ'))
    ap.add_argument('--wf', default=None, help='workflow transcript dir; default: newest run')
    ap.add_argument('--port', type=int, default=8765)
    args = ap.parse_args()
    args.repo = os.path.abspath(args.repo)
    SHORTEN.append((args.repo, os.path.basename(args.repo)))
    SHORTEN.append((os.path.dirname(args.repo), '..'))
    watcher = RepoWatcher(args.repo)
    threading.Thread(target=watcher.run, daemon=True).start()
    print(f'Live view on http://127.0.0.1:{args.port}  (repo {args.repo})', flush=True)
    ThreadingHTTPServer(('127.0.0.1', args.port), make_handler(args, watcher)).serve_forever()


if __name__ == '__main__':
    main()
