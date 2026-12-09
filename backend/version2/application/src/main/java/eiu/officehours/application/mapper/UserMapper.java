package eiu.officehours.application.mapper;

import eiu.officehours.application.dto.response.AdminUserResponse;
import eiu.officehours.application.dto.response.AuthUserResponse;
import eiu.officehours.application.dto.response.UserProfileResponse;
import eiu.officehours.domain.model.User;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/**
 * MapStruct sinh code đổi entity sang DTO lúc compile. DTO không có passwordHash nên không đưa mật
 * khẩu ra API.
 */
@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    AuthUserResponse toAuthUserResponse(User user);

    UserProfileResponse toUserProfileResponse(User user);

    AdminUserResponse toAdminUserResponse(User user);
}
