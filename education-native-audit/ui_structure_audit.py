#!/usr/bin/env python3
"""Aggregate actual resource UI roots and runtime framework evidence; no resource contents exported."""
import argparse,collections,json,pathlib,zipfile,xml.etree.ElementTree as ET
from split_audit import manifest_nodes
ROOTS_VIEW={'LinearLayout','RelativeLayout','FrameLayout','ScrollView','HorizontalScrollView','ConstraintLayout','CoordinatorLayout','RecyclerView','View','TextView','ImageView','Button','EditText','ViewStub','merge','layout','fragment','ViewPager','GridLayout','TableLayout','SurfaceView','WebView','ComposeView','CardView','MaterialCardView','DrawerLayout','NestedScrollView','ListView','Space','ProgressBar','AppBarLayout','Toolbar','Switch','CheckBox','RadioGroup','RadioButton','SeekBar','ViewPager2','MotionLayout','ConstraintHelper','TabLayout','BottomNavigationView','ImageButton','AutoCompleteTextView','SearchView','MaterialButton','TextInputLayout','TextInputEditText','FloatingActionButton','ShapeableImageView','Chip','ChipGroup','CheckedTextView','RatingBar','Spinner','ActionMenuView','PreferenceScreen','PreferenceCategory'}
RESOURCE_ROOTS={'selector','shape','vector','animated-vector','layer-list','inset','ripple','bitmap','clip','scale','animation-list','animated-selector','rotate','adaptive-icon','gradient','transition','transitionSet','set','objectAnimator','animator','translate','alpha','rotate','scale','pathInterpolator','resources','font-family','color','item','integer-array','string-array','array','level-list','animated-rotate','nine-patch','animated-image'}
def categorized(root):
 short=root.split('.')[-1]
 if short in ROOTS_VIEW or short.endswith(('Layout','View','Button','Fragment','Container','Text','Widget')):return 'view_or_layout'
 if root in RESOURCE_ROOTS:return 'visual_or_other_resource'
 if root in {'navigation','menu'}:return root
 return 'other_or_unclassified'
def main():
 p=argparse.ArgumentParser();p.add_argument('sets',type=pathlib.Path);p.add_argument('inventory',type=pathlib.Path);p.add_argument('output',type=pathlib.Path);a=p.parse_args()
 prev={x['package']:x for x in json.loads(a.inventory.read_text())['apps']};out=[]
 for d in sorted(a.sets.iterdir()):
  if not d.is_dir():continue
  counts=collections.Counter();view_tags=collections.Counter();parse_fail=0;declared_layout_paths=0;libs=set();bundles=set();activities=0;launchers=0
  for apk in sorted(d.glob('*.apk')):
   with zipfile.ZipFile(apk) as z:
    manifest=manifest_nodes(z.read('AndroidManifest.xml'));activities+=sum(n in ('activity','activity-alias') for n,_ in manifest);launchers+=sum(n=='category' and x.get('name')=='android.intent.category.LAUNCHER' for n,x in manifest)
    for n in z.namelist():
     if n.startswith('lib/') and n.endswith('.so'):libs.add(n.split('/')[-1])
     if n in ('assets/index.android.bundle','assets/flutter_assets/AssetManifest.bin','assets/flutter_assets/AssetManifest.json'):bundles.add(n)
     if not n.startswith('res/') or not n.endswith('.xml'):continue
     declared_layout_paths+=n.startswith('res/layout')
     try:
      raw=z.read(n)
      if raw[:2]==b'\x03\x00':nodes=manifest_nodes(raw)
      else:nodes=[(el.tag.split('}')[-1],el.attrib) for el in ET.fromstring(raw).iter()]
      if not nodes:raise ValueError('empty')
      category=categorized(nodes[0][0]);counts[category]+=1
      if category=='view_or_layout':
       for tag,attrs in nodes:
        short=tag.split('.')[-1]
        if short in ROOTS_VIEW:view_tags[short]+=1
        elif tag=='view':view_tags['generic_view']+=1
        else:view_tags['other_view_or_attribute']+=1
     except (ValueError,IndexError,TypeError,ET.ParseError):parse_fail+=1
  evidence={'flutter_engine':'libflutter.so' in libs,'flutter_aot':'libapp.so' in libs,'react_native_engine':any(n.startswith('libreactnative') for n in libs),'hermes_engine':any(n.startswith('libhermes') for n in libs),'react_native_bundle':'assets/index.android.bundle' in bundles,'flutter_asset_manifest':any(x.startswith('assets/flutter_assets/') for x in bundles)}
  result={'package':d.name,'activity_or_alias_declared':activities,'launcher_category_declarations':launchers,'resource_xml_parsed':sum(counts.values()),'resource_xml_parse_failures':parse_fail,'resource_xml_categories':dict(counts),'layout_path_count':declared_layout_paths,'view_tag_counts':dict(view_tags),'prior_dex_framework_markers':prev[d.name]['framework_evidence'],'packaged_runtime_evidence':evidence,'distinct_native_library_names':len(libs),'runtime_ui_screen_count':'UNKNOWN_NOT_RUN'}
  out.append(result);print(d.name,dict(counts),evidence,flush=True)
 a.output.write_text(json.dumps({'scope':'compiled XML resource and engine evidence only; not actual runtime screen count','apps':out},indent=2)+'\n')
if __name__=='__main__':main()
