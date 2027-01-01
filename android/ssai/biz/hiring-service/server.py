"""Single-employer SSAI recruitment service. TLS terminated by the deployment proxy."""
import datetime as dt
import hashlib
import hmac
import html
import json
import os
import re
import secrets
import sqlite3
import smtplib
import ssl
from email.message import EmailMessage
from email.headerregistry import Address
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlsplit
from zoneinfo import ZoneInfo

from cryptography.fernet import Fernet

KST = ZoneInfo("Asia/Seoul")
LIMIT = 32768
RETENTION = 30 * 86400
ID = re.compile(r"[a-zA-Z0-9_-]{16,80}\Z")
EMAIL = re.compile(r"[^\s@<>]{1,80}@[^\s@<>]{1,120}\.[^\s@<>]{1,30}\Z")
CONSENT_VERSION = "2027-01-01:v1"


class Problem(Exception):
    def __init__(self, status, code):
        self.status, self.code = status, code


def clean(value, length):
    if not isinstance(value, str) or not value.strip() or len(value) > length or any(ord(c) < 32 and c not in "\n\r\t" for c in value):
        raise Problem(400, "invalid_field")
    return value.strip()


def ident(value):
    if not isinstance(value, str) or not ID.fullmatch(value):
        raise Problem(400, "invalid_reference")
    return value


def now():
    return int(time.time())


def today():
    return dt.datetime.now(KST).date()


