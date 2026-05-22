package crawler;

import domain.ProductLink;

import java.io.IOException;

public interface PriceExtractor {
    CrawledPrice extract(ProductLink link) throws IOException, InterruptedException;
}
