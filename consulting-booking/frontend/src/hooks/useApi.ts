import {useQuery,useMutation,useQueryClient} from '@tanstack/react-query';
import {App} from 'antd';
import {api} from '../api/client';
import {errorText} from '../utils/format';
export function useApi<T>(key:string,url:string,params?:object,enabled=true){return useQuery<T>({queryKey:[key,params],queryFn:async()=>(await api.get(url,{params})).data,enabled})}
export function useAction<T=unknown>(action:(input:T)=>Promise<unknown>,success='Đã lưu thành công'){const client=useQueryClient();const {message}=App.useApp();return useMutation({mutationFn:action,onSuccess:()=>{void client.invalidateQueries();if(success)void message.success(success)},onError:(error)=>{void message.error(errorText(error))}})}
