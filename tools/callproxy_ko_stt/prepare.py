import pathlib,sys,json,zipfile,hashlib,shutil,re
base=pathlib.Path(sys.argv[1])
archive=pathlib.Path(sys.argv[2])
manifest_file=pathlib.Path(sys.argv[3])
source=pathlib.Path(sys.argv[4])
out=pathlib.Path(sys.argv[5]);out.mkdir(exist_ok=True,parents=True)
manifest=json.loads(manifest_file.read_text())
expected={
'decoder-epoch-99-avg-1.onnx':'b29cfb4575141e50a30a22b2c4579934f3d4f45b83c9c8c08c3aef5a3fa7abfc',
'encoder-epoch-99-avg-1.int8.onnx':'8d0b1aa24fbedd4e3948564ab7facd151b8ce9b0c48fc987c541de2de3af5697',
'joiner-epoch-99-avg-1.int8.onnx':'128b80a66a1f718488af8560f9d15895109b99ff3e573f0a0130e03774ef1ced',
'tokens.txt':'016bdf0965029263b7ad01b742366ee542ef0bef38261510e8176ff6f2e9e668'}
assert {f['name']:f['sha256'] for f in manifest['files']}==expected
with zipfile.ZipFile(archive) as z:
    for f in manifest['files']:
        with z.open('models/asr_c1/'+f['name']) as stream:
            assert hashlib.file_digest(stream,'sha256').hexdigest()==f['sha256']
        assert z.getinfo('models/asr_c1/'+f['name']).file_size==f['bytes']
with zipfile.ZipFile(base) as z:
    m=json.loads(z.read('assets/model-manifest.json'))
c=m['components']['asr_c1']
roles={f['name']:f['role'] for f in c['files']}
c['files']=[dict(f,role=roles[f['name']]) for f in manifest['files']]
c['total_bytes']=sum(f['bytes'] for f in c['files'])
c['role']='한국어 스트리밍 음성 인식'
c['upstream_dir']=manifest['source']
c.pop('apk_asset_dir',None)
m['runtime_params']['asr_c1'].update(decoding_method='greedy_search',modeling_unit='cjkchar',hotwords_asset='',hotwords_score=0.0)
(out/'model-manifest.json').write_text(json.dumps(m,ensure_ascii=False,indent=2))
llm=m['components']['llm_observer_v2']['files'][0]
llm_path='observer_v2f/'+llm['name']
specs=''.join('        new Spec("asr_c1/%s",%dL,"%s"),\n'%(f['name'],f['bytes'],f['sha256']) for f in c['files'])
j=source.read_text()
j,n=re.subn(r'(?m)^        new Spec\("asr_c1/.*\n(?:        new Spec\("asr_c1/.*\n)*',lambda _:specs,j);assert n==1
j=j.replace('".hitel-models-v1"','".hitel-models-ko-v2"')
j=j.replace('AI 모델 ZIP 선택','AI 모델 ZIP 선택').replace('약 650MB 이상','약 750MB 이상')
# Allow either the Korean STT-only ZIP when a verified LLM is already stored,
# or the full Korean model bundle on a clean install.
j=j.replace('if(seen.size()!=SPECS.length)throw new IOException("필수 모델 파일이 누락되었습니다.");',
'''for(Spec s:SPECS){
                if(seen.contains(s.name))continue;
                if(!s.name.startsWith("observer_v2f/"))throw new IOException("한국어 STT 모델 파일 누락: "+s.name);
                File old=new File(dest,s.name);
                if(!old.isFile()||old.length()!=s.bytes)throw new IOException("LLM이 없습니다. 전체 한국어 모델 ZIP을 선택해 주세요.");
                MessageDigest md=MessageDigest.getInstance("SHA-256");
                try(InputStream in=new FileInputStream(old)){int k;while((k=in.read(buf))!=-1)md.update(buf,0,k);}
                if(!hex(md.digest()).equals(s.sha))throw new IOException("기존 LLM 무결성 오류. 전체 한국어 모델 ZIP을 선택해 주세요.");
                Log.i(TAG,"EXISTING_LLM_REUSED");
            }''')
j=j.replace('File src=new File(temp,s.name),dst=new File(dest,s.name),p=dst.getParentFile();','if(!seen.contains(s.name))continue;\n                File src=new File(temp,s.name),dst=new File(dest,s.name),p=dst.getParentFile();')
assert 'EXISTING_LLM_REUSED' in j and '.hitel-models-ko-v2' in j
(out/'ExternalModels.java').write_text(j)
print('KOREAN_ASR_MANIFEST_BYTES',c['total_bytes'])
print('FULL_MODEL_BYTES',c['total_bytes']+llm['bytes'])
