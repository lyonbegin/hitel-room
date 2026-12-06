#!/usr/bin/env python3
"""Read-only APK/DEX structural inventory. No extracted assets or source are emitted."""
import argparse, collections, hashlib, json, pathlib, struct, zipfile, sqlite3
U16=lambda b,p:struct.unpack_from('<H',b,p)[0]
U32=lambda b,p:struct.unpack_from('<I',b,p)[0]
def leb(b,p):
    v=0
    for i in range(5):
        x=b[p];p+=1;v|=(x&127)<<(7*i)
        if x<128:return v,p
    raise ValueError('invalid ULEB128')
def strings(b,p):
    count,flags,start=U32(b,p+8),U32(b,p+16),U32(b,p+20)
    hs=U16(b,p+2);out=[]
    for i in range(count):
        q=p+start+U32(b,p+hs+i*4)
        if flags&256:
            def length(q):
                v=b[q];return (((v&127)<<8)|b[q+1],q+2) if v&128 else (v,q+1)
            _,q=length(q);n,q=length(q);out.append(b[q:q+n].decode('utf8','replace'))
        else:
            n=U16(b,q);q+=2
            if n&32768:n=((n&32767)<<16)|U16(b,q);q+=2
            out.append(b[q:q+2*n].decode('utf-16le','replace'))
    return out
def manifest(b):
    p=U16(b,2);s=[];out={};components=collections.Counter();split=False
    def st(i):return s[i] if i<len(s) else None
    while p+8<=len(b):
        t=U16(b,p);size=U32(b,p+4)
        if size<8 or p+size>len(b):raise ValueError('invalid AXML chunk')
        if t==1:s=strings(b,p)
        if t==0x102:
            name=st(U32(b,p+20));a=p+16+U16(b,p+24);sz=U16(b,p+26);n=U16(b,p+28);attrs={}
            for i in range(n):
                q=a+i*sz;k=st(U32(b,q+4));raw=st(U32(b,q+8));dt=b[q+15];d=U32(b,q+16)
                attrs[k]=raw if raw is not None else st(d) if dt==3 else d
            if name=='manifest':out.update({k:attrs.get(k) for k in ('package','versionName','versionCode','requiredSplitTypes')})
            if name=='uses-sdk':out.update({k:attrs.get(k) for k in ('minSdkVersion','targetSdkVersion')})
            if name in ('activity','activity-alias','service','provider','receiver'):components[name]+=1
            if name=='meta-data' and attrs.get('name')=='com.android.vending.splits.required':split=bool(attrs.get('value'))
        p+=size
    out['components']=dict(components);out['split_required']=split or bool(out.get('requiredSplitTypes'))
    return out
# DEX code-unit widths, including modern invoke-polymorphic/custom.
WIDTH={0x00:1,0x01:1,0x02:2,0x03:3,0x04:1,0x05:2,0x06:3,0x07:1,0x08:2,0x09:3,0x13:2,0x14:3,0x15:2,0x16:2,0x17:3,0x18:5,0x19:2,0x1a:2,0x1b:3,0x1c:2,0x1d:1,0x1e:1,0x1f:2,0x20:2,0x21:1,0x22:2,0x23:2,0x24:3,0x25:3,0x26:3,0x27:1,0x28:1,0x29:2,0x2a:3,0x2b:3,0x2c:3,0xfa:4,0xfb:4,0xfc:3,0xfd:3,0xfe:2,0xff:2}
for lo,hi,w in ((0x0a,0x12,1),(0x2d,0x3d,2),(0x44,0x6d,2),(0x6e,0x72,3),(0x74,0x78,3),(0x7b,0x8f,1),(0x90,0xaf,2),(0xb0,0xcf,1),(0xd0,0xe2,2)):
    WIDTH.update({i:w for i in range(lo,hi+1)})
INVOKE=set(range(0x6e,0x73))|set(range(0x74,0x79))|{0xfa,0xfb}
FIELD=set(range(0x52,0x6e))
def scan_code(b,code,units,nm,nf,relation=None):
    pos=code+16;end=pos+2*units;calls=fields=custom=ins=0
    while pos<end:
        word=U16(b,pos);op=word&255
        if op==0 and word:
            kind=word>>8
            if kind==1:w=4+2*U16(b,pos+2)
            elif kind==2:w=2+4*U16(b,pos+2)
            elif kind==3:w=4+(U16(b,pos+2)*U32(b,pos+4)+1)//2
            else:raise ValueError('unknown payload')
        else:
            w=WIDTH.get(op)
            if w is None:raise ValueError(f'unknown opcode {op:02x}')
            ins+=1
            if op in INVOKE:
                if U16(b,pos+2)>=nm:raise ValueError('invoke method index out of range')
                calls+=1
                if relation is not None:relation[0][U16(b,pos+2)]+=1
            elif op in FIELD:
                if U16(b,pos+2)>=nf:raise ValueError('field index out of range')
                fields+=1
                if relation is not None:relation[1][U16(b,pos+2)]+=1
            elif op in (0xfc,0xfd):custom+=1
        pos+=2*w
    if pos!=end:raise ValueError('instruction stream overrun')
    return calls,fields,custom,ins
