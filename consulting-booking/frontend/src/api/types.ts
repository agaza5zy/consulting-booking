export type Role='STUDENT'|'LECTURER'|'ADMIN';
export type Status='PENDING'|'CONFIRMED'|'REJECTED'|'EXPIRED'|'CANCELLED'|'IN_PROGRESS'|'COMPLETED'|'NO_SHOW';
export interface Page<T>{content:T[];page:number;size:number;totalElements:number;totalPages:number}
export interface User{ id:number;email:string;fullName:string;phone:string|null;role:Role;status:'ACTIVE'|'LOCKED';avatarUrl?:string;mustChangePassword:boolean;code?:string;className?:string;departmentId?:number;academicTitle?:string;officeRoom?:string;bio?:string;fieldIds:number[];noShowCount:number;bookingBlockedUntil?:string }
export interface Slot {id:number;lecturerId:number;startTime:string;endTime:string;mode:'OFFLINE'|'ONLINE'|'BOTH';location?:string;meetingLink?:string;status:'OPEN'|'HELD'|'BOOKED'|'CLOSED';past:boolean}
export interface Appointment {id:number;code:string;studentId:number;studentName:string;lecturerId:number;lecturerName:string;slot:Slot;fieldId?:number;topic:string;description?:string;mode:'OFFLINE'|'ONLINE';status:Status;rejectReason?:string;cancelReason?:string;cancelledBy?:number;resultNote?:string;followUpNote?:string;hasAttachment:boolean;createdAt:string}
export interface Lecturer {profile:User;departmentName?:string;fields:string[];averageRating?:number}
export interface Department{id:number;code:string;name:string;description?:string}
export interface Field{id:number;name:string;description?:string;active:boolean}
export interface Notice{id:number;appointmentId?:number;type:string;title:string;content:string;read:boolean;createdAt:string}
export interface Feedback{id:number;appointmentId:number;rating:number;comment?:string;createdAt:string}
export interface Config{key:string;value:string;description:string}
export interface Metric{label:string;total:number;completed:number;noShow:number;cancelled:number;rejected:number;expired:number;confirmedOrLater:number;averageRating?:number;completionRate:number;cancellationRate:number;noShowRate:number}
export interface Report{summary:Metric;groups:Metric[];topLecturers:Metric[]}
