package vn.edu.ptithcm.consulting;
import org.junit.jupiter.api.Test;
import vn.edu.ptithcm.consulting.security.BcryptPasswordEncoder;
import vn.edu.ptithcm.consulting.service.FileService;
import vn.edu.ptithcm.consulting.exception.BusinessException;
import static org.assertj.core.api.Assertions.*;
class SecurityTest {
 @Test void BR_A1_passwordAcceptsVietnameseUpperAndLowercase() { assertThat("ĐỖđỗ12345".matches(vn.edu.ptithcm.consulting.dto.Requests.PASSWORD)).isTrue();assertThat("đỗđỗ12345".matches(vn.edu.ptithcm.consulting.dto.Requests.PASSWORD)).isFalse();assertThat("ĐỖĐỖ12345".matches(vn.edu.ptithcm.consulting.dto.Requests.PASSWORD)).isFalse(); }
 @Test void BR_A3_longVietnamesePasswordsRemainDistinctBeyondBcryptLimit() { var p=new BcryptPasswordEncoder();String prefix="MậtKhẩu1".repeat(20);String hash=p.encode(prefix+"A");assertThat(hash).startsWith("$2a$");assertThat(p.matches(prefix+"A",hash)).isTrue();assertThat(p.matches(prefix+"B",hash)).isFalse(); }
 @Test void BR_B3_rejectsMismatchedMimeAndOversizedAttachments() { assertThatThrownBy(()->FileService.validate("a.pdf","image/png","%PDF-1.7".getBytes())).isInstanceOf(BusinessException.class);assertThatThrownBy(()->FileService.validate("a.pdf","application/pdf",new byte[5*1024*1024+1])).isInstanceOf(BusinessException.class);assertThatThrownBy(()->FileService.validate("a.docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document",new byte[]{80,75,3,4})).isInstanceOf(BusinessException.class); }
}
