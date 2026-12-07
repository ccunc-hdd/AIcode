package com.huidiandian.common.utils.uuid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Date;
import java.util.concurrent.TimeUnit;


/**
 * 雪花算法 ID 生成器（优化版）
 *
 * <p>ID 结构（64 bit）：
 * <pre>
 * | 符号位(1) | 时间戳差值(41) | 数据中心ID(5) | 机器ID(5) | 序列号(12) |
 * </pre>
 *
 * <p>优化要点：
 * <ul>
 *   <li>小幅度时钟回拨（≤{@code MAX_BACKWARD_MS}ms）自旋等待，超出则快速失败抛异常</li>
 *   <li>自旋等待加入 {@code Thread.yield()} 退避，避免 CPU 空转飙升</li>
 *   <li>等待超时通过单调时钟 {@code System.nanoTime()} 判断，防止时钟冻结时无限循环</li>
 *   <li>提供基于本机 IP 自动分配 workerId 的工厂方法，降低多节点冲突概率</li>
 *   <li>提供 ID 反解析工具方法，便于排查问题</li>
 * </ul>
 *
 * @author huidiandian
 */
public class Snowflake {

    private static final Logger log = LoggerFactory.getLogger(Snowflake.class);

    // ===================== 位数常量 =====================

    /** 起始时间戳 (2024-01-01 00:00:00 UTC) */
    private static final long TWEPOCH = 1704067200000L;

    /** 机器 ID 占用位数 */
    private static final long WORKER_ID_BITS = 5L;

    /** 数据中心 ID 占用位数 */
    private static final long DATACENTER_ID_BITS = 5L;

    /** 序列号占用位数 */
    private static final long SEQUENCE_BITS = 12L;

