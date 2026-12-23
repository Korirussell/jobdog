package dev.jobdog.backend.ratelimit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientAddressTest {

    @Test
    void usesTheHopOurProxyAdded() {
        assertEquals("203.0.113.7", ClientAddress.resolve("172.18.0.1", "1.2.3.4, 203.0.113.7"));
        assertEquals("203.0.113.7", ClientAddress.resolve("127.0.0.1", "203.0.113.7"));
    }

    @Test
    void ignoresTheHeaderWhenTheCallerIsNotOurProxy() {
        assertEquals("198.51.100.4", ClientAddress.resolve("198.51.100.4", "1.2.3.4"));
    }

    @Test
    void groupsIpv6AddressesByNetwork() {
        assertEquals(ClientAddress.resolve("172.18.0.1", "2001:db8:1:2::1"),
                ClientAddress.resolve("172.18.0.1", "2001:db8:1:2:ffff::9"));
    }

    @Test
    void fallsBackToTheConnectionWhenTheHeaderIsNotAnAddress() {
        assertEquals("172.18.0.1", ClientAddress.resolve("172.18.0.1", "not an address"));
    }
}
