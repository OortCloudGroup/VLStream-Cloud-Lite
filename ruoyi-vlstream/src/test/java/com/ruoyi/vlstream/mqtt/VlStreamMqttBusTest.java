package com.ruoyi.vlstream.mqtt;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.vlstream.config.VlStreamMqttProperties;
import com.ruoyi.vlstream.service.VlStreamDeviceStateService;
import com.ruoyi.vlstream.service.VlStreamModelReportService;
import com.ruoyi.vlstream.service.VlStreamFirmwareReplyHandler;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class VlStreamMqttBusTest {
    @Test
    public void scheduledMaintenanceIsTheOnlyReconnectOwner() {
        VlStreamMqttBus bus = new VlStreamMqttBus(new VlStreamMqttProperties(),
                mock(VlStreamDeviceStateService.class), mock(VlStreamFirmwareReplyHandler.class), mock(VlStreamModelReportService.class));

        assertFalse(bus.connectOptions().isAutomaticReconnect());
    }

    @Test
    public void disabledMqttDoesNotCreateClient() throws Exception {
        VlStreamMqttProperties properties = new VlStreamMqttProperties();
        properties.setEnabled(false);
        VlStreamMqttBus bus = new VlStreamMqttBus(properties,
                mock(VlStreamDeviceStateService.class), mock(VlStreamFirmwareReplyHandler.class), mock(VlStreamModelReportService.class));

        bus.ensureConnected();

        Field clientField = VlStreamMqttBus.class.getDeclaredField("client");
        clientField.setAccessible(true);
        assertNull(clientField.get(bus));
    }

    @Test
    public void handlesFirmwareReplyInWvp() {
        VlStreamDeviceStateService stateService = mock(VlStreamDeviceStateService.class);
        VlStreamFirmwareReplyHandler firmwareHandler = mock(VlStreamFirmwareReplyHandler.class);
        VlStreamMqttBus bus = new VlStreamMqttBus(new VlStreamMqttProperties(), stateService, firmwareHandler, mock(VlStreamModelReportService.class));
        JSONObject message = message("firmwareDeploy");

        assertNull(bus.dispatchBusinessMessage(message));
        verifyNoInteractions(stateService);
        verify(firmwareHandler).handle(message);
    }

    @Test
    public void continuesHandlingDeviceState() {
        VlStreamDeviceStateService stateService = mock(VlStreamDeviceStateService.class);
        VlStreamFirmwareReplyHandler firmwareHandler = mock(VlStreamFirmwareReplyHandler.class);
        VlStreamMqttBus bus = new VlStreamMqttBus(new VlStreamMqttProperties(), stateService, firmwareHandler, mock(VlStreamModelReportService.class));
        JSONObject message = message("state");
        JSONObject reply = new JSONObject();
        when(stateService.handle(message)).thenReturn(reply);

        assertSame(reply, bus.dispatchBusinessMessage(message));
        verify(stateService).handle(message);
    }

    @Test
    public void routesInventoryReportsWithoutConsumingModelQueryReplies() {
        VlStreamModelReportService reports = mock(VlStreamModelReportService.class);
        VlStreamMqttBus bus = new VlStreamMqttBus(new VlStreamMqttProperties(),
                mock(VlStreamDeviceStateService.class), mock(VlStreamFirmwareReplyHandler.class), reports);
        JSONObject report = message("modelReport");
        report.put("mainBizType", "aiBiz");
        when(reports.handle(report)).thenReturn(report);
        assertSame(report, bus.dispatchBusinessMessage(report));
        JSONObject query = message("modelQuery");
        query.put("mainBizType", "aiBiz");
        assertNull(bus.dispatchBusinessMessage(query));
        verify(reports).handle(report);
        org.mockito.Mockito.verifyNoMoreInteractions(reports);
    }

    private JSONObject message(String subBizType) {
        JSONObject message = new JSONObject();
        message.put("protocolVersion", "2.2");
        message.put("msgDir", "dev2platform");
        message.put("mainBizType", "device");
        message.put("subBizType", subBizType);
        return message;
    }
}
