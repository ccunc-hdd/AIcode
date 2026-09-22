package com.huidiandian.framework.web.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.common.core.domain.entity.SysUser;
import com.huidiandian.common.core.domain.model.LoginUser;
import com.huidiandian.common.enums.UserStatus;
import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.MessageUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.system.service.ISysUserService;

/**
 * 用户验证处理
 *
 * @author huidiandian
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    private static final Logger log = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysPasswordService passwordService;

    @Autowired
    private SysPermissionService permissionService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userService.selectUserByUserName(username);
        if (StringUtils.isNull(user)) {
            log.info("登录用户：{} 不存在.", username);
            throw new ServiceException(MessageUtils.message("user.not.exists"));
        } else if (UserStatus.DELETED.getCode().equals(user.getDelFlag())) {
            log.info("登录用户：{} 已被删除.", username);
            throw new ServiceException(MessageUtils.message("user.password.delete"));
        } else if (UserStatus.PENDING.getCode().equals(user.getStatus())) {
            log.info("登录用户：{} 待审核.", username);
            throw new ServiceException(MessageUtils.message("user.pending"));
        } else if (UserStatus.DISABLE.getCode().equals(user.getStatus())) {
            log.info("登录用户：{} 已被停用.", username);
            throw new ServiceException(MessageUtils.message("user.blocked"));
        }

        passwordService.validate(user);

        return createLoginUser(user);
    }

    public UserDetails createLoginUser(SysUser user) {
        LoginUser loginUser = new LoginUser(user.getId(), user.getDeptId(), user.getUnitId(), user,
                permissionService.getMenuPermission(user));
        // 判断是否为数据管理员
        if (StringUtils.isNotNull(user.getRoles())) {
            for (SysRole role : user.getRoles()) {
                if ("Y".equals(role.getAdminFlag())) {
                    loginUser.setDataAdmin(true);
                    break;
                }
            }
        }
        return loginUser;
    }
}