    /** 最大机器 ID（31） */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);

    /** 最大数据中心 ID（31） */
    private static final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_ID_BITS);

    /** 序列掩码（4095） */
    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS);

    /** 机器 ID 左移位数（12） */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;

    /** 数据中心 ID 左移位数（17） */
    private static final long DATACENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;

    /** 时间戳左移位数（22） */
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATACENTER_ID_BITS;

    /**
     * 允许的时钟回拨容忍毫秒数。
     * 在此范围内进行自旋等待；超出则抛出异常。
     */
    private static final long MAX_BACKWARD_MS = 5L;

    /**
     * {@link #waitForNextMillis} 的统一超时上限（毫秒）。
     * <p>覆盖两种调用场景：
     * <ul>
     *   <li>时钟回拨等待：最多等待 {@code MAX_BACKWARD_MS} ms，加上调度余量提供充足缓冲</li>
     *   <li>序列溢出等待：正常最多等待 1 ms，额外余量防止时钟冻结时无限循环</li>
     * </ul>
     * <p>公式：{@code MAX_BACKWARD_MS} + 调度余量(10ms) = 15ms。
     * 任何正常场景都远小于此阈值；超出则说明系统时钟异常。
     */
    private static final long MAX_WAIT_TIMEOUT_MS = MAX_BACKWARD_MS + 10L;

    /**
     * 时钟回拨日志节流间隔（毫秒）。
     * 在此时间窗口内无论发生多少次回拨，最多只打印一条 WARN 日志，防止 NTP 频繁校准时日志刷屏。
     */
    private static final long BACKWARD_LOG_THROTTLE_MS = 60_000L;

    // ===================== 实例字段 =====================

    /** 工作机器 ID (0~31) */
    private final long workerId;

    /** 数据中心 ID (0~31) */
    private final long datacenterId;

    /** 毫秒内序列号（0~4095） */
    private long sequence = 0L;

    /** 上次生成 ID 的时间戳 */
    private long lastTimestamp = -1L;

    /** 节流窗口内累计的时钟回拨次数，随日志打印后重置 */
    private long backwardCount = 0L;

    /** 上次打印回拨日志的时间（毫秒），用于节流判断 */
    private long lastBackwardLogTime = 0L;

    // ===================== 构造器 =====================

    /**
     * 构造雪花算法实例
     *
     * @param workerId     工作 ID（0~31）
     * @param datacenterId 数据中心 ID（0~31）
     */
    public Snowflake(long workerId, long datacenterId) {
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            throw new IllegalArgumentException(
                    String.format("workerId 必须在 [0, %d] 范围内，当前值: %d", MAX_WORKER_ID, workerId));
        }
        if (datacenterId < 0 || datacenterId > MAX_DATACENTER_ID) {
            throw new IllegalArgumentException(
                    String.format("datacenterId 必须在 [0, %d] 范围内，当前值: %d", MAX_DATACENTER_ID, datacenterId));
        }
        this.workerId = workerId;
        this.datacenterId = datacenterId;
        log.info("Snowflake 初始化完成 -> workerId={}, datacenterId={}", workerId, datacenterId);
    }

    // ===================== 单例支持 =====================

    /** 默认单例（workerId=1, datacenterId=1）*/
    private static volatile Snowflake defaultInstance;

    /**
     * 获取默认单例实例（双重检查锁定）。
     * 默认 workerId=1，datacenterId=1，适用于单节点场景。
     *
     * @return Snowflake 单例
     */
    public static Snowflake getInstance() {
        if (defaultInstance == null) {
            synchronized (Snowflake.class) {
                if (defaultInstance == null) {
                    defaultInstance = new Snowflake(1L, 1L);
                }
            }
        }
        return defaultInstance;
    }

    // ===================== 核心生成方法 =====================

    /**
     * 获取下一个全局唯一 ID（线程安全）
     *
     * @return 雪花 ID（long 类型）
     */
    public synchronized long nextId() {
        long timestamp = timeGen();

        // 处理时钟回拨
        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= MAX_BACKWARD_MS) {
                // 小幅度回拨：自旋等待时钟超过 lastTimestamp
                // 等待结束后 timestamp > lastTimestamp，必进入 else 分支将 sequence 重置为 0，不会产生重复 ID
                backwardCount++;
                long now = System.currentTimeMillis();
                if (now - lastBackwardLogTime >= BACKWARD_LOG_THROTTLE_MS) {
                    // 超过节流窗口，打印一条汇总日志（携带窗口期累计次数），信息量远胜于逐条打印
                    log.warn("时钟回拨（近 {}ms 内累计 {} 次），本次回拨 {}ms，自旋等待中，sequence 将重置为 0",
                            BACKWARD_LOG_THROTTLE_MS, backwardCount, offset);
                    lastBackwardLogTime = now;
                    backwardCount = 0L;
                }
                timestamp = waitForNextMillis(lastTimestamp, MAX_WAIT_TIMEOUT_MS);
            } else {
                // 大幅度回拨：超出容忍阈值，响应必须快速失败，立即打印 ERROR
                log.error("时钟回拨超出容忍阈值，拒绝生成 ID。回拨时长: {}ms, 最大容忍: {}ms",
                        offset, MAX_BACKWARD_MS);
                throw new RuntimeException(
                        String.format("时钟回拨超出容忍阈值，拒绝生成 ID。回拨时长: %dms, 最大容忍: %dms",
                                offset, MAX_BACKWARD_MS));
            }
        }

        if (lastTimestamp == timestamp) {
            // 同一毫秒内，序列号自增
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                // 序列号已全部用完（4096 个），等待进入下一毫秒，序列从 0 重新开始
                timestamp = waitForNextMillis(lastTimestamp, MAX_WAIT_TIMEOUT_MS);
            }
        } else {
            // 进入新的毫秒，序列号从 0 重置，保证 ID 单调递增
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        // 按位拼装 64 位 ID
        return ((timestamp - TWEPOCH) << TIMESTAMP_LEFT_SHIFT)
                | (datacenterId << DATACENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 获取下一个全局唯一 ID 的字符串形式
     *
     * @return 雪花 ID（字符串）
     */
    public String nextIdStr() {
        return Long.toString(nextId());
    }

    // ===================== ID 解析工具 =====================

    /**
     * 从雪花 ID 中解析生成时间戳（毫秒）
     *
     * @param id 雪花 ID
     * @return 时间戳（毫秒）
     */
    public static long parseTimestamp(long id) {
        return (id >> TIMESTAMP_LEFT_SHIFT) + TWEPOCH;
    }

    /**
     * 从雪花 ID 中解析生成时间（Date 类型）
     *
     * @param id 雪花 ID
     * @return 生成时间
     */
    public static Date parseDate(long id) {
        return new Date(parseTimestamp(id));
    }

    /**
     * 从雪花 ID 中解析数据中心 ID
     *
     * @param id 雪花 ID
     * @return 数据中心 ID
     */
    public static long parseDatacenterId(long id) {
        return (id >> DATACENTER_ID_SHIFT) & MAX_DATACENTER_ID;
    }

    /**
     * 从雪花 ID 中解析工作机器 ID
     *
     * @param id 雪花 ID
     * @return 工作机器 ID
     */
    public static long parseWorkerId(long id) {
        return (id >> WORKER_ID_SHIFT) & MAX_WORKER_ID;
    }

    /**
     * 从雪花 ID 中解析序列号
     *
     * @param id 雪花 ID
     * @return 序列号
     */
    public static long parseSequence(long id) {
        return id & SEQUENCE_MASK;
    }

    /**
     * 将雪花 ID 反解析为可读结构字符串，便于排查问题
     *
     * @param id 雪花 ID
     * @return 可读描述字符串
     */
    public static String parseIdInfo(long id) {
        return String.format(
                "SnowflakeId{id=%d, time=%s, datacenterId=%d, workerId=%d, sequence=%d}",
                id,
                parseDate(id),
                parseDatacenterId(id),
                parseWorkerId(id),
                parseSequence(id));
    }

    // ===================== 辅助方法 =====================

    /**
     * 阻塞自旋，直到当前时间戳超过指定时间戳，或超时后抛出异常。
     *
     * <p>防止系统时钟被冻结（如 NTP 暂停、虚拟机挂起恢复）时陷入无限循环。
     *
     * @param lastTimestamp  上次 ID 生成的时间戳
     * @param timeoutMs      最大等待时间（毫秒），超出则抛出异常
     * @return 新的、严格大于 lastTimestamp 的当前时间戳
     * @throws RuntimeException 超时时抛出，说明系统时钟异常
     */
    protected long waitForNextMillis(long lastTimestamp, long timeoutMs) {
        // 使用 nanoTime 计算超时，避免 currentTimeMillis 本身也回拨导致误判
        final long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        long timestamp = timeGen();
        while (timestamp <= lastTimestamp) {
            if (System.nanoTime() >= deadlineNanos) {
                throw new RuntimeException(
                        String.format("等待下一毫秒超时（超出 %dms），系统时钟可能异常（冻结或持续回拨）。"
                                        + " lastTimestamp=%d, currentTimestamp=%d",
                                timeoutMs, lastTimestamp, timestamp));
            }
            // 退避让步：主动放弃 CPU 时间片，减少忙等待对 CPU 的占用
            // 相比纯自旋，在等待约 1ms 的场景下可将 CPU 占用从 100% 降至接近 0
            Thread.yield();
            timestamp = timeGen();
        }
        return timestamp;
    }

    /**
     * 获取当前时间戳（毫秒）
     *
     * @return 当前时间戳
     */
    protected long timeGen() {
        return System.currentTimeMillis();
    }

    // ===================== 工厂方法 =====================

    /**
     * 通过本机「完整 IP + 主机名」的组合哈希自动分配 workerId。
     *
     * <p><b>相比末位字节取模的钧点：</b>
     * <ul>
     *   <li>末位取模只看最低 5 位，IP 差値为 32 整数倍（如 .1 与 .33）必然冲突，哈希无法解决
     *   <li>引入主机名后，即使 IP 末位相同，只要主机名不同（实际部署必然如此）冲突就不会发生
     * </ul>
     *
     * <p><b>局限性：</b>主机名和 IP 均可能发生哈希砖撞。生产环境多节点部署建议配合
     * Redis/ZooKeeper 注册中心分配 workerId，是唯一可靠的方案。
     *
     * @param datacenterId 数据中心 ID（0~31）
     * @return 自动分配 workerId 的 Snowflake 实例
     */
    public static Snowflake createByIp(long datacenterId) {
        long workerId = resolveWorkerIdByIp();
        log.info("Snowflake.createByIp -> 分配 workerId={}, datacenterId={}，请确认与其他节点不冲突",
                workerId, datacenterId);
        return new Snowflake(workerId, datacenterId);
    }

    /**
     * 通过本机「完整 IP 字符串 + 主机名」的组合哈希计算 workerId。
     *
     * <p>哈希算法：{@code (ipAddress + "@" + hostName).hashCode() ^ (h >>> 16)}。
     * 这种方式能区分 IP 末位差 32 整数倍的节点（如 .1 与 .33），前提是两怀主机名不同。
     * 无法获取地址时降级为 workerId=1 并打印警告。
     */
    private static long resolveWorkerIdByIp() {
        try {
            InetAddress address = InetAddress.getLocalHost();
            // 将完整 IP 地址字符串 + 主机名组合后计算 hashCode
            // 主机名通常是机器的唯一标识，能区分 IP 末位差 32 整数倍的头痛场景
            String key = address.getHostAddress() + "@" + address.getHostName();
            int h = key.hashCode();
            // 扭动：高 16 位混入低 16 位，让各字节都参与最终取模
            h = h ^ (h >>> 16);
            // h & Integer.MAX_VALUE 比 Math.abs(h) 安全：避免 Integer.MIN_VALUE 取绝对值溢出
            return ((long) (h & Integer.MAX_VALUE)) % (MAX_WORKER_ID + 1);
        } catch (UnknownHostException e) {
            log.warn("无法获取本机 IP/主机名，workerId 降级为 1，请手动确认是否与其他节点冲突", e);
            return 1L;
        }
    }

    // ===================== Getter =====================

    public long getWorkerId() {
        return workerId;
    }

    public long getDatacenterId() {
        return datacenterId;
    }
}
