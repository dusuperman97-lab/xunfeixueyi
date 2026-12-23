package com.project.platform.service.miniapp;

import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.exception.CustomException;
import com.project.platform.utils.CurrentUserThreadLocal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MiniappCurrentStudentResolver {

    public Integer currentStudentId() {
        return currentUser().getId();
    }

    public CurrentUserDTO currentUser() {
        CurrentUserDTO user = CurrentUserThreadLocal.getCurrentUser();
        if (user == null || user.getId() == null) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        if (user.getType() != null && !"STUDENT".equals(user.getType())) {
            throw new CustomException(HttpStatus.FORBIDDEN, "当前账号不是学生账号");
        }
        return user;
    }
}