class Recruitment:
    def __init__(self, path, token, encryption_key, public_base, mailer=None):
        if len(token) < 32:
            raise ValueError("ADMIN_TOKEN must be at least 32 characters")
        uri = urlsplit(public_base)
        if uri.scheme != "https" or not uri.hostname or uri.username or uri.password or uri.path not in ("", "/") or uri.query or uri.fragment:
            raise ValueError("PUBLIC_BASE_URL must be an HTTPS origin")
        self.path, self.token, self.box, self.base = path, token, Fernet(encryption_key), public_base.rstrip("/")
        self.mailer=mailer
        with self.db() as c:
            c.executescript("""
            CREATE TABLE IF NOT EXISTS jobs(id TEXT PRIMARY KEY, case_ref TEXT NOT NULL UNIQUE, company TEXT NOT NULL,
              title TEXT NOT NULL, conditions TEXT NOT NULL, privacy_email TEXT NOT NULL, deadline TEXT NOT NULL,
              closed INTEGER NOT NULL DEFAULT 0, created INTEGER NOT NULL);
            CREATE TABLE IF NOT EXISTS applications(id TEXT PRIMARY KEY, job_id TEXT NOT NULL REFERENCES jobs(id),
              nonce TEXT NOT NULL UNIQUE, cipher BLOB NOT NULL, received INTEGER NOT NULL,
              expires INTEGER NOT NULL, consent_version TEXT NOT NULL);
            CREATE INDEX IF NOT EXISTS app_job ON applications(job_id, received, id);
            CREATE TABLE IF NOT EXISTS reviews(app_id TEXT PRIMARY KEY REFERENCES applications(id) ON DELETE CASCADE, cipher BLOB NOT NULL, version INTEGER NOT NULL);
            CREATE TABLE IF NOT EXISTS interview_notices(app_id TEXT NOT NULL REFERENCES applications(id) ON DELETE CASCADE, version INTEGER NOT NULL, status TEXT NOT NULL, updated INTEGER NOT NULL, PRIMARY KEY(app_id,version));
            """)
    def db(self):
        c = sqlite3.connect(self.path, timeout=10)
        c.row_factory = sqlite3.Row
        c.execute("PRAGMA foreign_keys=ON")
        c.execute("PRAGMA secure_delete=ON")
        return c
    def purge(self):
        with self.db() as c:
            c.execute("DELETE FROM applications WHERE expires<=?", (now(),))
    def auth(self, supplied):
        if not hmac.compare_digest(supplied or "", "Bearer " + self.token):
            raise Problem(401, "unauthorized")
    def job_obj(self, row):
        return {**{k: row[k] for k in ("id", "case_ref", "company", "title", "conditions", "privacy_email", "deadline")},
                "open": not row["closed"] and row["deadline"] >= today().isoformat(),
                "url": self.base + "/jobs/" + row["id"]}
    def by_case(self, case):
        with self.db() as c:
            row = c.execute("SELECT * FROM jobs WHERE case_ref=?", (ident(case),)).fetchone()
            return self.job_obj(row) if row else None
    def job(self, job_id, case=None):
        with self.db() as c:
            row = c.execute("SELECT * FROM jobs WHERE id=?", (ident(job_id),)).fetchone()
        if not row or (case is not None and row["case_ref"] != ident(case)):
            raise Problem(404, "job_not_found")
        return self.job_obj(row)
    def publish(self, data):
        if set(data) != {"case_ref", "company", "title", "conditions", "privacy_email", "deadline"}:
            raise Problem(400, "invalid_fields")
        case = ident(data["case_ref"])
        vals = (clean(data["company"], 120), clean(data["title"], 120), clean(data["conditions"], 4000),
                clean(data["privacy_email"], 200), clean(data["deadline"], 10))
        try:
            deadline = dt.date.fromisoformat(vals[-1])
        except ValueError:
            raise Problem(400, "invalid_deadline")
        if not EMAIL.fullmatch(vals[3]) or deadline.isoformat() != vals[-1] or not today() <= deadline <= today() + dt.timedelta(days=90):
            raise Problem(400, "invalid_email_or_deadline")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            old = c.execute("SELECT * FROM jobs WHERE case_ref=?", (case,)).fetchone()
            if old:
                if tuple(old[k] for k in ("company", "title", "conditions", "privacy_email", "deadline")) != vals:
                    raise Problem(409, "case_already_published")
                return self.job_obj(old)
            job_id = secrets.token_urlsafe(24)
            c.execute("INSERT INTO jobs VALUES (?,?,?,?,?,?,?,0,?)", (job_id, case, *vals, now()))
            row = c.execute("SELECT * FROM jobs WHERE id=?", (job_id,)).fetchone()
            return self.job_obj(row)
    def close(self, job_id, case):
        self.job(job_id, case)
        with self.db() as c:
            c.execute("UPDATE jobs SET closed=1 WHERE id=? AND case_ref=?", (job_id, case))
        return self.job(job_id, case)
    def form_token(self, job_id):
        nonce = secrets.token_urlsafe(18)
        text = f"{job_id}.{nonce}.{now() + 1800}"
        return text + "." + hmac.new(self.token.encode(), text.encode(), hashlib.sha256).hexdigest()
    def verify_form(self, token, job_id):
        try:
            job, nonce, expiry, sig = token.split(".")
            signed = f"{job}.{nonce}.{expiry}"
            if job != job_id or not ID.fullmatch(nonce) or int(expiry) < now() or int(expiry) > now()+1800 or not hmac.compare_digest(sig, hmac.new(self.token.encode(), signed.encode(), hashlib.sha256).hexdigest()):
                raise ValueError
            return nonce
        except (ValueError, AttributeError):
            raise Problem(400, "invalid_form")
    def apply(self, job_id, form):
        if set(form) != {"form", "name", "email", "experience", "consent", "website"} or form["consent"] != "yes" or form["website"]:
            raise Problem(400, "consent_or_form_required")
        nonce = self.verify_form(form["form"], job_id)
        name, email = clean(form["name"], 80), clean(form["email"], 200)
        experience = form["experience"]
        if not isinstance(experience, str) or len(experience) > 2000 or not EMAIL.fullmatch(email):
            raise Problem(400, "invalid_application")
        claim = json.dumps({"name": name, "email": email, "experience": experience.strip()}, ensure_ascii=False).encode()
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            old = c.execute("SELECT id, job_id, cipher FROM applications WHERE nonce=?", (nonce,)).fetchone()
            if old:
                if old["job_id"] != job_id or self.box.decrypt(old["cipher"]) != claim:
                    raise Problem(409, "form_already_used")
                return old["id"]
            job = c.execute("SELECT * FROM jobs WHERE id=?", (ident(job_id),)).fetchone()
            if not job or job["closed"] or job["deadline"] < today().isoformat():
                raise Problem(409, "job_closed")
            count = c.execute("SELECT count(*) FROM applications WHERE job_id=?", (job_id,)).fetchone()[0]
            if count >= 300:
                raise Problem(429, "application_limit")
            app_id = secrets.token_urlsafe(24)
            received = now()
            c.execute("INSERT INTO applications VALUES (?,?,?,?,?,?,?)", (app_id, job_id, nonce, self.box.encrypt(claim), received, received+RETENTION, CONSENT_VERSION))
            return app_id
    def applications(self, job_id, case, offset):
        self.job(job_id, case)
        if not 0 <= offset <= 300:
            raise Problem(400, "invalid_offset")
        self.purge()
        with self.db() as c:
            total = c.execute("SELECT count(*) FROM applications WHERE job_id=?", (job_id,)).fetchone()[0]
            rows = c.execute("SELECT a.*,r.cipher AS review_cipher,r.version AS review_version,n.status AS notice_status FROM applications a LEFT JOIN reviews r ON r.app_id=a.id LEFT JOIN interview_notices n ON n.app_id=a.id AND n.version=r.version WHERE a.job_id=? ORDER BY a.received DESC,a.id LIMIT 50 OFFSET ?", (job_id, offset)).fetchall()
        return {"job_id": job_id, "case_ref": case, "total": total, "offset": offset,
                "applications": [{"id": r["id"], **json.loads(self.box.decrypt(r["cipher"])),
                                  "received": r["received"], "expires": r["expires"], "consent_version": r["consent_version"],
                                  "review": self.review_obj(r["review_cipher"],r["review_version"]), "notice_status": r["notice_status"] or "none"} for r in rows], "mail_configured": self.mailer is not None}
    def review_obj(self, cipher, version):
        if cipher is None:
            return {"status": "received", "interview_at": "", "version": 0}
        return {**json.loads(self.box.decrypt(cipher)), "version": version}

    def review(self, job_id, case, app_id, data):
        self.job(job_id, case)
        ident(app_id)
        if not isinstance(data, dict) or set(data) != {"status", "interview_at", "version"}:
            raise Problem(400, "invalid_review")
        status, interview, version = data["status"], data["interview_at"], data["version"]
        if status not in ("received", "review", "interview", "hired", "closed") or not isinstance(interview,str) or type(version) is not int or version < 0:
            raise Problem(400, "invalid_review")
        if status == "interview":
            try:
                when = dt.datetime.strptime(interview,"%Y-%m-%dT%H:%M")
                if when.strftime("%Y-%m-%dT%H:%M") != interview:
                    raise ValueError
            except ValueError:
                raise Problem(400, "invalid_interview_time")
        elif interview:
            raise Problem(400,"unexpected_interview_time")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            row = c.execute("SELECT a.id,r.version,r.cipher AS review_cipher FROM applications a LEFT JOIN reviews r ON r.app_id=a.id WHERE a.job_id=? AND a.id=? AND a.expires>?",(job_id,app_id,now())).fetchone()
            if not row:
                raise Problem(404,"application_not_found")
            if (row["version"] or 0) != version:
                raise Problem(409,"review_version_changed")
            prior=self.review_obj(row["review_cipher"],row["version"])
            if prior["status"]==status and prior["interview_at"]==interview:
                return {"job_id":job_id,"case_ref":case,"id":app_id,"review":prior}
            blob=self.box.encrypt(json.dumps({"status":status,"interview_at":interview}).encode())
            c.execute("INSERT INTO reviews VALUES (?,?,?) ON CONFLICT(app_id) DO UPDATE SET cipher=excluded.cipher,version=excluded.version",(app_id,blob,version+1))
            return {"job_id":job_id,"case_ref":case,"id":app_id,"review":self.review_obj(blob,version+1)}
    def interview_notice(self, job_id, case, app_id, data):
        job=self.job(job_id,case)
        ident(app_id)
        if not isinstance(data,dict) or set(data)!={"version","interview_at","recipient"} or type(data["version"]) is not int or data["version"]<1:
            raise Problem(400,"invalid_notice")
        version=data["version"]
        def result(status):
            return {"job_id":job_id,"case_ref":case,"id":app_id,"version":version,"notice_status":status}
        if self.mailer is None:
            raise Problem(503,"mail_not_configured")
        with self.db() as c:
            c.execute("BEGIN IMMEDIATE")
            row=c.execute("SELECT a.cipher,r.cipher AS review_cipher,r.version FROM applications a JOIN reviews r ON r.app_id=a.id WHERE a.job_id=? AND a.id=? AND a.expires>?",(job_id,app_id,now())).fetchone()
            if not row:
                raise Problem(404,"application_not_found")
            if row["version"]!=version:
                raise Problem(409,"review_version_changed")
            review=self.review_obj(row["review_cipher"],row["version"])
            applicant=json.loads(self.box.decrypt(row["cipher"]))
            if review["status"]!="interview" or review["interview_at"]!=data["interview_at"] or applicant["email"]!=data["recipient"]:
                raise Problem(409,"notice_preview_changed")
            try:
                recipient=Address(addr_spec=applicant["email"]).addr_spec
                if recipient!=applicant["email"] or not EMAIL.fullmatch(recipient):
                    raise ValueError
            except (ValueError,IndexError):
                raise Problem(400,"invalid_recipient")
            prior=c.execute("SELECT status FROM interview_notices WHERE app_id=? AND version=?",(app_id,version)).fetchone()
            if prior:
                return result(prior["status"])
            c.execute("INSERT INTO interview_notices VALUES (?,?,?,?)",(app_id,version,"pending",now()))
        # Commit the reservation before SMTP. A crash or ambiguous response never triggers an automatic resend.
        body=f"{job['company']}의 {job['title']} 채용 면접 일정 안내입니다.\n\n면접 예정 일시: {review['interview_at'].replace('T',' ')} (한국시간)\n장소·참석 여부와 기타 문의: {job['privacy_email']}\n\n본 안내는 채용 확정을 뜻하지 않습니다."
        status="uncertain"
        try:
            self.mailer(recipient,"면접 일정 안내",body)
            status="accepted"
        except Exception:
            pass
        with self.db() as c:
            c.execute("UPDATE interview_notices SET status=?,updated=? WHERE app_id=? AND version=? AND status='pending'",(status,now(),app_id,version))
        return result(status)

    def delete(self, job_id, case, app_id):
        self.job(job_id, case)
        with self.db() as c:
            c.execute("DELETE FROM applications WHERE job_id=? AND id=?", (job_id, ident(app_id)))
        return {"deleted": True, "job_id": job_id, "case_ref": case, "id": app_id}


