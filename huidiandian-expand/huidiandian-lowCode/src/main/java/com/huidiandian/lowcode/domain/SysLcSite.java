package com.huidiandian.lowcode.domain;

import com.huidiandian.common.core.domain.BaseEntity;

/**
 * 低代码站点对象 sys_lc_site
 * <p>
 * 一个站点 = 一个单位（sys_dept 树节点）+ 若干业务模块；
 * 「一键生成」后由 SitePageGenerator 产出站点头部/底部/首页及各模块的列表页、查看页。
 */
public class SysLcSite extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 站点ID */
    private Long id;
    /** 站点编码（小写字母/数字/下划线，用于页面编码前缀 site_{siteCode}_*） */
    private String siteCode;
    /** 站点名称（管理端识别用） */
    private String siteName;
    /** 站点显示名称（展示在头/底/首页，默认同站点名称） */
    private String displayName;
    /** 站点图标（logo 图片地址或系统文件ID） */
    private String siteIcon;
    /** 站点主题色（#RRGGBB，生成页面主色） */
    private String themeColor;
    /** 站点标语（首页横幅副标题） */
    private String slogan;
    /** 首页横幅背景图（图片地址或系统文件ID） */
    private String bannerImage;
    /** 所属单位ID（sys_dept.id） */
    private Long unitId;
    /** 所属单位名称（冗余展示） */
    private String unitName;
    /** 所选模块ID（逗号分隔，sys_lc_model_table.id） */
    private String modelIds;
    /** 生成状态：0未生成 1已生成 */
    private String genStatus;
    /** 最近一键生成时间 */
    private java.util.Date genTime;
    /** 站点首页页面编码 */
    private String homePageCode;
    /** 状态：0正常 1停用 */
    private String status;
    /** 删除标志：0存在 2删除 */
    private String delFlag;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSiteCode() { return siteCode; }
    public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getSiteIcon() { return siteIcon; }
    public void setSiteIcon(String siteIcon) { this.siteIcon = siteIcon; }
    public String getThemeColor() { return themeColor; }
    public void setThemeColor(String themeColor) { this.themeColor = themeColor; }
    public String getSlogan() { return slogan; }
    public void setSlogan(String slogan) { this.slogan = slogan; }
    public String getBannerImage() { return bannerImage; }
    public void setBannerImage(String bannerImage) { this.bannerImage = bannerImage; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
    public String getModelIds() { return modelIds; }
    public void setModelIds(String modelIds) { this.modelIds = modelIds; }
    public String getGenStatus() { return genStatus; }
    public void setGenStatus(String genStatus) { this.genStatus = genStatus; }
    public java.util.Date getGenTime() { return genTime; }
    public void setGenTime(java.util.Date genTime) { this.genTime = genTime; }
    public String getHomePageCode() { return homePageCode; }
    public void setHomePageCode(String homePageCode) { this.homePageCode = homePageCode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
}
