package com.x4yi.x4ui.impl.client.resource.network;

import com.x4yi.x4ui.common.network.NetworkConfig;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.Locale;

public final class SecurityUtils {
    public static final long MAX_DOWNLOAD_BYTES = NetworkConfig.MAX_DOWNLOAD_BYTES;

    private SecurityUtils() {}

    public static String sanitizeModId(String modId) {
        if (modId == null || modId.trim().isEmpty()) {
            return "common";
        }
        String clean = modId.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        while (clean.contains("..")) {
            clean = clean.replace("..", "_");
        }
        if (clean.isEmpty() || ".".equals(clean)) {
            return "common";
        }
        return clean;
    }

    public static File resolveSafeChild(File rootDir, String childName) throws IOException {
        if (rootDir == null || childName == null || childName.trim().isEmpty()) {
            throw new SecurityException("Invalid child path");
        }
        Path rootPath = rootDir.getCanonicalFile().toPath();
        Path targetPath = rootPath.resolve(childName).normalize().toFile().getCanonicalFile().toPath();
        if (!targetPath.startsWith(rootPath) || targetPath.equals(rootPath)) {
            throw new SecurityException("Path traversal attempt blocked: " + childName);
        }
        return targetPath.toFile();
    }

    public static File verifyInsideRoot(File rootDir, File targetFile) throws IOException {
        if (rootDir == null || targetFile == null) {
            throw new SecurityException("Invalid file path");
        }
        Path rootPath = rootDir.getCanonicalFile().toPath();
        Path targetPath = targetFile.getCanonicalFile().toPath();
        if (!targetPath.startsWith(rootPath) || targetPath.equals(rootPath)) {
            throw new SecurityException("File access outside allowed root blocked: " + targetFile.getName());
        }
        return targetPath.toFile();
    }

