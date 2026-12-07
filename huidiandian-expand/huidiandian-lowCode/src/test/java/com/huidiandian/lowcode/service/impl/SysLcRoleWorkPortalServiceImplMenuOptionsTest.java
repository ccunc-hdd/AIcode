package com.huidiandian.lowcode.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.huidiandian.common.core.domain.entity.SysMenu;
import com.huidiandian.common.core.domain.entity.SysRole;
import com.huidiandian.lowcode.domain.SysLcRoleWorkPortal;
import com.huidiandian.lowcode.mapper.SysLcRoleWorkPortalMapper;
import com.huidiandian.lowcode.mapper.SysLcRoleWorkPortalStatMapper;
import com.huidiandian.lowcode.service.ISysLcModelRoleService;
import com.huidiandian.lowcode.service.ISysLcModelService;
import com.huidiandian.lowcode.service.impl.helper.RoleWorkPortalPageGenerator;
import com.huidiandian.system.mapper.SysMenuMapper;
import com.huidiandian.system.service.ISysRoleService;

/**
 * 快捷菜单：一次查库建树；目录仅展示不可选；已保存 id 并入选项。
 */
@ExtendWith(MockitoExtension.class)
class SysLcRoleWorkPortalServiceImplMenuOptionsTest {

    @Mock
    private SysLcRoleWorkPortalMapper portalMapper;
    @Mock
    private SysLcRoleWorkPortalStatMapper statMapper;
    @Mock
    private ISysRoleService roleService;
    @Mock
    private SysMenuMapper menuMapper;
    @Mock
    private ISysLcModelService modelService;
    @Mock
    private ISysLcModelRoleService modelRoleService;
    @Mock
    private RoleWorkPortalPageGenerator pageGenerator;

    @InjectMocks
    private SysLcRoleWorkPortalServiceImpl service;

    @Test
    void buildDefaults_expandsDirectoryMenusToChildPages_andBuildsTree() {
        SysRole role = new SysRole();
        role.setId(10L);
        role.setRoleName("业务员");
        when(roleService.selectRoleById(10L)).thenReturn(role);
        when(menuMapper.selectMenuListByRoleId(10L, false)).thenReturn(List.of(100L));
        when(portalMapper.selectByRoleId(10L)).thenReturn(null);
        when(modelRoleService.selectByRoleId(10L)).thenReturn(Collections.emptyList());

        SysMenu dir = menu(100L, "业务目录", "M", 0L);
        SysMenu page = menu(101L, "订单列表", "C", 100L);
        when(menuMapper.selectMenuList(org.mockito.ArgumentMatchers.any(SysMenu.class)))
                .thenReturn(List.of(dir, page));

        Map<String, Object> defaults = service.buildDefaults(10L);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> menus = (List<Map<String, Object>>) defaults.get("menus");
        assertEquals(1, menus.size());
        assertEquals(101L, ((Number) menus.get(0).get("id")).longValue());
        assertEquals("订单列表", menus.get(0).get("menuName"));

        @SuppressWarnings("unchecked")
        List<Long> quickIds = (List<Long>) defaults.get("quickMenuIds");
        assertEquals(List.of(101L), quickIds);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> tree = (List<Map<String, Object>>) defaults.get("menuTree");
        assertEquals(1, tree.size());
        assertEquals("业务目录", tree.get(0).get("label"));
        assertTrue(Boolean.TRUE.equals(tree.get(0).get("disabled")));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> children = (List<Map<String, Object>>) tree.get(0).get("children");
        assertEquals(1, children.size());
        assertEquals("订单列表", children.get(0).get("label"));
        assertFalse(Boolean.TRUE.equals(children.get(0).get("disabled")));
    }

    @Test
    void buildDefaults_mergesSavedQuickMenuMissingFromRoleOptions() {
        SysRole role = new SysRole();
        role.setId(11L);
        role.setRoleName("仓管");
        when(roleService.selectRoleById(11L)).thenReturn(role);
        when(menuMapper.selectMenuListByRoleId(11L, false)).thenReturn(List.of(201L));
        when(modelRoleService.selectByRoleId(11L)).thenReturn(Collections.emptyList());

        SysMenu rolePage = menu(201L, "库存查询", "C", 0L);
        SysMenu savedPage = menu(202L, "出库登记", "C", 0L);
        when(menuMapper.selectMenuList(org.mockito.ArgumentMatchers.any(SysMenu.class)))
                .thenReturn(List.of(rolePage, savedPage));

        SysLcRoleWorkPortal existing = new SysLcRoleWorkPortal();
        existing.setId(1L);
        existing.setRoleId(11L);
        existing.setQuickMenuIds("[201,202,203]");
        when(portalMapper.selectByRoleId(11L)).thenReturn(existing);

        Map<String, Object> defaults = service.buildDefaults(11L);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> menus = (List<Map<String, Object>>) defaults.get("menus");
        assertEquals(2, menus.size());
        assertTrue(menus.stream().anyMatch(m -> "出库登记".equals(m.get("menuName"))));
        assertTrue(menus.stream().noneMatch(m -> "203".equals(String.valueOf(m.get("id")))));
    }

    private static SysMenu menu(Long id, String name, String type, Long parentId) {
        SysMenu m = new SysMenu();
        m.setId(id);
        m.setMenuName(name);
        m.setMenuType(type);
        m.setParentId(parentId);
        m.setPath("path-" + id);
        m.setComponent("comp");
        return m;
    }
}
