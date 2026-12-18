import concurrent.futures as futures,tempfile
import community_service as service
def run():
 with tempfile.TemporaryDirectory() as d:
    service.DB=d+'/test.db';service.init()
    def call(user,op,row=None,**args):
        p={'op':op,**args}
        if row:p.update(id=row['id'],revision=row['revision'])
        return service.transact(service.digest(user),p)
    def denied(*args,**kwargs):
        try:call(*args,**kwargs)
        except ValueError:return
        raise AssertionError('operation should have been denied')
    scope=dict(grade='고2',subject='수학')
    for user in ['a','a','b']:call(user,'start',book='test',**scope)
    assert call('c','ranking',**scope)==[{'book':'test','count':2}]
    assert not call('c','ranking',grade='고1',subject='전체')
    assert not call('c','ranking',grade='고2',subject='국어')
    print('PASS unique daily starts and subject, grade filters')
    common=dict(title='수학',deadline='2099-01-01',capacity=2,amount=50001,grade='고2')
    r=call('a','create',kind='class',**common)
    assert not call('b','list')
    denied('b','join',r)
    def join(user):
        try:return call(user,'join',r,invite=r['invite'])
        except ValueError:return None
    with futures.ThreadPoolExecutor(2) as pool:results=list(pool.map(join,['b','c']))
    assert sum(map(bool,results))==1
    user='b' if results[0] else 'c'
    r=call('a','view',r);assert sum(r['current'])==50001 and r['count']==2
    r=call('a','close',r);r=call('a','confirm',r);denied('a','confirm',r)
    r=call(user,'confirm',r);assert r['phase']=='awaiting_payment'
    r=call(user,'leave',r);assert r['agreedCount']==0 and r['phase']=='open'
    m=call('a','create',kind='mission',target=5,score=80,**common)
    for person in ['b','c']:
        r=call(person,'offer',m,amount=15000,invite=m['invite'])
        assert 'offers' not in r
        m=call('a','view',m)
    for offer in m['offers']:m=call('a','approve',m,offer=offer['id'])
    assert m['accepted']==30000 and not m['prepaid'] and not m['paid']
    denied('a','approve',m,offer=m['offers'][0]['id'])
    denied('b','review',m,count=5,rate=100)
    m=call('a','review',m,count=5,rate=80)
    assert m['review']['rate']==80 and m['paid']==0
    assert call('d','view',m,invite=m['invite'])['review'] is None
    assert call('b','view',m)['review']['count']==5
    denied('a','review',m,count=5,rate=100)
    denied('b','markPaid',m)
    print('PASS sharing, capacity race, cents, revision, leave, multi-sponsor consent, payment boundary')
if __name__=='__main__':run()
