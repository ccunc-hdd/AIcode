package com.huidiandian.lowcode.service.impl;

import com.huidiandian.common.exception.ServiceException;
import com.huidiandian.common.utils.DateUtils;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.utils.StringUtils;
import com.huidiandian.common.utils.uuid.IdUtils;
import com.huidiandian.lowcode.domain.SysLcModelTable;
import com.huidiandian.lowcode.domain.SysLcSite;
import com.huidiandian.lowcode.mapper.SysLcSiteMapper;
import com.huidiandian.lowcode.service.ISysLcSiteService;
import com.huidiandian.lowcode.service.impl.helper.SitePageGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 低代码站点Service实现
 */
@Service
public class SysLcSiteServiceImpl implements ISysLcSiteService {

    /** 站点编码规则：小写字母开头，字母/数字/下划线，总长 2-21 */
    private static final String SITE_CODE_PATTERN = "[a-z][a-z0-9_]{1,20}";

    /** 站点主题色规则：#RGB 或 #RRGGBB */
    private static final String THEME_COLOR_PATTERN = "#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})";

    /** 默认主题色 */
    private static final String DEFAULT_THEME_COLOR = "#1677ff";

    @Autowired
    private SysLcSiteMapper siteMapper;

    @Autowired
    private SitePageGenerator sitePageGenerator;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public List<SysLcSite> selectSysLcSiteList(SysLcSite query) {
        return siteMapper.selectList(query == null ? new SysLcSite() : query);
    }

    @Override
    public SysLcSite selectSysLcSiteById(Long id) {
        return siteMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSysLcSite(SysLcSite site) {
        validateAndFill(site);
        site.setId(IdUtils.getSnowflakeId());
        site.setGenStatus("0");
        if (StringUtils.isEmpty(site.getStatus())) {
            site.setStatus("0");
        }
        site.setDelFlag("0");
        site.setCreateBy(SecurityUtils.getUsername());
        site.setCreateTime(DateUtils.getNowDate());
        return siteMapper.insert(site);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateSysLcSite(SysLcSite site) {
        if (site.getId() == null) {
            throw new ServiceException("站点ID不能为空");
        }
        SysLcSite exist = siteMapper.selectById(site.getId());
        if (exist == null) {
            throw new ServiceException("站点不存在");
        }
        // 站点编码是页面编码前缀，已生成页面后修改会导致站点与页面脱节
        if ("1".equals(exist.getGenStatus()) && StringUtils.isNotEmpty(site.getSiteCode())
                && !site.getSiteCode().trim().equals(exist.getSiteCode())) {
            throw new ServiceException("站点已生成页面，站点编码不可修改");
        }
        validateAndFill(site);
        site.setUpdateBy(SecurityUtils.getUsername());
        site.setUpdateTime(DateUtils.getNowDate());
        return siteMapper.update(site);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSysLcSiteByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return 0;
        }
        return siteMapper.deleteByIds(ids);
    }

    @Override
    public List<SysLcModelTable> selectSiteModelOptions() {
        return siteMapper.selectSiteModelOptions();
    }

    @Override
    public Map<String, Object> generateSite(Long id) throws Exception {
        SysLcSite site = siteMapper.selectById(id);
        if (site == null) {
            throw new ServiceException("站点不存在");
        }
        if (!"0".equals(site.getStatus())) {
            throw new ServiceException("站点已停用，请先启用后再生成");
        }
        Map<String, Object> result = sitePageGenerator.generate(site);

        SysLcSite update = new SysLcSite();
        update.setId(site.getId());
        update.setGenStatus("1");
        update.setGenTime(DateUtils.getNowDate());
        update.setHomePageCode((String) result.get("homePageCode"));
        update.setUpdateBy(SecurityUtils.getUsername());
        update.setUpdateTime(DateUtils.getNowDate());
        siteMapper.update(update);
        return result;
    }

    /**
     * 站点数据校验：名称、编码格式与唯一性、单位存在性、模块必选
     */
    private void validateAndFill(SysLcSite site) {
        if (StringUtils.isEmpty(site.getSiteName())) {
            throw new ServiceException("站点名称不能为空");
        }
        site.setSiteName(site.getSiteName().trim());

        // 显示名称：未填时默认取站点名称（展示在头/底/首页）
        if (StringUtils.isEmpty(site.getDisplayName())) {
            site.setDisplayName(site.getSiteName());
        } else {
            site.setDisplayName(site.getDisplayName().trim());
        }

        // 主题色：默认 #1677ff，仅允许 #RGB / #RRGGBB
        String themeColor = site.getThemeColor() == null ? null : site.getThemeColor().trim();
        if (StringUtils.isEmpty(themeColor)) {
            themeColor = DEFAULT_THEME_COLOR;
        }
        if (!themeColor.matches(THEME_COLOR_PATTERN)) {
            throw new ServiceException("站点主题色格式不正确（如 #1677ff）");
        }
        site.setThemeColor(themeColor);

        // 图标/标语/横幅：去除前后空白（允许为空，生成页面时自动降级）
        site.setSiteIcon(site.getSiteIcon() == null ? null : site.getSiteIcon().trim());
        site.setSlogan(site.getSlogan() == null ? null : site.getSlogan().trim());
        site.setBannerImage(site.getBannerImage() == null ? null : site.getBannerImage().trim());

        String siteCode = site.getSiteCode() == null ? null : site.getSiteCode().trim();
        if (StringUtils.isEmpty(siteCode) || !siteCode.matches(SITE_CODE_PATTERN)) {
            throw new ServiceException("站点编码格式不正确（小写字母开头的字母/数字/下划线，长度 2-21 位）");
        }
        site.setSiteCode(siteCode);
        SysLcSite sameCode = siteMapper.selectByCode(siteCode);
        if (sameCode != null && !sameCode.getId().equals(site.getId())) {
            throw new ServiceException("站点编码[" + siteCode + "]已存在");
        }

        if (site.getUnitId() == null) {
            throw new ServiceException("请选择站点所属单位");
        }
        List<String> unitNames = jdbcTemplate.queryForList(
                "SELECT dept_name FROM sys_dept WHERE id = ? AND del_flag = '0'", String.class, site.getUnitId());
        if (unitNames.isEmpty()) {
            throw new ServiceException("所选单位不存在，请重新选择");
        }
        site.setUnitName(unitNames.get(0));

        if (StringUtils.isEmpty(site.getModelIds())) {
            throw new ServiceException("请至少选择一个模块");
        }
        LinkedHashSet<String> modelIds = new LinkedHashSet<>();
        for (String part : site.getModelIds().split(",")) {
            String idText = part == null ? "" : part.trim();
            if (idText.isEmpty()) {
                continue;
            }
            if (!idText.matches("\\d+")) {
                throw new ServiceException("模块ID格式不正确：" + idText);
            }
            modelIds.add(idText);
        }
        if (modelIds.isEmpty()) {
            throw new ServiceException("请至少选择一个模块");
        }
        site.setModelIds(String.join(",", modelIds));
    }
}
