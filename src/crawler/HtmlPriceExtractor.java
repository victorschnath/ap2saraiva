package crawler;

import domain.ProductLink;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HtmlPriceExtractor implements PriceExtractor {
    private static final Pattern META_TAG = Pattern.compile("(?is)<meta\\b[^>]*>");
    private static final Pattern META_NAME = Pattern.compile("(?i)(?:property|name)=[\"']([^\"']+)[\"']");
    private static final Pattern META_CONTENT = Pattern.compile("(?i)content=[\"']([^\"']+)[\"']");
    private static final Pattern JSON_PRICE = Pattern.compile("(?i)\"price\"\\s*:\\s*\"?([0-9][0-9.,]*)\"?");
    private static final Pattern BRL_PRICE = Pattern.compile("R\\$[\\s\\u00A0]*([0-9.]+(?:,[0-9]{2}|\\.[0-9]{2}))");
    private static final Pattern CARREFOUR_PIX_PRICE = Pattern.compile("(?i)R\\$[\\s\\u00A0]*([0-9.]+(?:,[0-9]{2}|\\.[0-9]{2}))\\s+\u00E0 vista");
    private static final Pattern PICHAU_PIX_PRICE = Pattern.compile("(?i)\u00E0 vista\\s+R\\$[\\s\\u00A0]*([0-9.]+(?:,[0-9]{2}|\\.[0-9]{2}))");
    private static final Pattern MERCADO_LIVRE_LOCAL_ITEM_PRICE = Pattern.compile("(?i)\"localItemPrice\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern MERCADO_LIVRE_PRICE_WITH_ORIGINAL = Pattern.compile("(?i)\"price\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)\\s*,\\s*\"original_price\"");
    private static final Set<String> PRICE_META_NAMES = Set.of(
            "product:price:amount",
            "og:price:amount",
            "twitter:data1",
            "price");

    private final HttpClient httpClient;

    public HtmlPriceExtractor() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public CrawledPrice extract(ProductLink link) throws IOException, InterruptedException {
        URI uri = URI.create(link.getUrl());
        HttpResponse<String> response = send(uri);
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Unexpected status " + response.statusCode());
        }

        Float price;
        if (isMercadoLivre(uri)) {
            price = extractMercadoLivrePrice(response.body());
        } else if (isCarrefour(uri)) {
            price = extractCarrefourPrice(response.body());
        } else if (isPichau(uri)) {
            price = extractPichauPrice(response.body());
        } else {
            price = extractPrice(response.body());
        }

        if (price == null) {
            throw new IOException("Price not found");
        }

        return new CrawledPrice(link.getStoreName(), link.getUrl(), price);
    }

    private HttpResponse<String> send(URI uri) throws IOException, InterruptedException {
        HttpResponse<String> response = sendAndFollowRedirect(uri, null);
        if (!isMercadoLivre(uri) || !isMercadoLivreChallenge(response)) {
            return response;
        }

        String cookieHeader = createMercadoLivreCookieHeader(response);
        if (cookieHeader == null) {
            return response;
        }

        return sendAndFollowRedirect(uri, cookieHeader);
    }

    private HttpResponse<String> sendAndFollowRedirect(URI uri, String cookieHeader)
            throws IOException, InterruptedException {
        HttpResponse<String> response = httpClient.send(createRequest(uri, cookieHeader), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 300 || response.statusCode() >= 400) {
            return response;
        }

        String location = response.headers().firstValue("location").orElse(null);
        if (location == null) {
            return response;
        }

        URI redirectUri = response.uri().resolve(location);
        return httpClient.send(createRequest(redirectUri, cookieHeader), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest createRequest(URI uri, String cookieHeader) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Cache-Control", "no-cache")
                .header("Upgrade-Insecure-Requests", "1");

        if (cookieHeader != null && !cookieHeader.isBlank()) {
            builder.header("Cookie", cookieHeader);
        }

        return builder.GET().build();
    }

    Float extractPrice(String html) {
        Float price = findPatternPrice(BRL_PRICE, html);
        if (price != null) return price;

        price = findMetaPrice(html);
        if (price != null) return price;

        return findPatternPrice(JSON_PRICE, html);
    }

    private Float extractMercadoLivrePrice(String html) {
        Float price = findPatternPrice(MERCADO_LIVRE_LOCAL_ITEM_PRICE, html);
        if (price != null) return price;

        price = findPatternPrice(MERCADO_LIVRE_PRICE_WITH_ORIGINAL, html);
        if (price != null) return price;

        return findMetaTitlePrice(html);
    }

    private Float extractCarrefourPrice(String html) {
        Float price = findPatternPrice(CARREFOUR_PIX_PRICE, html);
        if (price != null) return price;

        return extractPrice(html);
    }

    private Float extractPichauPrice(String html) {
        Float price = findPatternPrice(PICHAU_PIX_PRICE, html);
        if (price != null) return price;

        return extractPrice(html);
    }

    private Float findMetaPrice(String html) {
        Matcher tags = META_TAG.matcher(html);
        while (tags.find()) {
            String tag = tags.group();
            Matcher name = META_NAME.matcher(tag);
            Matcher content = META_CONTENT.matcher(tag);
            if (!name.find() || !content.find()) continue;
            if (!PRICE_META_NAMES.contains(name.group(1).toLowerCase())) continue;

            Float price = parsePrice(content.group(1));
            if (price != null) return price;
        }
        return null;
    }

    private Float findMetaTitlePrice(String html) {
        Matcher tags = META_TAG.matcher(html);
        while (tags.find()) {
            String tag = tags.group();
            Matcher name = META_NAME.matcher(tag);
            Matcher content = META_CONTENT.matcher(tag);
            if (!name.find() || !content.find()) continue;
            if (!"og:title".equalsIgnoreCase(name.group(1))) continue;

            Matcher price = Pattern.compile("R\\$[\\s\\u00A0]*([0-9.]+(?:,[0-9]{1,2})?)").matcher(content.group(1));
            if (price.find()) {
                return parsePrice(price.group(1));
            }
        }
        return null;
    }

    private Float findPatternPrice(Pattern pattern, String html) {
        Matcher matcher = pattern.matcher(html);
        while (matcher.find()) {
            Float price = parsePrice(matcher.group(1));
            if (price != null) return price;
        }
        return null;
    }

    private Float parsePrice(String rawPrice) {
        String price = rawPrice.replaceAll("[^0-9,.]", "");
        if (price.isBlank()) return null;

        int comma = price.lastIndexOf(',');
        int dot = price.lastIndexOf('.');
        if (comma >= 0 && dot >= 0 && comma > dot) {
            price = price.replace(".", "").replace(",", ".");
        } else if (comma >= 0 && dot >= 0) {
            price = price.replace(",", "");
        } else if (comma >= 0) {
            int digitsAfterComma = price.length() - comma - 1;
            price = digitsAfterComma == 3 ? price.replace(",", "") : price.replace(",", ".");
        } else if (dot >= 0) {
            int digitsAfterDot = price.length() - dot - 1;
            if (digitsAfterDot == 3) {
                price = price.replace(".", "");
            }
        } else {
            price = price.replace(",", "");
        }

        try {
            return Float.parseFloat(price);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isMercadoLivre(URI uri) {
        String host = uri.getHost();
        return host != null && host.endsWith("mercadolivre.com.br");
    }

    private boolean isCarrefour(URI uri) {
        String host = uri.getHost();
        return host != null && host.endsWith("carrefour.com.br");
    }

    private boolean isPichau(URI uri) {
        String host = uri.getHost();
        return host != null && host.endsWith("pichau.com.br");
    }

    private boolean isMercadoLivreChallenge(HttpResponse<String> response) {
        return response.body().contains("micro-landing-container") && findCookie(response, "_bmstate") != null;
    }

    private String createMercadoLivreCookieHeader(HttpResponse<String> response) {
        Map<String, String> cookies = new LinkedHashMap<>();
        for (String header : response.headers().allValues("set-cookie")) {
            int equals = header.indexOf('=');
            if (equals <= 0) continue;

            int end = header.indexOf(';');
            if (end < 0) end = header.length();
            cookies.put(header.substring(0, equals), header.substring(equals + 1, end));
        }

        String bmState = cookies.get("_bmstate");
        if (bmState == null) return null;

        String bmc = createMercadoLivreChallengeCookie(bmState);
        if (bmc == null) return null;

        cookies.put("_bmc", encodeCookieValue(bmc));
        cookies.put("_bm_skipml", "true");

        StringBuilder header = new StringBuilder();
        for (Map.Entry<String, String> cookie : cookies.entrySet()) {
            if (header.length() > 0) header.append("; ");
            header.append(cookie.getKey()).append('=').append(cookie.getValue());
        }
        return header.toString();
    }

    private String findCookie(HttpResponse<String> response, String cookieName) {
        String prefix = cookieName + "=";
        for (String header : response.headers().allValues("set-cookie")) {
            if (header.startsWith(prefix)) {
                int end = header.indexOf(';');
                return header.substring(prefix.length(), end < 0 ? header.length() : end);
            }
        }
        return null;
    }

    private String createMercadoLivreChallengeCookie(String bmState) {
        String[] parts = URLDecoder.decode(bmState, StandardCharsets.UTF_8).split(";");
        if (parts.length < 2) return null;

        int difficulty;
        try {
            difficulty = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return null;
        }

        String seed = parts[0];
        String prefix = "0".repeat(Math.max(difficulty, 0));
        for (int nonce = 0; nonce < 500000; nonce++) {
            if (sha256(seed + nonce).startsWith(prefix)) {
                return seed + ";" + nonce;
            }
        }
        return null;
    }

    private String encodeCookieValue(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                int hex = b & 0xff;
                if (hex < 16) result.append('0');
                result.append(Integer.toHexString(hex));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
