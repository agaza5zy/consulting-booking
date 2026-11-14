import dayjs from 'dayjs';
import utc from 'dayjs/plugin/utc';
import timezone from 'dayjs/plugin/timezone';
import 'dayjs/locale/vi';
import axios from 'axios';
dayjs.extend(utc);dayjs.extend(timezone);dayjs.locale('vi');
export {dayjs};
export const nowVN=()=>dayjs().tz('Asia/Ho_Chi_Minh');
export const formatDate=(value?:string)=>value?dayjs(value).format('DD/MM/YYYY HH:mm'):'—';
export const formatTime=(value:string)=>dayjs(value).format('HH:mm');
export const modes:Record<string,string>={OFFLINE:'Trực tiếp',ONLINE:'Trực tuyến',BOTH:'Trực tiếp / Trực tuyến'};
export const statuses:Record<string,string>={PENDING:'Chờ xác nhận',CONFIRMED:'Đã xác nhận',REJECTED:'Đã từ chối',EXPIRED:'Hết hạn',CANCELLED:'Đã hủy',IN_PROGRESS:'Đang tư vấn',COMPLETED:'Hoàn thành',NO_SHOW:'Vắng mặt',OPEN:'Còn trống',HELD:'Đang giữ chỗ',BOOKED:'Đã đặt',CLOSED:'Đã đóng'};
const errors:Record<string,string>={SLOT_NOT_AVAILABLE:'Khung giờ không còn trống. Vui lòng chọn giờ khác.',MUST_CHANGE_PASSWORD:'Bạn cần đổi mật khẩu tạm trước khi tiếp tục.',TIME_CONFLICT:'Bạn đã có lịch hẹn trùng giờ.',REQUEST_NO_LONGER_VALID:'Yêu cầu không còn hiệu lực.'};
export function errorText(error:unknown):string{if(axios.isAxiosError(error)){const d=error.response?.data;return d?.message||errors[d?.errorCode]||'Không thể kết nối máy chủ. Vui lòng thử lại.'}return error instanceof Error?error.message:'Đã có lỗi xảy ra'}
