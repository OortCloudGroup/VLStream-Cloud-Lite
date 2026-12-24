package com.ruoyi.vlstream.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.Date;
import java.math.BigDecimal;

public class VlStreamDevice extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String deviceId;
    private String tenantId;
    private String legacyTenantId;
    private String deviceName;
    private String deviceSerial;
    private String deviceModel;
    private String firmwareVersion;
    private String faceVersion;
    private String ipAddr;
    private String mac;
    private Boolean online;
    private String onlineReason;
    private Long heartbeatIndex;
    private String lastMessageId;
    private Date lastReportedAt;
    private Date lastHeartbeatTime;
    private Date lastOnlineTime;
    private String capabilitiesJson;
    private String modelsJson;
    private String modelReportRevision;
    private String smartRulesJson;
    private Boolean smartRulesCurrent;

    public String getSmartRulesJson() { return smartRulesJson; }
    public void setSmartRulesJson(String value) { smartRulesJson = value; }
    public Boolean getSmartRulesCurrent() { return smartRulesCurrent; }
    public void setSmartRulesCurrent(Boolean value) { smartRulesCurrent = value; }
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String telemetryJson;
    private String serviceStatusJson;
    private String visibility;
    private String keyword;
    private String categoryType;
    private Long categoryId;
    private Boolean unclassified;
    private Long claimedBy;
    private Boolean claimedByMe;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    @com.fasterxml.jackson.annotation.JsonIgnore
    public String getLegacyTenantId() { return legacyTenantId; }
    public void setLegacyTenantId(String legacyTenantId) { this.legacyTenantId = legacyTenantId; }
    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public String getDeviceSerial() { return deviceSerial; }
    public void setDeviceSerial(String deviceSerial) { this.deviceSerial = deviceSerial; }
    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
    public String getFirmwareVersion() { return firmwareVersion; }
    public void setFirmwareVersion(String firmwareVersion) { this.firmwareVersion = firmwareVersion; }
    public String getFaceVersion() { return faceVersion; }
    public void setFaceVersion(String faceVersion) { this.faceVersion = faceVersion; }
    public String getIpAddr() { return ipAddr; }
    public void setIpAddr(String ipAddr) { this.ipAddr = ipAddr; }
    public String getMac() { return mac; }
    public void setMac(String mac) { this.mac = mac; }
    public Boolean getOnline() { return online; }
    public void setOnline(Boolean online) { this.online = online; }
    public String getOnlineReason() { return onlineReason; }
    public void setOnlineReason(String onlineReason) { this.onlineReason = onlineReason; }
    public Long getHeartbeatIndex() { return heartbeatIndex; }
    public void setHeartbeatIndex(Long heartbeatIndex) { this.heartbeatIndex = heartbeatIndex; }
    public String getLastMessageId() { return lastMessageId; }
    public void setLastMessageId(String lastMessageId) { this.lastMessageId = lastMessageId; }
    public Date getLastReportedAt() { return lastReportedAt; }
    public void setLastReportedAt(Date lastReportedAt) { this.lastReportedAt = lastReportedAt; }
    public Date getLastHeartbeatTime() { return lastHeartbeatTime; }
    public Date getLastOnlineTime() { return lastOnlineTime; }
    public void setLastOnlineTime(Date lastOnlineTime) { this.lastOnlineTime = lastOnlineTime; }
    public String getCapabilitiesJson() { return capabilitiesJson; }
    public void setCapabilitiesJson(String capabilitiesJson) { this.capabilitiesJson = capabilitiesJson; }
    public String getModelReportRevision() { return modelReportRevision; }
    public void setModelReportRevision(String revision) { this.modelReportRevision = revision; }
    public String getModelsJson() { return modelsJson; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public void setModelsJson(String modelsJson) { this.modelsJson = modelsJson; }
    public void setLastHeartbeatTime(Date lastHeartbeatTime) { this.lastHeartbeatTime = lastHeartbeatTime; }
    public String getTelemetryJson() { return telemetryJson; }
    public void setTelemetryJson(String telemetryJson) { this.telemetryJson = telemetryJson; }
    public String getServiceStatusJson() { return serviceStatusJson; }
    public void setServiceStatusJson(String serviceStatusJson) { this.serviceStatusJson = serviceStatusJson; }
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Long getClaimedBy() { return claimedBy; }
    public void setClaimedBy(Long claimedBy) { this.claimedBy = claimedBy; }
    public Boolean getClaimedByMe() { return claimedByMe; }
    public void setClaimedByMe(Boolean claimedByMe) { this.claimedByMe = claimedByMe; }
    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getCategoryType() { return categoryType; }
    public void setCategoryType(String categoryType) { this.categoryType = categoryType; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Boolean getUnclassified() { return unclassified; }
    public void setUnclassified(Boolean unclassified) { this.unclassified = unclassified; }
}
