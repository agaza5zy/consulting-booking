import {useState} from 'react';
import {Alert,Button,Card,Form,InputNumber,Modal,Switch,Table} from 'antd';
import {api} from '../api/client';
import type {Config} from '../api/types';
import {useApi,useAction} from '../hooks/useApi';
import {Heading,QueryState} from '../components/Common';
const bookingLimits:Record<string,{min:number;max:number;unit:string}>={
 TOPIC_REGISTER_BEFORE_HOURS:{min:1,max:720,unit:'giờ'},
 TOPIC_CANCEL_BEFORE_HOURS:{min:1,max:720,unit:'giờ'},
 TOPIC_MAX_PARTICIPANTS:{min:2,max:200,unit:'người'},
 SLOT_RETENTION_DAYS:{min:1,max:365,unit:'ngày'},
 GROUP_MAX_MEMBERS:{min:2,max:20,unit:'người'},
};
export function SettingsPage(){const query=useApi<Config[]>('configs','/admin/configs');const [editing,setEditing]=useState<Config>();const [form]=Form.useForm();const limit=editing?bookingLimits[editing.key]:undefined;const save=useAction(async(v:{value:number})=>{await api.put(`/admin/configs/${editing?.key}`,{value:String(v.value)});setEditing(undefined)});const toggle=useAction(async(enabled:boolean)=>api.put('/admin/configs/SLOT_CLEANUP_ENABLED',{value:enabled?'1':'0'}));return <><Heading eyebrow="QUẢN TRỊ" title="Quy định đặt lịch" description="Điều chỉnh chính sách áp dụng cho các yêu cầu mới."/><Alert className="mb" showIcon type="info" message="Lịch hẹn đã tạo giữ nguyên bản chụp quy định. Mọi thay đổi cấu hình được ghi nhật ký."/><QueryState loading={false} error={query.error} retry={()=>void query.refetch()}/><Card className="table-card"><Table<Config> rowKey="key" pagination={false} dataSource={query.data} loading={query.isLoading} scroll={{x:650}} columns={[{title:'Quy định',dataIndex:'description'},{title:'Khóa cấu hình',dataIndex:'key',render:v=><code>{v}</code>},{title:'Giá trị',dataIndex:'value',render:(v,c)=>c.key==='SLOT_CLEANUP_ENABLED'?<Switch aria-label={c.description} checked={v==='1'} loading={toggle.isPending} onChange={checked=>toggle.mutate(checked)}/>:<b>{v}{bookingLimits[c.key] ? ` ${bookingLimits[c.key].unit}` : null}</b>},{title:'',render:(_,c)=>c.key==='SLOT_CLEANUP_ENABLED'?null:<Button onClick={()=>{setEditing(c);form.setFieldsValue({value:Number(c.value)})}}>Điều chỉnh</Button>}]} /></Card><Modal open={!!editing} title={editing?.description} onCancel={()=>setEditing(undefined)} onOk={()=>form.submit()} confirmLoading={save.isPending} okText="Lưu quy định" cancelText="Quay lại"><Form form={form} layout="vertical" onFinish={v=>save.mutate(v)}><Form.Item name="value" label="Giá trị nguyên dương" rules={[{required:true}]}><InputNumber min={limit?.min??1} max={limit?.max} precision={0} style={{width:'100%'}}/></Form.Item></Form></Modal></>}
