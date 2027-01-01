import datetime as dt
import json
import tempfile
import threading
import unittest
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from http.server import ThreadingHTTPServer
from cryptography.fernet import Fernet
from server import Recruitment, make_handler, today

class Flow(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory()
        self.svc=Recruitment(self.temp.name+"/data.sqlite","test-token-"*4,Fernet.generate_key(),"https://hire.example.test")
        self.server=ThreadingHTTPServer(("127.0.0.1",0),make_handler(self.svc))
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True);self.thread.start()
        self.url="http://127.0.0.1:"+str(self.server.server_port)
        self.case="test-case-00000001"
        self.payload={"case_ref":self.case,"company":"테스트 사업장","title":"테스트 직무","conditions":"근무 조건 테스트 <script>","privacy_email":"hr@example.test","deadline":(today()+dt.timedelta(days=2)).isoformat()}
    def tearDown(self):
        self.server.shutdown();self.server.server_close();self.thread.join();self.temp.cleanup()
    def call(self,path,method="GET",data=None,auth=True,form=False):
        headers={}
        if auth:headers["Authorization"]="Bearer "+self.svc.token
        if data is not None:
            headers["Content-Type"]="application/x-www-form-urlencoded" if form else "application/json"
            data=(urlencode(data) if form else json.dumps(data)).encode()
        try:
            with urlopen(Request(self.url+path,data=data,headers=headers,method=method),timeout=5) as r:
                body=r.read().decode()
                return r.status,json.loads(body) if "application/json" in r.headers["Content-Type"] else body
        except HTTPError as e:return e.code,json.loads(e.read().decode())
    def test_publish_apply_close_delete(self):
        self.assertEqual(self.call("/v1/jobs","POST",self.payload,False)[0],401)
        code,job=self.call("/v1/jobs","POST",self.payload);self.assertEqual(code,200)
        self.assertEqual(self.call("/v1/jobs","POST",self.payload)[1]["id"],job["id"])
        self.assertEqual(self.call("/v1/jobs","POST",{**self.payload,"title":"변경"})[0],409)
        path="/jobs/"+job["id"]
        _,page=self.call(path,auth=False);self.assertIn("&lt;script&gt;",page);self.assertNotIn("<script>",page)
        data={"form":self.svc.form_token(job["id"]),"name":"시험 지원자","email":"test@example.test","experience":"사례","consent":"yes","website":""}
        self.assertEqual(self.call(path+"/apply","POST",{**data,"consent":""},False,True)[0],400)
        self.assertEqual(self.call(path+"/apply","POST",data,False,True)[0],200)
        self.assertEqual(self.call(path+"/apply","POST",data,False,True)[0],200)
        self.assertEqual(self.call(path+"/apply","POST",{**data,"email":"other@example.test"},False,True)[0],409)
        admin="/v1/jobs/"+job["id"]
        query="?case_ref="+self.case
        self.assertEqual(self.call(admin+"/applications"+query,auth=False)[0],401)
        self.assertEqual(self.call(admin+"/applications?case_ref=test-case-00000002")[0],404)
        _,apps=self.call(admin+"/applications"+query);self.assertEqual(apps["total"],1)
        a=apps["applications"][0];self.assertEqual(a["email"],"test@example.test")
        with self.svc.db() as c:self.assertNotIn(b"test@example.test",c.execute("SELECT cipher FROM applications").fetchone()[0])
        review_path=admin+"/applications/"+a["id"]+"/review"+query
        self.assertEqual(a["review"]["version"],0)
        review={"status":"interview","interview_at":"2027-01-10T10:30","version":0}
        self.assertEqual(self.call(review_path,"PUT",review,False)[0],401)
        self.assertEqual(self.call(review_path,"PUT",{**review,"interview_at":"invalid"})[0],400)
        self.assertEqual(self.call(review_path,"PUT",review)[1]["review"]["version"],1)
        self.assertEqual(self.call(review_path,"PUT",review)[0],409)
        self.assertEqual(self.call(admin+"/applications"+query)[1]["applications"][0]["review"]["interview_at"],review["interview_at"])
        self.assertEqual(self.call(path+"/apply","POST",data,False,True)[0],200)
        self.assertEqual(self.call(admin+"/close"+query,"POST")[1]["open"],False)
        self.assertEqual(self.call(path+"/apply","POST",{**data,"form":self.svc.form_token(job["id"])},False,True)[0],409)
        self.assertEqual(self.call(admin+"/applications/"+a["id"]+query,"DELETE")[0],200)
        self.assertEqual(self.call(admin+"/applications"+query)[1]["total"],0)
        with self.svc.db() as c:self.assertEqual(c.execute("SELECT count(*) FROM reviews").fetchone()[0],0)
    def test_interview_notification_reserves_and_never_retries(self):
        _,j=self.call("/v1/jobs","POST",self.payload)
        app=self.svc.apply(j["id"],{"form":self.svc.form_token(j["id"]),"name":"Test","email":"test@example.test","experience":"","consent":"yes","website":""})
        query="?case_ref="+self.case
        path="/v1/jobs/"+j["id"]+"/applications/"+app
        review={"status":"interview","interview_at":"2027-01-10T10:30","version":0}
        self.assertEqual(self.call(path+"/review"+query,"PUT",review)[0],200)
        payload={"version":1,"interview_at":review["interview_at"],"recipient":"test@example.test"}
        url=path+"/interview-notice"+query
        self.assertEqual(self.call(url,"POST",payload)[0],503)
        sent=[]
        self.svc.mailer=lambda recipient,subject,body:sent.append((recipient,subject,body))
        self.assertEqual(self.call(url,"POST",payload,False)[0],401)
        self.assertEqual(self.call(url,"POST",{**payload,"recipient":"different@example.test"})[0],409)
        self.assertEqual(self.call(url,"POST",payload)[1]["notice_status"],"accepted")
        self.assertEqual(self.call(url,"POST",payload)[1]["notice_status"],"accepted")
        self.assertEqual(len(sent),1)
        self.assertIn("2027-01-10 10:30",sent[0][2])
        self.assertEqual(self.call(path+"/review"+query,"PUT",{**review,"version":1})[1]["review"]["version"],1)
        self.assertEqual(self.call("/v1/jobs/"+j["id"]+"/applications"+query)[1]["applications"][0]["notice_status"],"accepted")
        self.assertEqual(self.call(path+"/review"+query,"PUT",{**review,"version":1,"interview_at":"2027-01-11T10:30"})[1]["review"]["version"],2)
        def timeout(*args):
            sent.append(args)
            raise TimeoutError()
        self.svc.mailer=timeout
        changed={**payload,"version":2,"interview_at":"2027-01-11T10:30"}
        self.assertEqual(self.call(url,"POST",changed)[1]["notice_status"],"uncertain")
        self.assertEqual(self.call(url,"POST",changed)[1]["notice_status"],"uncertain")
        self.assertEqual(len(sent),2)
        self.assertEqual(self.call(path+query,"DELETE")[0],200)
        with self.svc.db() as c:self.assertEqual(c.execute("SELECT count(*) FROM interview_notices").fetchone()[0],0)
    def test_retention(self):
        _,j=self.call("/v1/jobs","POST",self.payload)
        self.svc.apply(j["id"],{"form":self.svc.form_token(j["id"]),"name":"Test","email":"test@example.test","experience":"","consent":"yes","website":""})
        with self.svc.db() as c:c.execute("UPDATE applications SET expires=0")
        self.svc.purge()
        self.assertEqual(self.svc.applications(j["id"],self.case,0)["total"],0)
if __name__=="__main__":unittest.main()
