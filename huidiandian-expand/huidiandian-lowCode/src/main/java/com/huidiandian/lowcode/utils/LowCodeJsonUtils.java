package com.huidiandian.lowcode.utils;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.huidiandian.common.exception.ServiceException;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

/**
 * 低代码平台 JSON 序列化与反序列化工具类
 * 遵循《阿里巴巴 Java 开发手册》规范
 *
 * @author antigravity
 */
public class LowCodeJsonUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    static {
        OBJECT_MAPPER.registerModule(new JavaTimeModule())
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        SimpleModule module = new SimpleModule();
        
        // 注册 Integer 类型特殊反序列化，兼容 boolean 字符串与空值
        module.addDeserializer(Integer.class, new JsonDeserializer<Integer>() {
            @Override
            public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                if (p.hasToken(JsonToken.VALUE_TRUE)) {
                    return 1;
                }
                if (p.hasToken(JsonToken.VALUE_FALSE)) {
                    return 0;
                }
                if (p.hasToken(JsonToken.VALUE_NUMBER_INT)) {
                    return p.getIntValue();
                }
                if (p.hasToken(JsonToken.VALUE_STRING)) {
                    String text = p.getText().trim();
                    if ("true".equalsIgnoreCase(text)) {
                        return 1;
                    }
                    if ("false".equalsIgnoreCase(text)) {
                        return 0;
                    }
                    if (text.isEmpty()) {
                        return null;
                    }
                    try {
                        return Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        return (Integer) ctxt.handleWeirdStringValue(Integer.class, text, "not a valid Integer value");
                    }
                }
                if (p.hasToken(JsonToken.VALUE_NULL)) {
                    return null;
                }
                return (Integer) ctxt.handleUnexpectedToken(Integer.class, p);
            }
        });

        // 注册原始类型 int 特殊反序列化
        module.addDeserializer(int.class, new JsonDeserializer<Integer>() {
            @Override
            public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
                if (p.hasToken(JsonToken.VALUE_TRUE)) {
                    return 1;
                }
                if (p.hasToken(JsonToken.VALUE_FALSE)) {
                    return 0;
                }
                if (p.hasToken(JsonToken.VALUE_NUMBER_INT)) {
                    return p.getIntValue();
                }
                if (p.hasToken(JsonToken.VALUE_STRING)) {
                    String text = p.getText().trim();
                    if ("true".equalsIgnoreCase(text)) {
                        return 1;
                    }
                    if ("false".equalsIgnoreCase(text)) {
                        return 0;
                    }
                    try {
                        return Integer.parseInt(text);
                    } catch (NumberFormatException e) {
                        return (Integer) ctxt.handleWeirdStringValue(int.class, text, "not a valid int value");
                    }
                }
                return (Integer) ctxt.handleUnexpectedToken(int.class, p);
            }
        });

        // 注册多格式兼容 Date 反序列化器
        module.addDeserializer(Date.class, new FlexibleDateDeserializer());
        OBJECT_MAPPER.registerModule(module);
    }

    /**
     * 获取专为低代码配置的 ObjectMapper 实例
     *
     * @return ObjectMapper
     */
    public static ObjectMapper getObjectMapper() {
        return OBJECT_MAPPER;
    }

    /**
     * 将元数据 Map 映射为实体对象
     *
     * @param map   元数据 Map
     * @param clazz 目标实体类
     * @param <T>   实体类型
     * @return 映射后的实体对象
     */
    public static <T> T mapToEntity(Map<String, Object> map, Class<T> clazz) {
        try {
            String json = OBJECT_MAPPER.writeValueAsString(map);
            return OBJECT_MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            throw new ServiceException("元数据序列化映射实体失败: " + e.getMessage());
        }
    }

    /**
     * 自定义 Jackson 反序列化器，用于在低代码套件打包、解包时
     * 兼容解析多种日期时间格式（特别是包含 'T' 的 ISO-8601 格式和指定 @JsonFormat pattern 的格式）
     */
    public static class FlexibleDateDeserializer extends JsonDeserializer<Date> implements ContextualDeserializer {
        
        private final String pattern;
        
        public FlexibleDateDeserializer() {
            this.pattern = null;
        }
        
        public FlexibleDateDeserializer(String pattern) {
            this.pattern = pattern;
        }

        @Override
        public Date deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText().trim();
            if (text.isEmpty()) {
                return null;
            }
            
            // 1. 如果有指定的 pattern，先尝试用指定的 pattern 解析
            if (pattern != null) {
                try {
                    return new SimpleDateFormat(pattern).parse(text);
                } catch (ParseException e) {
                    // 忽略，继续尝试其他格式
                }
            }
            
            // 2. 尝试解析带有 'T' 的 ISO 8601 格式
            if (text.contains("T")) {
                String cleanText = text.replace("T", " ");
                if (cleanText.contains("+")) {
                    cleanText = cleanText.substring(0, cleanText.indexOf("+"));
                } else if (cleanText.endsWith("Z")) {
                    cleanText = cleanText.substring(0, cleanText.length() - 1);
                }
                cleanText = cleanText.trim();
                
                String[] patterns = {"yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"};
                for (String pat : patterns) {
                    try {
                        return new SimpleDateFormat(pat).parse(cleanText);
                    } catch (ParseException e) {
                        // ignore
                    }
                }
            }
            
            // 3. 尝试直接解析 yyyy-MM-dd HH:mm:ss
            try {
                return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text);
            } catch (ParseException e) {
                // ignore
            }
            
            // 4. 尝试解析 yyyy-MM-dd
            try {
                return new SimpleDateFormat("yyyy-MM-dd").parse(text);
            } catch (ParseException e) {
                // ignore
            }
            
            // 5. 尝试解析时间戳
            try {
                return new Date(Long.parseLong(text));
            } catch (NumberFormatException e) {
                // ignore
            }
            
            throw new IOException("Cannot deserialize Date from value: " + text);
        }

        @Override
        public JsonDeserializer<?> createContextual(DeserializationContext ctxt, BeanProperty property) throws JsonMappingException {
            if (property != null) {
                JsonFormat.Value format = ctxt.getAnnotationIntrospector().findFormat(property.getMember());
                if (format != null && format.getPattern() != null) {
                    return new FlexibleDateDeserializer(format.getPattern());
                }
            }
            return this;
        }
    }
}
