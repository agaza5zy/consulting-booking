import {Navigate,Outlet} from 'react-router-dom';
import {Spin} from 'antd';
import {useAuth} from '../hooks/useAuth';
import type {Role} from '../api/types';
export function ProtectedRoute({roles}:{roles?:Role[]}){const {user,ready}=useAuth();if(!ready)return <div className="loading"><Spin/></div>;if(!user)return <Navigate to="/login" replace/>;if(user.mustChangePassword)return <Navigate to="/change-password" replace/>;if(roles&&!roles.includes(user.role))return <Navigate to="/" replace/>;return <Outlet/>}
