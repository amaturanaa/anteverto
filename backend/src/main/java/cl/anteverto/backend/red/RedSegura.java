package cl.anteverto.backend.red;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Protección contra SSRF (OWASP A10): antes de conectarse a un sitio,
 * revisa que su IP sea pública y no una dirección interna (la red del servidor,
 * localhost, la nube, etc.).
 */
public final class RedSegura {

    /** Busca las IPs de un sitio. Se puede reemplazar en las pruebas. */
    @FunctionalInterface
    public interface Resolutor {
        InetAddress[] resolver(String host) throws UnknownHostException;
    }

    public static final Resolutor DNS = InetAddress::getAllByName;

    private RedSegura() {
    }

    /** true solo si TODAS las IPs del sitio son públicas. */
    public static boolean hostEsPublico(String host, Resolutor resolutor) {
        try {
            InetAddress[] ips = resolutor.resolver(host);
            if (ips == null || ips.length == 0) {
                return false;
            }
            for (InetAddress ip : ips) {
                if (!esIpPublica(ip)) {
                    return false;
                }
            }
            return true;
        } catch (UnknownHostException | SecurityException e) {
            return false;
        }
    }

    public static boolean esIpPublica(InetAddress ip) {
        if (ip.isAnyLocalAddress() || ip.isLoopbackAddress() || ip.isLinkLocalAddress()
                || ip.isSiteLocalAddress() || ip.isMulticastAddress()) {
            return false;
        }
        byte[] b = ip.getAddress();
        if (ip instanceof Inet4Address) {
            int a = b[0] & 0xFF;
            int s = b[1] & 0xFF;
            if (a == 0) return false;                          // 0.0.0.0/8
            if (a == 100 && s >= 64 && s <= 127) return false; // 100.64.0.0/10 (red del proveedor)
            if (a == 192 && s == 0 && (b[2] & 0xFF) == 0) return false; // 192.0.0.0/24
            if (a == 198 && (s == 18 || s == 19)) return false;         // 198.18.0.0/15
            if (a >= 240) return false;                        // 240.0.0.0/4 y 255.255.255.255
            return true;
        }
        if (ip instanceof Inet6Address) {
            int a = b[0] & 0xFF;
            if ((a & 0xFE) == 0xFC) return false;              // fc00::/7 (red privada IPv6)
            // ::ffff:10.0.0.1 y similares: se revisa la IPv4 que lleva dentro
            boolean mapeada = true;
            for (int i = 0; i < 10; i++) {
                if (b[i] != 0) { mapeada = false; break; }
            }
            if (mapeada && (b[10] & 0xFF) == 0xFF && (b[11] & 0xFF) == 0xFF) {
                try {
                    byte[] v4 = {b[12], b[13], b[14], b[15]};
                    return esIpPublica(InetAddress.getByAddress(v4));
                } catch (UnknownHostException e) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }
}