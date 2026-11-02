package com.jycloud.api.mcp.support;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.reader.ObjectReader;

import java.lang.reflect.Type;

/**
 * 控制面 JSON 配置字段的严格反序列化器：只接受 JSON 对象或数组，未知字段直接报错。
 */
@SuppressWarnings("unchecked")
public class StrictJsonFieldReader implements ObjectReader<Object> {

    @Override
    public Object readObject(JSONReader reader, Type fieldType, Object fieldName, long features) {
        Object raw = reader.readAny();
        if (raw == null) {
            return null;
        }
        if (!(raw instanceof JSONObject) && !(raw instanceof JSONArray)) {
            throw new JSONException(fieldName + " 只接受 JSON 对象或数组");
        }
        try {
            return JSON.parseObject(JSON.toJSONString(raw), fieldType,
                    JSONReader.Feature.ErrorOnUnknownProperties);
        } catch (JSONException e) {
            throw new JSONException(fieldName + " 解析失败：" + e.getMessage());
        }
    }
}