def dex(b,db=None,part=None):
    if not b.startswith(b'dex\n'):raise ValueError('not DEX')
    if U32(b,32)!=len(b):raise ValueError('DEX file size mismatch')
    ns,so,nt,to,np,po,nf,fo,nm,mo,nc,co=struct.unpack_from('<12I',b,56)
    names=[]
    for i in range(ns):
        off=U32(b,so+4*i);_,p=leb(b,off);end=b.index(0,p);names.append(b[p:end].decode('utf8','replace'))
    types=[names[U32(b,to+4*i)] for i in range(nt)]
    counts=collections.Counter(); defined=set()
    if db is not None:
        db.executemany('INSERT INTO types VALUES(?,?,?)',((part,i,t) for i,t in enumerate(types)))
        proto_rows=[];param_rows=[]
        for i in range(np):
            shorty,ret,params=struct.unpack_from('<III',b,po+12*i)
            proto_rows.append((part,i,ret))
            if params:
                param_rows.extend((part,i,j,U16(b,params+4+2*j)) for j in range(U32(b,params)))
        db.executemany('INSERT INTO prototypes VALUES(?,?,?)',proto_rows)
        db.executemany('INSERT INTO parameters VALUES(?,?,?,?)',param_rows)
        db.executemany('INSERT INTO method_refs VALUES(?,?,?,?,?)',((part,i,*struct.unpack_from('<HHI',b,mo+8*i)) for i in range(nm)))
        db.executemany('INSERT INTO field_refs VALUES(?,?,?,?,?)',((part,i,*struct.unpack_from('<HHI',b,fo+8*i)) for i in range(nf)))
        member_names={U32(b,mo+8*i+4) for i in range(nm)}|{U32(b,fo+8*i+4) for i in range(nf)}
        db.executemany('INSERT INTO strings VALUES(?,?,?)',((part,i,names[i]) for i in sorted(member_names)))
    callrows=[];fieldrows=[];defrows=[];classrows=[];interfaces=[];fielddefs=[]
    def flush():
        if db is None:return
        for sql,rows in [('INSERT INTO calls VALUES(?,?,?,?)',callrows),('INSERT INTO field_access VALUES(?,?,?,?)',fieldrows),('INSERT INTO method_defs VALUES(?,?,?,?)',defrows),('INSERT INTO class_defs VALUES(?,?,?,?)',classrows),('INSERT INTO interfaces VALUES(?,?,?)',interfaces),('INSERT INTO field_defs VALUES(?,?,?)',fielddefs)]:
            db.executemany(sql,rows);rows.clear()
    for i in range(nc):
        ci,flags,super_,ifs,src,ann,data,sv=struct.unpack_from('<8I',b,co+32*i)
        if ci in defined:raise ValueError('duplicate class definition')
        defined.add(ci);counts['classes']+=1
        if super_!=0xffffffff:counts['superclass_edges']+=1
        if ifs:counts['interface_edges']+=U32(b,ifs)
        if db is not None:
            classrows.append((part,ci,flags,super_))
            if ifs:interfaces.extend((part,ci,U16(b,ifs+4+2*k)) for k in range(U32(b,ifs)))
        if not data:continue
        p=data; sizes=[]
        for j in range(4):v,p=leb(b,p);sizes.append(v)
        counts['defined_fields']+=sizes[0]+sizes[1]
        for n in sizes[:2]:
            idx=0
            for j in range(n):
                diff,p=leb(b,p);idx+=diff;flags,p=leb(b,p)
                if idx>=nf:raise ValueError('field index out of bounds')
                if db is not None:fielddefs.append((part,idx,flags))
        for n in sizes[2:]:
            idx=0
            for j in range(n):
                diff,p=leb(b,p);idx+=diff;access,p=leb(b,p);code,p=leb(b,p)
                if idx>=nm:raise ValueError('method index out of bounds')
                counts['defined_methods']+=1
                if db is not None:defrows.append((part,idx,access,code))
                if code:
                    units=U32(b,code+12)
                    if code+16+units*2>len(b):raise ValueError('invalid code item')
                    counts['code_methods']+=1;counts['instruction_code_units']+=units
                    relation=(collections.Counter(),collections.Counter()) if db is not None else None
                    calls,fields,custom,ins=scan_code(b,code,units,nm,nf,relation)
                    if relation is not None:
                        callrows.extend((part,idx,t,v) for t,v in relation[0].items())
                        fieldrows.extend((part,idx,t,v) for t,v in relation[1].items())
                        if len(callrows)+len(fieldrows)>50000:flush()
                    counts['invoke_instructions']+=calls;counts['field_reference_instructions']+=fields;counts['invoke_custom_instructions']+=custom;counts['decoded_instructions']+=ins
    flush()
    counts.update({'string_ids':ns,'type_ids':nt,'field_ids':nf,'method_ids':nm})
    if counts['classes']!=nc:raise ValueError('class coverage mismatch')
    markers={'compose':any(x.startswith('Landroidx/compose/') for x in types),'react_native':any(x.startswith('Lcom/facebook/react/') for x in types),'flutter':any(x.startswith('Lio/flutter/') for x in types),'webview':any(x=='Landroid/webkit/WebView;' for x in types)}
    return dict(counts),markers
