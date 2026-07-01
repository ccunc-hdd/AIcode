import java.util.Map
import com.huidiandian.common.utils.spring.SpringUtils
import org.springframework.jdbc.core.JdbcTemplate

/**
 * 示例组件后端执行脚本
 * 约定：
 * 1. 类名命名为 [componentCode]Script
 * 2. 外部调用的入口方法签名必须为 Object method(Map params)
 */
class demo_custom_componentScript {

    /**
     * 对应前端的 /api/lc/component/execute/demo_custom_component/helloAction
     */
    Object helloAction(Map<String, Object> params) {
        String inputName = (String) params.get("name")
        
        // 演示：可以通过 SpringUtils.getBean 获取 Spring 容器中的 Bean 并进行数据库读写
        JdbcTemplate jdbcTemplate = SpringUtils.getBean(JdbcTemplate.class)
        
        // 往专属 DDL 创建的表写入一条访问日志
        long id = System.nanoTime()
        jdbcTemplate.update("INSERT INTO demo_custom_component_log (id, visitor_name, visit_time) VALUES (?, ?, NOW())",
                id, inputName)
                
        // 查询累计访问次数
        Map<String, Object> countMap = jdbcTemplate.queryForMap("SELECT COUNT(1) as total_count FROM demo_custom_component_log")
        long totalCount = (long) countMap.get("total_count")

        return [
            code: 200,
            msg: "Hello " + inputName + ", 欢迎使用低代码自定义组件！",
            visitorId: id,
            currentVisitTime: new Date().toString(),
            databaseTotalVisits: totalCount
        ]
    }
}
