import {useState} from 'react';
import {Button,Card,Col,DatePicker,Form,Input,InputNumber,List,Modal,Pagination,Progress,Rate,Row,Select,Space,Switch,Tag} from 'antd';
import {api} from '../api/client';
import type {Department,Field,Lecturer,Page,Slot,Topic} from '../api/types';
import {Heading,NoData,QueryState} from '../components/Common';
import {useAction,useApi} from '../hooks/useApi';
import {dayjs,formatDate,modes,nowVN} from '../utils/format';

const labels:Record<string,string>={
 OPEN:'Đang mở',FULL:'Đã đầy',CANCELLED:'Đã hủy',IN_PROGRESS:'Đang diễn ra',COMPLETED:'Đã hoàn thành',
 REGISTERED:'Đã đăng ký',ATTENDED:'Đã tham dự',NO_SHOW:'Vắng mặt'
};
type Action='register'|'unregister'|'feedback'|'cancel'|'result';
type Filter={q?:string;departmentId?:number;fieldId?:number;lecturerId?:number;mode?:string;from?:string;to?:string;onlyAvailable?:boolean};
const options=[{value:'OFFLINE',label:'Trực tiếp'},{value:'ONLINE',label:'Trực tuyến'}];
const datePattern='YYYY-MM-DDTHH:mm:ss';

export function TopicsPage({kind='discover',embedded=false}:{kind?:'discover'|'mine'|'lecturer'|'admin';embedded?:boolean}) {
 const [page,setPage]=useState(0);
 const [filter,setFilter]=useState<Filter>({});
 const [selected,setSelected]=useState<number>();
 const [create,setCreate]=useState(false);
 const manage=kind==='lecturer';
 const endpoint=kind==='admin'?'/admin/topics':manage?'/lecturer/topics':'/topics';
 const query=useApi<Page<Topic>>('topics-'+kind,kind==='mine'?'/topics/mine':endpoint,{...filter,page,size:9});
 const fields=useApi<Field[]>('fields','/fields',undefined,kind==='discover'||create);
 const departments=useApi<Department[]>('departments','/departments',undefined,kind==='discover');
 const [lecturerQuery,setLecturerQuery]=useState('');
 const lecturers=useApi<Page<Lecturer>>('topic-lecturers','/lecturers',{q:lecturerQuery,size:20},kind==='discover');
 const update=(value:Filter)=>{setPage(0);setFilter(current=>({...current,...value}))};
 return <>
  {!embedded&&<Heading eyebrow="TƯ VẤN" title={manage?'Buổi theo chủ đề':'Tư vấn theo chủ đề'}
   description={manage?'Mở buổi tư vấn và theo dõi đăng ký.':'Tìm buổi tư vấn theo nội dung bạn quan tâm.'}
   action={manage&&<Button type="primary" onClick={()=>setCreate(true)}>Mở buổi tư vấn</Button>}/>}
  {kind==='discover'&&<div className="filter-bar">
   <Input.Search aria-label="Tìm chủ đề" placeholder="Tìm chủ đề hoặc thẻ" allowClear onSearch={q=>update({q})} style={{width:220}}/>
   <Select aria-label="Khoa" placeholder="Tất cả khoa" allowClear options={departments.data?.map(d=>({value:d.id,label:d.name}))} onChange={departmentId=>update({departmentId})}/>
   <Select aria-label="Lĩnh vực" placeholder="Tất cả lĩnh vực" allowClear options={fields.data?.map(f=>({value:f.id,label:f.name}))} onChange={fieldId=>update({fieldId})}/>
   <Select aria-label="Giảng viên" placeholder="Tìm giảng viên" allowClear showSearch filterOption={false}
    options={lecturers.data?.content.map(l=>({value:l.profile.id,label:l.profile.fullName}))}
    onSearch={setLecturerQuery} onChange={lecturerId=>update({lecturerId})}/>
   <Select aria-label="Hình thức" placeholder="Hình thức" allowClear options={options} onChange={mode=>update({mode})}/>
   <DatePicker.RangePicker aria-label="Khoảng ngày tư vấn" format="DD/MM/YYYY" onChange={range=>update({
    from:range?.[0]?.startOf('day').format(datePattern),to:range?.[1]?.add(1,'day').startOf('day').format(datePattern)
   })}/>
   <Space><Switch aria-label="Chỉ còn chỗ" onChange={onlyAvailable=>update({onlyAvailable})}/> Còn chỗ</Space>
  </div>}
  <QueryState loading={query.isLoading} error={query.error} retry={()=>void query.refetch()}/>
  {query.data?.content.length===0&&<NoData text="Chưa có buổi tư vấn phù hợp."/>}
  <Row gutter={[16,16]}>{query.data?.content.map(t=><Col key={t.id} xs={24} md={12} xl={8}>
   <Card title={t.topic} extra={<Tag>{labels[t.registrationStatus??t.status]}</Tag>}>
    <p>{[t.lecturerName,t.departmentName].filter(Boolean).join(' · ')}</p>
    <p>{formatDate(t.startTime)} · {modes[t.mode]}{t.location&&' · '+t.location}</p>
    {t.tags&&<p>{t.tags}</p>}
    <Progress percent={Math.round(100*t.registered/t.maxParticipants)} format={()=>t.registered+'/'+t.maxParticipants}/>
    <p>Hạn đăng ký {formatDate(t.registrationDeadline)}</p><p>Đóng đăng ký trước {t.registerBeforeHours} giờ · Hủy trước {t.cancelBeforeHours} giờ</p>
    <Button type={t.status==='OPEN'&&kind==='discover'?'primary':'default'} onClick={()=>setSelected(t.id)}>
     {kind==='discover'&&t.status==='OPEN'&&!t.registrationStatus?'Xem và đăng ký':'Chi tiết'}
    </Button>
   </Card>
  </Col>)}</Row>
  <Pagination className="mt" current={page+1} pageSize={9} total={query.data?.totalElements}
   showSizeChanger={false} onChange={value=>setPage(value-1)}/>
  {selected!==undefined&&<TopicDetail key={selected} id={selected} manage={manage||kind==='admin'} readOnly={kind==='admin'} onClose={()=>setSelected(undefined)}/>}
  {create&&<CreateTopic fields={fields.data??[]} onClose={()=>setCreate(false)}/>}
 </>;
}