def inspect(p,db=None):
    with zipfile.ZipFile(p) as z:
        ns=z.namelist();m=manifest(z.read('AndroidManifest.xml'));ds=[];total=collections.Counter();markers={}
        for n in ns:
            if not n.endswith('.dex'):continue
            part=None
            if db is not None:
                part=db.execute('INSERT INTO parts(package,entry) VALUES(?,?)',(m['package'],n)).lastrowid
            d,mark=dex(z.read(n),db,part)
            if db is not None:db.commit()
            ds.append({'entry':n,**d});total.update(d)
            for k,v in mark.items():markers[k]=markers.get(k,False) or v
        markers['flutter_assets']=any(x.startswith('assets/flutter_assets/') for x in ns)
        markers['react_native_bundle']='assets/index.android.bundle' in ns
        return {'filename':p.name,'bytes':p.stat().st_size,'sha256':hashlib.file_digest(p.open('rb'),'sha256').hexdigest(),**m,'root_dex':sum(n.startswith('classes') and n.endswith('.dex') and '/' not in n for n in ns),'embedded_dex':sum('/' in a['entry'] for a in ds),'dex_totals':dict(total),'dex_entries':ds,'framework_evidence':markers,'layout_xml':sum(x.startswith('res/layout') and x.endswith('.xml') for x in ns),'native_abis':sorted({n.split('/')[1] for n in ns if n.startswith('lib/') and len(n.split('/'))>2})}
def main():
    ap=argparse.ArgumentParser();ap.add_argument('directory',type=pathlib.Path);ap.add_argument('output',type=pathlib.Path);ap.add_argument('--db',type=pathlib.Path);a=ap.parse_args();results=[];db=None
    if a.db:
        if a.db.exists():raise FileExistsError(a.db)
        db=sqlite3.connect(a.db)
        db.executescript('''
        CREATE TABLE parts(id INTEGER PRIMARY KEY, package TEXT, entry TEXT);
        CREATE TABLE types(part INTEGER, id INTEGER, descriptor TEXT);
        CREATE TABLE strings(part INTEGER, id INTEGER, value TEXT);
        CREATE TABLE prototypes(part INTEGER, id INTEGER, return_type INTEGER);
        CREATE TABLE parameters(part INTEGER, proto INTEGER, position INTEGER, type INTEGER);
        CREATE TABLE method_refs(part INTEGER, id INTEGER, owner INTEGER, proto INTEGER, name INTEGER);
        CREATE TABLE field_refs(part INTEGER, id INTEGER, owner INTEGER, type INTEGER, name INTEGER);
        CREATE TABLE class_defs(part INTEGER, id INTEGER, flags INTEGER, superclass INTEGER);
        CREATE TABLE interfaces(part INTEGER, owner INTEGER, target INTEGER);
        CREATE TABLE method_defs(part INTEGER, id INTEGER, flags INTEGER, code_offset INTEGER);
        CREATE TABLE field_defs(part INTEGER, id INTEGER, flags INTEGER);
        CREATE TABLE calls(part INTEGER, caller INTEGER, target INTEGER, count INTEGER);
        CREATE TABLE field_access(part INTEGER, caller INTEGER, target INTEGER, count INTEGER);
        ''')
    for p in sorted(a.directory.glob('*.apk')):
        r=inspect(p,db);results.append(r);print(r['filename'],r['package'],r['root_dex'],r['embedded_dex'],r['dex_totals']['classes'],r['dex_totals']['defined_methods'],flush=True)
    report={'schema':1,'scope':'static only; no execution; per-DEX relationship counts and optional local metadata graph','apps':results}
    if db:
        db.commit()
        report['graph_counts']={t:db.execute('SELECT count(*) FROM '+t).fetchone()[0] for t in ('parts','types','prototypes','parameters','method_refs','field_refs','class_defs','interfaces','method_defs','field_defs','calls','field_access')}
        report['graph_counts']['invoke_occurrences']=db.execute('SELECT sum(count) FROM calls').fetchone()[0]
        report['graph_counts']['field_occurrences']=db.execute('SELECT sum(count) FROM field_access').fetchone()[0]
        totals=collections.Counter()
        for app in results:totals.update(app['dex_totals'])
        checks={'class_defs':'classes','method_defs':'defined_methods','field_defs':'defined_fields','interfaces':'interface_edges','invoke_occurrences':'invoke_instructions','field_occurrences':'field_reference_instructions'}
        for key,counter in checks.items():
            if report['graph_counts'][key]!=totals[counter]:raise ValueError(f'graph mismatch: {key}')
        integrity=db.execute('PRAGMA quick_check').fetchone()[0]
        if integrity!='ok':raise ValueError(integrity)
        report['validation']={**{k+'_reconciled':True for k in checks},'sqlite_quick_check':integrity,'runtime':'NOT_RUN'}
        db.close()
    a.output.write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
if __name__=='__main__':main()
