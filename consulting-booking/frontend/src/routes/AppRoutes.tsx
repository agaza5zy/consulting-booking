import {lazy,Suspense} from 'react';
import {Spin} from 'antd';
import {Navigate,Route,Routes} from 'react-router-dom';
import {useAuth} from '../hooks/useAuth';
import {ProtectedRoute} from './ProtectedRoute';
import {AppLayout} from '../components/AppLayout';
import {AuthPage} from '../pages/AuthPages';
const LecturersPage=lazy(()=>import('../pages/LecturersPage').then(m=>({default:m.LecturersPage})));
const AppointmentsPage=lazy(()=>import('../pages/AppointmentsPage').then(m=>({default:m.AppointmentsPage})));
const AvailabilityPage=lazy(()=>import('../pages/AvailabilityPage').then(m=>({default:m.AvailabilityPage})));
const TopicsPage=lazy(()=>import('../pages/TopicsPage').then(m=>({default:m.TopicsPage})));
const StatsPage=lazy(()=>import('../pages/StatsPage').then(m=>({default:m.StatsPage})));
const AccountsPage=lazy(()=>import('../pages/AccountsPage').then(m=>({default:m.AccountsPage})));
const CatalogsPage=lazy(()=>import('../pages/CatalogsPage').then(m=>({default:m.CatalogsPage})));
const SettingsPage=lazy(()=>import('../pages/SettingsPage').then(m=>({default:m.SettingsPage})));
const ProfilePage=lazy(()=>import('../pages/ProfilePage').then(m=>({default:m.ProfilePage})));
const NotificationsPage=lazy(()=>import('../pages/NotificationsPage').then(m=>({default:m.NotificationsPage})));
const ReviewsPage=lazy(()=>import('../pages/ReviewsPage').then(m=>({default:m.ReviewsPage})));
function Home(){const {user}=useAuth();return <Navigate to={user?.role==='STUDENT'?'/lecturers':'/stats'} replace/>}
function Change(){const {user}=useAuth();return user?<AuthPage kind="change"/>:<Navigate to="/login" replace/>}
export function AppRoutes(){return <Suspense fallback={<div className="loading"><Spin size="large"/></div>}><Routes><Route path="/login" element={<AuthPage kind="login"/>}/><Route path="/register" element={<AuthPage kind="register"/>}/><Route path="/forgot-password" element={<AuthPage kind="forgot"/>}/><Route path="/reset-password" element={<AuthPage kind="reset"/>}/><Route path="/change-password" element={<Change/>}/><Route element={<ProtectedRoute/>}><Route element={<AppLayout/>}><Route index element={<Home/>}/><Route path="/appointments" element={<AppointmentsPage/>}/><Route path="/profile" element={<ProfilePage/>}/><Route path="/notifications" element={<NotificationsPage/>}/><Route element={<ProtectedRoute roles={['STUDENT']}/>}><Route path="/topics" element={<TopicsPage/>}/><Route path="/lecturers" element={<LecturersPage/>}/></Route><Route element={<ProtectedRoute roles={['LECTURER']}/>}><Route path="/lecturer/topics" element={<TopicsPage kind="lecturer"/>}/><Route path="/availability" element={<AvailabilityPage/>}/><Route path="/reviews" element={<ReviewsPage/>}/></Route><Route element={<ProtectedRoute roles={['ADMIN','LECTURER']}/>}><Route path="/stats" element={<StatsPage/>}/></Route><Route element={<ProtectedRoute roles={['ADMIN']}/>}><Route path="/accounts" element={<AccountsPage/>}/><Route path="/catalogs" element={<CatalogsPage/>}/><Route path="/settings" element={<SettingsPage/>}/></Route></Route></Route><Route path="*" element={<Navigate to="/" replace/>}/></Routes></Suspense>}
