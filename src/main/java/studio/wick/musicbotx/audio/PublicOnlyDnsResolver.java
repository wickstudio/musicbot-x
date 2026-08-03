package studio.wick.musicbotx.audio;

import java.net.InetAddress;
import java.net.UnknownHostException;
import org.apache.http.conn.DnsResolver;

final class PublicOnlyDnsResolver implements DnsResolver {
    @Override
    public InetAddress[] resolve(String host) throws UnknownHostException {
        return PublicNetworkPolicy.resolvePublic(host);
    }
}
