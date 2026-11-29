import sys,json,gzip,hashlib,struct
from pathlib import Path
from elftools.elf.elffile import ELFFile
from elftools.dwarf.callframe import FDE
import lief,capstone
mode,fn,out=sys.argv[1:];p=Path(fn);out=Path(out);out.mkdir(parents=True,exist_ok=True)
if mode=="lief":
 b=lief.parse(str(p));assert b is not None
 def obj(s,keys):return {k:str(getattr(s,k,"")) for k in keys}
 d={"version":lief.__version__,"sha256":hashlib.sha256(p.read_bytes()).hexdigest(),"header":str(b.header),"sections":[obj(s,["name","virtual_address","offset","size","flags","type"]) for s in b.sections],"segments":[obj(s,["type","virtual_address","file_offset","physical_size","virtual_size","flags"]) for s in b.segments],"symbols":[obj(s,["name","value","size","binding","type","shndx"]) for s in b.symbols],"relocations":[dict(obj(r,["address","type","addend","size"]),symbol=r.symbol.name if r.has_symbol else "") for r in b.relocations],"libraries":list(b.libraries)}
 (out/"lief.json").write_text(json.dumps(d,ensure_ascii=False,indent=2));print("LIEF",p.name,len(d["symbols"]),len(d["relocations"]))
else:
 with p.open("rb") as f:
  e=ELFFile(f); assert e["e_machine"]=="EM_AARCH64"
  ranges=[]
  try:ranges=[(int(x["initial_location"]),int(x["address_range"])) for x in e.get_dwarf_info().EH_CFI_entries() if isinstance(x,FDE) and x["address_range"]>0]
  except Exception as ex: print("FDE_ERROR",repr(ex))
  with (out/"fde.tsv").open("w") as o:
   o.write("address\tsize\n")
   for a,n in sorted(set(ranges)):o.write(f"{a:x}\t{n}\n")
  if mode=="fde":sys.exit(0)
  md=capstone.Cs(capstone.CS_ARCH_ARM64,capstone.CS_MODE_LITTLE_ENDIAN);md.skipdata=True
  insn=direct=indirect=0
  with gzip.open(out/"instructions.tsv.gz","wt") as o,gzip.open(out/"calls.tsv.gz","wt") as c:
   o.write("section\taddress\tbytes\tmnemonic\toperands\n");c.write("address\tkind\toperand\n")
   for s in e.iter_sections():
    if not int(s["sh_flags"])&4 or not s["sh_size"]:continue
    for a,n,mn,op in md.disasm_lite(s.data(),s["sh_addr"]):
     insn+=1;o.write(f"{s.name}\t{a:x}\t{n}\t{mn}\t{op}\n")
     if mn=="bl" or mn.startswith("blr"):
      if mn=="bl":direct+=1
      else:indirect+=1
      c.write(f"{a:x}\t{mn}\t{op}\n")
  d={"version":capstone.__version__,"sha256":hashlib.sha256(p.read_bytes()).hexdigest(),"instructions_including_skipdata":insn,"direct_calls":direct,"indirect_calls":indirect,"fde_ranges":len(set(ranges))}
  (out/"capstone-summary.json").write_text(json.dumps(d,indent=2));print("CAPSTONE",p.name,d)
