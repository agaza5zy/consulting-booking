import {useState} from 'react';
import {Alert,App,Button,Card,Descriptions,Drawer,Form,Input,List,Modal,Rate,Select,Space,Table,Tabs,Upload} from 'antd';
import {Link} from 'react-router-dom';
import {api,download} from '../api/client';
import type {Appointment,GroupMemberStatus,Page,Status} from '../api/types';
import {useApi,useAction} from '../hooks/useApi';
import {useAuth} from '../hooks/useAuth';
import {Heading,StatusBadge,QueryState} from '../components/Common';
import {dayjs,nowVN,formatDate,formatTime,modes,statuses,errorText} from '../utils/format';
import {TopicsPage} from './TopicsPage';
const memberLabels:Record<GroupMemberStatus,string>={
 INVITED:'Chưa phản hồi',ACCEPTED:'Đã chấp nhận',DECLINED:'Đã từ chối',REMOVED:'Đã rút'
};
export function AppointmentsPage(){
 const {user}=useAuth();
 
 return <Tabs items={[
  {key:'appointments',label:'Lịch cá nhân',children:<IndividualAppointments kind="individual"/>},
  {key:'groups',label:'Theo nhóm',children:<IndividualAppointments kind="group"/>},
  ...(user?.role==='STUDENT'?[{key:'invitations',label:'Lời mời nhóm',children:<IndividualAppointments kind="invited"/>}]:[]),
  {key:'topics',label:'Theo chủ đề',children:<TopicsPage kind={user?.role==='LECTURER'?'lecturer':user?.role==='ADMIN'?'admin':'mine'} embedded/>}
 ]}/>;
}
function IndividualAppointments({kind}:{kind:'individual'|'group'|'invited'}){const {user}=useAuth();const [page,setPage]=useState(0);const [status,setStatus]=useState<Status>();const [id,setId]=useState<number>();const query=useApi<Page<Appointment>>('appointments-'+kind,kind==='invited'?'/appointments/group-invitations':'/appointments',{page,size:10,status,groupOnly:kind==='group'});const student=user?.role==='STUDENT';
 return <><Heading eyebrow={user?.role==='ADMIN'?'GIÁM SÁT HỆ THỐNG':'LỊCH TRÌNH CỦA BẠN'} title={student?'Lịch hẹn của tôi':user?.role==='LECTURER'?'Yêu cầu & buổi tư vấn':'Giám sát lịch hẹn'} description="Theo dõi yêu cầu, thời gian và kết quả của từng buổi trao đổi." action={student?<Link to="/lecturers"><Button type="primary" size="large">+ Đặt lịch mới</Button></Link>:undefined}/><div className="filter-bar">{kind!=='invited'&&<Select aria-label="Trạng thái lịch" allowClear placeholder="Tất cả trạng thái" style={{minWidth:220}} options={Object.entries(statuses).filter(([k])=>!['OPEN','HELD','BOOKED','CLOSED'].includes(k)).map(([value,label])=>({value,label}))} onChange={v=>{setStatus(v);setPage(0)}}/>}<span className="muted">{query.data?.totalElements??0} lịch hẹn</span></div><QueryState loading={false} error={query.error} retry={()=>void query.refetch()}/><Card className="table-card"><Table<Appointment> rowKey="id" dataSource={query.data?.content} loading={query.isLoading} scroll={{x:850}} pagination={{current:page+1,pageSize:10,total:query.data?.totalElements,showSizeChanger:false,onChange:p=>setPage(p-1)}} columns={[{title:'Lịch tư vấn',key:'topic',render:(_,a)=><div><a onClick={()=>setId(a.id)}><b>{a.topic}</b></a><div className="cell-sub">{a.code} · {modes[a.mode]}</div></div>},{title:student?'Giảng viên':'Sinh viên',key:'person',render:(_,a)=>student?a.lecturerName:a.studentName},{title:'Thời gian',key:'time',render:(_,a)=><div>{formatDate(a.slot.startTime)}<div className="cell-sub">Đến {formatTime(a.slot.endTime)}</div></div>},{title:'Trạng thái',dataIndex:'status',render:s=><StatusBadge status={s}/>},{title:'',key:'action',render:(_,a)=><Button size="small" onClick={()=>setId(a.id)}>Chi tiết ↗</Button>}]} /></Card>{id&&<AppointmentDetail id={id} onClose={()=>setId(undefined)}/>}</>
}
function AppointmentDetail({id,onClose}:{id:number;onClose:()=>void}){const query=useApi<Appointment>(`appointment-${id}`,`/appointments/${id}`);const a=query.data;const {user}=useAuth();const {message}=App.useApp();const [action,setAction]=useState<string>();const [form]=Form.useForm();
 const mutate=useAction(async(values:Record<string,unknown>)=>{if(action==='accept')await api.post(`/appointments/${id}/decision`,{decision:'ACCEPT'});if(action==='reject')await api.post(`/appointments/${id}/decision`,{decision:'REJECT',reason:values.reason});if(action==='cancel')await api.post(`/appointments/${id}/cancel`,values);if(action==='result')await api.post(`/appointments/${id}/result`,values);if(action==='review')await api.post(`/appointments/${id}/feedback`,values);setAction(undefined);form.resetFields()},'Đã cập nhật lịch hẹn');
 const respond=useAction(async(response:'ACCEPT'|'DECLINE'|'WITHDRAW')=>{
  await api.post('/appointments/'+id+'/group-response',{action:response});
  if(response!=='ACCEPT')onClose();
 },'Đã cập nhật phản hồi');
 const ownMember=a?.members.find(m=>m.studentId===user?.id);
 const leader=a?.studentId===user?.id;
 const canRespond=a?.invitationDeadline&&['PENDING','CONFIRMED'].includes(a.status)&&
  !nowVN().isAfter(dayjs.tz(a.invitationDeadline,'Asia/Ho_Chi_Minh'));
 const upload=useAction(async(file:File)=>{const data=new FormData();data.append('file',file);return api.post(`/appointments/${id}/attachment`,data)},'Đã tải tài liệu lên');
 const open=(kind:string)=>{form.resetFields();setAction(kind)};const reached=a?!nowVN().isBefore(dayjs.tz(a.slot.startTime,'Asia/Ho_Chi_Minh')):false;
 return <Drawer open width={640} title={a?.code||'Chi tiết lịch hẹn'} onClose={onClose}><QueryState loading={query.isLoading} error={query.error} retry={()=>void query.refetch()}/>{a&&<><StatusBadge status={a.status}/><h2>{a.topic}</h2><Descriptions column={1} bordered size="small" items={[{key:'student',label:'Sinh viên',children:a.studentName},{key:'lecturer',label:'Giảng viên',children:a.lecturerName},{key:'time',label:'Thời gian',children:`${formatDate(a.slot.startTime)} – ${formatTime(a.slot.endTime)}`},{key:'mode',label:'Hình thức',children:modes[a.mode]},{key:'location',label:'Địa điểm / liên kết',children:a.mode==='ONLINE'?(a.slot.meetingLink?.match(/^https?:\/\//)?<a href={a.slot.meetingLink} target="_blank" rel="noreferrer">Mở liên kết tư vấn ↗</a>:'—'):(a.slot.location||'—')},{key:'description',label:'Mô tả',children:<span className="pre-line">{a.description||'—'}</span>},{key:'created',label:'Đã gửi lúc',children:formatDate(a.createdAt)}]}/>
 {a.group&&<Card className="mt" title="Thành viên lịch nhóm">
  {a.invitationDeadline&&<p>Hạn phản hồi {formatDate(a.invitationDeadline)}</p>}
  <List dataSource={a.members} renderItem={m=><List.Item>{m.name} · {m.code} · {m.role==='LEADER'?'Trưởng nhóm':memberLabels[m.status]}</List.Item>}/>
  {canRespond&&ownMember?.role==='MEMBER'&&<Space wrap>
   {ownMember.status==='INVITED'&&<><Button type="primary" loading={respond.isPending} onClick={()=>respond.mutate('ACCEPT')}>Chấp nhận</Button>
    <Button loading={respond.isPending} onClick={()=>respond.mutate('DECLINE')}>Từ chối</Button></>}
   {ownMember.status==='ACCEPTED'&&<Button danger loading={respond.isPending} onClick={()=>respond.mutate('WITHDRAW')}>Rút khỏi nhóm</Button>}
  </Space>}
 </Card>}
 {a.rejectReason&&<Alert className="mt" type="warning" message={`Lý do từ chối: ${a.rejectReason}`}/>} {a.cancelReason&&<Alert className="mt" type="warning" message={`Lý do hủy: ${a.cancelReason}`}/>} {(a.resultNote||a.followUpNote)&&<Card className="mt" title="Kết quả tư vấn">{a.resultNote&&<p className="pre-line">{a.resultNote}</p>}{a.followUpNote&&<><b>Việc tiếp theo</b><p className="pre-line">{a.followUpNote}</p></>}</Card>}
 <Space wrap className="mt">{a.hasAttachment&&<Button onClick={()=>void download(`/appointments/${id}/attachment`,`tai-lieu-${a.code}`).catch(e=>message.error(errorText(e)))}>↓ Tải tài liệu</Button>}{user?.role==='STUDENT'&&leader&&<Upload showUploadList={false} accept=".pdf,.docx,.png,.jpg" beforeUpload={f=>{if(f.size>5*1024*1024){void message.error('Tệp tối đa 5 MB');return Upload.LIST_IGNORE}upload.mutate(f);return false}}><Button loading={upload.isPending}>{a.hasAttachment?'Thay tài liệu':'Tải tài liệu lên'}</Button></Upload>}</Space>
 <div className="detail-actions">{user?.role==='LECTURER'&&a.status==='PENDING'&&<><Button type="primary" onClick={()=>open('accept')}>Xác nhận lịch</Button><Button danger onClick={()=>open('reject')}>Từ chối</Button></>}{(user?.role==='LECTURER'||leader)&&['PENDING','CONFIRMED'].includes(a.status)&&<Button onClick={()=>open('cancel')}>Hủy lịch</Button>}{user?.role==='LECTURER'&&['CONFIRMED','IN_PROGRESS'].includes(a.status)&&reached&&<Button type="primary" onClick={()=>open('result')}>Ghi nhận kết quả</Button>}{user?.role==='STUDENT'&&leader&&a.status==='COMPLETED'&&<Button type="primary" onClick={()=>open('review')}>Đánh giá buổi tư vấn</Button>}</div>
 <Modal open={!!action} title={{accept:'Xác nhận lịch tư vấn',reject:'Từ chối yêu cầu',cancel:'Hủy lịch hẹn',result:'Ghi nhận kết quả',review:'Đánh giá buổi tư vấn'}[action||'']} onCancel={()=>setAction(undefined)} onOk={()=>form.submit()} confirmLoading={mutate.isPending} okText="Xác nhận" cancelText="Quay lại" destroyOnHidden><Form form={form} layout="vertical" onFinish={v=>mutate.mutate(v)} initialValues={{status:'COMPLETED',rating:5}}><p>{action==='accept'?'Bạn xác nhận tham gia buổi tư vấn này?':a.topic}</p>{(action==='reject'||action==='cancel')&&<Form.Item name="reason" label="Lý do" rules={[{required:true,whitespace:true,message:'Vui lòng nhập lý do'}]}><Input.TextArea maxLength={255} rows={3} showCount/></Form.Item>}{action==='result'&&<><Form.Item name="status" label="Kết quả" rules={[{required:true}]}><Select options={[{value:'COMPLETED',label:'Hoàn thành'},{value:'NO_SHOW',label:a.group?'Trưởng nhóm vắng mặt':'Sinh viên vắng mặt'}]}/></Form.Item><Form.Item noStyle shouldUpdate>{({getFieldValue})=><Form.Item name="resultNote" label="Nội dung / kết quả" rules={[{required:getFieldValue('status')==='COMPLETED',whitespace:true,message:'Vui lòng ghi kết quả buổi tư vấn'}]}><Input.TextArea maxLength={1000} showCount rows={4}/></Form.Item>}</Form.Item><Form.Item name="followUpNote" label="Việc tiếp theo"><Input.TextArea maxLength={500} showCount/></Form.Item></>}{action==='review'&&<><Form.Item name="rating" label="Mức độ hài lòng" rules={[{required:true}]}><Rate/></Form.Item><Form.Item name="comment" label="Chia sẻ trải nghiệm"><Input.TextArea maxLength={500} showCount rows={4}/></Form.Item></>}</Form></Modal></>}</Drawer>
}
