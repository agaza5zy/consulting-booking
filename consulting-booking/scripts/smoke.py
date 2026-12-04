"""Local development smoke flow; creates clearly named demo users. Standard library only."""
import os, json, time, email, urllib.request, urllib.error, datetime, base64
from pathlib import Path
root=Path(__file__).resolve().parents[1]
settings=dict(line.split('=',1) for line in (root/'.env').read_text().splitlines() if line and not line.startswith('#') and '=' in line)
base=os.getenv('SMOKE_BASE_URL','http://127.0.0.1:'+settings.get('BACKEND_PORT','18080'))
mailbase='http://127.0.0.1:'+os.getenv('MAILHOG_PORT',settings.get('MAILHOG_PORT','18025'))
booking_times=[]
def request(method,path,body=None,token=None):
    headers={'Content-Type':'application/json'}
    if token: headers['Authorization']='Bearer '+token
    data=json.dumps(body).encode() if body is not None else None
    start=time.perf_counter()
    try:
        with urllib.request.urlopen(urllib.request.Request(base+'/api'+path,data=data,headers=headers,method=method),timeout=30) as response:
            data=response.read()
            if method=='POST' and path=='/appointments': booking_times.append(round((time.perf_counter()-start)*1000,1))
            return json.loads(data) if data else None
    except urllib.error.HTTPError as exc:
        detail=json.loads(exc.read())
        raise RuntimeError(detail.get('errorCode','HTTP_ERROR')+': '+detail.get('message','')) from None
def login(address,password): return request('POST','/auth/login',{'email':address,'password':password})
def change(session,old,new):
    request('POST','/auth/change-password',{'oldPassword':old,'newPassword':new},session['token'])
def mail_password(address):
    for _ in range(75):
        with urllib.request.urlopen(mailbase+'/api/v2/messages') as response: items=json.load(response)['items']
        for item in items:
            if any(t['Mailbox']+'@'+t['Domain']==address for t in item['To']):
                message=email.message_from_string(item['Raw']['Data'])
                payload=message.get_payload(decode=True)
                text=payload.decode(message.get_content_charset() or 'utf-8') if payload else str(message.get_payload())
                for line in text.splitlines():
                    if line.startswith('Mật khẩu tạm: '): return line.split(': ',1)[1].strip()
        time.sleep(.2)
    raise RuntimeError('Không nhận được email cấp tài khoản trong MailHog')
deadline=time.monotonic()+45
while time.monotonic()<deadline:
    try:
        urllib.request.urlopen(base+'/api/me',timeout=1).close()
        break
    except urllib.error.HTTPError as exc:
        if exc.code==401: break
    except OSError: pass
    time.sleep(.5)
else: raise RuntimeError('Backend chưa sẵn sàng sau 45 giây')
admin_email=settings['BOOTSTRAP_ADMIN_EMAIL']
try: admin=login(admin_email,'AdminConnect2026')
except RuntimeError:
    admin=login(admin_email,settings['BOOTSTRAP_ADMIN_PASSWORD'])
    change(admin,settings['BOOTSTRAP_ADMIN_PASSWORD'],'AdminConnect2026')
at=admin['token']
demo_password=os.getenv('DEMO_PASSWORD', settings.get('DEMO_PASSWORD','DemoConnect2026'))
seeded=bool(request('GET','/admin/users?q=lecturer.demo@ptit.demo',token=at)['content'])
if seeded:
    ls=login('lecturer.demo@ptit.demo',demo_password)
else:
    lecturer_email='lecturer.demo@ptit.local'
    lecturers=request('GET','/admin/users?q='+lecturer_email,token=at)['content']
    if not lecturers:
        request('POST','/admin/users',{'email':lecturer_email,'fullName':'Nguyễn Minh An (Demo)','phone':'0900000001','role':'LECTURER','code':'GVDEMO01','departmentId':1},at)
        temporary=mail_password(lecturer_email)
        ls=login(lecturer_email,temporary)
        change(ls,temporary,'LecturerConnect2026')
    else:
        ls=login(lecturer_email,'LecturerConnect2026')
lt=ls['token']
request('PUT','/me',{'academicTitle':'TS.','officeRoom':'A203','bio':'Hồ sơ minh họa trong môi trường phát triển. Đồng hành cùng sinh viên về kế hoạch học tập, nghiên cứu và định hướng nghề nghiệp.','fieldIds':[1,2,3]},lt)
if request('GET','/lecturer/slots',token=lt)['totalElements']==0:
    now=datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=7))).replace(tzinfo=None)
    start=(now+datetime.timedelta(days=2)).replace(hour=9,minute=0,second=0,microsecond=0)
    request('POST','/lecturer/slots',{'startTime':start.isoformat(),'endTime':(start+datetime.timedelta(hours=3)).isoformat(),'repeatUntil':(start+datetime.timedelta(weeks=2)).date().isoformat(),'mode':'BOTH','location':'Phòng A203 · PTIT TP.HCM','meetingLink':'https://example.org/ptit-demo'},lt)