    public static HttpURLConnection openValidatedHttpConnection(String urlStr) throws IOException {
        String currentUrl = urlStr;
        for (int redirects = 0; redirects <= NetworkConfig.MAX_HTTP_REDIRECTS; redirects++) {
            URL url = parseHttpUrl(currentUrl);
            InetAddress pinned = resolveAndValidateHost(url.getHost());
            HttpURLConnection conn = openPinnedConnection(url, pinned);
            conn.setRequestProperty("User-Agent", NetworkConfig.HTTP_USER_AGENT);
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(NetworkConfig.HTTP_CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(NetworkConfig.HTTP_READ_TIMEOUT_MS);

            int code;
            try {
                code = conn.getResponseCode();
            } catch (IOException e) {
                conn.disconnect();
                throw e;
            }
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307 || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.trim().isEmpty()) {
                    throw new IOException("Redirect without Location header (HTTP " + code + ")");
                }
                try {
                    URI resolved = URI.create(currentUrl).resolve(location.trim());
                    currentUrl = resolved.toString();
                } catch (IllegalArgumentException e) {
                    throw new IOException("Malformed redirect Location: " + location, e);
                }
                continue;
            }
            if (code >= 400) {
                conn.disconnect();
                throw new IOException("HTTP Error: " + code);
            }
            return conn;
        }
        throw new IOException("Too many HTTP redirects (> " + NetworkConfig.MAX_HTTP_REDIRECTS + ")");
    }

    private static HttpURLConnection openPinnedConnection(URL originalUrl, InetAddress pinned) throws IOException {
        String originalHost = originalUrl.getHost();
        HttpURLConnection conn = (HttpURLConnection) originalUrl.openConnection(Proxy.NO_PROXY);
        if (conn instanceof HttpsURLConnection) {
            HttpsURLConnection https = (HttpsURLConnection) conn;
            final SSLSocketFactory defaultFactory = https.getSSLSocketFactory();
            https.setSSLSocketFactory(new PinnedSSLSocketFactory(defaultFactory, pinned, originalHost));
        }
        return conn;
    }

    private static URL parseHttpUrl(String urlStr) throws IOException {
        if (urlStr == null || urlStr.trim().isEmpty()) {
            throw new IOException("Empty URL");
        }
        URL url = new URL(urlStr.trim());
        String protocol = url.getProtocol().toLowerCase(Locale.ROOT);
        if (!"http".equals(protocol) && !"https".equals(protocol)) {
            throw new SecurityException("Unsupported URL protocol: " + protocol);
        }
        if (url.getUserInfo() != null && !url.getUserInfo().isEmpty()) {
            throw new SecurityException("URL userinfo is not allowed");
        }
        String host = url.getHost();
        if (host == null || host.isEmpty()) {
            throw new IOException("URL has no host: " + urlStr);
        }
        return url;
    }

    public static URL validateHttpUrl(String urlStr) throws IOException {
        URL url = parseHttpUrl(urlStr);
        resolveAndValidateHost(url.getHost());
        return url;
    }

    private static InetAddress resolveAndValidateHost(String host) throws IOException {
        InetAddress[] addresses = InetAddress.getAllByName(host);
        if (addresses == null || addresses.length == 0) {
            throw new IOException("Unable to resolve host: " + host);
        }
        if (!Boolean.getBoolean(NetworkConfig.PROP_ALLOW_LOCAL_MEDIA)) {
            for (InetAddress addr : addresses) {
                if (isBlockedAddress(addr)) {
                    throw new SecurityException("Blocked local/private network address: " + host);
                }
            }
        }
        return addresses[0];
    }

    public static boolean isBlockedAddress(InetAddress addr) {
        if (addr == null) return true;
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] b = addr.getAddress();
        if (b.length == 4) {
            return isBlockedIpv4(b[0] & 0xFF, b[1] & 0xFF, b[2] & 0xFF);
        } else if (b.length == 16) {
            int b0 = b[0] & 0xFF;
            int b1 = b[1] & 0xFF;
            int b2 = b[2] & 0xFF;
            int b3 = b[3] & 0xFF;
            if ((b0 & 0xFE) == 0xFC) return true;
            if (b0 == 0xFE && (b1 & 0xC0) == 0x80) return true;
            if (b0 == 0xFE && (b1 & 0xC0) == 0xC0) return true;
            if (b0 == 0x20 && b1 == 0x02) return true;
            if (b0 == 0x20 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00) return true;
            if (b0 == 0x00 && b1 == 0x64 && b2 == 0xFF && b3 == 0x9B) return true;
            boolean firstTenZero = true;
            for (int i = 0; i < 10; i++) {
                if (b[i] != 0) {
                    firstTenZero = false;
                    break;
                }
            }
            if (firstTenZero) {
                int b10 = b[10] & 0xFF;
                int b11 = b[11] & 0xFF;
                if ((b10 == 0 && b11 == 0) || (b10 == 0xFF && b11 == 0xFF)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBlockedIpv4(int b0, int b1, int b2) {
        if (b0 == 0 || b0 == 10 || b0 == 127 || b0 >= 224) return true;
        if (b0 == 100 && (b1 & 0xC0) == 64) return true;
        if (b0 == 169 && b1 == 254) return true;
        if (b0 == 172 && b1 >= 16 && b1 <= 31) return true;
        if (b0 == 192 && b1 == 168) return true;
        if (b0 == 192 && b1 == 0 && (b2 == 0 || b2 == 2)) return true;
        if (b0 == 198 && (b1 == 18 || b1 == 19)) return true;
        if (b0 == 198 && b1 == 51 && b2 == 100) return true;
        if (b0 == 203 && b1 == 0 && b2 == 113) return true;
        return false;
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((input != null ? input : "").getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static final class PinnedSSLSocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;
        private final InetAddress pinnedAddress;
        private final String sniHost;

        PinnedSSLSocketFactory(SSLSocketFactory delegate, InetAddress pinnedAddress, String sniHost) {
            this.delegate = delegate;
            this.pinnedAddress = pinnedAddress;
            this.sniHost = sniHost;
        }

        private Socket configureSni(Socket socket) {
            if (socket instanceof SSLSocket && sniHost != null && !sniHost.isEmpty()) {
                SSLSocket ssl = (SSLSocket) socket;
                SSLParameters params = ssl.getSSLParameters();
                try {
                    params.setServerNames(Collections.singletonList(new SNIHostName(sniHost)));
                    ssl.setSSLParameters(params);
                } catch (IllegalArgumentException ignored) {
                }
            }
            return socket;
        }

        private Socket connectPinned(int port, InetAddress localAddr, int localPort) throws IOException {
            Socket raw = new Socket(Proxy.NO_PROXY);
            boolean success = false;
            try {
                if (localAddr != null) {
                    raw.bind(new InetSocketAddress(localAddr, localPort));
                }
                raw.connect(new InetSocketAddress(pinnedAddress, port), NetworkConfig.HTTP_CONNECT_TIMEOUT_MS);
                Socket ssl = configureSni(delegate.createSocket(raw, sniHost, port, true));
                success = true;
                return ssl;
            } finally {
                if (!success) {
                    try {
                        raw.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }

        @Override public String[] getDefaultCipherSuites() { return delegate.getDefaultCipherSuites(); }
        @Override public String[] getSupportedCipherSuites() { return delegate.getSupportedCipherSuites(); }
        @Override public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException { return configureSni(delegate.createSocket(s, sniHost, port, autoClose)); }
        @Override public Socket createSocket(String host, int port) throws IOException { return connectPinned(port, null, 0); }
        @Override public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException { return connectPinned(port, localHost, localPort); }
        @Override public Socket createSocket(InetAddress host, int port) throws IOException { return connectPinned(port, null, 0); }
        @Override public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException { return connectPinned(port, localAddress, localPort); }
    }
}
