package com.ruoyi.vlstream.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.vlstream.config.VlStreamDeviceProperties;
import com.ruoyi.vlstream.domain.VlStreamDevice;
import com.ruoyi.vlstream.mapper.VlStreamDeviceMapper;
import com.ruoyi.vlstream.mapper.VlStreamDeviceStreamMapper;
import com.ruoyi.vlstream.mapper.VlStreamMessageMapper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class VlStreamModelReportServiceTest {
    private final VlStreamDeviceMapper devices = mock(VlStreamDeviceMapper.class);
    private final VlStreamMessageMapper messages = mock(VlStreamMessageMapper.class);
    private final VlStreamDevice camera = new VlStreamDevice();
    private final VlStreamModelReportService service = new VlStreamModelReportService(devices, messages,
            new VlStreamDeviceTenantService(new VlStreamDeviceProperties(), devices));
    private JSONObject report;

    @Before
    public void init() {
        camera.setDeviceId("cam");
        camera.setId(1L);
        when(messages.modelReceipt(anyLong(), anyString())).thenReturn(null);
        camera.setTenantId("tenant-a");
        when(devices.selectByDeviceIdForUpdate("cam")).thenReturn(camera);
        report = JSON.parseObject("{'deviceId':'cam','messageId':'m1','sentAt':'2026-01-01T00:00:00Z',"
            + "'mainBizType':'aiBiz','subBizType':'modelReport','payload':{'revision':'10','models':["
            + "{'modelId':'a','modelName':'Face','source':'builtin','status':'disabled'},"
            + "{'modelId':'b','modelName':'Car','source':'platform','status':'running'}]}}");
    }

    private JSONObject smartPayload() {
        JSONObject payload = JSON.parseObject("{'contentType':'smartRules','revision':'43','models':["
                + "{'modelId':'flow','modelName':'Flow','source':'builtin','status':'running','runtimeState':'partial_running',"
                + "'supported':true,'configured':true,'runningCount':1,'enabledCount':2,'rules':["
                + "{'ruleId':'a','ruleName':'Gate','enabled':true,'status':'running','runtimeState':'armed'},"
                + "{'ruleId':'b','ruleName':'Exit','enabled':true,'status':'loaded','runtimeState':'waiting_video'}]},"
                + "{'modelId':'x','modelName':'X','source':'builtin','status':'disabled','runtimeState':'not_configured',"
                + "'supported':true,'configured':false,'runningCount':0,'enabledCount':0,'rules':[]}]}");
        report.put("payload", payload);
        return payload;
    }

    @Test
    public void smartInventoryIndependentOfWeights() {
        camera.setModelReportRevision("100");
        JSONObject payload = smartPayload();
        JSONObject data = service.handle(report).getJSONObject("payload").getJSONObject("bizData");
        assertEquals("smartRules", data.getString("contentType"));
        assertEquals("43", data.getString("revision"));
        assertEquals(2, data.getIntValue("modelCount"));
        assertEquals(2, data.getIntValue("ruleCount"));
        verify(messages).saveSmartRules(1L, payload.toJSONString());
        verify(messages, never()).saveInventory(any(), any(), any());
        camera.setSmartRulesJson(payload.toJSONString());
        java.util.Collections.reverse(payload.getJSONArray("models").getJSONObject(0).getJSONArray("rules"));
        assertEquals(200, code());
        payload.put("configRevision", 2);
        assertEquals(409, code());
        payload.put("revision", "42");
        assertEquals(409, code());
        payload.put("revision", "44");
        payload.getJSONArray("models").clear();
        assertEquals(200, code());
    }

    @Test
    public void rejectsInvalidSmartInventoryBeforeWriting() {
        for (String key : new String[]{"supported","configured","rules","enabledCount","runningCount","runtimeState"}) {
            smartPayload().getJSONArray("models").getJSONObject(0).remove(key);
            assertEquals(400, code());
        }
        for (String key : new String[]{"ruleId","ruleName","enabled","status","runtimeState"}) {
            smartPayload().getJSONArray("models").getJSONObject(0).getJSONArray("rules").getJSONObject(0).remove(key);
            assertEquals(400, code());
        }
        JSONObject card = smartPayload().getJSONArray("models").getJSONObject(0);
        card.getJSONArray("rules").getJSONObject(1).put("ruleId","a");
        assertEquals(400, code());
        card.getJSONArray("rules").getJSONObject(1).put("ruleId","b");
        card.put("supported",false);
        assertEquals(400, code());
        card.put("supported",true);
        card.put("runningCount",2);
        assertEquals(400, code());
        card.put("runningCount",1);
        card.put("runtimeState","armed");
        assertEquals(400, code());
        verifyNoInteractions(messages);
    }

    private int code() { return service.handle(report).getJSONObject("payload").getIntValue("code"); }

    @Test
    public void replacesAndReplaysOriginalReceiptEvenAfterNewerInventory() {
        camera.setModelReportRevision("9");
        JSONObject reply = service.handle(report);
        JSONObject ack = reply.getJSONObject("payload");
        assertEquals(200, ack.getIntValue("code"));
        assertEquals("m1", ack.getString("sourceMsgId"));
        assertEquals("10", ack.getJSONObject("bizData").getString("revision"));
        assertEquals(2, ack.getJSONObject("bizData").getIntValue("modelCount"));
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(messages).saveModelReceipt(eq(1L), eq("m1"), hash.capture(), anyString());
        Map<String, String> stored = new HashMap<>();
        stored.put("fingerprint", hash.getValue());
        stored.put("receipt", reply.toJSONString());
        when(messages.modelReceipt(1L, "m1")).thenReturn(stored);
        camera.setModelReportRevision("11");
        assertEquals(reply, service.handle(report));
        report.getJSONObject("payload").put("revision","12");
        assertEquals(409, code());
        verify(messages).saveInventory(eq(1L), eq("10"), anyString());
    }

    @Test
    public void rejectsStaleAndConflictingVersionsAndAllowsExplicitEmpty() {
        camera.setModelReportRevision("11");
        assertEquals(409, code());
        camera.setModelReportRevision("10");
        camera.setModelsJson("[]");
        assertEquals(409, code());
        report.getJSONObject("payload").getJSONArray("models").clear();
        assertEquals(200, code());
        verify(messages, never()).saveInventory(any(), any(), any());
        report.getJSONObject("payload").put("revision", "999999999999999999999");
        assertEquals(200, code());
        verify(messages).saveInventory(1L,"999999999999999999999","[]");
    }

    @Test
    public void rejectsMalformedInventoryAtomically() {
        JSONObject payload = report.getJSONObject("payload");
        JSONObject item = payload.getJSONArray("models").getJSONObject(1);
        item.put("modelId", "a");
        assertEquals(400, code());
        item.put("modelId", "b");
        for (String field : new String[]{"status","source","modelName","modelId","version","format"}) {
            Object old = item.put(field, 10);
            assertEquals(400, code());
            item.remove(field);
            if (old != null) item.put(field, old);
        }
        payload.put("revision", 10);
        assertEquals(400, code());
        payload.put("revision","10");
        payload.remove("models");
        assertEquals(400, code());
        verifyNoInteractions(messages);
    }

    @Test
    public void forbidsTenantChangesAndUnknownDevices() {
        report.put("tenantId", "tenant-b");
        assertEquals(403, code());
        report.put("deviceId", "other");
        assertEquals(404, code());
        verifyNoInteractions(messages);
    }

    @Test
    public void heartbeatCannotOverwriteReport() {
        camera.setModelReportRevision("10");
        camera.setModelsJson(report.getJSONObject("payload").getJSONArray("models").toJSONString());
        when(messages.insertIgnore(any(),any(),any(),any())).thenReturn(1);
        VlStreamDeviceStateService state = new VlStreamDeviceStateService(devices, mock(VlStreamDeviceStreamMapper.class), messages);
        state.handle(JSON.parseObject("{'deviceId':'cam','messageId':'hb','payload':{'online':true,'models':[]}}"));
        assertEquals(2, JSON.parseArray(camera.getModelsJson()).size());
        verify(devices).update(camera);
    }
}