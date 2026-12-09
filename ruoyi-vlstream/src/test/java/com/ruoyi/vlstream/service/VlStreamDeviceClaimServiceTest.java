package com.ruoyi.vlstream.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.vlstream.domain.VlStreamDevice;
import com.ruoyi.vlstream.mapper.VlStreamDeviceMapper;
import org.junit.Test;
import com.ruoyi.common.core.domain.model.LoginUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class VlStreamDeviceClaimServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final VlStreamDeviceMapper devices = mock(VlStreamDeviceMapper.class);
    private final VlStreamDeviceTenantService tenants = mock(VlStreamDeviceTenantService.class);
    private final VlStreamDeviceClaimService service = new VlStreamDeviceClaimService(jdbc, tenants, devices,
            mock(VlStreamDeviceAccessRefService.class), mock(ApplicationEventPublisher.class),
            "fixture-only-claim-key-01234567890123456789");
    private static final String PROOF = "8MkHhLSxve2KCwwiJae43WYsMGbkHvuwErbPFX0eNMA";

    @Test public void factorySignatureBindsDeviceId() {
        service.verify("CAM-1", PROOF);
        assertThrows(ServiceException.class, () -> service.verify("CAM-2", PROOF));
        assertThrows(ServiceException.class, () -> service.verify("CAM-1", ""));
    }

    @Test public void repeatedScanByOwnerIsIdempotent() {
        prepare("member", true);
        assertEquals("7", service.claim("CAM-1", PROOF));
    }

    @Test public void claimedDefaultAndNonDefaultAreProtected() {
        prepare("default", true);
        assertEquals(Integer.valueOf(409), assertThrows(ServiceException.class, () -> service.claim("CAM-1", PROOF)).getCode());
        prepare("another", false);
        assertEquals(Integer.valueOf(409), assertThrows(ServiceException.class, () -> service.claim("CAM-1", PROOF)).getCode());
    }

    @Test public void firstRegistrationUsesSignedInTenant() {
        verifyFirstClaim("member");
        verify(jdbc).update(startsWith("insert into wvp_vlstream_device"), eq("CAM-1"), eq("member"));
    }

    @Test public void unclaimedDefaultDeviceMovesToSignedInTenant() {
        verifyFirstClaim("default");
        verify(jdbc).update(startsWith("update wvp_vlstream_camera_rtc_ticket"), eq(7L));
    }

    @Test public void unclaimRequiresMatchingRowOwnerAndTenant() {
        LoginUser user = mock(LoginUser.class);
        when(user.getUserId()).thenReturn(12L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        when(tenants.currentTenantId()).thenReturn("member");
        when(tenants.defaultTenant()).thenReturn("default");
        try {
            when(jdbc.update(eq("update wvp_vlstream_device set tenant_id=?,claimed_by=null,claimed_at=null,update_time=now() " +
                    "where id=? and claimed_by=? and (tenant_id=? or (tenant_id is null and ?=?))"),
                    eq("default"), eq(7L), eq(12L), eq("member"), eq("member"), eq("default"))).thenReturn(1, 0);
            service.unclaim(7L);
            assertEquals(Integer.valueOf(403), assertThrows(ServiceException.class, () -> service.unclaim(7L)).getCode());
            verify(jdbc, times(1)).update(startsWith("update wvp_vlstream_access_grant"), eq(7L));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void verifyFirstClaim(String owner) {
        prepare(owner, false);
        LoginUser user = mock(LoginUser.class);
        when(user.getUserId()).thenReturn(12L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        try {
            assertEquals("7", service.claim("CAM-1", PROOF));
            verify(jdbc).update(startsWith("update wvp_vlstream_device set tenant_id"), eq("member"), eq(12L), eq(7L));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void prepare(String owner, boolean consumed) {
        VlStreamDevice row = new VlStreamDevice();
        row.setId(7L);
        row.setDeviceId("CAM-1");
        when(devices.selectByDeviceIdForUpdate("CAM-1")).thenReturn(row);
        when(tenants.currentTenantId()).thenReturn("member");
        when(tenants.defaultTenant()).thenReturn("default");
        when(tenants.deviceTenant(row)).thenReturn(owner);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq(7L))).thenReturn(consumed);
    }
}
