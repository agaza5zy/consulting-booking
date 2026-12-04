import {useState} from 'react';
import {Button,Card,List,Pagination,Tag} from 'antd';
import {Link} from 'react-router-dom';
import type {Notice,Page} from '../api/types';
import {api} from '../api/client';
import {useApi,useAction} from '../hooks/useApi';
import {Heading,QueryState} from '../components/Common';
import {formatDate} from '../utils/format';
export function NotificationsPage(){const [page,setPage]=useState(0);const q=useApi<Page<Notice>>('notifications','/notifications',{page,size:10});const read=useAction(async(id:number)=>api.patch(`/notifications/${id}/read`),'');return <><Heading eyebrow="CẬP NHẬT DÀNH CHO BẠN" title="Thông báo" description="Yêu cầu, phản hồi và nhắc lịch được cập nhật tại đây."/><QueryState loading={q.isLoading} error={q.error} retry={()=>void q.refetch()}/><Card><List dataSource={q.data?.content} locale={{emptyText:'Bạn chưa có thông báo'}} renderItem={n=><List.Item className={n.read?'':'notice-unread'} actions={[!n.read&&<Button key="read" size="small" onClick={()=>read.mutate(n.id)}>Đánh dấu đã đọc</Button>,(n.appointmentId||n.topicSessionId)&&<Link key="go" to="/appointments">{n.topicSessionId?'Xem buổi tư vấn ↗':'Xem lịch hẹn ↗'}</Link>]}><List.Item.Meta title={<>{!n.read&&<Tag color="red" bordered={false}>Mới</Tag>}{n.title}</>} description={<><p>{n.content}</p><small>{formatDate(n.createdAt)}</small></>}/></List.Item>}/><Pagination current={page+1} total={q.data?.totalElements} pageSize={10} showSizeChanger={false} onChange={v=>setPage(v-1)}/></Card></>}