def page(title, body):
    return f"""<!doctype html><html lang="ko"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>{html.escape(title)}</title><style>
    body{{font:16px system-ui,sans-serif;max-width:680px;margin:32px auto;padding:0 20px;color:#163034;line-height:1.65}}h1{{line-height:1.25}}label{{display:block;margin:16px 0}}input:not([type=checkbox]),textarea{{width:100%;padding:12px;border:1px solid #9eaeae;border-radius:7px;box-sizing:border-box;font:inherit}}button{{background:#14685f;color:white;font:inherit;padding:12px 24px;border:0;border-radius:8px}}pre{{white-space:pre-wrap;font:inherit}}small{{color:#435a60}}.trap{{display:none}}
    </style><main>{body}</main></html>""".encode()


def make_handler(service):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *_):
            pass  # Do not log applicant IP, query strings, or credentials.
        def reply(self, status, data, content_type="application/json; charset=utf-8"):
            body = data if isinstance(data, bytes) else json.dumps(data, ensure_ascii=False).encode()
            self.send_response(status)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.send_header("X-Content-Type-Options", "nosniff")
            self.send_header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'")
            self.send_header("Referrer-Policy", "no-referrer")
            self.end_headers()
            self.wfile.write(body)
        def body(self, expected):
            if self.headers.get("Content-Type", "").split(";")[0] != expected:
                raise Problem(415, "invalid_content_type")
            try:
                length = int(self.headers.get("Content-Length", "0"))
                if not 0 < length <= LIMIT:
                    raise ValueError
                return self.rfile.read(length).decode()
            except (ValueError, UnicodeError):
                raise Problem(400, "invalid_body")
        def dispatch(self):
            url = urlsplit(self.path)
            p = url.path.strip("/").split("/")
            q = parse_qs(url.query)
            def query(k): return q.get(k, [""])[0]
            service.purge()
            if self.command == "GET" and url.path == "/health":
                return self.reply(200, {"status": "ok"})
            if len(p) == 2 and p[0] == "jobs" and self.command == "GET":
                j = service.job(p[1])
                escape = html.escape
                content = f"<h1>{escape(j['title'])}</h1><p>{escape(j['company'])} · 접수 마감 {escape(j['deadline'])} (한국시간)</p><pre>{escape(j['conditions'])}</pre>"
                if j["open"]:
                    content += f"""<form method="post" action="/jobs/{j['id']}/apply"><input type="hidden" name="form" value="{service.form_token(j['id'])}"><label>성명<input name="name" maxlength="80" required></label><label>이메일<input type="email" name="email" maxlength="200" required></label><label>직무 관련 경험 (선택)<textarea name="experience" maxlength="2000" rows="5" placeholder="건강·가족·주민등록번호 등 불필요한 정보는 작성하지 마십시오."></textarea></label><label class="trap">웹사이트<input name="website" tabindex="-1" autocomplete="off"></label><p><small>성명·이메일·경험을 {escape(j['company'])}의 채용 지원 접수·연락에 사용하고 접수 후 최대 30일 동안 보관한 뒤 삭제합니다. 문의·삭제 요청: {escape(j['privacy_email'])}. 동의하지 않으면 이 온라인 양식을 이용할 수 없습니다.</small></p><label><input type="checkbox" name="consent" value="yes" required> 개인정보 수집·이용에 동의합니다.</label><button type="submit">지원서 제출</button></form>"""
                else:
                    content += "<p>채용이 마감되었습니다.</p>"
                return self.reply(200, page(j["title"], content), "text/html; charset=utf-8")
            if len(p) == 3 and p[0] == "jobs" and p[2] == "apply" and self.command == "POST":
                fields = parse_qs(self.body("application/x-www-form-urlencoded"), keep_blank_values=True, max_num_fields=10)
                if any(len(v) != 1 for v in fields.values()):
                    raise Problem(400, "duplicate_field")
                app_id = service.apply(p[1], {k: v[0] for k,v in fields.items()})
                return self.reply(200, page("접수 완료", "<h1>지원서 접수 완료</h1><p>접수번호: "+app_id+"</p><p>합격이나 면접 확정을 의미하지 않습니다.</p>"), "text/html; charset=utf-8")
            if p[:2] != ["v1", "jobs"]:
                raise Problem(404, "not_found")
            service.auth(self.headers.get("Authorization"))
            if len(p) == 2 and self.command == "POST":
                return self.reply(200, service.publish(json.loads(self.body("application/json"))))
            if len(p) == 2 and self.command == "GET":
                return self.reply(200, {"job": service.by_case(query("case_ref"))})
            if len(p) == 4 and p[3] == "close" and self.command == "POST":
                return self.reply(200, service.close(p[2], query("case_ref")))
            if len(p) == 4 and p[3] == "applications" and self.command == "GET":
                return self.reply(200, service.applications(p[2], query("case_ref"), int(query("offset") or "0")))
            if len(p) == 6 and p[3] == "applications" and p[5] == "interview-notice" and self.command == "POST":
                return self.reply(200, service.interview_notice(p[2],query("case_ref"),p[4],json.loads(self.body("application/json"))))
            if len(p) == 6 and p[3] == "applications" and p[5] == "review" and self.command == "PUT":
                return self.reply(200, service.review(p[2],query("case_ref"),p[4],json.loads(self.body("application/json"))))
            if len(p) == 5 and p[3] == "applications" and self.command == "DELETE":
                return self.reply(200, service.delete(p[2], query("case_ref"), p[4]))
            raise Problem(404, "not_found")
        def do_GET(self):
            self.handle_request()
        do_POST = do_GET
        do_DELETE = do_GET
        do_PUT = do_GET
        def handle_request(self):
            try:
                self.dispatch()
            except Problem as e:
                self.reply(e.status, {"error": e.code})
            except (ValueError, TypeError, KeyError):
                self.reply(400, {"error": "invalid_request"})
            except Exception:
                self.reply(500, {"error": "server_error"})
    return Handler


