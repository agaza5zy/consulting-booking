import {createContext,useContext,useEffect,useState,ReactNode} from 'react';
import {useQueryClient} from '@tanstack/react-query';
import {api} from '../api/client';
import type {User} from '../api/types';
interface Auth{user:User|null;ready:boolean;login:(session:{token:string;user:User})=>void;logout:()=>void;refresh:()=>Promise<void>}
const Context=createContext<Auth>(null!);
export function AuthProvider({children}:{children:ReactNode}){const [user,setUser]=useState<User|null>(()=>{try{return JSON.parse(sessionStorage.getItem('ptit.user')||'null')}catch{return null}});const [ready,setReady]=useState(false);const client=useQueryClient();
 const save=(u:User)=>{setUser(u);sessionStorage.setItem('ptit.user',JSON.stringify(u))};
 const logout=()=>{sessionStorage.removeItem('ptit.token');sessionStorage.removeItem('ptit.user');setUser(null);client.clear()};
 const refresh=async()=>{const {data}=await api.get<User>('/me');save(data)};
 useEffect(()=>{const expired=()=>logout();window.addEventListener('auth-expired',expired);if(sessionStorage.getItem('ptit.token')&&!user?.mustChangePassword)void refresh().catch(logout).finally(()=>setReady(true));else setReady(true);return()=>window.removeEventListener('auth-expired',expired)},[]);
 return <Context.Provider value={{user,ready,login:s=>{sessionStorage.setItem('ptit.token',s.token);save(s.user);client.clear()},logout,refresh}}>{children}</Context.Provider>}
export const useAuth=()=>useContext(Context);
