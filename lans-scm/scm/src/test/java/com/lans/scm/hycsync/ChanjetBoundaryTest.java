package com.lans.scm.hycsync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.adapter.HycHttp;
import com.lans.scm.hycsync.auth.*;
import com.lans.scm.hycsync.boundary.ChanjetWireParser;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.entity.HycAuthState;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChanjetBoundaryTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final ChanjetWireParser wire = new ChanjetWireParser(mapper);
    private final HycPayloadParser parser = new HycPayloadParser(wire);
    private final HycAuthStateService store = mock(HycAuthStateService.class);
    private final ChanjetAuthProtocol protocol = mock(ChanjetAuthProtocol.class);
    private final ChanjetTokenProvider tokens = new ChanjetTokenProvider(store, protocol, parser);

    private HycConnectionSpec spec(HycTokenMode mode, String certificate, String key, String token) {
        return new HycConnectionSpec(7, "https://openapi.chanjet.com", "123", "key", "secret",
                HycAdapterMode.REAL, 500, 2, mode, certificate, key, token, 1L, true);
    }

    @Test void autoUsesConfiguredSecurityAndNeverDowngradesExplicitTicket() {
        assertEquals(HycTokenMode.TICKET, tokens.resolveMode(spec(HycTokenMode.AUTO, "cert", "key", "access")));
        assertEquals(HycTokenMode.CERTIFICATE, tokens.resolveMode(spec(HycTokenMode.AUTO, "cert", null, null)));
        assertEquals("access", tokens.requireToken(spec(HycTokenMode.AUTO, null, null, "access")));
        assertEquals("access", tokens.requireToken(spec(HycTokenMode.STATIC, "cert", "key", "access")));
        assertThrows(HycBoundaryException.class, () -> tokens.requireToken(spec(HycTokenMode.TICKET, "cert", null, "access")));
        assertThrows(HycBoundaryException.class, () -> tokens.requireToken(spec(HycTokenMode.AUTO, null, "key", "access")));
        verifyNoInteractions(store, protocol);
    }

    @Test void certificateOverrideUsesOnlyEphemeralExchange() {
        var spec = spec(HycTokenMode.CERTIFICATE,"unsaved",null,null);
        when(protocol.generateToken(spec,null)).thenReturn(new HycHttp.HttpReply(200,
                "{\"result\":true,\"value\":{\"accessToken\":\"access\",\"expiresIn\":3600}}"));
        assertEquals("access",tokens.requireToken(spec));
        assertFalse(spec.toString().contains("unsaved"));
        verifyNoInteractions(store);
    }

    @Test void refreshTimeoutConsumesTheOldTokenBeforeTransportAndReleasesLease() {
        var spec = spec(HycTokenMode.TICKET, "cert", "key", null).withEphemeral(false);
        var state = new HycAuthState();
        state.setRefreshUntil(new Date(System.currentTimeMillis()+60000));
        state.setRefreshTokenEncrypted("encrypted");
        when(store.findMatching(7,"key",1L)).thenReturn(Optional.of(state));
        when(store.newLockOwner()).thenReturn("owner");
        when(store.tryAcquireLock(eq(7),eq("key"),eq(1L),eq("owner"),any())).thenReturn(true);
        when(store.decryptRefresh(state)).thenReturn("old");
        when(store.clearRefresh(7,"owner","REFRESH_PENDING")).thenReturn(true);
        when(protocol.refreshToken(spec,"old")).thenThrow(new HycSyncException("HYC_IO_ERROR","timeout"));
        assertEquals("TICKET_MISSING", assertThrows(HycBoundaryException.class, () -> tokens.requireToken(spec)).getCode());
        var ordered = inOrder(store,protocol);
        ordered.verify(store).clearRefresh(7,"owner","REFRESH_PENDING");
        ordered.verify(protocol).refreshToken(spec,"old");
        ordered.verify(store).releaseLock(7,"owner");
        verifyNoMoreInteractions(protocol);
    }

    @Test void ticketProtocolRejectsBadKeysAndMalformedMessages() {
        var receiver = new ChanjetTicketProtocol(mapper);
        String key = "ABCDefgh12345678";
        String body = """
                {"id":"1","appKey":"demo","msgType":"APP_TICKET","time":1700000000000,"bizContent":{"appTicket":"ticket-value"}}
                """;
        String encrypted = receiver.encrypt(body,key);
        var parsed = receiver.parse(receiver.decrypt(encrypted, key));
        assertEquals("ticket-value",parsed.appTicket());
        assertEquals(1700000000000L,parsed.time().getTime());
        assertFalse(parsed.toString().contains("ticket-value"));
        assertThrows(HycBoundaryException.class, () -> receiver.decrypt(encrypted,"0123456789abcdef"));
        assertThrows(HycBoundaryException.class, () -> receiver.extractCipherText("{}"));
        assertThrows(HycBoundaryException.class, () -> receiver.parse("{\"msgType\":\"APP_TEST\"}"));
    }

    @Test void strictRowsAmountsDatesAndEnumVariants() {
        var row = wire.readRoot("""
                {"date":"2026-12-17T18:00:00Z","num":123456789.123456789,"statusEnum":{"label":"停用"}}
                ""","test");
        assertEquals(LocalDate.of(2026,12,18),ChanjetWireParser.date(row,"date","test",true));
        assertEquals(new BigDecimal("123456789.123456789"), ChanjetWireParser.decimal(row,"num","test",true));
        assertEquals(HycRecordStatus.DISABLED,ChanjetWireParser.status(row,"test"));
        assertEquals(List.of("9007199254740993"),parser.parseBookIds("[{\"tenant\":{\"id\":9007199254740993}}]"));
        var page = parser.parseWarehousesPage("""
                {"success":"true","code":"OPENAPI.E0000","data":{"totalPage":2,"rows":[{"code":"W","name":"warehouse","statusEnum":"A"}]}}
                """,1,20);
        assertTrue(page.hasMore());
        assertEquals("未分类",page.list().get(0).warehouseClass());
        assertThrows(HycBoundaryException.class, () -> parser.parseGoodsPage("{\"success\":true,\"data\":{}}",1,20));
    }

    @Test void defaultMappingCannotMakeUnknownOrdersExecutable() {
        var rules = HycMappingTable.withOverrides(List.of(new HycMappingTable.Rule(
                HycMappingType.ORDER_STATUS,"EFFECTIVE","ELIGIBLE",true,true)));
        assertTrue(rules.isOrderStatusEligible("EFFECTIVE"));
        for (String status : List.of("DRAFT","SUBMITTED","CANCELLED","CLOSED","DELETED","unknown")) {
            assertFalse(rules.isOrderStatusEligible(status));
        }
    }
}
