import {useState} from 'react';
import {Card,List,Pagination,Rate} from 'antd';
import type {Feedback,Page} from '../api/types';
import {useAuth} from '../hooks/useAuth';
import {useApi} from '../hooks/useApi';
import {Heading,QueryState} from '../components/Common';
import {formatDate} from '../utils/format';
export function ReviewsPage(){const {user}=useAuth();const [page,setPage]=useState(0);const query=useApi<Page<Feedback>>('my-feedback',`/lecturers/${user?.id}/feedbacks`,{page,size:10});return <><Heading eyebrow="LẮNG NGHE ĐỂ ĐỒNG HÀNH" title="Đánh giá từ sinh viên" description="Những chia sẻ sau mỗi buổi tư vấn đã hoàn thành."/><QueryState loading={query.isLoading} error={query.error}/><Card><List dataSource={query.data?.content} locale={{emptyText:'Chưa có đánh giá'}} renderItem={f=><List.Item><div><Rate disabled value={f.rating}/><p className="pre-line">{f.comment||'Không có nhận xét.'}</p><small className="muted">Lịch hẹn #{f.appointmentId} · {formatDate(f.createdAt)}</small></div></List.Item>}/><Pagination current={page+1} pageSize={10} total={query.data?.totalElements} onChange={v=>setPage(v-1)} showSizeChanger={false}/></Card></>}
