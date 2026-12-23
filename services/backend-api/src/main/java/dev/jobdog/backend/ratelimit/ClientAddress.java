package dev.jobdog.backend.ratelimit;

import jakarta.servlet.http.HttpServletRequest;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.regex.Pattern;

public final class ClientAddress {

    static final String ATTRIBUTE = ClientAddress.class.getName();
    private static final Pattern IP_LITERAL = Pattern.compile("[0-9a-fA-F:.]{2,45}");
    private static final int IPV6_NETWORK_BYTES = 8;

    private ClientAddress() {
    }

    public static String of(HttpServletRequest request) {
        Object resolved = request.getAttribute(ATTRIBUTE);
        return resolved == null ? "unknown" : resolved.toString();
    }

    static String resolve(String connectedAddress, String forwardedFor) {
        InetAddress connected = parse(connectedAddress);
        if (connected == null) {
            return "unknown";
        }
        boolean throughOurProxy = connected.isLoopbackAddress() || connected.isSiteLocalAddress();
        if (!throughOurProxy || forwardedFor == null) {
            return describe(connected);
        }
        String nearestHop = forwardedFor.substring(forwardedFor.lastIndexOf(',') + 1).trim();
        InetAddress client = parse(nearestHop);
        return describe(client == null ? connected : client);
    }

    private static InetAddress parse(String address) {
        if (address == null || !IP_LITERAL.matcher(address).matches()) {
            return null;
        }
        try {
            return InetAddress.getByName(address);
        } catch (UnknownHostException exception) {
            return null;
        }
    }

    private static String describe(InetAddress address) {
        if (address instanceof Inet6Address) {
            return HexFormat.of().formatHex(Arrays.copyOf(address.getAddress(), IPV6_NETWORK_BYTES)) + "/64";
        }
        return address.getHostAddress();
    }
}
