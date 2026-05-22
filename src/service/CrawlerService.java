package service;

import crawler.CrawledPrice;
import crawler.PriceExtractor;
import domain.Product;
import domain.ProductLink;

import java.io.IOException;

public class CrawlerService {
    private final ProductService productService;
    private final PriceExtractor priceExtractor;

    public CrawlerService(ProductService productService, PriceExtractor priceExtractor) {
        this.productService = productService;
        this.priceExtractor = priceExtractor;
    }

    public void execute() {
        for (Product product : productService.listProducts()) {
            CrawledPrice lowestPrice = findLowestPrice(product);
            if (lowestPrice == null) continue;

            product.recordLowestPrice(lowestPrice.price(), lowestPrice.storeName());
            productService.edit(product);
            System.out.println("Lowest price for " + product.getName()
                    + ": R$ " + lowestPrice.price()
                    + " at " + lowestPrice.storeName());
        }
    }

    private CrawledPrice findLowestPrice(Product product) {
        CrawledPrice lowestPrice = null;
        for (ProductLink link : product.getLinks()) {
            CrawledPrice crawledPrice = extractPrice(link);
            if (crawledPrice == null) continue;

            if (lowestPrice == null || crawledPrice.price() < lowestPrice.price()) {
                lowestPrice = crawledPrice;
            }
        }
        return lowestPrice;
    }

    private CrawledPrice extractPrice(ProductLink link) {
        try {
            return priceExtractor.extract(link);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("Could not read price from " + link.getStoreName()
                    + " (" + link.getUrl() + "): " + e.getMessage());
            return null;
        }
    }
}
