"""Real TLS SMTP exchange with a loopback-only test peer; never contacts a real inbox."""
import concurrent.futures
import os
import socket
import ssl
import subprocess
import tempfile
import unittest
from email import policy
from email.parser import BytesParser
from unittest.mock import patch
from server import configured_mailer

class SmtpTLS(unittest.TestCase):
    def test_verified_loopback_smtp(self):
        with tempfile.TemporaryDirectory() as tmp:
            cert,key=tmp+"/cert.pem",tmp+"/key.pem"
            subprocess.run(["openssl","req","-x509","-newkey","rsa:2048","-nodes","-days","1","-subj","/CN=localhost","-addext","subjectAltName=DNS:localhost","-keyout",key,"-out",cert],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
            ctx=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER);ctx.load_cert_chain(cert,key)
            received={}
            def peer(listener):
                raw,_=listener.accept()
                with ctx.wrap_socket(raw,server_side=True) as conn:
                    conn.settimeout(5)
                    stream=conn.makefile("rb")
                    def reply(data):conn.sendall(data+b"\r\n")
                    reply(b"220 loopback")
                    while True:
                        line=stream.readline()
                        if not line:break
                        upper=line.upper()
                        if upper.startswith(b"EHLO"):
                            conn.sendall(b"250-loopback\r\n250 AUTH PLAIN\r\n")
                        elif upper.startswith(b"AUTH PLAIN "):reply(b"235 authenticated")
                        elif upper.startswith(b"MAIL FROM:"):received["from"]=line;reply(b"250 sender")
                        elif upper.startswith(b"RCPT TO:"):received["to"]=line;reply(b"250 recipient")
                        elif upper.startswith(b"DATA"):
                            reply(b"354 end with dot")
                            lines=[]
                            while True:
                                part=stream.readline()
                                if part in (b".\r\n",b""):break
                                lines.append(part[1:] if part.startswith(b"..") else part)
                            received["message"]=b"".join(lines)
                            reply(b"250 accepted")
                        elif upper.startswith(b"QUIT"):reply(b"221 bye");break
                        else:reply(b"500 unexpected")
            with socket.socket() as listener:
                listener.bind(("127.0.0.1",0));listener.listen(1);listener.settimeout(10)
                env={"SMTP_HOST":"localhost","SMTP_PORT":str(listener.getsockname()[1]),"SMTP_USER":"test-user","SMTP_PASSWORD":"test-password","SMTP_FROM":"hr@example.test","SSL_CERT_FILE":cert}
                with concurrent.futures.ThreadPoolExecutor(max_workers=1) as pool:
                    result=pool.submit(peer,listener)
                    with patch.dict(os.environ,env):
                        configured_mailer()("candidate@example.test","면접 일정 안내","테스트 면접 일정: 2027-01-10 10:30")
                    result.result(timeout=10)
            self.assertIn(b"candidate@example.test",received["to"])
            self.assertIn(b"hr@example.test",received["from"])
            msg=BytesParser(policy=policy.default).parsebytes(received["message"])
            self.assertEqual(str(msg["Subject"]),"면접 일정 안내")
            self.assertIn("2027-01-10 10:30",msg.get_content())

if __name__=="__main__":unittest.main()
