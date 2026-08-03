package studio.wick.musicbotx.audio;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

public final class PublicNetworkPolicy {
    private PublicNetworkPolicy() {
    }

    public static InetAddress[] resolvePublic(String host) throws UnknownHostException {
        InetAddress[] addresses = InetAddress.getAllByName(host);
        if (addresses.length == 0) {
            throw rejected(host);
        }
        for (InetAddress address : addresses) {
            if (!isPublic(address)) {
                throw rejected(host);
            }
        }
        return addresses;
    }

    public static boolean isPublic(InetAddress address) {
        if (address == null
                || address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        if (address instanceof Inet4Address) {
            return isPublicIpv4(address.getAddress());
        }
        if (address instanceof Inet6Address) {
            return isPublicIpv6(address.getAddress());
        }
        return false;
    }

    private static boolean isPublicIpv4(byte[] bytes) {
        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        int third = bytes[2] & 0xFF;
        int fourth = bytes[3] & 0xFF;

        if (first == 0 || first == 10 || first == 127 || first >= 224) {
            return false;
        }
        if (first == 100 && second >= 64 && second <= 127) {
            return false;
        }
        if (first == 169 && second == 254) {
            return false;
        }
        if (first == 172 && second >= 16 && second <= 31) {
            return false;
        }
        if (first == 192) {
            if (second == 168 || (second == 0 && third == 2) || (second == 88 && third == 99)) {
                return false;
            }
            if (second == 0 && third == 0 && fourth != 9 && fourth != 10) {
                return false;
            }
        }
        if (first == 198 && (second == 18 || second == 19 || (second == 51 && third == 100))) {
            return false;
        }
        return !(first == 203 && second == 0 && third == 113);
    }

    private static boolean isPublicIpv6(byte[] bytes) {
        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        if ((first & 0xFE) == 0xFC || (first == 0xFE && (second & 0xC0) == 0x80)) {
            return false;
        }
        if (first == 0x20 && second == 0x01
                && (bytes[2] & 0xFF) == 0x0D && (bytes[3] & 0xFF) == 0xB8) {
            return false;
        }
        if (isIpv4Embedded(bytes)) {
            return isPublicIpv4(new byte[]{bytes[12], bytes[13], bytes[14], bytes[15]});
        }
        return !isLocalUseNat64(bytes);
    }

    private static boolean isIpv4Embedded(byte[] bytes) {
        boolean compatible = true;
        for (int index = 0; index < 10; index++) {
            compatible = compatible && bytes[index] == 0;
        }
        boolean mappedOrCompatible = compatible
                && ((bytes[10] == 0 && bytes[11] == 0)
                || ((bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF));
        boolean standardNat64 = (bytes[0] & 0xFF) == 0x00 && (bytes[1] & 0xFF) == 0x64
                && (bytes[2] & 0xFF) == 0xFF && (bytes[3] & 0xFF) == 0x9B
                && bytes[4] == 0 && bytes[5] == 0 && bytes[6] == 0 && bytes[7] == 0
                && bytes[8] == 0 && bytes[9] == 0 && bytes[10] == 0 && bytes[11] == 0;
        return mappedOrCompatible || standardNat64;
    }

    private static boolean isLocalUseNat64(byte[] bytes) {
        return (bytes[0] & 0xFF) == 0x00 && (bytes[1] & 0xFF) == 0x64
                && (bytes[2] & 0xFF) == 0xFF && (bytes[3] & 0xFF) == 0x9B
                && (bytes[4] & 0xFF) == 0x00 && (bytes[5] & 0xFF) == 0x01;
    }

    private static UnknownHostException rejected(String host) {
        return new UnknownHostException("Host is not publicly routable: " + host);
    }
}
