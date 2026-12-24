package com.ruoyi.vlstream.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.domain.VlStreamDevice;
import com.ruoyi.vlstream.mapper.VlStreamDeviceMapper;
import com.ruoyi.vlstream.mapper.VlStreamMessageMapper;
import com.ruoyi.vlstream.mqtt.VlStreamProtocol;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class VlStreamModelReportService {
    private static final Set<String> SOURCES = new HashSet<>(Arrays.asList("builtin", "platform", "local"));
    private static final Set<String> STATUSES = new HashSet<>(Arrays.asList("running", "disabled", "loaded", "stopped", "failed"));
    private final VlStreamDeviceMapper devices;
    private final VlStreamMessageMapper messages;
    private final VlStreamDeviceTenantService tenants;

    public VlStreamModelReportService(VlStreamDeviceMapper devices, VlStreamMessageMapper messages,
                                      VlStreamDeviceTenantService tenants) {
        this.devices = devices;
        this.messages = messages;
        this.tenants = tenants;
    }

    @Transactional(rollbackFor = Exception.class)
    public JSONObject handle(JSONObject source) {
        String id = string(source, "deviceId");
        String messageId = string(source, "messageId");
        if (StringUtils.isAnyBlank(id, messageId) || id.length() > 100 || messageId.length() > 64
                || !(source.get("payload") instanceof JSONObject)) {
            return VlStreamProtocol.reply(source, 400, "deviceId、messageId 或 payload 无效");
        }
        try {
            if (Instant.parse(string(source, "sentAt")).isAfter(Instant.now().plusSeconds(300))) {
                return VlStreamProtocol.reply(source, 400, "设备时间超前");
            }
        } catch (DateTimeParseException ex) {
            return VlStreamProtocol.reply(source, 400, "sentAt 无效");
        }
        JSONObject payload = source.getJSONObject("payload");
        String revision = string(payload, "revision");
        if (!revision.matches("[1-9][0-9]*") || !(payload.get("models") instanceof JSONArray)) {
            return VlStreamProtocol.reply(source, 400, "revision 必须为正整数字符串，models 必须为数组");
        }
        JSONArray models = payload.getJSONArray("models");
        boolean smart = "smartRules".equals(payload.get("contentType"));
        SmartRuleInventory rules = new SmartRuleInventory();
        String error = validate(models);
        if (smart && error == null) error = rules.validate(payload);
        if (error != null) return VlStreamProtocol.reply(source, 400, error);

        // Serialize all consumers sharing this device. A report never registers, reassigns or brings a device online.
        VlStreamDevice device = devices.selectByDeviceIdForUpdate(id);
        if (device == null || !id.equals(device.getDeviceId())) {
            return VlStreamProtocol.reply(source, 404, "请先上报设备在线心跳");
        }
        try {
            tenants.resolveReportedTenant(source, device);
        } catch (ServiceException ex) {
            return VlStreamProtocol.reply(source, ex.getCode(), ex.getMessage());
        }
        Long row = device.getId();
        String content = smart ? smartContent(payload) : canonical(models);
        String fingerprint = DigestUtil.sha256Hex(revision + ":" + content);
        Map<String, String> cached = messages.modelReceipt(row, messageId);
        if (cached != null) {
            return fingerprint.equals(cached.get("fingerprint")) ? JSON.parseObject(cached.get("receipt"))
                    : VlStreamProtocol.reply(source, 409, "messageId 与已接收内容冲突");
        }
        JSONObject previous = smart ? JSON.parseObject(device.getSmartRulesJson()) : null;
        String last = smart ? (previous == null ? null : previous.getString("revision")) : device.getModelReportRevision();
        int order = last == null ? 1 : Integer.compare(revision.length(), last.length());
        if (order == 0) order = revision.compareTo(last);
        if (order < 0 || (order == 0 && !content.equals(smart ? smartContent(previous) : canonical(JSON.parseArray(device.getModelsJson()))))) {
            return VlStreamProtocol.reply(source, 409, "清单序号过期或内容冲突");
        }
        if (smart) {
            // Reconnection may confirm unchanged content with a fresh message ID.
            if (order > 0 || !Boolean.TRUE.equals(device.getSmartRulesCurrent())) {
                messages.saveSmartRules(row, payload.toJSONString());
            }
        } else if (order > 0) {
            messages.saveInventory(row, revision, models.toJSONString());
        }
        JSONObject reply = VlStreamProtocol.reply(source, 200, "清单已接收");
        JSONObject data = reply.getJSONObject("payload").getJSONObject("bizData");
        data.put("revision", revision);
        data.put("modelCount", models.size());
        if (smart) {
            data.put("contentType", "smartRules");
            data.put("ruleCount", rules.size());
        }
        messages.saveModelReceipt(row, messageId, fingerprint, reply.toJSONString());
        return reply;
    }

    private static String string(JSONObject object, String key) {
        Object value = object.get(key);
        return value instanceof String ? (String) value : "";
    }

    private static String validate(JSONArray models) {
        Set<String> ids = new HashSet<>();
        for (Object value : models) {
            if (!(value instanceof JSONObject)) return "模型条目必须为对象";
            JSONObject item = (JSONObject) value;
            String id = string(item, "modelId");
            if (StringUtils.isBlank(id) || !id.equals(id.trim()) || id.length() > 128 || !ids.add(id)) return "modelId 无效或重复";
            if (StringUtils.isBlank(string(item, "modelName"))) return "modelName 不能为空";
            if (!SOURCES.contains(string(item, "source"))) return "source 无效";
            if (!STATUSES.contains(string(item, "status"))) return "status 无效";
            for (String key : Arrays.asList("version", "format")) {
                if (item.containsKey(key) && !(item.get(key) instanceof String)) return key + " 必须为字符串";
            }
        }
        return null;
    }

    private static String smartContent(JSONObject payload) {
        Map<String, Object> byId = new TreeMap<>();
        for (Object value : payload.getJSONArray("models")) {
            JSONObject card = (JSONObject) value;
            Map<String, Object> fields = new TreeMap<>(card);
            Map<String, Object> instances = new TreeMap<>();
            for (Object raw : card.getJSONArray("rules")) {
                JSONObject rule = (JSONObject) raw;
                instances.put(rule.getString("ruleId"), new TreeMap<>(rule));
            }
            fields.put("rules", instances);
            byId.put(card.getString("modelId"), fields);
        }
        return "smartRules:" + payload.get("configRevision") + ":" + JSON.toJSONString(byId);
    }

    // Object key order and model enumeration order are not inventory changes.
    private static String canonical(JSONArray models) {
        Map<String, Object> byId = new TreeMap<>();
        for (Object value : models) {
            JSONObject item = (JSONObject) value;
            byId.put(item.getString("modelId"), new TreeMap<>(item));
        }
        return JSON.toJSONString(byId);
    }
}