function CreateTopic({fields,onClose}:{fields:Field[];onClose:()=>void}) {
 const [form]=Form.useForm();
 const [page,setPage]=useState(0);
 const slots=useApi<Page<Slot>>('topic-slots','/lecturer/slots',{page,size:40,sort:'startTime'});
 const slotId=Form.useWatch('slotId',form);
 const slot=slots.data?.content.find(s=>s.id===slotId);
 const create=useAction(async(data:object)=>{await api.post('/lecturer/topics',data);onClose()});
 return <Modal open title="Mở buổi theo chủ đề" onCancel={onClose} onOk={()=>form.submit()} confirmLoading={create.isPending} okText="Mở buổi" cancelText="Quay lại">
  <QueryState loading={slots.isLoading} error={slots.error} retry={()=>void slots.refetch()}/>
  <Form form={form} layout="vertical" onFinish={value=>create.mutate(value)} initialValues={{minParticipants:1,maxParticipants:8}}>
   <Form.Item name="slotId" label="Khung giờ" rules={[{required:true}]}>
    <Select options={slots.data?.content.filter(s=>s.status==='OPEN'&&nowVN().isBefore(dayjs.tz(s.startTime,'Asia/Ho_Chi_Minh')))
     .map(s=>({value:s.id,label:formatDate(s.startTime)+' · '+modes[s.mode]}))}
     onChange={()=>form.setFieldValue('mode',undefined)}/>
   </Form.Item>
   <Pagination size="small" current={page+1} pageSize={40} total={slots.data?.totalElements} showSizeChanger={false} onChange={v=>setPage(v-1)}/>
   <Form.Item name="topic" label="Chủ đề" rules={[{required:true,whitespace:true}]}><Input maxLength={200}/></Form.Item>
   <Form.Item name="tags" label="Thẻ"><Input maxLength={200}/></Form.Item>
   <Form.Item name="description" label="Mô tả"><Input.TextArea maxLength={1000}/></Form.Item>
   <Form.Item name="fieldId" label="Lĩnh vực"><Select allowClear options={fields.map(f=>({value:f.id,label:f.name}))}/></Form.Item>
   <Form.Item name="mode" label="Hình thức" rules={[{required:true}]}>
    <Select options={options.filter(o=>!slot||slot.mode==='BOTH'||o.value===slot.mode)}/>
   </Form.Item>
   <Form.Item noStyle shouldUpdate>{({getFieldValue})=>getFieldValue('mode')==='ONLINE'
    ?<Form.Item name="meetingLink" label="Liên kết họp" extra="Để trống để dùng liên kết của khung giờ."><Input maxLength={255}/></Form.Item>
    :<Form.Item name="location" label="Địa điểm" extra="Để trống để dùng địa điểm của khung giờ."><Input maxLength={100}/></Form.Item>
   }</Form.Item>
   <Space align="start">
    <Form.Item name="minParticipants" label="Sĩ số tối thiểu" rules={[{required:true}]}><InputNumber min={1} max={200} precision={0}/></Form.Item>
    <Form.Item name="maxParticipants" label="Sĩ số tối đa" rules={[{required:true}]}><InputNumber min={1} max={200} precision={0}/></Form.Item>
   </Space>
  </Form>
 </Modal>;
}

