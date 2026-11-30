import pathlib,sys,xml.etree.ElementTree as ET
root=pathlib.Path(sys.argv[1])
path=root/'AndroidManifest.xml'
ns='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',ns)
def a(key):return '{'+ns+'}'+key
t=ET.parse(path);r=t.getroot()
assert r.get('package')=='com.callproxy.assistant.s8'
app=r.find('application')
name='com.hitel.callproxy.SamsungRecordAccessibility'
assert not any(x.get(a('name'))==name for x in app.findall('service'))
svc=ET.SubElement(app,'service',{a('name'):name,a('permission'):'android.permission.BIND_ACCESSIBILITY_SERVICE',a('exported'):'true',a('label'):'삼성 녹음 자동 시작 보조'})
intent=ET.SubElement(svc,'intent-filter')
ET.SubElement(intent,'action',{a('name'):'android.accessibilityservice.AccessibilityService'})
ET.SubElement(svc,'meta-data',{a('name'):'android.accessibilityservice',a('resource'):'@xml/hitel_samsung_record'})
if not any(x.get(a('name'))=='android.permission.READ_PHONE_STATE' for x in r.findall('uses-permission')):
    r.insert(0,ET.Element('uses-permission',{a('name'):'android.permission.READ_PHONE_STATE'}))
t.write(path,encoding='utf-8',xml_declaration=True)
p=root/'res/xml/hitel_samsung_record.xml';p.parent.mkdir(parents=True,exist_ok=True)
p.write_text('''<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
 android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged|typeWindowsChanged"
 android:accessibilityFeedbackType="feedbackGeneric"
 android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
 android:packageNames="com.samsung.android.incallui"
 android:canRetrieveWindowContent="true"
 android:notificationTimeout="100" />
''')
print('SAMSUNG_RECORD_SERVICE_MANIFEST_ADDED')
