package com.ruoyi.vlstream.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.apache.commons.lang3.StringUtils;

import java.util.HashSet;
import java.util.Set;

/** Section 4.10. A card describes rules, never the lifecycle of a bound weight. */
final class SmartRuleInventory {
    private final Set<String> ruleIds = new HashSet<>();

    int size() { return ruleIds.size(); }

    String validate(JSONObject payload) {
        if (payload.containsKey("configRevision") && !(payload.get("configRevision") instanceof Integer)) {
            return "configRevision 必须为整数";
        }
        for (Object value : payload.getJSONArray("models")) {
            JSONObject card = (JSONObject) value;
            String error = validateCard(card);
            if (error != null) return card.getString("modelId") + ": " + error;
        }
        return null;
    }

    private String validateCard(JSONObject card) {
        if (!(card.get("supported") instanceof Boolean) || !(card.get("rules") instanceof JSONArray)
                || !(card.get("runtimeState") instanceof String)) return "supported、runtimeState 或 rules 无效";
        JSONArray rules = card.getJSONArray("rules");
        boolean supported = card.getBooleanValue("supported");
        if (!Boolean.valueOf(!rules.isEmpty()).equals(card.get("configured"))) return "configured 与实例不符";
        int enabled = 0, running = 0;
        boolean failed = false, waiting = false;
        Set<String> states = new HashSet<>();
        for (Object value : rules) {
            if (!(value instanceof JSONObject)) return "实例必须为对象";
            JSONObject rule = (JSONObject) value;
            String id = text(rule, "ruleId");
            if (StringUtils.isBlank(id) || !id.trim().equals(id) || id.length() > 128 || !ruleIds.add(id)) {
                return "ruleId 无效或重复";
            }
            if (StringUtils.isBlank(text(rule, "ruleName")) || !(rule.get("enabled") instanceof Boolean)
                    || (rule.containsKey("boundModelId") && StringUtils.isBlank(text(rule, "boundModelId")))) {
                return "ruleName、enabled 或 boundModelId 无效";
            }
            String state = text(rule, "runtimeState");
            String status = statusOf(state);
            boolean active = rule.getBooleanValue("enabled");
            if (status == null || !status.equals(rule.get("status")) || active == "disabled".equals(status)
                    || (!supported && "running".equals(status))) return "实例状态与开关或能力不符";
            if (!active) continue;
            enabled++;
            states.add(state);
            if ("running".equals(status)) running++;
            if ("failed".equals(status)) failed = true;
            if ("loaded".equals(status)) waiting = true;
        }
        if (!Integer.valueOf(enabled).equals(card.get("enabledCount"))
                || !Integer.valueOf(running).equals(card.get("runningCount"))) return "实例计数不符";
        if (!supported) return check(card, "disabled", "unsupported");
        if (rules.isEmpty()) return check(card, "disabled", "not_configured");
        if (enabled == 0) return check(card, "disabled", "disabled");
        if (running > 0) return check(card, "running", running == enabled ? "armed" : "partial_running");
        if (failed) return check(card, "failed", "error");
        return check(card, waiting ? "loaded" : "stopped", states.size() == 1 ? states.iterator().next() : "waiting");
    }

    private static String text(JSONObject item, String key) {
        return item.get(key) instanceof String ? item.getString(key) : "";
    }

    private static String check(JSONObject card, String status, String state) {
        return status.equals(card.get("status")) && state.equals(card.get("runtimeState")) ? null : "卡片汇总状态不符";
    }

    private static String statusOf(String state) {
        switch (state) {
            case "armed": return "running";
            case "disabled": return "disabled";
            case "outside_schedule": case "audio_disabled": case "audio_muted": case "audio_testing":
                return "stopped";
            case "waiting_time": case "waiting_model": case "waiting_video": case "waiting_reference":
            case "warming": case "low_texture": case "waiting_audio": case "audio_warming":
                return "loaded";
            case "invalid_model_classes": case "reference_invalid": case "audio_unavailable":
            case "audio_error": case "capture_error":
                return "failed";
            default: return null;
        }
    }
}
