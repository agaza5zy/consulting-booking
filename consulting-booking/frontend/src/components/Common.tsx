import {Alert,Button,Empty,Space,Spin,Tag,Typography} from 'antd';
import {ReactNode} from 'react';
import {statuses,errorText} from '../utils/format';
export function StatusBadge({status}:{status:string}){const colors:Record<string,string>={PENDING:'gold',CONFIRMED:'blue',COMPLETED:'green',NO_SHOW:'red',IN_PROGRESS:'purple',OPEN:'green',HELD:'gold',BOOKED:'blue'};return <Tag bordered={false} color={colors[status]||'default'}>{statuses[status]||status}</Tag>}
export function Heading({eyebrow,title,description,action}:{eyebrow?:string;title:string;description?:string;action?:ReactNode}){return <div className="page-heading"><div>{eyebrow&&<div className="eyebrow">{eyebrow}</div>}<h1>{title}</h1>{description&&<p>{description}</p>}</div>{action}</div>}
export function QueryState({loading,error,retry}:{loading:boolean;error:unknown;retry?:()=>void}){if(loading)return <div className="loading"><Spin size="large"/></div>;if(error)return <Alert type="error" showIcon message="Không thể tải dữ liệu" description={errorText(error)} action={<Button onClick={retry}>Thử lại</Button>}/>;return null}
export const NoData=({text='Chưa có dữ liệu'}:{text?:string})=><Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={text}/>;
export function Brand(){return <div className="brand"><span className="brand-mark">P<span>+</span></span><div className="brand-copy"><strong>PTIT <span className="brand-connect">Connect</span></strong><small>ĐỒNG HÀNH CÙNG SINH VIÊN</small></div></div>}
export function Note({children}:{children:ReactNode}){return <Typography.Paragraph type="secondary">{children}</Typography.Paragraph>}