function TopicDetail({id,manage,readOnly,onClose}:{id:number;manage:boolean;readOnly:boolean;onClose:()=>void}) {
 const url=(manage?'/lecturer/topics/':'/topics/')+id;
 const query=useApi<Topic>('topic-'+manage+'-'+id,url);
 const [action,setAction]=useState<Action>();
 const [form]=Form.useForm();
 const mutation=useAction(async(values:Record<string,unknown>)=>{
  if(!action)return;
  const payload=action==='result'?{...values,attendance:query.data?.participants
   .filter(p=>p.status==='REGISTERED').map(p=>({studentId:p.studentId,status:values['attendance-'+p.studentId]}))}:values;
  await api.post(url+'/'+action,payload);
  setAction(undefined);
  form.resetFields();
 });
 const t=query.data;
 const now=nowVN();
 const start=t?dayjs.tz(t.startTime,'Asia/Ho_Chi_Minh'):now;
 const open=t?.status==='OPEN'||t?.status==='FULL';
 const canCancel=open&&t&&!now.add(t.cancelBeforeHours,'hour').isAfter(start);
 const begin=(next:Action)=>{form.resetFields();setAction(next)};
 return <Modal open width={680} title={t?.topic??'Chi tiết buổi tư vấn'} onCancel={onClose} footer={<Button onClick={onClose}>Đóng</Button>}>
  <QueryState loading={query.isLoading} error={query.error} retry={()=>void query.refetch()}/>
  {t&&<>
   <Tag>{labels[t.status]}</Tag>
   {t.registrationStatus&&<Tag>{labels[t.registrationStatus]}</Tag>}
   <p>{t.lecturerName} · {formatDate(t.startTime)} · {modes[t.mode]}</p>
   {t.location&&<p>{t.location}</p>}
   {t.meetingLink&&<p><a href={t.meetingLink} target="_blank" rel="noreferrer">Mở liên kết họp</a></p>}
   <p>Hạn đăng ký {formatDate(t.registrationDeadline)}</p><p>Đóng đăng ký trước {t.registerBeforeHours} giờ · Hủy trước {t.cancelBeforeHours} giờ</p>
   <p>{t.registered}/{t.maxParticipants} đã đăng ký</p>
   {t.description&&<p className="pre-line">{t.description}</p>}
   {t.cancelReason&&<p>Lý do hủy: {t.cancelReason}</p>}
   {t.resultNote&&<p className="pre-line">{t.resultNote}</p>}
   {t.followUpNote&&<p className="pre-line">{t.followUpNote}</p>}
   {manage&&<List header="Người đăng ký" dataSource={t.participants} locale={{emptyText:'Chưa có người đăng ký'}}
    renderItem={p=><List.Item><div><b>{p.name}</b> · {labels[p.status]}{p.question&&<p>{p.question}</p>}</div></List.Item>}/>}
   {!action&&<Space wrap>
    {!manage&&t.status==='OPEN'&&t.registrationStatus!=='REGISTERED'&&!now.isAfter(dayjs.tz(t.registrationDeadline,'Asia/Ho_Chi_Minh'))&&
     <Button type="primary" onClick={()=>begin('register')}>Đăng ký</Button>}
    {!manage&&t.status==='FULL'&&t.registrationStatus!=='REGISTERED'&&<Button disabled>Đã đầy</Button>}
    {!manage&&t.registrationStatus==='REGISTERED'&&canCancel&&<Button onClick={()=>begin('unregister')}>Hủy đăng ký</Button>}
    {!manage&&t.status==='COMPLETED'&&t.registrationStatus==='ATTENDED'&&
     !now.isAfter(dayjs.tz(t.endTime,'Asia/Ho_Chi_Minh').add(7,'day'))&&<Button onClick={()=>begin('feedback')}>Đánh giá</Button>}
    {manage&&!readOnly&&canCancel&&<Button danger onClick={()=>begin('cancel')}>Hủy buổi</Button>}
    {manage&&!readOnly&&(open||t.status==='IN_PROGRESS')&&!now.isBefore(start)&&<Button type="primary" onClick={()=>begin('result')}>Ghi kết quả và điểm danh</Button>}
   </Space>}
   {action&&<Form form={form} className="mt" layout="vertical" onFinish={v=>mutation.mutate(v)}>
    {action==='register'&&<Form.Item name="question" label="Câu hỏi muốn được giải đáp"><Input.TextArea maxLength={500}/></Form.Item>}
    {action==='unregister'&&<p>Xác nhận hủy đăng ký buổi tư vấn này?</p>}
    {action==='cancel'&&<Form.Item name="reason" label="Lý do hủy" rules={[{required:true,whitespace:true}]}><Input.TextArea maxLength={255}/></Form.Item>}
    {action==='feedback'&&<>
     <Form.Item name="rating" label="Số sao" rules={[{required:true}]}><Rate allowClear={false}/></Form.Item>
     <Form.Item name="comment" label="Nhận xét"><Input.TextArea maxLength={500}/></Form.Item>
    </>}
    {action==='result'&&<>
     <Form.Item name="resultNote" label="Kết quả" rules={[{required:true,whitespace:true}]}><Input.TextArea maxLength={1000}/></Form.Item>
     <Form.Item name="followUpNote" label="Việc tiếp theo"><Input.TextArea maxLength={1000}/></Form.Item>
     {t.participants.filter(p=>p.status==='REGISTERED').map(p=><Form.Item name={'attendance-'+p.studentId} key={p.studentId}
      label={p.name} rules={[{required:true}]}><Select options={[{value:'ATTENDED',label:'Đã tham dự'},{value:'NO_SHOW',label:'Vắng mặt'}]}/></Form.Item>)}
    </>}
    <Space><Button htmlType="submit" type="primary" loading={mutation.isPending}>Xác nhận</Button><Button onClick={()=>setAction(undefined)}>Quay lại</Button></Space>
   </Form>}
  </>}
 </Modal>;
}
