package com.huidiandian.visualization.domain.vo;

import java.io.Serializable;

/**
 * 可视化页面菜单同步结果 VO
 *
 * @author huidiandian
 * @date 2026-11-20
 */
public class VisualizationMenuSyncResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 菜单名称
     */
    private String menuName;

    /**
     * 父级菜单ID
     */
    private Long parentId;

    /**
     * 路由访问路径 (如 /dynamic/lc_test2/test2_form)
     */
    private String routePath;

    /**
     * 前端组件路径 (如 lowCode/dynamicPage/renderer)
     */
    private String componentPath;

    /**
     * 当前编译发布版本号 (如 v1.0.0, v1.0.1)
     */
    private String currentVersion;

    /**
     * 编译生成的 SFC Vue 源码
     */
    private String sfcCode;

    /**
     * 是否为新创建的菜单
     */
    private boolean isNew;

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getRoutePath() {
        return routePath;
    }

    public void setRoutePath(String routePath) {
        this.routePath = routePath;
    }

    public String getComponentPath() {
        return componentPath;
    }

    public void setComponentPath(String componentPath) {
        this.componentPath = componentPath;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(String currentVersion) {
        this.currentVersion = currentVersion;
    }

    public String getSfcCode() {
        return sfcCode;
    }

    public void setSfcCode(String sfcCode) {
        this.sfcCode = sfcCode;
    }

    public boolean isNew() {
        return isNew;
    }

    public void setNew(boolean aNew) {
        isNew = aNew;
    }
}