def configured_mailer():
    names=("SMTP_HOST","SMTP_USER","SMTP_PASSWORD","SMTP_FROM")
    values=[os.environ.get(k,"") for k in names]
    if not any(values):
        return None
    if not all(values):
        raise ValueError("Incomplete SMTP configuration")
    host,user,password,sender=values
    sender=Address(addr_spec=sender).addr_spec
    port=int(os.environ.get("SMTP_PORT","465"))
    def send(recipient,subject,body):
        msg=EmailMessage()
        msg["From"]=sender
        msg["To"]=recipient
        msg["Subject"]=subject
        msg.set_content(body)
        with smtplib.SMTP_SSL(host,port,timeout=15,context=ssl.create_default_context()) as smtp:
            smtp.login(user,password)
            refusals=smtp.send_message(msg,from_addr=sender,to_addrs=[recipient])
            if refusals:
                raise RuntimeError("recipient refused")
    return send

def main():
    svc = Recruitment(os.environ["DB_PATH"], os.environ["ADMIN_TOKEN"], os.environ["DATA_KEY"].encode(), os.environ["PUBLIC_BASE_URL"],configured_mailer())
    def purge_loop():
        while True:
            try:
                svc.purge()
            except sqlite3.Error:
                pass
            time.sleep(600)
    threading.Thread(target=purge_loop, daemon=True).start()
    ThreadingHTTPServer(("0.0.0.0", int(os.environ.get("PORT", "8080"))), make_handler(svc)).serve_forever()


if __name__ == "__main__":
    main()