if seeded:
    ss=login('sv28@ptit.demo',demo_password)
else:
    student_email='student.demo@ptit.local'
    if not request('GET','/admin/users?q='+student_email,token=at)['content']:
        request('POST','/auth/register',{'email':student_email,'fullName':'Trần Gia Hân (Demo)','phone':'0900000002','studentCode':'SVDEMO01','className':'D26CQCN01','password':'StudentConnect2026','confirmPassword':'StudentConnect2026'})
    ss=login(student_email,'StudentConnect2026')
st=ss['token']
lecturer_id=ls['user']['id']
available=request('GET',f'/lecturers/{lecturer_id}/slots?size=30',token=st)['content']
slot=next(s for s in available if s['mode'] in ('OFFLINE','BOTH'))
if seeded:
    assert request('GET','/topics',token=st)['totalElements'] > 0
    assert request('GET','/appointments?groupOnly=true',token=lt)['totalElements'] > 0
    assert request('GET','/admin/stats',token=at)['topics']['sessions'] > 0
a=request('POST','/appointments',{'slotId':slot['id'],'fieldId':1,'topic':'Kiểm tra luồng tư vấn (Demo)','description':'Dữ liệu kiểm thử cục bộ; lịch sẽ được hủy sau khi xác nhận.','mode':'OFFLINE'},st)
png=base64.b64decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aV0kAAAAASUVORK5CYII=')
boundary='PTITSmokeBoundary2026'
multipart=('--'+boundary+'\r\nContent-Disposition: form-data; name="file"; filename="demo.png"\r\nContent-Type: image/png\r\n\r\n').encode()+png+('\r\n--'+boundary+'--\r\n').encode()
attachment=base+'/api/appointments/'+str(a['id'])+'/attachment'
with urllib.request.urlopen(urllib.request.Request(attachment,data=multipart,headers={'Authorization':'Bearer '+st,'Content-Type':'multipart/form-data; boundary='+boundary}),timeout=30) as response: assert response.status==200
with urllib.request.urlopen(urllib.request.Request(attachment,headers={'Authorization':'Bearer '+lt}),timeout=30) as response: assert response.read()==png
request('POST',f"/appointments/{a['id']}/decision",{'decision':'ACCEPT'},lt)
request('POST',f"/appointments/{a['id']}/cancel",{'reason':'Hoàn tất kiểm tra luồng đặt lịch cục bộ'},st)
assert request('GET',f"/appointments/{a['id']}",token=st)['status']=='CANCELLED'
with urllib.request.urlopen(urllib.request.Request(base+'/v3/api-docs',headers={'Authorization':'Bearer '+at}),timeout=30) as response: spec=json.load(response)
assert spec['openapi'].startswith('3.') and len(spec['paths'])>20
if os.getenv('RUN_LOAD')=='1':
    os.environ['LOAD_TOKEN']=st
    os.environ['LOAD_BASE_URL']=base
    exec(compile((root/'scripts/load_test.py').read_text(),str(root/'scripts/load_test.py'),'exec'))
checks='login, lecturer profile, slots, booking, protected attachments, confirmation, cancellation, OpenAPI'
if seeded:
    topic=next(t for t in request('GET','/topics?onlyAvailable=true',token=st)['content']
               if t['registrationStatus'] != 'REGISTERED')
    topic_path=f"/topics/{topic['id']}"
    registration=request('POST',topic_path+'/register',{'question':'Cần chuẩn bị gì?'},st)
    assert registration['registrationStatus']=='REGISTERED'
    cancellation=request('POST',topic_path+'/unregister',token=st)
    assert cancellation['registrationStatus']=='CANCELLED'

    member=login('sv27@ptit.demo',demo_password)
    group=request('POST','/appointments',{'slotId':slot['id'],'fieldId':1,'topic':'Kiểm tra lịch nhóm (Demo)',
                                          'mode':'OFFLINE','memberCodes':[member['user']['code']]},st)
    group_path=f"/appointments/{group['id']}"
    request('POST',group_path+'/group-response',{'action':'ACCEPT'},member['token'])
    viewed=request('GET',group_path,token=member['token'])
    assert viewed['group'] and any(m['studentId']==member['user']['id'] and m['status']=='ACCEPTED' for m in viewed['members'])
    request('POST',group_path+'/decision',{'decision':'ACCEPT'},lt)
    request('POST',group_path+'/cancel',{'reason':'Hoàn tất kiểm tra lịch nhóm'},st)
    checks+=', topic registration and cancellation, group invitation and acceptance'
else:
    checks+=', temporary password via MailHog for newly created account'
print('Smoke OK: '+checks+'.')
print('Booking latency (ms): '+json.dumps(booking_times))
